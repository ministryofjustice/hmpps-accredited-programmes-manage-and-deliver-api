package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.stereotype.Service
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller.OpenOrClosed
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.LocationFilterValues
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.caseList.CaseListFilterValues
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.caseList.CaseListReferrals
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.caseList.StatusFilterValues
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.caseList.toApi
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ProgrammeGroupCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralCaseListItemViewEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralCaseListCriteria
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralCaseListItemRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralReportingLocationRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification.getReferralCaseListItemSpecification
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification.withCrns
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification.withRegionNames
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.ReferralStatusUtils

@Service
class ReferralCaseListItemService(
  private val referralCaseListItemRepository: ReferralCaseListItemRepository,
  private val userService: UserService,
  private val referralStatusService: ReferralStatusService,
  private val referralReportingLocationRepository: ReferralReportingLocationRepository,
  private val userAccessService: UserAccessService,
) {
  private val log = LoggerFactory.getLogger(this::class.java)
  fun getReferralCaseListItemServiceByCriteria(criteria: ReferralCaseListCriteria): CaseListReferrals {
    val cohorts = criteria.cohorts
    val username = criteria.username
    val caseReferenceNumberOrPersonName = criteria.caseReferenceNumberOrPersonName

    val offenceCohortAndLdcPairs = cohorts?.map { cohort ->
      ProgrammeGroupCohort.toOffenceTypeAndLdc(cohort)
    } ?: emptyList()
    val modifiedCriteria = criteria.copy(offenceCohortAndLdcPairs = offenceCohortAndLdcPairs)

    val isFilteredCaseList = isFilterApplied(modifiedCriteria)
    val userRegionNames = userService.getUserRegionNames(username)

    // Normalise the status filters once so both the main query and the otherTabCount query
    // receive the same DB-compatible values (e.g. "Breach" -> "Breach (non-attendance)").
    val normalisedStatuses = criteria.statuses?.mapNotNull { ReferralStatusUtils.unformatStatus(it) }
    val normalisedStatusesModifiedCriteria = modifiedCriteria.copy(statuses = normalisedStatuses)
    val referralsPage = getReferralCaseList(normalisedStatusesModifiedCriteria)

    // Fetch Limited Access Offender (LAO) status for all distinct case reference numbers (CRNs)
    val caseReferenceNumbers = referralsPage.content.map { it.crn }.distinct()
    val limitedAccessOffenderAccessMap = userAccessService.determineUserAccess(username, caseReferenceNumbers)

    val referralCaseListItems = referralsPage.content.filter { referral ->
      if (isFilteredCaseList) {
        val crnMatchesSearch = !caseReferenceNumberOrPersonName.isNullOrEmpty() &&
          referral.crn.contains(caseReferenceNumberOrPersonName, ignoreCase = true)
        val hasOtherFilters = hasFiltersOtherThanSearch(normalisedStatusesModifiedCriteria)
        val shouldSkipExclusionFilter = crnMatchesSearch && !hasOtherFilters

        if (!shouldSkipExclusionFilter) {
          val access = limitedAccessOffenderAccessMap[referral.crn]
          val isLimitedAccessOffender = access?.isLimitedAccessOffender ?: false
          val isExcluded = access?.isExcluded ?: false
          if (isLimitedAccessOffender) {
            return@filter !isExcluded
          }
        }
      }

      return@filter true
    }.map { referral ->
      val access = limitedAccessOffenderAccessMap[referral.crn]
      referral.toApi(
        isLimitedAccessOffender = access?.isLimitedAccessOffender ?: false,
        isExcluded = access?.isExcluded ?: false,
      )
    }

    val referralsToReturn = PageImpl(
      referralCaseListItems.sortedBy { it.isExcluded },
      referralsPage.pageable,
      referralsPage.totalElements - (referralsPage.content.size - referralCaseListItems.size).toLong(),
    )

    val otherTabOpenOrClosedModifiedCriteria =
      if (criteria.openOrClosed == OpenOrClosed.OPEN) OpenOrClosed.CLOSED else OpenOrClosed.OPEN
    val otherTabCount =
      getReferralCaseList(normalisedStatusesModifiedCriteria.copy(openOrClosed = otherTabOpenOrClosedModifiedCriteria)).totalElements

    return CaseListReferrals(referralsToReturn, otherTabCount.toInt(), this.getCaseListFilterData(userRegionNames))
  }

  private fun getReferralCaseList(criteria: ReferralCaseListCriteria): Page<ReferralCaseListItemViewEntity> {
    val possibleStatuses = referralStatusService.getOpenOrClosedStatusesDescriptions(criteria.openOrClosed)
    val username = criteria.username
    val pageable = criteria.pageable

    val baseSpec =
      getReferralCaseListItemSpecification(
        possibleStatuses = possibleStatuses,
        criteria = criteria,
      )

    val userRegions = userService.getUserRegionNames(username)
    val specWithRegions = if (userRegions.isEmpty()) {
      log.warn("No regions found for user: $username. Returning empty list for ReferralCaseList.")
      return PageImpl(emptyList(), pageable, 0)
    } else {
      withRegionNames(baseSpec, userRegions)
    }
    val crns = referralCaseListItemRepository.findAllCrns(specWithRegions)

    val allowedCRNsForUser = crns.toSet()

    if (allowedCRNsForUser.isEmpty()) {
      log.warn("No CRNs found for user: $username. Returning empty list for ReferralCaseList.")
      return PageImpl(emptyList(), pageable, 0)
    }

    val restrictedSpec = withCrns(specWithRegions, allowedCRNsForUser)
    val totalAllowedCount = referralCaseListItemRepository.count(restrictedSpec)
    val caseListReferrals = referralCaseListItemRepository.findAll(restrictedSpec, pageable)

    if (pageable.isPaged && caseListReferrals.totalElements < 50) log.warn("Only ${caseListReferrals.totalElements} out of ${pageable.pageSize} referrals returned due to Limited Access Offender check ")
    return PageImpl(caseListReferrals.content, pageable, totalAllowedCount)
  }

  private fun isFilterApplied(criteria: ReferralCaseListCriteria): Boolean = !criteria.caseReferenceNumberOrPersonName.isNullOrEmpty() ||
    !criteria.cohorts.isNullOrEmpty() ||
    !criteria.sexes.isNullOrEmpty() ||
    criteria.probationDeliveryUnits != null ||
    criteria.reportingTeams != null

  private fun hasFiltersOtherThanSearch(criteria: ReferralCaseListCriteria): Boolean = !criteria.cohorts.isNullOrEmpty() ||
    !criteria.sexes.isNullOrEmpty() ||
    criteria.probationDeliveryUnits != null ||
    criteria.reportingTeams != null

  fun getCaseListFilterData(userRegionNames: List<String>): CaseListFilterValues {
    val allStatuses = referralStatusService.getAllStatuses()

    val (closed, open) = allStatuses.partition { it.isClosed }

    val referralReportingLocations = if (userRegionNames.isEmpty()) {
      emptyList()
    } else {
      referralReportingLocationRepository.getPdusAndReportingTeamsByRegions(userRegionNames)
    }
    val pdusWithReportingTeams = referralReportingLocations.groupBy { it.pduName }
      .map { (pduName, reportingTeams) ->
        LocationFilterValues(pduName = pduName, reportingTeams = reportingTeams.map { it.reportingTeam }.distinct())
      }
      .sortedBy { it.pduName }

    // For this instance of displaying the status' on the front end, the description of "Breach (non-attendance)" needs to be changed.
    val openDescriptions =
      ReferralStatusUtils.sortStatuses(open.map { ReferralStatusUtils.formatStatus(it.referralStatusType.displayName) })

    val statusFilterValues = StatusFilterValues(
      open = openDescriptions,
      closed = ReferralStatusUtils.sortStatuses(closed.map { it.referralStatusType.displayName }),
    )

    return CaseListFilterValues(
      statusFilterValues = statusFilterValues,
      locationFilterValues = pdusWithReportingTeams,
      ProgrammeGroupCohort.entries.map { it.label },
    )
  }
}
