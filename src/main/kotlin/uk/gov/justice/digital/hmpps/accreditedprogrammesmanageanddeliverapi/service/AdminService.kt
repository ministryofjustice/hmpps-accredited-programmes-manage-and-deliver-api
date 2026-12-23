package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.support.TransactionTemplate
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.StatusUpdateResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.ClientResult
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.model.FindAndReferReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.DEFAULT_CREATED_BY_VALUE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.ConflictException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.PersonReferenceType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.UserActivityType.UPDATE_REFERRAL_STATUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.create.CreateReferralStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import java.time.LocalDateTime
import java.util.UUID

data class RefreshPersonalDetailsResult(
  val successIds: List<UUID> = emptyList(),
  val notFoundIds: List<UUID> = emptyList(),
  val failureIds: List<UUID> = emptyList(),
)

/**
 * Service for dev-facing operations.
 *
 * This service handles long-running administrative tasks such as refreshing
 * personal details for referrals in bulk.
 */
@Service
class AdminService(
  private val referralRepository: ReferralRepository,
  private val referralService: ReferralService,
  private val sentenceService: SentenceService,
  private val nDeliusIntegrationApiClient: NDeliusIntegrationApiClient,
  private val pniService: PniService,
  private val nDeliusAppointmentRepository: NDeliusAppointmentRepository,
  private val transactionTemplate: TransactionTemplate,
  private val messageHistoryRepository: MessageHistoryRepository,
  private val telemetryService: TelemetryService,
) {
  private val log = LoggerFactory.getLogger(this::class.java)

  /**
   * Refreshes personal details for the specified referrals.
   *
   * This method is designed to run as a long-running process after the HTTP response
   * has been sent to the client.
   *
   * @param referralIds List of referral UUIDs to refresh personal details for
   */
  suspend fun refreshPersonalDetailsForReferrals(referralIds: List<UUID>): RefreshPersonalDetailsResult {
    log.info("Starting refresh of personal details for {} referrals", referralIds.size)
    val successIds: MutableList<UUID> = mutableListOf()
    val notFoundIds: MutableList<UUID> = mutableListOf()
    val failureIds: MutableList<UUID> = mutableListOf()

    referralIds.forEachIndexed { index, id ->
      log.info("[{}/{}] Refreshing Personal Details for Referral with id {}...", index + 1, referralIds.size, id)
      try {
        val refreshedReferral = referralService.refreshPersonalDetailsForReferral(id)

        if (refreshedReferral != null) {
          log.info("[Referral $id]...success!")
          successIds.add(id)
        } else {
          log.warn("[Referral $id]...failure: referral not found")
          notFoundIds.add(id)
        }
      } catch (e: Exception) {
        log.error("[Referral $id]...failure: ${e.message})")
        failureIds.add(id)
      }
    }

    return RefreshPersonalDetailsResult(
      successIds,
      notFoundIds,
      failureIds,
    )
  }

  /**
   * Refreshes personal details for all referrals in the system.
   *
   * This method is designed to run as a long-running process after the HTTP response
   * has been sent to the client.
   */
  suspend fun refreshPersonalDetailsForAllReferrals() {
    log.info("Starting refresh of personal details for all referrals")
    val ids = referralRepository.getAllIds()
    refreshPersonalDetailsForReferrals(ids)
  }

  /**
   * This method is intended on cleaning up referrals in dev that have no information in Ndelius or Oasys.
   * It processes referrals that have no 'sex' or 'sentence_end_date' in the referral table as these are values fetched by Ndelius and Oasys respectively.
   *
   * It is designed to run as a long-running process after the HTTP response
   * has been sent to the client.
   */

  fun cleanUpReferralsWithNoDeliusOrOasysData() {
    val cutoff = LocalDateTime.now()
    val referrals = referralRepository.findAllByCreatedAtBefore(cutoff)

    log.info("Found {} referrals", referrals.size)

    val results = referrals.mapIndexed { index, referral ->
      log.info("[{}/{}] Processing referral {}", index + 1, referrals.size, referral.id)

      val personalDetails = when (nDeliusIntegrationApiClient.getPersonalDetails(referral.crn)) {
        is ClientResult.Success -> true
        is ClientResult.Failure -> false
      }
      if (!personalDetails) {
        log.info("Missing NDelius personal details for crn ${referral.crn}. Deleting referral ${referral.id}...")
        deleteReferralAndDependents(referral)
        return@mapIndexed ProcessingResult.DELETED
      }
      val sentenceEndDateDetails = try {
        sentenceService.getSentenceEndDateDetails(
          referral.crn,
          referral.eventNumber,
          referral.sourcedFrom,
        )
      } catch (e: Exception) {
        log.info(
          "Error or 404 while fetching sentence end date for crn ${referral.crn}. Deleting referral ${referral.id}... : ${e.message}",
        )
        null
      }

      if (sentenceEndDateDetails?.expectedEndDate == null) {
        log.info("Missing sentence end date for crn ${referral.crn}. Deleting referral ${referral.id}...")
        deleteReferralAndDependents(referral)
        return@mapIndexed ProcessingResult.DELETED
      }

      val pni = try {
        pniService.getPniCalculation(referral.crn)
      } catch (_: Exception) {
        log.info("Failure to retrieve PNI score for crn : ${referral.crn}")
        null
      }

      if (pni == null) {
        log.info("Missing pni for crn ${referral.crn}. Deleting referral ${referral.id}...")
        deleteReferralAndDependents(referral)
        return@mapIndexed ProcessingResult.DELETED
      }

      ProcessingResult.SKIPPED
    }

    val summary = results.groupingBy { it }.eachCount()
    log.info(
      "Cleanup completed. Total: {}, Deleted: {}, Skipped: {}",
      results.size,
      summary[ProcessingResult.DELETED] ?: 0,
      summary[ProcessingResult.SKIPPED] ?: 0,
    )
  }

  /**
   * Force-updates a referral's status, bypassing the transition validation enforced by the
   * normal [ReferralService.updateStatus] path.
   *
   * Intended for admin/support use only - e.g. correcting a referral whose status is out of
   * sync with nDelius - where a normally-invalid transition must be applied deliberately. All
   * other side effects of a status update (group membership cleanup, events, history) still occur.
   *
   * The change is recorded as [DEFAULT_CREATED_BY_VALUE] rather than the support user, so nDelius records the
   * status change contact against the person's probation practitioner (see
   * [ReferralStatusService.getStatusChangeDetailsForReferral]). The support user is kept in the telemetry event.
   */
  fun forceUpdateStatus(
    referralId: UUID,
    createReferralStatusHistory: CreateReferralStatusHistory,
    appliedBy: String,
  ): StatusUpdateResponse {
    val referralEntity = referralService.getReferralById(referralId)

    val statusUpdateResponse = referralService.updateStatus(
      referralEntity,
      createReferralStatusHistory.referralStatusDescriptionId,
      createReferralStatusHistory.additionalDetails,
      DEFAULT_CREATED_BY_VALUE,
      forceUpdate = true,
    )
    telemetryService.logToAppInsights(
      referralEntity,
      "Referral.admin-update-status.success",
      UPDATE_REFERRAL_STATUS.name,
      createReferralStatusHistory.referralStatusDescriptionId,
      appliedBy,
    )

    return statusUpdateResponse
  }

  /**
   * Recreates a referral that is missing from our system, e.g. deleted by accident or missed during the migration.
   *
   * Unlike the referral created domain event flow, this rejects referrals that already exist rather than
   * returning the existing referral, and only accepts referrals with a CRN person reference.
   */
  fun createMissingReferral(findAndReferReferralDetails: FindAndReferReferralDetails): ReferralEntity {
    require(findAndReferReferralDetails.personReferenceType == PersonReferenceType.CRN) {
      "Person reference type must be ${PersonReferenceType.CRN} but was ${findAndReferReferralDetails.personReferenceType}"
    }

    val existingReferral = referralRepository.findByCrnAndEventIdAndSourcedFrom(
      crn = findAndReferReferralDetails.personReference,
      eventId = findAndReferReferralDetails.sourcedFromReference,
      sourcedFrom = findAndReferReferralDetails.sourcedFromReferenceType,
    )
    if (existingReferral != null) {
      throw ConflictException(
        "Referral already exists with id: ${existingReferral.id} for CRN: ${findAndReferReferralDetails.personReference}, " +
          "sourced from reference: ${findAndReferReferralDetails.sourcedFromReference} and sourced from type: ${findAndReferReferralDetails.sourcedFromReferenceType}",
      )
    }

    return referralService.createReferral(findAndReferReferralDetails)
  }

  private fun deleteReferralAndDependents(referral: ReferralEntity) {
    log.info("Deleting referral ${referral.id}...")
    transactionTemplate.execute {
      nDeliusAppointmentRepository.deleteByReferral(referral)
      messageHistoryRepository.deleteByReferral(referral)
      referralRepository.delete(referral)
    }
  }

  private enum class ProcessingResult {
    SKIPPED,
    DELETED,
  }
}
