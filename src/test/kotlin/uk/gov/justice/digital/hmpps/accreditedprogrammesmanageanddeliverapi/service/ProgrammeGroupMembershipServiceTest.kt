package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.assertj.core.api.Assertions.assertThatThrownBy
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.ClientResult
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusCaseRequirementOrLicenceConditionResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.BusinessException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.ConflictException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.AttendeeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.listener.ReferralStatusUpdateEvent
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.FacilitatorEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ModuleSessionTemplateEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusDescriptionEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupMembershipFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.RemoveFromGroupRequestFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.SessionFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupMembershipRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.type.ReferralStatusType.SCHEDULED
import java.time.Clock
import java.time.LocalDateTime
import java.util.UUID

class ProgrammeGroupMembershipServiceTest {
  private val programmeGroupRepository = mockk<ProgrammeGroupRepository>()
  private val referralRepository = mockk<ReferralRepository>()
  private val referralStatusDescriptionRepository = mockk<ReferralStatusDescriptionRepository>()
  private val programmeGroupMembershipRepository = mockk<ProgrammeGroupMembershipRepository>()
  private val scheduleService = mockk<ScheduleService>()
  private val nDeliusIntegrationApiClient = mockk<NDeliusIntegrationApiClient>()
  private val telemetryService = mockk<TelemetryService>()
  private val applicationEventPublisher = mockk<ApplicationEventPublisher>()
  private lateinit var service: ProgrammeGroupMembershipService

  @BeforeEach
  fun beforeEach() {
    service = ProgrammeGroupMembershipService(
      programmeGroupRepository = programmeGroupRepository,
      referralRepository = referralRepository,
      referralStatusDescriptionRepository = referralStatusDescriptionRepository,
      programmeGroupMembershipRepository = programmeGroupMembershipRepository,
      scheduleService = scheduleService,
      nDeliusIntegrationApiClient = nDeliusIntegrationApiClient,
      telemetryService = telemetryService,
      applicationEventPublisher = applicationEventPublisher,
      clock = Clock.systemDefaultZone(),
    )
  }

  /**
   * Sets up common mocks for allocateReferralToGroup tests.
   * Returns a Triple of (referralId, groupId, referralEntity) for use in assertions.
   */
  private fun setupAllocationMocks(
    referralEntity: ReferralEntity,
    groupId: UUID = UUID.randomUUID(),
  ): Pair<UUID, UUID> {
    val referralId = referralEntity.id!!
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val referralStatusDescriptionEntity = ReferralStatusDescriptionEntityFactory().produce()
    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()

    every { referralRepository.findByIdOrNull(referralId) } returns referralEntity
    every { programmeGroupRepository.findByIdOrNull(groupId) } returns programmeGroupEntity
    every { referralStatusDescriptionRepository.findMostRecentStatusByReferralId(referralId) } returns referralStatusDescriptionEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(referralId) } returns null andThen programmeGroupMembershipEntity
    every { referralStatusDescriptionRepository.findByDescription(SCHEDULED.description)!! } returns referralStatusDescriptionEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit

    return referralId to groupId
  }

  @Test
  fun `should allocate referral to group`() {
    // Given
    val referralEntity = ReferralEntityFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withId(UUID.randomUUID())
      .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
      .produce()
    val (referralId, groupId) = setupAllocationMocks(referralEntity)

    every { referralRepository.save(referralEntity) } returns referralEntity
    every { nDeliusIntegrationApiClient.getRequirementManagerDetails(any(), any()) } returns ClientResult.Success(
      HttpStatusCode.valueOf(200),
      mockk<NDeliusCaseRequirementOrLicenceConditionResponse>(),
    )
    every { scheduleService.createNdeliusAppointmentsForSessions(any()) } returns Unit
    every { applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(referralId)) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit

    // When
    val result = service.allocateReferralToGroup(referralId, groupId, "testAdmin", "test additional details")

    // Then
    assertThat(result).isNotNull()
    assertThat(result).isEqualTo(referralEntity)
    verify { nDeliusIntegrationApiClient.getRequirementManagerDetails(referralEntity.crn, referralEntity.eventId!!) }
    verify { referralRepository.save(referralEntity) }
    verify { applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(referralId)) }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Referral.allocate-to-group.success",
        activityType = "ASSIGN_REFERRAL_TO_GROUP",
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
  }

  @Test
  fun `should not allocate referral to catch up sessions or past sessions or individual sessions`() {
    // Given
    val referralEntity = ReferralEntityFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withId(UUID.randomUUID())
      .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
      .produce()
    val referralId = referralEntity.id!!
    val groupId = UUID.randomUUID()
    val facilitator = FacilitatorEntityFactory().produce()
    val groupSessionTemplate = ModuleSessionTemplateEntityFactory().withSessionType(SessionType.GROUP).produce()
    val individualSessionTemplate =
      ModuleSessionTemplateEntityFactory().withSessionType(SessionType.ONE_TO_ONE).produce()

    val futureGroupSession = SessionFactory(moduleSessionTemplate = groupSessionTemplate)
      .withStartsAt(LocalDateTime.now().plusDays(1))
      .withIsCatchup(false)
      .produce()
    val futureCatchUpGroupSession = SessionFactory(moduleSessionTemplate = groupSessionTemplate)
      .withStartsAt(LocalDateTime.now().plusDays(2))
      .withIsCatchup(true)
      .produce()
    val pastGroupSession = SessionFactory(moduleSessionTemplate = groupSessionTemplate)
      .withStartsAt(LocalDateTime.now().minusDays(1))
      .withIsCatchup(false)
      .produce()
    val futureIndividualSession = SessionFactory(moduleSessionTemplate = individualSessionTemplate)
      .withStartsAt(LocalDateTime.now().plusDays(3))
      .withIsCatchup(false)
      .produce()

    val programmeGroupEntity = ProgrammeGroupFactory()
      .withId(groupId)
      .withTreatmentManager(facilitator)
      .produce()
    programmeGroupEntity.sessions.addAll(
      listOf(
        futureGroupSession,
        futureCatchUpGroupSession,
        pastGroupSession,
        futureIndividualSession,
      ),
    )

    val referralStatusDescriptionEntity = ReferralStatusDescriptionEntityFactory().produce()
    val programmeGroupMembershipEntity =
      ProgrammeGroupMembershipFactory().withReferral(referralEntity).withProgrammeGroup(programmeGroupEntity).produce()

    every { referralRepository.findByIdOrNull(referralId) } returns referralEntity
    every { programmeGroupRepository.findByIdOrNull(groupId) } returns programmeGroupEntity
    every { referralStatusDescriptionRepository.findMostRecentStatusByReferralId(referralId) } returns referralStatusDescriptionEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(referralId) } returns null andThen programmeGroupMembershipEntity
    every { referralStatusDescriptionRepository.findByDescription(SCHEDULED.description)!! } returns referralStatusDescriptionEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit
    every { referralRepository.save(referralEntity) } returns referralEntity
    every { nDeliusIntegrationApiClient.getRequirementManagerDetails(any(), any()) } returns ClientResult.Success(
      HttpStatusCode.valueOf(200),
      mockk<NDeliusCaseRequirementOrLicenceConditionResponse>(),
    )
    val appointmentsSlot = slot<List<AttendeeEntity>>()
    every { scheduleService.createNdeliusAppointmentsForSessions(capture(appointmentsSlot)) } returns Unit
    every { applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(referralId)) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit

    // When
    val result = service.allocateReferralToGroup(referralId, groupId, "testAdmin", "test additional details")

    // Then
    assertThat(result).isNotNull()
    assertThat(futureGroupSession.attendees).hasSize(1)
    assertThat(futureGroupSession.attendees.first().referral).isEqualTo(referralEntity)
    assertThat(futureCatchUpGroupSession.attendees).isEmpty()
    assertThat(pastGroupSession.attendees).isEmpty()
    assertThat(futureIndividualSession.attendees).isEmpty()

    assertThat(appointmentsSlot.captured).hasSize(1)
    assertThat(appointmentsSlot.captured.first().session).isEqualTo(futureGroupSession)
  }

  @Test
  fun `should throw ConflictException when referral licence condition does not exist in nDelius`() {
    // Given
    val referralEntity = ReferralEntityFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withId(UUID.randomUUID())
      .withSourcedFrom(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      .withEventId("1503834986")
      .produce()
    val (referralId, groupId) = setupAllocationMocks(referralEntity)

    every {
      nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(
        any(),
        any(),
      )
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/case/${referralEntity.crn}/licence-conditions/1503834986",
      status = HttpStatusCode.valueOf(404),
      body = "Licence condition not found",
    )

    // When / Then
    assertThatThrownBy {
      service.allocateReferralToGroup(referralId, groupId, "testAdmin", "test additional details")
    }
      .isInstanceOf(ConflictException::class.java)
      .hasMessageContaining("no longer exists in nDelius")
      .hasMessageContaining("licence condition")
      .hasMessageContaining("Please contact your admin")

    verify(exactly = 0) { scheduleService.createNdeliusAppointmentsForSessions(any()) }
    verify(exactly = 0) { referralRepository.save(any()) }
    verify { telemetryService.logToAppInsights("Referral.allocate-to-group.ndelius-stale-sentence-data", any()) }
  }

  @Test
  fun `should throw ConflictException when referral requirement does not exist in nDelius`() {
    // Given
    val referralEntity = ReferralEntityFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withId(UUID.randomUUID())
      .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
      .withEventId("1503604735")
      .produce()
    val (referralId, groupId) = setupAllocationMocks(referralEntity)

    every {
      nDeliusIntegrationApiClient.getRequirementManagerDetails(
        any(),
        any(),
      )
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/case/${referralEntity.crn}/requirement/1503604735",
      status = HttpStatusCode.valueOf(404),
      body = "Requirement not found",
    )

    // When / Then
    assertThatThrownBy {
      service.allocateReferralToGroup(referralId, groupId, "testAdmin", "test additional details")
    }
      .isInstanceOf(ConflictException::class.java)
      .hasMessageContaining("no longer exists in nDelius")
      .hasMessageContaining("requirement")
      .hasMessageContaining("Please contact your admin")

    verify(exactly = 0) { scheduleService.createNdeliusAppointmentsForSessions(any()) }
    verify(exactly = 0) { referralRepository.save(any()) }
    verify { telemetryService.logToAppInsights("Referral.allocate-to-group.ndelius-stale-sentence-data", any()) }
  }

  @Test
  fun `should throw BusinessException when referral has null sourcedFrom`() {
    // Given
    val referralEntity = ReferralEntityFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withId(UUID.randomUUID())
      .withSourcedFrom(null)
      .produce()
    val (referralId, groupId) = setupAllocationMocks(referralEntity)

    // When / Then
    assertThatThrownBy {
      service.allocateReferralToGroup(referralId, groupId, "testAdmin", "test additional details")
    }
      .isInstanceOf(BusinessException::class.java)
      .hasMessageContaining("sentence source type is not set")

    verify(exactly = 0) { scheduleService.createNdeliusAppointmentsForSessions(any()) }
    verify(exactly = 0) { referralRepository.save(any()) }
  }

  @Test
  fun `should remove referral from group`() {
    // Given
    val referralId = UUID.randomUUID()
    val groupId = UUID.randomUUID()
    val removedFromGroupBy = "testAdmin"
    val referralStatusDescriptionId = UUID.randomUUID()
    val removeFromGroupRequest = RemoveFromGroupRequestFactory().withId(referralStatusDescriptionId).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withId(groupId).withTreatmentManager(facilitator).produce()
    val referralEntity =
      ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").withId(referralId).produce()
    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val referralStatusDescriptionEntity = ReferralStatusDescriptionEntityFactory().produce()

    every { programmeGroupRepository.findByIdOrNull(groupId) } returns programmeGroupEntity
    every { referralRepository.findByIdOrNull(referralId) } returns referralEntity
    every {
      programmeGroupMembershipRepository.findNonDeletedByReferralAndGroupIds(
        referralId,
        groupId,
      )
    } returns programmeGroupMembershipEntity
    every { scheduleService.removeNDeliusAppointments(any(), any()) } returns Unit
    every { programmeGroupRepository.save(programmeGroupEntity) } returns programmeGroupEntity
    every { referralStatusDescriptionRepository.findByIdOrNull(referralStatusDescriptionId) } returns referralStatusDescriptionEntity
    every { referralRepository.save(referralEntity) } returns referralEntity
    every { applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(referralId)) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit

    // When
    val result = service.removeReferralFromGroup(referralId, groupId, removedFromGroupBy, removeFromGroupRequest)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.message).isEqualTo("John Smith was removed from this group. Their referral status is now ${referralStatusDescriptionEntity.description}.")
    verify { programmeGroupRepository.findByIdOrNull(groupId) }
    verify { referralRepository.findByIdOrNull(referralId) }
    verify { programmeGroupMembershipRepository.findNonDeletedByReferralAndGroupIds(referralId, groupId) }
    verify { scheduleService.removeNDeliusAppointments(any(), any()) }
    verify { programmeGroupRepository.save(programmeGroupEntity) }
    verify { referralStatusDescriptionRepository.findByIdOrNull(referralStatusDescriptionId) }
    verify { referralRepository.save(referralEntity) }
    verify { applicationEventPublisher.publishEvent(ReferralStatusUpdateEvent(referralId)) }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Referral.remove-from-group.success",
        activityType = "REMOVE_REFERRAL_FROM_GROUP",
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should throw BusinessException when eventId is null`() {
    // Given
    val referral = ReferralEntityFactory().withEventId("").produce()
    referral.eventId = null

    // When / Then
    assertThatThrownBy {
      service.validateReferralSentenceDataExistsInNDelius(referral)
    }
      .isInstanceOf(BusinessException::class.java)
      .hasMessageContaining("the referral has no associated requirement or licence condition ID")

    verify(exactly = 0) { nDeliusIntegrationApiClient.getRequirementManagerDetails(any(), any()) }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should throw BusinessException when sourcedFrom is null`() {
    // Given
    val referral = ReferralEntityFactory()
      .withEventId("12345")
      .withSourcedFrom(null)
      .produce()

    // When / Then
    assertThatThrownBy {
      service.validateReferralSentenceDataExistsInNDelius(referral)
    }
      .isInstanceOf(BusinessException::class.java)
      .hasMessageContaining("sentence source type is not set")

    verify(exactly = 0) { nDeliusIntegrationApiClient.getRequirementManagerDetails(any(), any()) }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should pass when Requirement exists`() {
    // Given
    val referral = ReferralEntityFactory()
      .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
      .withEventId("12345")
      .produce()

    every {
      nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, "12345")
    } returns ClientResult.Success(HttpStatusCode.valueOf(200), mockk())

    // When / Then (should not throw)
    service.validateReferralSentenceDataExistsInNDelius(referral)

    verify { nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, "12345") }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should throw ConflictException when Requirement does not exist`() {
    // Given
    val referral = ReferralEntityFactory()
      .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
      .withEventId("12345")
      .produce()

    every {
      nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, "12345")
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/path",
      status = HttpStatusCode.valueOf(404),
      body = "Not found",
    )
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit

    // When / Then
    assertThatThrownBy {
      service.validateReferralSentenceDataExistsInNDelius(referral)
    }
      .isInstanceOf(ConflictException::class.java)
      .hasMessageContaining("requirement linked to this referral with id: ${referral.id} and crn: ${referral.crn} no longer exists")

    verify {
      telemetryService.logToAppInsights(
        "Referral.allocate-to-group.ndelius-stale-sentence-data",
        match {
          it["referralId"] == referral.id.toString() &&
            it["sourcedFrom"] == "REQUIREMENT" &&
            it["eventId"] == "12345" &&
            it["statusCode"] == "404 NOT_FOUND"
        },
      )
    }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should pass when Licence Condition exists`() {
    // Given
    val referral = ReferralEntityFactory()
      .withSourcedFrom(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      .withEventId("12345")
      .produce()

    every {
      nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(referral.crn, "12345")
    } returns ClientResult.Success(HttpStatusCode.valueOf(200), mockk())

    // When / Then (should not throw)
    service.validateReferralSentenceDataExistsInNDelius(referral)

    verify { nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(referral.crn, "12345") }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should throw ConflictException when Licence Condition does not exist`() {
    // Given
    val referral = ReferralEntityFactory()
      .withSourcedFrom(ReferralEntitySourcedFrom.LICENCE_CONDITION)
      .withEventId("12345")
      .produce()

    every {
      nDeliusIntegrationApiClient.getLicenceConditionManagerDetails(referral.crn, "12345")
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/path",
      status = HttpStatusCode.valueOf(404),
      body = "Not found",
    )
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit

    // When / Then
    assertThatThrownBy {
      service.validateReferralSentenceDataExistsInNDelius(referral)
    }
      .isInstanceOf(ConflictException::class.java)
      .hasMessageContaining("licence condition linked to this referral with id: ${referral.id} and crn: ${referral.crn} no longer exists")

    verify {
      telemetryService.logToAppInsights(
        "Referral.allocate-to-group.ndelius-stale-sentence-data",
        match {
          it["referralId"] == referral.id.toString() &&
            it["sourcedFrom"] == "LICENCE_CONDITION" &&
            it["eventId"] == "12345" &&
            it["statusCode"] == "404 NOT_FOUND"
        },
      )
    }
  }

  @Test
  fun `validateReferralSentenceDataExistsInNDelius should throw BusinessException on network failure`() {
    // Given
    val referral = ReferralEntityFactory()
      .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
      .withEventId("12345")
      .produce()

    every {
      nDeliusIntegrationApiClient.getRequirementManagerDetails(referral.crn, "12345")
    } returns ClientResult.Failure.Other(
      method = HttpMethod.GET,
      path = "/path",
      exception = RuntimeException("Network error"),
      serviceName = "nDelius",
    )
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit

    // When / Then
    assertThatThrownBy {
      service.validateReferralSentenceDataExistsInNDelius(referral)
    }
      .isInstanceOf(BusinessException::class.java)
      .hasMessageContaining("unable to reach nDelius to verify sentence data")

    verify {
      telemetryService.logToAppInsights(
        "Referral.allocate-to-group.ndelius-validation-failure",
        match {
          it["referralId"] == referral.id.toString() &&
            it["errorType"] == "network" &&
            it["errorMessage"] == "Network error"
        },
      )
    }
  }
}
