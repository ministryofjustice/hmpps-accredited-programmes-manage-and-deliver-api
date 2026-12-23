package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event

import com.fasterxml.jackson.databind.ObjectMapper
import com.fasterxml.jackson.module.kotlin.readValue
import org.slf4j.LoggerFactory
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.model.FindAndReferReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.BUILDING_CHOICES
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.InterventionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.PersonReferenceType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SettingType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.HmppsDomainEventTypes.PROBATION_CASE_LICENCE_CONDITION_CREATED
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.HmppsDomainEventTypes.PROBATION_CASE_REQUIREMENT_CREATED
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.DomainEventsMessage
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.SQSMessage
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.toEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.FeatureFlag.CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.FeatureFlagService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ReferralService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.TelemetryService
import java.util.UUID
import kotlin.system.measureTimeMillis

/**
 * Until Find and Refer is switched off, referrals are created from both its referral created event and the probation
 * case events it creates them from. Both routes go through [ReferralService.createReferral], which returns the referral
 * if the other route has already created it.
 */
@Service
@Transactional
class ReferralCreatedHandler(
  private val objectMapper: ObjectMapper,
  private val messageHistoryRepository: MessageHistoryRepository,
  private val referralService: ReferralService,
  private val telemetryService: TelemetryService,
  private val featureFlagService: FeatureFlagService,
) {

  companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
  }

  fun handleFindAndReferEvent(sqsMessage: SQSMessage) {
    val domainEventMessage: DomainEventsMessage = objectMapper.readValue<DomainEventsMessage>(sqsMessage.message)

    if (domainEventMessage.detailUrl == null) {
      messageHistoryRepository.save(domainEventMessage.toEntity(objectMapper.writeValueAsString(domainEventMessage)))
      return log.info("Detail url is null for event with messageId: ${sqsMessage.messageId}")
    }

    val referralId = UUID.fromString(domainEventMessage.detailUrl.split("/").last())
    log.info("Received referral created event for referral id: $referralId for CRN: ${domainEventMessage.personReference.findCrn()}")

    telemetryService.logToAppInsights(
      eventName = "Probation.case-requirement.created event received",
      properties = mapOf(
        "eventType" to domainEventMessage.eventType,
        "referralId" to referralId.toString(),
        "crn" to domainEventMessage.personReference.findCrn()!!,
      ),
    )

    val savedMessage =
      messageHistoryRepository.save(domainEventMessage.toEntity(objectMapper.writeValueAsString(domainEventMessage)))

    val time = measureTimeMillis {
      val referralDetails = referralService.getFindAndReferReferralDetails(referralId)
      val savedReferral = referralService.createReferral(referralDetails)
      savedMessage.referral = savedReferral
      messageHistoryRepository.save(savedMessage)
    }

    savedMessage.msToProcess = time
    messageHistoryRepository.save(savedMessage)
  }

  fun handleProbationCaseEvent(sqsMessage: SQSMessage) {
    if (!featureFlagService.isEnabled(CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS)) {
      return log.info("Ignoring ${sqsMessage.eventType} event with messageId: ${sqsMessage.messageId} because ${CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS.key} is off")
    }

    val domainEventMessage = objectMapper.readValue<DomainEventsMessage>(sqsMessage.message)
    val additionalInformation = domainEventMessage.additionalInformation.orEmpty()
    val crn = domainEventMessage.personReference.findCrn()

    // The same filter as Find and Refer. We're sent every requirement and licence condition created in nDelius, so this
    // ignores most of them
    val (sourcedFrom, sourcedFromReference) = when (domainEventMessage.eventType) {
      PROBATION_CASE_REQUIREMENT_CREATED.value -> {
        val mainType = additionalInformation["requirementMainType"]
        val subType = additionalInformation["requirementSubType"]
        if (mainType != "Court - Accredited Programme" || subType != BUILDING_CHOICES) {
          return log.info("Ignoring requirement ${additionalInformation["requirementID"]} for CRN: $crn with main type: $mainType and sub type: $subType")
        }
        ReferralEntitySourcedFrom.REQUIREMENT to additionalInformation.getValue("requirementID").toString()
      }

      PROBATION_CASE_LICENCE_CONDITION_CREATED.value -> {
        val mainType = additionalInformation["licconditionMainType"]
        val subType = additionalInformation["licconditionSubType"]
        // nDelius has used both spellings of licence
        if (mainType !in listOf("Licence - Accredited Programme", "License - Accredited Programme") || subType != BUILDING_CHOICES) {
          return log.info("Ignoring licence condition ${additionalInformation["licconditionId"]} for CRN: $crn with main type: $mainType and sub type: $subType")
        }
        ReferralEntitySourcedFrom.LICENCE_CONDITION to additionalInformation.getValue("licconditionId").toString()
      }

      else -> throw IllegalArgumentException("Unexpected event type: ${domainEventMessage.eventType}")
    }
    requireNotNull(crn) { "No CRN in ${domainEventMessage.eventType} event with messageId: ${sqsMessage.messageId}" }

    log.info("Creating referral for $sourcedFrom $sourcedFromReference and CRN: $crn")
    val referralDetails = FindAndReferReferralDetails(
      interventionType = InterventionType.ACP,
      interventionName = BUILDING_CHOICES,
      personReference = crn,
      personReferenceType = PersonReferenceType.CRN,
      referralId = null,
      setting = SettingType.COMMUNITY,
      sourcedFromReferenceType = sourcedFrom,
      sourcedFromReference = sourcedFromReference,
      eventNumber = additionalInformation.getValue("eventNumber").toString().toInt(),
    )

    val savedMessage =
      messageHistoryRepository.save(domainEventMessage.toEntity(objectMapper.writeValueAsString(domainEventMessage)))
    val time = measureTimeMillis {
      savedMessage.referral = referralService.createReferral(referralDetails)
    }
    savedMessage.msToProcess = time
    messageHistoryRepository.save(savedMessage)
  }
}
