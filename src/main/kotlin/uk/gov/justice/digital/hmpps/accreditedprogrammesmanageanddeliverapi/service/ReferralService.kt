package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.domain.Page
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.access.AccessDeniedException
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import org.springframework.transaction.support.TransactionTemplate
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralOnProgrammeStatus
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralSentenceReferenceRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralSentenceReferenceResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralWithStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.SentenceEndDateDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.StatusUpdateResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.AttendanceHistoryResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.AttendanceHistorySession
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ldc.UpdateLdc
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toApi
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toApiWithStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.ClientResult
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.FindAndReferInterventionApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.model.FindAndReferReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.model.toReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusApiProbationDeliveryUnitWithOfficeLocations
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusCaseRequirementOrLicenceConditionResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusPersonalDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.RequirementOrLicenceConditionManager
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.probationAccessControlApi.ProbationAccessControlApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.DEFAULT_CREATED_BY_VALUE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.UNKNOWN_USER_USERNAME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.BusinessException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.NotFoundException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralCohortHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralLdcHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralReportingLocationEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralStatusHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.listener.ReferralStatusUpdateEvent
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.IntegrationActivityType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.IntegrationActivityType.GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.IntegrationActivityType.GET_PERSONAL_DETAILS_N_DELIUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.IntegrationActivityType.GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ASSESSMENT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.PROGRAMME_COMPLETE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.UserActivityType.UPDATE_REFERRAL_SENTENCE_REFERENCE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.UserActivityType.UPDATE_REFERRAL_STATUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.UserActivityType.VIEW_REFERRAL
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupMembershipRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralCohortHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralLdcHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralReportingLocationRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusTransitionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.AttendanceUtils
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.ReferralStatusUtils
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.SessionNameContext
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.SessionNameFormatter
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.formatTimeOfSession
import uk.gov.justice.hmpps.kotlin.auth.HmppsAuthenticationHolder
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.UUID

@Service
@Transactional
class ReferralService(
  private val findAndReferInterventionApiClient: FindAndReferInterventionApiClient,
  private val nDeliusIntegrationApiClient: NDeliusIntegrationApiClient,
  private val referralRepository: ReferralRepository,
  private val referralStatusDescriptionRepository: ReferralStatusDescriptionRepository,
  private val referralStatusTransitionRepository: ReferralStatusTransitionRepository,
  private val userService: UserService,
  private val cohortService: CohortService,
  private val pniService: PniService,
  private val referralStatusHistoryRepository: ReferralStatusHistoryRepository,
  private val referralLdcHistoryRepository: ReferralLdcHistoryRepository,
  private val programmeGroupMembershipRepository: ProgrammeGroupMembershipRepository,
  private val ldcService: LdcService,
  private val referralReportingLocationRepository: ReferralReportingLocationRepository,
  private val sentenceService: SentenceService,
  private val programmeGroupMembershipService: ProgrammeGroupMembershipService,
  private val sessionNameFormatter: SessionNameFormatter,
  private val referralStatusService: ReferralStatusService,
  private val referralCohortHistoryRepository: ReferralCohortHistoryRepository,
  private val telemetryService: TelemetryService,
  private val referralEventNumberResolverService: ReferralEventNumberResolverService,
  private val applicationEventPublisher: ApplicationEventPublisher,
  private val probationAccessControlApiClient: ProbationAccessControlApiClient,
  private val sessionRepository: SessionRepository,
  private val authenticationHolder: HmppsAuthenticationHolder,
  private val transactionTemplate: TransactionTemplate,
  private val nDeliusAppointmentRepository: NDeliusAppointmentRepository,
  private val messageHistoryRepository: MessageHistoryRepository,
  private val userAccessService: UserAccessService,
) {
  companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
  }

  suspend fun refreshPersonalDetailsForReferral(referralId: UUID): ReferralDetails? = coroutineScope {
    refreshPersonalDetailsForReferral(referralId, true)
  }

  suspend fun refreshPersonalDetailsForReferral(referralId: UUID, authenticateUser: Boolean): ReferralDetails? = coroutineScope {
    val referral = referralRepository.findByIdWithMemberships(referralId) ?: return@coroutineScope null

    // Check overrides BEFORE calling OASys — skip PNI entirely if both are overridden
    val cohortOverridden = cohortService.hasOverriddenCohort(referralId)
    val ldcOverridden = ldcService.hasOverriddenLdcStatus(referralId)

    val personalDetailsDeferred = async(Dispatchers.IO) {
      try {
        if (authenticateUser) {
          val userName = authenticationHolder.username ?: UNKNOWN_USER_USERNAME
          if (userAccessService.isUserExcluded(userName, referral.crn)) {
            throw AccessDeniedException("You are not authorized to view this person's details. Either contact your administrator or enter a different CRN or Prison Number")
          }
        }
        userService.getPersonalDetailsByIdentifier(referral.crn)
      } catch (ex: AccessDeniedException) {
        throw ex // Re-throw security exceptions — these must propagate as 403
      } catch (ex: Exception) {
        log.warn("Failed to fetch personal details from nDelius for CRN ${referral.crn}: ${ex.message}")
        null
      }
    }

    val resolverDeferred = async(Dispatchers.IO) {
      referralEventNumberResolverService.resolveIfEventNumberIsZero(referral)
    }

    val pniDeferred = if (!cohortOverridden || !ldcOverridden) {
      async(Dispatchers.IO) { pniService.getDailyPniCalculation(referral.crn) }
    } else {
      null
    }

    // The referral's location comes from the manager of the requirement or licence condition it was created for if
    // they're in a different region to the probation practitioner, otherwise from the probation practitioner
    val requirementOrLicenceConditionManagerDeferred = async(Dispatchers.IO) {
      try {
        val eventId = checkNotNull(referral.eventId) { "Referral has no requirement or licence condition id" }
        val response = when (checkNotNull(referral.sourcedFrom) { "Referral has no sourcedFrom" }) {
          ReferralEntitySourcedFrom.REQUIREMENT -> nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, eventId)
          ReferralEntitySourcedFrom.LICENCE_CONDITION -> nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(referral.crn, eventId)
        }
        when (response) {
          is ClientResult.Success -> response.body.manager
          is ClientResult.Failure -> response.throwException()
        }
      } catch (ex: Exception) {
        log.warn("Failed to fetch the requirement or licence condition manager for referral ${referral.id}, using the probation practitioner's location instead: ${ex.message}")
        null
      }
    }

    val pniScore = pniDeferred?.await()
    if (pniScore != null) {
      if (!ldcOverridden) {
        ldcService.updateLdcStatusForReferral(
          referral,
          UpdateLdc(pniScore.hasLdc),
          DEFAULT_CREATED_BY_VALUE,
        )
      }
      if (!cohortOverridden) {
        cohortService.updateCohortForReferral(
          referral,
          cohortService.determineOffenceCohort(pniScore),
          DEFAULT_CREATED_BY_VALUE,
        )
      }
    }

    // Sentence end date depends on resolved event number — wait for resolver first
    resolverDeferred.await()

    val sentenceEndDateDeferred = async(Dispatchers.IO) {
      try {
        sentenceService.getSentenceEndDateDetails(referral.crn, referral.eventNumber, referral.sourcedFrom)
      } catch (ex: Exception) {
        log.warn("Failed to fetch sentence end date from nDelius for CRN ${referral.crn}: ${ex.message}")
        null
      }
    }

    val personalDetails = personalDetailsDeferred.await()
    val sentenceEndDateDetails = sentenceEndDateDeferred.await()
    val requirementOrLicenceConditionManager = requirementOrLicenceConditionManagerDeferred.await()

    if (personalDetails != null) {
      updateReferralDetails(referral, personalDetails, requirementOrLicenceConditionManager, sentenceEndDateDetails)
    } else {
      // If we at least have a sentence end date but no personal details, update just the sentence
      if (sentenceEndDateDetails != null &&
        (
          sentenceEndDateDetails.expectedEndDate != referral.sentenceEndDate ||
            sentenceEndDateDetails.licenceExpiryDate != referral.licenceExpiryDate
          )
      ) {
        referral.sentenceEndDate = sentenceEndDateDetails.expectedEndDate
        referral.licenceExpiryDate = sentenceEndDateDetails.licenceExpiryDate
        referralRepository.save(referral)
      }
    }

    val referralLdc = referralLdcHistoryRepository.findTopByReferralIdOrderByCreatedAtDesc(referralId)?.hasLdc
    val latestReferralStatus = referralStatusDescriptionRepository.findMostRecentStatusByReferralId(referralId)
    val latestReferralCohort =
      referralCohortHistoryRepository.findTopByReferralIdOrderByCreatedAtDesc(referralId)?.cohort
    val allocatedGroup = programmeGroupMembershipService.getCurrentlyAllocatedGroup(referral)
    val isLAO = getLaoByCrn(referral.crn)

    if (personalDetails != null) {
      ReferralDetails.toModel(
        referral,
        personalDetails,
        referralLdc,
        latestReferralStatus,
        allocatedGroup,
        latestReferralCohort,
        isLAO,
      )
    } else {
      ReferralDetails.toModelFromStoredData(
        referral,
        referralLdc,
        latestReferralStatus,
        allocatedGroup,
        latestReferralCohort,
        isLAO,
      )
    }
  }

  fun getFindAndReferReferralDetails(referralId: UUID): FindAndReferReferralDetails = when (
    val result = findAndReferInterventionApiClient.getFindAndReferReferral(referralId = referralId)
  ) {
    is ClientResult.Success -> result.body

    is ClientResult.Failure -> {
      if (result is ClientResult.Failure.StatusCode && result.status.value() == 404) {
        log.warn("No referral found in Find and Refer for id: $referralId - ${result.getErrorMessage()}")
        throw NotFoundException("No referral details found for id: $referralId")
      }
      log.error("Failed to retrieve referral details for id: $referralId - ${result.getErrorMessage()}")
      throw BusinessException(
        "Failed to retrieve referral details for id: $referralId - ${result.getErrorMessage()} ",
        result.toException(),
      )
    }
  }

  fun createReferral(findAndReferReferralDetails: FindAndReferReferralDetails): ReferralEntity {
    // Two messages can try to create the same referral at once, for example the probation case event and Find and
    // Refer's referral created event for the same requirement. The second waits here until the first has committed, so
    // it finds the referral below rather than failing on the unique index
    referralRepository.lockReferralCreation(
      "${findAndReferReferralDetails.personReference}:${findAndReferReferralDetails.sourcedFromReference}:${findAndReferReferralDetails.sourcedFromReferenceType}",
    )

    // Check referral does not already exist in our system
    val existingReferral = referralRepository.findByCrnAndEventIdAndSourcedFrom(
      crn = findAndReferReferralDetails.personReference,
      eventId = findAndReferReferralDetails.sourcedFromReference,
      sourcedFrom = findAndReferReferralDetails.sourcedFromReferenceType,
    )
    if (existingReferral != null) {
      log.debug("Referral with eventId: ${findAndReferReferralDetails.sourcedFromReference}, CRN: ${findAndReferReferralDetails.personReference} and sourcedFrom: ${findAndReferReferralDetails.sourcedFromReference} already exists in our system.")
      return existingReferral
    }

    val pniScore = pniService.getPniCalculation(findAndReferReferralDetails.personReference)
    val sentenceEndDate = sentenceService.getSentenceEndDateDetails(
      findAndReferReferralDetails.personReference,
      findAndReferReferralDetails.eventNumber,
      findAndReferReferralDetails.sourcedFromReferenceType,
    )

    val cohort = cohortService.determineOffenceCohort(pniScore)
    val hasLdc = pniScore.hasLdc

    val awaitingAssessmentStatusDescription =
      referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)

    val personalDetails: NDeliusPersonalDetails? = getPersonalDetails(findAndReferReferralDetails.personReference)

    val referralEntity = findAndReferReferralDetails.toReferralEntity(
      statusHistories = mutableListOf(),
      cohortHistories = mutableSetOf(),
      personalDetails = personalDetails,
      sentenceEndDateDetails = sentenceEndDate,
    )

    log.info("Inserting referral for Intervention: '${referralEntity.interventionName}' and Crn: '${referralEntity.crn}' with cohort: $cohort")
    val referral = referralRepository.save(referralEntity)

    val statusHistoryEntity = ReferralStatusHistoryEntity(
      referral = referral,
      referralStatusDescription = awaitingAssessmentStatusDescription!!,
      startDate = LocalDateTime.now(),
      additionalDetails = null,
      createdBy = DEFAULT_CREATED_BY_VALUE,
    )
    referralEntity.statusHistories = mutableListOf(statusHistoryEntity)
    log.info("Inserting the default ReferralStatusHistory row for newly created Referral with id ${referral.id!!}")

    val referralCohortHistories =
      mutableSetOf(
        ReferralCohortHistoryEntity(
          referral = referralEntity,
          cohort = cohort,
          createdBy = DEFAULT_CREATED_BY_VALUE,
        ),
      )
    referralEntity.referralCohortHistories = referralCohortHistories

    val referralLdcHistories =
      mutableSetOf(
        ReferralLdcHistoryEntity(
          hasLdc = hasLdc,
          referral = referralEntity,
          createdBy = DEFAULT_CREATED_BY_VALUE,
        ),
      )
    referralEntity.referralLdcHistories = referralLdcHistories

    personalDetails?.let {
      // The referral's location comes from the manager of the requirement or licence condition it was created for if
      // they're in a different region to the probation practitioner, otherwise from the probation practitioner
      val requirementOrLicenceConditionManager = try {
        val crn = findAndReferReferralDetails.personReference
        val eventId = findAndReferReferralDetails.sourcedFromReference
        val response = when (findAndReferReferralDetails.sourcedFromReferenceType) {
          ReferralEntitySourcedFrom.REQUIREMENT -> nDeliusIntegrationApiClient.getRequirementManagerDetails(crn, eventId)
          ReferralEntitySourcedFrom.LICENCE_CONDITION -> nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(crn, eventId)
        }
        when (response) {
          is ClientResult.Success -> response.body.manager
          is ClientResult.Failure -> response.throwException()
        }
      } catch (ex: Exception) {
        log.warn("Failed to fetch the requirement or licence condition manager for referral ${referral.id}, using the probation practitioner's location instead: ${ex.message}")
        null
      }
      val managerInDifferentRegion = requirementOrLicenceConditionManager?.takeIf { it.region.code != personalDetails.region.code }

      val referralReportingLocation = ReferralReportingLocationEntity(
        referral = referral,
        pduName = managerInDifferentRegion?.probationDeliveryUnit?.description ?: personalDetails.probationDeliveryUnit.description,
        reportingTeam = managerInDifferentRegion?.team?.description ?: personalDetails.team.description,
        regionName = managerInDifferentRegion?.region?.description ?: personalDetails.region.description,
      )
      referralReportingLocationRepository.save(referralReportingLocation)
      referralEntity.referralReportingLocation = referralReportingLocation
    }

    log.info("Inserting referral for Intervention: '${referralEntity.interventionName}' and Crn: '${referralEntity.crn}' with cohort: $cohort and Ldc status: '$hasLdc'")
    val savedReferral = referralRepository.save(referralEntity)
    applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(savedReferral.id!!))

    return savedReferral
  }

  /**
   * Updates the case reference number (CRN) of all referrals associated with the given current CRN to the new CRN.
   *
   * @param currentCaseReferenceNumber The current CRN associated with the referrals that need to be updated.
   * @param newCaseReferenceNumber The new CRN to replace the current CRN in the referrals.
   */
  fun updateReferralCaseReferenceNumber(currentCaseReferenceNumber: String, newCaseReferenceNumber: String) {
    val referrals = referralRepository.findByCrn(currentCaseReferenceNumber)

    if (referrals.isEmpty()) {
      log.info("updateReferralCaseReferenceNumber: no referrals found for case reference number: $currentCaseReferenceNumber — nothing to update")
      return
    }

    referrals.forEach { referral ->
      referral.crn = newCaseReferenceNumber
    }

    referralRepository.saveAll(referrals)
  }

  /**
   * Deletes all referrals associated with the given case reference number that are missing in NDelius.
   *
   * @param caseReferenceNumber The unique case reference number used to find and delete the associated referrals.
   */
  fun deleteReferralByCaseReferenceNumber(caseReferenceNumber: String) {
    val referrals = referralRepository.findByCrn(caseReferenceNumber)

    if (referrals.isEmpty()) {
      log.info("deleteReferralByCaseReferenceNumber: no referrals found for case reference number: $caseReferenceNumber — nothing to delete")
      return
    }

    referrals.forEach { referral ->
      if (referral.sourcedFrom != null &&
        referral.sourcedFrom == ReferralEntitySourcedFrom.REQUIREMENT &&
        !referral.eventId.isNullOrBlank()
      ) {
        deleteSourcedFromRequirementReferral(referral)
      } else {
        if (referral.sourcedFrom != null &&
          referral.sourcedFrom == ReferralEntitySourcedFrom.LICENCE_CONDITION &&
          referral.eventId != null
        ) {
          deleteSourcedFromLicenceConditionReferral(referral)
        } else {
          log.warn("Referral with id ${referral.id} has an invalid sourcedFrom value: ${referral.sourcedFrom} and/or eventId value: ${referral.eventId}")
        }
      }
    }
  }

  fun getReferralById(referralId: UUID): ReferralEntity {
    val referralEntity = referralRepository.findByIdOrNull(referralId) ?: let {
      log.error("Referral with id $referralId does not exist in database")
      throw NotFoundException("No Referral found for id: $referralId")
    }
    telemetryService.logToAppInsights(
      referralEntity = referralEntity,
      eventName = "Referral.get.success",
      activityType = VIEW_REFERRAL.name,
      toReferralStatusId = null,
      appliedBy = null,
    )

    return referralEntity
  }

  /**
   * Retrieves a paginated list of ReferralEntity objects that have an updatedAt timestamp
   * earlier than the specified date and time.
   *
   * @param updatedAtBefore The cutoff date and time; only entities updated before this timestamp will be included.
   * @param pageable The pagination information for the query, including page number and page size.
   * @return A paginated list of ReferralEntity objects meeting the criteria.
   */
  fun findAllByUpdatedAtBefore(updatedAtBefore: LocalDateTime, pageable: Pageable): Page<ReferralEntity> = referralRepository.findAllByUpdatedAtBefore(updatedAtBefore, pageable)

  private fun getReferralAndEnsureSourcedFrom(referralId: UUID): ReferralEntity {
    log.info("getReferralAndEnsureSourcedFrom for $referralId")
    val referral = getReferralById(referralId)

    if (referral.eventId.isNullOrEmpty()) {
      log.error("Referral with id $referralId does not have an eventId")
      throw NotFoundException("Referral with id: $referralId exists, but has no eventId")
    }

    if (referral.sourcedFrom !== null) {
      log.info("Referral with id $referralId exists in database, and already has a sourcedFrom")
      return referral
    }

    when (nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, referral.eventId!!)) {
      is ClientResult.Success -> {
        log.info("Referral with id ${referral.id} appears to be sourced from a Requirement, saving Entity and continuing...")
        referral.sourcedFrom = ReferralEntitySourcedFrom.REQUIREMENT
        referralRepository.save(referral)
        telemetryService.logToAppInsights(
          "${GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.eventName}.success",
          GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.name,
          "success",
        )

        return referral
      }

      else -> {
        log.info("Referral does not appear to come from Requirement, going to attempt to find a Licence Condition")
        telemetryService.logToAppInsights(
          "${GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.eventName}.failure",
          GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.name,
          "failure",
        )
      }
    }

    when (nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(referral.crn, referral.eventId!!)) {
      is ClientResult.Success -> {
        log.info("Referral with id ${referral.id} appears to be sourced from a LicenceCondition, saving Entity and continuing...")
        referral.sourcedFrom = ReferralEntitySourcedFrom.LICENCE_CONDITION
        referralRepository.save(referral)
        telemetryService.logToAppInsights(
          "${GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.eventName}.success",
          GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.name,
          "success",
        )

        return referral
      }

      else -> {
        log.info("Referral does not appear to come from Licence Condition, going to return null")
        telemetryService.logToAppInsights(
          "${GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.eventName}.failure",
          GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.name,
          "failure",
        )
        throw NotFoundException("No LicenceCondition or Requirement found with id ${referral.eventId}")
      }
    }
  }

  private fun getRetRequirementOrLicenceCondition(referral: ReferralEntity): NDeliusCaseRequirementOrLicenceConditionResponse? {
    val referralIdString = referral.id.toString()
    val referralSourcedFrom = referral.sourcedFrom!!
    val eventId = referral.eventId!!

    if (referralSourcedFrom == ReferralEntitySourcedFrom.REQUIREMENT) {
      when (
        val response =
          nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, eventId)
      ) {
        is ClientResult.Success -> {
          log.info("...success! Found a Requirement for referral with ID: $referralIdString")
          telemetryService.logToAppInsights(
            "${GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.eventName}.success",
            GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.name,
            "success",
          )

          return response.body
        }

        else -> {
          log.error("...failure, encountered an error while fetching Requirement for Referral with ID: $referralIdString from nDelius Integration API")
          telemetryService.logToAppInsights(
            "${GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.eventName}.failure",
            GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS.name,
            "failure",
          )
          throw NotFoundException("Could not fetch a Requirement with ID $referralIdString, for Referral with ID: $referralIdString")
        }
      }
    } else if (referralSourcedFrom == ReferralEntitySourcedFrom.LICENCE_CONDITION) {
      log.info("...attempting to retrieve a Licence Condition for Referral with ID: $referralIdString")

      when (val response = nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(referral.crn, eventId)) {
        is ClientResult.Success -> {
          log.info("...success! Found a Licence Condition for referral with ID: $referralIdString")
          telemetryService.logToAppInsights(
            "${GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.eventName}.success",
            GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.name,
            "success",
          )

          return response.body
        }

        else -> {
          log.error("...failure, neither a Requirement or Licence Condition returned for Referral with ID $referralIdString")
          telemetryService.logToAppInsights(
            "${GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.eventName}.failure",
            GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS.name,
            "failure",
          )

          return null
        }
      }
    }

    log.info("Referral is neither sourced from Requirement or Licence Condition")
    return null
  }

  fun attemptToFindManagerForReferral(referralId: UUID): RequirementOrLicenceConditionManager? {
    val referral = this.getReferralAndEnsureSourcedFrom(referralId)

    val managerResponse = this.getRetRequirementOrLicenceCondition(referral) ?: return null

    return managerResponse.manager
  }

  fun attemptToFindNonPrimaryPdusForReferral(referralId: UUID): List<NDeliusApiProbationDeliveryUnitWithOfficeLocations>? {
    val referral = this.getReferralAndEnsureSourcedFrom(referralId)

    val nDeliusApiResponse = this.getRetRequirementOrLicenceCondition(referral) ?: return null

    return nDeliusApiResponse.probationDeliveryUnits
  }

  fun updateReferralSentenceReference(
    referralId: UUID,
    referralSentenceReferenceRequest: ReferralSentenceReferenceRequest,
    username: String,
  ): ReferralSentenceReferenceResponse {
    val referralEntity = getReferralById(referralId)
    val fromSourcedFromName = referralEntity.sourcedFrom?.name
    val fromEventId = referralEntity.eventId
    referralEntity.sourcedFrom = referralSentenceReferenceRequest.sourcedFrom
    referralEntity.eventId = referralSentenceReferenceRequest.eventId
    val conflictErrorMessage = "Cannot repoint referral: the supplied " +
      "${referralSentenceReferenceRequest.sourcedFrom} id ${referralSentenceReferenceRequest.eventId} does not exist " +
      "in nDelius for CRN ${referralEntity.crn}. Confirm the live id with the integration team and retry."
    programmeGroupMembershipService.validateReferralSentenceDataExistsInNDelius(referralEntity, conflictErrorMessage)
    val updatedReferralEntity = referralRepository.save(referralEntity)
    telemetryService.logToAppInsights(
      referralEntity = referralEntity,
      eventName = "Referral.admin-repoint-sentence-reference.applied.success",
      activityType = UPDATE_REFERRAL_SENTENCE_REFERENCE.name,
      fromSourcedFromName = fromSourcedFromName,
      fromEventId = fromEventId,
      referralSentenceReferenceRequest = referralSentenceReferenceRequest,
      appliedBy = username,
    )

    val message =
      "Referral with ID: ${updatedReferralEntity.id} now has the sourceFrom: ${updatedReferralEntity.sourcedFrom?.name} and eventId: ${updatedReferralEntity.eventId}."

    return ReferralSentenceReferenceResponse(
      message = message,
    )
  }

  fun updateStatus(
    referral: ReferralEntity,
    referralStatusDescriptionId: UUID,
    additionalDetails: String? = null,
    createdBy: String,
    forceUpdate: Boolean = false,
  ): StatusUpdateResponse {
    val incomingReferralStatusDescription =
      referralStatusDescriptionRepository.findByIdOrNull(referralStatusDescriptionId)

    if (incomingReferralStatusDescription == null) {
      log.warn("Unable to find Referral Status Description with ID $referralStatusDescriptionId")
      throw NotFoundException("Unable to find Referral Status Description with ID $referralStatusDescriptionId")
    }

    val currentReferralStatusHistory =
      referralStatusHistoryRepository.findFirstByReferralIdOrderByCreatedAtDesc(referral.id!!)

    if (currentReferralStatusHistory == null) {
      log.error("Referral with id ${referral.id} does not have a current status history")
      throw BusinessException("Referral with id ${referral.id} does not have a current status history")
    }

    val currentDescription = currentReferralStatusHistory.referralStatusDescription
    val transition = referralStatusTransitionRepository.findByFromStatusIdAndToStatusId(
      currentDescription.id,
      incomingReferralStatusDescription.id,
    )

    // Guard against invalid transitions (e.g. Scheduled -> Programme complete) that the
    // frontend should never send. Without this check the requested status was being saved
    // verbatim, allowing referrals to jump into states they cannot reach via the UI.
    // Admin/support flows can set force = true to deliberately apply a normally-invalid transition.
    if (!forceUpdate && transition == null && currentDescription.id != incomingReferralStatusDescription.id) {
      throw BusinessException(
        "Invalid referral status transition: '${currentDescription.referralStatusType.displayName}' -> '${incomingReferralStatusDescription.referralStatusType.displayName}'",
      )
    }

    var message = "${referral.personForename} ${referral.personSurname}'s referral status is now ${
      ReferralStatusUtils.formatStatus(incomingReferralStatusDescription.referralStatusType.displayName)
    }."
    val activeGroupMembership = programmeGroupMembershipService.getCurrentlyAllocatedGroup(referral)

    if (
      (transition == null || !transition.isContinuing) &&
      activeGroupMembership != null
    ) {
      programmeGroupMembershipService.deleteGroupMembershipForReferralAndGroup(
        referral,
        activeGroupMembership.programmeGroup,
        createdBy,
      )
      if (incomingReferralStatusDescription.referralStatusType != PROGRAMME_COMPLETE) {
        message =
          "${referral.personForename} ${referral.personSurname}'s referral status is now ${
            ReferralStatusUtils.formatStatus(
              incomingReferralStatusDescription.referralStatusType.displayName,
            )
          }. They have been removed from group ${activeGroupMembership.programmeGroup.code}."
      }
    }

    val user = userService.getUserByUsernameOrNull(createdBy)

    val historyEntry = referralStatusHistoryRepository.save(
      ReferralStatusHistoryEntity(
        referral = referral,
        referralStatusDescription = incomingReferralStatusDescription,
        additionalDetails = additionalDetails,
        createdBy = createdBy,
        createdByFullName = user?.name,
      ),
    )

    applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(referral.id!!))

    // If status changed to "Programme complete", check if completion event should be published
    if (incomingReferralStatusDescription.referralStatusType == PROGRAMME_COMPLETE) {
      referralStatusService.checkAndPublishCompletionEvent(referral.id!!)
    }
    telemetryService.logToAppInsights(
      referralEntity = referral,
      eventName = "Referral.update-status.success",
      activityType = UPDATE_REFERRAL_STATUS.name,
      toReferralStatusId = null,
      appliedBy = null,
    )

    return StatusUpdateResponse(
      referralStatusHistory = historyEntry.toApi(),
      message = message,
    )
  }

  fun getStatusHistory(referralId: UUID): List<ReferralStatusHistory> = referralStatusHistoryRepository.findAllByReferralId(referralId).sortedBy { it.createdAt }.map { it.toApi() }

  private fun updateReferralDetails(
    referral: ReferralEntity,
    personalDetails: NDeliusPersonalDetails,
    requirementOrLicenceConditionManager: RequirementOrLicenceConditionManager?,
    sentenceEndDateDetails: SentenceEndDateDetails?,
  ) {
    // Only use the manager's location if they're in a different region to the probation practitioner
    val managerInDifferentRegion = requirementOrLicenceConditionManager?.takeIf { it.region.code != personalDetails.region.code }
    val pduDescription = managerInDifferentRegion?.probationDeliveryUnit?.description ?: personalDetails.probationDeliveryUnit.description
    val teamDescription = managerInDifferentRegion?.team?.description ?: personalDetails.team.description
    val regionDescription = managerInDifferentRegion?.region?.description ?: personalDetails.region.description

    // If there is already a row in the db then update it otherwise create a new one
    val referralReportingLocation = referralReportingLocationRepository.findByReferralId(referral.id)
      ?.apply {
        pduName = pduDescription
        reportingTeam = teamDescription
        regionName = regionDescription
      }
      ?: ReferralReportingLocationEntity(
        referral = referral,
        pduName = pduDescription,
        reportingTeam = teamDescription,
        regionName = regionDescription,
      )

    val savedEntity = referralReportingLocationRepository.save(referralReportingLocation)
    // Update our referral entity with details fetched from nDelius
    referral.referralReportingLocation = savedEntity
    referral.personForename = personalDetails.name.forename
    referral.personSurname = personalDetails.name.surname
    referral.personMiddleNames = personalDetails.name.middleNames
    referral.sex = personalDetails.sex.description
    referral.dateOfBirth = personalDetails.dateOfBirth.toLocalDate()
    sentenceEndDateDetails?.let {
      referral.sentenceEndDate = it.expectedEndDate
      referral.licenceExpiryDate = it.licenceExpiryDate
    }
    referralRepository.save(referral)
  }

  fun getCurrentStatusHistory(referral: ReferralEntity): ReferralStatusHistoryEntity? = referral.statusHistories.maxByOrNull { it.createdAt }

  fun getAttendanceHistory(referralId: UUID): AttendanceHistoryResponse {
    val referral = referralRepository.findByIdOrNull(referralId)
      ?: throw NotFoundException("Referral with id $referralId not found")

    val currentMembership = programmeGroupMembershipRepository.findCurrentGroupByReferralId(referralId)
    val allMemberships = programmeGroupMembershipRepository.findAllByReferralIdWithAttendances(referralId)
    val sessionsByGroupId = sessionRepository.findAllByProgrammeGroupIdIn(
      allMemberships.map { it.programmeGroup.id!! },
    ).groupBy { it.programmeGroup.id!! }
    // Attendances are looked up across all memberships (not just the one a session came from) so that a session isn't
    // wrongly shown as unattended if the attendance was recorded against a different membership row for the same
    // referral/group (e.g. referral removed and re-added to the same group).
    val allAttendances = allMemberships.flatMap { it.attendances }

    val sessions = allMemberships
      .flatMap { membership ->
        sessionsByGroupId[membership.programmeGroup.id]
          .orEmpty()
          .filter { session ->
            session.endsAt.isBefore(LocalDateTime.now()) &&
              session.attendees.any { it.referral.id == referralId }
          }
          .map { session ->
            // Get the latest attendance result for each session as we currently add a new record rather than updating the existing one.
            val latestAttendance = allAttendances
              .filter { it.session.id == session.id }
              .maxByOrNull { it.createdAt }

            AttendanceHistorySession(
              sessionId = session.id!!,
              sessionName = sessionNameFormatter.format(session, SessionNameContext.AttendanceHistory),
              groupId = membership.programmeGroup.id,
              groupCode = membership.programmeGroup.code,
              popName = PersonName(
                forename = referral.personForename,
                surname = referral.personSurname,
                middleNames = referral.personMiddleNames,
              ),
              date = session.startsAt.format(DateTimeFormatter.ofPattern("d MMMM yyyy")),
              unformattedDate = session.startsAt,
              time = formatTimeOfSession(session.startsAt.toLocalTime(), session.endsAt.toLocalTime()),
              timeWithCapitalisedMidday = formatTimeOfSession(
                session.startsAt.toLocalTime(),
                session.endsAt.toLocalTime(),
                capitaliseMidday = true,
              ),
              attendanceStatus = AttendanceUtils.getAttendanceTextFromOutcome(
                attendanceOutcomeCode = latestAttendance?.outcomeType?.code,
                attendanceOutcomeDescription = latestAttendance?.outcomeType?.description,
              ),
              hasNotes = latestAttendance?.notesHistory?.isNotEmpty() == true,
              isCatchup = session.isCatchup,
            )
          }
      }
      // Deduplicate sessions that appear across multiple group memberships (e.g. referral removed and re-added to the same group).
      .distinctBy { it.sessionId }
      .sortedBy { it.unformattedDate }

    return AttendanceHistoryResponse(
      popName = PersonName(
        forename = referral.personForename,
        surname = referral.personSurname,
        middleNames = referral.personMiddleNames,
      ),
      currentlyAllocatedGroupCode = currentMembership?.programmeGroup?.code,
      currentlyAllocatedGroupId = currentMembership?.programmeGroup?.id,
      referralCreatedBy = referral.createdBy,
      attendanceHistory = sessions,
    )
  }

  fun getReferralOnProgrammeStatus(crn: String): ReferralOnProgrammeStatus? {
    val referral = referralRepository.findMostRecentByCrn(crn)

    return referral?.let {
      val currentStatus =
        it.statusHistories.maxByOrNull { history -> history.createdAt }?.referralStatusDescription?.referralStatusType?.displayName
          ?: "Unknown"
      ReferralOnProgrammeStatus(
        referralId = it.id!!,
        crn = it.crn,
        sentenceType = it.sourcedFrom,
        eventId = it.eventId,
        eventNumber = it.eventNumber,
        currentStatus = currentStatus,
        isOnProgramme = currentStatus == "On programme",
      )
    }
  }

//  @Transactional(readOnly = true)
  fun getReferralsWithStatusHistoryByCrn(crn: String): List<ReferralWithStatusHistory> {
    val referrals = referralRepository.findByCrn(crn)
    if (referrals.isEmpty()) {
      throw NotFoundException("No referrals found for CRN $crn")
    }
    return referrals.map { it.toApiWithStatusHistory() }
  }

  private fun getPersonalDetails(crn: String) = when (val result = nDeliusIntegrationApiClient.getPersonalDetails(crn)) {
    is ClientResult.Success -> {
      telemetryService.logToAppInsights(
        "${GET_PERSONAL_DETAILS_N_DELIUS.eventName}.success",
        GET_PERSONAL_DETAILS_N_DELIUS.name,
        "success",
      )

      result.body
    }

    else -> {
      log.warn("Failure to retrieve personal details from nDelius for crn: $crn")
      telemetryService.logToAppInsights(
        "${GET_PERSONAL_DETAILS_N_DELIUS.eventName}.failure",
        GET_PERSONAL_DETAILS_N_DELIUS.name,
        "failure",
      )

      null
    }
  }

  private fun getLaoByCrn(crn: String): Boolean = when (val response = probationAccessControlApiClient.getCaseAccessByCrn(crn)) {
    is ClientResult.Success -> response.body.excludedFrom.isNotEmpty() || response.body.restrictedTo.isNotEmpty()
    is ClientResult.Failure -> throw response.toException()
  }

  private fun deleteSourcedFromLicenceConditionReferral(referral: ReferralEntity) {
    val caseReferenceNumber = referral.crn
    val licenceConditionId = referral.eventId
    val response =
      nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(caseReferenceNumber, licenceConditionId!!)
    deleteReferralByNDeliusCaseRequirementOrLicenceConditionResponse(
      referral,
      response,
      caseReferenceNumber,
      licenceConditionId,
      GET_LICENCE_CONDITION_MANAGER_DETAILS_N_DELIUS,
    )
  }

  private fun deleteSourcedFromRequirementReferral(referral: ReferralEntity) {
    val caseReferenceNumber = referral.crn
    val requirementEventId = referral.eventId
    val response = nDeliusIntegrationApiClient.getRequirementManagerDetails(caseReferenceNumber, requirementEventId!!)
    deleteReferralByNDeliusCaseRequirementOrLicenceConditionResponse(
      referral,
      response,
      caseReferenceNumber,
      requirementEventId,
      GET_REQUIREMENT_MANAGER_DETAILS_N_DELIUS,
    )
  }

  private fun deleteReferralByNDeliusCaseRequirementOrLicenceConditionResponse(
    referral: ReferralEntity,
    response: ClientResult<NDeliusCaseRequirementOrLicenceConditionResponse>,
    caseReferenceNumber: String,
    eventId: String,
    integrationActivityType: IntegrationActivityType,
  ) {
    when (response) {
      is ClientResult.Failure.StatusCode -> {
        if (response.status.value() == HttpStatus.NOT_FOUND.value()) {
          log.info("Deleting referral ${referral.id}...")
          transactionTemplate.execute {
            nDeliusAppointmentRepository.deleteByReferral(referral)
            messageHistoryRepository.deleteByReferral(referral)
            referralRepository.delete(referral)
          }
        } else {
          log.warn("Failure to retrieve manager details for crn : $caseReferenceNumber and eventId: $eventId (generic failure)")
          telemetryService.logToAppInsights(
            eventName = "${integrationActivityType.eventName}.failure",
            integrationActionType = integrationActivityType.name,
            outcome = "failure",
          )
          throw BusinessException(
            "Failed to retrieve manager details for caseReferenceNumber: $caseReferenceNumber and eventId: $eventId - ${response.getErrorMessage()} ",
            response.toException(),
          )
        }
      }

      else -> {
        log.info("deleteReferralByNDeliusCaseRequirementOrLicenceConditionResponse: manager details found for referral case reference number: $caseReferenceNumber and eventId: $eventId in NDelius — nothing to delete")
        telemetryService.logToAppInsights(
          eventName = "${integrationActivityType.eventName}.success",
          integrationActionType = integrationActivityType.name,
          outcome = "success",
        )
      }
    }
  }
}
