package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import io.mockk.verifyOrder
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.HttpStatusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AmOrPm
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RescheduleSessionRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.SessionTime
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.ClientResult
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.UNKNOWN_USER_USERNAME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.AppointmentUpdateException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.BusinessException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.NotFoundException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.AttendeeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.NDeliusAppointmentEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceNDeliusOutcomeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionFacilitatorEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionNotesHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.FacilitatorType.REGULAR_FACILITATOR
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.AFTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.ATTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.UAAB
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType.GROUP
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType.ONE_TO_ONE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.FacilitatorEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ModuleEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ModuleSessionTemplateEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusAppointmentEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusDescriptionEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceNDeliusOutcomeEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendeeFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UserFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.AttendeeFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupMembershipFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.SessionFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ASSESSMENT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.ON_PROGRAMME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.SCHEDULED
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.UserActivityType.RECORD_ATTENDANCE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupMembershipRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceOutcomeTypeRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.UserAccessService.Access
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.AuthenticationUtils
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.SessionNameFormatter
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.Optional
import java.util.UUID

class SessionServiceTest {
  private val sessionRepository = mockk<SessionRepository>()
  private val scheduleService = mockk<ScheduleService>()
  private val programmeGroupMembershipRepository = mockk<ProgrammeGroupMembershipRepository>(relaxed = true)
  private val referralRepository = mockk<ReferralRepository>()
  private val facilitatorService = mockk<FacilitatorService>()
  private val sessionAttendanceOutcomeTypeRepository = mockk<SessionAttendanceOutcomeTypeRepository>()
  private val nDeliusIntegrationApiClient = mockk<NDeliusIntegrationApiClient>()
  private val sessionNameFormatter = SessionNameFormatter()
  private val referralStatusService = mockk<ReferralStatusService>()
  private val telemetryService = mockk<TelemetryService>()
  private val authenticationUtils = mockk<AuthenticationUtils>()
  private val userService = mockk<UserService>()
  private val fixedClock = Clock.fixed(Instant.now(), ZoneId.systemDefault())
  private val regionService = mockk<RegionService>()
  private val userAccessService = mockk<UserAccessService>()
  private val nDeliusAppointmentRepository = mockk<NDeliusAppointmentRepository>()
  private val referralStatusDescriptionRepository = mockk<ReferralStatusDescriptionRepository>()
  private val referralService = mockk<ReferralService>()
  private val programmeGroupRepository = mockk<ProgrammeGroupRepository>()
  private lateinit var service: SessionService
  private lateinit var sessionAttendanceTypeEntities: List<SessionAttendanceNDeliusOutcomeEntity>

  @BeforeEach
  fun setup() {
    service =
      SessionService(
        sessionRepository,
        scheduleService,
        programmeGroupMembershipRepository,
        facilitatorService,
        referralRepository,
        nDeliusIntegrationApiClient,
        sessionAttendanceOutcomeTypeRepository,
        sessionNameFormatter,
        referralStatusService,
        telemetryService,
        authenticationUtils,
        userService,
        regionService,
        fixedClock,
        userAccessService = userAccessService,
        nDeliusAppointmentRepository,
        referralService = referralService,
        referralStatusDescriptionRepository = referralStatusDescriptionRepository,
        programmeGroupRepository,
      )

    sessionAttendanceTypeEntities =
      listOf(
        SessionAttendanceNDeliusOutcomeEntityFactory().produce(),
        SessionAttendanceNDeliusOutcomeEntityFactory()
          .withCode(AFTC)
          .withDescription("Attended - Failed to Comply")
          .withAttendance(true)
          .withCompliant(false)
          .produce(),
        SessionAttendanceNDeliusOutcomeEntityFactory()
          .withCode(UAAB)
          .withDescription("Unacceptable Absence")
          .withAttendance(false)
          .withCompliant(false)
          .produce(),
      )

    every { authenticationUtils.getUsername() } returns "test-user"
    every { userAccessService.determineUserAccess("test-user", any()) } returns emptyMap()
    every { referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME) } returns
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()
  }

  @Test
  fun `should return a delete session caption for a post-programme review session`() {
    // Given
    val groupId = UUID.randomUUID()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withName("Post-programme review")
        .withModule(module)
        .produce()
    val referralEntity = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    every { sessionRepository.findByIdOrNull(any()) } returns sessionEntity
    every { sessionRepository.delete(any()) } returns Unit
    every { scheduleService.removeNDeliusAppointments(any(), any()) } returns Unit

    // When
    val result = service.deleteSession(groupId)

    // Then
    assertThat(result).isNotNull
    verify { sessionRepository.findByIdOrNull(any()) }
    verify { scheduleService.removeNDeliusAppointments(any(), any()) }
    verify { sessionRepository.delete(any()) }
  }

  @Test
  fun `should return a delete session caption for an one-to-one session`() {
    // Given
    val groupId = UUID.randomUUID()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(module)
        .withName("Getting started one-to-one")
        .produce()
    val referralEntity = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    every { sessionRepository.findByIdOrNull(any()) } returns sessionEntity
    every { sessionRepository.delete(any()) } returns Unit
    every { scheduleService.removeNDeliusAppointments(any(), any()) } returns Unit

    // When
    val result = service.deleteSession(groupId)

    // Then
    assertThat(result).isNotNull
    verify { sessionRepository.findByIdOrNull(any()) }
    verify { scheduleService.removeNDeliusAppointments(any(), any()) }
    verify { sessionRepository.delete(any()) }
  }

  @Test
  fun `should return a delete session caption for a group session`() {
    // Given
    val groupId = UUID.randomUUID()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Getting started").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    every { sessionRepository.findByIdOrNull(any()) } returns sessionEntity
    every { sessionRepository.delete(any()) } returns Unit
    every { scheduleService.removeNDeliusAppointments(any(), any()) } returns Unit

    // When
    val result = service.deleteSession(groupId)

    // Then
    assertThat(result).isNotNull
    verify { sessionRepository.findByIdOrNull(any()) }
    verify { scheduleService.removeNDeliusAppointments(any(), any()) }
    verify { sessionRepository.delete(any()) }
  }

  @Test
  fun `should allow adding an attendee to a past session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()

    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroup = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val moduleSessionTemplate = ModuleSessionTemplateEntityFactory().withName("Template 1").produce()
    val session = SessionFactory()
      .withProgrammeGroup(programmeGroup)
      .withModuleSessionTemplate(moduleSessionTemplate)
      .withStartsAt(LocalDateTime.now(fixedClock).minusDays(1))
      .withEndsAt(LocalDateTime.now(fixedClock).minusDays(1).plusHours(1))
      .produce()
    session.sessionFacilitators.add(SessionFacilitatorEntity(facilitator, session, REGULAR_FACILITATOR))

    val referral =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Doe").produce()

    every { sessionRepository.findById(sessionId) } returns Optional.of(session)
    every { referralRepository.findById(referralId) } returns Optional.of(referral)
    every { sessionRepository.save(session) } returns session
    every { scheduleService.createNdeliusAppointmentsForSessions(any()) } returns Unit

    // When
    val result = service.updateSessionAttendees(sessionId, listOf(referralId))

    // Then
    assertThat(result).isEqualTo("John Doe has been added to this session.")
    assertThat(session.attendees).hasSize(1)
    assertThat(session.attendees.single().referral.id).isEqualTo(referralId)

    verify { sessionRepository.findById(sessionId) }
    verify { referralRepository.findById(referralId) }
    verify { sessionRepository.save(session) }
    verify {
      scheduleService.createNdeliusAppointmentsForSessions(
        match { attendees -> attendees.single().referral.id == referralId },
      )
    }
    verify(exactly = 0) { scheduleService.removeNDeliusAppointments(any(), any()) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should update session attendees and return message for added attendees`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId1 = UUID.randomUUID()
    val referralId2 = UUID.randomUUID()
    val referralIds = listOf(referralId1, referralId2)

    val programmeGroup = ProgrammeGroupFactory().produce()
    val moduleSessionTemplate = ModuleSessionTemplateEntityFactory().withName("Template 1").produce()
    val session =
      SessionFactory()
        .withProgrammeGroup(programmeGroup)
        .withModuleSessionTemplate(moduleSessionTemplate)
        .produce()
    val referral1 =
      ReferralEntityFactory().withId(referralId1).withPersonForename("John").withPersonSurname("Doe").produce()
    val referral2 =
      ReferralEntityFactory().withId(referralId2).withPersonForename("Jane").withPersonSurname("Smith").produce()

    every { sessionRepository.findById(sessionId) } returns Optional.of(session)
    every { referralRepository.findById(referralId1) } returns Optional.of(referral1)
    every { referralRepository.findById(referralId2) } returns Optional.of(referral2)
    every { sessionRepository.save(session) } returns session
    every { scheduleService.removeNDeliusAppointments(emptyList(), listOf(session)) } returns Unit
    every { scheduleService.createNdeliusAppointmentsForSessions(any()) } returns Unit

    // When
    val result = service.updateSessionAttendees(sessionId, referralIds)

    // Then
    assertThat(result).isEqualTo("John Doe, Jane Smith have been added to this session.")
    assertThat(session.attendees).hasSize(2)
    assertThat(session.attendees[0].referral.id).isEqualTo(referralId1)
    assertThat(session.attendees[1].referral.id).isEqualTo(referralId2)

    verify { sessionRepository.findById(sessionId) }
    verify { referralRepository.findById(referralId1) }
    verify { referralRepository.findById(referralId2) }
    verify { sessionRepository.save(session) }
    verify { scheduleService.createNdeliusAppointmentsForSessions(attendees = session.attendees) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should update session attendees and return message for removed attendees`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId1 = UUID.randomUUID()
    val referralIds = emptyList<UUID>()

    val programmeGroup = ProgrammeGroupFactory().produce()
    val moduleSessionTemplate = ModuleSessionTemplateEntityFactory().withName("Template 1").produce()
    val session =
      SessionFactory()
        .withProgrammeGroup(programmeGroup)
        .withModuleSessionTemplate(moduleSessionTemplate)
        .withStartsAt(LocalDateTime.now(fixedClock).plusDays(1))
        .withEndsAt(LocalDateTime.now(fixedClock).plusDays(1).plusHours(1))
        .produce()
    val referral1 =
      ReferralEntityFactory().withId(referralId1).withPersonForename("John").withPersonSurname("Doe").produce()
    session.attendees.add(AttendeeEntity(referral = referral1, session = session))

    val nDeliusAppointmentId = UUID.randomUUID()
    session.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = session,
        referral = referral1,
      ),
    )

    every { sessionRepository.findById(sessionId) } returns Optional.of(session)
    every { sessionRepository.save(session) } returns session
    every { scheduleService.removeNDeliusAppointments(any(), listOf(session)) } returns Unit

    // When
    val result = service.updateSessionAttendees(sessionId, referralIds)

    // Then
    assertThat(result).isEqualTo("John Doe has been removed from this session.")
    assertThat(session.attendees).isEmpty()

    verify { sessionRepository.findById(sessionId) }
    verify { sessionRepository.save(session) }
    verify {
      scheduleService.removeNDeliusAppointments(
        match { appointments -> appointments.single().ndeliusAppointmentId == nDeliusAppointmentId },
        listOf(session),
      )
    }
    verify(exactly = 0) { scheduleService.createNdeliusAppointmentsForSessions(any()) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should update session attendees and return message for both added and removed attendees`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId1 = UUID.randomUUID()
    val referralId2 = UUID.randomUUID()
    val referralIds = listOf(referralId2)

    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroup = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val moduleSessionTemplate = ModuleSessionTemplateEntityFactory().withName("Template 1").produce()
    val session = SessionFactory()
      .withProgrammeGroup(programmeGroup)
      .withModuleSessionTemplate(moduleSessionTemplate)
      .withStartsAt(LocalDateTime.now(fixedClock).plusDays(1))
      .withEndsAt(LocalDateTime.now(fixedClock).plusDays(1).plusHours(1))
      .produce()
    val referral1 =
      ReferralEntityFactory().withId(referralId1).withPersonForename("John").withPersonSurname("Doe").produce()
    val referral2 =
      ReferralEntityFactory().withId(referralId2).withPersonForename("Jane").withPersonSurname("Smith").produce()
    session.attendees.add(AttendeeEntity(referral = referral1, session = session))
    session.sessionFacilitators.add(SessionFacilitatorEntity(facilitator, session, REGULAR_FACILITATOR))

    val nDeliusAppointmentId = UUID.randomUUID()
    session.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = session,
        referral = referral1,
      ),
    )

    every { sessionRepository.findById(sessionId) } returns Optional.of(session)
    every { referralRepository.findById(referralId2) } returns Optional.of(referral2)
    every { sessionRepository.save(session) } returns session
    every { scheduleService.removeNDeliusAppointments(any(), listOf(session)) } returns Unit
    every { scheduleService.createNdeliusAppointmentsForSessions(any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.updateSessionAttendees(sessionId, referralIds)

    // Then
    assertThat(result).isEqualTo("Jane Smith has been added to this session. John Doe has been removed from this session.")
    assertThat(session.attendees).hasSize(1)
    assertThat(session.attendees[0].referral.id).isEqualTo(referralId2)

    verify { sessionRepository.findById(sessionId) }
    verify { referralRepository.findById(referralId2) }
    verify { sessionRepository.save(session) }
    verify {
      scheduleService.removeNDeliusAppointments(
        match { appointments -> appointments.single().ndeliusAppointmentId == nDeliusAppointmentId },
        listOf(session),
      )
    }
    verify {
      scheduleService.createNdeliusAppointmentsForSessions(
        match { attendees -> attendees.single().referral.id == referralId2 },
      )
    }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should not call nDelius when session attendees are unchanged`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralIds = listOf(referralId)

    val programmeGroup = ProgrammeGroupFactory().produce()
    val moduleSessionTemplate = ModuleSessionTemplateEntityFactory().withName("Template 1").produce()
    val session =
      SessionFactory()
        .withProgrammeGroup(programmeGroup)
        .withModuleSessionTemplate(moduleSessionTemplate)
        .produce()
    val referral =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Doe").produce()
    session.attendees.add(AttendeeEntity(referral = referral, session = session))
    session.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = UUID.randomUUID(),
        session = session,
        referral = referral,
      ),
    )

    every { sessionRepository.findById(sessionId) } returns Optional.of(session)
    every { sessionRepository.save(session) } returns session
    every { scheduleService.removeNDeliusAppointments(emptyList(), listOf(session)) } returns Unit

    // When
    val result = service.updateSessionAttendees(sessionId, referralIds)

    // Then
    assertThat(result).isEqualTo("No changes were made")
    assertThat(session.attendees).hasSize(1)
    assertThat(session.attendees.single().referral.id).isEqualTo(referralId)

    verify { sessionRepository.findById(sessionId) }
    verify { sessionRepository.save(session) }
    verify(exactly = 0) { scheduleService.removeNDeliusAppointments(emptyList(), listOf(session)) }
    verify(exactly = 0) { scheduleService.createNdeliusAppointmentsForSessions(any()) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `rescheduleSessions should update nDelius appointments for single session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val request =
      RescheduleSessionRequest(
        sessionStartDate = LocalDate.now().plusDays(1),
        sessionStartTime = SessionTime(10, 0, AmOrPm.AM),
        rescheduleOtherSessions = false,
      )

    val facilitator = FacilitatorEntityFactory().produce()
    val group = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val moduleSessionTemplate = ModuleSessionTemplateEntityFactory().withName("session 1").produce()
    val session =
      SessionFactory()
        .withProgrammeGroup(group)
        .withModuleSessionTemplate(moduleSessionTemplate)
        .withStartsAt(LocalDateTime.now().plusDays(1))
        .produce()

    val appointment =
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = UUID.randomUUID(),
        session = session,
        referral = ReferralEntityFactory().produce(),
      )
    session.ndeliusAppointments.add(appointment)
    session.sessionFacilitators.add(SessionFacilitatorEntity(facilitator, session, REGULAR_FACILITATOR))

    every { sessionRepository.findById(sessionId) } returns Optional.of(session)
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        status = HttpStatus.OK,
        body = Unit,
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    service.rescheduleSessions(sessionId, request)

    // Then
    verify { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.success",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `rescheduleSessions should update nDelius appointments for all shifted sessions`() {
    // Given
    val sessionId = UUID.randomUUID()
    val sessionStartDate = LocalDate.now().plusDays(1)
    val request =
      RescheduleSessionRequest(
        sessionStartDate = sessionStartDate,
        sessionStartTime = SessionTime(11, 0, AmOrPm.AM),
        rescheduleOtherSessions = true,
      )

    val facilitator = FacilitatorEntityFactory().produce()
    val group = ProgrammeGroupFactory().withId(UUID.randomUUID()).withTreatmentManager(facilitator).produce()
    val template1 =
      ModuleSessionTemplateEntityFactory()
        .withName("session 1")
        .withSessionNumber(1)
        .withSessionType(GROUP)
        .produce()
    val template2 =
      ModuleSessionTemplateEntityFactory()
        .withName("session 2")
        .withSessionNumber(2)
        .withSessionType(GROUP)
        .produce()

    val session1Start =
      LocalDateTime
        .now()
        .plusDays(1)
        .withHour(10)
        .withMinute(0)
        .withSecond(0)
        .withNano(0)
    val session2Start =
      LocalDateTime
        .now()
        .plusDays(2)
        .withHour(10)
        .withMinute(0)
        .withSecond(0)
        .withNano(0)

    val session1 =
      SessionFactory()
        .withId(sessionId)
        .withProgrammeGroup(group)
        .withModuleSessionTemplate(template1)
        .withStartsAt(session1Start)
        .withEndsAt(session1Start.plusHours(1))
        .produce()

    val session2 =
      SessionFactory()
        .withId(UUID.randomUUID())
        .withProgrammeGroup(group)
        .withModuleSessionTemplate(template2)
        .withStartsAt(session2Start)
        .withEndsAt(session2Start.plusHours(1))
        .produce()

    group.sessions.add(session1)
    group.sessions.add(session2)

    session1.sessionFacilitators.add(SessionFacilitatorEntity(facilitator, session1, REGULAR_FACILITATOR))
    session2.sessionFacilitators.add(SessionFacilitatorEntity(facilitator, session2, REGULAR_FACILITATOR))

    val appointment1 =
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = UUID.randomUUID(),
        session = session1,
        referral = ReferralEntityFactory().produce(),
      )
    session1.ndeliusAppointments.add(appointment1)

    val appointment2 =
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = UUID.randomUUID(),
        session = session2,
        referral = ReferralEntityFactory().produce(),
      )
    session2.ndeliusAppointments.add(appointment2)

    every { sessionRepository.findById(sessionId) } returns Optional.of(session1)
    every { programmeGroupMembershipRepository.existsByProgrammeGroupId(any()) } returns true
    every { scheduleService.moveSessionsOntoSlots(any(), any(), any()) } returns Unit
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        status = HttpStatus.OK,
        body = Unit,
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    service.rescheduleSessions(sessionId, request)

    // Then
    verify(exactly = 1) { scheduleService.moveSessionsOntoSlots(any(), listOf(session2), any()) }
    verify(exactly = 1) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.success",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `should save a new session attendance`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify { sessionRepository.findById(any()) }
    verify { programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any()) }
    verify { sessionRepository.save(any()) }
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == nDeliusAppointmentId },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.success",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "success",
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should handle missing appointments error by re-creating and retrying`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralId2 = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendee2 = SessionAttendeeFactory().withReferralId(referralId2).produce()
    val sessionAttendance =
      SessionAttendanceFactory().withAttendees(listOf(sessionAttendee, sessionAttendee2)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val referralEntity2 =
      ReferralEntityFactory().withId(referralId2).withPersonForename("Joe").withPersonSurname("Blob").produce()
    val sessionEntity =
      SessionFactory()
        .withId(sessionId)
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
            AttendeeFactory()
              .withReferral(referralEntity2)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val nDeliusAppointmentId = UUID.randomUUID()
    val nDeliusAppointmentId2 = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        id = nDeliusAppointmentId,
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        id = nDeliusAppointmentId2,
        ndeliusAppointmentId = nDeliusAppointmentId2,
        session = sessionEntity,
        referral = referralEntity2,
      ),
    )

    every { sessionRepository.findById(sessionEntity.id!!) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns ProgrammeGroupMembershipFactory().produce()
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns UserFactory().produce()

    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(sessionEntity.ndeliusAppointments.first().id!!) } returns listOf(
      sessionEntity.ndeliusAppointments.first(),
    )
    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(sessionEntity.ndeliusAppointments.last().id!!) } returns listOf(
      sessionEntity.ndeliusAppointments.last(),
    )
    every { scheduleService.recreateMissingNDeliusAppointments(any(), any()) } just Runs

    // First call fails, second call succeeds
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.POST,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Could not find appointments with references: [$nDeliusAppointmentId]"}""",
      ) andThen
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify(exactly = 2) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(exactly = 1) { scheduleService.recreateMissingNDeliusAppointments(any(), any()) }
  }

  @Test
  fun `should handle missing appointment error by re-creating`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns ProgrammeGroupMembershipFactory().produce()
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns UserFactory().produce()

    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(any()) } returns listOf(sessionEntity.ndeliusAppointments.first())
    every { scheduleService.recreateMissingNDeliusAppointments(any(), any()) } just Runs

    // First call fails, second call succeeds
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.POST,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Could not find appointments with references: [$nDeliusAppointmentId]"}""",
      ) andThen
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify(exactly = 1) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(exactly = 1) { scheduleService.recreateMissingNDeliusAppointments(any(), any()) }
  }

  @Test
  fun `should handle missing appointment re-creating error`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns ProgrammeGroupMembershipFactory().produce()
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns UserFactory().produce()

    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(any()) } returns listOf(sessionEntity.ndeliusAppointments.first())
    every {
      scheduleService.recreateMissingNDeliusAppointments(
        any(),
        any(),
      )
    } throws BusinessException("Failure to create appointments")

    // First call fails, second call succeeds
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.POST,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Could not find appointments with references: [$nDeliusAppointmentId]"}""",
      ) andThen
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )

    // When/Then
    assertThrows<BusinessException> {
      service.saveSessionAttendance(sessionId, sessionAttendance)
    }

    verify(exactly = 1) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(exactly = 1) { scheduleService.recreateMissingNDeliusAppointments(any(), any()) }
  }

  @Test
  fun `should save a new session attendance and update nDelius when notes are present`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionNotes = "Some session notes"
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withSessionNotes(sessionNotes).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val ndeliusAppointmentId = UUID.randomUUID()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = ndeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match {
          it.appointments.any { app ->
            app.notes == sessionNotes &&
              app.reference == ndeliusAppointmentId
          }
        },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.success",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "success",
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should save a new session attendance and NOT update nDelius when notes are blank`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withSessionNotes(" ").produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(exactly = 0) {
      telemetryService.logToAppInsights(
        eventName = any(),
        integrationActionType = any(),
        outcome = any(),
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should throw a session not found exception on save a new session attendance`() {
    // Given
    val sessionId = UUID.randomUUID()
    val sessionAttendance = SessionAttendanceFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.empty()

    // When
    val exception =
      assertThrows<NotFoundException> {
        service.saveSessionAttendance(sessionId, sessionAttendance)
      }

    // Then
    assertTrue(exception.message!!.contains("Session not found with id: $sessionId"))
    verify { sessionRepository.findById(any()) }
  }

  @Test
  fun `should throw a programme group membership not found exception on save a new session attendance`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(listOf(SessionAttendeeFactory().withReferralId(referralId).produce()))
        .produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupId = UUID.randomUUID()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(programmeGroupId)
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(
        any(),
        any(),
      )
    } returns null
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val exception =
      assertThrows<NotFoundException> {
        service.saveSessionAttendance(sessionId, sessionAttendance)
      }

    // Then
    assertTrue(
      exception.message!!
        .contains("Programme group membership not found with referralId: $referralId and programmeGroupId: $programmeGroupId"),
    )
    verify { sessionRepository.findById(any()) }
    verify { programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any()) }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should throw exception when submitting attendance for someone who is not an attendee of the session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val attendeeReferralId = UUID.randomUUID()
    val nonAttendeeReferralId = UUID.randomUUID()
    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(listOf(SessionAttendeeFactory().withReferralId(nonAttendeeReferralId).produce()))
        .produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(ModuleEntityFactory().withName("Module 1").produce())
        .withName("Getting started")
        .produce()
    val attendeeReferralEntity =
      ReferralEntityFactory().withId(attendeeReferralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(attendeeReferralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)

    // When
    val exception =
      assertThrows<BusinessException> {
        service.saveSessionAttendance(sessionId, sessionAttendance)
      }

    // Then
    assertTrue(exception.message!!.contains("$nonAttendeeReferralId are not attendees of this session"))
    verify(exactly = 0) { sessionRepository.save(any()) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should save attendance for a removed PoP using their soft-deleted group membership`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(ModuleEntityFactory().withName("Module 1").produce())
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    // The PoP has been removed from the group, so their only membership is soft-deleted.
    val deletedMembership =
      ProgrammeGroupMembershipFactory()
        .withReferral(referralEntity)
        .withProgrammeGroup(programmeGroupEntity)
        .withDeletedAt(LocalDateTime.now())
        .produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns deletedMembership
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify { programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any()) }
    verify { sessionRepository.save(any()) }
  }

  @Test
  fun `should throw a lead facilitator not found exception on save a new session attendance`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(listOf(SessionAttendeeFactory().withReferralId(referralId).produce()))
        .produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)

    // When
    val exception =
      assertThrows<BusinessException> {
        service.saveSessionAttendance(sessionId, sessionAttendance)
      }

    // Then
    assertTrue(exception.message!!.contains("Regular facilitator not found for session: ${sessionEntity.id}"))
  }

  @Test
  fun `should return a record attendance with attended and complied attendance`() {
    // Given
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Getting started").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withName("Template 1")
        .withModule(module)
        .produce()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionId = UUID.randomUUID()
    val sessionEntity =
      SessionFactory()
        .withId(sessionId)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.attendances =
      mutableSetOf(
        SessionAttendanceEntityFactory()
          .withSession(sessionEntity)
          .withOutcomeType(SessionAttendanceNDeliusOutcomeEntityFactory().produce())
          .withGroupMembership(ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce())
          .produce(),
      )

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { sessionAttendanceOutcomeTypeRepository.findAll() } returns sessionAttendanceTypeEntities

    // When
    val result = service.getRecordAttendanceBySessionId(sessionId, listOf(referralId))

    // Then
    assertThat(result).isNotNull()
    assertThat(result.sessionTitle).isEqualTo("Template 1")
    assertThat(result.groupRegionName).isEqualTo("TEST REGION")
    assertThat(result.sessionModule).isEqualTo("Getting started 1")
    assertThat(result.people).hasSize(1)
    assertThat(result.people[0].referralId).isEqualTo(referralId)
    assertThat(result.people[0].crn).isEqualTo(referralEntity.crn)
    assertThat(result.people[0].name.forename).isEqualTo(referralEntity.personForename)
    assertThat(result.people[0].name.surname).isEqualTo(referralEntity.personSurname)
    assertThat(result.people[0].attendance!!.text).isEqualTo("Attended")
    assertThat(result.people[0].options).hasSize(3)
    assertThat(result.people[0].options!!.map { it.value })
      .containsExactly("ATTC", "AFTC", "UAAB")
    assertThat(result.people[0].options!!.map { it.text })
      .containsExactly("Yes - attended", "Attended but failed to comply", "No - did not attend")

    verify { sessionRepository.findById(any()) }
    verify { sessionAttendanceOutcomeTypeRepository.findAll() }
  }

  @Test
  fun `should return a record attendance with attended and did not comply attendance`() {
    // Given
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withName("Template 1")
        .withModule(module)
        .produce()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionId = UUID.randomUUID()
    val sessionEntity =
      SessionFactory()
        .withId(sessionId)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.attendances =
      mutableSetOf(
        SessionAttendanceEntityFactory()
          .withSession(sessionEntity)
          .withOutcomeType(
            SessionAttendanceNDeliusOutcomeEntityFactory()
              .withCode(AFTC)
              .withDescription("Attended - Failed to Comply")
              .withAttendance(true)
              .withCompliant(false)
              .produce(),
          ).withGroupMembership(ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce())
          .produce(),
      )

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { sessionAttendanceOutcomeTypeRepository.findAll() } returns sessionAttendanceTypeEntities

    // When
    val result = service.getRecordAttendanceBySessionId(sessionId, null)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.people).hasSize(1)
    assertThat(result.people[0].attendance!!.text).isEqualTo("Attended but failed to comply")
    assertThat(result.people[0].attendance!!.code).isEqualTo("AFTC")

    verify { sessionRepository.findById(any()) }
  }

  @Test
  fun `should return a record attendance with did not attend attendance`() {
    // Given
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withName("Template 1")
        .withModule(module)
        .produce()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionId = UUID.randomUUID()
    val sessionEntity =
      SessionFactory()
        .withId(sessionId)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.attendances =
      mutableSetOf(
        SessionAttendanceEntityFactory()
          .withSession(sessionEntity)
          .withOutcomeType(
            SessionAttendanceNDeliusOutcomeEntityFactory()
              .withCode(UAAB)
              .withDescription("Unacceptable Absence")
              .withAttendance(false)
              .withCompliant(false)
              .produce(),
          ).withGroupMembership(ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce())
          .produce(),
      )

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { sessionAttendanceOutcomeTypeRepository.findAll() } returns sessionAttendanceTypeEntities

    // When
    val result = service.getRecordAttendanceBySessionId(sessionId, null)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.people).hasSize(1)
    assertThat(result.people[0].attendance!!.text).isEqualTo("Did not attend")

    verify { sessionRepository.findById(any()) }
  }

  @Test
  fun `should return a record attendance with no attendance`() {
    // Given
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity = ProgrammeGroupFactory().withTreatmentManager(facilitator).produce()
    val module = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withName("Template 1")
        .withModule(module)
        .produce()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionId = UUID.randomUUID()
    val sessionEntity =
      SessionFactory()
        .withId(sessionId)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .withAttendees(
          listOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ) as MutableList<AttendeeEntity>,
        ).withIsCatchup(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.attendances = mutableSetOf()
    every { sessionAttendanceOutcomeTypeRepository.findAll() } returns sessionAttendanceTypeEntities
    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)

    // When
    val result = service.getRecordAttendanceBySessionId(sessionId, null)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.people).hasSize(1)
    assertThat(result.people[0].attendance).isNull()

    verify { sessionRepository.findById(any()) }
  }

  @Test
  fun `should throw a not found exception when session id doesn't exist on return a record attendance`() {
    // Given
    val sessionId = UUID.randomUUID()
    every { sessionRepository.findById(any()) } returns Optional.empty()

    // When
    val exception =
      assertThrows<NotFoundException> {
        service.getRecordAttendanceBySessionId(sessionId, null)
      }

    // Then
    assertTrue(
      exception.message!!.contains("Session not found with id: $sessionId"),
    )
    verify { sessionRepository.findById(any()) }
  }

  @Test
  fun `should check and publish completion event when saving attendance on post-programme review session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val postProgrammeModule = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(postProgrammeModule)
        .withName("Post-programme review")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralStatusService.checkAndPublishCompletionEvent(any()) } returns true
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify { referralStatusService.checkAndPublishCompletionEvent(referralId) }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = "RECORD_ATTENDANCE",
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not check completion event when saving attendance on non post-programme review session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val regularModule = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(regularModule)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralStatusService.checkAndPublishCompletionEvent(any()) }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = "RECORD_ATTENDANCE",
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not check completion event when saving attendance on placeholder post-programme review session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val postProgrammeModule = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(postProgrammeModule)
        .withName("Post-programme review")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralStatusService.checkAndPublishCompletionEvent(any()) }
    verify(exactly = 0) {
      telemetryService.logToAppInsights(
        eventName = any(),
        integrationActionType = any(),
        outcome = any(),
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should check and publish programme started event when saving attendance on pre-group one-to-one session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group one-to-ones").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group one-to-one")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val statusHistories = ReferralStatusHistoryEntityFactory().produce(
      referralEntity,
      ReferralStatusDescriptionEntityFactory().withReferralStatusType(ON_PROGRAMME).produce(),
    )
    referralEntity.statusHistories = mutableListOf(statusHistories)
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralStatusService.checkAndPublishProgrammeStartedEvent(any()) } returns true
    every { referralRepository.findById(any()) } returns Optional.of(referralEntity)
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user
    every { referralStatusDescriptionRepository.findByReferralStatusType(any()) } returns ReferralStatusDescriptionEntityFactory().withReferralStatusType(
      ON_PROGRAMME,
    ).produce()

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify { referralStatusService.checkAndPublishProgrammeStartedEvent(referralId) }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = "RECORD_ATTENDANCE",
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not check programme started event when saving attendance on non pre-group one-to-one session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val regularModule = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(regularModule)
        .withName("Getting started")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralStatusService.checkAndPublishProgrammeStartedEvent(any()) }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = "RECORD_ATTENDANCE",
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not check programme started event when saving attendance on placeholder pre-group one-to-one session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group one-to-ones").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group one-to-one")
        .produce()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val statusHistories = ReferralStatusHistoryEntityFactory().produce(
      referralEntity,
      ReferralStatusDescriptionEntityFactory().withReferralStatusType(ON_PROGRAMME).produce(),
    )
    referralEntity.statusHistories = mutableListOf(statusHistories)
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(true)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(any()) } returns Optional.of(referralEntity)
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user
    every { referralStatusDescriptionRepository.findByReferralStatusType(any()) } returns ReferralStatusDescriptionEntityFactory().withReferralStatusType(
      ON_PROGRAMME,
    ).produce()

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralStatusService.checkAndPublishProgrammeStartedEvent(any()) }
    verify(exactly = 0) {
      telemetryService.logToAppInsights(
        eventName = any(),
        integrationActionType = any(),
        outcome = any(),
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not fail attendance save when programme started event check throws after nDelius update`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Pre-group one-to-ones")

    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(listOf(SessionAttendeeFactory().withReferralId(referralId).produce()))
        .produce()

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralStatusService.checkAndPublishProgrammeStartedEvent(any()) } throws RuntimeException("event failure")
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify { referralStatusService.checkAndPublishProgrammeStartedEvent(referralId) }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should check completion event for each attendee when saving attendance on post-programme review session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId1 = UUID.randomUUID()
    val referralId2 = UUID.randomUUID()
    val sessionAttendee1 = SessionAttendeeFactory().withReferralId(referralId1).produce()
    val sessionAttendee2 = SessionAttendeeFactory().withReferralId(referralId2).produce()
    val sessionAttendance =
      SessionAttendanceFactory().withAttendees(listOf(sessionAttendee1, sessionAttendee2)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val postProgrammeModule = ModuleEntityFactory().withName("Post-programme reviews").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(postProgrammeModule)
        .withName("Post-programme review")
        .produce()
    val referralEntity1 =
      ReferralEntityFactory().withId(referralId1).withPersonForename("John").withPersonSurname("Smith").produce()
    val referralEntity2 =
      ReferralEntityFactory().withId(referralId2).withPersonForename("Jane").withPersonSurname("Doe").produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity1)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
            AttendeeFactory()
              .withReferral(referralEntity2)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralStatusService.checkAndPublishCompletionEvent(any()) } returns true
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity1
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify { referralStatusService.checkAndPublishCompletionEvent(referralId1) }
    verify { referralStatusService.checkAndPublishCompletionEvent(referralId2) }
    verify(exactly = 0) {
      telemetryService.logToAppInsights(
        eventName = any(),
        integrationActionType = any(),
        outcome = any(),
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referralEntity = any(ReferralEntity::class),
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }

    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not save or update ndelius when outcome and notes are unchanged`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity))
    recordAttendanceOnSession(sessionEntity, referralEntity, ATTC, notes = "Some session notes")

    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId)
              .withOutcomeCode(ATTC)
              .withSessionNotes("Some session notes")
              .produce(),
          ),
        ).produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    assertThat(sessionEntity.attendances).hasSize(1)
    verify(exactly = 0) { sessionRepository.save(any()) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should update nDelius with new notes when outcome is unchanged`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity))
    recordAttendanceOnSession(sessionEntity, referralEntity, ATTC, notes = "Old session notes")

    val ndeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = ndeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId)
              .withOutcomeCode(ATTC)
              .withSessionNotes("New session notes")
              .produce(),
          ),
        ).produce()

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(sessionEntity.attendances).hasSize(2)
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match {
          it.appointments.single().reference == ndeliusAppointmentId &&
            it.appointments.single().notes == "New session notes" &&
            it.appointments
              .single()
              .outcome
              ?.code == ATTC.name
        },
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not save or update ndelius when outcome is unchanged and no notes were ever recorded`() {
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity))
    recordAttendanceOnSession(sessionEntity, referralEntity, ATTC) // no notes

    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(listOf(SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(ATTC).produce()))
        .produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)

    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    assertThat(sessionEntity.attendances).hasSize(1)
    verify(exactly = 0) { sessionRepository.save(any()) }
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should only send changed attendees to nDelius when submission includes unchanged attendees`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId1 = UUID.randomUUID()
    val referralId2 = UUID.randomUUID()
    val referralEntity1 =
      ReferralEntityFactory().withId(referralId1).withPersonForename("John").withPersonSurname("Smith").produce()
    val referralEntity2 =
      ReferralEntityFactory().withId(referralId2).withPersonForename("Jane").withPersonSurname("Doe").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity1, referralEntity2))
    recordAttendanceOnSession(sessionEntity, referralEntity1, ATTC, notes = "Some session notes")

    val ndeliusAppointmentId1 = UUID.randomUUID()
    val ndeliusAppointmentId2 = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = ndeliusAppointmentId1,
        session = sessionEntity,
        referral = referralEntity1,
      ),
    )
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = ndeliusAppointmentId2,
        session = sessionEntity,
        referral = referralEntity2,
      ),
    )

    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId1)
              .withOutcomeCode(ATTC)
              .withSessionNotes("Some session notes")
              .produce(),
            SessionAttendeeFactory()
              .withReferralId(referralId2)
              .withOutcomeCode(UAAB)
              .produce(),
          ),
        ).produce()

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity2).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB).produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity2
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == ndeliusAppointmentId2 },
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should not fail attendance save when completion event check throws after nDelius update`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")

    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(listOf(SessionAttendeeFactory().withReferralId(referralId).produce()))
        .produce()

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralStatusService.checkAndPublishCompletionEvent(any()) } throws RuntimeException("event failure")
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { programmeGroupMembershipRepository.findCurrentGroupByReferralId(any()) } returns programmeGroupMembershipEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify { referralStatusService.checkAndPublishCompletionEvent(referralId) }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should successfully update NDelius appointments for multiple sessions`() {
    // Given
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce(),
    )

    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))

    // Then
    assertThat { result }.isNotNull
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == nDeliusAppointmentId },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.success",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `should fail to update NDelius appointments for multiple sessions`() {
    // Given
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce(),
    )

    every {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(any())
    } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/path",
        status = HttpStatusCode.valueOf(404),
        body = "Not found",
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception =
      assertThrows<AppointmentUpdateException> {
        service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))
      }

    // Then
    assertThat { exception }.isNotNull
    assertTrue(
      exception.message!!.contains("Failure to update appointments"),
    )
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == nDeliusAppointmentId },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.failure",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `should recreate missing NDelius appointments when updating multiple sessions`() {
    // Given
    val missingReferral = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val remainingReferral = ReferralEntityFactory().withPersonForename("Jane").withPersonSurname("Doe").produce()
    val missingSession = sessionWithAttendees(listOf(missingReferral), moduleName = "Module 1")
    val remainingSession = sessionWithAttendees(listOf(remainingReferral), moduleName = "Module 2")
    val missingAppointmentId = UUID.randomUUID()
    val remainingAppointmentId = UUID.randomUUID()
    val missingAppointment =
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(missingAppointmentId)
        .withSession(missingSession)
        .withReferral(missingReferral)
        .produce()
    missingSession.ndeliusAppointments.add(missingAppointment)
    remainingSession.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(remainingAppointmentId)
        .withSession(remainingSession)
        .withReferral(remainingReferral)
        .produce(),
    )

    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(missingAppointmentId) } returns
      listOf(missingAppointment)
    every { scheduleService.recreateMissingNDeliusAppointments(any(), any()) } just Runs
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Could not find appointments with references: [$missingAppointmentId]"}""",
      ) andThen ClientResult.Success(HttpStatus.NO_CONTENT, Unit)

    // When
    service.updateNDeliusAppointmentsForSessions(listOf(missingSession, remainingSession))

    // Then
    verify(exactly = 1) {
      nDeliusAppointmentRepository.findByNdeliusAppointmentId(missingAppointmentId)
    }
    verify {
      scheduleService.recreateMissingNDeliusAppointments(
        match { appointments -> appointments.single().ndeliusAppointmentId == missingAppointmentId },
        match { requests -> requests.single().reference == missingAppointmentId },
      )
    }
    verify(exactly = 2) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { request ->
          request.appointments.size == 1 && request.appointments.single().reference == remainingAppointmentId
        },
      )
    }
    verifyOrder {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { request -> request.appointments.map { it.reference } == listOf(remainingAppointmentId) },
      )
      scheduleService.recreateMissingNDeliusAppointments(any(), any())
    }
  }

  @Test
  fun `should not recreate missing NDelius appointments when updating the remaining appointments fails`() {
    // Given
    val missingReferral = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val remainingReferral = ReferralEntityFactory().withPersonForename("Jane").withPersonSurname("Doe").produce()
    val missingSession = sessionWithAttendees(listOf(missingReferral), moduleName = "Module 1")
    val remainingSession = sessionWithAttendees(listOf(remainingReferral), moduleName = "Module 2")
    val missingAppointmentId = UUID.randomUUID()
    val missingAppointment =
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(missingAppointmentId)
        .withSession(missingSession)
        .withReferral(missingReferral)
        .produce()
    missingSession.ndeliusAppointments.add(missingAppointment)
    remainingSession.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withSession(remainingSession)
        .withReferral(remainingReferral)
        .produce(),
    )

    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(missingAppointmentId) } returns
      listOf(missingAppointment)
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Could not find appointments with references: [$missingAppointmentId]"}""",
      ) andThen ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Only permissible absences can be recorded for a future attendance"}""",
      )

    // When
    assertThrows<AppointmentUpdateException> {
      service.updateNDeliusAppointmentsForSessions(listOf(missingSession, remainingSession))
    }

    // Then
    verify(exactly = 2) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(exactly = 0) { scheduleService.recreateMissingNDeliusAppointments(any(), any()) }
  }

  @Test
  fun `should fail when NDelius returns an unrelated bad request while updating multiple sessions`() {
    // Given
    val firstReferral = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val secondReferral = ReferralEntityFactory().withPersonForename("Jane").withPersonSurname("Doe").produce()
    val firstSession = sessionWithAttendees(listOf(firstReferral), moduleName = "Module 1")
    val secondSession = sessionWithAttendees(listOf(secondReferral), moduleName = "Module 2")
    val firstAppointmentId = UUID.randomUUID()
    val secondAppointmentId = UUID.randomUUID()
    firstSession.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(firstAppointmentId)
        .withSession(firstSession)
        .withReferral(firstReferral)
        .produce(),
    )
    secondSession.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(secondAppointmentId)
        .withSession(secondSession)
        .withReferral(secondReferral)
        .produce(),
    )

    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Invalid appointment details"}""",
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception =
      assertThrows<AppointmentUpdateException> {
        service.updateNDeliusAppointmentsForSessions(listOf(firstSession, secondSession))
      }

    // Then
    assertThat(exception.message).contains("Failure to update appointments")
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match {
          it.appointments.size == 2 &&
            it.appointments.map { appointment -> appointment.reference }.toSet() ==
            setOf(firstAppointmentId, secondAppointmentId)
        },
      )
    }
    verify(exactly = 0) { nDeliusAppointmentRepository.findByNdeliusAppointmentId(any()) }
    verify(exactly = 0) { scheduleService.recreateMissingNDeliusAppointments(any(), any()) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.failure",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `should successfully update NDelius appointments for a single session`() {
    // Given
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce(),
    )

    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(
        HttpStatus.NO_CONTENT,
        Unit,
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))

    // Then
    assertThat { result }.isNotNull
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == nDeliusAppointmentId },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.success",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `should not call NDelius when a session has no appointments to update`() {
    // Given
    val sessionEntity = SessionFactory().produce()

    // When
    service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))

    // Then
    verify(exactly = 0) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
  }

  @Test
  fun `should fail to update NDelius appointments for a single session`() {
    // Given
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce(),
    )

    every {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(any())
    } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/path",
        status = HttpStatusCode.valueOf(404),
        body = "Not found",
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception =
      assertThrows<AppointmentUpdateException> {
        service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))
      }

    // Then
    assertThat { exception }.isNotNull
    assertTrue(
      exception.message!!.contains("Failure to update appointments"),
    )
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == nDeliusAppointmentId },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.failure",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `should fail to update NDelius appointments for a single session when NDelius is unavailable`() {
    // Given
    val referralEntity = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce(),
    )

    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.Other(
        HttpMethod.PUT,
        "/path",
        RuntimeException("Connection refused"),
        "nDelius",
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception =
      assertThrows<AppointmentUpdateException> {
        service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))
      }

    // Then
    assertThat(exception.message).contains("Failure to update appointments")
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match { it.appointments.single().reference == nDeliusAppointmentId },
      )
    }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.failure",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `should recreate missing NDelius appointments after a bad request for a single session`() {
    // Given
    val referralEntity = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    val appointment =
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce()
    sessionEntity.ndeliusAppointments.add(appointment)

    every { nDeliusAppointmentRepository.findByNdeliusAppointmentId(nDeliusAppointmentId) } returns listOf(appointment)
    every { scheduleService.recreateMissingNDeliusAppointments(any(), any()) } just Runs
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Could not find appointments with references: [$nDeliusAppointmentId]"}""",
      )

    // When
    service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))

    // Then
    verify(exactly = 1) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(exactly = 1) {
      nDeliusAppointmentRepository.findByNdeliusAppointmentId(nDeliusAppointmentId)
    }
    verify {
      scheduleService.recreateMissingNDeliusAppointments(
        match { it.single().ndeliusAppointmentId == nDeliusAppointmentId },
        match { it.single().reference == nDeliusAppointmentId },
      )
    }
  }

  @Test
  fun `should fail when NDelius returns an unrelated bad request for appointment update for a single session`() {
    // Given
    val referralEntity = ReferralEntityFactory().withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Post-programme reviews")
    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntityFactory()
        .withNdeliusAppointmentId(nDeliusAppointmentId)
        .withSession(sessionEntity)
        .withReferral(referralEntity)
        .produce(),
    )

    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Failure.StatusCode(
        method = HttpMethod.PUT,
        path = "/appointments",
        status = HttpStatus.BAD_REQUEST,
        body = """{"message":"Invalid appointment details"}""",
      )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception =
      assertThrows<AppointmentUpdateException> {
        service.updateNDeliusAppointmentsForSessions(listOf(sessionEntity))
      }

    // Then
    assertThat(exception.message).contains("Failure to update appointments")
    verify(exactly = 0) { nDeliusAppointmentRepository.findByNdeliusAppointmentId(any()) }
    verify(exactly = 0) { scheduleService.recreateMissingNDeliusAppointments(any(), any()) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "Appointment.update-nDelius.failure",
        integrationActionType = "UPDATE_APPOINTMENT_N_DELIUS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `should get a session with limited access offender check enabled`() {
    // Given
    val username = "user1"
    val personForename = "John"
    val personSurname = "Smith"
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename(personForename).withPersonSurname(personSurname)
        .produce()
    val caseReferenceNumber = referralEntity.crn
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Getting started")
    val accessMap = mapOf(caseReferenceNumber to Access(isLimitedAccessOffender = true, isExcluded = true))

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { authenticationUtils.getUsername() } returns username
    every { userAccessService.determineUserAccess(any(), any()) } returns accessMap

    // When
    val result = service.getSession(sessionEntity.id!!)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.id).isEqualTo(sessionEntity.id!!)
    assertThat(result.type).isEqualToIgnoringCase(sessionEntity.sessionType.toString())
    assertThat(result.name).isEqualTo(sessionEntity.sessionName)
    assertThat(result.number).isEqualTo(sessionEntity.sessionNumber)
    assertThat(result.isCatchup).isEqualTo(sessionEntity.isCatchup)
    assertThat(result.pageTitle).isEqualTo("Delete Getting started 1")
    assertThat(result.referrals).hasSize(1)
    assertThat(result.referrals.first().personName.forename).isEqualTo(personForename)
    assertThat(result.referrals.first().personName.surname).isEqualTo(personSurname)
    assertThat(result.referrals.first().isExcluded).isTrue()
    assertThat(result.referrals.first().isLimitedAccessOffender).isTrue()

    verify(exactly = 1) { sessionRepository.findById(sessionEntity.id!!) }
    verify(exactly = 1) { authenticationUtils.getUsername() }
    verify(exactly = 1) { userAccessService.determineUserAccess(username, listOf(caseReferenceNumber)) }
  }

  @Test
  fun `should always include access information when getting a session`() {
    // Given
    service = SessionService(
      sessionRepository,
      scheduleService,
      programmeGroupMembershipRepository,
      facilitatorService,
      referralRepository,
      nDeliusIntegrationApiClient,
      sessionAttendanceOutcomeTypeRepository,
      sessionNameFormatter,
      referralStatusService,
      telemetryService,
      authenticationUtils,
      userService,
      regionService,
      fixedClock,
      userAccessService = userAccessService,
      nDeliusAppointmentRepository,
      referralService = referralService,
      referralStatusDescriptionRepository = referralStatusDescriptionRepository,
      programmeGroupRepository,
    )
    val username = "user1"
    val personForename = "John"
    val personSurname = "Smith"
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename(personForename).withPersonSurname(personSurname)
        .produce()
    val caseReferenceNumber = referralEntity.crn
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Getting started")
    val accessMap = mapOf(caseReferenceNumber to Access(isLimitedAccessOffender = false, isExcluded = false))

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { authenticationUtils.getUsername() } returns username
    every { userAccessService.determineUserAccess(any(), any()) } returns accessMap

    // When
    val result = service.getSession(sessionEntity.id!!)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.id).isEqualTo(sessionEntity.id!!)
    assertThat(result.type).isEqualToIgnoringCase(sessionEntity.sessionType.toString())
    assertThat(result.name).isEqualTo(sessionEntity.sessionName)
    assertThat(result.number).isEqualTo(sessionEntity.sessionNumber)
    assertThat(result.isCatchup).isEqualTo(sessionEntity.isCatchup)
    assertThat(result.pageTitle).isEqualTo("Delete Getting started 1")
    assertThat(result.referrals).hasSize(1)
    assertThat(result.referrals.first().personName.forename).isEqualTo(personForename)
    assertThat(result.referrals.first().personName.surname).isEqualTo(personSurname)
    assertThat(result.referrals.first().isExcluded).isFalse()
    assertThat(result.referrals.first().isLimitedAccessOffender).isFalse()

    verify(exactly = 1) { sessionRepository.findById(sessionEntity.id!!) }
    verify(exactly = 1) { authenticationUtils.getUsername() }
    verify(exactly = 1) { userAccessService.determineUserAccess(username, listOf(caseReferenceNumber)) }
  }

  @Test
  fun `should get a session attendees with limited access offender check enabled`() {
    // Given
    val username = "user1"
    val personForename = "John"
    val personSurname = "Smith"
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename(personForename).withPersonSurname(personSurname)
        .produce()
    val caseReferenceNumber = referralEntity.crn
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Getting started")
    val accessMap = mapOf(caseReferenceNumber to Access(isLimitedAccessOffender = true, isExcluded = true))
    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { programmeGroupMembershipRepository.findAllActiveByProgrammeGroupId(any()) } returns listOf(
      programmeGroupMembershipEntity,
    )
    every { authenticationUtils.getUsername() } returns username
    every { userAccessService.determineUserAccess(any(), any()) } returns accessMap

    // When
    val result = service.getSessionAttendees(sessionEntity.id!!)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.sessionId).isEqualTo(sessionEntity.id!!)
    assertThat(result.sessionType).isEqualTo(sessionEntity.sessionType)
    assertThat(result.sessionName).isEqualTo("Getting started 1")
    assertThat(result.isCatchup).isEqualTo(sessionEntity.isCatchup)
    assertThat(result.attendees).hasSize(1)
    assertThat(result.attendees.first().name.forename).isEqualTo(personForename)
    assertThat(result.attendees.first().name.surname).isEqualTo(personSurname)
    assertThat(result.attendees.first().isExcluded).isTrue()
    assertThat(result.attendees.first().isLimitedAccessOffender).isTrue()

    verify(exactly = 1) { sessionRepository.findById(sessionEntity.id!!) }
    verify(exactly = 1) { programmeGroupMembershipRepository.findAllActiveByProgrammeGroupId(sessionEntity.programmeGroup.id!!) }
    verify(exactly = 1) { authenticationUtils.getUsername() }
    verify(exactly = 1) { userAccessService.determineUserAccess(username, listOf(caseReferenceNumber)) }
  }

  @Test
  fun `should always include access information for session attendees`() {
    // Given
    service = SessionService(
      sessionRepository,
      scheduleService,
      programmeGroupMembershipRepository,
      facilitatorService,
      referralRepository,
      nDeliusIntegrationApiClient,
      sessionAttendanceOutcomeTypeRepository,
      sessionNameFormatter,
      referralStatusService,
      telemetryService,
      authenticationUtils,
      userService,
      regionService,
      fixedClock,
      userAccessService = userAccessService,
      nDeliusAppointmentRepository,
      referralService = referralService,
      referralStatusDescriptionRepository = referralStatusDescriptionRepository,
      programmeGroupRepository,
    )
    val username = "user1"
    val personForename = "John"
    val personSurname = "Smith"
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename(personForename).withPersonSurname(personSurname)
        .produce()
    val caseReferenceNumber = referralEntity.crn
    val sessionEntity = sessionWithAttendees(listOf(referralEntity), moduleName = "Getting started")
    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val accessMap = mapOf(caseReferenceNumber to Access(isLimitedAccessOffender = false, isExcluded = false))

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every { programmeGroupMembershipRepository.findAllActiveByProgrammeGroupId(any()) } returns listOf(
      programmeGroupMembershipEntity,
    )
    every { authenticationUtils.getUsername() } returns username
    every { userAccessService.determineUserAccess(any(), any()) } returns accessMap

    // When
    val result = service.getSessionAttendees(sessionEntity.id!!)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.sessionId).isEqualTo(sessionEntity.id!!)
    assertThat(result.sessionType).isEqualTo(sessionEntity.sessionType)
    assertThat(result.sessionName).isEqualTo("Getting started 1")
    assertThat(result.isCatchup).isEqualTo(sessionEntity.isCatchup)
    assertThat(result.attendees).hasSize(1)
    assertThat(result.attendees.first().name.forename).isEqualTo(personForename)
    assertThat(result.attendees.first().name.surname).isEqualTo(personSurname)
    assertThat(result.attendees.first().isExcluded).isFalse()
    assertThat(result.attendees.first().isLimitedAccessOffender).isFalse()

    verify(exactly = 1) { sessionRepository.findById(sessionEntity.id!!) }
    verify(exactly = 1) { programmeGroupMembershipRepository.findAllActiveByProgrammeGroupId(sessionEntity.programmeGroup.id!!) }
    verify(exactly = 1) { authenticationUtils.getUsername() }
    verify(exactly = 1) { userAccessService.determineUserAccess(username, listOf(caseReferenceNumber)) }
  }

  private fun sessionWithAttendees(
    referralEntities: List<ReferralEntity>,
    moduleName: String = "Module 1",
  ): SessionEntity {
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val module = ModuleEntityFactory().withName(moduleName).produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(module)
        .withName("Getting started")
        .produce()
    val sessionEntity =
      SessionFactory()
        .withId(UUID.randomUUID())
        .withAttendees(
          referralEntities
            .map { referral ->
              AttendeeFactory()
                .withReferral(referral)
                .withSession(
                  SessionFactory()
                    .withProgrammeGroup(programmeGroupEntity)
                    .withModuleSessionTemplate(moduleSessionTemplateEntity)
                    .produce(),
                ).produce()
            }.toMutableList(),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )
    return sessionEntity
  }

  private fun recordAttendanceOnSession(
    session: SessionEntity,
    referral: ReferralEntity,
    outcomeCode: SessionAttendanceNDeliusCode,
    notes: String? = null,
  ): SessionAttendanceEntity {
    val groupMembership = ProgrammeGroupMembershipFactory().withReferral(referral).produce()
    val attendance =
      SessionAttendanceEntityFactory()
        .withId(UUID.randomUUID())
        .withSession(session)
        .withGroupMembership(groupMembership)
        .withOutcomeType(SessionAttendanceNDeliusOutcomeEntityFactory().withCode(outcomeCode).produce())
        .withCreatedAt(LocalDateTime.now().minusDays(1))
        .produce()
    notes?.let { attendance.notesHistory.add(SessionNotesHistoryEntity(attendance = attendance, notes = it)) }
    session.attendances.add(attendance)
    return attendance
  }

  @Test
  fun `should record attendance when only outcome changes without notes`() {
    // Given: Previous attendance recorded with outcome ATTC and no notes
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("John").withPersonSurname("Smith").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity))

    // Record initial attendance with ATTC outcome (no notes)
    recordAttendanceOnSession(sessionEntity, referralEntity, ATTC, notes = null)

    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    // Submit new attendance with different outcome UAAB and still no notes
    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId)
              .withOutcomeCode(UAAB)
              .withSessionNotes(null)
              .produce(),
          ),
        ).produce()

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(UAAB) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB).produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(HttpStatus.NO_CONTENT, Unit)
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match {
          it.appointments.size == 1 &&
            it.appointments.single().reference == nDeliusAppointmentId
        },
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should allow changing outcome multiple times without notes`() {
    // Given: Previous attendance recorded with outcome ATTC
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("Jane").withPersonSurname("Doe").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity))

    recordAttendanceOnSession(sessionEntity, referralEntity, ATTC, notes = null)

    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionRepository.save(any()) } returns sessionEntity
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(HttpStatus.NO_CONTENT, Unit)
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When: Change from ATTC to UAAB
    every { sessionAttendanceOutcomeTypeRepository.findByCode(UAAB) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB).produce()

    val firstChange =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId)
              .withOutcomeCode(UAAB)
              .produce(),
          ),
        ).produce()

    val firstResult = service.saveSessionAttendance(sessionId, firstChange)

    // Then: First change should succeed
    assertThat(firstResult.responseMessage).isEqualTo("Attendance saved for session $sessionId")

    // When: Change from UAAB to AFTC
    every { sessionAttendanceOutcomeTypeRepository.findByCode(AFTC) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().withCode(AFTC).produce()

    val secondChange =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId)
              .withOutcomeCode(AFTC)
              .produce(),
          ),
        ).produce()

    val secondResult = service.saveSessionAttendance(sessionId, secondChange)

    // Then: Second change should also succeed
    assertThat(secondResult.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify(atLeast = 2) { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) }
    verify(atLeast = 2) { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should update outcome and notes when both change`() {
    // Given: Previous attendance with outcome ATTC and no notes
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val referralEntity =
      ReferralEntityFactory().withId(referralId).withPersonForename("Alex").withPersonSurname("River").produce()
    val sessionEntity = sessionWithAttendees(listOf(referralEntity))

    recordAttendanceOnSession(sessionEntity, referralEntity, ATTC, notes = null)

    val nDeliusAppointmentId = UUID.randomUUID()
    sessionEntity.ndeliusAppointments.add(
      NDeliusAppointmentEntity(
        ndeliusAppointmentId = nDeliusAppointmentId,
        session = sessionEntity,
        referral = referralEntity,
      ),
    )

    // Submit new attendance with different outcome and new notes
    val sessionAttendance =
      SessionAttendanceFactory()
        .withAttendees(
          listOf(
            SessionAttendeeFactory()
              .withReferralId(referralId)
              .withOutcomeCode(UAAB)
              .withSessionNotes("Participant was unwell")
              .produce(),
          ),
        ).produce()

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(UAAB) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB).produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { nDeliusIntegrationApiClient.updateAppointmentsInDelius(any()) } returns
      ClientResult.Success(HttpStatus.NO_CONTENT, Unit)
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify {
      nDeliusIntegrationApiClient.updateAppointmentsInDelius(
        match {
          it.appointments.size == 1 &&
            it.appointments.single().reference == nDeliusAppointmentId &&
            it.appointments.single().notes == "Participant was unwell"
        },
      )
    }
    verify { userService.getUserByUsernameOrNull(any()) }
  }

  @Test
  fun `should update referral status to ON_PROGRAMME when saving attendance with ATTC on a Pre-group ONE_TO_ONE session for referral with SCHEDULED status`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(ATTC).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val scheduledStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(SCHEDULED)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = scheduledStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId) } returns Optional.of(referralEntity)
    every { referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME) } returns onProgrammeStatusDescription
    every { referralService.updateStatus(any(), any(), any(), any(), any()) } returns mockk()
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify(exactly = 1) {
      referralService.updateStatus(
        referral = referralEntity,
        referralStatusDescriptionId = onProgrammeStatusDescription.id,
        createdBy = UNKNOWN_USER_USERNAME,
        forceUpdate = true,
      )
    }
  }

  @Test
  fun `should update referral status to ON_PROGRAMME only for attendees with ATTC outcome in Pre-group ONE_TO_ONE session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId1 = UUID.randomUUID()
    val referralId2 = UUID.randomUUID()
    val sessionAttendee1 = SessionAttendeeFactory().withReferralId(referralId1).withOutcomeCode(ATTC).produce()
    val sessionAttendee2 = SessionAttendeeFactory().withReferralId(referralId2).withOutcomeCode(UAAB).produce()
    val sessionAttendance =
      SessionAttendanceFactory().withAttendees(listOf(sessionAttendee1, sessionAttendee2)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val scheduledStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(SCHEDULED)
        .produce()
    val referralStatusHistory1 =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = scheduledStatusDescription,
        )
    val referralEntity1 =
      ReferralEntityFactory()
        .withId(referralId1)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory1))
        .produce()
    val referralStatusHistory2 =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = scheduledStatusDescription,
        )
    val referralEntity2 =
      ReferralEntityFactory()
        .withId(referralId2)
        .withPersonForename("Jane")
        .withPersonSurname("Doe")
        .withStatusHistories(mutableListOf(referralStatusHistory2))
        .produce()

    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity1)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
            AttendeeFactory()
              .withReferral(referralEntity2)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity1 = ProgrammeGroupMembershipFactory().withReferral(referralEntity1).produce()
    val programmeGroupMembershipEntity2 = ProgrammeGroupMembershipFactory().withReferral(referralEntity2).produce()
    val user = UserFactory().produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(referralId1, any())
    } returns programmeGroupMembershipEntity1
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(referralId2, any())
    } returns programmeGroupMembershipEntity2
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId1) } returns Optional.of(referralEntity1)
    every { referralRepository.findById(referralId2) } returns Optional.of(referralEntity2)
    every { referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME) } returns onProgrammeStatusDescription
    every { referralService.updateStatus(any(), any(), any(), any(), any()) } returns mockk()
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 1) {
      referralService.updateStatus(
        referral = referralEntity1,
        referralStatusDescriptionId = onProgrammeStatusDescription.id,
        createdBy = UNKNOWN_USER_USERNAME,
        forceUpdate = true,
      )
    }
    verify(exactly = 0) {
      referralService.updateStatus(
        referral = referralEntity2,
        referralStatusDescriptionId = any(),
        createdBy = any(),
      )
    }
  }

  @Test
  fun `should not update referral status when session type is GROUP even if module name starts with Pre-group`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(ATTC).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(GROUP)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val scheduledStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(SCHEDULED)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = scheduledStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralService.updateStatus(any(), any(), any(), any(), any()) }
  }

  @Test
  fun `should not update referral status when module name does not start with Pre-group`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(ATTC).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val regularModule = ModuleEntityFactory().withName("Module 1").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(regularModule)
        .withName("Getting started")
        .produce()
    val scheduledStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(SCHEDULED)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = scheduledStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findByIdOrNull(any()) } returns referralEntity
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralService.updateStatus(any(), any(), any(), any(), any()) }
  }

  @Test
  fun `should not update referral status when attendee outcome is not ATTC`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(UAAB).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val scheduledStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(SCHEDULED)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = scheduledStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId) } returns Optional.of(referralEntity)
    every { referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME) } returns onProgrammeStatusDescription
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralService.updateStatus(any(), any(), any(), any(), any()) }
  }

  @Test
  fun `should not update referral status when referral current status is not SCHEDULED`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(ATTC).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val awaitingAssessmentStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(AWAITING_ASSESSMENT)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = awaitingAssessmentStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId) } returns Optional.of(referralEntity)
    every { referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME) } returns onProgrammeStatusDescription
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralService.updateStatus(any(), any(), any(), any(), any()) }
  }

  @Test
  fun `should not update referral status when referral is not found in referralRepository`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(ATTC).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(UUID.randomUUID())
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId) } returns Optional.empty()
    every { referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME) } returns onProgrammeStatusDescription
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralService.updateStatus(any(), any(), any(), any(), any()) }
  }

  @Test
  fun `should update referral status to SCHEDULED when saving attendance with non-ATTC outcome on a Pre-group ONE_TO_ONE session for referral with ON_PROGRAMME status and no other attended Pre-group sessions`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(UAAB).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupId = UUID.randomUUID()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(programmeGroupId)
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = onProgrammeStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()
    val scheduledStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(SCHEDULED)
        .produce()

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId) } returns Optional.of(referralEntity)
    every {
      sessionRepository.findByProgrammeGroupIdAndReferralIdAndSessionType(
        programmeGroupId = programmeGroupId,
        referralId = referralId,
        sessionType = ONE_TO_ONE,
      )
    } returns emptyList()
    every { referralStatusDescriptionRepository.findByReferralStatusType(SCHEDULED) } returns scheduledStatusDescription
    every { referralService.updateStatus(any(), any(), any(), any(), any()) } returns mockk()
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    val result = service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    assertThat(result.responseMessage).isEqualTo("Attendance saved for session $sessionId")
    verify(exactly = 1) {
      referralService.updateStatus(
        referral = referralEntity,
        referralStatusDescriptionId = scheduledStatusDescription.id,
        createdBy = UNKNOWN_USER_USERNAME,
        forceUpdate = true,
      )
    }
  }

  @Test
  fun `should not update referral status when saving attendance with non-ATTC outcome on a Pre-group ONE_TO_ONE session for referral with ON_PROGRAMME status if referral has another attended Pre-group ONE_TO_ONE session`() {
    // Given
    val sessionId = UUID.randomUUID()
    val referralId = UUID.randomUUID()
    val sessionAttendee = SessionAttendeeFactory().withReferralId(referralId).withOutcomeCode(UAAB).produce()
    val sessionAttendance = SessionAttendanceFactory().withAttendees(listOf(sessionAttendee)).produce()
    val facilitator = FacilitatorEntityFactory().produce()
    val programmeGroupId = UUID.randomUUID()
    val programmeGroupEntity =
      ProgrammeGroupFactory()
        .withId(programmeGroupId)
        .withTreatmentManager(facilitator)
        .produce()
    val preGroupModule = ModuleEntityFactory().withName("Pre-group").produce()
    val moduleSessionTemplateEntity =
      ModuleSessionTemplateEntityFactory()
        .withSessionType(ONE_TO_ONE)
        .withModule(preGroupModule)
        .withName("Pre-group 1")
        .produce()
    val onProgrammeStatusDescription =
      ReferralStatusDescriptionEntityFactory()
        .withReferralStatusType(ON_PROGRAMME)
        .produce()
    val referralStatusHistory =
      ReferralStatusHistoryEntityFactory()
        .produce(
          referral = ReferralEntityFactory().produce(),
          referralStatusDescription = onProgrammeStatusDescription,
        )
    val referralEntity =
      ReferralEntityFactory()
        .withId(referralId)
        .withPersonForename("John")
        .withPersonSurname("Smith")
        .withStatusHistories(mutableListOf(referralStatusHistory))
        .produce()
    val sessionEntity =
      SessionFactory()
        .withAttendees(
          mutableListOf(
            AttendeeFactory()
              .withReferral(referralEntity)
              .withSession(
                SessionFactory()
                  .withProgrammeGroup(programmeGroupEntity)
                  .withModuleSessionTemplate(moduleSessionTemplateEntity)
                  .produce(),
              ).produce(),
          ),
        ).withIsPlaceholder(false)
        .withProgrammeGroup(programmeGroupEntity)
        .withModuleSessionTemplate(moduleSessionTemplateEntity)
        .produce()

    sessionEntity.sessionFacilitators.add(
      SessionFacilitatorEntity(facilitator, sessionEntity, REGULAR_FACILITATOR),
    )

    val programmeGroupMembershipEntity = ProgrammeGroupMembershipFactory().withReferral(referralEntity).produce()
    val user = UserFactory().produce()

    val attendedOutcome = SessionAttendanceNDeliusOutcomeEntityFactory().withCode(ATTC).produce()
    val attendedSession = SessionFactory()
      .withProgrammeGroup(programmeGroupEntity)
      .withModuleSessionTemplate(moduleSessionTemplateEntity)
      .produce()
    val attendanceEntity = SessionAttendanceEntityFactory()
      .withSession(attendedSession)
      .withGroupMembership(programmeGroupMembershipEntity)
      .withOutcomeType(attendedOutcome)
      .produce()
    attendedSession.attendances.add(attendanceEntity)

    every { sessionRepository.findById(any()) } returns Optional.of(sessionEntity)
    every {
      programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(any(), any())
    } returns programmeGroupMembershipEntity
    every { sessionAttendanceOutcomeTypeRepository.findByCode(any()) } returns
      SessionAttendanceNDeliusOutcomeEntityFactory().produce()
    every { sessionRepository.save(any()) } returns sessionEntity
    every { referralRepository.findById(referralId) } returns Optional.of(referralEntity)
    every {
      sessionRepository.findByProgrammeGroupIdAndReferralIdAndSessionType(
        programmeGroupId = programmeGroupId,
        referralId = referralId,
        sessionType = ONE_TO_ONE,
      )
    } returns listOf(attendedSession)
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } returns Unit
    every { userService.getUserByUsernameOrNull(any()) } returns user

    // When
    service.saveSessionAttendance(sessionId, sessionAttendance)

    // Then
    verify(exactly = 0) { referralService.updateStatus(any(), any(), any(), any(), any()) }
  }
}
