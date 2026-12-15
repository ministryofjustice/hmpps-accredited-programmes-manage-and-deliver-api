package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import org.slf4j.LoggerFactory
import org.springframework.data.domain.Page
import org.springframework.data.domain.PageImpl
import org.springframework.data.domain.PageRequest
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
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification.excludeCrns
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification.getReferralCaseListItemSpecification
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification.withCaseListOrder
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

    val offenceCohortAndLdcPairs = cohorts?.map { cohort ->
      ProgrammeGroupCohort.toOffenceTypeAndLdc(cohort)
    } ?: emptyList()
    val modifiedCriteria = criteria.copy(offenceCohortAndLdcPairs = offenceCohortAndLdcPairs)

    val userRegionNames = userService.getUserRegionNames(username)

    // Normalise the status filters once so both the main query and the otherTabCount query
    // receive the same DB-compatible values (e.g. "Breach" -> "Breach (non-attendance)").
    val normalisedStatuses = criteria.statuses?.mapNotNull { ReferralStatusUtils.unformatStatus(it) }
    val normalisedStatusesModifiedCriteria = modifiedCriteria.copy(statuses = normalisedStatuses)
    val referralsPage = getReferralCaseList(normalisedStatusesModifiedCriteria, userRegionNames)

    // Fetch Limited Access Offender (LAO) status for all distinct case reference numbers (CRNs)
    val caseReferenceNumbers = referralsPage.content.map { it.crn }.distinct()
    val limitedAccessOffenderAccessMap = userAccessService.determineUserAccess(username, caseReferenceNumbers)

    val referralsToReturn = referralsPage.map { referral ->
      val access = limitedAccessOffenderAccessMap[referral.crn]
      referral.toApi(
        isLimitedAccessOffender = access?.isLimitedAccessOffender ?: false,
        isExcluded = access?.isExcluded ?: false,
      )
    }

    val otherTabOpenOrClosedModifiedCriteria =
      if (criteria.openOrClosed == OpenOrClosed.OPEN) OpenOrClosed.CLOSED else OpenOrClosed.OPEN
    val otherTabCount = if (userRegionNames.isEmpty()) {
      0L
    } else {
      val otherTabSpec = getReferralCaseListItemSpecification(
        possibleStatuses = referralStatusService.getOpenOrClosedStatusesDescriptions(otherTabOpenOrClosedModifiedCriteria),
        criteria = normalisedStatusesModifiedCriteria,
      )
      referralCaseListItemRepository.count(withRegionNames(otherTabSpec, userRegionNames))
    }

    return CaseListReferrals(referralsToReturn, otherTabCount.toInt(), this.getCaseListFilterData(userRegionNames))
  }

  private fun getReferralCaseList(criteria: ReferralCaseListCriteria, userRegionNames: List<String>): Page<ReferralCaseListItemViewEntity> {
    val possibleStatuses = referralStatusService.getOpenOrClosedStatusesDescriptions(criteria.openOrClosed)
    val username = criteria.username
    val pageable = criteria.pageable

    val baseSpec =
      getReferralCaseListItemSpecification(
        possibleStatuses = possibleStatuses,
        criteria = criteria,
      )

    val specWithRegions = if (userRegionNames.isEmpty()) {
      log.warn("No regions found for user: $username. Returning empty list for ReferralCaseList.")
      return PageImpl(emptyList(), pageable, 0)
    } else {
      withRegionNames(baseSpec, userRegionNames)
    }
    val crns = referralCaseListItemRepository.findAllCrns(specWithRegions)

    if (crns.isEmpty()) {
      log.warn("No CRNs found for user: $username. Returning empty list for ReferralCaseList.")
      return PageImpl(emptyList(), pageable, 0)
    }

    // Check access to every CRN in the list, not just the ones on this page, so restricted referrals
    // can go at the end of the whole list. The nDelius check takes at most 500 CRNs at a time.
    val accessibleCrns = crns.chunked(500).flatMap { userService.getAccessibleOffenders(username, it) }.toSet()
    val restrictedCrns = crns.toSet() - accessibleCrns

    // If a filter is applied then remove all restricted CRNs so information cannot be inferred
    val hiddenCrns = if (isFilterApplied(criteria)) {
      val caseReferenceNumberOrPersonName = criteria.caseReferenceNumberOrPersonName
      val hasOtherFilters = hasFiltersOtherThanSearch(criteria)
      restrictedCrns.filterNot { crn ->
        val crnMatchesSearch = !caseReferenceNumberOrPersonName.isNullOrEmpty() &&
          crn.contains(caseReferenceNumberOrPersonName, ignoreCase = true)
        crnMatchesSearch && !hasOtherFilters
      }
    } else {
      emptyList()
    }

    val caseListSpec = withCaseListOrder(excludeCrns(specWithRegions, hiddenCrns), restrictedCrns, pageable.sort)
    val caseListReferrals = referralCaseListItemRepository.findAll(caseListSpec, PageRequest.of(pageable.pageNumber, pageable.pageSize))

    return PageImpl(caseListReferrals.content, pageable, caseListReferrals.totalElements)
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
