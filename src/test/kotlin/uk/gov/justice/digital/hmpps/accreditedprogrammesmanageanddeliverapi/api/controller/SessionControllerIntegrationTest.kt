package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller

import com.fasterxml.jackson.module.kotlin.readValue
import com.github.tomakehurst.wiremock.client.WireMock.aResponse
import com.github.tomakehurst.wiremock.client.WireMock.containing
import com.github.tomakehurst.wiremock.client.WireMock.deleteRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.post
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.put
import com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.awaitility.kotlin.matches
import org.awaitility.kotlin.untilCallTo
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.ParameterizedTypeReference
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import org.springframework.web.reactive.function.BodyInserters
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.EditSessionDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ErrorResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.RescheduleSessionDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.Session
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.UpdateSessionAttendeesRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendee
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AmOrPm
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.CreateGroupTeamMember
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.EditSessionAttendeesResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RemoveFromGroupRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RescheduleSessionRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.SessionTime
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.recordAttendance.RecordSessionAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionDateAndTimeResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionFacilitatorRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionFacilitatorsResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.sessionNotes.SessionNotes
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.CreateGroupTeamMemberType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CodeDescription
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CreateAppointmentRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.FullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusRegionWithMembers
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeam
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeams
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.RegionDto
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.RequestCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.UpdateAppointmentsRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomAlphanumericString
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomCrn
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomFullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomUppercaseString
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ModuleSessionTemplateEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupSessionSlotEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.primaryFacilitator
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.FacilitatorType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.Pathway
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.AFTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.ATTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.FacilitatorEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPduWithTeamFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusRegionWithMembersFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusUserTeamMembersFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusUserTeamWithMembersFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionNotesHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UpdateAppointmentRequestFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UpdateAppointmentsRequestFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UserDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.MemberDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.RegionDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.TeamDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupTeamMemberFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.SessionFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.ON_PROGRAMME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.RETURN_TO_COURT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.SCHEDULED
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.BankHolidayRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.FacilitatorRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ModuleSessionTemplateRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceOutcomeTypeRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ProgrammeGroupMembershipService
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.temporal.TemporalAdjusters
import java.util.UUID
import java.util.concurrent.CompletableFuture

class SessionControllerIntegrationTest : IntegrationTestBase() {

  @BeforeEach
  fun setup() {
    testDataCleaner.cleanAllTables()
    manageUsersApiStubs.clearAllStubs()
  }

  @Autowired
  private lateinit var sessionRepository: SessionRepository

  @Autowired
  private lateinit var moduleSessionTemplateRepository: ModuleSessionTemplateRepository

  @Autowired
  private lateinit var programmeGroupMembershipService: ProgrammeGroupMembershipService

  @Autowired
  private lateinit var programmeGroupRepository: ProgrammeGroupRepository

  @Autowired
  private lateinit var facilitatorRepository: FacilitatorRepository

  @Autowired
  private lateinit var bankHolidayRepository: BankHolidayRepository

  @Autowired
  private lateinit var sessionAttendanceOutcomeTypeRepository: SessionAttendanceOutcomeTypeRepository

  @Autowired
  private lateinit var referralStatusDescriptionRepository: ReferralStatusDescriptionRepository

  @Autowired
  private lateinit var referralRepository: ReferralRepository

  @Autowired
  private lateinit var nDeliusAppointmentRepository: NDeliusAppointmentRepository

  @Nested
  @DisplayName("GET /bff/session/{sessionId}")
  inner class GetSessionDetails {
    @Test
    fun `should GET session details and return 200`() {
      // Given
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )
      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val sessionId = sessionEntity!!.id!!
      nDeliusApiStubs.stubAccessCheck(true, referral.crn)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/$sessionId",
        object : ParameterizedTypeReference<Session>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(sessionId)
      assertThat(response.type).isEqualTo(sessionEntity.sessionType.value)
      assertThat(response.name).isEqualTo(sessionEntity.moduleSessionTemplate.module.name)
      assertThat(response.number).isEqualTo(sessionEntity.sessionNumber)
      assertThat(response.referrals).isNotEmpty()
      assertThat(response.referrals.size).isEqualTo(1)
      assertThat(response.referrals[0].personName.forename).isEqualTo(sessionEntity.attendees[0].personForename)
      assertThat(response.referrals[0].personName.surname).isEqualTo(sessionEntity.attendees[0].personSurname)
      assertThat(response.referrals[0].id).isEqualTo(sessionEntity.attendees[0].referral.id)
      assertThat(response.referrals[0].cohort).isNotNull()
      assertThat(response.referrals[0].crn).isEqualTo(sessionEntity.attendees[0].referral.crn)
      assertThat(response.referrals[0].createdAt).isNotNull()
      assertThat(response.referrals[0].status).isNotNull()
      assertThat(response.referrals[0].isExcluded).isFalse
      assertThat(response.referrals[0].isLimitedAccessOffender).isFalse
      assertThat(response.isCatchup).isEqualTo(sessionEntity.isCatchup)
    }

    @Test
    fun `should return 404 when a session is not found on GET request`() {
      // Given
      val sessionId = UUID.randomUUID()

      // When
      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/$sessionId",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      // Then
      assertThat(exception.userMessage).isEqualTo("Not Found: Session with id $sessionId not found.")
    }

    @Test
    fun `should return 403 when unauthorised on GET session request`() {
      // Given
      val sessionId = UUID.randomUUID()

      // When
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/session/$sessionId")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("GET /bff/session/{sessionId}/edit-session-date-and-time")
  inner class GetEditSessionDateAndTimeDetails {
    @Test
    fun `retrieveSessionDetailsToEdit returns 200 and session details`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("GROUPCODE")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.of(2026, 4, 23, 13, 30))
          .withEndsAt(LocalDateTime.of(2026, 4, 23, 14, 30))
          .produce(),
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/edit-session-date-and-time",
        object : ParameterizedTypeReference<EditSessionDetails>() {},
      )

      // Then
      assertThat(response.sessionId).isEqualTo(session.id)
      assertThat(response.groupCode).isEqualTo("GROUPCODE")
      assertThat(response.sessionName).isEqualTo("Test Module 2")
      assertThat(response.sessionDate).isEqualTo("23/4/2026")
      assertThat(response.sessionStartTime.hour).isEqualTo(1)
      assertThat(response.sessionStartTime.minutes).isEqualTo(30)
      assertThat(response.sessionStartTime.amOrPm).isEqualTo(AmOrPm.PM)
      assertThat(response.sessionEndTime.hour).isEqualTo(2)
      assertThat(response.sessionEndTime.minutes).isEqualTo(30)
      assertThat(response.sessionEndTime.amOrPm).isEqualTo(AmOrPm.PM)
    }

    @Test
    fun `retrieveSessionDetailsToEdit returns 404 when session does not exist`() {
      // Given
      val nonExistentSessionId = UUID.randomUUID()
      // When & Then
      performRequestAndExpectStatusNoBody(
        HttpMethod.GET,
        "/bff/session/$nonExistentSessionId/edit-session-date-and-time",
        HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `retrieveSessionDetailsToEdit returns 403 when unauthorized`() {
      // Given
      val sessionId = UUID.randomUUID()
      // When & Then
      performRequestAndExpectStatusNoBody(
        HttpMethod.GET,
        "/bff/session/$sessionId/edit-session-date-and-time",
        HttpStatus.FORBIDDEN.value(),
        roles = listOf("ROLE_OTHER"),
      )
    }
  }

  @Nested
  @DisplayName("GET /bff/session/{sessionId}/edit-session-date-and-time/reschedule")
  inner class GetRescheduleSessionDetails {
    @Test
    fun `getRescheduleSessionDetails returns 200 and reschedule details for group session`() {
      // Given
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Future me plan")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .withStartsAt(LocalDateTime.of(2026, 5, 21, 11, 0))
          .withEndsAt(LocalDateTime.of(2026, 5, 21, 13, 30))
          .produce(),
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/edit-session-date-and-time/reschedule",
        object : ParameterizedTypeReference<RescheduleSessionDetails>() {},
      )

      // Then
      assertThat(response.sessionId).isEqualTo(session.id)
      assertThat(response.sessionName).isEqualTo("Bringing it all together 1")
      assertThat(response.previousSessionDateAndTime).isEqualTo("Thursday 21 May 2026, 11am to 1:30pm")
    }

    @Test
    fun `getRescheduleSessionDetails returns 200 and reschedule details for group catch-up session`() {
      // Given
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Module skills practice")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .withIsCatchup(true)
          .withStartsAt(LocalDateTime.of(2026, 5, 21, 11, 0))
          .withEndsAt(LocalDateTime.of(2026, 5, 21, 13, 30))
          .produce(),
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/edit-session-date-and-time/reschedule",
        object : ParameterizedTypeReference<RescheduleSessionDetails>() {},
      )

      // Then
      assertThat(response.sessionName).isEqualTo("People around me 6 catch-up")
    }

    @Test
    fun `getRescheduleSessionDetails returns 200 and reschedule details for one-to-one session`() {
      // Given
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Managing myself one-to-one")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .withStartsAt(LocalDateTime.of(2026, 5, 21, 11, 0))
          .withEndsAt(LocalDateTime.of(2026, 5, 21, 13, 30))
          .produce(),
      )
      val referral = testDataGenerator.createReferral(
        personForename = "John",
        personSurname = "Doe",
        crn = "X123456",
      )
      testDataGenerator.createAttendee(referral, session)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/edit-session-date-and-time/reschedule",
        object : ParameterizedTypeReference<RescheduleSessionDetails>() {},
      )

      // Then
      assertThat(response.sessionName).isEqualTo("John Doe: Managing myself one-to-one")
    }

    @Test
    fun `getRescheduleSessionDetails returns 200 and reschedule details for post-programme review`() {
      // Given
      stubAuthTokenEndpoint()
      val programmeTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Post-programme review")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("RESCHR")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .withStartsAt(LocalDateTime.of(2026, 5, 21, 11, 0))
          .withEndsAt(LocalDateTime.of(2026, 5, 21, 13, 30))
          .produce(),
      )
      val referral = testDataGenerator.createReferral(
        personForename = "Jane",
        personSurname = "Smith",
        crn = "Y654321",
      )
      testDataGenerator.createAttendee(referral, session)
      nDeliusApiStubs.stubAccessCheck(granted = true, referral.crn)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/edit-session-date-and-time/reschedule",
        object : ParameterizedTypeReference<RescheduleSessionDetails>() {},
      )

      // Then
      assertThat(response.sessionName).isEqualTo("Jane Smith: Post-programme review")
    }
  }

  @Nested
  @DisplayName("PUT /session/{sessionId}/reschedule")
  inner class RescheduleSession {

    @Test
    fun `should return HTTP 400 when requested session end time is before start time`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("RESCHED")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.now().plusDays(1).withHour(13).withMinute(30).withSecond(0).withNano(0))
          .withEndsAt(LocalDateTime.now().plusDays(1).withHour(14).withMinute(30).withSecond(0).withNano(0))
          .produce(),
      )

      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = LocalDate.now().plusDays(2),
        sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        sessionEndTime = SessionTime(hour = 9, minutes = 0, amOrPm = AmOrPm.AM),
        rescheduleOtherSessions = false,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )

      // Then
      assertThat(response.userMessage).isEqualTo("Bad request: The session end time must be after the session start time.")
    }

    @Test
    fun `should allow the rescheduling of a session in the past, without modifying the duration of the session`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("RESCHED")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.now().minusDays(2).withHour(13).withMinute(30).withSecond(0).withNano(0))
          .withEndsAt(LocalDateTime.now().minusDays(2).withHour(14).withMinute(30).withSecond(0).withNano(0))
          .produce(),
      )

      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = LocalDate.now().plusDays(2),
        sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        null,
        rescheduleOtherSessions = false,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.message).isEqualTo("The date and time have been updated.")

      // Verify the session was rescheduled and duration was preserved (original was 1hr: 13:30–14:30)
      val updatedSession = sessionRepository.findById(session.id!!).get()
      val expectedStart = LocalDateTime.of(LocalDate.now().plusDays(2), LocalTime.of(10, 0))
      val expectedEnd = expectedStart.plusHours(1) // original duration preserved
      assertThat(updatedSession.startsAt).isEqualTo(expectedStart)
      assertThat(updatedSession.endsAt).isEqualTo(expectedEnd)
    }

    @Test
    fun `should allow shortening the duration of a completed session`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("RESCHED")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.now().minusDays(2).withHour(15).withMinute(51).withSecond(0).withNano(0))
          .withEndsAt(LocalDateTime.now().minusDays(2).withHour(15).withMinute(59).withSecond(0).withNano(0))
          .produce(),
      )

      val targetDate = LocalDate.now().plusDays(2)
      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = targetDate,
        sessionStartTime = SessionTime(hour = 3, minutes = 51, amOrPm = AmOrPm.PM),
        sessionEndTime = SessionTime(hour = 3, minutes = 58, amOrPm = AmOrPm.PM),
        rescheduleOtherSessions = false,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.message).isEqualTo("The date and time have been updated.")
      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.startsAt).isEqualTo(LocalDateTime.of(targetDate, LocalTime.of(15, 51)))
      assertThat(updatedSession.endsAt).isEqualTo(LocalDateTime.of(targetDate, LocalTime.of(15, 58)))
    }

    @Test
    fun `should allow lengthening the duration of a session that has started but not yet ended`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 60,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("RESCHED")
          .produce(),
      )

      val now = LocalDateTime.now().withSecond(0).withNano(0)
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(now.minusMinutes(30))
          .withEndsAt(now.plusMinutes(30))
          .produce(),
      )

      // Move to a future date and lengthen duration from 60 to 90 minutes.
      val targetDate = LocalDate.now().plusDays(2)
      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = targetDate,
        sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        sessionEndTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
        rescheduleOtherSessions = false,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.message).isEqualTo("The date and time have been updated.")
      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.startsAt).isEqualTo(LocalDateTime.of(targetDate, LocalTime.of(10, 0)))
      assertThat(updatedSession.endsAt).isEqualTo(LocalDateTime.of(targetDate, LocalTime.of(11, 30)))
    }

    @Test
    fun `rescheduleSession returns 200 and updates session without rescheduling other sessions`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("RESCHED")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.now().plusDays(1).withHour(13).withMinute(30).withSecond(0).withNano(0))
          .withEndsAt(LocalDateTime.now().plusDays(1).withHour(14).withMinute(30).withSecond(0).withNano(0))
          .produce(),
      )

      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = LocalDate.now().plusDays(2),
        sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        null,
        rescheduleOtherSessions = false,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.message).isEqualTo("The date and time have been updated.")
      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.startsAt).isEqualTo(LocalDate.now().plusDays(2).atTime(10, 0))
      assertThat(updatedSession.endsAt).isEqualTo(LocalDate.now().plusDays(2).atTime(11, 0))
    }

    @Test
    fun `rescheduleSession should maintain cadence when moving a Tuesday session to Thursday`() {
      // Given
      stubAuthTokenEndpoint()
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Cadence Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Cadence Module", 1)

      val sessionTemplate1 = testDataGenerator.createModuleSessionTemplate(module, "Session 1", 1)
      val sessionTemplate2 = testDataGenerator.createModuleSessionTemplate(module, "Session 2", 2)
      val sessionTemplate3 = testDataGenerator.createModuleSessionTemplate(module, "Session 3", 3)

      val treatmentManager = testDataGenerator.createFacilitator(FacilitatorEntityFactory().produce())
      val group = ProgrammeGroupFactory()
        .withAccreditedProgrammeTemplate(programmeTemplate)
        .withTreatmentManager(treatmentManager)
        .produce()
      group.programmeGroupSessionSlots = mutableSetOf(
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.TUESDAY,
          startTime = LocalTime.of(10, 0),
        ),
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.THURSDAY,
          startTime = LocalTime.of(10, 0),
        ),
      )
      testDataGenerator.createGroup(group)

      val referral = testDataGenerator.createReferral(
        personForename = "John",
        personSurname = "Doe",
        crn = "X987654",
      )

      val nextTuesday = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.TUESDAY))
      val nextThursday = nextTuesday.plusDays(2)
      val followingTuesday = nextTuesday.plusDays(7)

      // Session 1: Next Tuesday
      val session1 = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate1)
          .withStartsAt(nextTuesday.atTime(10, 0))
          .withEndsAt(nextTuesday.atTime(11, 0))
          .produce(),
      )
      testDataGenerator.createNDeliusAppointment(session1, referral)

      // Session 2: Next Thursday
      val session2 = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate2)
          .withStartsAt(nextThursday.atTime(10, 0))
          .withEndsAt(nextThursday.atTime(11, 0))
          .produce(),
      )
      testDataGenerator.createNDeliusAppointment(session2, referral)

      // Session 3: Following Tuesday
      val session3 = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate3)
          .withStartsAt(followingTuesday.atTime(10, 0))
          .withEndsAt(followingTuesday.atTime(11, 0))
          .produce(),
      )
      testDataGenerator.createNDeliusAppointment(session3, referral)

      val regularFacilitator = testDataGenerator.createFacilitator(FacilitatorEntityFactory().produce())
      listOf(session1, session2, session3).forEach {
        testDataGenerator.createSessionFacilitator(it, regularFacilitator)
      }

      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      // Reschedule Session 1 (Tuesday) to Thursday (same day as Session 2)
      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = nextThursday,
        sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        sessionEndTime = SessionTime(hour = 11, minutes = 0, amOrPm = AmOrPm.AM),
        rescheduleOtherSessions = true,
      )

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session1.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedSession1 = sessionRepository.findById(session1.id!!).get()
      assertThat(updatedSession1.startsAt).isEqualTo(nextThursday.atTime(10, 0))

      val updatedSession2 = sessionRepository.findById(session2.id!!).get()
      // If moved correctly, Session 2 (which was on Thursday) should move to the next available slot, which is following Tuesday
      assertThat(updatedSession2.startsAt).isEqualTo(followingTuesday.atTime(10, 0))

      val updatedSession3 = sessionRepository.findById(session3.id!!).get()
      // Session 3 should move to following Thursday
      assertThat(updatedSession3.startsAt).isEqualTo(followingTuesday.plusDays(2).atTime(10, 0))
    }

    @Test
    fun `rescheduleSession with rescheduleOtherSessions true updates subsequent group sessions`() {
      // Given
      stubAuthTokenEndpoint()
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)

      val groupSessionTemplate1 = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 1,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Session 1",
          durationMinutes = 60,
        ),
      )
      val groupSessionTemplate2 = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Session 2",
          durationMinutes = 60,
        ),
      )
      val oneToOneSessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 3,
          sessionType = SessionType.ONE_TO_ONE,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Session 3",
          durationMinutes = 60,
        ),
      )
      val catchUpSessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 4,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Session 4",
          durationMinutes = 60,
        ),
      )
      val oneToOneNonPlaceholder = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 5,
          sessionType = SessionType.ONE_TO_ONE,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Session 5",
          durationMinutes = 60,
        ),
      )
      val treatmentManager = testDataGenerator.createFacilitator(FacilitatorEntityFactory().produce())
      val group = ProgrammeGroupFactory()
        .withAccreditedProgrammeTemplate(programmeTemplate)
        .withTreatmentManager(treatmentManager)
        .produce()
      group.programmeGroupSessionSlots = mutableSetOf(
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.MONDAY,
          startTime = LocalTime.of(10, 0),
        ),
      )
      testDataGenerator.createGroup(group)

      val referral = testDataGenerator.createReferral(
        personForename = "Jane",
        personSurname = "Doe",
        crn = "X123456",
      )

      val bankHolidays = bankHolidayRepository.findAll().map { it.holidayDate }.toSet()
      val lastMonday = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
      val session1Date =
        if (bankHolidays.contains(lastMonday.plusWeeks(1))) lastMonday.plusWeeks(2) else lastMonday.plusWeeks(1)
      val session2Date =
        if (bankHolidays.contains(session1Date.plusWeeks(1))) session1Date.plusWeeks(2) else session1Date.plusWeeks(1)
      val session3Date =
        if (bankHolidays.contains(session2Date.plusWeeks(1))) session2Date.plusWeeks(2) else session2Date.plusWeeks(1)
      val session4Date =
        if (bankHolidays.contains(session3Date.plusWeeks(1))) session3Date.plusWeeks(2) else session3Date.plusWeeks(1)
      val session5Date =
        if (bankHolidays.contains(session4Date.plusWeeks(1))) session4Date.plusWeeks(2) else session4Date.plusWeeks(1)
      val pastSessionDate =
        if (bankHolidays.contains(lastMonday.minusWeeks(1))) lastMonday.minusWeeks(2) else lastMonday.minusWeeks(1)

      // Session before the rescheduled session should not move
      val pastSession = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(groupSessionTemplate1)
          .withStartsAt(pastSessionDate.atTime(10, 0))
          .withEndsAt(pastSessionDate.atTime(11, 0))
          .produce(),
      )
      testDataGenerator.createNDeliusAppointment(pastSession, referral)

      // Session 1: Monday week 1, 10:00 - 11:00 am
      val session1 = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(groupSessionTemplate1)
          .withStartsAt(session1Date.atTime(10, 0))
          .withEndsAt(session1Date.atTime(11, 0))
          .produce(),
      )
      val appointment1 = testDataGenerator.createNDeliusAppointment(session1, referral)

      // Session 2: Monday week 2, 10:00 - 11:00 (Group) - subsequent group session should move
      val session2 = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(groupSessionTemplate2)
          .withStartsAt(session2Date.atTime(10, 0))
          .withEndsAt(session2Date.atTime(11, 0))
          .produce(),
      )
      val appointment2 = testDataGenerator.createNDeliusAppointment(session2, referral)

      // Session 3: subsequent placeholder one-to-one session should move
      val placeholderOneToOneSession = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(oneToOneSessionTemplate)
          .withStartsAt(session3Date.atTime(10, 0))
          .withEndsAt(session3Date.atTime(11, 0))
          .withIsPlaceholder(true)
          .produce(),
      )
      val placeholderOneToOneAppointment =
        testDataGenerator.createNDeliusAppointment(placeholderOneToOneSession, referral)

      // Session 4: subsequent catch-up session should not move
      val catchUpSession = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(catchUpSessionTemplate)
          .withStartsAt(session4Date.atTime(10, 0))
          .withEndsAt(session4Date.atTime(11, 0))
          .withIsCatchup(true)
          .produce(),
      )
      testDataGenerator.createNDeliusAppointment(catchUpSession, referral)

      // Session 5: subsequent one to one (non-placeholder) session should not move
      val oneToOneNonPlaceholderSession = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(oneToOneNonPlaceholder)
          .withStartsAt(session5Date.atTime(10, 0))
          .withEndsAt(session5Date.atTime(11, 0))
          .withIsPlaceholder(false)
          .produce(),
      )
      testDataGenerator.createNDeliusAppointment(oneToOneNonPlaceholderSession, referral)

      val regularFacilitator = testDataGenerator.createFacilitator(FacilitatorEntityFactory().produce())
      listOf(session1, session2, placeholderOneToOneSession).forEach {
        testDataGenerator.createSessionFacilitator(it, regularFacilitator)
      }

      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      // Reschedule Session 1 to be 1 hour later: start time Monday week 1, 11:00 am
      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = session1Date,
        sessionStartTime = SessionTime(hour = 11, minutes = 0, amOrPm = AmOrPm.AM),
        sessionEndTime = SessionTime(hour = 12, minutes = 0, amOrPm = AmOrPm.PM),
        rescheduleOtherSessions = true,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session1.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.message).isEqualTo("The date and time and schedule have been updated.")

      val updatedPastSession = sessionRepository.findById(pastSession.id!!).get()
      assertThat(updatedPastSession.startsAt).isEqualTo(pastSessionDate.atTime(10, 0))
      assertThat(updatedPastSession.endsAt).isEqualTo(pastSessionDate.atTime(11, 0))

      val updatedSession1 = sessionRepository.findById(session1.id!!).get()
      assertThat(updatedSession1.startsAt).isEqualTo(session1Date.atTime(11, 0))
      assertThat(updatedSession1.endsAt).isEqualTo(session1Date.atTime(12, 0))

      // Session 2 should be moved to next Monday (session2Date) at 10:00 (since it's a group session and slots are used)
      val updatedSession2 = sessionRepository.findById(session2.id!!).get()
      assertThat(updatedSession2.startsAt).isEqualTo(session2Date.atTime(10, 0))
      assertThat(updatedSession2.endsAt).isEqualTo(session2Date.atTime(11, 0))

      // Session 3 should be rescheduled to next Monday (session3Date) as it is a ONE_TO_ONE place holder session
      val updatedPlaceholderOneToOneSession = sessionRepository.findById(placeholderOneToOneSession.id!!).get()
      assertThat(updatedPlaceholderOneToOneSession.startsAt).isEqualTo(session3Date.atTime(10, 0))
      assertThat(updatedPlaceholderOneToOneSession.endsAt).isEqualTo(session3Date.atTime(11, 0))

      // Session 4 : Catch up sessions shouldn't be rescheduled
      val updatedCatchUpSession = sessionRepository.findById(catchUpSession.id!!).get()
      assertThat(updatedCatchUpSession.startsAt).isEqualTo(session4Date.atTime(10, 0))
      assertThat(updatedCatchUpSession.endsAt).isEqualTo(session4Date.atTime(11, 0))

      // Session 5 : One to one non placeholder shouldn't be rescheduled
      val updatedOneToOneNonPlaceholderSession = sessionRepository.findById(oneToOneNonPlaceholderSession.id!!).get()
      assertThat(updatedOneToOneNonPlaceholderSession.startsAt).isEqualTo(session5Date.atTime(10, 0))
      assertThat(updatedOneToOneNonPlaceholderSession.endsAt).isEqualTo(session5Date.atTime(11, 0))

      // Verify ndeliusAppointments update request (bundled)
      val expectedBundleRequest = UpdateAppointmentsRequestFactory()
        .withAppointments(
          listOf(
            UpdateAppointmentRequestFactory()
              .withReference(appointment2.ndeliusAppointmentId)
              .withDate(session2Date)
              .withStartTime(LocalTime.of(10, 0))
              .withEndTime(LocalTime.of(11, 0))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(regularFacilitator.ndeliusPersonCode))
              .withTeam(RequestCode(regularFacilitator.ndeliusTeamCode))
              .withNotes(null)
              .withDescription("Test Module 2")
              .produce(),
            UpdateAppointmentRequestFactory()
              .withReference(placeholderOneToOneAppointment.ndeliusAppointmentId)
              .withDate(session3Date)
              .withStartTime(LocalTime.of(10, 0))
              .withEndTime(LocalTime.of(11, 0))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(regularFacilitator.ndeliusPersonCode))
              .withTeam(RequestCode(regularFacilitator.ndeliusTeamCode))
              .withNotes(null)
              .withDescription("Session 3")
              .produce(),
            UpdateAppointmentRequestFactory()
              .withReference(appointment1.ndeliusAppointmentId)
              .withDate(session1Date)
              .withStartTime(LocalTime.of(11, 0))
              .withEndTime(LocalTime.of(12, 0))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(regularFacilitator.ndeliusPersonCode))
              .withTeam(RequestCode(regularFacilitator.ndeliusTeamCode))
              .withNotes(null)
              .withDescription("Test Module 1")
              .produce(),
          ),
        )
        .produce()
      nDeliusApiStubs.verifyPutAppointments(1, expectedBundleRequest)
    }

    @Test
    fun `should reschedule individual session and update its nDelius appointment`() {
      // Given
      stubAuthTokenEndpoint()
      val programmeTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Post-programme review")
      val treatmentManager = testDataGenerator.createFacilitator(
        FacilitatorEntityFactory()
          .withId(null)
          .produce(),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withTreatmentManager(treatmentManager)
          .produce(),
      )

      val referral = testDataGenerator.createReferral(
        personForename = "John",
        personSurname = "Doe",
        crn = "X123457",
      )

      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .withStartsAt(LocalDateTime.now().plusDays(1).withHour(10).withMinute(0))
          .withEndsAt(LocalDateTime.now().plusDays(1).withHour(11).withMinute(0))
          .produce(),
      )
      val app = testDataGenerator.createNDeliusAppointment(session, referral)
      val regularFacilitator = testDataGenerator.createFacilitator(FacilitatorEntityFactory().withId(null).produce())
      testDataGenerator.createSessionFacilitator(session, regularFacilitator)

      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      // Reschedule Session to be 1 hour later
      val rescheduleRequest = RescheduleSessionRequest(
        sessionStartDate = LocalDate.now().plusDays(1),
        sessionStartTime = SessionTime(hour = 11, minutes = 0, amOrPm = AmOrPm.AM),
        sessionEndTime = SessionTime(hour = 12, minutes = 0, amOrPm = AmOrPm.PM),
        rescheduleOtherSessions = false,
      )

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = rescheduleRequest,
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val expectedUpdateRequest = UpdateAppointmentsRequestFactory()
        .withAppointments(
          listOf(
            UpdateAppointmentRequestFactory()
              .withReference(app.ndeliusAppointmentId)
              .withDate(LocalDate.now().plusDays(1))
              .withStartTime(LocalTime.of(11, 0))
              .withEndTime(LocalTime.of(12, 0))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(regularFacilitator.ndeliusPersonCode))
              .withTeam(RequestCode(regularFacilitator.ndeliusTeamCode))
              .withNotes(null)
              .withDescription("Post-programme review")
              .produce(),
          ),
        )
        .produce()
      nDeliusApiStubs.verifyPutAppointments(1, expectedUpdateRequest)
    }
  }

  @Nested
  @DisplayName("DELETE /session/{sessionId}")
  inner class DeleteSession {
    @Test
    fun `return 200 when the session is deleted`() {
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val session =
        sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val sessionId = session?.id

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.DELETE,
        "session/$sessionId",
        object : ParameterizedTypeReference<String>() {},
      )

      // Then
      assertThat(response).isEqualTo("${session?.moduleName} ${session?.sessionNumber} has been deleted.")

      val savedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)
      assertThat(savedGroup!!.sessions.find { it.id == sessionId }).isNull()
    }

    @Test
    fun `return correct session name format for pre group session deletion`() {
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val preGroupSession = group.sessions.find { it.moduleName == "Pre-group one-to-ones" }!!

      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val scheduledSession = testGroupHelper.scheduleSession(group, referral, preGroupSession)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.DELETE,
        "session/${scheduledSession.id}",
        object : ParameterizedTypeReference<String>() {},
      )

      // Then
      assertThat(response).isEqualTo("Alex River: Pre-group one-to-one has been deleted.")

      val savedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)
      assertThat(savedGroup!!.sessions.find { it.id == scheduledSession }).isNull()
    }

    @Test
    fun `return correct session name format for post-programme review deletion`() {
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val postProgrammeSession = group.sessions.find { it.moduleName == "Post-programme reviews" }!!

      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()

      val scheduledSession = testGroupHelper.scheduleSession(group, referral, postProgrammeSession)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.DELETE,
        "session/${scheduledSession.id}",
        object : ParameterizedTypeReference<String>() {},
      )

      // Then
      assertThat(response).isEqualTo("Alex River: Post-programme review has been deleted.")

      val savedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)
      assertThat(savedGroup!!.sessions.find { it.id == scheduledSession }).isNull()
    }

    @Test
    fun `return correct session name format for other modules deletion`() {
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val groupSession =
        group.sessions.find { (it.moduleName != "Post-programme reviews" || it.moduleName != "Pre-group one-to-ones") && it.sessionType == SessionType.GROUP }!!

      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val scheduledSession = testGroupHelper.scheduleSession(group, referral, groupSession)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.DELETE,
        "session/${scheduledSession.id}",
        object : ParameterizedTypeReference<String>() {},
      )

      // Then
      assertThat(response).isEqualTo("${scheduledSession.moduleName} ${scheduledSession.sessionNumber} has been deleted.")

      val savedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)
      assertThat(savedGroup!!.sessions.find { it.id == scheduledSession }).isNull()
    }

    @Test
    fun `return 404 when the session is not found on delete`() {
      val sessionId = UUID.randomUUID()

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.DELETE,
        uri = "/session/$sessionId",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )
      assertThat(exception.userMessage).isEqualTo("Not Found: Session with id $sessionId not found.")
    }

    @Test
    fun `return 401 when unauthorised on delete session`() {
      val sessionId = UUID.randomUUID()

      webTestClient
        .method(HttpMethod.DELETE)
        .uri("/session/$sessionId")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("GET /bff/session/{sessionId}/attendees")
  inner class GetSessionAttendees {
    private lateinit var session: SessionEntity
    private lateinit var referral1: ReferralEntity
    private lateinit var referral2: ReferralEntity
    private lateinit var group: ProgrammeGroupEntity

    @BeforeEach
    fun beforeEach() {
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Managing myself one-to-one")

      group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .withStartsAt(LocalDateTime.of(2026, 5, 21, 11, 0))
          .withEndsAt(LocalDateTime.of(2026, 5, 21, 13, 30))
          .produce(),
      )
      referral1 = testDataGenerator.createReferral(
        personForename = "John",
        personSurname = "Doe",
        crn = "X123456",
      )
      referral2 = testDataGenerator.createReferral(
        personForename = "Alex",
        personSurname = "River",
        crn = "X654321",
      )
    }

    @Test
    fun `should return list of attendees for session`() {
      // Given
      stubAuthTokenEndpoint()
      // Assign both referrals to a group but only add one attendee on the session
      testDataGenerator.allocateReferralsToGroup(listOf(referral1, referral2), group)
      testDataGenerator.createAttendee(referral1, session)
      nDeliusApiStubs.stubAccessCheck(true, referral1.crn, referral2.crn)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/attendees",
        object : ParameterizedTypeReference<EditSessionAttendeesResponse>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.attendees).isNotEmpty
      assertThat(response.attendees).extracting<Boolean> { it.currentlyAttending }.containsOnlyOnce(true)
      assertThat(response.attendees[0].isExcluded).isFalse
      assertThat(response.attendees[0].isLimitedAccessOffender).isFalse
      assertThat(response.attendees[1].isExcluded).isFalse
      assertThat(response.attendees[1].isLimitedAccessOffender).isFalse
    }

    @Test
    fun `should return NOT FOUND if session does not exist`() {
      // Given
      val sessionId = UUID.randomUUID()
      // When
      val response = performRequestAndExpectStatus(
        HttpMethod.GET,
        "/bff/session/$sessionId/attendees",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Session not found with id: $sessionId")
    }

    @Test
    fun `should return empty attendees list if group has no members`() {
      // Given
      // When
      val response = performRequestAndExpectStatus(
        HttpMethod.GET,
        "/bff/session/${session.id}/attendees",
        object : ParameterizedTypeReference<EditSessionAttendeesResponse>() {},
        HttpStatus.OK.value(),
      )

      assertThat(response.attendees).isEmpty()
      assertThat(response.sessionId).isEqualTo(session.id)
    }

    @Test
    fun `return 403 when unauthorised on get session attendees`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/session/${UUID.randomUUID()}/attendees")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("PUT /session/{sessionId}/attendees")
  inner class UpdateSessionAttendees {
    private lateinit var session: SessionEntity
    private lateinit var referral1: ReferralEntity
    private lateinit var referral2: ReferralEntity
    private lateinit var group: ProgrammeGroupEntity

    @BeforeEach
    fun beforeEach() {
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Managing myself one-to-one")

      group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .produce(),
      )
      val regularFacilitator = testDataGenerator.createFacilitator(FacilitatorEntityFactory().withId(null).produce())
      testDataGenerator.createSessionFacilitator(session, regularFacilitator)

      referral1 = testDataGenerator.createReferral(
        personForename = "John",
        personSurname = "Doe",
        crn = "X123456",
      )
      referral2 = testDataGenerator.createReferral(
        personForename = "Alex",
        personSurname = "River",
        crn = "X654321",
      )
    }

    @Test
    fun `should allow adding an appointment to a past session`() {
      // Given
      stubAuthTokenEndpoint()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      session.startsAt = LocalDateTime.now().minusDays(1)
      session.endsAt = LocalDateTime.now().minusDays(1).plusHours(1)
      sessionRepository.save(session)

      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referral1.id!!))

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<String>() {},
        request,
        HttpStatus.OK.value(),
      )

      // Then
      assertThat(response).isEqualTo("John Doe has been added to this session.")

      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.attendees).hasSize(1)
      assertThat(updatedSession.attendees.single().referral.id).isEqualTo(referral1.id)

      wiremock.verify(1, postRequestedFor(urlEqualTo("/appointments")))
      wiremock.verify(0, putRequestedFor(urlEqualTo("/appointments")))
      wiremock.verify(0, deleteRequestedFor(urlEqualTo("/appointments")))

      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!))
        .extracting<UUID> { it.referral.id }
        .containsExactly(referral1.id)
    }

    @Test
    fun `should leave appointments unchanged when attempting to remove an appointment from a past session`() {
      // Given
      stubAuthTokenEndpoint()
      testDataGenerator.createAttendee(referral1, session)
      val existingAppointment = testDataGenerator.createNDeliusAppointment(session, referral1)

      session.startsAt = LocalDateTime.now().minusDays(1)
      session.endsAt = LocalDateTime.now().minusDays(1).plusHours(1)
      sessionRepository.save(session)

      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referral1.id!!))

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<String>() {},
        request,
        HttpStatus.OK.value(),
      )

      // Then
      assertThat(response).isEqualTo("No changes were made")

      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.attendees).hasSize(1)
      assertThat(updatedSession.attendees.single().referral.id).isEqualTo(referral1.id)

      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!))
        .extracting<UUID> { it.ndeliusAppointmentId }
        .containsExactly(existingAppointment.ndeliusAppointmentId)

      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
      wiremock.verify(0, deleteRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should reject adding and removing attendees when request removes an appointment from a past session`() {
      // Given
      stubAuthTokenEndpoint()
      testDataGenerator.createAttendee(referral1, session)
      val existingAppointment = testDataGenerator.createNDeliusAppointment(session, referral1)

      session.startsAt = LocalDateTime.now().minusDays(1)
      session.endsAt = LocalDateTime.now().minusDays(1).plusHours(1)
      sessionRepository.save(session)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referral1.id!!, referral2.id!!))

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<String>() {},
        request,
        HttpStatus.OK.value(),
      )

      // Then
      assertThat(response).isEqualTo("Alex River has been added to this session.")

      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.attendees).hasSize(2)
      assertThat(updatedSession.attendees.map { it.referral.id }).isEqualTo(listOf(referral1.id, referral2.id))

      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!)).hasSize(2)
        .extracting<UUID> { it.ndeliusAppointmentId }
        .contains(existingAppointment.ndeliusAppointmentId)

      wiremock.verify(1, postRequestedFor(urlEqualTo("/appointments")))
      wiremock.verify(0, deleteRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should update session attendees successfully`() {
      // Given
      stubAuthTokenEndpoint()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referral1.id!!, referral2.id!!))

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<String>() {},
        request,
        HttpStatus.OK.value(),
      )

      // Then
      assertThat(response).isEqualTo("John Doe, Alex River have been added to this session.")
      val updatedSession = sessionRepository.findById(session.id!!).get()
      assertThat(updatedSession.attendees).hasSize(2)
      assertThat(updatedSession.attendees.map { it.referral.id }).containsExactlyInAnyOrder(referral1.id, referral2.id)

      wiremock.verify(1, postRequestedFor(urlEqualTo("/appointments")))
      wiremock.verify(0, putRequestedFor(urlEqualTo("/appointments")))
      wiremock.verify(0, deleteRequestedFor(urlEqualTo("/appointments")))

      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!))
        .extracting<UUID> { it.referral.id }
        .containsExactlyInAnyOrder(referral1.id, referral2.id)
    }

    @Test
    fun `should return 404 if session does not exist`() {
      // Given
      val sessionId = UUID.randomUUID()
      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referral1.id!!))

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/$sessionId/attendees",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        request,
        HttpStatus.NOT_FOUND.value(),
      )

      // Then
      assertThat(response.userMessage).isEqualTo("Not Found: Session not found with id: $sessionId")
    }

    @Test
    fun `should return 404 if referral does not exist`() {
      // Given
      val referralId = UUID.randomUUID()
      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referralId))

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        request,
        HttpStatus.NOT_FOUND.value(),
      )

      // Then
      assertThat(response.userMessage).isEqualTo("Not Found: Referral not found with id: $referralId")
    }

    @Test
    fun `should return 403 when unauthorised on update session attendees`() {
      // Given
      val request = UpdateSessionAttendeesRequest(referralIdList = listOf(referral1.id!!))

      // When & Then
      webTestClient
        .method(HttpMethod.PUT)
        .uri("/session/${session.id}/attendees")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(request)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `should return 400 if referralIdList is empty`() {
      // Given
      val request = UpdateSessionAttendeesRequest(referralIdList = emptyList())

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        request,
        HttpStatus.BAD_REQUEST.value(),
      )

      // Then
      assertThat(response.userMessage).contains("Invalid value for parameter updateAttendeesRequest")
    }

    @Test
    fun `should return 400 if referralIdList is null`() {
      // Given
      val request = mapOf("referralIdList" to null)

      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/${session.id}/attendees",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        request,
        HttpStatus.BAD_REQUEST.value(),
      )

      // Then
      assertThat(response.userMessage).contains("Bad request")
    }
  }

  @Nested
  @DisplayName("GET /bff/session/{sessionId}/session-facilitators")
  inner class GetSessionFacilitators {
    private lateinit var group: ProgrammeGroupEntity

    @BeforeEach
    fun beforeEach() {
      val facilitators: List<CreateGroupTeamMember> =
        buildList {
          add(CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER))
          repeat(2) { add(CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)) }
        }
      group = testGroupHelper.createGroup(teamMembers = facilitators)
      nDeliusApiStubs.stubUserTeamsResponse(
        "AUTH_ADM",
        NDeliusUserTeams(
          teams = listOf(
            NDeliusUserTeam(
              code = "TEAM001",
              description = "Test Team 1",
              pdu = CodeDescription("PDU001", "Test PDU 1"),
              region = CodeDescription("WIREMOCKED_REGION", "WIREMOCKED REGION"),
            ),
          ),
        ),
      )
    }

    @Test
    fun `should return list of facilitators for the session and set currentlyFacilitating to true for facilitators already part of the group`() {
      // Given
      // Stub NDelius response with 2 facilitators already assigned to the group and one that is just pulled from the full list from NDelius
      val groupFacilitators: MutableList<RegionDto.MemberDto> =
        group.groupFacilitators.map {
          MemberDtoFactory().produce(
            code = it.facilitatorCode,
            name = FullName(
              forename = it.facilitatorForename,
              surname = it.facilitatorSurname,
              middleNames = it.facilitatorMiddleNames,
            ),
          )
        }.toMutableList()
      groupFacilitators.add(
        MemberDtoFactory().produce(
          code = randomAlphanumericString(),
          name = randomFullName(),
        ),
      )
      val teams = listOf(TeamDtoFactory().produce(members = groupFacilitators))
      val regionWithMembers = RegionDtoFactory().produce(
        teams = teams,
      )
      nDeliusApiStubs.stubRegionWithAccreditedProgrammesMembersResponse("WIREMOCKED_REGION", regionWithMembers)
      val sessionId = group.sessions.find { it.sessionType == SessionType.GROUP }!!.id!!

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/$sessionId/session-facilitators",
        object : ParameterizedTypeReference<EditSessionFacilitatorsResponse>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.facilitators).isNotEmpty
      // Only 1 facilitator that is not in the group currently
      assertThat(response.facilitators).extracting<Boolean> { it.currentlyFacilitating }.containsOnlyOnce(false)
    }

    @Test
    fun `should empty facilitators list when username doesn't belong to region`() {
      // Given
      val username = "AUTH_ADM"
      val userTeams = NDeliusUserTeams(teams = listOf())
      nDeliusApiStubs.stubUserTeamsResponse(username, userTeams)
      // Stub Ndelius Response with 2 facilitators already assigned to the group and one that is just pulled from the full list from Ndelius
      val groupFacilitators: MutableList<NDeliusRegionWithMembers.NDeliusUserTeamMembers> =
        group.groupFacilitators.map {
          NDeliusUserTeamMembersFactory().produce(
            code = it.facilitatorCode,
            name = FullName(
              forename = it.facilitatorForename,
              surname = it.facilitatorSurname,
              middleNames = it.facilitatorMiddleNames,
            ),
          )
        }.toMutableList()
      groupFacilitators.add(
        NDeliusUserTeamMembersFactory().produce(
          code = randomAlphanumericString(),
          name = randomFullName(),
        ),
      )
      val teams = listOf(NDeliusUserTeamWithMembersFactory().produce(members = groupFacilitators))
      val pdu = NDeliusPduWithTeamFactory().produce(team = teams)
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(
        pdus = listOf(pdu),
        code = "WIREMOCKED_REGION",
      )
      nDeliusApiStubs.stubRegionWithMembersResponse("WIREMOCKED_REGION", regionWithMembers)
      val sessionId = group.sessions.find { it.sessionType == SessionType.GROUP }!!.id!!

      // When
      val result = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/$sessionId/session-facilitators",
        returnType = object : ParameterizedTypeReference<EditSessionFacilitatorsResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(result.facilitators).isEmpty()
    }

    @Test
    fun `should return page title in the correct format for a pre group session`() {
      // Given
      // Stub Ndelius Response with 2 facilitators already assigned to the group and one that is just pulled from the full list from Ndelius
      val groupFacilitators: MutableList<NDeliusRegionWithMembers.NDeliusUserTeamMembers> =
        group.groupFacilitators.map {
          NDeliusUserTeamMembersFactory().produce(
            code = it.facilitatorCode,
            name = FullName(
              forename = it.facilitatorForename,
              surname = it.facilitatorSurname,
              middleNames = it.facilitatorMiddleNames,
            ),
          )
        }.toMutableList()
      groupFacilitators.add(
        NDeliusUserTeamMembersFactory().produce(
          code = randomAlphanumericString(),
          name = randomFullName(),
        ),
      )
      val teams = listOf(NDeliusUserTeamWithMembersFactory().produce(members = groupFacilitators))
      val pdu = NDeliusPduWithTeamFactory().produce(team = teams)
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(
        pdus = listOf(pdu),
        code = "WIREMOCKED_REGION",
      )
      nDeliusApiStubs.stubRegionWithMembersResponse("WIREMOCKED_REGION", regionWithMembers)
      // Given
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Pre-group one-to-one")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .produce(),
      )
      val referral = testDataGenerator.createReferral(
        personForename = "Alex",
        personSurname = "River",
        crn = "X123456",
      )
      val attendee = testDataGenerator.createAttendee(referral, session)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/session-facilitators",
        object : ParameterizedTypeReference<EditSessionFacilitatorsResponse>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.pageTitle).isEqualTo("Edit ${attendee.personForename} ${attendee.personSurname}: Pre-group one-to-one")
    }

    @Test
    fun `should return page title in the correct format for a post programme review session`() {
      // Given
      // Stub Ndelius Response with 2 facilitators already assigned to the group and one that is just pulled from the full list from Ndelius
      val groupFacilitators: MutableList<NDeliusRegionWithMembers.NDeliusUserTeamMembers> =
        group.groupFacilitators.map {
          NDeliusUserTeamMembersFactory().produce(
            code = it.facilitatorCode,
            name = FullName(
              forename = it.facilitatorForename,
              surname = it.facilitatorSurname,
              middleNames = it.facilitatorMiddleNames,
            ),
          )
        }.toMutableList()
      groupFacilitators.add(
        NDeliusUserTeamMembersFactory().produce(
          code = randomAlphanumericString(),
          name = randomFullName(),
        ),
      )
      val teams = listOf(NDeliusUserTeamWithMembersFactory().produce(members = groupFacilitators))
      val pdu = NDeliusPduWithTeamFactory().produce(team = teams)
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(
        pdus = listOf(pdu),
        code = "WIREMOCKED_REGION",
      )
      nDeliusApiStubs.stubRegionWithMembersResponse("WIREMOCKED_REGION", regionWithMembers)
      // Given
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Post-programme review")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .produce(),
      )
      val referral = testDataGenerator.createReferral(
        personForename = "Alex",
        personSurname = "River",
        crn = "X123456",
      )
      val attendee = testDataGenerator.createAttendee(referral, session)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/session-facilitators",
        object : ParameterizedTypeReference<EditSessionFacilitatorsResponse>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.pageTitle).isEqualTo("Edit ${attendee.personForename} ${attendee.personSurname}: Post-programme review")
    }

    @Test
    fun `should return page title in the correct format for a non pre group or post programme review session`() {
      // Given
      // Stub Ndelius Response with 2 facilitators already assigned to the group and one that is just pulled from the full list from Ndelius
      val groupFacilitators: MutableList<NDeliusRegionWithMembers.NDeliusUserTeamMembers> =
        group.groupFacilitators.map {
          NDeliusUserTeamMembersFactory().produce(
            code = it.facilitatorCode,
            name = FullName(
              forename = it.facilitatorForename,
              surname = it.facilitatorSurname,
              middleNames = it.facilitatorMiddleNames,
            ),
          )
        }.toMutableList()
      groupFacilitators.add(
        NDeliusUserTeamMembersFactory().produce(
          code = randomAlphanumericString(),
          name = randomFullName(),
        ),
      )
      val teams = listOf(NDeliusUserTeamWithMembersFactory().produce(members = groupFacilitators))
      val pdu = NDeliusPduWithTeamFactory().produce(team = teams)
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(
        pdus = listOf(pdu),
        code = "WIREMOCKED_REGION",
      )
      nDeliusApiStubs.stubRegionWithMembersResponse("WIREMOCKED_REGION", regionWithMembers)
      // Given
      val programmeTemplate = accreditedProgrammeTemplateRepository.findFirstByName("Building Choices")!!
      val sessionTemplate = moduleSessionTemplateRepository.findByName("Getting started one-to-one")

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate!!)
          .produce(),
      )
      val referral = testDataGenerator.createReferral(
        personForename = "Alex",
        personSurname = "River",
        crn = "X123456",
      )
      val attendee = testDataGenerator.createAttendee(referral, session)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/session-facilitators",
        object : ParameterizedTypeReference<EditSessionFacilitatorsResponse>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.pageTitle).isEqualTo("Edit ${attendee.personForename} ${attendee.personSurname}: Getting started one-to-one")
    }

    @Test
    fun `should return NOT FOUND if session does not exist`() {
      // Given
      val sessionId = UUID.randomUUID()
      // When
      val response = performRequestAndExpectStatus(
        HttpMethod.GET,
        "/bff/session/$sessionId/session-facilitators",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Session not found with id: $sessionId")
    }

    @Test
    fun `return 403 when unauthorised on get session facilitators`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/session/${UUID.randomUUID()}/session-facilitators")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("PUT /session/{sessionId}/session-facilitators")
  inner class UpdateSessionFacilitators {

    @BeforeEach
    fun beforeEach() {
      wiremock.resetAll()
    }

    val facilitatorRequest = List(2) {
      EditSessionFacilitatorRequest(
        facilitatorName = PersonName(
          forename = randomFullName().forename,
          surname = randomFullName().surname,
          middleNames = randomFullName().middleNames,
        ),
        facilitatorCode = randomAlphanumericString(),
        teamName = randomAlphanumericString(),
        teamCode = randomUppercaseString(),
      )
    }

    @Test
    fun `should update the list of facilitators on the session and not call delius when no associated nDelius Appointment`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("GROUPCODE")
          .produce(),
      )
      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.of(2026, 4, 23, 13, 30))
          .withEndsAt(LocalDateTime.of(2026, 4, 23, 14, 30))
          .produce(),
      )

      assertThat(session.sessionFacilitators).isEmpty()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      // When
      performRequestAndExpectStatusAndReturnBody(
        httpMethod = HttpMethod.PUT,
        uri = "session/${session.id}/session-facilitators",
        body = facilitatorRequest,
        expectedResponseStatus = HttpStatus.NO_CONTENT.value(),
      ).isEmpty

      // Then
      val savedSession = sessionRepository.findByIdOrNull(session.id!!)!!
      val sessionFacilitatorCodes = savedSession.sessionFacilitators.map { it.facilitatorCode }

      assertThat(savedSession.sessionFacilitators).hasSize(2)
      assertThat(sessionFacilitatorCodes).containsAll(facilitatorRequest.map { it.facilitatorCode })

      val savedFacilitatorEntities = facilitatorRepository.findAll()
      assertThat(sessionFacilitatorCodes).containsAll(savedFacilitatorEntities.map { it.ndeliusPersonCode })

      wiremock.verify(0, putRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should update the list of facilitators on the session and call delius when session has associated nDelius Appointment`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Test Module", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.GROUP,
          pathway = Pathway.MODERATE_INTENSITY,
          name = "Test Session Template",
          durationMinutes = 120,
        ),
      )
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withAccreditedProgrammeTemplate(programmeTemplate)
          .withCode("GROUPCODE")
          .produce(),
      )
      val referral = testDataGenerator.createReferral(
        personForename = randomFullName().forename,
        personSurname = randomFullName().surname,
        crn = randomCrn(),
      )
      val programmeGroupMembershipList = testDataGenerator.allocateReferralsToGroup(listOf(referral), group)

      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(sessionTemplate)
          .withStartsAt(LocalDateTime.of(2026, 4, 23, 13, 30))
          .withEndsAt(LocalDateTime.of(2026, 4, 23, 14, 30))
          .produce(),
      )
      val regularFacilitator = testDataGenerator.createFacilitator(FacilitatorEntityFactory().withId(null).produce())

      val sessionAttendance = testDataGenerator.createSessionAttendance(
        SessionAttendanceEntityFactory()
          .withGroupMembership(programmeGroupMembershipList.first())
          .withSession(session)
          .withRecordedByFacilitator(regularFacilitator)
          .withOutcomeType(sessionAttendanceOutcomeTypeRepository.findByCode(ATTC)!!)
          .produce(),
      )

      testDataGenerator.createSessionNotesHistory(
        SessionNotesHistoryEntityFactory()
          .withAttendance(sessionAttendance)
          .withNotes("Test notes that should not change")
          .produce(),
      )

      val nDeliusAppointment = testDataGenerator.createNDeliusAppointment(session, referral)

      assertThat(session.sessionFacilitators).isEmpty()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      stubAuthTokenEndpoint()

      val editSessionFacilitatorRequest = listOf(
        EditSessionFacilitatorRequest(
          facilitatorName = PersonName(
            forename = randomFullName().forename,
            surname = randomFullName().surname,
            middleNames = randomFullName().middleNames,
          ),
          facilitatorCode = randomAlphanumericString(),
          teamName = randomAlphanumericString(),
          teamCode = randomUppercaseString(),
        ),
      )

      // When
      performRequestAndExpectStatusAndReturnBody(
        httpMethod = HttpMethod.PUT,
        uri = "session/${session.id}/session-facilitators",
        body = editSessionFacilitatorRequest,
        expectedResponseStatus = HttpStatus.NO_CONTENT.value(),
      ).isEmpty

      // Then
      val savedSession = sessionRepository.findByIdOrNull(session.id!!)!!
      assertThat(savedSession.attendances.first().outcomeType.code).isNotNull
      assertThat(savedSession.attendances.first().outcomeType.code).isEqualTo(ATTC)
      val sessionFacilitatorCodes = savedSession.sessionFacilitators.map { it.facilitatorCode }

      assertThat(savedSession.sessionFacilitators).hasSize(1)
      assertThat(sessionFacilitatorCodes).containsAll(editSessionFacilitatorRequest.map { it.facilitatorCode })

      val expectedUpdateRequest = UpdateAppointmentsRequestFactory()
        .withAppointments(
          listOf(
            UpdateAppointmentRequestFactory()
              .withReference(nDeliusAppointment.ndeliusAppointmentId)
              .withDate(LocalDate.of(2026, 4, 23))
              .withStartTime(LocalTime.of(13, 30))
              .withEndTime(LocalTime.of(14, 30))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(editSessionFacilitatorRequest.first().facilitatorCode))
              .withTeam(RequestCode(editSessionFacilitatorRequest.first().teamCode))
              .withOutcome(RequestCode(ATTC.toString()))
              .withNotes(null)
              .withDescription("Test Module 2")
              .produce(),
          ),
        )
        .produce()
      nDeliusApiStubs.verifyPutAppointments(1, expectedUpdateRequest)
      wiremock.verify(1, putRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should return 404 Not Found if session does not exist`() {
      // Given
      val sessionId = UUID.randomUUID()
      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/$sessionId/session-facilitators",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        facilitatorRequest,
        HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Session not found with id: $sessionId")
      wiremock.verify(0, putRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should return 400 Bad Request if body is empty`() {
      // Given
      val sessionId = UUID.randomUUID()
      // When
      val response = performRequestAndExpectStatusWithBody(
        HttpMethod.PUT,
        "/session/$sessionId/session-facilitators",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        listOf<String>(),
        HttpStatus.BAD_REQUEST.value(),
      )

      assertThat(response.userMessage).isEqualTo("Bad request: 400 BAD_REQUEST \"Validation failure\"")
      wiremock.verify(0, putRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `return 403 Forbidden when unauthorised on get session facilitators`() {
      webTestClient
        .method(HttpMethod.PUT)
        .uri("/session/${UUID.randomUUID()}/session-facilitators")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .bodyValue(facilitatorRequest)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!

      wiremock.verify(0, putRequestedFor(urlEqualTo("/appointments")))
    }
  }

  @Nested
  @DisplayName("POST /session/{sessionId}/attendance")
  inner class PostSessionAttendance {
    @Test
    fun `should POST session attendance request and return 201`() {
      // Given
      val username = "AUTH_ADM"
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )
      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val sessionId = sessionEntity!!.id!!

      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = sessionEntity.attendees.first().referralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes",
          ),
        ),
      )

      val createdByFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(createdByFullName).produce())

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response.responseMessage).isEqualTo("Attendance saved for session $sessionId")
      val updatedSessionEntity = sessionRepository.findById(sessionId)
      assertThat(updatedSessionEntity.isPresent).isTrue()
      assertThat(updatedSessionEntity.get().attendances.size).isEqualTo(1)
      val sessionAttendanceEntity = updatedSessionEntity.get().attendances.first()
      assertThat(sessionAttendanceEntity.outcomeType.attendance).isTrue()
      assertThat(sessionAttendanceEntity.recordedByFacilitator?.id)
        .isEqualTo(sessionEntity.sessionFacilitators.find { it.facilitatorType == FacilitatorType.REGULAR_FACILITATOR }?.facilitator?.id)
      assertThat(sessionAttendanceEntity.recordedAt?.year).isEqualTo(LocalDate.now().year)
      assertThat(sessionAttendanceEntity.recordedAt?.month?.value).isEqualTo(LocalDate.now().month.value)
      assertThat(sessionAttendanceEntity.recordedAt?.dayOfMonth).isEqualTo(LocalDate.now().dayOfMonth)
      assertThat(sessionAttendanceEntity.notesHistory.first().notes).isEqualTo("Test session notes")
      assertThat(sessionAttendanceEntity.notesHistory.first().createdByFullName).isEqualTo(createdByFullName)
      assertThat(sessionAttendanceEntity.outcomeType.code).isEqualTo(ATTC)

      val primaryFacilitator = sessionEntity.primaryFacilitator()
      nDeliusApiStubs.verifyPutAppointments(
        1,
        UpdateAppointmentsRequest(
          appointments = listOf(
            UpdateAppointmentRequestFactory()
              .withReference(sessionEntity.ndeliusAppointments.first().ndeliusAppointmentId)
              .withDate(sessionEntity.startsAt.toLocalDate())
              .withStartTime(sessionEntity.startsAt.toLocalTime())
              .withEndTime(sessionEntity.endsAt.toLocalTime())
              .withOutcome(RequestCode(ATTC.name))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(primaryFacilitator.ndeliusPersonCode))
              .withTeam(RequestCode(primaryFacilitator.ndeliusTeamCode))
              .withNotes("Test session notes")
              .withSensitive(false)
              .withDescription("Getting started 1")
              .produce(),
          ),
        ),
      )

      manageUsersApiStubs.verifyGetUser(1, username)
    }

    @Test
    fun `should POST create session attendance request and auto update referral status from scheduled to on programme`() {
      // Given
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )
      // Change the referral status to scheduled
      val secondStatus = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.now())
        .produce(
          referral,
          referralStatusDescriptionRepository.findByReferralStatusType(SCHEDULED)!!,
        )
      testDataGenerator.createReferralStatusHistory(secondStatus)

      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!)
          .find { it.sessionType == SessionType.ONE_TO_ONE && it.moduleName.startsWith("Pre-group") }
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val scheduledSession = testGroupHelper.scheduleSession(group, referral, sessionEntity!!)
      val sessionId = scheduledSession.id!!

      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = scheduledSession.attendees.first().referralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes",
            additionalDetails = "Test additional details",
          ),
        ),
      )

      val createdByFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(createdByFullName).produce())

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response.responseMessage).isEqualTo("Attendance saved for session $sessionId")
      val optionalReferralResult = referralRepository.findById(referral.id!!)
      assertThat(optionalReferralResult).isPresent()
      val referralResult = optionalReferralResult.get()
      assertThat(referralResult.statusHistories.first().referralStatusDescription.referralStatusType)
        .isEqualTo(ON_PROGRAMME)
      assertThat(referralResult.statusHistories.first().additionalDetails)
        .isEqualTo("Test additional details")
    }

    @Test
    fun `should POST update session attendance request and auto update referral status from scheduled to on programme`() {
      // Given
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      // Change the referral status to scheduled
      val secondStatus = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.now())
        .produce(
          referral,
          referralStatusDescriptionRepository.findByReferralStatusType(SCHEDULED)!!,
        )
      testDataGenerator.createReferralStatusHistory(secondStatus)

      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!)
          .find { it.sessionType == SessionType.ONE_TO_ONE && it.moduleName.startsWith("Pre-group") }
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val scheduledSession = testGroupHelper.scheduleSession(group, referral, sessionEntity!!)
      val sessionId = scheduledSession.id!!

      val createSessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = scheduledSession.attendees.first().referralId,
            outcomeCode = AFTC,
            sessionNotes = "Test session notes failed to comply",
          ),
        ),
      )

      val createdByFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(createdByFullName).produce())

      // create session attendance
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = createSessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val updateSessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = scheduledSession.attendees.first().referralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes complied",
          ),
        ),
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = updateSessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response.responseMessage).isEqualTo("Attendance saved for session $sessionId")
      val optionalReferralResult = referralRepository.findById(referral.id!!)
      assertThat(optionalReferralResult).isPresent()
      val referralResult = optionalReferralResult.get()
      assertThat(referralResult.statusHistories.first().referralStatusDescription.referralStatusType)
        .isEqualTo(ON_PROGRAMME)
    }

    @Test
    fun `should POST update session attendance request and auto update referral status from on programme to scheduled when non-attended outcome submitted`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      // Change the referral status to scheduled
      val secondStatus = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.now())
        .produce(
          referral,
          referralStatusDescriptionRepository.findByReferralStatusType(SCHEDULED)!!,
        )
      testDataGenerator.createReferralStatusHistory(secondStatus)

      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!)
          .find { it.sessionType == SessionType.ONE_TO_ONE && it.moduleName.startsWith("Pre-group") }
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val scheduledSession = testGroupHelper.scheduleSession(group, referral, sessionEntity!!)
      val sessionId = scheduledSession.id!!

      val createSessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = scheduledSession.attendees.first().referralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes attended",
          ),
        ),
      )

      val createdByFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(createdByFullName).produce())

      // create session attendance with ATTC -> auto transitions to ON_PROGRAMME
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = createSessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val initialReferralResult = referralRepository.findById(referral.id!!).get()
      assertThat(initialReferralResult.statusHistories.first().referralStatusDescription.referralStatusType)
        .isEqualTo(ON_PROGRAMME)

      val updateSessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = scheduledSession.attendees.first().referralId,
            outcomeCode = AFTC,
            sessionNotes = "Test session notes failed to comply",
          ),
        ),
      )

      // When - update attendance to AFTC
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = updateSessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then - auto transitions back to SCHEDULED
      assertThat(response.responseMessage).isEqualTo("Attendance saved for session $sessionId")
      val optionalReferralResult = referralRepository.findById(referral.id!!)
      assertThat(optionalReferralResult).isPresent()
      val referralResult = optionalReferralResult.get()
      assertThat(referralResult.statusHistories.first().referralStatusDescription.referralStatusType)
        .isEqualTo(SCHEDULED)
    }

    @Test
    fun `should POST update session attendance request and keep referral status as on programme when another attended Pre-group session exists`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      // Change the referral status to scheduled
      val secondStatus = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.now())
        .produce(
          referral,
          referralStatusDescriptionRepository.findByReferralStatusType(SCHEDULED)!!,
        )
      testDataGenerator.createReferralStatusHistory(secondStatus)

      val preGroupSession =
        sessionRepository.findByProgrammeGroupId(group.id!!)
          .first { it.sessionType == SessionType.ONE_TO_ONE && it.moduleName.startsWith("Pre-group") }
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      val session1 = testGroupHelper.scheduleSession(group, referral, preGroupSession)
      val session2 = testGroupHelper.scheduleSession(group, referral, preGroupSession)

      val createdByFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(createdByFullName).produce())

      // Record ATTC attendance for session 1 -> transitions to ON_PROGRAMME
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session1.id!!}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = referral.id!!,
              outcomeCode = ATTC,
              sessionNotes = "Session 1 attended",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Record ATTC attendance for session 2
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session2.id!!}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = referral.id!!,
              outcomeCode = ATTC,
              sessionNotes = "Session 2 attended",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // When - update session 2 attendance to AFTC
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session2.id!!}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = referral.id!!,
              outcomeCode = AFTC,
              sessionNotes = "Session 2 changed to failed to comply",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then - status remains ON_PROGRAMME because session 1 was attended
      assertThat(response.responseMessage).isEqualTo("Attendance saved for session ${session2.id!!}")
      val optionalReferralResult = referralRepository.findById(referral.id!!)
      assertThat(optionalReferralResult).isPresent()
      val referralResult = optionalReferralResult.get()
      assertThat(referralResult.statusHistories.first().referralStatusDescription.referralStatusType)
        .isEqualTo(ON_PROGRAMME)
    }

    @Test
    fun `should POST session attendance for a past group session after the PoP was removed from the group`() {
      // Given a PoP allocated to a group, with a group session that has since moved into the past
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(referral.id!!, group.id!!, "SYSTEM", "")

      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!).first { it.sessionType == SessionType.GROUP }
      sessionEntity.startsAt = LocalDateTime.now().minusDays(1)
      sessionEntity.endsAt = LocalDateTime.now().minusDays(1).plusHours(1)
      sessionRepository.save(sessionEntity)
      val sessionId = sessionEntity.id!!

      // When the PoP is removed from the group (soft-deletes the membership, keeps the past-session attendee)
      programmeGroupMembershipService.removeReferralFromGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        RemoveFromGroupRequest(
          referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(RETURN_TO_COURT)!!.id,
          additionalDetails = "removed from group",
        ),
      )
      assertThat(programmeGroupMembershipService.getCurrentlyAllocatedGroup(referral)).isNull()

      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName("John Smith").produce())

      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = referral.id!!,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes",
          ),
        ),
      )

      // Then attendance can still be recorded for the past session
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      assertThat(response.responseMessage).isEqualTo("Attendance saved for session $sessionId")
      val updatedSessionEntity = sessionRepository.findById(sessionId)
      assertThat(updatedSessionEntity.isPresent).isTrue()
      assertThat(updatedSessionEntity.get().attendances).hasSize(1)
      val sessionAttendanceEntity = updatedSessionEntity.get().attendances.first()
      assertThat(sessionAttendanceEntity.outcomeType.code).isEqualTo(ATTC)
      // The attendance is linked to the soft-deleted membership
      assertThat(sessionAttendanceEntity.groupMembership.deletedAt).isNotNull
      assertThat(sessionAttendanceEntity.groupMembership.referralId).isEqualTo(referral.id)
    }

    @Test
    fun `should return 400 when submitting attendance for someone who is not an attendee of the session`() {
      // Given a session with one allocated attendee
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(referral.id!!, group.id!!, "SYSTEM", "")
      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!).first { it.sessionType == SessionType.GROUP }
      val sessionId = sessionEntity.id!!

      // When attendance is submitted for a referral who is not an attendee of the session
      val nonAttendeeReferralId = UUID.randomUUID()
      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = nonAttendeeReferralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes",
          ),
        ),
      )

      // Then the request is rejected and nothing is recorded
      val error = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )

      assertThat(error.userMessage).contains("$nonAttendeeReferralId are not attendees of this session")
      assertThat(sessionRepository.findById(sessionId).get().attendances).isEmpty()
    }

    @Test
    fun `should not update nDelius when resubmitting an unchanged attendance`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )
      val sessionEntity =
        sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val sessionId = sessionEntity.id!!

      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = sessionEntity.attendees.first().referralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes",
          ),
        ),
      )

      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // When - resubmit the same outcome and notes
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then - no new attendance row is recorded and nDelius is only called once
      assertThat(sessionRepository.findById(sessionId).get().attendances).hasSize(1)
      val primaryFacilitator = sessionEntity.primaryFacilitator()
      nDeliusApiStubs.verifyPutAppointments(
        1,
        UpdateAppointmentsRequest(
          appointments = listOf(
            UpdateAppointmentRequestFactory()
              .withReference(sessionEntity.ndeliusAppointments.first().ndeliusAppointmentId)
              .withDate(sessionEntity.startsAt.toLocalDate())
              .withStartTime(sessionEntity.startsAt.toLocalTime())
              .withEndTime(sessionEntity.endsAt.toLocalTime())
              .withOutcome(RequestCode(ATTC.name))
              .withLocation(RequestCode(group.deliveryLocationCode))
              .withStaff(RequestCode(primaryFacilitator.ndeliusPersonCode))
              .withTeam(RequestCode(primaryFacilitator.ndeliusTeamCode))
              .withNotes("Test session notes")
              .withSensitive(false)
              .withDescription("Getting started 1")
              .produce(),
          ),
        ),
      )
    }

    @Test
    fun `should return 404 when a session is not found on POST session attendance request`() {
      // Given
      val sessionId = UUID.randomUUID()
      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = UUID.randomUUID(),
            outcomeCode = ATTC,
          ),
        ),
      )

      // When
      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = sessionAttendanceRequest,
      )

      // Then
      assertThat(exception.userMessage).isEqualTo("Not Found: Session not found with id: $sessionId")
    }

    @Test
    fun `should return 401 when unauthorised on POST session session attendance request`() {
      // Given
      val sessionId = UUID.randomUUID()
      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = UUID.randomUUID(),
            outcomeCode = ATTC,
          ),
        ),
      )

      // When
      webTestClient
        .method(HttpMethod.POST)
        .uri("/session/$sessionId/attendance")
        .contentType(MediaType.APPLICATION_JSON)
        .body(BodyInserters.fromValue(sessionAttendanceRequest))
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("GET /bff/session/{sessionId}/record-attendance")
  inner class GetRecordAttendance {
    @Test
    fun `should return 200 and most recent attendance data on GET record attendance by a session ID`() {
      // Given
      // Create group
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      // Allocate one referral to a group with 'Awaiting allocation'
      // status to ensure it's not returned as part of our waitlist data
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )
      val session =
        sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val sessionId = session!!.id!!
      val attendee = session.attendees.first()

      val userFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(userFullName).produce())
      nDeliusApiStubs.stubAccessCheck(granted = true, referral.crn)

      val sessionAttendanceRequest1 = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = ATTC,
            sessionNotes = "Test session notes",
          ),
        ),
      )

      // record first attendance
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest1,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val sessionAttendanceRequest2 = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = ATTC,
            sessionNotes = "Latest test session notes",
          ),
        ),
      )

      // record second attendance
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/$sessionId/attendance",
        body = sessionAttendanceRequest2,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/${session.id}/record-attendance",
        returnType = object : ParameterizedTypeReference<RecordSessionAttendance>() {},
      )

      // Then
      assertThat(response.sessionTitle).isEqualTo(session.sessionName)
      assertThat(response.sessionModule).isEqualTo("${session.moduleSessionTemplate.module.name} ${session.sessionNumber}")
      assertThat(response.groupRegionName).isEqualTo(group.regionName)
      assertThat(response.people).isNotEmpty()
      assertThat(response.isCatchup).isEqualTo(session.isCatchup)

      val person = response.people[0]
      val attendance = person.attendance

      assertThat(person).satisfies(
        { assertThat(it.referralId).isEqualTo(attendee.referralId) },
        { assertThat(it.name.forename).isEqualTo(attendee.personForename) },
        { assertThat(it.name.surname).isEqualTo(attendee.personSurname) },
        { assertThat(it.crn).isEqualTo(attendee.referral.crn) },
        { assertThat(it.sessionNotes).isEqualTo("Latest test session notes") },
        { assertThat(it.sessionNotesCreatedByFullName).isEqualTo(userFullName) },
        { assertThat(it.isLao).isFalse },
        { assertThat(it.isExcluded).isFalse },
      )

      assertThat(attendance).satisfies(
        { assertThat(it?.text).isEqualTo("Attended") },
        { assertThat(it?.code).isEqualTo("ATTC") },
      )
    }

    @Test
    fun `return 401 when unauthorised on GET record attendance by a session ID`() {
      // When
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/session/${UUID.randomUUID()}/record-attendance")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `return 404 when the session is not found on GET record attendance by a session ID`() {
      // Given
      val sessionId = UUID.randomUUID()

      // When
      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/$sessionId/record-attendance",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      // Then
      assertThat(exception.userMessage).isEqualTo("Not Found: Session not found with id: $sessionId")
    }

    @Test
    fun `should return 200 with isLao and isExcluded set to true on GET record attendance by a session ID`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )
      val session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val sessionId = session.id!!
      val attendee = session.attendees.first()

      val userFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(userFullName).produce())

      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = referral.crn,
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange(username = "AUTH_ADM")),
      )
      nDeliusApiStubs.stubAccessCheck(granted = false, referral.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/$sessionId/record-attendance",
        returnType = object : ParameterizedTypeReference<RecordSessionAttendance>() {},
      )

      // Then
      assertThat(response.people).isNotEmpty()
      val person = response.people.first { it.referralId == attendee.referralId }
      assertThat(person.isLao).isTrue
      assertThat(person.isExcluded).isTrue
    }
  }

  @Nested
  @DisplayName("GET /bff/session/{sessionId}/referral/{referralId}/session-notes")
  inner class GetSessionNotes {

    @Test
    fun `should return session notes for a referral`() {
      // Given
      val userFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(
        userDto = UserDtoFactory().withName(userFullName).produce(),
      )
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      // TODO mock out calls to userAccessService

      val session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val attendee = session.attendees.first()

      // Record attendance with notes
      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = ATTC,
            sessionNotes = "Participant engaged well with the material.",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      nDeliusApiStubs.stubAccessCheck(granted = true, referral.crn)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/referral/${referral.id}/session-notes",
        object : ParameterizedTypeReference<SessionNotes>() {},
      )

      // Then
      assertThat(response.personName.forename).isEqualTo(referral.personForename)
      assertThat(response.personName.surname).isEqualTo(referral.personSurname)
      assertThat(response.moduleName).isEqualTo(session.moduleName)
      assertThat(response.sessionName).isEqualTo(session.sessionName)
      assertThat(response.sessionNumber).isEqualTo(session.sessionNumber)
      assertThat(response.groupId).isEqualTo(group.id)
      assertThat(response.sessionId).isEqualTo(session.id)
      assertThat(response.sessionAttendance).isEqualTo("Attended - Complied")
      assertThat(response.sessionNotes).isEqualTo("Participant engaged well with the material.")
      assertThat(response.sessionNotesCreatedByFullName).isEqualTo(userFullName)
    }

    @Test
    fun `should return session notes with null notes when no notes provided`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val attendee = session.attendees.first()

      // Record attendance without notes
      val sessionAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = ATTC,
            sessionNotes = null,
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = sessionAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      nDeliusApiStubs.stubAccessCheck(granted = true, referral.crn)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/referral/${referral.id}/session-notes",
        object : ParameterizedTypeReference<SessionNotes>() {},
      )

      // Then
      assertThat(response.personName.forename).isEqualTo(referral.personForename)
      assertThat(response.personName.surname).isEqualTo(referral.personSurname)
      assertThat(response.sessionNotes).isNull()
    }

    @Test
    fun `should return latest session notes when multiple attendances recorded`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val attendee = session.attendees.first()

      // Record first attendance
      val firstAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = ATTC,
            sessionNotes = "Old notes",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = firstAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Record second attendance with updated notes
      val secondAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = ATTC,
            sessionNotes = "Latest updated notes",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = secondAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      nDeliusApiStubs.stubAccessCheck(granted = true, referral.crn)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/session/${session.id}/referral/${referral.id}/session-notes",
        object : ParameterizedTypeReference<SessionNotes>() {},
      )

      // Then
      assertThat(response.personName.forename).isEqualTo(referral.personForename)
      assertThat(response.personName.surname).isEqualTo(referral.personSurname)
      assertThat(response.sessionNotes).isEqualTo("Latest updated notes")
    }

    @Test
    fun `return 401 when unauthorised on GET session notes`() {
      // When
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/session/${UUID.randomUUID()}/referral/${UUID.randomUUID()}/session-notes")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `return 404 when session is not found on GET session notes`() {
      // Given
      val sessionId = UUID.randomUUID()
      val referralId = UUID.randomUUID()

      // When
      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/$sessionId/referral/$referralId/session-notes",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      // Then
      assertThat(exception.userMessage).isEqualTo("Not Found: Session with id $sessionId not found.")
    }

    @Test
    fun `return 404 when attendance is not found for referral on GET session notes`() {
      // Given
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val unrelatedReferralId = UUID.randomUUID()

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/session/${session.id}/referral/$unrelatedReferralId/session-notes",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )
    }
  }

  @Nested
  @DisplayName("When a session already has attendance recorded in nDelius")
  inner class WhenASessionAlreadyHasAttendanceInNDelius {

    private val sessionNotes = "Engaged well with the group exercise"
    private lateinit var session: SessionEntity
    private lateinit var referralId: UUID

    @BeforeEach
    fun beforeEach() {
      // Given a group session with one person allocated
      val group = testGroupHelper.createGroup()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      programmeGroupMembershipService.allocateReferralToGroup(referral.id!!, group.id!!, "SYSTEM", "")
      session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      referralId = referral.id!!

      // And the user has recorded their attendance with notes, which nDelius stores on the contact
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = SessionAttendance(listOf(SessionAttendee(referralId, ATTC, sessionNotes))),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Only the nDelius calls made after the notes were recorded matter to these tests
      wiremock.resetRequests()
    }

    @Test
    fun `changing the facilitators does not send the notes to nDelius again`() {
      // When
      performRequestAndExpectStatusAndReturnBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/session-facilitators",
        body = listOf(
          EditSessionFacilitatorRequest(
            facilitatorName = PersonName(
              forename = randomFullName().forename,
              surname = randomFullName().surname,
              middleNames = randomFullName().middleNames,
            ),
            facilitatorCode = randomAlphanumericString(),
            teamName = randomAlphanumericString(),
            teamCode = randomUppercaseString(),
          ),
        ),
        expectedResponseStatus = HttpStatus.NO_CONTENT.value(),
      ).isEmpty

      // Then nDelius is updated, keeping the outcome, without the notes it already has
      val update = updateSentToNDelius()
      assertThat(update.notes).isNull()
      assertThat(update.outcome?.code).isEqualTo(ATTC.name)
    }

    @Test
    fun `changing the date without moving other sessions does not send the notes to nDelius again`() {
      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = moveTheSessionADayLater(rescheduleOtherSessions = false),
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then nDelius is updated, keeping the outcome, without the notes it already has
      val update = updateSentToNDelius()
      assertThat(update.notes).isNull()
      assertThat(update.outcome?.code).isEqualTo(ATTC.name)
    }

    @Test
    fun `moving the session and the sessions after it keeps its outcome without sending the notes again`() {
      // When the user moves the session and selects 'Yes, automatically move...'
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = moveTheSessionADayLater(rescheduleOtherSessions = true),
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then the update for this session keeps its outcome, without the notes nDelius already has
      val contactReference = session.ndeliusAppointments.single().ndeliusAppointmentId
      val update = wiremock.findAll(putRequestedFor(urlEqualTo("/appointments")))
        .single()
        .let { objectMapper.readValue<UpdateAppointmentsRequest>(it.bodyAsString) }
        .appointments
        .single { it.reference == contactReference }
      assertThat(update.notes).isNull()
      assertThat(update.outcome?.code).isEqualTo(ATTC.name)
    }

    @Test
    fun `moving the session and the sessions after it changes nothing if nDelius refuses the outcome`() {
      // Given nDelius refuses this contact's outcome, as it does for an attended outcome on a future date
      val contactReference = session.ndeliusAppointments.single().ndeliusAppointmentId
      wiremock.stubFor(
        put(urlEqualTo("/appointments"))
          .withRequestBody(containing(contactReference.toString()))
          .willReturn(
            aResponse()
              .withStatus(HttpStatus.BAD_REQUEST.value())
              .withHeader("Content-Type", "application/json")
              .withBody("""{"message":"Only permissible absences can be recorded for a future attendance"}"""),
          ),
      )
      val groupId = session.programmeGroup.id!!
      val datesBeforeMoving = sessionRepository.findByProgrammeGroupId(groupId).associate { it.id to it.startsAt }

      // When the user moves the session and selects 'Yes, automatically move...'
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = moveTheSessionADayLater(rescheduleOtherSessions = true),
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )

      // Then no session has moved
      assertThat(sessionRepository.findByProgrammeGroupId(groupId).associate { it.id to it.startsAt })
        .isEqualTo(datesBeforeMoving)
    }

    @Test
    fun `changing only the outcome does not send the notes to nDelius again`() {
      // When the user changes the outcome, leaving the notes page as it was pre-filled
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = SessionAttendance(listOf(SessionAttendee(referralId, AFTC, sessionNotes))),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then nDelius gets the new outcome without the notes it already has
      val update = updateSentToNDelius()
      assertThat(update.notes).isNull()
      assertThat(update.outcome?.code).isEqualTo(AFTC.name)
    }

    @Test
    fun `a contact deleted in nDelius is recreated with the session notes and given a new reference`() {
      // Given the contact has since been deleted in nDelius
      val contactReference = session.ndeliusAppointments.single().ndeliusAppointmentId
      stubContactDeletedInNDelius(contactReference)

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = moveTheSessionADayLater(rescheduleOtherSessions = false),
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then the contact is recreated with the notes, because a new contact starts with none
      val recreatedContact = wiremock.findAll(postRequestedFor(urlEqualTo("/appointments")))
        .single()
        .let { objectMapper.readValue<CreateAppointmentRequest>(it.bodyAsString) }
        .appointments
        .single()
      assertThat(recreatedContact.reference).isNotEqualTo(contactReference)
      assertThat(recreatedContact.notes).contains(sessionNotes)

      // And the session now points at the recreated contact
      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!).single().ndeliusAppointmentId)
        .isEqualTo(recreatedContact.reference)
    }

    @Test
    fun `a contact deleted in nDelius keeps its reference when nDelius refuses to recreate it`() {
      // Given the contact has since been deleted in nDelius
      val contactReference = session.ndeliusAppointments.single().ndeliusAppointmentId
      stubContactDeletedInNDelius(contactReference)

      // And nDelius refuses to create a replacement
      wiremock.stubFor(
        post(urlEqualTo("/appointments"))
          .willReturn(
            aResponse()
              .withStatus(HttpStatus.BAD_REQUEST.value())
              .withHeader("Content-Type", "application/json")
              .withBody("""{"message":"Invalid Requirement IDs: [1]"}"""),
          ),
      )

      wiremock.stubFor(
        put(urlEqualTo("/appointments"))
          .willReturn(
            aResponse()
              .withStatus(HttpStatus.BAD_REQUEST.value())
              .withHeader("Content-Type", "application/json")
              .withBody("""{"message":"Invalid Requirement IDs: [1]"}"""),
          ),
      )

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        body = moveTheSessionADayLater(rescheduleOtherSessions = false),
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )

      // Then the new reference is not kept, as nDelius never created a contact with it
      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!).single().ndeliusAppointmentId)
        .isEqualTo(contactReference)
    }

    @Test
    fun `a contact deleted in nDelius is only recreated once if the user submits again while it is being recreated`() {
      // Given the contact has since been deleted in nDelius
      val contactReference = session.ndeliusAppointments.single().ndeliusAppointmentId
      stubContactDeletedInNDelius(contactReference)

      // And nDelius takes a while to create the replacement
      wiremock.stubFor(
        post(urlEqualTo("/appointments"))
          .willReturn(aResponse().withStatus(HttpStatus.CREATED.value()).withFixedDelay(2000)),
      )

      // When the user submits again while the first request is still waiting for nDelius
      val moveTheSession = {
        performRequestAndExpectStatusWithBody(
          httpMethod = HttpMethod.PUT,
          uri = "/session/${session.id}/reschedule",
          body = moveTheSessionADayLater(rescheduleOtherSessions = false),
          returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
          expectedResponseStatus = HttpStatus.OK.value(),
        )
      }
      val firstRequest = CompletableFuture.supplyAsync { moveTheSession() }
      await untilCallTo { wiremock.findAll(postRequestedFor(urlEqualTo("/appointments"))).size } matches { it == 1 }
      val secondRequest = CompletableFuture.supplyAsync { moveTheSession() }
      CompletableFuture.allOf(firstRequest, secondRequest).join()

      // Then only one contact is created, and the session points at it
      val recreatedContact = wiremock.findAll(postRequestedFor(urlEqualTo("/appointments")))
        .single()
        .let { objectMapper.readValue<CreateAppointmentRequest>(it.bodyAsString) }
        .appointments
        .single()
      assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!).single().ndeliusAppointmentId)
        .isEqualTo(recreatedContact.reference)
    }

    private fun stubContactDeletedInNDelius(contactReference: UUID) {
      wiremock.stubFor(
        put(urlEqualTo("/appointments"))
          .withRequestBody(containing(contactReference.toString()))
          .willReturn(
            aResponse()
              .withStatus(HttpStatus.BAD_REQUEST.value())
              .withHeader("Content-Type", "application/json")
              .withBody("""{"message":"Could not find appointments with references: [$contactReference]"}"""),
          ),
      )
    }

    private fun moveTheSessionADayLater(rescheduleOtherSessions: Boolean) = RescheduleSessionRequest(
      sessionStartDate = session.startsAt.toLocalDate().plusDays(1),
      sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
      sessionEndTime = SessionTime(hour = 11, minutes = 0, amOrPm = AmOrPm.AM),
      rescheduleOtherSessions = rescheduleOtherSessions,
    )

    private fun updateSentToNDelius() = wiremock.findAll(putRequestedFor(urlEqualTo("/appointments")))
      .single()
      .let { objectMapper.readValue<UpdateAppointmentsRequest>(it.bodyAsString) }
      .appointments
      .single()
  }
}
