package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event

import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.get
import com.github.tomakehurst.wiremock.client.WireMock.getRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import com.github.tomakehurst.wiremock.client.WireMock.urlPathMatching
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.awaitility.kotlin.matches
import org.awaitility.kotlin.untilAsserted
import org.awaitility.kotlin.untilCallTo
import org.awaitility.kotlin.withPollDelay
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource
import org.mockito.kotlin.verify
import org.mockito.kotlin.whenever
import org.springframework.beans.factory.annotation.Autowired
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CodeDescription
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.FullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.oasysApi.model.Ldc
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomCrn
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomNumberAsInt
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.InterventionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.PersonReferenceType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SettingType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.PersonReference
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.DomainEventsMessageFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.FindAndReferReferralDetailsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.MessageHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPersonalDetailsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusSentenceResponseFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralCohortHistoryFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupMembershipFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.FeatureFlag.CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ALLOCATION
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ASSESSMENT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.FacilitatorRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.hmpps.sqs.countMessagesOnQueue
import java.time.Duration.ofMillis
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.util.UUID
import kotlin.properties.Delegates

class DomainEventsListenerIntegrationTest : IntegrationTestBase() {

  @Autowired
  lateinit var messageHistoryRepository: MessageHistoryRepository

  @Autowired
  lateinit var referralRepository: ReferralRepository

  @Autowired
  lateinit var facilitatorRepository: FacilitatorRepository

  @Autowired
  private lateinit var referralStatusDescriptionRepository: ReferralStatusDescriptionRepository

  lateinit var sourceReferralId: UUID

  lateinit var crn: String
  var eventNumber by Delegates.notNull<Int>()

  @BeforeEach
  fun setUp() {
    crn = randomCrn()
    eventNumber = randomNumberAsInt(11)
    testDataCleaner.cleanAllTables()
    wiremock.resetAll()

    sourceReferralId = UUID.randomUUID()
    stubAuthTokenEndpoint()

    val findAndReferReferralDetails = FindAndReferReferralDetailsFactory()
      .withInterventionName("Test Intervention")
      .withInterventionType(InterventionType.ACP)
      .withReferralId(sourceReferralId)
      .withPersonReference(crn)
      .withPersonReferenceType(PersonReferenceType.CRN)
      .withSourcedFromReferenceType(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      .withSourcedFromReference("LIC-12345")
      .withEventNumber(eventNumber)
      .produce()

    wiremock.stubFor(
      get(urlEqualTo("/referral/$sourceReferralId"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(objectMapper.writeValueAsString(findAndReferReferralDetails)),
        ),
    )

    oasysApiStubs.stubSuccessfulPniResponse(crn)

    val personalDetails = NDeliusPersonalDetailsFactory()
      .withName(
        FullName(
          forename = "John",
          middleNames = "Alex",
          surname = "Doe",
        ),
      )
      .withCrn(crn)
      .withSex(CodeDescription("M", "Male"))
      .withDateOfBirth(LocalDate.parse("2000-10-01"))
      .withTeam(
        CodeDescription(
          code = "1234",
          description = "TEAM_1",
        ),
      )
      .withProbationDeliveryUnit(
        CodeDescription(
          code = "1234",
          description = "PDU_1",
        ),
      )
      .withRegion(
        CodeDescription(
          code = "1234",
          description = "REGION_1",
        ),
      )
      .produce()
    nDeliusApiStubs.stubPersonalDetailsResponse(personalDetails)
    val sentenceInformation =
      NDeliusSentenceResponseFactory().withExpectedEndDate(LocalDate.parse("2025-10-01"))
        .withLicenceExpiryDate(LocalDate.parse("2026-03-20")).produce()
    nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(crn, eventNumber, sentenceInformation)
    probationAccessControlApiStubs.stubOpenAccessForAnyCrn()
  }

  @Test
  fun `should create message history on receipt of community-referral created message`() {
    // Given
    val eventType = "interventions.community-referral.created"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl("/referral/$sourceReferralId")
      .withEventType(eventType)
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", "X957673"))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.msToProcess).isGreaterThan(0) // impossible to know ahead of time
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create message history on receipt of community-referral imported message`() {
    // Given
    val eventType = "interventions.community-referral.imported"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(mapOf("REFERRAL_ID" to sourceReferralId.toString()))
      .withEventType(eventType)
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", "X957673"))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create message history on receipt of probation case merge completed message`() {
    // Given
    val eventType = "probation-case.merge.completed"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(
        mapOf(
          "sourceCRN" to "X777878",
          "targetCRN" to "X777879",
        ),
      )
      .withEventType(eventType)
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create message history on receipt of probation case unmerge completed message`() {
    // Given
    val eventType = "probation-case.unmerge.completed"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(
        mapOf(
          "reactivatedCRN" to "X334583",
          "unmergedCRN" to "X776371",
        ),
      )
      .withEventType(eventType)
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create message history on receipt of probation case sentence deleted message`() {
    // Given
    val eventType = "probation-case.sentence.deleted"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", "X777878"))))
      .withEventType(eventType)
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create message history on receipt of ACP M&D referral details updated message`() {
    // Given
    val eventType = "accredited-programmes-manage-and-deliver.referral.details-updated"
    val referralId = UUID.randomUUID()
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(
        mapOf(
          "referralId" to referralId.toString(),
        ),
      )
      .withEventType(eventType)
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create message history on receipt of community-referral created message but not insert referral when detail url is null`() {
    // Given
    val eventType = "interventions.community-referral.created"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl(null)
      .withEventType(eventType)
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", "X957673"))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    assertThat(referralRepository.count()).isEqualTo(0)

    val messageHistory = messageHistoryRepository.findAll().firstOrNull()
    assertThat(messageHistory).isNotNull
    assertThat(messageHistory!!.referral).isNull()
    assertThat(messageHistory.msToProcess).isNull()
  }

  @Test
  fun `should create referral with status history on receipt of community referral creation message`() {
    // Given
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$sourceReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    await withPollDelay ofMillis(100) untilCallTo {
      referralRepository.findAll().firstOrNull()
    } matches {
      assertThat(it).isNotNull()
      assertThat(it).isNotNull()
      assertThat(it!!.setting).isEqualTo(SettingType.COMMUNITY)
      assertThat(it.crn).isEqualTo(crn)
      assertThat(it.interventionName).isEqualTo("Test Intervention")
      assertThat(it.interventionType).isEqualTo(InterventionType.ACP)
      assertThat(it.sourcedFrom).isEqualTo(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      assertThat(it.eventId).isEqualTo("LIC-12345")
      assertThat(it.personForename).isEqualTo("John")
      assertThat(it.personSurname).isEqualTo("Doe")
      assertThat(it.personMiddleNames).isEqualTo("Alex")
      assertThat(it.sex).isEqualTo("Male")
      assertThat(it.dateOfBirth).isEqualTo(LocalDate.parse("2000-10-01"))
      assertThat(it.referralReportingLocation!!.reportingTeam).isEqualTo("TEAM_1")
      assertThat(it.referralReportingLocation!!.pduName).isEqualTo("PDU_1")
      assertThat(it.referralReportingLocation!!.regionName).isEqualTo("REGION_1")
      assertThat(it.sentenceEndDate).isEqualTo(LocalDate.parse("2025-10-01"))
      assertThat(it.licenceExpiryDate).isEqualTo(LocalDate.parse("2026-03-20"))
      true
    }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(domainEventsMessage.eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create referral and automatically assign ldc status true when subTotal greater than or equal to 3 and on receipt of community referral creation message`() {
    // Given
    val ldc = Ldc(
      score = 0,
      subTotal = 4,
    )
    oasysApiStubs.stubSuccessfulPniResponseWithLdc(crn, ldc)
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$sourceReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    await untilCallTo {
      referralRepository.findAll().firstOrNull()
    } matches {
      assertThat(it).isNotNull()
      assertThat(it!!.setting).isEqualTo(SettingType.COMMUNITY)
      assertThat(it.crn).isEqualTo(crn)
      assertThat(it.interventionName).isEqualTo("Test Intervention")
      assertThat(it.interventionType).isEqualTo(InterventionType.ACP)
      assertThat(it.statusHistories.first().referralStatusDescription.referralStatusType).isEqualTo(AWAITING_ASSESSMENT)
      assertThat(it.sourcedFrom).isEqualTo(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      assertThat(it.eventId).isEqualTo("LIC-12345")
      assertThat(it.personForename).isEqualTo("John")
      assertThat(it.personSurname).isEqualTo("Doe")
      assertThat(it.personMiddleNames).isEqualTo("Alex")
      assertThat(it.sex).isEqualTo("Male")
      assertThat(it.dateOfBirth).isEqualTo(LocalDate.parse("2000-10-01"))
      assertThat(it.referralLdcHistories.first().hasLdc).isTrue
      assertThat(it.referralReportingLocation!!.reportingTeam).isEqualTo("TEAM_1")
      assertThat(it.referralReportingLocation!!.pduName).isEqualTo("PDU_1")
      assertThat(it.sentenceEndDate!!).isEqualTo(LocalDate.parse("2025-10-01"))
      assertThat(it.licenceExpiryDate!!).isEqualTo(LocalDate.parse("2026-03-20"))
      true
    }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(domainEventsMessage.eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create referral and automatically assign ldc status false when subTotal less than 3 and on receipt of community referral creation message`() {
    // Given
    val ldc = Ldc(
      score = 5,
      subTotal = 2,
    )
    oasysApiStubs.stubSuccessfulPniResponseWithLdc(crn, ldc)
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$sourceReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    await untilCallTo {
      referralRepository.findAll().firstOrNull()
    } matches {
      assertThat(it).isNotNull()
      assertThat(it!!.setting).isEqualTo(SettingType.COMMUNITY)
      assertThat(it.crn).isEqualTo(crn)
      assertThat(it.interventionName).isEqualTo("Test Intervention")
      assertThat(it.interventionType).isEqualTo(InterventionType.ACP)
      assertThat(it.statusHistories.first().referralStatusDescription.referralStatusType).isEqualTo(AWAITING_ASSESSMENT)
      assertThat(it.sourcedFrom).isEqualTo(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      assertThat(it.eventId).isEqualTo("LIC-12345")
      assertThat(it.sex).isEqualTo("Male")
      assertThat(it.dateOfBirth).isEqualTo(LocalDate.parse("2000-10-01"))
      assertThat(it.referralLdcHistories.first().hasLdc).isFalse()
      assertThat(it.referralLdcHistories.first().createdBy).isEqualTo("SYSTEM")
      assertThat(it.personForename).isEqualTo("John")
      assertThat(it.personSurname).isEqualTo("Doe")
      assertThat(it.personMiddleNames).isEqualTo("Alex")
      assertThat(it.referralReportingLocation!!.reportingTeam).isEqualTo("TEAM_1")
      assertThat(it.referralReportingLocation!!.pduName).isEqualTo("PDU_1")
      assertThat(it.sentenceEndDate).isEqualTo(LocalDate.parse("2025-10-01"))
      assertThat(it.licenceExpiryDate).isEqualTo(LocalDate.parse("2026-03-20"))
      true
    }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(domainEventsMessage.eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should create referral and automatically assign ldc status false on receipt of community referral creation message when PNI doesn't exist`() {
    // Given

    oasysApiStubs.stubNotFoundPniResponse(crn)
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$sourceReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    await untilCallTo {
      referralRepository.findAll().firstOrNull()
    } matches {
      assertThat(it).isNotNull()
      assertThat(it!!.setting).isEqualTo(SettingType.COMMUNITY)
      assertThat(it.crn).isEqualTo(crn)
      assertThat(it.interventionName).isEqualTo("Test Intervention")
      assertThat(it.interventionType).isEqualTo(InterventionType.ACP)
      assertThat(it.statusHistories.first().referralStatusDescription.referralStatusType).isEqualTo(AWAITING_ASSESSMENT)
      assertThat(it.sourcedFrom).isEqualTo(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      assertThat(it.eventId).isEqualTo("LIC-12345")
      assertThat(it.sex).isEqualTo("Male")
      assertThat(it.dateOfBirth).isEqualTo(LocalDate.parse("2000-10-01"))
      assertThat(it.referralLdcHistories.first().hasLdc).isFalse()
      assertThat(it.referralLdcHistories.first().createdBy).isEqualTo("SYSTEM")
      assertThat(it.personForename).isEqualTo("John")
      assertThat(it.personSurname).isEqualTo("Doe")
      assertThat(it.personMiddleNames).isEqualTo("Alex")
      assertThat(it.referralReportingLocation!!.reportingTeam).isEqualTo("TEAM_1")
      assertThat(it.referralReportingLocation!!.pduName).isEqualTo("PDU_1")
      assertThat(it.sentenceEndDate).isEqualTo(LocalDate.parse("2025-10-01"))
      assertThat(it.licenceExpiryDate).isEqualTo(LocalDate.parse("2026-03-20"))
      true
    }
    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(domainEventsMessage.eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }
  }

  @Test
  fun `should throw exception for unknown message event type`() {
    // Given
    val eventType = "unknown.event.type.created"
    val domainEventsMessage = DomainEventsMessageFactory().withEventType(eventType).produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      try {
        throw IllegalStateException("Unexpected event type received: unknown.event.type.created")
      } catch (e: IllegalStateException) {
        e.message
      }
    } matches { it == "Unexpected event type received: unknown.event.type.created" }
  }

  @Test
  fun `should not duplicate referral when eventId, CRN and sourcedFrom are identical to existing referral`() {
    // Given
    val findAndReferReferralDetails = FindAndReferReferralDetailsFactory()
      .withReferralId(sourceReferralId)
      .withPersonReference(crn)
      .withPersonReferenceType(PersonReferenceType.CRN)
      .withSourcedFromReferenceType(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      .withEventNumber(eventNumber)
      .produce()

    wiremock.stubFor(
      get(urlEqualTo("/referral/$sourceReferralId"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(objectMapper.writeValueAsString(findAndReferReferralDetails)),
        ),
    )
    val domainEventsMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$sourceReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    // When
    // Send identical event twice
    repeat(2) { domainEventsQueueConfig.sendDomainEvent(domainEventsMessage) }

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    await untilCallTo {
      referralRepository.findByCrn(crn)
    } matches { it?.size == 1 }

    await untilCallTo {
      messageHistoryRepository.findAll()
    } matches { it?.size == 2 }
  }

  @Test
  fun `should insert referral when eventId and CRN are identical but sourcedFrom is different to existing referral`() {
    // Given
    val farLicenceConditionReferralId = UUID.randomUUID()
    val farRequirementReferralId = UUID.randomUUID()
    val farLicenceConditionDetails = FindAndReferReferralDetailsFactory()
      .withReferralId(farLicenceConditionReferralId)
      .withPersonReference(crn)
      .withPersonReferenceType(PersonReferenceType.CRN)
      .withSourcedFromReferenceType(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      .withEventNumber(eventNumber)
      .produce()
    val farRequirementDetails = FindAndReferReferralDetailsFactory()
      .withReferralId(farRequirementReferralId)
      .withPersonReference(crn)
      .withPersonReferenceType(PersonReferenceType.CRN)
      .withSourcedFromReferenceType(ReferralEntitySourcedFrom.REQUIREMENT)
      .withEventNumber(eventNumber)
      .produce()

    wiremock.stubFor(
      get(urlEqualTo("/referral/$farLicenceConditionReferralId"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(objectMapper.writeValueAsString(farLicenceConditionDetails)),
        ),
    )
    wiremock.stubFor(
      get(urlEqualTo("/referral/$farRequirementReferralId"))
        .willReturn(
          aResponse()
            .withStatus(200)
            .withHeader("Content-Type", "application/json")
            .withBody(objectMapper.writeValueAsString(farRequirementDetails)),
        ),
    )
    val licenceConditionMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$farLicenceConditionReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    val requirementMessage = DomainEventsMessageFactory()
      .withDetailUrl("http://find-and-refer/referral/$farRequirementReferralId")
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", crn))))
      .produce()

    // When
    // Send separate events with same eventId but different sourcedFrom types
    domainEventsQueueConfig.sendDomainEvent(licenceConditionMessage)
    domainEventsQueueConfig.sendDomainEvent(requirementMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo {
      with(domainEventsQueueConfig) {
        domainEventQueueClient.countMessagesOnQueue(domainEventQueue.queueUrl).get()
      }
    } matches { it == 0 }

    await untilCallTo {
      referralRepository.findByCrn(crn)
    } matches { it?.size == 2 }

    await untilCallTo {
      messageHistoryRepository.findAll()
    } matches { it?.size == 2 }
  }

  @Test
  fun `should update referral personal details on receipt of community referral imported message`() {
    // Given
    val createdAt = LocalDateTime.now()
    val referralEntity = ReferralEntityFactory()
      .withCreatedAt(createdAt)
      .produce()

    val statusHistory = ReferralStatusHistoryEntityFactory()
      .withCreatedAt(LocalDateTime.of(2025, 9, 24, 15, 0))
      .produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
    val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

    testDataGenerator.createReferralWithFields(
      referralEntity,
      listOf(statusHistory, cohortHistory),
    )

    val secondStatus = ReferralStatusHistoryEntityFactory()
      .withCreatedAt(LocalDateTime.of(2025, 9, 24, 16, 0))
      .produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)!!,
      )

    testDataGenerator.createReferralStatusHistory(secondStatus)

    val groupCode = "AAA111"
    val group = ProgrammeGroupFactory().withCode(groupCode).produce()
    testDataGenerator.createGroup(group)
    val groupMembership =
      ProgrammeGroupMembershipFactory().withReferral(referralEntity).withProgrammeGroup(group).produce()
    testDataGenerator.createGroupMembership(groupMembership)
    val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
    val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

    nDeliusApiStubs.stubAccessCheck(granted = true, savedReferral.crn)
    nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
    nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(savedReferral.crn, savedReferral.eventNumber)

    oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

    val eventType = "interventions.community-referral.imported"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(mapOf("REFERRAL_ID" to savedReferral.id.toString()))
      .withEventType(eventType)
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", savedReferral.crn))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }

    val result = referralRepository.findByCrn(referralEntity.crn).first()

    // Then
    assertThat(result.id).isEqualTo(savedReferral.id)
    assertThat(result.crn).isEqualTo(savedReferral.crn)
    assertThat(result.interventionName).isEqualTo(savedReferral.interventionName)
    assertThat(result.personForename).isEqualTo(nDeliusPersonalDetails.name.forename)
    assertThat(result.personSurname).isEqualTo(nDeliusPersonalDetails.name.surname)
    assertThat(result.personMiddleNames).isEqualTo(nDeliusPersonalDetails.name.middleNames)
    assertThat(result.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
    assertThat(result.sex).isEqualTo(nDeliusPersonalDetails.sex.description)
  }

  @Test
  fun `should update referral CRN on receipt of probation case merge completed message`() {
    // Given
    val savedReferral = testReferralHelper.createReferral()
    val eventType = "probation-case.merge.completed"
    val newCrn = "X777879"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(
        mapOf(
          "sourceCRN" to savedReferral.crn,
          "targetCRN" to newCrn,
        ),
      )
      .withEventType(eventType)
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }

    val result = referralRepository.findByCrn(newCrn)

    // Then
    assertThat(result).isNotEmpty()
    assertThat(result.size).isEqualTo(1)
  }

  @Test
  fun `should update referral CRN on receipt of probation case unmerge completed message`() {
    // Given
    val savedReferral = testReferralHelper.createReferral()
    val eventType = "probation-case.unmerge.completed"
    val reactivatedCrn = "X776371"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(
        mapOf(
          "unmergedCRN" to savedReferral.crn,
          "reactivatedCRN" to reactivatedCrn,
        ),
      )
      .withEventType(eventType)
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }

    val result = referralRepository.findByCrn(reactivatedCrn)

    // Then
    assertThat(result).isNotEmpty()
    assertThat(result.size).isEqualTo(1)
  }

  @Test
  fun `should update referral personal details on receipt of ACP M&D referral details updated message`() {
    // Given
    val createdAt = LocalDateTime.now()
    val referralEntity = ReferralEntityFactory()
      .withCreatedAt(createdAt)
      .produce()

    val statusHistory = ReferralStatusHistoryEntityFactory()
      .withCreatedAt(LocalDateTime.of(2025, 9, 24, 15, 0))
      .produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
    val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

    testDataGenerator.createReferralWithFields(
      referralEntity,
      listOf(statusHistory, cohortHistory),
    )

    val secondStatus = ReferralStatusHistoryEntityFactory()
      .withCreatedAt(LocalDateTime.of(2025, 9, 24, 16, 0))
      .produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )

    testDataGenerator.createReferralStatusHistory(secondStatus)

    val groupCode = "AAA111"
    val group = ProgrammeGroupFactory().withCode(groupCode).produce()
    testDataGenerator.createGroup(group)
    val groupMembership =
      ProgrammeGroupMembershipFactory().withReferral(referralEntity).withProgrammeGroup(group).produce()
    testDataGenerator.createGroupMembership(groupMembership)
    val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
    val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

    nDeliusApiStubs.stubAccessCheck(granted = true, savedReferral.crn)
    nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
    nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(savedReferral.crn, savedReferral.eventNumber)

    oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

    val eventType = "accredited-programmes-manage-and-deliver.referral.details-updated"
    val domainEventsMessage = DomainEventsMessageFactory()
      .withAdditionalInformation(mapOf("referralId" to savedReferral.id.toString()))
      .withEventType(eventType)
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", savedReferral.crn))))
      .produce()

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }

    val result = referralRepository.findByCrn(referralEntity.crn).first()

    // Then
    assertThat(result.id).isEqualTo(savedReferral.id)
    assertThat(result.crn).isEqualTo(savedReferral.crn)
    assertThat(result.interventionName).isEqualTo(savedReferral.interventionName)
    assertThat(result.personForename).isEqualTo(nDeliusPersonalDetails.name.forename)
    assertThat(result.personSurname).isEqualTo(nDeliusPersonalDetails.name.surname)
    assertThat(result.personMiddleNames).isEqualTo(nDeliusPersonalDetails.name.middleNames)
    assertThat(result.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
    assertThat(result.sex).isEqualTo(nDeliusPersonalDetails.sex.description)
  }

  @Test
  fun `should delete referral on receipt of probation case sentence deleted message`() {
    // Given
    val eventType = "probation-case.sentence.deleted"
    val savedReferral = testReferralHelper.createReferral()
    val savedMessageHistoryEntity = messageHistoryRepository.save(
      MessageHistoryEntityFactory().withEventType(eventType).withReferral(savedReferral).produce(),
    )
    assertThat(savedMessageHistoryEntity).isNotNull
    assertThat(savedMessageHistoryEntity.id).isNotNull
    val caseReferenceNumber = savedReferral.crn
    val eventId = savedReferral.eventId
    val domainEventsMessage = DomainEventsMessageFactory()
      .withPersonReference(PersonReference(listOf(PersonReference.Identifier("CRN", caseReferenceNumber))))
      .withEventType(eventType)
      .produce()
    nDeliusApiStubs.stubNotFoundLicenceConditionManagerResponse(
      crn = caseReferenceNumber,
      licenceConditionId = eventId!!,
    )

    // When
    domainEventsQueueConfig.sendDomainEvent(domainEventsMessage)

    // Then
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { domainEventQueue.countAllMessagesOnQueue() } } matches { it == 0 }
    await untilCallTo {
      messageHistoryRepository.findAll().firstOrNull()
    } matches { it != null }

    messageHistoryRepository.findAll().first().let {
      assertThat(it.id).isNotNull
      assertThat(it.eventType).isEqualTo(eventType)
      assertThat(it.detailUrl).isEqualTo(domainEventsMessage.detailUrl)
      assertThat(it.description).isEqualTo(domainEventsMessage.description)
      assertThat(it.occurredAt).isEqualToIgnoringNanos(
        domainEventsMessage.occurredAt.withZoneSameInstant(ZoneOffset.UTC).toLocalDateTime(),
      )
      assertThat(it.message).isEqualTo(
        objectMapper.writeValueAsString(domainEventsMessage),
      )
    }

    val result = referralRepository.findByCrn(caseReferenceNumber)
    val resultMessageHistoryList = messageHistoryRepository.findByReferral(savedReferral)

    // Then
    assertThat(result).isEmpty()
    assertThat(resultMessageHistoryList).isEmpty()
  }

  @Nested
  inner class ReferralCreatedFromProbationCaseEvent {

    private val requirementId = "2500812305"

    @BeforeEach
    fun beforeEach() {
      whenever(featureFlagService.isEnabled(CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS)).thenReturn(true)
    }

    @Test
    fun `should create a referral from a Building Choices requirement without calling Find and Refer`() {
      // Given
      val event = DomainEventsMessageFactory()
        .withEventType("probation-case.requirement.created")
        .withDetailUrl(null)
        .withPersonReference(PersonReference.fromCrn(crn))
        .withAdditionalInformation(
          mapOf(
            "requirementID" to requirementId,
            "requirementMainType" to "Court - Accredited Programme",
            "requirementSubType" to "Building Choices",
            "eventNumber" to eventNumber.toString(),
          ),
        )
        .produce()

      // When
      domainEventsQueueConfig.sendDomainEvent(event)

      // Then
      await untilCallTo { referralRepository.findByCrn(crn) } matches { it?.size == 1 }
      val referral = referralRepository.findByCrn(crn).single()
      assertThat(referral.sourcedFrom).isEqualTo(ReferralEntitySourcedFrom.REQUIREMENT)
      assertThat(referral.eventId).isEqualTo(requirementId)
      assertThat(referral.eventNumber).isEqualTo(eventNumber)
      assertThat(referral.interventionName).isEqualTo("Building Choices")
      assertThat(referral.interventionType).isEqualTo(InterventionType.ACP)
      assertThat(referral.setting).isEqualTo(SettingType.COMMUNITY)
      assertThat(messageHistoryRepository.findByReferral(referral).map { it.eventType })
        .containsExactly("probation-case.requirement.created")
      wiremock.verify(0, getRequestedFor(urlPathMatching("/referral/.*")))
    }

    @Test
    fun `should create a referral from a Building Choices licence condition`() {
      // Given
      val event = DomainEventsMessageFactory()
        .withEventType("probation-case.licence-condition.created")
        .withDetailUrl(null)
        .withPersonReference(PersonReference.fromCrn(crn))
        .withAdditionalInformation(
          mapOf(
            "licconditionId" to "2500782763",
            "licconditionMainType" to "Licence - Accredited Programme",
            "licconditionSubType" to "Building Choices",
            "eventNumber" to eventNumber.toString(),
          ),
        )
        .produce()

      // When
      domainEventsQueueConfig.sendDomainEvent(event)

      // Then
      await untilCallTo { referralRepository.findByCrn(crn) } matches { it?.size == 1 }
      val referral = referralRepository.findByCrn(crn).single()
      assertThat(referral.sourcedFrom).isEqualTo(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      assertThat(referral.eventId).isEqualTo("2500782763")
      assertThat(referral.eventNumber).isEqualTo(eventNumber)
      assertThat(messageHistoryRepository.findByReferral(referral).map { it.eventType })
        .containsExactly("probation-case.licence-condition.created")
    }

    @Test
    fun `should ignore a Building Choices requirement when the flag is off`() {
      // Given
      whenever(featureFlagService.isEnabled(CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS)).thenReturn(false)
      val event = DomainEventsMessageFactory()
        .withEventType("probation-case.requirement.created")
        .withDetailUrl(null)
        .withPersonReference(PersonReference.fromCrn(crn))
        .withAdditionalInformation(
          mapOf(
            "requirementID" to requirementId,
            "requirementMainType" to "Court - Accredited Programme",
            "requirementSubType" to "Building Choices",
            "eventNumber" to eventNumber.toString(),
          ),
        )
        .produce()

      // When
      domainEventsQueueConfig.sendDomainEvent(event)

      // Then the handler has checked the flag and saved nothing
      await untilAsserted { verify(featureFlagService).isEnabled(CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS) }
      assertThat(messageHistoryRepository.findAll()).isEmpty()
      assertThat(referralRepository.findByCrn(crn)).isEmpty()
    }

    @ParameterizedTest(name = "probation case event first: {0}")
    @ValueSource(booleans = [true, false])
    fun `should create one referral, linked to both events, when Find and Refer's event for the same requirement also arrives`(
      probationCaseEventFirst: Boolean,
    ) {
      // Given Find and Refer has a referral for the same requirement
      wiremock.stubFor(
        get(urlEqualTo("/referral/$sourceReferralId"))
          .willReturn(
            aResponse()
              .withStatus(200)
              .withHeader("Content-Type", "application/json")
              .withBody(
                objectMapper.writeValueAsString(
                  FindAndReferReferralDetailsFactory()
                    .withReferralId(sourceReferralId)
                    .withPersonReference(crn)
                    .withSourcedFromReferenceType(ReferralEntitySourcedFrom.REQUIREMENT)
                    .withSourcedFromReference(requirementId)
                    .withEventNumber(eventNumber)
                    .produce(),
                ),
              ),
          ),
      )
      val probationCaseEvent = DomainEventsMessageFactory()
        .withEventType("probation-case.requirement.created")
        .withDetailUrl(null)
        .withPersonReference(PersonReference.fromCrn(crn))
        .withAdditionalInformation(
          mapOf(
            "requirementID" to requirementId,
            "requirementMainType" to "Court - Accredited Programme",
            "requirementSubType" to "Building Choices",
            "eventNumber" to eventNumber.toString(),
          ),
        )
        .produce()
      val findAndReferEvent = DomainEventsMessageFactory()
        .withEventType("interventions.community-referral.created")
        .withDetailUrl("http://find-and-refer/referral/$sourceReferralId")
        .withPersonReference(PersonReference.fromCrn(crn))
        .produce()
      val events =
        if (probationCaseEventFirst) listOf(probationCaseEvent, findAndReferEvent) else listOf(findAndReferEvent, probationCaseEvent)

      // When
      events.forEachIndexed { index, event ->
        domainEventsQueueConfig.sendDomainEvent(event)
        await untilCallTo { messageHistoryRepository.findAll() } matches { it?.size == index + 1 }
      }

      // Then
      val referral = referralRepository.findByCrn(crn).single()
      assertThat(messageHistoryRepository.findByReferral(referral).map { it.eventType })
        .containsExactlyInAnyOrder("probation-case.requirement.created", "interventions.community-referral.created")
    }
  }
}
