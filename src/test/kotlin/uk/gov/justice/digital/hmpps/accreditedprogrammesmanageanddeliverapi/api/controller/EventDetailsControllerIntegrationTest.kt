package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ErrorResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralStatusInfo
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendee
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.eventDetails.ReferralCompletionData
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.eventDetails.ReferralStartData
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AmOrPm
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RemoveFromGroupRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RescheduleSessionRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ScheduleSessionRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.SessionScheduleType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.SessionTime
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionDateAndTimeResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.CreateGroupTeamMemberType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.FullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.ProbationPractitioner
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPersonalDetailsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupTeamMemberFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ALLOCATION
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ASSESSMENT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ProgrammeGroupMembershipService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ScheduleService
import java.time.LocalDate
import java.util.UUID

class EventDetailsControllerIntegrationTest : IntegrationTestBase() {

  @Autowired
  private lateinit var referralStatusDescriptionRepository: ReferralStatusDescriptionRepository

  @Autowired
  private lateinit var scheduleService: ScheduleService

  @Autowired
  private lateinit var sessionRepository: SessionRepository

  @Autowired
  private lateinit var programmeGroupMembershipService: ProgrammeGroupMembershipService

  @Nested
  inner class GetStatusChangeDetails {
    @Test
    fun `should return 200 response and ReferralStatusInfo`() {
      // Given
      // Creates referral and moves to awaiting allocation status
      val awaitingAllocationStatus =
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
      val referral = testReferralHelper.createReferral()
      testReferralHelper.updateReferralStatus(referral, awaitingAllocationStatus!!, "TEST ADDITIONAL DETAILS")

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/status-change-details",
        returnType = object : ParameterizedTypeReference<ReferralStatusInfo>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.newStatus).isEqualTo(AWAITING_ALLOCATION)
      assertThat(response.sourcedFromEntityId).isEqualTo(referral.eventId!!.toLong())
      assertThat(response.eventNumber).isEqualTo(referral.eventNumber)
      assertThat(response.sourcedFromEntityType).isEqualTo(referral.sourcedFrom)
      assertThat(response.notes).isEqualTo("TEST ADDITIONAL DETAILS")
      assertThat(response.description).isEqualTo("The person is ready to be allocated to a programme group.")
      assertThat(response.username).isEqualTo("AUTH_USER")
    }

    @Test
    fun `should return the probation practitioner as the username when the status was set by SYSTEM`() {
      // Given
      val referral = testReferralHelper.createReferral()
      stubPersonalDetailsWithPractitioner(
        referral.crn,
        ProbationPractitioner(name = FullName(forename = "Jane", surname = "Practitioner"), code = "PP123"),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/status-change-details",
        returnType = object : ParameterizedTypeReference<ReferralStatusInfo>() {},
      )

      // Then
      assertThat(response.newStatus).isEqualTo(AWAITING_ASSESSMENT)
      assertThat(response.username).isEqualTo("PP123")
    }

    @Test
    fun `should fall back to SYSTEM when nDelius has no probation practitioner for the person`() {
      // Given
      val referral = testReferralHelper.createReferral()
      stubPersonalDetailsWithPractitioner(referral.crn, probationPractitioner = null)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/status-change-details",
        returnType = object : ParameterizedTypeReference<ReferralStatusInfo>() {},
      )

      // Then
      assertThat(response.username).isEqualTo("SYSTEM")
    }

    @Test
    fun `should fall back to SYSTEM when the nDelius personal details call fails`() {
      // Given
      val referral = testReferralHelper.createReferral()
      nDeliusApiStubs.stubNotFoundPersonalDetailsResponse(referral.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/status-change-details",
        returnType = object : ParameterizedTypeReference<ReferralStatusInfo>() {},
      )

      // Then
      assertThat(response.username).isEqualTo("SYSTEM")
    }

    private fun stubPersonalDetailsWithPractitioner(crn: String, probationPractitioner: ProbationPractitioner?) {
      nDeliusApiStubs.stubPersonalDetailsResponseForCrn(
        crn,
        NDeliusPersonalDetailsFactory()
          .withCrn(crn)
          .withProbationPractitioner(probationPractitioner)
          .produce(),
      )
    }

    @Test
    fun `should return 401 when not authorized`() {
      // Given
      // Creates referral and moves to awaiting allocation status
      val awaitingAllocationStatus =
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
      val referral = testReferralHelper.createReferralAndUpdateStatus(awaitingAllocationStatus)

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/referral/${referral.id}/status-change-details")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  inner class GetCompletionData {

    @BeforeEach
    fun beforeEach() {
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
    }

    @Test
    fun `should return completion data when referral attended and complied with post-programme review`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val postProgrammeModule = buildingChoicesTemplate.modules.first { it.name == "Post-programme reviews" }
      val postProgrammeSessionTemplate = postProgrammeModule.sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = postProgrammeSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val session = scheduleService.scheduleSession(group.id!!, scheduleSessionRequest)

      val attendee = session.attendees.find { it.referralId == referral.id }!!

      // Record attendance as attended and complied
      val attendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.ATTC,
            sessionNotes = "Post-programme review completed successfully",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = attendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/completion-data",
        returnType = object : ParameterizedTypeReference<ReferralCompletionData>() {},
      )

      assertThat(response).isNotNull
      assertThat(response.licReqId).isEqualTo(referral.eventId)
      assertThat(response.licReqCompletedAt).isEqualTo(LocalDate.now().plusDays(1).atTime(10, 0))
      assertThat(response.sourcedFromEntityType).isEqualTo(referral.sourcedFrom)
    }

    @Test
    fun `should return 404 when referral is not found`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${UUID.randomUUID()}/completion-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 404 when referral has no group membership`() {
      val referral = testReferralHelper.createReferral()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/completion-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 404 when no post-programme review session exists`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/completion-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 400 when referral did not attend post-programme review`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val postProgrammeModule = buildingChoicesTemplate.modules.first { it.name == "Post-programme reviews" }
      val postProgrammeSessionTemplate = postProgrammeModule.sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = postProgrammeSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val session = scheduleService.scheduleSession(group.id!!, scheduleSessionRequest)

      val attendee = session.attendees.find { it.referralId == referral.id }!!

      // Record attendance as not attended
      val attendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.UAAB,
            sessionNotes = "Did not attend",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = attendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/completion-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )
    }

    @Test
    fun `should return most recent attendance when multiple attendances exist`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val postProgrammeModule = buildingChoicesTemplate.modules.first { it.name == "Post-programme reviews" }
      val postProgrammeSessionTemplate = postProgrammeModule.sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = postProgrammeSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val firstSession = scheduleService.scheduleSession(group.id!!, scheduleSessionRequest)

      // Record attendance on the first session as "not attended"
      val firstAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = firstSession.attendees.find { it.referralId == referral.id }!!.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.UAAB,
            sessionNotes = "Did not attend first time",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${firstSession.id}/attendance",
        body = firstAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Schedule a second post-programme review session and record attended and complied
      val secondSession = scheduleService.scheduleSession(
        group.id!!,
        scheduleSessionRequest.copy(startDate = LocalDate.now().plusDays(2)),
      )
      val secondAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = secondSession.attendees.find { it.referralId == referral.id }!!.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.ATTC,
            sessionNotes = "Attended and complied second time",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${secondSession.id}/attendance",
        body = secondAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/completion-data",
        returnType = object : ParameterizedTypeReference<ReferralCompletionData>() {},
      )

      assertThat(response).isNotNull
      assertThat(response.licReqId).isEqualTo(referral.eventId)
      // The second review was booked after the first, so the date the first was scheduled for is still used
      assertThat(response.licReqCompletedAt).isEqualTo(LocalDate.now().plusDays(1).atTime(10, 0))
      assertThat(response.sourcedFromEntityType).isEqualTo(referral.sourcedFrom)
    }

    @Test
    fun `should use the date the post-programme review was first scheduled for when it is re-arranged to a later date`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)
      val firstScheduledFor = LocalDate.now().plusDays(3)
      val postProgrammeReview = schedulePostProgrammeReview(group, referral, firstScheduledFor)
      rearrangeSession(postProgrammeReview, firstScheduledFor.plusDays(2))
      recordAttendance(postProgrammeReview, referral, SessionAttendanceNDeliusCode.ATTC)

      // When
      val response = getCompletionData(referral)

      // Then
      assertThat(response.licReqCompletedAt).isEqualTo(firstScheduledFor.atTime(10, 0))
    }

    @Test
    fun `should use the date the post-programme review took place when it is brought forward`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)
      val tookPlaceOn = LocalDate.now().plusDays(3)
      val postProgrammeReview = schedulePostProgrammeReview(group, referral, tookPlaceOn.plusDays(7))
      rearrangeSession(postProgrammeReview, tookPlaceOn)
      recordAttendance(postProgrammeReview, referral, SessionAttendanceNDeliusCode.ATTC)

      // When
      val response = getCompletionData(referral)

      // Then
      assertThat(response.licReqCompletedAt).isEqualTo(tookPlaceOn.atTime(10, 0))
    }

    @Test
    fun `should use the next booked post-programme review when the first one is deleted`() {
      // Given
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)
      val firstPostProgrammeReview = schedulePostProgrammeReview(group, referral, LocalDate.now().plusDays(3))
      val nextScheduledFor = LocalDate.now().plusDays(10)
      val nextPostProgrammeReview = schedulePostProgrammeReview(group, referral, nextScheduledFor)
      performRequestAndExpectStatusNoBody(
        httpMethod = HttpMethod.DELETE,
        uri = "/session/${firstPostProgrammeReview.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
      )
      recordAttendance(nextPostProgrammeReview, referral, SessionAttendanceNDeliusCode.ATTC)

      // When
      val response = getCompletionData(referral)

      // Then
      assertThat(response.licReqCompletedAt).isEqualTo(nextScheduledFor.atTime(10, 0))
    }

    @Test
    fun `should use the date the missed post-programme review was scheduled for when the person completes at a catch-up`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)
      val firstScheduledFor = LocalDate.now().plusDays(3)
      val postProgrammeReview = schedulePostProgrammeReview(group, referral, firstScheduledFor)
      recordAttendance(postProgrammeReview, referral, SessionAttendanceNDeliusCode.UAAB)
      val catchUp =
        schedulePostProgrammeReview(group, referral, firstScheduledFor.plusDays(7), SessionScheduleType.CATCH_UP)
      recordAttendance(catchUp, referral, SessionAttendanceNDeliusCode.ATTC)

      // When
      val response = getCompletionData(referral)

      // Then
      assertThat(response.licReqCompletedAt).isEqualTo(firstScheduledFor.atTime(10, 0))
    }

    @Test
    fun `should only use post-programme reviews in the group the person completes`() {
      // Given a review in the person's first group whose date has passed, so removing them from the group keeps it
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      val referral = testReferralHelper.createReferral()
      val firstGroup = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(firstGroup, referral)
      schedulePostProgrammeReview(firstGroup, referral, LocalDate.now().minusDays(7))
      programmeGroupMembershipService.removeReferralFromGroup(
        referral.id!!,
        firstGroup.id!!,
        "AUTH_USER",
        RemoveFromGroupRequest(
          referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)!!.id,
          additionalDetails = null,
        ),
      )

      // And a review in the group they complete
      val secondGroup = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(secondGroup, referral)
      val secondGroupScheduledFor = LocalDate.now().plusDays(3)
      val secondGroupPostProgrammeReview = schedulePostProgrammeReview(secondGroup, referral, secondGroupScheduledFor)
      recordAttendance(secondGroupPostProgrammeReview, referral, SessionAttendanceNDeliusCode.ATTC)

      // When
      val response = getCompletionData(referral)

      // Then
      assertThat(response.licReqCompletedAt).isEqualTo(secondGroupScheduledFor.atTime(10, 0))
    }

    @Test
    fun `should use the current date of a post-programme review booked before original dates were recorded`() {
      // Given a review with no original date, like those booked before it was recorded, that is then re-arranged
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)
      val postProgrammeReview = schedulePostProgrammeReview(group, referral, LocalDate.now().plusDays(3))
      sessionRepository.save(sessionRepository.findById(postProgrammeReview.id!!).get().apply { originalStartsAt = null })
      val rearrangedTo = LocalDate.now().plusDays(5)
      rearrangeSession(postProgrammeReview, rearrangedTo)
      recordAttendance(postProgrammeReview, referral, SessionAttendanceNDeliusCode.ATTC)

      // When
      val response = getCompletionData(referral)

      // Then
      assertThat(response.licReqCompletedAt).isEqualTo(rearrangedTo.atTime(10, 0))
    }

    private fun schedulePostProgrammeReview(
      group: ProgrammeGroupEntity,
      referral: ReferralEntity,
      startDate: LocalDate,
      sessionScheduleType: SessionScheduleType = SessionScheduleType.SCHEDULED,
    ): SessionEntity {
      val postProgrammeReviewTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
        .modules.first { it.name == "Post-programme reviews" }
        .sessionTemplates.first()

      return scheduleService.scheduleSession(
        group.id!!,
        ScheduleSessionRequest(
          sessionTemplateId = postProgrammeReviewTemplate.id!!,
          referralIds = listOf(referral.id!!),
          facilitators = listOf(
            CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
          ),
          startDate = startDate,
          startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
          endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
          sessionScheduleType = sessionScheduleType,
        ),
      )
    }

    private fun rearrangeSession(session: SessionEntity, newDate: LocalDate) {
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/session/${session.id}/reschedule",
        returnType = object : ParameterizedTypeReference<EditSessionDateAndTimeResponse>() {},
        body = RescheduleSessionRequest(
          sessionStartDate = newDate,
          sessionStartTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
          sessionEndTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
          rescheduleOtherSessions = false,
        ),
        expectedResponseStatus = HttpStatus.OK.value(),
      )
    }

    private fun recordAttendance(
      session: SessionEntity,
      referral: ReferralEntity,
      outcomeCode: SessionAttendanceNDeliusCode,
    ) {
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(referralId = referral.id!!, outcomeCode = outcomeCode, sessionNotes = "Session notes"),
          ),
        ),
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
    }

    private fun getCompletionData(referral: ReferralEntity): ReferralCompletionData = performRequestAndExpectOk(
      httpMethod = HttpMethod.GET,
      uri = "/referral/${referral.id}/completion-data",
      returnType = object : ParameterizedTypeReference<ReferralCompletionData>() {},
    )
  }

  @Nested
  inner class GetStartData {

    @BeforeEach
    fun beforeEach() {
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
    }

    @Test
    fun `should return start data when referral attended their pre-group one-to-one`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val preGroupModule = buildingChoicesTemplate.modules.first { it.name == "Pre-group one-to-ones" }
      val preGroupSessionTemplate = preGroupModule.sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = preGroupSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val session = scheduleService.scheduleSession(group.id!!, scheduleSessionRequest)

      val attendee = session.attendees.find { it.referralId == referral.id }!!

      // Record attendance as attended
      val attendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.ATTC,
            sessionNotes = "Attended pre-group one-to-one",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = attendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ReferralStartData>() {},
      )

      assertThat(response).isNotNull
      assertThat(response.licReqId).isEqualTo(referral.eventId)
      assertThat(response.licReqStartedAt).isNotNull()
      assertThat(response.sourcedFromEntityType).isEqualTo(referral.sourcedFrom)
    }

    @Test
    fun `should return 404 when referral is not found`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${UUID.randomUUID()}/start-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 404 when no actual start date has been recorded`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 404 when referral did not attend their only pre-group one-to-one`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val preGroupModule = buildingChoicesTemplate.modules.first { it.name == "Pre-group one-to-ones" }
      val preGroupSessionTemplate = preGroupModule.sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = preGroupSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val session = scheduleService.scheduleSession(group.id!!, scheduleSessionRequest)

      val attendee = session.attendees.find { it.referralId == referral.id }!!

      // Record attendance as not attended
      val attendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.UAAB,
            sessionNotes = "Did not attend",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = attendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 404 when referral attended their only pre-group one-to-one but failed to comply`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val preGroupModule = buildingChoicesTemplate.modules.first { it.name == "Pre-group one-to-ones" }
      val preGroupSessionTemplate = preGroupModule.sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = preGroupSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val session = scheduleService.scheduleSession(group.id!!, scheduleSessionRequest)

      val attendee = session.attendees.find { it.referralId == referral.id }!!

      // Record attendance as attended but failed to comply - this must not set an actual start date
      val attendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.AFTC,
            sessionNotes = "Attended but failed to comply",
          ),
        ),
      )
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = attendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should use the first complied pre-group one-to-one and ignore an earlier attended but failed to comply one`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val preGroupModule = buildingChoicesTemplate.modules.first { it.name == "Pre-group one-to-ones" }
      val preGroupSessionTemplate = preGroupModule.sessionTemplates.first()

      val failedToComplyRequest = ScheduleSessionRequest(
        sessionTemplateId = preGroupSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val failedToComplySession = scheduleService.scheduleSession(group.id!!, failedToComplyRequest)
      val failedToComplyAttendee = failedToComplySession.attendees.find { it.referralId == referral.id }!!

      // Earlier session: attended but failed to comply - should be ignored
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${failedToComplySession.id}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = failedToComplyAttendee.referralId,
              outcomeCode = SessionAttendanceNDeliusCode.AFTC,
              sessionNotes = "Attended but failed to comply",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Later session: attended and complied - this is the one that should set the actual start date
      val compliedRequest = failedToComplyRequest.copy(startDate = LocalDate.now().plusDays(2))
      val compliedSession = scheduleService.scheduleSession(group.id!!, compliedRequest)
      val compliedAttendee = compliedSession.attendees.find { it.referralId == referral.id }!!

      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${compliedSession.id}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = compliedAttendee.referralId,
              outcomeCode = SessionAttendanceNDeliusCode.ATTC,
              sessionNotes = "Attended and complied",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ReferralStartData>() {},
      )

      assertThat(response.licReqStartedAt.toLocalDate()).isEqualTo(compliedSession.startsAt.toLocalDate())
      assertThat(response.licReqStartedAt.toLocalDate()).isNotEqualTo(failedToComplySession.startsAt.toLocalDate())
    }

    @Test
    fun `should not overwrite actual start date when a later pre-group one-to-one is also attended`() {
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, referral)

      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val preGroupModule = buildingChoicesTemplate.modules.first { it.name == "Pre-group one-to-ones" }
      val preGroupSessionTemplate = preGroupModule.sessionTemplates.first()

      val firstScheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = preGroupSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(
          CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
        ),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val firstSession = scheduleService.scheduleSession(group.id!!, firstScheduleSessionRequest)
      val firstAttendee = firstSession.attendees.find { it.referralId == referral.id }!!

      // Record attendance as attended on the first pre-group one-to-one
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${firstSession.id}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = firstAttendee.referralId,
              outcomeCode = SessionAttendanceNDeliusCode.ATTC,
              sessionNotes = "Attended first pre-group one-to-one",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val firstResponse = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ReferralStartData>() {},
      )

      // Schedule and attend a second, later, pre-group one-to-one for the same referral
      val secondScheduleSessionRequest = firstScheduleSessionRequest.copy(startDate = LocalDate.now().plusDays(2))
      val secondSession = scheduleService.scheduleSession(group.id!!, secondScheduleSessionRequest)
      val secondAttendee = secondSession.attendees.find { it.referralId == referral.id }!!

      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/session/${secondSession.id}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = secondAttendee.referralId,
              outcomeCode = SessionAttendanceNDeliusCode.ATTC,
              sessionNotes = "Attended second pre-group one-to-one",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val secondResponse = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referral.id}/start-data",
        returnType = object : ParameterizedTypeReference<ReferralStartData>() {},
      )

      assertThat(secondResponse.licReqStartedAt).isEqualTo(firstResponse.licReqStartedAt)
    }
  }
}
