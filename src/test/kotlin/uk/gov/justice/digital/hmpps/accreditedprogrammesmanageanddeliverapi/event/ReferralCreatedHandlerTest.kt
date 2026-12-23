package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event

import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule
import com.fasterxml.jackson.module.kotlin.jacksonMapperBuilder
import io.mockk.every
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.ValueSource
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.model.FindAndReferReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomCrn
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.MessageHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.InterventionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.PersonReferenceType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SettingType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.MessageAttributes
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.PersonReference
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.SQSMessage
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.DomainEventsMessageFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.FeatureFlag.CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.FeatureFlagService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ReferralService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.TelemetryService
import java.util.UUID

class ReferralCreatedHandlerTest {

  private val objectMapper = jacksonMapperBuilder().addModule(JavaTimeModule()).build()
  private val messageHistoryRepository: MessageHistoryRepository = mockk()
  private val referralService: ReferralService = mockk()
  private val telemetryService: TelemetryService = mockk()
  private val featureFlagService: FeatureFlagService = mockk()

  private val handler = ReferralCreatedHandler(
    objectMapper = objectMapper,
    messageHistoryRepository = messageHistoryRepository,
    referralService = referralService,
    telemetryService = telemetryService,
    featureFlagService = featureFlagService,
  )

  private val crn = randomCrn()
  private val referral = ReferralEntityFactory().produce()

  // As nDelius sends it, with every value as a string
  private val buildingChoicesRequirement = mapOf(
    "requirementID" to "2500812305",
    "requirementMainType" to "Court - Accredited Programme",
    "requirementSubType" to "Building Choices",
    "eventNumber" to "3",
    "restrictiveRequirement" to "false",
  )

  @BeforeEach
  fun beforeEach() {
    every { featureFlagService.isEnabled(CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS) } returns true
    every { messageHistoryRepository.save(any<MessageHistoryEntity>()) } answers { firstArg() }
    every { referralService.createReferral(any()) } returns referral
  }

  @Test
  fun `should create a referral for a Building Choices requirement and link the message to it`() {
    // Given
    val sqsMessage = sqsMessage("probation-case.requirement.created", buildingChoicesRequirement)

    // When
    handler.handleProbationCaseEvent(sqsMessage)

    // Then
    verify {
      referralService.createReferral(
        FindAndReferReferralDetails(
          interventionType = InterventionType.ACP,
          interventionName = "Building Choices",
          personReference = crn,
          personReferenceType = PersonReferenceType.CRN,
          referralId = null,
          setting = SettingType.COMMUNITY,
          sourcedFromReferenceType = ReferralEntitySourcedFrom.REQUIREMENT,
          sourcedFromReference = "2500812305",
          eventNumber = 3,
        ),
      )
    }
    val savedMessages = mutableListOf<MessageHistoryEntity>()
    verify { messageHistoryRepository.save(capture(savedMessages)) }
    assertThat(savedMessages.last().eventType).isEqualTo("probation-case.requirement.created")
    assertThat(savedMessages.last().referral).isEqualTo(referral)
    assertThat(savedMessages.last().msToProcess).isNotNull()
  }

  @ParameterizedTest
  @ValueSource(strings = ["Licence - Accredited Programme", "License - Accredited Programme"])
  fun `should create a referral for a Building Choices licence condition with either spelling of licence`(mainType: String) {
    // Given
    val sqsMessage = sqsMessage(
      "probation-case.licence-condition.created",
      mapOf(
        "licconditionId" to "2500782763",
        "licconditionMainType" to mainType,
        "licconditionSubType" to "Building Choices",
        "eventNumber" to "1",
      ),
    )

    // When
    handler.handleProbationCaseEvent(sqsMessage)

    // Then
    verify {
      referralService.createReferral(
        FindAndReferReferralDetails(
          interventionType = InterventionType.ACP,
          interventionName = "Building Choices",
          personReference = crn,
          personReferenceType = PersonReferenceType.CRN,
          referralId = null,
          setting = SettingType.COMMUNITY,
          sourcedFromReferenceType = ReferralEntitySourcedFrom.LICENCE_CONDITION,
          sourcedFromReference = "2500782763",
          eventNumber = 1,
        ),
      )
    }
  }

  @ParameterizedTest
  @CsvSource(
    "Unpaid Work, Building Choices",
    "Court - Accredited Programme, Horizon",
  )
  fun `should ignore requirements that aren't for Building Choices`(mainType: String, subType: String) {
    // Given
    val sqsMessage = sqsMessage(
      "probation-case.requirement.created",
      mapOf(
        "requirementID" to "2500812305",
        "requirementMainType" to mainType,
        "requirementSubType" to subType,
        "eventNumber" to "1",
      ),
    )

    // When
    handler.handleProbationCaseEvent(sqsMessage)

    // Then
    verify(exactly = 0) { messageHistoryRepository.save(any<MessageHistoryEntity>()) }
    verify(exactly = 0) { referralService.createReferral(any()) }
  }

  @ParameterizedTest
  @CsvSource(
    "Freedom of Movement, Building Choices",
    "Licence - Accredited Programme, Horizon",
  )
  fun `should ignore licence conditions that aren't for Building Choices`(mainType: String, subType: String) {
    // Given
    val sqsMessage = sqsMessage(
      "probation-case.licence-condition.created",
      mapOf(
        "licconditionId" to "2500782763",
        "licconditionMainType" to mainType,
        "licconditionSubType" to subType,
        "eventNumber" to "1",
      ),
    )

    // When
    handler.handleProbationCaseEvent(sqsMessage)

    // Then
    verify(exactly = 0) { messageHistoryRepository.save(any<MessageHistoryEntity>()) }
    verify(exactly = 0) { referralService.createReferral(any()) }
  }

  @Test
  fun `should ignore the event when the flag is off`() {
    // Given
    every { featureFlagService.isEnabled(CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS) } returns false
    val sqsMessage = sqsMessage("probation-case.requirement.created", buildingChoicesRequirement)

    // When
    handler.handleProbationCaseEvent(sqsMessage)

    // Then
    verify(exactly = 0) { messageHistoryRepository.save(any<MessageHistoryEntity>()) }
    verify(exactly = 0) { referralService.createReferral(any()) }
  }

  @Test
  fun `should throw when a Building Choices requirement has no CRN, so the message is retried`() {
    // Given
    val sqsMessage = sqsMessage(
      "probation-case.requirement.created",
      buildingChoicesRequirement,
      PersonReference(listOf(PersonReference.Identifier("NOMS", "A1234BC"))),
    )

    // When
    assertThrows<IllegalArgumentException> { handler.handleProbationCaseEvent(sqsMessage) }

    // Then
    verify(exactly = 0) { referralService.createReferral(any()) }
  }

  private fun sqsMessage(
    eventType: String,
    additionalInformation: Map<String, Any>,
    personReference: PersonReference = PersonReference.fromCrn(crn),
  ): SQSMessage {
    val domainEventsMessage = DomainEventsMessageFactory()
      .withEventType(eventType)
      .withDetailUrl(null)
      .withPersonReference(personReference)
      .withAdditionalInformation(additionalInformation)
      .produce()

    return SQSMessage(
      messageId = UUID.randomUUID(),
      message = objectMapper.writeValueAsString(domainEventsMessage),
      attributes = MessageAttributes(eventType),
    )
  }
}
