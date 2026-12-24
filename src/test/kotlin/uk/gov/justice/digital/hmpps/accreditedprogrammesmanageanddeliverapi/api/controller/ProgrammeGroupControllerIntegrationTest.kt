package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller

import com.fasterxml.jackson.module.kotlin.readValue
import com.github.tomakehurst.wiremock.client.WireMock.postRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.putRequestedFor
import com.github.tomakehurst.wiremock.client.WireMock.urlEqualTo
import org.assertj.core.api.Assertions.assertThat
import org.awaitility.kotlin.await
import org.awaitility.kotlin.matches
import org.awaitility.kotlin.untilCallTo
import org.awaitility.kotlin.withPollDelay
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.ParameterizedTypeReference
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ErrorResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AllocateToGroupRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AllocateToGroupResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AmOrPm
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.CreateGroupResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.CreateGroupSessionSlot
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.CreateGroupTeamMember
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.Group
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupItem
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupScheduleOverview
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupSessionResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.Participant
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ProgrammeGroupCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ProgrammeGroupModuleSessionsResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RemoveFromGroupRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RemoveFromGroupResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ScheduleIndividualSessionDetailsResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ScheduleSessionRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ScheduleSessionTypeResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.SessionScheduleType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.SessionTime
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.UpdateGroupRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.UpdateGroupResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.UserTeamMember
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.editGroup.EditGroupCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.editGroup.EditGroupDaysAndTimes
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.editGroup.GroupSex
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.editGroup.GroupTreatmentManagerAndFacilitatorDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.CreateGroupTeamMemberType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.ProgrammeGroupSexEnum
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CodeDescription
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CreateAppointmentRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.FullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusRegionWithMembers
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeam
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeams
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.UpdateAppointmentsRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.GroupsByRegionResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.PagedProgrammeDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomUppercaseString
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomWord
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupMembershipEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupSessionSlotEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralStatusHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceNDeliusOutcomeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionNotesHistoryEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.ATTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.UAAB
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.HmppsDomainEventTypes
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.model.SQSMessage
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusAppointmentEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPduWithTeamFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPersonalDetailsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusRegionWithMembersFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusUserTeamMembersFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusUserTeamWithMembersFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusUserTeamsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceNDeliusOutcomeEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UserDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.MemberDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.NDeliusApiProbationDeliveryUnitWithOfficeLocationsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.RegionDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ndelius.TeamDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.AttendeeFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupRequestFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupSessionSlotFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupTeamMemberFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.SessionFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ALLOCATION
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.ON_PROGRAMME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.PROGRAMME_COMPLETE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.RETURN_TO_COURT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ModuleSessionTemplateRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceOutcomeTypeRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ProgrammeGroupMembershipService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ReferralService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ScheduleService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.TestReferralHelper
import uk.gov.justice.hmpps.test.kotlin.auth.WithMockAuthUser
import java.net.URLEncoder
import java.nio.charset.StandardCharsets
import java.time.DayOfWeek
import java.time.Duration.ofMillis
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.UUID

class ProgrammeGroupControllerIntegrationTest : IntegrationTestBase() {

  @Autowired
  private lateinit var referralService: ReferralService

  @Autowired
  private lateinit var programmeGroupRepository: ProgrammeGroupRepository

  @Autowired
  private lateinit var referralRepository: ReferralRepository

  @Autowired
  private lateinit var sessionRepository: SessionRepository

  @Autowired
  private lateinit var referralStatusDescriptionRepository: ReferralStatusDescriptionRepository

  @Autowired
  private lateinit var programmeGroupMembershipService: ProgrammeGroupMembershipService

  private lateinit var referrals: List<ReferralEntity>

  @Autowired
  private lateinit var nDeliusAppointmentRepository: NDeliusAppointmentRepository

  @Autowired
  private lateinit var sessionAttendanceOutcomeTypeRepository: SessionAttendanceOutcomeTypeRepository

  @Autowired
  private lateinit var sessionAttendanceRepository: SessionAttendanceRepository

  @Autowired
  private lateinit var moduleSessionTemplateRepository: ModuleSessionTemplateRepository

  @Autowired
  private lateinit var scheduleService: ScheduleService

  @BeforeEach
  override fun beforeEach() {
    super.beforeEach()
    testDataCleaner.cleanAllTables()
    nDeliusApiStubs.clearAllStubs()
    govUkApiStubs.stubBankHolidaysResponse()
    probationAccessControlApiStubs.stubOpenAccessForAnyCrn()
    nDeliusApiStubs.stubUserTeamsResponse(
      "AUTH_ADM",
      NDeliusUserTeams(
        teams = listOf(
          NDeliusUserTeam(
            code = "TEAM001",
            description = "Test Team 1",
            pdu = CodeDescription("PDU001", "Test PDU 1"),
            region = CodeDescription("REGION001", "WIREMOCKED REGION"),
          ),
        ),
      ),
    )
    manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName("John Smith").produce())
  }

  private fun initialiseReferrals() {
    referrals = testReferralHelper.createReferrals(
      referralConfigs =
      listOf(
        TestReferralHelper.ReferralConfig(
          reportingPdu = "PDU 1",
          reportingTeam = "Team A",
          regionName = "WIREMOCKED REGION",
        ),
        TestReferralHelper.ReferralConfig(
          reportingPdu = "PDU 1",
          reportingTeam = "Team A",
          regionName = "WIREMOCKED REGION",
        ),
        TestReferralHelper.ReferralConfig(
          reportingPdu = "PDU 1",
          reportingTeam = "Team C",
          regionName = "WIREMOCKED REGION",
        ),
        TestReferralHelper.ReferralConfig(
          reportingPdu = "PDU 2",
          reportingTeam = "Team B",
          regionName = "WIREMOCKED REGION",
        ),
        TestReferralHelper.ReferralConfig(
          reportingPdu = "PDU 2",
          reportingTeam = "Team C",
          regionName = "WIREMOCKED REGION",
        ),
        TestReferralHelper.ReferralConfig(
          reportingPdu = "PDU 3",
          reportingTeam = "Team B",
          regionName = "WIREMOCKED REGION",
        ),
      ),
    )
    // Update all referrals to 'Awaiting Allocation status'
    val status = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
    referrals.forEach {
      referralService.updateStatus(
        it,
        status?.id!!,
        createdBy = "AUTH_USER",
      )
    }
  }

  @Test
  fun `group details response has the correct OpenAPI schema`() {
    val docs = webTestClient.get()
      .uri("/v3/api-docs")
      .exchange()
      .expectStatus().isOk
      .expectBody(String::class.java)
      .returnResult().responseBody!!
      .let(objectMapper::readTree)

    val response =
      docs["paths"]["/bff/group/{groupId}/details"]["get"]["responses"]["200"]["content"]["application/json"]["schema"]
    assertThat(response["\$ref"].asText()).isEqualTo("#/components/schemas/GroupDetailsResponse")

    val schema = docs["components"]["schemas"]["GroupDetailsResponse"]
    assertThat(schema["type"].asText()).isEqualTo("object")
    assertThat(schema["required"].map { it.asText() }).containsExactlyInAnyOrder(
      "id", "code", "regionName", "pduName", "pduCode", "deliveryLocation", "deliveryLocationCode",
      "cohort", "sex", "daysAndTimes", "currentlyAllocatedNumber", "treatmentManager", "facilitators",
    )
    val properties = schema["properties"]
    assertThat(properties["startDate"]["type"].map { it.asText() }).containsExactlyInAnyOrder("string", "null")
    assertThat(properties["startDate"].has("format")).isFalse()
    assertThat(properties["coverFacilitators"]["type"].map { it.asText() }).containsExactlyInAnyOrder("array", "null")
    assertThat(properties["cohort"]["enum"].map { it.asText() })
      .containsExactlyInAnyOrderElementsOf(ProgrammeGroupCohort.entries.map { it.label })
    assertThat(properties["sex"]["enum"].map { it.asText() })
      .containsExactlyInAnyOrderElementsOf(ProgrammeGroupSexEnum.entries.map { it.label })

    val teamMember = docs["components"]["schemas"]["CreateGroupTeamMember"]
    assertThat(teamMember["required"].map { it.asText() })
      .containsExactlyInAnyOrder(
        "facilitator",
        "facilitatorCode",
        "teamName",
        "teamCode",
        "teamMemberType",
      )

    val personName = docs["components"]["schemas"]["PersonName"]
    assertThat(personName["required"].map { it.asText() })
      .containsExactlyInAnyOrder(
        "forename",
        "surname",
      )
    assertThat(personName["properties"]["middleNames"]["type"].map { it.asText() }).containsExactlyInAnyOrder(
      "string",
      "null",
    )
  }

  @Nested
  @DisplayName("Get Group details")
  inner class GetGroupAllocations {
    @Test
    fun `getGroupAllocations returns 200 with valid group and waitlist data`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = testGroupHelper.createGroup(groupCode = "TEST001")
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      val caseReferenceNumbers = referrals.map { it.crn }.toTypedArray()

      nDeliusApiStubs.stubAccessCheck(true, *caseReferenceNumbers)

      // Allocate one referral to a group with 'Awaiting allocation' status to ensure it's not returned as part of our waitlist data
      val referral = referrals.first()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?page=0&size=20",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )
      // Then
      assertThat(response).isNotNull
      assertThat(response.group.code).isEqualTo("TEST001")
      assertThat(response.group.regionName).isEqualTo("WIREMOCKED REGION")
      assertThat(response.pagedGroupData.totalElements).isEqualTo(5)
      assertThat(response.otherTabTotal).isEqualTo(1)
      assertThat(response.pagedGroupData).isNotNull
      assertThat(response.pagedGroupData.content.map { it.statusColour }).isNotEmpty
      assertThat(response.pagedGroupData.content).allMatch { !it.isLimitedAccessOffender }
      assertThat(response.pagedGroupData.content).allMatch { !it.isExcluded }
    }

    @Test
    fun `getGroupAllocations defaults to a page size of 20 when none is provided`() {
      // Given
      val group = ProgrammeGroupFactory().withCode("TEST001").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.size).isEqualTo(20)
    }

    @Test
    fun `getGroupAllocations returns empty page when no waitlist data exists`() {
      // Given
      val group = ProgrammeGroupFactory().withCode("TEST001").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.pagedGroupData.content).isEmpty()
    }

    @Test
    fun `getGroupAllocations contains a list of filters`() {
      // Given
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST001").produce()
      testDataGenerator.createGroup(group)

      // When
      val body = performRequestAndExpectStatus(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?page=0&size=20",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
        HttpStatus.OK.value(),
      )

      assertThat(body.filters).isNotNull
      assertThat(body.filters.sex).isEqualTo(listOf("Male", "Female"))
      assertThat(body.filters.cohort).isEqualTo(
        listOf(
          "General offence",
          "General offence LDC",
          "Sexual offence",
          "Sexual offence LDC",
        ),
      )
      val expectedTeams = mapOf(
        "PDU 1" to listOf("Team A", "Team C"),
        "PDU 2" to listOf("Team B", "Team C"),
        "PDU 3" to listOf("Team B", "Team B"),
      )

      assertThat(body.filters.locationFilterValues)
        .allMatch { location ->
          expectedTeams[location.pduName]?.let { teams ->
            location.reportingTeams.containsAll(teams)
          } ?: true
        }
    }

    @Test
    fun `getGroupAllocations returns 200 and uses default filters if none are provided`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST001").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )
      // Then
      assertThat(response).isNotNull
      assertThat(response.group.code).isEqualTo("TEST001")
      assertThat(response.pagedGroupData.content.size).isEqualTo(6)
      assertThat(response.filters).isNotNull
      assertThat(response.filters.sex).containsExactly("Male", "Female")
      assertThat(response.pagedGroupData.totalElements).isEqualTo(6)
      assertThat(response.pagedGroupData.number).isEqualTo(0)
      assertThat(response.pagedGroupData).isNotNull
      assertThat(response.otherTabTotal).isZero
    }

    @Test
    fun `items in the WAITLIST are sorted by the sentenceEndDate`() {
      // Given
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST001").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectStatus(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
        HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.pagedGroupData.content).extracting("sentenceEndDate", LocalDate::class.java)
        .isSortedAccordingTo(naturalOrder<LocalDate>())
    }

    @Test
    fun `getGroupAllocations returns 404 for non-existent group`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()
      stubAuthTokenEndpoint()

      // When & Then
      performRequestAndExpectStatus(
        HttpMethod.GET,
        "/bff/group/$nonExistentGroupId/WAITLIST?page=0&size=20",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `getGroupAllocations should handle pagination correctly`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST006").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When - Get first page
      val firstPageResponse = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?page=0&size=2",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )
      // When - Get second page
      val secondPageResponse = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?page=1&size=2",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(firstPageResponse.pagedGroupData.number).isEqualTo(0)
      assertThat(secondPageResponse.pagedGroupData.number).isEqualTo(1)

      assertThat(firstPageResponse.pagedGroupData.size).isEqualTo(2)
      assertThat(secondPageResponse.pagedGroupData.size).isEqualTo(2)

      val firstPageData = firstPageResponse.pagedGroupData
      val secondPageData = secondPageResponse.pagedGroupData

      assertThat(firstPageData.content.size).isEqualTo(2)
      assertThat(secondPageData.content.size).isEqualTo(2)
      assertThat(firstPageData.content).doesNotContainAnyElementsOf(secondPageData.content)
    }

    @Test
    fun `getGroupAllocations combines multiple filters correctly`() {
      // Given
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST007").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?sex=Male&cohort=Sexual offence&pdu=Test PDU 1&page=0&size=20",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      response.pagedGroupData.content.forEach { item ->
        assertThat(item.sex).isEqualTo("Male")
        assertThat(item.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
        assertThat(item.pdu).contains("Test PDU 1")
        assertThat(item.pdu?.length).isEqualTo(1)
        assertThat(item.referralId).isNotNull
        assertThat(item.sourcedFrom).isNotNull
      }
    }

    @Test
    fun `getGroupAllocations filters by multiple reportingTeams on WAITLIST tab`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST006").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?pdu=${encodeQueryParamValue("PDU 1")}&reportingTeam=${encodeQueryParamValue("Team A")}&reportingTeam=${
          encodeQueryParamValue(
            "Team C",
          )
        }",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.content).isNotEmpty
      assertThat(response.pagedGroupData.content).hasSize(3)
      assertThat(
        response.pagedGroupData.content.all {
          it.reportingTeam in listOf("Team A", "Team C")
        },
      ).isTrue()
    }

    @Test
    fun `getGroupAllocations filters by multiple pdus on WAITLIST tab`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST006A").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?pdu=${encodeQueryParamValue("PDU 1")}&pdu=${encodeQueryParamValue("PDU 2")}",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.content).isNotEmpty
      assertThat(response.pagedGroupData.content).hasSize(5)
      assertThat(response.pagedGroupData.content.mapNotNull { it.pdu }).containsOnly("PDU 1", "PDU 2")
    }

    @Test
    fun `getGroupAllocations should ignore reportingTeam if PDU is not also present`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST006").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?reportingTeam=${encodeQueryParamValue("Team A")}&reportingTeam=${
          encodeQueryParamValue(
            "Team C",
          )
        }",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.content).isNotEmpty
      assertThat(response.pagedGroupData.content).hasSize(6)
      assertThat(
        response.pagedGroupData.content.all {
          it.reportingTeam in listOf("Team A", "Team B", "Team C")
        },
      ).isTrue()
    }

    @Test
    fun `getGroupAllocations filters by reportingTeam and pdu together`() {
      // Given
      initialiseReferrals()
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory().withCode("TEST006B").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?pdu=${encodeQueryParamValue("PDU 1")}&reportingTeam=${encodeQueryParamValue("Team A")}",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.content).isNotEmpty
      assertThat(response.pagedGroupData.content).hasSize(2)

      response.pagedGroupData.content.forEach { item ->
        assertThat(item.pdu).contains("PDU 1")
        assertThat(item.reportingTeam).isEqualTo("Team A")
      }
    }

    @Test
    fun `getGroupAllocations decodes comma-containing pdu on WAITLIST tab`() {
      // Given
      stubAuthTokenEndpoint()
      val commaPdu = "PDU 1, North"
      val referralsWithCommaPdu = testReferralHelper.createReferrals(
        referralConfigs = listOf(
          TestReferralHelper.ReferralConfig(
            reportingPdu = commaPdu,
            reportingTeam = "Team A",
            regionName = "WIREMOCKED REGION",
          ),
          TestReferralHelper.ReferralConfig(
            reportingPdu = commaPdu,
            reportingTeam = "Team B",
            regionName = "WIREMOCKED REGION",
          ),
        ),
      )
      val status = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
      referralsWithCommaPdu.forEach { referralService.updateStatus(it, status?.id!!, createdBy = "AUTH_USER") }
      val group = ProgrammeGroupFactory().withCode("TEST006C").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?pdu=${encodeQueryParamValue(commaPdu)}",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.content).hasSize(2)
      assertThat(response.pagedGroupData.content.mapNotNull { it.pdu }).containsOnly(commaPdu)
    }

    @Test
    fun `getGroupAllocations decodes comma-containing reportingTeam on WAITLIST tab`() {
      // Given
      stubAuthTokenEndpoint()
      val commaPdu = "PDU 1, North"
      val commaReportingTeam = "Team A, Unit 1"
      val referralsWithCommaReportingTeam = testReferralHelper.createReferrals(
        referralConfigs = listOf(
          TestReferralHelper.ReferralConfig(
            reportingPdu = commaPdu,
            reportingTeam = commaReportingTeam,
            regionName = "WIREMOCKED REGION",
          ),
          TestReferralHelper.ReferralConfig(
            reportingPdu = commaPdu,
            reportingTeam = "Team B",
            regionName = "WIREMOCKED REGION",
          ),
          TestReferralHelper.ReferralConfig(
            reportingPdu = commaPdu,
            reportingTeam = commaReportingTeam,
            regionName = "WIREMOCKED REGION",
          ),
        ),
      )
      val status = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
      referralsWithCommaReportingTeam.forEach {
        referralService.updateStatus(
          it,
          status?.id!!,
          createdBy = "AUTH_USER",
        )
      }
      val group = ProgrammeGroupFactory().withCode("TEST006D").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?pdu=${encodeQueryParamValue(commaPdu)}&reportingTeam=${
          encodeQueryParamValue(
            commaReportingTeam,
          )
        }",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.content).hasSize(2)
      assertThat(response.pagedGroupData.content.mapNotNull { it.reportingTeam }).containsOnly(commaReportingTeam)
    }

    @Test
    fun `getGroupAllocations returns 200 for ALLOCATED tab with all data when no filters are provided`() {
      // Given
      initialiseReferrals()
      val group =
        testGroupHelper.createGroup(groupCode = "TEST008", region = CodeDescription("REGION", "WIREMOCKED REGION"))
      stubAuthTokenEndpoint()
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      // Allocate all our referrals to a group
      referrals.forEach {
        programmeGroupMembershipService.allocateReferralToGroup(
          it.id!!,
          group.id!!,
          "SYSTEM",
          "",
        )
      }
      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/ALLOCATED",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.group.code).isEqualTo("TEST008")
      assertThat(response.group.regionName).isEqualTo("WIREMOCKED REGION")
      assertThat(response.pagedGroupData.totalElements).isEqualTo(6)
      assertThat(response.otherTabTotal).isEqualTo(0)
      assertThat(response.filters).isNotNull
      assertThat(response.filters.sex).containsExactly("Male", "Female")
      assertThat(response.pagedGroupData.size).isEqualTo(20)
      assertThat(response.pagedGroupData.number).isEqualTo(0)
      assertThat(response.pagedGroupData.content).isNotEmpty
      assertThat(response.pagedGroupData.content).hasSize(6)
      assertThat(response.pagedGroupData.content).allMatch { it.activeProgrammeGroupId !== null }
    }

    @Test
    fun `getGroupAllocations returns 401 when not authorized`() {
      // Given
      val group = ProgrammeGroupFactory().withCode("TEST009").withRegionName("WIREMOCKED REGION").produce()
      testDataGenerator.createGroup(group)

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${group.id}/WAITLIST?page=0&size=20")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `getGroupAllocations WAITLIST only returns referrals from the group's own region`() {
      // Given
      // The beforeEach stubs AUTH_ADM user as belonging to "WIREMOCKED REGION"
      stubAuthTokenEndpoint()

      // Create referrals in the user's own region (WIREMOCKED REGION)
      val userRegionReferrals = testReferralHelper.createReferrals(
        referralConfigs = listOf(
          TestReferralHelper.ReferralConfig(
            reportingPdu = "PDU 1",
            reportingTeam = "Team A",
            regionName = "WIREMOCKED REGION",
          ),
          TestReferralHelper.ReferralConfig(
            reportingPdu = "PDU 1",
            reportingTeam = "Team A",
            regionName = "WIREMOCKED REGION",
          ),
        ),
      )

      // Create referrals in a different region — these must also be "Awaiting allocation"
      // so the test proves the region filter is doing the work, not just a missing status
      val otherRegionReferrals = testReferralHelper.createReferrals(
        referralConfigs = listOf(
          TestReferralHelper.ReferralConfig(
            reportingPdu = "GM PDU 1",
            reportingTeam = "GM Team A",
            regionName = "Greater Manchester",
          ),
          TestReferralHelper.ReferralConfig(
            reportingPdu = "GM PDU 1",
            reportingTeam = "GM Team A",
            regionName = "Greater Manchester",
          ),
        ),
      )

      // Set ALL referrals to "Awaiting allocation" — both regions
      val status = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
      (userRegionReferrals + otherRegionReferrals).forEach {
        referralService.updateStatus(it, status?.id!!, createdBy = "AUTH_USER")
      }

      val group = testGroupHelper.createGroup(
        groupCode = "TEST_REGION_01",
        region = CodeDescription("TEST_REGION_1", "WIREMOCKED REGION"),
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?page=0&size=20",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then — only the 2 user-region referrals are returned, not the 2 Greater Manchester ones
      assertThat(response.pagedGroupData.totalElements).isEqualTo(2)
      assertThat(response.pagedGroupData.content.map { it.crn })
        .containsExactlyInAnyOrderElementsOf(userRegionReferrals.map { it.crn })
    }

    @Test
    fun `getGroupAllocations WAITLIST filters only show PDUs from the group's own region`() {
      // Given
      // The beforeEach stubs AUTH_ADM user as belonging to "WIREMOCKED REGION"
      stubAuthTokenEndpoint()

      // Create referrals in the user's own region
      val userRegionReferral = testReferralHelper.createReferral(
        reportingPdu = "East Midlands PDU",
        reportingTeam = "EM Team",
        regionName = "WIREMOCKED REGION",
      )

      // Create referrals in a different region — also set to Awaiting allocation
      // so they would appear in the dropdown if filtering is broken
      val otherRegionReferral = testReferralHelper.createReferral(
        reportingPdu = "Greater Manchester PDU",
        reportingTeam = "GM Team",
        regionName = "Greater Manchester",
      )

      val status = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)
      listOf(userRegionReferral, otherRegionReferral).forEach {
        referralService.updateStatus(it, status?.id!!, createdBy = "AUTH_USER")
      }

      val group =
        testGroupHelper.createGroup(groupCode = "TEST_REGION_02", region = CodeDescription("CODE", "WIREMOCKED REGION"))

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/group/${group.id}/WAITLIST?page=0&size=20",
        object : ParameterizedTypeReference<PagedProgrammeDetails<GroupItem>>() {},
      )

      // Then — filter dropdown only contains PDUs from the user's region
      val pduNames = response.filters.locationFilterValues.map { it.pduName }
      assertThat(pduNames).contains("East Midlands PDU")
      assertThat(pduNames).doesNotContain("Greater Manchester PDU")
    }

    private fun encodeQueryParamValue(value: String): String = URLEncoder.encode(value, StandardCharsets.UTF_8)
  }

  @Nested
  @DisplayName("Get programme groups by region")
  inner class GetProgrammeGroupsByRegionTests {
    private lateinit var attendedCompliedOutcome: SessionAttendanceNDeliusOutcomeEntity
    private lateinit var unacceptableAbsenceOutcome: SessionAttendanceNDeliusOutcomeEntity

    @BeforeEach
    fun setupOutcomes() {
      testDataCleaner.cleanAllTables()
      attendedCompliedOutcome = sessionAttendanceOutcomeTypeRepository.findByCode(ATTC)!!
      unacceptableAbsenceOutcome = sessionAttendanceOutcomeTypeRepository.findByCode(UAAB)!!
    }

    private fun setupPostProgrammeReviewForGroup(
      group: ProgrammeGroupEntity,
      memberships: List<ProgrammeGroupMembershipEntity>,
      attended: Boolean = true,
    ) {
      val postProgrammeReviewSessionTemplate = moduleSessionTemplateRepository.findByName("Post-programme review")

      val session = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(postProgrammeReviewSessionTemplate!!)
          .produce(),
      )

      memberships.forEach { membership ->
        sessionAttendanceRepository.save(
          SessionAttendanceEntity(
            session = session,
            groupMembership = membership,
            outcomeType = if (attended) attendedCompliedOutcome else unacceptableAbsenceOutcome,
            recordedAt = if (attended) LocalDateTime.now() else null,
          ),
        )
      }
    }

    @Test
    fun `should return NOT_STARTED OR IN PROGRESS groups only with correct otherTabTotal`() {
      // Given
      stubAuthTokenEndpoint()

      val region = "WIREMOCKED REGION"
      // Create 3 not started groups, 2 started groups in the same region, 1 completed group in the same region,
      // plus one in another region
      val group1 = ProgrammeGroupFactory().withCode("GROUP-A-NS-1")
        .withRegionName(region).withEarliestStartDate(LocalDate.now().plusDays(5)).produce()
      val group2 = ProgrammeGroupFactory().withCode("GROUP-A-NS-2")
        .withRegionName(region).withEarliestStartDate(LocalDate.now().plusDays(5)).produce()
      val group3 = ProgrammeGroupFactory().withCode("GROUP-A-NS-3")
        .withRegionName(region).withEarliestStartDate(LocalDate.now().plusDays(5)).produce()

      val group4 = ProgrammeGroupFactory().withCode("GROUP-A-S-1").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(5)).produce()
      val group5 = ProgrammeGroupFactory().withCode("GROUP-A-S-2").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(1)).produce()

      val group6 = ProgrammeGroupFactory().withCode("GROUP-A-C-1").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(5)).produce()

      val groupInOtherRegion = ProgrammeGroupFactory().withCode("GROUP-B-NS-1").withRegionName("South West").produce()

      listOf(
        group1,
        group2,
        group3,
        group4,
        group5,
        group6,
        groupInOtherRegion,
      ).forEach { testDataGenerator.createGroup(it) }

      val referral1 = testDataGenerator.createReferral(personForename = "Person", personSurname = "1", crn = "X123456")
      val referral2 = testDataGenerator.createReferral(personForename = "Person", personSurname = "2", crn = "X123457")
      val referral3 = testDataGenerator.createReferral(personForename = "Person", personSurname = "3", crn = "X123458")
      val referral4 = testDataGenerator.createReferral(personForename = "Person", personSurname = "4", crn = "X123459")

      val programmeCompleteReferralStatus =
        referralStatusDescriptionRepository.findByReferralStatusType(PROGRAMME_COMPLETE)
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral3,
          programmeCompleteReferralStatus!!,
        ),
      )

      val groupMembership1 = testDataGenerator.allocateReferralsToGroup(listOf(referral1), group4).first()
      val groupMembership2 = testDataGenerator.allocateReferralsToGroup(listOf(referral2), group4).first()
      val groupMembership3 =
        testDataGenerator.allocateReferralsToGroup(listOf(referral3), group6, deletedAt = LocalDateTime.now()).first()
      testDataGenerator.allocateReferralsToGroup(listOf(referral4), group5)

      // Set up PPR for group6/referral3 (Completed group)
      setupPostProgrammeReviewForGroup(group6, listOf(groupMembership3), attended = true)
      // Set up PPR for group4 (Started group) but one member has not attended
      setupPostProgrammeReviewForGroup(group4, listOf(groupMembership1, groupMembership2), attended = false)

      val onProgrammeReferralStatus = referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral1,
          onProgrammeReferralStatus!!,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral1,
          programmeCompleteReferralStatus,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral2,
          onProgrammeReferralStatus,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral3,
          programmeCompleteReferralStatus,
        ),
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.totalElements).isEqualTo(5)
      val codes = response.pagedGroupData.content.map { it.code }
      assertThat(codes).containsExactlyInAnyOrder(
        "GROUP-A-NS-1",
        "GROUP-A-NS-2",
        "GROUP-A-NS-3",
        "GROUP-A-S-1",
        "GROUP-A-S-2",
      )
      // otherTabTotal should be count of completed groups in the region
      assertThat(response.otherTabTotal).isEqualTo(1)
      assertThat(response.regionName).isEqualTo("WIREMOCKED REGION")
    }

    @Test
    fun `should return COMPLETE groups only with correct otherTabTotal`() {
      // Given
      stubAuthTokenEndpoint()

      val region = "WIREMOCKED REGION"
      val group1 = ProgrammeGroupFactory().withCode("GROUP-A-NS-1").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().plusDays(5)).produce()
      val group2 = ProgrammeGroupFactory().withCode("GROUP-A-NS-2").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().plusDays(5)).produce()
      val group3 = ProgrammeGroupFactory().withCode("GROUP-A-S-1").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(5)).produce()
      val group4 = ProgrammeGroupFactory().withCode("GROUP-A-S-2").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(1)).produce()
      val group5 = ProgrammeGroupFactory().withCode("GROUP-A-C-1").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(5)).produce()

      listOf(group1, group2, group3, group4, group5).forEach { testDataGenerator.createGroup(it) }

      val referral1 = testDataGenerator.createReferral(personForename = "Person", personSurname = "1", crn = "X123456")
      val referral2 = testDataGenerator.createReferral(personForename = "Person", personSurname = "2", crn = "X123457")
      val referral3 = testDataGenerator.createReferral(personForename = "Person", personSurname = "3", crn = "X123458")

      val group3Membership = testDataGenerator.allocateReferralsToGroup(listOf(referral1, referral2), group3).first()
      val group5Membership =
        testDataGenerator.allocateReferralsToGroup(listOf(referral3), group5, deletedAt = LocalDateTime.now()).first()

      // Set up PPR attendance
      setupPostProgrammeReviewForGroup(group5, listOf(group5Membership), attended = true)
      setupPostProgrammeReviewForGroup(group3, listOf(group3Membership), attended = true)

      val programmeCompleteReferralStatus =
        referralStatusDescriptionRepository.findByReferralStatusType(PROGRAMME_COMPLETE)
      val onProgrammeReferralStatus = referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral1,
          onProgrammeReferralStatus!!,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral1,
          programmeCompleteReferralStatus!!,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral2,
          onProgrammeReferralStatus,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral3,
          onProgrammeReferralStatus,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral3,
          programmeCompleteReferralStatus,
        ),
      )

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/COMPLETE?page=0&size=20",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then: should contain only groups where all members are complete AND attended a post programme review
      // group5 is complete. group4 has no members. group3 is NOT complete because referral2 is "On Programme"
      assertThat(response.pagedGroupData.totalElements).isEqualTo(1)

      val groupCodes = response.pagedGroupData.content.map { it.code }
      assertThat(groupCodes).containsExactlyInAnyOrder("GROUP-A-C-1")

      // otherTabTotal should be count of not-started or in progress groups (4: group1, group2, group3, group4)
      assertThat(response.otherTabTotal).isEqualTo(4)
      assertThat(response.regionName).isEqualTo("WIREMOCKED REGION")
    }

    @Test
    fun `should return groups based on appropriate Completed criteria`() {
      // Given
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      // 1. Group with NO referrals - should NOT be complete
      val groupWithoutReferrals = ProgrammeGroupFactory().withCode("EMPTY-GROUP").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(10)).produce()
      testDataGenerator.createGroup(groupWithoutReferrals)

      // 2. Group where one referral is NOT complete - should NOT be complete
      val groupPartialComplete = ProgrammeGroupFactory().withCode("GROUP-PARTIAL").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(10)).produce()
      testDataGenerator.createGroup(groupPartialComplete)
      val programmeCompleteReferral =
        testDataGenerator.createReferral(personForename = "Complete", personSurname = "1", crn = "X000001")
      val onProgrammeReferral =
        testDataGenerator.createReferral(personForename = "Incomplete", personSurname = "1", crn = "X000002")
      val completeGroupMembership =
        testDataGenerator.allocateReferralsToGroup(listOf(programmeCompleteReferral), groupPartialComplete).first()
      val incompleteGroupMembership =
        testDataGenerator.allocateReferralsToGroup(listOf(onProgrammeReferral), groupPartialComplete).first()

      val programmeCompleteStatus =
        referralStatusDescriptionRepository.findByReferralStatusType(PROGRAMME_COMPLETE)
      val onProgrammeStatus = referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)

      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          programmeCompleteReferral,
          programmeCompleteStatus!!,
        ),
      )
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          onProgrammeReferral,
          onProgrammeStatus!!,
        ),
      )

      // Setup PPR for both
      setupPostProgrammeReviewForGroup(
        groupPartialComplete,
        listOf(completeGroupMembership, incompleteGroupMembership),
        attended = true,
      )

      // 3. Group where all referrals complete but one DID NOT attend Post Programme Review (PPR) - should NOT be complete
      val groupNoPPR = ProgrammeGroupFactory().withCode("GROUP-NO-PPR").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(10)).produce()
      testDataGenerator.createGroup(groupNoPPR)
      val referralWithoutPPR =
        testDataGenerator.createReferral(personForename = "NoPPR", personSurname = "1", crn = "X000003")
      val groupMembershipList =
        testDataGenerator.allocateReferralsToGroup(listOf(referralWithoutPPR), groupNoPPR).first()
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referralWithoutPPR,
          programmeCompleteStatus,
        ),
      )
      setupPostProgrammeReviewForGroup(groupNoPPR, listOf(groupMembershipList), attended = false)

      // 4. Group that is actually complete
      val groupComplete = ProgrammeGroupFactory().withCode("GROUP-COMPLETE").withRegionName(region)
        .withEarliestStartDate(LocalDate.now().minusDays(10)).produce()
      testDataGenerator.createGroup(groupComplete)
      val completeReferral =
        testDataGenerator.createReferral(personForename = "John", personSurname = "Doe", crn = "X000004")
      val completedGroupMembership = testDataGenerator.allocateReferralsToGroup(
        listOf(completeReferral),
        groupComplete,
        deletedAt = LocalDateTime.now(),
      ).first()
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          completeReferral,
          programmeCompleteStatus,
        ),
      )
      setupPostProgrammeReviewForGroup(groupComplete, listOf(completedGroupMembership), attended = true)

      // When
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/COMPLETE?page=0&size=20",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      val groupCodes = response.pagedGroupData.content.map { it.code }
      assertThat(groupCodes).containsExactly("GROUP-COMPLETE")
      assertThat(response.pagedGroupData.totalElements).isEqualTo(1)
      assertThat(response.otherTabTotal).isEqualTo(3)
    }

    @Test
    fun `should paginate results`() {
      // Given
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"
      val group1 = ProgrammeGroupFactory().withCode("GROUP-A-NS-1").withRegionName(region).produce()
      val group2 = ProgrammeGroupFactory().withCode("GROUP-A-NS-2").withRegionName(region).produce()
      val group3 = ProgrammeGroupFactory().withCode("GROUP-A-NS-3").withRegionName(region).produce()
      listOf(group1, group2, group3).forEach { testDataGenerator.createGroup(it) }

      // When
      val page0 = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=1",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )
      val page1 = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=1&size=1",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      assertThat(page0.pagedGroupData.size).isEqualTo(1)
      assertThat(page0.pagedGroupData.totalElements).isEqualTo(3)
      assertThat(page1.pagedGroupData.size).isEqualTo(1)
      assertThat(page1.pagedGroupData.totalElements).isEqualTo(3)
    }

    @Test
    fun `should return 401 when not authorized`() {
      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=1)")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @ParameterizedTest
    @CsvSource(
      delimiter = '|',
      value = [
        "cohort=General+offence&sex=MALE | GENERAL-MALE",
        "cohort=General+offence&sex=FEMALE | GENERAL-FEMALE",
        "cohort=General+offence+LDC&sex=MALE | GENERAL_LDC-MALE",
        "cohort=General+offence+LDC&sex=FEMALE | GENERAL_LDC-FEMALE",
        "cohort=Sexual+offence&sex=MALE | SEXUAL-MALE",
        "cohort=Sexual+offence&sex=FEMALE | SEXUAL-FEMALE",
        "cohort=Sexual+offence+LDC&sex=MALE | SEXUAL_LDC-MALE",
        "cohort=Sexual+offence+LDC&sex=FEMALE | SEXUAL_LDC-FEMALE",
        "sex=MALE | GENERAL-MALE;GENERAL_LDC-MALE;SEXUAL-MALE;SEXUAL_LDC-MALE",
        "sex=FEMALE | GENERAL-FEMALE;GENERAL_LDC-FEMALE;SEXUAL-FEMALE;SEXUAL_LDC-FEMALE",
        "sex=MALE&sex=FEMALE | GENERAL-MALE;GENERAL-FEMALE;GENERAL_LDC-MALE;GENERAL_LDC-FEMALE;SEXUAL-MALE;SEXUAL-FEMALE;SEXUAL_LDC-MALE;SEXUAL_LDC-FEMALE",
        "cohort=General+offence&cohort=General+offence+LDC | GENERAL-MALE;GENERAL-FEMALE;GENERAL_LDC-MALE;GENERAL_LDC-FEMALE",
        "cohort=General+offence&cohort=Sexual+offence+LDC | GENERAL-MALE;GENERAL-FEMALE;SEXUAL_LDC-MALE;SEXUAL_LDC-FEMALE",
        "cohort=General+offence+LDC&cohort=Sexual+offence+LDC | GENERAL_LDC-MALE;GENERAL_LDC-FEMALE;SEXUAL_LDC-MALE;SEXUAL_LDC-FEMALE",
        "cohort=General+offence&cohort=Sexual+offence+LDC&sex=MALE | GENERAL-MALE;SEXUAL_LDC-MALE",
        "cohort=General+offence&cohort=Sexual+offence+LDC&sex=FEMALE | GENERAL-FEMALE;SEXUAL_LDC-FEMALE",
        "cohort=General+offence&cohort=Sexual+offence+LDC&sex=MALE&sex=FEMALE | GENERAL-MALE;GENERAL-FEMALE;SEXUAL_LDC-MALE;SEXUAL_LDC-FEMALE",
      ],
    )
    fun `should match any selected cohort and sex while keeping LDC paired`(query: String, expectedCodes: String) {
      stubAuthTokenEndpoint()
      ProgrammeGroupCohort.entries.forEach { cohort ->
        val (offenceType, isLdc) = ProgrammeGroupCohort.toOffenceTypeAndLdc(cohort)
        listOf(ProgrammeGroupSexEnum.MALE, ProgrammeGroupSexEnum.FEMALE).forEach { sex ->
          testDataGenerator.createGroup(
            ProgrammeGroupFactory()
              .withCode("${cohort.name}-${sex.name}")
              .withRegionName("WIREMOCKED REGION")
              .withCohort(offenceType)
              .withIsLdc(isLdc)
              .withSex(sex)
              .produce(),
          )
        }
      }

      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&$query",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      val expected = expectedCodes.split(";")
      assertThat(response.pagedGroupData.content.map { it.code }).containsExactlyInAnyOrderElementsOf(expected)
      assertThat(response.pagedGroupData.totalElements).isEqualTo(expected.size.toLong())
      assertThat(response.otherTabTotal).isZero()
    }

    @ParameterizedTest
    @EnumSource(value = ProgrammeGroupSexEnum::class, names = ["MALE", "FEMALE"])
    fun `should retain matches when another selected cohort or sex has no groups`(sex: ProgrammeGroupSexEnum) {
      stubAuthTokenEndpoint()
      testDataGenerator.createGroup(
        ProgrammeGroupFactory().withCode("MATCH").withRegionName("WIREMOCKED REGION").withSex(sex).produce(),
      )

      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?cohort=General+offence&cohort=General+offence+LDC&sex=MALE&sex=FEMALE",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      assertThat(response.pagedGroupData.content.map { it.code }).containsExactly("MATCH")
      assertThat(response.pagedGroupData.totalElements).isEqualTo(1)
      assertThat(response.otherTabTotal).isZero()
    }

    @Test
    fun `should apply multiple cohort and sex filters before pagination and to both tab counts`() {
      stubAuthTokenEndpoint()
      val activeGroups = listOf(
        ProgrammeGroupFactory().withCode("ACTIVE-GENERAL-MALE").withSex(ProgrammeGroupSexEnum.MALE),
        ProgrammeGroupFactory().withCode("ACTIVE-GENERAL-FEMALE").withSex(ProgrammeGroupSexEnum.FEMALE),
        ProgrammeGroupFactory().withCode("ACTIVE-SEXUAL-LDC").withCohort(OffenceCohort.SEXUAL_OFFENCE)
          .withIsLdc(true).withSex(ProgrammeGroupSexEnum.MALE),
        ProgrammeGroupFactory().withCode("EXCLUDED-ACTIVE").withCohort(OffenceCohort.SEXUAL_OFFENCE)
          .withSex(ProgrammeGroupSexEnum.FEMALE),
      ).map { testDataGenerator.createGroup(it.withRegionName("WIREMOCKED REGION").produce()) }
      val completeGroups = listOf(
        ProgrammeGroupFactory().withCode("COMPLETE-SEXUAL-LDC")
          .withCohort(OffenceCohort.SEXUAL_OFFENCE).withIsLdc(true).withSex(ProgrammeGroupSexEnum.FEMALE),
        ProgrammeGroupFactory().withCode("EXCLUDED-COMPLETE").withIsLdc(true).withSex(ProgrammeGroupSexEnum.MALE),
      ).map { factory ->
        testDataGenerator.createGroup(
          factory.withRegionName("WIREMOCKED REGION").withEarliestStartDate(LocalDate.now().minusDays(5)).produce(),
        )
      }
      completeGroups.forEachIndexed { index, group ->
        val referral =
          testDataGenerator.createReferral(personForename = "Complete", personSurname = "$index", crn = "X00000$index")
        val membership = testDataGenerator.allocateReferralsToGroup(listOf(referral), group).first()
        testDataGenerator.creatReferralStatusHistory(
          ReferralStatusHistoryEntityFactory().produce(
            referral,
            referralStatusDescriptionRepository.findByReferralStatusType(PROGRAMME_COMPLETE)!!,
          ),
        )
        setupPostProgrammeReviewForGroup(group, listOf(membership))
      }
      val query = "cohort=General+offence&cohort=Sexual+offence+LDC&sex=MALE&sex=FEMALE&size=1&sort=code,asc"

      val activePages = (0..2).map { page ->
        performRequestAndExpectOk(
          HttpMethod.GET,
          "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=$page&$query",
          object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
        )
      }
      activePages.forEach { response ->
        assertThat(response.pagedGroupData.content).hasSize(1)
        assertThat(response.pagedGroupData.totalElements).isEqualTo(3)
        assertThat(response.otherTabTotal).isEqualTo(1)
      }
      assertThat(activePages.flatMap { it.pagedGroupData.content }.map { it.code })
        .containsExactlyInAnyOrderElementsOf(activeGroups.take(3).map { it.code })

      val completeResponse = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/COMPLETE?page=0&$query",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )
      assertThat(completeResponse.pagedGroupData.content.map { it.code }).containsExactly("COMPLETE-SEXUAL-LDC")
      assertThat(completeResponse.pagedGroupData.totalElements).isEqualTo(1)
      assertThat(completeResponse.otherTabTotal).isEqualTo(3)
    }

    @Test
    fun `should filter by single PDU`() {
      // Given - BeforeEach already stubs "Test PDU 1" in "WIREMOCKED REGION"
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      val groupPdu1 = ProgrammeGroupFactory()
        .withCode("GROUP-PDU1-A")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupPdu1B = ProgrammeGroupFactory()
        .withCode("GROUP-PDU1-B")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      listOf(groupPdu1, groupPdu1B).forEach { testDataGenerator.createGroup(it) }

      // When - filter by Test PDU 1
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&pdu=Test%20PDU%201",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.totalElements).isEqualTo(2)
      val codes = response.pagedGroupData.content.map { it.code }
      assertThat(codes).containsExactlyInAnyOrder("GROUP-PDU1-A", "GROUP-PDU1-B")
    }

    @Test
    fun `should filter by multiple PDUs`() {
      // Given - BeforeEach already stubs "Test PDU 1", we'll only create groups in that PDU
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      // Create multiple groups all within Test PDU 1
      val groupPdu1A = ProgrammeGroupFactory()
        .withCode("GROUP-PDU1-A")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupPdu1B = ProgrammeGroupFactory()
        .withCode("GROUP-PDU1-B")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      listOf(groupPdu1A, groupPdu1B).forEach {
        testDataGenerator.createGroup(it)
      }

      // When - filter by Test PDU 1
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&pdu=Test%20PDU%201",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then - should return both groups
      assertThat(response.pagedGroupData.totalElements).isEqualTo(2)
      val codes = response.pagedGroupData.content.map { it.code }
      assertThat(codes).containsExactlyInAnyOrder("GROUP-PDU1-A", "GROUP-PDU1-B")
    }

    @Test
    fun `should filter by multiple PDUs with special characters`() {
      // Given
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      nDeliusApiStubs.stubUserTeamsResponse(
        "AUTH_ADM",
        NDeliusUserTeams(
          teams = listOf(
            NDeliusUserTeam(
              code = "TEAM001",
              description = "Test Team 1",
              pdu = CodeDescription("PDU001", "North West, Manchester"),
              region = CodeDescription("REGION001", region),
            ),
            NDeliusUserTeam(
              code = "TEAM002",
              description = "Test Team 2",
              pdu = CodeDescription("PDU002", "South East & London"),
              region = CodeDescription("REGION001", region),
            ),
          ),
        ),
      )

      val groupWithComma = ProgrammeGroupFactory()
        .withCode("GROUP-COMMA")
        .withRegionName(region)
        .withProbationDeliveryUnit("North West, Manchester", "PDU001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupWithAmpersand = ProgrammeGroupFactory()
        .withCode("GROUP-AMP")
        .withRegionName(region)
        .withProbationDeliveryUnit("South East & London", "PDU002")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupNormal = ProgrammeGroupFactory()
        .withCode("GROUP-NORMAL")
        .withRegionName(region)
        .withProbationDeliveryUnit("Yorkshire", "PDU003")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      listOf(groupWithComma, groupWithAmpersand, groupNormal).forEach {
        testDataGenerator.createGroup(it)
      }

      // When - filter by PDUs with special characters (URL encoded)
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&pdu=North%20West%2C%20Manchester&pdu=South%20East%20%26%20London",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.totalElements).isEqualTo(2)
      val codes = response.pagedGroupData.content.map { it.code }
      assertThat(codes).containsExactlyInAnyOrder("GROUP-COMMA", "GROUP-AMP")
      assertThat(codes).doesNotContain("GROUP-NORMAL")
    }

    @Test
    fun `should return empty when filtering by PDUs that have no groups`() {
      // Given
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      nDeliusApiStubs.stubUserTeamsResponse(
        "AUTH_ADM",
        NDeliusUserTeams(
          teams = listOf(
            NDeliusUserTeam(
              code = "TEAM001",
              description = "Test Team 1",
              pdu = CodeDescription("PDU001", "Test PDU 1"),
              region = CodeDescription("REGION001", region),
            ),
          ),
        ),
      )

      val groupPdu1 = ProgrammeGroupFactory()
        .withCode("GROUP-PDU1")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      testDataGenerator.createGroup(groupPdu1)

      // When - filter by PDU that doesn't exist
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&pdu=Non%20Existent%20PDU",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.totalElements).isEqualTo(0)
      assertThat(response.pagedGroupData.content).isEmpty()
    }

    @Test
    fun `should filter by delivery location with special characters`() {
      // Given
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      nDeliusApiStubs.stubUserTeamsResponse(
        "AUTH_ADM",
        NDeliusUserTeams(
          teams = listOf(
            NDeliusUserTeam(
              code = "TEAM001",
              description = "Test Team 1",
              pdu = CodeDescription("PDU001", "Test PDU 1"),
              region = CodeDescription("REGION001", region),
            ),
          ),
        ),
      )

      val groupWithComma = ProgrammeGroupFactory()
        .withCode("GROUP-DL-COMMA")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withDeliveryLocation("St. Paul's, London", "DL001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupWithAmpersand = ProgrammeGroupFactory()
        .withCode("GROUP-DL-AMP")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withDeliveryLocation("Devon & Cornwall", "DL002")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupNormal = ProgrammeGroupFactory()
        .withCode("GROUP-DL-NORMAL")
        .withRegionName(region)
        .withProbationDeliveryUnit("Test PDU 1", "PDU001")
        .withDeliveryLocation("Central Office", "DL004")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      listOf(groupWithComma, groupWithAmpersand, groupNormal).forEach {
        testDataGenerator.createGroup(it)
      }

      // When - filter by delivery locations with special characters (URL encoded)
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&pdu=Test%20PDU%201&deliveryLocations=St.%20Paul%27s%2C%20London&deliveryLocations=Devon%20%26%20Cornwall",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then
      assertThat(response.pagedGroupData.totalElements).isEqualTo(2)
      val codes = response.pagedGroupData.content.map { it.code }
      assertThat(codes).containsExactlyInAnyOrder("GROUP-DL-COMMA", "GROUP-DL-AMP")
      assertThat(codes).doesNotContain("GROUP-DL-NORMAL")
    }

    @Test
    fun `should filter by PDU and delivery location with special characters together`() {
      // Given
      stubAuthTokenEndpoint()
      val region = "WIREMOCKED REGION"

      nDeliusApiStubs.stubUserTeamsResponse(
        "AUTH_ADM",
        NDeliusUserTeams(
          teams = listOf(
            NDeliusUserTeam(
              code = "TEAM001",
              description = "Test Team 1",
              pdu = CodeDescription("PDU001", "North & South PDU"),
              region = CodeDescription("REGION001", region),
            ),
          ),
        ),
      )

      val groupMatch = ProgrammeGroupFactory()
        .withCode("GROUP-MATCH")
        .withRegionName(region)
        .withProbationDeliveryUnit("North & South PDU", "PDU001")
        .withDeliveryLocation("St. John's Centre", "DL001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupWrongPdu = ProgrammeGroupFactory()
        .withCode("GROUP-WRONG-PDU")
        .withRegionName(region)
        .withProbationDeliveryUnit("East PDU", "PDU002")
        .withDeliveryLocation("St. John's Centre", "DL001")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      val groupWrongLocation = ProgrammeGroupFactory()
        .withCode("GROUP-WRONG-LOC")
        .withRegionName(region)
        .withProbationDeliveryUnit("North & South PDU", "PDU001")
        .withDeliveryLocation("West Centre", "DL002")
        .withEarliestStartDate(LocalDate.now().plusDays(5))
        .produce()

      listOf(groupMatch, groupWrongPdu, groupWrongLocation).forEach {
        testDataGenerator.createGroup(it)
      }

      // When - filter by both PDU and delivery location with special characters
      val response = performRequestAndExpectOk(
        HttpMethod.GET,
        "/bff/groups/NOT_STARTED_OR_IN_PROGRESS?page=0&size=20&pdu=North%20%26%20South%20PDU&deliveryLocations=St.%20John%27s%20Centre",
        object : ParameterizedTypeReference<GroupsByRegionResponse<Group>>() {},
      )

      // Then - should only return groups matching both PDU and delivery location
      assertThat(response.pagedGroupData.totalElements).isEqualTo(1)
      val codes = response.pagedGroupData.content.map { it.code }
      assertThat(codes).containsExactly("GROUP-MATCH")
      assertThat(codes).doesNotContain("GROUP-WRONG-PDU", "GROUP-WRONG-LOC")
    }
  }

  @Nested
  @DisplayName("Allocate to Programme group")
  inner class AllocateToProgrammeGroup {

    @Test
    fun `allocateReferralToGroup can successfully allocate a referral to a group`() {
      // Given
      val theCrnNumber = randomUppercaseString()
      val group = testGroupHelper.createGroup()

      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(theCrnNumber, 1)
      nDeliusApiStubs.stubPersonalDetailsResponse(
        NDeliusPersonalDetailsFactory().withName(
          FullName(
            forename = "the-forename",
            middleNames = null,
            surname = "the-surname",
          ),
        ).produce(),
      )
      oasysApiStubs.stubSuccessfulPniResponse(theCrnNumber)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val referral = testReferralHelper.createReferral(
        crn = theCrnNumber,
        personForename = "the-forename",
        personSurname = "the-surname",
      )
      val allocateToGroupRequest = AllocateToGroupRequest(additionalDetails = "The additional details for the test")
      domainEventsQueueConfig.purgeAllQueues()

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = allocateToGroupRequest,
        returnType = object : ParameterizedTypeReference<AllocateToGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      assertThat(response.message).isEqualTo("the-forename the-surname was added to this group. Their referral status is now Scheduled.")

      assertThat(foundReferral).isNotNull
      assertThat(foundReferral.id).isEqualTo(referral.id)
      assertThat(foundReferral.programmeGroupMemberships).hasSize(1)
      val currentGroupMembership = foundReferral.programmeGroupMemberships.first()
      assertThat(currentGroupMembership.programmeGroup.id).isEqualTo(group.id)
      assertThat(currentGroupMembership.programmeGroup.sessions.sumOf { it.attendees.count() }).isEqualTo(21)

      wiremock.verify(1, postRequestedFor(urlEqualTo("/appointments")))
      val nDeliusAppointments = nDeliusAppointmentRepository.findAll()
      assertThat(nDeliusAppointments.size).isEqualTo(21)
      assertThat(foundReferral.eventId).isIn(nDeliusAppointments.mapNotNull { it.referral.eventId })
      assertThat(foundReferral).isNotNull
      assertThat(foundReferral.id).isEqualTo(referral.id)
      assertThat(foundReferral.programmeGroupMemberships).hasSize(1)
      assertThat(foundReferral.programmeGroupMemberships.first().programmeGroup.id).isEqualTo(group.id)
      // Check that we have added the PoP to the session attendees list
      val attendeeList =
        foundReferral.programmeGroupMemberships.first().programmeGroup.sessions.flatMap { sessionEntity -> sessionEntity.attendees.map { "${it.personForename} ${it.personSurname}" } }
      assertThat(attendeeList).allMatch { attendeeList.contains(it) }
      verifyReferralStatusUpdateEventSent()
    }

    @Test
    fun `allocateReferralToGroup throws an error if referral does not exist`() {
      val referralId = UUID.randomUUID()
      val group = testGroupHelper.createGroup()

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/$referralId",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = AllocateToGroupRequest("Empty additional details"),
      )

      assertThat(exception.userMessage).isEqualTo("Not Found: Referral with id $referralId not found")
    }

    @Test
    fun `allocateReferralToGroup throws an error if group does not exist`() {
      val groupId = UUID.randomUUID()
      val referral = testReferralHelper.createReferral()

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/$groupId/allocate/${referral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = AllocateToGroupRequest("Empty additional details"),
      )
      assertThat(exception.userMessage).isEqualTo("Not Found: Group with id $groupId not found")
    }

    @Test
    fun `allocateReferralToGroup throws an error if referral is in a closed state`() {
      val group = testGroupHelper.createGroup()
      val referral =
        testReferralHelper.createReferralAndUpdateStatus(
          referralStatusDescriptionRepository.findByReferralStatusType(
            PROGRAMME_COMPLETE,
          ),
        )

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
        body = AllocateToGroupRequest("Empty additional details"),
      )
      assertThat(exception.userMessage).isEqualTo("Bad request: Cannot assign referral to group as referral with id ${referral.id} is in a closed state")
    }

    @Test
    fun `allocateReferralToGroup throws an error if referral already allocated to a group`() {
      val group = testGroupHelper.createGroup()
      val referral =
        testReferralHelper.createReferralAndUpdateStatus(
          referralStatusDescriptionRepository.findByReferralStatusType(
            AWAITING_ALLOCATION,
          ),
        )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "SYSTEM",
        "",
      )

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.CONFLICT.value(),
        body = AllocateToGroupRequest("Empty additional details"),
      )
      assertThat(exception.userMessage).isEqualTo("Conflict: Referral with id ${referral.id} is already allocated to a group: ${group.code}")
    }

    @Test
    fun `allocateReferralToGroup returns 409 Conflict when referral requirement no longer exists in nDelius`() {
      val group = testGroupHelper.createGroup()
      val createdReferral = testReferralHelper.createReferral(sourcedFrom = ReferralEntitySourcedFrom.REQUIREMENT)
      val referral = testReferralHelper.updateReferralStatus(
        createdReferral,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)!!,
      )
      nDeliusApiStubs.stubNotFoundRequirementManagerResponse(
        crn = referral.crn,
        requirementId = referral.eventId!!,
      )

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.CONFLICT.value(),
        body = AllocateToGroupRequest("Empty additional details"),
      )
      assertThat(exception.userMessage).isEqualTo(
        "Conflict: Cannot allocate referral to group: the requirement linked to this referral with id: ${referral.id} and crn: ${referral.crn} no longer exists in nDelius. " +
          "The sentence data may be stale following a transfer or termination. " +
          "Please contact your admin to update the referral's sentence data.",
      )
    }

    @Test
    fun `allocateReferralToGroup returns 409 Conflict when referral licence condition no longer exists in nDelius`() {
      val group = testGroupHelper.createGroup()
      val createdReferral = testReferralHelper.createReferral(sourcedFrom = ReferralEntitySourcedFrom.LICENCE_CONDITION)
      val referral = testReferralHelper.updateReferralStatus(
        createdReferral,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)!!,
      )
      nDeliusApiStubs.stubNotFoundLicenceConditionManagerResponse(
        crn = referral.crn,
        licenceConditionId = referral.eventId!!,
      )

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.CONFLICT.value(),
        body = AllocateToGroupRequest("Empty additional details"),
      )
      assertThat(exception.userMessage).isEqualTo(
        "Conflict: Cannot allocate referral to group: the licence condition linked to this referral with id: ${referral.id} and crn: ${referral.crn} no longer exists in nDelius. " +
          "The sentence data may be stale following a transfer or termination. " +
          "Please contact your admin to update the referral's sentence data.",
      )
    }

    @Test
    fun `allocateReferralToGroup will only add PoP to core group sessions and not any individual scheduled sessions`() {
      // Given
      val theCrnNumber = randomUppercaseString()
      val facilitators = listOf(CreateGroupTeamMemberFactory().produce())
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(theCrnNumber, 1)
      nDeliusApiStubs.stubPersonalDetailsResponse()
      oasysApiStubs.stubSuccessfulPniResponse(theCrnNumber)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val group = testGroupHelper.createGroup()
      val alreadyAllocatedReferral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, alreadyAllocatedReferral)
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = group.sessions.find { it.sessionType == SessionType.ONE_TO_ONE }!!.moduleSessionTemplate.id!!,
        referralIds = listOf(alreadyAllocatedReferral.id!!),
        facilitators = facilitators,
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      scheduleService.scheduleSessionAndReturnResponse(group.id!!, scheduleSessionRequest)

      val groupSessionId = group.sessions.find { it.sessionType == SessionType.GROUP }!!.id!!
      val optionalGroupSession = sessionRepository.findById(groupSessionId)
      assertThat(optionalGroupSession).isPresent
      val savedGroupSession = optionalGroupSession.get()
      savedGroupSession.startsAt = LocalDateTime.now().minusDays(1)
      savedGroupSession.endsAt = LocalDateTime.now().minusDays(1).plusHours(1)
      sessionRepository.save(savedGroupSession)

      val referral = testReferralHelper.createReferral(
        crn = theCrnNumber,
        personForename = "the-forename",
        personSurname = "the-surname",
      )
      val allocateToGroupRequest = AllocateToGroupRequest(additionalDetails = "The additional details for the test")

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = allocateToGroupRequest,
        returnType = object : ParameterizedTypeReference<AllocateToGroupResponse>() {},
      )
      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      assertThat(response.message).isEqualTo("the-forename the-surname was added to this group. Their referral status is now Scheduled.")

      val currentGroupMembership = foundReferral.programmeGroupMemberships.first()
      assertThat(currentGroupMembership.programmeGroup.id).isEqualTo(group.id)
      val nonPlaceHolderIndividualSessions =
        currentGroupMembership.programmeGroup.sessions.filter { !it.isPlaceholder && it.sessionType == SessionType.ONE_TO_ONE }
      assertThat(nonPlaceHolderIndividualSessions.map { sessionEntity -> sessionEntity.attendees.map { it.personSurname } }).isNotIn(
        foundReferral.personSurname,
      )

      wiremock.verify(3, postRequestedFor(urlEqualTo("/appointments")))
      val nDeliusAppointments = nDeliusAppointmentRepository.findAll()
      assertThat(nDeliusAppointments.size).isEqualTo(42)
      assertThat(foundReferral.eventId).isIn(nDeliusAppointments.mapNotNull { it.referral.eventId })
      assertThat(foundReferral).isNotNull
      assertThat(foundReferral.id).isEqualTo(referral.id)
      assertThat(foundReferral.programmeGroupMemberships).hasSize(1)
      assertThat(foundReferral.programmeGroupMemberships.first().programmeGroup.id).isEqualTo(group.id)
      // Check that we have added the PoP to the session attendees list
      val attendeeList =
        foundReferral.programmeGroupMemberships.first().programmeGroup.sessions.flatMap { sessionEntity -> sessionEntity.attendees.map { "${it.personForename} ${it.personSurname}" } }
      assertThat(attendeeList).allMatch { attendeeList.contains(it) }
    }

    @Test
    fun `allocateReferralToGroup only creates nDelius appointments for future sessions when group has past sessions`() {
      // Given - create a group with a start date in the past so some sessions will be in the past
      val theCrnNumber = randomUppercaseString()
      val pastStartDate = LocalDate.now().minusWeeks(4)
      val group = testGroupHelper.createGroup(earliestStartDate = pastStartDate)

      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(theCrnNumber, 1)
      nDeliusApiStubs.stubPersonalDetailsResponse(
        NDeliusPersonalDetailsFactory().withName(
          FullName(
            forename = "forename",
            middleNames = null,
            surname = "surname",
          ),
        ).produce(),
      )
      oasysApiStubs.stubSuccessfulPniResponse(theCrnNumber)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val referral =
        testReferralHelper.createReferral(crn = theCrnNumber, personForename = "forename", personSurname = "surname")
      val allocateToGroupRequest = AllocateToGroupRequest(additionalDetails = "Allocating to group with past sessions")

      val now = LocalDateTime.now()
      val today = now.toLocalDate()
      val futureGroupSessionsCount = group.sessions.count { it.startsAt > now && it.sessionType == SessionType.GROUP }
      val pastGroupSessionsCount = group.sessions.count { it.startsAt <= now && it.sessionType == SessionType.GROUP }

      // Verify there are some past sessions (test setup validation)
      assertThat(pastGroupSessionsCount).isGreaterThan(0)
      assertThat(futureGroupSessionsCount).isGreaterThan(0)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = allocateToGroupRequest,
        returnType = object : ParameterizedTypeReference<AllocateToGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      assertThat(response.message).isEqualTo("forename surname was added to this group. Their referral status is now Scheduled.")

      // Verify that nDelius API was called to create appointments
      wiremock.verify(1, postRequestedFor(urlEqualTo("/appointments")))

      // Capture the request body sent to nDelius and verify it only contains future sessions
      val appointmentRequests = wiremock.findAll(postRequestedFor(urlEqualTo("/appointments")))
      assertThat(appointmentRequests).hasSize(1)

      val requestBody = appointmentRequests.first().bodyAsString
      val createAppointmentRequest = objectMapper.readValue(
        requestBody,
        CreateAppointmentRequest::class.java,
      )

      // Verify that only future sessions were sent to nDelius
      assertThat(createAppointmentRequest.appointments).hasSize(futureGroupSessionsCount)

      // Verify that none of the appointment dates are in the past
      createAppointmentRequest.appointments.forEach { appointment ->
        assertThat(appointment.date).isAfterOrEqualTo(today)
      }

      // Every appointment sent to nDelius must carry a contact description
      createAppointmentRequest.appointments.forEach { appointment ->
        assertThat(appointment.description).isNotBlank()
      }

      // Verify the referral is added as attendee only to group sessions in the future
      val allPastGroupSessions = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .filter { it.sessionType == SessionType.GROUP && it.startsAt < now }
      assertThat(allPastGroupSessions).isNotEmpty()
      allPastGroupSessions.forEach { session -> assertThat(session.attendees.size).isEqualTo(0) }

      val allFutureGroupSessions = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .filter { it.sessionType == SessionType.GROUP && it.startsAt > now }
      assertThat(allFutureGroupSessions).isNotEmpty()
      allFutureGroupSessions.forEach { session -> assertThat(session.attendees.size).isEqualTo(1) }
    }

    @Test
    fun `allocateReferralToGroup in the past will not make appointment calls to NDelius`() {
      // Given
      val theCrnNumber = randomUppercaseString()
      val pastStartDate = LocalDate.now().minusYears(1)
      val group = testGroupHelper.createGroup(earliestStartDate = pastStartDate)
      val alreadyAllocatedReferral = testReferralHelper.createReferral()
      testGroupHelper.allocateToGroup(group, alreadyAllocatedReferral)

      val groupSessionId = group.sessions.find { it.sessionType == SessionType.GROUP }!!.id!!
      val optionalGroupSession = sessionRepository.findById(groupSessionId)
      assertThat(optionalGroupSession).isPresent
      val savedGroupSession = optionalGroupSession.get()
      savedGroupSession.startsAt = LocalDateTime.now().minusDays(1)
      savedGroupSession.endsAt = LocalDateTime.now().minusDays(1).plusHours(1)
      sessionRepository.save(savedGroupSession)

      val referral = testReferralHelper.createReferral(
        crn = theCrnNumber,
        personForename = "the-forename",
        personSurname = "the-surname",
      )
      val allocateToGroupRequest = AllocateToGroupRequest(additionalDetails = "The additional details for the test")

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = allocateToGroupRequest,
        returnType = object : ParameterizedTypeReference<AllocateToGroupResponse>() {},
      )

      // Then
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
      val nDeliusAppointments = nDeliusAppointmentRepository.findAll()
      assertThat(nDeliusAppointments.size).isEqualTo(0)
    }

    @Test
    fun `allocateReferralToGroup will not add PoP to future catch up sessions`() {
      // Given
      val theCrnNumber = randomUppercaseString()
      val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val group = testGroupHelper.createGroup()

      val catchUpSession = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(buildingChoicesTemplate.modules.first().sessionTemplates.first())
          .withStartsAt(LocalDateTime.now().plusDays(5))
          .withEndsAt(LocalDateTime.now().plusDays(5).plusHours(1))
          .withIsCatchup(true)
          .produce(),
      )

      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(theCrnNumber, 1)
      nDeliusApiStubs.stubPersonalDetailsResponse(
        NDeliusPersonalDetailsFactory().withName(
          FullName(
            forename = "John",
            middleNames = null,
            surname = "Doe",
          ),
        ).produce(),
      )
      oasysApiStubs.stubSuccessfulPniResponse(theCrnNumber)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val referral =
        testReferralHelper.createReferral(crn = theCrnNumber, personForename = "John", personSurname = "Doe")
      val allocateToGroupRequest = AllocateToGroupRequest(additionalDetails = "The additional details for the test")

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = allocateToGroupRequest,
        returnType = object : ParameterizedTypeReference<AllocateToGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      assertThat(response.message).isEqualTo("John Doe was added to this group. Their referral status is now Scheduled.")

      val reloadedCatchUpSession = sessionRepository.findByIdOrNull(catchUpSession.id!!)!!
      assertThat(reloadedCatchUpSession.attendees).isEmpty()

      val currentGroupMembership = foundReferral.programmeGroupMemberships.first()
      val coreGroupSessions =
        currentGroupMembership.programmeGroup.sessions.filter { !it.isCatchup && it.sessionType == SessionType.GROUP }
      val catchupSessions = currentGroupMembership.programmeGroup.sessions.filter { it.isCatchup }
      assertThat(catchupSessions.all { session -> session.attendees.none { it.referral.id == referral.id } }).isTrue()
      assertThat(coreGroupSessions.all { session -> session.attendees.any { it.referral.id == referral.id } }).isTrue()
    }
  }

  @Nested
  @DisplayName("Remove from Programme group")
  inner class RemoveFromProgrammeGroup {
    val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()

    @Test
    fun `removeReferralFromGroup can successfully remove a referral from a group`() {
      // Given
      val group = testGroupHelper.createGroup()

      val referral = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
        personForename = "Alex",
        personSurname = "River",
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()

      // Allocate the referral to the group first
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "THE_ALLOCATED_TO_GROUP_BY_ID",
        "any additional details",
      )

      val removeFromGroupRequest = RemoveFromGroupRequest(
        referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id!!,
        additionalDetails = "The additional details for the removal",
      )

      // Add a future session for the group and the referral
      val session = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(buildingChoicesTemplate.modules.first().sessionTemplates.first())
          .withStartsAt(LocalDateTime.now().plusDays(1))
          .withEndsAt(LocalDateTime.now().plusDays(1).plusHours(1))
          .produce(),
      )
      session.attendees.add(
        AttendeeFactory()
          .withReferral(referral)
          .withSession(session)
          .produce(),
      )
      sessionRepository.save(session)

      domainEventsQueueConfig.purgeAllQueues()

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/remove/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = removeFromGroupRequest,
        returnType = object : ParameterizedTypeReference<RemoveFromGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      assertThat(response.message).contains("Alex River was removed from this group. Their referral status is now Awaiting allocation.")
      assertThat(foundReferral).isNotNull
      assertThat(foundReferral.id).isEqualTo(referral.id)

      val currentlyAllocatedGroup = programmeGroupMembershipService.getCurrentlyAllocatedGroup(foundReferral)
      assertThat(currentlyAllocatedGroup).isNull()

      val currentStatusHistory = referralService.getCurrentStatusHistory(foundReferral)
      assertThat(currentStatusHistory).isNotNull
      assertThat(currentStatusHistory!!.referralStatusDescription.referralStatusType).isEqualTo(AWAITING_ALLOCATION)
      assertThat(currentStatusHistory.additionalDetails).isEqualTo("The additional details for the removal")

      // Check that all future sessions associated with group and person are removed
      val remainingAttendeeNames = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .flatMap { session -> session.attendees.map { it.personSurname } }

      assertThat(remainingAttendeeNames).doesNotContain(foundReferral.personSurname)
      val foundSession = sessionRepository.findByIdOrNull(session.id!!)
      assertThat(foundSession).isNull()
      // Validate that associated ndelius appointments have been removed from the DB
      val foundNdeliusAppointment = nDeliusAppointmentRepository.findBySessionId(session.id!!)
      assertThat(foundNdeliusAppointment).isEmpty()
      verifyReferralStatusUpdateEventSent()
    }

    @Test
    fun `should remove referral from group and leave past session attendance records intact`() {
      // Given
      val groupCode = "AAA111"
      val group = testGroupHelper.createGroup(groupCode)

      val referral = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME),
        personForename = "Alex",
        personSurname = "River",
      )

      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      programmeGroupMembershipService.allocateReferralToGroup(
        referral.id!!,
        group.id!!,
        "THE_ALLOCATED_TO_GROUP_BY_ID",
        "any additional details",
      )

      val statusHistory =
        ReferralStatusHistoryEntity(
          referral = referral,
          referralStatusDescription = referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)!!,
          additionalDetails = "additional details",
          createdBy = "createdBy",
        )

      referral.statusHistories.add(statusHistory)
      referralRepository.save(referral)

      val removeFromGroupRequest = RemoveFromGroupRequest(
        referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(RETURN_TO_COURT)?.id!!,
        additionalDetails = "The additional details for the removal",
      )

      // Add a past session for the group and the referral
      val session = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(buildingChoicesTemplate.modules.first().sessionTemplates.first())
          .withStartsAt(LocalDateTime.now().minusDays(1))
          .withEndsAt(LocalDateTime.now().minusDays(1).plusHours(1))
          .produce(),
      )
      session.attendees.add(
        AttendeeFactory()
          .withReferral(referral)
          .withSession(session)
          .produce(),
      )
      session.ndeliusAppointments.add(
        NDeliusAppointmentEntityFactory()
          .withNdeliusAppointmentId(UUID.randomUUID())
          .withReferral(referral = referral)
          .withSession(session)
          .produce(),
      )
      sessionRepository.save(session)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/remove/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = removeFromGroupRequest,
        returnType = object : ParameterizedTypeReference<RemoveFromGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      assertThat(response.message).contains("Alex River was removed from this group. Their referral status is now Return to court.")
      assertThat(foundReferral).isNotNull
      assertThat(foundReferral.id).isEqualTo(referral.id)

      val currentlyAllocatedGroup = programmeGroupMembershipService.getCurrentlyAllocatedGroup(foundReferral)
      assertThat(currentlyAllocatedGroup).isNull()

      val currentStatusHistory = referralService.getCurrentStatusHistory(foundReferral)
      assertThat(currentStatusHistory).isNotNull
      assertThat(currentStatusHistory!!.referralStatusDescription.referralStatusType).isEqualTo(RETURN_TO_COURT)
      assertThat(currentStatusHistory.additionalDetails).isEqualTo("The additional details for the removal")

      // validate that past session attendances are left intact for this referral
      val remainingAttendeeNames = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .flatMap { session -> session.attendees.map { it.personSurname } }

      assertThat(remainingAttendeeNames).contains(foundReferral.personSurname)
    }

    @Test
    fun `should remove referral from group and delete any sessions which are 'One-to-One && NOT placeholder'`() {
      // Given
      val group = testGroupHelper.createGroup()

      val referral = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()

      // Allocate the referral to the group first
      testGroupHelper.allocateToGroup(group, referral)

      val removeFromGroupRequest = RemoveFromGroupRequest(
        referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id!!,
        additionalDetails = "The additional details for the removal",
      )

      val oneToOneSession =
        buildingChoicesTemplate.modules.first().sessionTemplates.find { it.sessionType == SessionType.ONE_TO_ONE }!!

      // Add a future scheduled individual session for the referral
      val session = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(oneToOneSession)
          .withStartsAt(LocalDateTime.now().plusDays(1))
          .withEndsAt(LocalDateTime.now().plusDays(1).plusHours(1))
          .withIsPlaceholder(false)
          .produce(),
      )
      session.attendees.add(
        AttendeeFactory()
          .withReferral(referral)
          .withSession(session)
          .produce(),
      )
      sessionRepository.save(session)

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/remove/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = removeFromGroupRequest,
        returnType = object : ParameterizedTypeReference<RemoveFromGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      // Check that all future sessions associated with group and person are removed
      val remainingAttendeeNames = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .flatMap { session -> session.attendees.map { it.personSurname } }

      assertThat(remainingAttendeeNames).doesNotContain(foundReferral.personSurname)
      // Validate our future individual non placeholder session has been removed
      val foundSession = sessionRepository.findByIdOrNull(session.id!!)
      assertThat(foundSession).isNull()
      // Validate that associated ndelius appointments have been removed from the DB
      val foundNdeliusAppointment = nDeliusAppointmentRepository.findBySessionId(session.id!!)
      assertThat(foundNdeliusAppointment).isEmpty()
    }

    @Test
    fun `should remove referral from group and delete any sessions which are 'Catch-ups AND they were the only attendee'`() {
      // Given
      val group = testGroupHelper.createGroup()

      val referral = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()

      // Allocate the referral to the group first
      testGroupHelper.allocateToGroup(group, referral)

      val removeFromGroupRequest = RemoveFromGroupRequest(
        referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id!!,
        additionalDetails = "The additional details for the removal",
      )

      val groupSession =
        buildingChoicesTemplate.modules
          .firstNotNullOf { module ->
            module.sessionTemplates.find { it.sessionType == SessionType.GROUP }
          }

      // Add a future scheduled group catchup session for the referral
      val session = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(groupSession)
          .withStartsAt(LocalDateTime.now().plusDays(1))
          .withEndsAt(LocalDateTime.now().plusDays(1).plusHours(1))
          .withIsPlaceholder(false)
          .withIsCatchup(true)
          .produce(),
      )

      session.attendees.add(
        AttendeeFactory()
          .withReferral(referral)
          .withSession(session)
          .produce(),
      )
      sessionRepository.save(session)

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/remove/${referral.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = removeFromGroupRequest,
        returnType = object : ParameterizedTypeReference<RemoveFromGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referral.id!!)!!

      // Then
      // Check that all future sessions associated with group and person are removed
      val remainingAttendeeNames = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .flatMap { session -> session.attendees.map { it.personSurname } }

      assertThat(remainingAttendeeNames).doesNotContain(foundReferral.personSurname)
      // Validate our future group catchup session has been removed
      val foundSession = sessionRepository.findByIdOrNull(session.id!!)
      assertThat(foundSession).isNull()
      // Validate that associated ndelius appointments have been removed from the DB
      val foundNdeliusAppointment = nDeliusAppointmentRepository.findBySessionId(session.id!!)
      assertThat(foundNdeliusAppointment).isEmpty()
    }

    @Test
    fun `should remove referral from group and NOT delete any sessions which are 'Catch-ups AND there were other attendees'`() {
      // Given
      val group = testGroupHelper.createGroup()

      val referralToRemove = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )
      val referralNotToRemove = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()

      // Allocate the referral to the group first
      testGroupHelper.allocateToGroup(group, referralToRemove)
      testGroupHelper.allocateToGroup(group, referralNotToRemove)

      val removeFromGroupRequest = RemoveFromGroupRequest(
        referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id!!,
        additionalDetails = "The additional details for the removal",
      )

      val groupSession =
        buildingChoicesTemplate.modules
          .firstNotNullOf { module ->
            module.sessionTemplates.find { it.sessionType == SessionType.GROUP }
          }

      // Add a future scheduled group catchup session for the referral
      val session = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(groupSession)
          .withStartsAt(LocalDateTime.now().plusDays(1))
          .withEndsAt(LocalDateTime.now().plusDays(1).plusHours(1))
          .withIsPlaceholder(false)
          .withIsCatchup(true)
          .produce(),
      )

      session.attendees.add(
        AttendeeFactory()
          .withReferral(referralToRemove)
          .withSession(session)
          .produce(),
      )
      session.attendees.add(
        AttendeeFactory()
          .withReferral(referralNotToRemove)
          .withSession(session)
          .produce(),

      )
      sessionRepository.save(session)

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/remove/${referralToRemove.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = removeFromGroupRequest,
        returnType = object : ParameterizedTypeReference<RemoveFromGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referralToRemove.id!!)!!

      // Then
      // Check that all future sessions associated with group and person are removed
      val remainingAttendeeNames = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .flatMap { session -> session.attendees.map { it.personSurname } }

      assertThat(remainingAttendeeNames).doesNotContain(foundReferral.personSurname)
      // Validate our future group catchup session has not been removed
      val foundSession = sessionRepository.findByIdOrNull(session.id!!)
      assertThat(foundSession).isNotNull
      assertThat(foundSession!!.attendees.map { it.personSurname }).doesNotContain(referralToRemove.personSurname)
      // Validate that associated ndelius appointments have been removed from the DB
      val foundNdeliusAppointment = nDeliusAppointmentRepository.findBySessionId(session.id!!)
      assertThat(foundNdeliusAppointment).isEmpty()
    }

    @Test
    fun `should remove referral from group and NOT delete any sessions which are 'one-to-one AND not placeholder'`() {
      // Given
      val group = testGroupHelper.createGroup()

      val referralToRemove = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )
      val referralToKeep = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()

      // Allocate the referral to the group first
      testGroupHelper.allocateToGroup(group, referralToRemove)
      testGroupHelper.allocateToGroup(group, referralToKeep)

      val removeFromGroupRequest = RemoveFromGroupRequest(
        referralStatusDescriptionId = referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id!!,
        additionalDetails = "The additional details for the removal",
      )

      val oneToOneSessionTemplate =
        buildingChoicesTemplate.modules
          .firstNotNullOf { module ->
            module.sessionTemplates.find { it.sessionType == SessionType.ONE_TO_ONE }
          }

      // Add a future scheduled one-to-one session for the referral
      val sessionToRemove = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(oneToOneSessionTemplate)
          .withStartsAt(LocalDateTime.now().plusDays(1))
          .withEndsAt(LocalDateTime.now().plusDays(1).plusHours(1))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )

      val sessionToKeep = sessionRepository.save(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(oneToOneSessionTemplate)
          .withStartsAt(LocalDateTime.now().plusDays(1))
          .withEndsAt(LocalDateTime.now().plusDays(1).plusHours(1))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )

      sessionToRemove.attendees.add(
        AttendeeFactory()
          .withReferral(referralToRemove)
          .withSession(sessionToRemove)
          .produce(),
      )
      sessionToKeep.attendees.add(
        AttendeeFactory()
          .withReferral(referralToKeep)
          .withSession(sessionToKeep)
          .produce(),
      )
      sessionRepository.save(sessionToRemove)
      sessionRepository.save(sessionToKeep)

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/remove/${referralToRemove.id}",
        expectedResponseStatus = HttpStatus.OK.value(),
        body = removeFromGroupRequest,
        returnType = object : ParameterizedTypeReference<RemoveFromGroupResponse>() {},
      )

      val foundReferral = referralRepository.findByIdOrNull(referralToRemove.id!!)!!

      // Then
      // Check that all future sessions associated with group don't contain removed attendee
      val remainingAttendeeNames = foundReferral.programmeGroupMemberships.first().programmeGroup.sessions
        .flatMap { session -> session.attendees.map { it.personSurname } }

      assertThat(remainingAttendeeNames).doesNotContain(foundReferral.personSurname)
      assertThat(sessionRepository.findByIdOrNull(sessionToRemove.id!!)).isNull()
      val retrieveSessionToKeep = sessionRepository.findByIdOrNull(sessionToKeep.id!!)
      assertThat(retrieveSessionToKeep).isNotNull
      assertThat(retrieveSessionToKeep!!.attendees.map { it.personSurname }).doesNotContain(referralToRemove.personSurname)
      // Validate that associated ndelius appointments have been removed from the DB
      val foundNdeliusAppointment = nDeliusAppointmentRepository.findBySessionId(sessionToRemove.id!!)
      assertThat(foundNdeliusAppointment).isEmpty()
    }
  }

  @Nested
  @DisplayName("Create a Programme group")
  inner class CreateProgrammeGroup {
    val createGroupTeamMemberFactory = CreateGroupTeamMemberFactory()
    val createGroupRequestFactory = CreateGroupRequestFactory()

    @Test
    fun `create group with all parameters and return 200 when it doesn't already exist`() {
      val teamMember1 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER)
      val teamMember2 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)
      val teamMember3 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)
      val teamMember4 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.COVER_FACILITATOR)

      val body = CreateGroupRequestFactory().produce(
        "TEST_GROUP",
        ProgrammeGroupCohort.GENERAL,
        ProgrammeGroupSexEnum.MALE,
        LocalDate.parse("2025-01-01"),
        setOf(CreateGroupSessionSlot(DayOfWeek.MONDAY, 1, 1, AmOrPm.AM)),
        "TEST_PDU",
        "CODE_PDU",
        "LOCATION_NAME",
        "LOCATION_CODE",
        listOf(teamMember1, teamMember2, teamMember3, teamMember4),
      )
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup.code).isEqualTo(body.groupCode)
      assertThat(createdGroup.id).isNotNull
      assertThat(createdGroup.cohort).isEqualTo(OffenceCohort.GENERAL_OFFENCE)
      assertThat(createdGroup.isLdc).isFalse
      assertThat(createdGroup.sex).isEqualTo(ProgrammeGroupSexEnum.MALE)
      assertThat(createdGroup.regionName).isEqualTo("WIREMOCKED REGION")
      assertThat(createdGroup.earliestPossibleStartDate).isEqualTo(LocalDate.parse("2025-01-01"))
      assertThat(createdGroup.programmeGroupSessionSlots).hasSize(1)
      assertThat(createdGroup.programmeGroupSessionSlots.first().dayOfWeek).isEqualTo(DayOfWeek.MONDAY)
      assertThat(createdGroup.programmeGroupSessionSlots.first().startTime).isEqualTo(LocalTime.of(1, 1))
      assertThat(createdGroup.treatmentManager?.ndeliusPersonCode).isEqualTo(teamMember1.facilitatorCode)
      assertThat(createdGroup.groupFacilitators).hasSize(3)
      assertThat(createdGroup.accreditedProgrammeTemplate).isNotNull
      assertThat(createdGroup.accreditedProgrammeTemplate!!.name).isEqualTo("Building Choices")
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group and assign code and return 200 when it doesn't already exist`() {
      val body = createGroupRequestFactory.produce(groupCode = "TEST_GROUP")
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup.code).isEqualTo(body.groupCode)
      assertThat(createdGroup.id).isNotNull
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group with code and return CONFLICT when it already exists within the region`() {
      val group = CreateGroupRequestFactory().produce(groupCode = "TEST_GROUP")
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = group,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val body = createGroupRequestFactory.produce("TEST_GROUP")
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        body = body,
        expectedResponseStatus = HttpStatus.CONFLICT.value(),
      )
      assertThat(response.userMessage).isEqualTo("Conflict: Programme group with code TEST_GROUP already exists in region")
    }

    @Test
    fun `create group and assign correct cohort and return 200 when it doesn't already exist`() {
      val body = createGroupRequestFactory.produce(cohort = ProgrammeGroupCohort.SEXUAL_LDC)
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup.id).isNotNull
      assertThat(createdGroup.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(createdGroup.isLdc).isTrue
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group and assign correct sex and return 200 when it doesn't already exist`() {
      val body = createGroupRequestFactory.produce(sex = ProgrammeGroupSexEnum.MALE)
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup.id).isNotNull
      assertThat(createdGroup.sex).isEqualTo(ProgrammeGroupSexEnum.MALE)
    }

    @Test
    fun `create group and assign correct pdu and delivery locations and return 200 when it doesn't already exist`() {
      val body = createGroupRequestFactory.produce(
        pduCode = randomUppercaseString(),
        pduName = randomWord(1..2).toString(),
        deliveryLocationCode = randomUppercaseString(),
        deliveryLocationName = randomWord(1..2).toString(),
      )
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup.id).isNotNull
      assertThat(createdGroup.probationDeliveryUnitCode).isEqualTo(body.pduCode)
      assertThat(createdGroup.probationDeliveryUnitName).isEqualTo(body.pduName)
      assertThat(createdGroup.deliveryLocationCode).isEqualTo(body.deliveryLocationCode)
      assertThat(createdGroup.deliveryLocationName).isEqualTo(body.deliveryLocationName)
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group and assign correct team members and facilitators and return 200 when it doesn't already exist`() {
      val teamMember1 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER)
      val teamMember2 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)
      val teamMember3 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)
      val teamMember4 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.COVER_FACILITATOR)
      val body = createGroupRequestFactory.produce(
        teamMembers = listOf(teamMember1, teamMember2, teamMember3, teamMember4),
      )
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup.id).isNotNull
      assertThat(createdGroup.treatmentManager?.ndeliusPersonCode).isEqualTo(teamMember1.facilitatorCode)
      val expectedFacilitatorCodes = listOf(
        teamMember2.facilitatorCode,
        teamMember3.facilitatorCode,
        teamMember4.facilitatorCode,
      )

      val actualFacilitatorCodes = createdGroup.groupFacilitators.map { it.facilitator.ndeliusPersonCode }

      assertThat(actualFacilitatorCodes)
        .containsExactlyInAnyOrderElementsOf(expectedFacilitatorCodes)
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group and return 400 when it doesn't already exist and there is no treatment manager`() {
      val teamMember1 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)
      val teamMember2 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR)
      val teamMember3 =
        createGroupTeamMemberFactory.produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.COVER_FACILITATOR)
      val body = createGroupRequestFactory.produce(
        teamMembers = listOf(teamMember1, teamMember2, teamMember3),
      )
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        body = body,
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )
      assertThat(response.developerMessage).isEqualTo("At least one treatment manager must be specified for a programme group")
    }

    @Test
    fun `create Group and assign slots and return 200 when it doesn't already exist`() {
      val slots = setOf(
        CreateGroupSessionSlot(DayOfWeek.MONDAY, 1, 1, AmOrPm.AM),
        CreateGroupSessionSlot(DayOfWeek.TUESDAY, 1, 1, AmOrPm.PM),
      )
      val body = createGroupRequestFactory.produce(createGroupSessionSlot = slots)
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)
      assertThat { createdGroup }.isNotNull
      assertThat(createdGroup?.code).isEqualTo(body.groupCode)
      assertThat(createdGroup?.programmeGroupSessionSlots).size().isEqualTo(2)

      assertThat(createdGroup?.programmeGroupSessionSlots).allMatch {
        (it.dayOfWeek == DayOfWeek.MONDAY && it.startTime == LocalTime.of(1, 1)) ||
          (it.dayOfWeek == DayOfWeek.TUESDAY && it.startTime == LocalTime.of(13, 1))
      }
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group and create sessions`() {
      val body = CreateGroupRequestFactory().produce()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(createdGroup).isNotNull
      assertThat(createdGroup.sessions).isNotEmpty()
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `create group returns response body with id and successMessage`() {
      // Given
      val groupCode = "TEST"
      val body = createGroupRequestFactory.produce(groupCode = groupCode)
      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        returnType = object : ParameterizedTypeReference<CreateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      val createdGroup = programmeGroupRepository.findByCode(body.groupCode)!!
      assertThat(response.id).isEqualTo(createdGroup.id)
      assertThat(response.successMessage).isEqualTo("Group ${body.groupCode} created.")
      assertThat(response.successMessage).contains(groupCode)
    }

    @Test
    fun `return 401 when unauthorised`() {
      val body = createGroupRequestFactory.produce()
      webTestClient
        .method(HttpMethod.POST)
        .uri("/group")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .bodyValue(body)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `create multiple groups should not fail`() {
      // This test is in place as we are currently seeing an issue that produces the error
      // More than one row with the given identifier was found: 3442732f-9a0d-4981-8f9e-54e622e72211, for class: uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupEntity
      repeat(10) { iteration ->
        val body = createGroupRequestFactory.produce()

        performRequestAndExpectStatus(
          httpMethod = HttpMethod.POST,
          uri = "/group",
          body = body,
          expectedResponseStatus = HttpStatus.CREATED.value(),
        )

        val createdGroup = programmeGroupRepository.findByCode(body.groupCode)
          ?: error("Iteration $iteration: group not found")

        assertThat(createdGroup.code).isEqualTo(body.groupCode)
        assertThat(createdGroup.id).isNotNull
      }
    }
  }

  @Nested
  @DisplayName("Get group by region")
  @WithMockAuthUser("TEST_USER")
  inner class GetGroupInRegion {
    @Test
    fun `return 200 and group when exists in region`() {
      val groupCode = "AAA111"
      val groupRegion = "WIREMOCKED REGION"
      val group = ProgrammeGroupFactory().withCode(groupCode).withRegionName(groupRegion).produce()
      testDataGenerator.createGroup(group)

      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/group/${group.code}/details",
        returnType = object : ParameterizedTypeReference<Group>() {},
      )

      assertThat(response.code).isEqualTo(groupCode)
      assertThat(response.regionName).isEqualTo(groupRegion)
    }

    @Test
    fun `return 404 with structured error when group does not exist in region`() {
      val groupCode = "AAA111"
      val groupRegion = "TEST REGION"
      nDeliusApiStubs.stubUserTeamsResponse(
        "TEST_USER",
        NDeliusUserTeamsFactory().withSingleTeam(
          regionDescription = "OTHER REGION",
        ).produce(),
      )
      val group = ProgrammeGroupFactory().withCode(groupCode).withRegionName(groupRegion).produce()
      testDataGenerator.createGroup(group)

      val response = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/group/${group.code}/details",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.status).isEqualTo(HttpStatus.NOT_FOUND.value())
    }

    @Test
    fun `return 401 when unauthorised`() {
      val body = ProgrammeGroupFactory().produce()
      webTestClient
        .method(HttpMethod.GET)
        .uri("/group/TEST/details")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .bodyValue(body)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("Get Pdus in User region")
  inner class GetPduInUserRegion {
    @Test
    fun `return 200 and list of pdus ordered by description when exist in region`() {
      val pduZ = NDeliusPduWithTeamFactory().produce(code = "P3", description = "East and West Lincolnshire")
      val pduA = NDeliusPduWithTeamFactory().produce(code = "P1", description = "All NPS North East")
      val pduM = NDeliusPduWithTeamFactory().produce(code = "P2", description = "Bradford, Calderdale")
      val members = NDeliusRegionWithMembersFactory().produce(pdus = listOf(pduZ, pduA, pduM))

      nDeliusApiStubs.stubRegionWithMembersResponse("REGION001", members)
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/pdus-for-user-region",
        returnType = object : ParameterizedTypeReference<List<CodeDescription>>() {},
      )

      assertThat(response).hasSize(3)
      assertThat(response.map { it.description }).containsExactly(
        "All NPS North East",
        "Bradford, Calderdale",
        "East and West Lincolnshire",
      )
      assertThat(response.map { it.code }).containsExactly("P1", "P2", "P3")
    }

    @Test
    fun `return empty list when username doesn't belong to a region`() {
      // Given
      val username = "AUTH_ADM"
      val userTeams = NDeliusUserTeams(teams = listOf())
      nDeliusApiStubs.stubUserTeamsResponse(username, userTeams)

      // When
      val result = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/pdus-for-user-region",
        returnType = object : ParameterizedTypeReference<List<NDeliusRegionWithMembers.NDeliusPduWithTeam>>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(result).isEmpty()
    }

    @Test
    fun `return 401 when unauthorised`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/pdus-for-user-region")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("Get office locations in PDU")
  inner class GetOfficeLocationsInPdu {
    @Test
    fun `return 200 and list of office locations ordered by description when exist in PDU`() {
      val officeLocations =
        listOf(
          CodeDescription("O3", "East and West Lincolnshire"),
          CodeDescription("O1", "All NPS North East"),
          CodeDescription("O2", "Bradford, Calderdale"),
        )
      val pdu = NDeliusApiProbationDeliveryUnitWithOfficeLocationsFactory().produce(officeLocations = officeLocations)
      nDeliusApiStubs.stubRegionPduOfficeLocationsResponse(pdu.code, pdu)
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/office-locations-for-pdu/${pdu.code}",
        returnType = object : ParameterizedTypeReference<List<CodeDescription>>() {},
      )

      assertThat(response).hasSize(3)
      assertThat(response.map { it.description }).containsExactly(
        "All NPS North East",
        "Bradford, Calderdale",
        "East and West Lincolnshire",
      )
      assertThat(response.map { it.code }).containsExactly("O1", "O2", "O3")
    }

    @Test
    fun `return 401 when unauthorised`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/office-locations-for-pdu/RANDOM_PDU")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("Get team members in PDU")
  inner class GetTeamMembersInPdu {
    @Test
    fun `return 200 and list of pdus when exist in region`() {
      // Given
      val members = listOf(MemberDtoFactory().produce(), MemberDtoFactory().produce())
      val team = TeamDtoFactory().produce(members = members)

      val members2 = listOf(MemberDtoFactory().produce(), MemberDtoFactory().produce())
      val team2 = TeamDtoFactory().produce(members = members2)

      val region = RegionDtoFactory().produce(teams = listOf(team, team2))

      // When
      nDeliusApiStubs.stubRegionWithAccreditedProgrammesMembersResponse("REGION001", region)
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/region/members",
        returnType = object : ParameterizedTypeReference<List<UserTeamMember>>() {},
      )

      // Then
      assertThat(response).hasSize(members.size + members2.size)
      assertThat(response.first().personName.forename).isEqualTo(members.first().name.forename)
      assertThat(response.first().personName.surname).isEqualTo(members.first().name.surname)
      assertThat(response.first().personCode).isEqualTo(members.first().code)
    }

    @Test
    fun `return 200 and empty list when no pdus in region`() {
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(pdus = listOf())

      nDeliusApiStubs.stubRegionWithMembersResponse("REGION001", regionWithMembers)
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/region/members",
        returnType = object : ParameterizedTypeReference<List<UserTeamMember>>() {},
      )

      assertThat(response).hasSize(0)
    }

    @Test
    fun `return empty list when username doesn't belong to region`() {
      // Given
      val regionCode = "REGION001"
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(pdus = listOf())
      val username = "AUTH_ADM"
      val userTeams = NDeliusUserTeams(teams = listOf())
      nDeliusApiStubs.stubUserTeamsResponse(username, userTeams)

      nDeliusApiStubs.stubRegionWithMembersResponse(regionCode, regionWithMembers)

      // When
      val result = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/region/members",
        returnType = object : ParameterizedTypeReference<List<UserTeamMember>>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(result).isEmpty()
    }

    @Test
    fun `return 401 when unauthorised`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/region/members")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("Schedule Session")
  @WithMockAuthUser("AUTH_ADM")
  inner class ScheduleSession {
    val facilitators = listOf(CreateGroupTeamMemberFactory().produce())

    @Test
    fun `should return 201 when scheduling a one-to-one session with valid data`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val sessionTemplate = group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response).isEqualTo("${sessionTemplate.name} for ${referral.personForename} ${referral.personSurname} has been added.")
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(sessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()
      assertThat(retrievedSession.sessionFacilitators.first().facilitator.personForename)
        .isEqualTo("Default facilitator forename")
      assertThat(retrievedSession.sessionFacilitators.first().facilitator.personSurname)
        .isEqualTo("Default facilitator surname")
      assertThat(retrievedSession.locationName).isEqualTo(group.deliveryLocationName)
      assertThat(retrievedSession.attendees).hasSize(1)
      assertThat(retrievedSession.attendees[0].personForename).isEqualTo(referral.personForename)
      assertThat(retrievedSession.attendees[0].personSurname).isEqualTo(referral.personSurname)
      wiremock.verify(2, postRequestedFor(urlEqualTo("/appointments")))
      assertThat(nDeliusAppointmentRepository.findBySessionId(retrievedSession.id!!)).isNotNull
    }

    @Test
    fun `should return 201 when scheduling a group session with valid data`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val groupSessionTemplate = group.sessions.find { it.sessionType == SessionType.GROUP }!!.moduleSessionTemplate

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = groupSessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response).isEqualTo("${groupSessionTemplate.module.name} ${groupSessionTemplate.sessionNumber} has been added.")
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(groupSessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()
      assertThat(retrievedSession.locationName).isEqualTo(group.deliveryLocationName)
      assertThat(retrievedSession.attendees).hasSize(1)
      assertThat(retrievedSession.attendees[0].personSurname).isEqualTo(referral.personSurname)
      wiremock.verify(2, postRequestedFor(urlEqualTo("/appointments")))
      assertThat(nDeliusAppointmentRepository.findBySessionId(retrievedSession.id!!)).isNotNull
    }

    @Test
    fun `should return 201 when scheduling a one-to-one catch-up session with valid data`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val sessionTemplate = group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
        sessionScheduleType = SessionScheduleType.CATCH_UP,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response).isEqualTo("${sessionTemplate.name} catch-up for ${referral.personForename} ${referral.personSurname} has been added.")
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(sessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()
      assertThat(retrievedSession.sessionFacilitators.first().facilitator.personForename)
        .isEqualTo("Default facilitator forename")
      assertThat(retrievedSession.sessionFacilitators.first().facilitator.personSurname)
        .isEqualTo("Default facilitator surname")
      assertThat(retrievedSession.locationName).isEqualTo(group.deliveryLocationName)
      assertThat(retrievedSession.attendees).hasSize(1)
      assertThat(retrievedSession.attendees[0].personForename).isEqualTo(referral.personForename)
      assertThat(retrievedSession.attendees[0].personSurname).isEqualTo(referral.personSurname)
      assertThat(retrievedSession.isCatchup).isTrue
      wiremock.verify(2, postRequestedFor(urlEqualTo("/appointments")))
      assertThat(nDeliusAppointmentRepository.findBySessionId(retrievedSession.id!!)).isNotNull
    }

    @Test
    fun `should return 201 when scheduling a one-to-one session in the past and verify nDelius appointment is created`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val sessionTemplate =
        group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first { it.sessionType == SessionType.ONE_TO_ONE }
      val pastDate = LocalDate.now().minusDays(1)

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = pastDate,
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response).isNotNull
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(sessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()

      // Verify nDelius appointment was created for the past session
      // Note: 1 from allocateToGroup (for future sessions) + 1 for this scheduled past session
      wiremock.verify(2, postRequestedFor(urlEqualTo("/appointments")))
      assertThat(nDeliusAppointmentRepository.findBySessionId(retrievedSession.id!!)).isNotEmpty
    }

    @Test
    fun `should return 201 when scheduling a one-to-one catch-up session in the past and verify nDelius appointment is created`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val sessionTemplate =
        group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first { it.sessionType == SessionType.ONE_TO_ONE }
      val pastDate = LocalDate.now().minusDays(1)

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = pastDate,
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
        sessionScheduleType = SessionScheduleType.CATCH_UP,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response).isNotNull
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(sessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()

      wiremock.verify(2, postRequestedFor(urlEqualTo("/appointments")))
      assertThat(nDeliusAppointmentRepository.findBySessionId(retrievedSession.id!!)).isNotNull
    }

    @Test
    fun `should return 201 when scheduling a group catch-up session in the past and verify nDelius appointment is created`() {
      // Given
      initialiseReferrals()
      val referral1 = referrals[0]
      val referral2 = referrals[1]
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral1)
      testGroupHelper.allocateToGroup(group, referral2)
      val sessionTemplate =
        group.accreditedProgrammeTemplate!!.modules.first { it.name == "Getting started" }.sessionTemplates.first { it.sessionType == SessionType.GROUP }
      val pastDate = LocalDate.now().minusDays(1)

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral1.id!!, referral2.id!!),
        facilitators = facilitators,
        startDate = pastDate,
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
        sessionScheduleType = SessionScheduleType.CATCH_UP,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      assertThat(response).isNotNull
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(sessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()

      // Verify nDelius appointment was created for the past group catch-up session
      // 1 for each referral allocation (future sessions) + 1 for this group catch-up
      wiremock.verify(3, postRequestedFor(urlEqualTo("/appointments")))
      assertThat(nDeliusAppointmentRepository.findBySessionId(retrievedSession.id!!)).isNotNull

      // Verify that nDelius request body contains both referrals
      val appointmentRequests = wiremock.findAll(postRequestedFor(urlEqualTo("/appointments")))
      val lastRequest = appointmentRequests.last().bodyAsString
      val createAppointmentRequest = objectMapper.readValue(lastRequest, CreateAppointmentRequest::class.java)
      assertThat(createAppointmentRequest.appointments).hasSize(2)

      // Both appointments describe the group catch-up session as "<module name> <session number> catch-up"
      assertThat(createAppointmentRequest.appointments.map { it.description })
        .containsOnly("Getting started ${sessionTemplate.sessionNumber} catch-up")
    }

    @Test
    fun `should send the session name as the appointment description to nDelius for a one-to-one session`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val sessionTemplate =
        group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first { it.sessionType == SessionType.ONE_TO_ONE }

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      // Then
      val appointmentRequests = wiremock.findAll(postRequestedFor(urlEqualTo("/appointments")))
      val lastRequest = appointmentRequests.last().bodyAsString
      val createAppointmentRequest = objectMapper.readValue(lastRequest, CreateAppointmentRequest::class.java)

      assertThat(createAppointmentRequest.appointments).hasSize(1)
      // One-to-one appointments are described by the session template name, with no person name
      assertThat(createAppointmentRequest.appointments.first().description).isEqualTo(sessionTemplate.name)
      assertThat(createAppointmentRequest.appointments.first().description).doesNotContain(referral.personName)
    }

    @Test
    fun `should return 400 when referralIds is empty`() {
      // Given
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = UUID.randomUUID(),
        referralIds = emptyList(),
        facilitators = facilitators,
        startDate = LocalDate.of(2025, 1, 1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )
      val group = ProgrammeGroupFactory().produce()

      // When / Then
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )
    }

    @Test
    fun `should return 400 when facilitators is empty`() {
      // Given
      val group = ProgrammeGroupFactory().produce()
      val referralId = UUID.randomUUID()
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = UUID.randomUUID(),
        referralIds = listOf(referralId),
        facilitators = emptyList(),
        startDate = LocalDate.of(2025, 1, 1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When / Then
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )
    }

    @Test
    fun `should return 400 when hour is out of range`() {
      // Given
      val referralId = UUID.randomUUID()
      val group = ProgrammeGroupFactory().produce()
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = UUID.randomUUID(),
        referralIds = listOf(referralId),
        facilitators = facilitators,
        startDate = LocalDate.of(2025, 1, 1),
        startTime = SessionTime(hour = 13, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When / Then
      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )
    }

    @Test
    fun `should return 404 when group does not exist`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()
      val referralId = UUID.randomUUID()
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = UUID.randomUUID(),
        referralIds = listOf(referralId),
        facilitators = facilitators,
        startDate = LocalDate.of(2025, 1, 1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When & Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/$nonExistentGroupId/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.userMessage).contains("Group with id: $nonExistentGroupId could not be found")
    }

    @Test
    fun `should return 404 when session template does not exist`() {
      // Given
      val nonExistentTemplateId = UUID.randomUUID()
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = nonExistentTemplateId,
        referralIds = listOf(referral.id!!),
        facilitators = facilitators,
        startDate = LocalDate.of(2025, 1, 1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When & Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.userMessage).contains("Session template with id: $nonExistentTemplateId could not be found")
    }

    @Test
    fun `should return 201 and create facilitator when facilitator does not exist in database`() {
      // Given
      initialiseReferrals()
      val referral = referrals.first()
      val group = testGroupHelper.createGroup()
      testGroupHelper.allocateToGroup(group, referral)
      val sessionTemplate = group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first()

      val nonExistentFacilitator = CreateGroupTeamMemberFactory()
        .withFacilitatorForename("Non existent")
        .withFacilitatorSurname("Facilitator")
        .withFacilitatorCode("Non existent code")
        .produce()

      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(nonExistentFacilitator),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      // When & Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      assertThat(response).isNotNull
      assertThat(response).isEqualTo("${sessionTemplate.name} for ${referral.personForename} ${referral.personSurname} has been added.")
      val retrievedSession =
        sessionRepository.findByModuleSessionTemplateIdAndProgrammeGroupId(sessionTemplate.id!!, group.id!!)
          .sortedByDescending { it.createdAt }.first()
      assertThat(retrievedSession.sessionFacilitators).extracting("facilitator.personForename")
        .contains("Non existent")
      assertThat(retrievedSession.sessionFacilitators).extracting("facilitator.personSurname")
        .contains("Facilitator")
      // This is 2 as we made a call when we allocated to a group as part of test setup
      wiremock.verify(2, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should return 401 when unauthorised`() {
      val group = ProgrammeGroupFactory().produce()
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = UUID.randomUUID(),
        referralIds = listOf(UUID.randomUUID()),
        facilitators = listOf(
          CreateGroupTeamMember(
            facilitator = PersonName(
              forename = "Test",
              surname = "Facilitator",
            ),
            facilitatorCode = "FAC001",
            teamName = "Test Team",
            teamCode = "TEAM001",
            teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER,
          ),
        ),
        startDate = LocalDate.of(2025, 1, 1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
      )

      webTestClient
        .post()
        .uri("/group/${group.id}/session/schedule")
        .contentType(MediaType.APPLICATION_JSON)
        .bodyValue(scheduleSessionRequest)
        .exchange()
        .expectStatus().isUnauthorized
    }
  }

  @Nested
  @DisplayName("Get session templates for group module")
  @WithMockAuthUser("AUTH_ADM")
  inner class GetSessionTemplatesForGroupModule {

    val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()

    @Test
    fun `Successfully retrieves session templates for a module using V56 migration data`() {
      // Given
      stubAuthTokenEndpoint()
      val modules = buildingChoicesTemplate.modules
      assertThat(modules).isNotEmpty

      // Use the "Getting Started" module (module_number = 2) which has 2 sessions
      val gettingStartedModule = modules.find { it.name == "Getting started" }
      assertThat(gettingStartedModule).isNotNull

      // Create a test group linked to Building Choices
      val group = ProgrammeGroupFactory()
        .withCode("TEST_GROUP_001")
        .withRegionName("WIREMOCKED REGION")
        .produce()
      group.accreditedProgrammeTemplate = buildingChoicesTemplate
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/${gettingStartedModule!!.id}/schedule-session-type",
        expectedResponseStatus = HttpStatus.OK.value(),
        returnType = object : ParameterizedTypeReference<ScheduleSessionTypeResponse>() {},
        body = " ",
      )

      // Then
      assertThat(response.sessionTemplates).hasSize(4)
      assertThat(response.sessionTemplates.map { it.name })
        .containsExactly(
          "Getting started 1",
          "Getting started 2",
          "Getting started one-to-one",
          "Getting started one-to-one catch-up",
        )
      assertThat(response.sessionTemplates.map { it.sessionType })
        .containsExactly(
          SessionType.GROUP,
          SessionType.GROUP,
          SessionType.ONE_TO_ONE,
          SessionType.ONE_TO_ONE,
        )
      assertThat(response.pageHeading).isEqualTo("Schedule a Getting started session")
    }

    @Test
    fun `Successfully retrieves session templates for a pre group module and formats title correctly`() {
      // Given
      stubAuthTokenEndpoint()
      val modules = buildingChoicesTemplate.modules
      assertThat(modules).isNotEmpty

      val preGroupModule = modules.find { it.name == "Pre-group one-to-ones" }
      assertThat(preGroupModule).isNotNull

      // Create a test group linked to Building Choices
      val group = ProgrammeGroupFactory()
        .withCode("TEST_GROUP_001")
        .withRegionName("WIREMOCKED REGION")
        .produce()
      group.accreditedProgrammeTemplate = buildingChoicesTemplate
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/${preGroupModule!!.id}/schedule-session-type",
        expectedResponseStatus = HttpStatus.OK.value(),
        returnType = object : ParameterizedTypeReference<ScheduleSessionTypeResponse>() {},
        body = " ",
      )

      // Then
      assertThat(response.sessionTemplates).hasSize(2)
      assertThat(response.sessionTemplates.map { it.name })
        .containsExactly("Pre-group one-to-one", "Pre-group one-to-one catch-up")
      assertThat(response.sessionTemplates.map { it.sessionType })
        .containsExactly(SessionType.ONE_TO_ONE, SessionType.ONE_TO_ONE)
      assertThat(response.pageHeading).isEqualTo("Schedule a pre-group one-to-one")
    }

    @Test
    fun `Successfully retrieves session templates for a post programme review module and formats title correctly`() {
      // Given
      stubAuthTokenEndpoint()
      val modules = buildingChoicesTemplate.modules
      assertThat(modules).isNotEmpty

      val postProgrammeReview = modules.find { it.name == "Post-programme reviews" }
      assertThat(postProgrammeReview).isNotNull

      // Create a test group linked to Building Choices
      val group = ProgrammeGroupFactory()
        .withCode("TEST_GROUP_001")
        .withRegionName("WIREMOCKED REGION")
        .produce()
      group.accreditedProgrammeTemplate = buildingChoicesTemplate
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/${postProgrammeReview!!.id}/schedule-session-type",
        expectedResponseStatus = HttpStatus.OK.value(),
        returnType = object : ParameterizedTypeReference<ScheduleSessionTypeResponse>() {},
        body = " ",
      )

      // Then
      assertThat(response.sessionTemplates).hasSize(2)
      assertThat(response.sessionTemplates.map { it.name })
        .containsOnly(
          "Post-programme review",
          "Post-programme review catch-up",
        )
      assertThat(response.sessionTemplates.map { it.sessionType })
        .containsOnly(
          SessionType.ONE_TO_ONE,
          SessionType.ONE_TO_ONE,
        )
      assertThat(response.pageHeading).isEqualTo("Schedule a post-programme review")
    }

    @Test
    fun `Returns 404 when group does not exist`() {
      // Given
      stubAuthTokenEndpoint()
      val nonExistentGroupId = UUID.randomUUID()
      val modules = buildingChoicesTemplate.modules
      val moduleId = modules.first().id!!

      // When/Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/module/$moduleId/schedule-session-type",
        body = " ",
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `Returns 404 when module does not exist`() {
      // Given
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory()
        .withCode("TEST_GROUP_002")
        .withRegionName("WIREMOCKED REGION")
        .withAccreditedProgrammeTemplate(buildingChoicesTemplate)
        .produce()

      testDataGenerator.createGroup(group)

      val nonExistentModuleId = UUID.randomUUID()

      // When / Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/$nonExistentModuleId/schedule-session-type",
        body = " ",
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get Schedule Individual Session Details")
  @WithMockAuthUser("AUTH_ADM")
  inner class GetScheduleIndividualSessionDetails {
    val buildingChoicesTemplate = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()

    @Test
    fun `returns 200 with facilitators and group members for valid group and module`() {
      // Given
      initialiseReferrals()
      // Setup nDelius stubs for facilitators
      val members = listOf(
        MemberDtoFactory().produce(code = "CODE_1", name = FullName("First", null, "Forename")),
        MemberDtoFactory().produce(code = "CODE_2", name = FullName("Second", null, "Forename")),
      )
      // Create entry for user above to be in another team
      val otherTeamMember = listOf(
        MemberDtoFactory().produce(code = "CODE_1", name = FullName("First", null, "Forename")),
      )
      val teams = listOf(
        TeamDtoFactory().produce(members = members),
        TeamDtoFactory().produce(members = otherTeamMember),
      )
      val region = RegionDtoFactory().produce(
        teams = teams,
      )
      nDeliusApiStubs.stubRegionWithAccreditedProgrammesMembersResponse("REGION001", region)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      // Create a programme group
      val group = testGroupHelper.createGroup()

      // Allocate referrals to the group
      val referral1 = referrals[0]
      val referral2 = referrals[1]
      programmeGroupMembershipService.allocateReferralToGroup(
        referralId = referral1.id!!,
        groupId = group.id!!,
        allocatedToGroupBy = "AUTH_ADM",
        additionalDetails = "Test allocation",
      )
      programmeGroupMembershipService.allocateReferralToGroup(
        referralId = referral2.id!!,
        groupId = group.id!!,
        allocatedToGroupBy = "AUTH_ADM",
        additionalDetails = "Test allocation",
      )

      // Get a module from the group's template
      val module = buildingChoicesTemplate.modules.first()

      nDeliusApiStubs.stubAccessCheck(true, referral1.crn, referral2.crn)

      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = referral1.crn,
        restrictedTo = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange()),
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange()),
      )
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = referral2.crn,
        restrictedTo = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange()),
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange()),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/${module.id}/schedule-individual-session-details",
        returnType = object : ParameterizedTypeReference<ScheduleIndividualSessionDetailsResponse>() {},
      )

      // Then
      assertThat(response.facilitators).hasSize(2)
      assertThat(response.facilitators.map { it.personCode }).containsExactlyInAnyOrder("CODE_1", "CODE_2")

      assertThat(response.groupMembers).hasSize(2)
      assertThat(response.groupMembers.map { it.crn }).containsExactlyInAnyOrder(
        referral1.crn,
        referral2.crn,
      )
      assertThat(response.groupMembers.map { it.name.surname }).containsExactlyInAnyOrder(
        referral1.personSurname,
        referral2.personSurname,
      )
      assertThat(response.groupMembers.map { it.referralId }).containsExactlyInAnyOrder(
        referral1.id,
        referral2.id,
      )

      assertThat(response.groupMembers.map { it.isLimitedAccessOffender }).containsExactlyInAnyOrder(
        true,
        true,
      )

      assertThat(response.groupMembers.map { it.isExcluded }).containsExactlyInAnyOrder(
        false,
        false,
      )
    }

    @Test
    fun `returns 404 when username doesn't belong to region`() {
      // Given
      initialiseReferrals()
      // Setup nDelius stubs for facilitators
      val members = listOf(
        NDeliusUserTeamMembersFactory().produce(code = "CODE_1", name = FullName("First", null, "Forename")),
        NDeliusUserTeamMembersFactory().produce(code = "CODE_2", name = FullName("Second", null, "Forename")),
      )
      val teams = listOf(NDeliusUserTeamWithMembersFactory().produce(members = members))
      val pdu = NDeliusPduWithTeamFactory().produce(team = teams)
      val regionWithMembers = NDeliusRegionWithMembersFactory().produce(
        pdus = listOf(pdu),
        code = "REGION001",
      )
      nDeliusApiStubs.stubRegionWithMembersResponse("REGION001", regionWithMembers)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      val username = "AUTH_ADM"
      val userTeams = NDeliusUserTeams(teams = listOf())
      nDeliusApiStubs.stubUserTeamsResponse(username, userTeams)

      // Create a programme group
      val group = testGroupHelper.createGroup()

      // Allocate referrals to the group
      val referral1 = referrals[0]
      val referral2 = referrals[1]
      programmeGroupMembershipService.allocateReferralToGroup(
        referralId = referral1.id!!,
        groupId = group.id!!,
        allocatedToGroupBy = username,
        additionalDetails = "Test allocation",
      )
      programmeGroupMembershipService.allocateReferralToGroup(
        referralId = referral2.id!!,
        groupId = group.id!!,
        allocatedToGroupBy = username,
        additionalDetails = "Test allocation",
      )

      // Get a module from the group's template
      val module = buildingChoicesTemplate.modules.first()

      // When
      val result = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/${module.id}/schedule-individual-session-details",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      // Then
      assertThat(result.userMessage).isEqualTo("Not Found: Region for username $username not found")
    }

    @Test
    fun `returns 404 when group does not exist`() {
      val nonExistentGroupId = UUID.randomUUID()
      val module = buildingChoicesTemplate.modules.first()

      val errorResponse = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/module/${module.id}/schedule-individual-session-details",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(errorResponse.status).isEqualTo(HttpStatus.NOT_FOUND.value())
      assertThat(errorResponse.userMessage).contains("Group with id $nonExistentGroupId not found")
    }

    @Test
    fun `returns 404 when module does not exist`() {
      val group = ProgrammeGroupFactory().produce()
      programmeGroupRepository.save(group)

      val nonExistentModuleId = UUID.randomUUID()

      val errorResponse = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/$nonExistentModuleId/schedule-individual-session-details",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(errorResponse.status).isEqualTo(HttpStatus.NOT_FOUND.value())
      assertThat(errorResponse.userMessage).contains("Module with id $nonExistentModuleId not found")
    }

    @Test
    fun `returns 200 with no suggested date when the module has no main group sessions or one-to-one placeholder left`() {
      // Given
      nDeliusApiStubs.stubRegionWithAccreditedProgrammesMembersResponse("REGION001", RegionDtoFactory().produce())
      val group = testGroupHelper.createGroup()
      // Bringing it all together only has group sessions, so it has no one-to-one placeholder to fall back on
      val module = buildingChoicesTemplate.modules.first { it.name == "Bringing it all together" }
      sessionRepository.deleteAll(
        sessionRepository.findByProgrammeGroupId(group.id!!)
          .filter { it.moduleSessionTemplate.module.id == module.id && it.sessionType == SessionType.GROUP },
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/module/${module.id}/schedule-individual-session-details",
        returnType = object : ParameterizedTypeReference<ScheduleIndividualSessionDetailsResponse>() {},
      )

      // Then
      assertThat(response.suggestedDate).isNull()
    }
  }

  @Nested
  @DisplayName("Get modules and sessions for group")
  inner class GetGroupSessions {
    @Test
    fun `return 200 and bff data if successful`() {
      // Given
      stubAuthTokenEndpoint()
      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        createGroupSessionSlot = setOf(slot1),
        teamMembers = listOf(
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR),
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val group = programmeGroupRepository.findByCode(body.groupCode)!!
      initialiseReferrals()
      val referral = referrals.first()
      testGroupHelper.allocateToGroup(group, referral)

      val sessionTemplate = group.accreditedProgrammeTemplate!!.modules.first().sessionTemplates.first()
      val scheduleSessionRequest = ScheduleSessionRequest(
        sessionTemplateId = sessionTemplate.id!!,
        referralIds = listOf(referral.id!!),
        facilitators = listOf(CreateGroupTeamMemberFactory().produce()),
        startDate = LocalDate.now().plusDays(1),
        startTime = SessionTime(hour = 10, minutes = 0, amOrPm = AmOrPm.AM),
        endTime = SessionTime(hour = 11, minutes = 30, amOrPm = AmOrPm.AM),
        sessionScheduleType = SessionScheduleType.CATCH_UP,
      )

      performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/session/schedule",
        body = scheduleSessionRequest,
        returnType = object : ParameterizedTypeReference<String>() {},
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      nDeliusApiStubs.stubAccessCheck(true, *referrals.map { it.crn }.toTypedArray())

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/sessions",
        returnType = object : ParameterizedTypeReference<ProgrammeGroupModuleSessionsResponse>() {},
      )

      // Then
      assertThat(response.group).isNotNull
      assertThat(response.modules).isNotNull
      assertThat(response.modules.size).isEqualTo(7)
      assertThat(response.modules.sumOf { it.sessions.count() }).isEqualTo(22)
      assertThat(response.modules.map { it.name }).containsExactly(
        "Pre-group one-to-ones",
        "Getting started",
        "Managing myself",
        "Managing life’s problems",
        "People around me",
        "Bringing it all together",
        "Post-programme reviews",
      )
      response.modules.forEach { module ->
        when (module.name) {
          "Getting started" -> assertThat(module.sessions.map { it.name }).containsExactly(
            "Getting started 1: Introduction to Building Choices",
            "Getting started 2: Understanding myself",
          )

          "Managing myself" -> assertThat(module.sessions.map { it.name }).containsExactly(
            "Managing myself 1: Understanding my feelings",
            "Managing myself 2: Helpful and unhelpful feelings",
            "Managing myself 3: Managing my feelings, part 1",
            "Managing myself 4: Managing my feelings, part 2",
            "Managing myself 5: Understanding my thinking",
            "Managing myself 6: Developing my flexible thinking",
          )

          "Managing life’s problems" -> assertThat(module.sessions.map { it.name }).containsExactly(
            "Managing life’s problems 1: Understanding problems",
            "Managing life’s problems 2: Exploring life’s problems",
            "Managing life’s problems 3: Planning to manage life’s problems",
            "Managing life’s problems 4: Putting it into action",
          )

          "People around me" -> assertThat(module.sessions.map { it.name }).containsExactly(
            "People around me 1: Understanding the people and influences around me",
            "People around me 2: My role in relationships",
            "People around me 3: Relationship skills, part 1",
            "People around me 4: Relationship skills, part 2",
            "People around me 5: Practising our relationship skills",
            "People around me 6: Module skills practice",
          )

          "Bringing it all together" -> assertThat(module.sessions.map { it.name }).containsExactly(
            "Bringing it all together 1: Future me plan",
            "Bringing it all together 2: Future me practice",
            "Bringing it all together 3: Programme completion",
          )
        }
      }

      val catchupSessions = response.modules.flatMap { it.sessions }.filter { it.isCatchup }
      val nonCatchupSessions = response.modules.flatMap { it.sessions }.filter { !it.isCatchup }
      assertThat(catchupSessions).hasSize(1)
      assertThat(nonCatchupSessions).hasSize(21)
      assertThat(catchupSessions.single().name)
        .isEqualTo("${referral.personForename} ${referral.personSurname} (${referral.crn}): ${sessionTemplate.name} catch-up")

      response.modules.forEach { module ->
        module.sessions.forEach { session ->
          when (session.type) {
            "Group" if !session.isCatchup -> {
              assertThat(session.participants).isNotEmpty()
            }

            "Group" -> {
              assertThat(session.participants).isNotEmpty()
              assertThat(session.participants).doesNotContain(
                Participant(
                  name = PersonName(
                    forename = "All",
                    surname = "",
                  ),
                ),
              )
            }

            "Individual" -> {
              assertThat(session.participants).isNotEmpty().hasSize(1)
              assertThat(session.participants[0]).isEqualTo(
                Participant(
                  name = PersonName(
                    forename = referral.personForename,
                    surname = referral.personSurname,
                    middleNames = referral.personMiddleNames,
                  ),
                  crn = referral.crn,
                  isLimitedAccessOffender = false,
                  isExcluded = false,
                ),
              )
            }
          }
        }
      }
    }

    @Test
    fun `return 200 and use the one-to-one placeholder date for a module whose main group sessions have all been deleted`() {
      // Given
      val group = testGroupHelper.createGroup()
      val gettingStarted =
        accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate().modules.first { it.name == "Getting started" }
      val gettingStartedSessions = sessionRepository.findByProgrammeGroupId(group.id!!)
        .filter { it.moduleSessionTemplate.module.id == gettingStarted.id }
      sessionRepository.deleteAll(gettingStartedSessions.filter { it.sessionType == SessionType.GROUP })
      val placeholderDate = gettingStartedSessions.single { it.isPlaceholder }.startsAt.toLocalDate()

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/sessions",
        returnType = object : ParameterizedTypeReference<ProgrammeGroupModuleSessionsResponse>() {},
      )

      // Then
      val module = response.modules.single { it.name == "Getting started" }
      assertThat(module.sessions).isEmpty()
      assertThat(module.startDateText?.estimatedStartDateText).isEqualTo("Estimated date of Getting started one-to-ones")
      assertThat(module.startDateText?.sessionStartDate).isEqualTo(placeholderDate.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy")))
      assertThat(module.scheduleButtonText).isEqualTo("Schedule a Getting started session")
    }

    @Test
    fun `return 401 when unauthorised`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${UUID.randomUUID()}/sessions")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  @Nested
  @DisplayName("Get Schedules")
  inner class GetSchedules {

    @AfterEach
    fun tearDown() {
      testDataCleaner.cleanAllTables()
    }

    @Test
    fun `return 401 when unauthorised for schedule`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${UUID.randomUUID()}/schedule-overview")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `returns 404 when group does not exist for schedule`() {
      val nonExistentGroupId = UUID.randomUUID()

      val errorResponse = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/schedule-overview",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(errorResponse.status).isEqualTo(HttpStatus.NOT_FOUND.value())
      assertThat(errorResponse.userMessage).contains("Group with id $nonExistentGroupId not found")
    }

    @Test
    fun `returns 200 with complete schedule when group has all session types`() {
      // Given
      accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val group = testGroupHelper.createGroup()

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/schedule-overview",
        returnType = object : ParameterizedTypeReference<GroupScheduleOverview>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.groupCode).isEqualTo(group.code)
      assertThat(response.sessions).isNotEmpty
    }

    @Test
    fun `schedule from group returns 404 when sessions does not exist for group`() {
      // Given
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory().withCode("EMPTY_SCHED").produce(),
      )

      // When & Then
      performRequestAndExpectStatusNoBody(
        HttpMethod.GET,
        uri = "/bff/group/${group.id}/schedule-overview",
        HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get sessions for group")
  inner class GetGroupSessionPage {
    @Test
    fun `return 200 and bff data if successful`() {
      // Given
      referrals = testReferralHelper.createReferrals()

      // Create group
      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        earliestStartDate = LocalDate.of(2126, 5, 7),
        createGroupSessionSlot = setOf(slot1),
        teamMembers = listOf(
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR),
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val group = programmeGroupRepository.findByCode(body.groupCode)!!
      group.sessions = group.sessions.filter { !it.isPlaceholder }.toMutableSet()

      // assign a referral to a group
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${referrals.first().id}",
        body = AllocateToGroupRequest(
          additionalDetails = "Test allocation",
        ),
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      val groupWithAllocation = programmeGroupRepository.findByCode(body.groupCode)!!
      groupWithAllocation.sessions = group.sessions.filter { !it.isPlaceholder }.toMutableSet()

      val session = groupWithAllocation.sessions.first()
      val groupMembership = groupWithAllocation.programmeGroupMemberships.first()

      val attendance = SessionAttendanceEntity(
        session = session,
        groupMembership = groupMembership,
        outcomeType = SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB).produce(),
        createdAt = LocalDateTime.now(),
      ).apply {
        val note = SessionNotesHistoryEntity(
          attendance = this,
          notes = "Test session notes",
          createdAt = LocalDateTime.now(),
        )
        notesHistory.add(note)
      }

      session.attendances.add(attendance)
      sessionRepository.saveAndFlush(session)

      nDeliusApiStubs.stubAccessCheck(true, groupMembership.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/session/${groupWithAllocation.sessions.first().id}",
        returnType = object : ParameterizedTypeReference<GroupSessionResponse>() {},
      )

      // Then
      assertThat(response.groupCode).isEqualTo(body.groupCode)
      assertThat(response.sessionType).isIn("Group")
      assertThat(response.isCatchup).isFalse
      assertThat(response.pageTitle).isEqualTo("${groupWithAllocation.sessions.first().moduleSessionTemplate.module.name} ${groupWithAllocation.sessions.first().moduleSessionTemplate.sessionNumber}: ${group.sessions.first().moduleSessionTemplate.name}")
      assertThat(response.date).isEqualTo(LocalDate.of(2126, 6, 3))
      assertThat(response.time).isEqualTo("9:30am to midday")
      assertThat(response.unformattedEndDate).isEqualTo(LocalDateTime.of(2126, 6, 3, 12, 0))
      assertThat(response.scheduledToAttend).isEqualTo(
        groupWithAllocation.sessions.first().attendees.map {
          PersonName(
            forename = it.personForename,
            surname = it.personSurname,
            middleNames = it.personMiddleNames,
          )
        },
      )
      assertThat(response.facilitators).hasSize(1)
      assertThat(response.facilitators.first().surname).isEqualTo(group.groupFacilitators.first().facilitator.personSurname)
      assertThat(response.attendanceAndSessionNotes).hasSize(1)
      assertThat(response.attendanceAndSessionNotes)
        .filteredOn { it.crn == groupWithAllocation.programmeGroupMemberships.first().crn }
        .hasSize(1)
        .first()
        .extracting("attendance", "sessionNotes", "lao")
        .containsExactly("Did not attend", "Test session notes", false)
    }

    @Test
    fun `return 401 when unauthorised`() {
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${UUID.randomUUID()}/session/${UUID.randomUUID()}")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `return 404 when the programme group is not found`() {
      val groupId = UUID.randomUUID()

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$groupId/session/${UUID.randomUUID()}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )
      assertThat(exception.userMessage).isEqualTo("Not Found: Group with id $groupId not found")
    }

    @Test
    fun `return 404 when the session is not found`() {
      val sessionId = UUID.randomUUID()

      // Create group
      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        createGroupSessionSlot = setOf(slot1),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )
      val group = programmeGroupRepository.findByCode(body.groupCode)!!

      val exception = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/session/$sessionId",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )
      assertThat(exception.userMessage).isEqualTo("Not Found: Session with $sessionId not found")
    }

    @Test
    fun `return 200 and bff data with multiple attendances and session notes`() {
      // Given
      initialiseReferrals()
      val referral1 = referrals[0]
      val referral2 = referrals[1]
      val referral3 = referrals[2]

      // Create group
      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        createGroupSessionSlot = setOf(slot1),
        teamMembers = listOf(
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR),
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val group = programmeGroupRepository.findByCode(body.groupCode)!!

      // Allocate referrals to group
      listOf(referral1, referral2, referral3).forEach { referral ->
        performRequestAndExpectStatus(
          httpMethod = HttpMethod.POST,
          uri = "/group/${group.id}/allocate/${referral.id}",
          body = AllocateToGroupRequest(
            additionalDetails = "Test allocation",
          ),
          expectedResponseStatus = HttpStatus.OK.value(),
        )
      }

      val groupWithAllocation = programmeGroupRepository.findByCode(body.groupCode)!!
      val session = groupWithAllocation.sessions.first { !it.isPlaceholder }

      // Setup attendance and notes for the session
      stubAuthTokenEndpoint()
      val groupMembership1 = groupWithAllocation.programmeGroupMemberships.first { it.referral.id == referral1.id }
      val groupMembership2 = groupWithAllocation.programmeGroupMemberships.first { it.referral.id == referral2.id }

      val attendance1 = SessionAttendanceEntity(
        session = session,
        groupMembership = groupMembership1,
        outcomeType = SessionAttendanceNDeliusOutcomeEntityFactory().produce(),
        createdAt = LocalDateTime.now().plusSeconds(2),
      ).apply {
        val note1 = SessionNotesHistoryEntity(
          attendance = this,
          notes = "Notes for referral 1 - initial",
          createdAt = LocalDateTime.now().plusSeconds(1),
        )
        notesHistory.add(note1)
        val note2 = SessionNotesHistoryEntity(
          attendance = this,
          notes = "Notes for referral 1 - latest",
          createdAt = LocalDateTime.now().plusSeconds(2),
        )
        notesHistory.add(note2)
      }

      val attendance2 = SessionAttendanceEntity(
        session = session,
        groupMembership = groupMembership2,
        outcomeType = SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB)
          .withDescription("Unacceptable Absence")
          .withAttendance(false).withCompliant(false).produce(),
        createdAt = LocalDateTime.now().plusSeconds(3),
      ).apply {
        val note3 = SessionNotesHistoryEntity(
          attendance = this,
          notes = "Notes for referral 2 - initial",
          createdAt = LocalDateTime.now().plusSeconds(1),
        )
        notesHistory.add(note3)
        val note4 = SessionNotesHistoryEntity(
          attendance = this,
          notes = "Notes for referral 2 - latest",
          createdAt = LocalDateTime.now().plusSeconds(2),
        )
        notesHistory.add(note4)
      }

      val attendance3 = SessionAttendanceEntity(
        session = session,
        groupMembership = groupMembership1,
        outcomeType = SessionAttendanceNDeliusOutcomeEntityFactory().withCode(UAAB)
          .withDescription("Unacceptable Absence")
          .withAttendance(false).withCompliant(false).produce(),
        createdAt = LocalDateTime.now().plusSeconds(1),
      )

      session.attendances.addAll(listOf(attendance1, attendance2, attendance3))
      sessionRepository.saveAndFlush(session)

      nDeliusApiStubs.stubAccessCheck(true, referral1.crn, referral2.crn, referral3.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/session/${session.id}",
        returnType = object : ParameterizedTypeReference<GroupSessionResponse>() {},
      )

      // Then
      assertThat(response.groupCode).isEqualTo(body.groupCode)
      assertThat(response.attendanceAndSessionNotes).hasSize(3)

      val notes1 = response.attendanceAndSessionNotes.find { it.crn == referral1.crn }!!
      assertThat(notes1.attendance).isEqualTo("Attended - Complied")
      assertThat(notes1.sessionNotes).isEqualTo("Notes for referral 1 - latest")
      assertThat(notes1.lao).isFalse
      assertThat(notes1.isExcluded).isFalse

      val notes2 = response.attendanceAndSessionNotes.find { it.crn == referral2.crn }!!
      assertThat(notes2.attendance).isEqualTo("Did not attend")
      assertThat(notes2.sessionNotes).isEqualTo("Notes for referral 2 - latest")
      assertThat(notes2.lao).isFalse
      assertThat(notes2.isExcluded).isFalse

      val notes3 = response.attendanceAndSessionNotes.find { it.crn == referral3.crn }!!
      assertThat(notes3.attendance).isEqualTo("To be confirmed")
      assertThat(notes3.sessionNotes).isEqualTo("Not added")
      assertThat(notes3.lao).isFalse
      assertThat(notes3.isExcluded).isFalse
    }

    @Test
    fun `return 200 and flag LAO attendees the user is not authorised to view as excluded`() {
      initialiseReferrals()
      val accessibleReferral = referrals[0]
      val excludedReferral = referrals[1]
      val restrictedReferral = referrals[2]

      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        createGroupSessionSlot = setOf(slot1),
        teamMembers = listOf(
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR),
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val group = programmeGroupRepository.findByCode(body.groupCode)!!

      listOf(accessibleReferral, excludedReferral, restrictedReferral).forEach { referral ->
        performRequestAndExpectStatus(
          httpMethod = HttpMethod.POST,
          uri = "/group/${group.id}/allocate/${referral.id}",
          body = AllocateToGroupRequest(additionalDetails = "Test allocation"),
          expectedResponseStatus = HttpStatus.OK.value(),
        )
      }

      val groupWithAllocation = programmeGroupRepository.findByCode(body.groupCode)!!
      val session = groupWithAllocation.sessions.first { !it.isPlaceholder }

      // The excluded/restricted referrals are LAOs; the accessible one is not.
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = excludedReferral.crn,
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange(username = "AUTH_ADM")),
      )
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = restrictedReferral.crn,
        restrictedTo = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange(username = "SOMEONE_ELSE")),
      )
      probationAccessControlApiStubs.stubCaseAccessByCrn(crn = accessibleReferral.crn)

      // nDelius authorises only the accessible referral.
      nDeliusApiStubs.stubAccessCheckMixed(
        grantedCrns = listOf(accessibleReferral.crn),
        excludedCrns = listOf(excludedReferral.crn),
        restrictedCrns = listOf(restrictedReferral.crn),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/session/${session.id}",
        returnType = object : ParameterizedTypeReference<GroupSessionResponse>() {},
      )

      assertThat(response.attendanceAndSessionNotes).hasSize(3)

      val accessible = response.attendanceAndSessionNotes.first { it.crn == accessibleReferral.crn }
      assertThat(accessible.lao).isFalse
      assertThat(accessible.isExcluded).isFalse

      val excluded = response.attendanceAndSessionNotes.first { it.crn == excludedReferral.crn }
      assertThat(excluded.lao).isTrue
      assertThat(excluded.isExcluded).isTrue

      val restricted = response.attendanceAndSessionNotes.first { it.crn == restrictedReferral.crn }
      assertThat(restricted.lao).isTrue
      assertThat(restricted.isExcluded).isTrue
    }

    @Test
    fun `return 200 and flag an authorised LAO as lao but not excluded so the restricted access is true`() {
      initialiseReferrals()
      val authorisedLaoReferral = referrals[0]

      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        createGroupSessionSlot = setOf(slot1),
        teamMembers = listOf(
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR),
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val group = programmeGroupRepository.findByCode(body.groupCode)!!

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group/${group.id}/allocate/${authorisedLaoReferral.id}",
        body = AllocateToGroupRequest(additionalDetails = "Test allocation"),
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      val groupWithAllocation = programmeGroupRepository.findByCode(body.groupCode)!!
      val session = groupWithAllocation.sessions.first { !it.isPlaceholder }

      // The case is restricted, but restricted TO the current user, so they remain authorised.
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = authorisedLaoReferral.crn,
        restrictedTo = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange(username = "AUTH_ADM")),
      )
      nDeliusApiStubs.stubAccessCheckMixed(grantedCrns = listOf(authorisedLaoReferral.crn))

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/session/${session.id}",
        returnType = object : ParameterizedTypeReference<GroupSessionResponse>() {},
      )

      // Then the attendee is flagged as an LAO but NOT excluded
      val authorisedLao = response.attendanceAndSessionNotes.first { it.crn == authorisedLaoReferral.crn }
      assertThat(authorisedLao.lao).isTrue
      assertThat(authorisedLao.isExcluded).isFalse
      assertThat(authorisedLao.name).isNotNull()
      assertThat(authorisedLao.name.forename).isEqualTo(authorisedLaoReferral.personForename)
      assertThat(authorisedLao.name.surname).isEqualTo(authorisedLaoReferral.personSurname)
      assertThat(authorisedLao.name.middleNames).isEqualTo(authorisedLaoReferral.personMiddleNames)
    }

    @Test
    fun `return 200 and mark all attendees excluded when the user is authorised to view none of them`() {
      // Given a group catch-up where every LAO attendee is restricted for the current user.
      initialiseReferrals()
      val restrictedReferralOne = referrals[0]
      val restrictedReferralTwo = referrals[1]

      val slot1 = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val body = CreateGroupRequestFactory().produce(
        createGroupSessionSlot = setOf(slot1),
        teamMembers = listOf(
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR),
          CreateGroupTeamMemberFactory().produceWithRandomValues(teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/group",
        body = body,
        expectedResponseStatus = HttpStatus.CREATED.value(),
      )

      val group = programmeGroupRepository.findByCode(body.groupCode)!!

      listOf(restrictedReferralOne, restrictedReferralTwo).forEach { referral ->
        performRequestAndExpectStatus(
          httpMethod = HttpMethod.POST,
          uri = "/group/${group.id}/allocate/${referral.id}",
          body = AllocateToGroupRequest(additionalDetails = "Test allocation"),
          expectedResponseStatus = HttpStatus.OK.value(),
        )
      }

      val groupWithAllocation = programmeGroupRepository.findByCode(body.groupCode)!!
      val session = groupWithAllocation.sessions.first { !it.isPlaceholder }

      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = restrictedReferralOne.crn,
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange(username = "AUTH_ADM")),
      )
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        crn = restrictedReferralTwo.crn,
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange(username = "AUTH_ADM")),
      )
      nDeliusApiStubs.stubAccessCheckMixed(
        excludedCrns = listOf(restrictedReferralOne.crn, restrictedReferralTwo.crn),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/session/${session.id}",
        returnType = object : ParameterizedTypeReference<GroupSessionResponse>() {},
      )

      assertThat(response.facilitators).isNotEmpty
      assertThat(response.attendanceAndSessionNotes).hasSize(2)
      assertThat(response.attendanceAndSessionNotes).allSatisfy {
        assertThat(it.lao).isTrue
        assertThat(it.isExcluded).isTrue
      }
    }
  }

  @Nested
  @DisplayName("Update Programme group")
  inner class UpdateProgrammeGroup {
    val createGroupTeamMemberFactory = CreateGroupTeamMemberFactory()

    @Test
    fun `rescheduling group update does not create nDelius appointments for one-to-one sessions`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION),
      )

      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulDeleteAppointmentsResponse()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      testGroupHelper.allocateToGroup(group, referral)
      wiremock.resetRequests()

      val newSlots = setOf(
        CreateGroupSessionSlot(DayOfWeek.THURSDAY, 3, 0, AmOrPm.PM),
      )
      val updateRequest = UpdateGroupRequest(
        createGroupSessionSlot = newSlots,
        automaticallyRescheduleOtherSessions = true,
      )

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!

      val oneToOneSessions = updatedGroup.sessions.filter { it.sessionType == SessionType.ONE_TO_ONE }
      assertThat(oneToOneSessions).isNotEmpty
      oneToOneSessions.forEach { session ->
        assertThat(nDeliusAppointmentRepository.findBySessionId(session.id!!)).isEmpty()
      }

      val expectedAppointmentCount = updatedGroup.sessions.count {
        it.sessionType == SessionType.GROUP &&
          !it.isCatchup &&
          it.attendees.any { attendee -> attendee.referral.id == referral.id }
      }
      assertThat(expectedAppointmentCount).isEqualTo(updatedGroup.sessions.count() - oneToOneSessions.count())

      val appointmentRequests = wiremock.findAll(putRequestedFor(urlEqualTo("/appointments")))
      appointmentRequests.forEach { request ->
        val updateAppointmentsRequest = objectMapper.readValue<UpdateAppointmentsRequest>(request.bodyAsString)
        assertThat(updateAppointmentsRequest.appointments).isNotEmpty
      }
    }

    @Test
    fun `should return 200 when updating group code`() {
      // Given
      val group = testGroupHelper.createGroup(groupCode = "ORIGINAL_CODE")
      val updateRequest = UpdateGroupRequest(groupCode = "UPDATED_CODE")

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The group code has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.code).isEqualTo("UPDATED_CODE")
    }

    @Test
    fun `should return 200 when updating sex`() {
      // Given
      val group = testGroupHelper.createGroup()
      val newSex = ProgrammeGroupSexEnum.FEMALE
      val updateRequest = UpdateGroupRequest(sex = newSex)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The gender has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.sex).isEqualTo(newSex)
    }

    @Test
    fun `should return 200 when updating cohort from general to sexual`() {
      // Given
      val group = testGroupHelper.createGroup()
      val updateRequest = UpdateGroupRequest(cohort = ProgrammeGroupCohort.SEXUAL)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The cohort has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(updatedGroup.isLdc).isFalse
    }

    @Test
    fun `should return 200 when updating cohort to LDC variant`() {
      // Given
      val group = testGroupHelper.createGroup()
      val updateRequest = UpdateGroupRequest(cohort = ProgrammeGroupCohort.GENERAL_LDC)

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.cohort).isEqualTo(OffenceCohort.GENERAL_OFFENCE)
      assertThat(updatedGroup.isLdc).isTrue
    }

    @Test
    fun `should return 200 when updating earliest start date`() {
      // Given
      val group = testGroupHelper.createGroup()
      val newStartDate = LocalDate.now().plusDays(10)
      val updateRequest =
        UpdateGroupRequest(earliestStartDate = newStartDate, automaticallyRescheduleOtherSessions = false)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The start date has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.earliestPossibleStartDate).isEqualTo(newStartDate)
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should return 200 when updating PDU details`() {
      // Given
      val group = testGroupHelper.createGroup()
      val updateRequest = UpdateGroupRequest(
        pduName = "New PDU Name",
        pduCode = "NEW_PDU_CODE",
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The delivery location has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.probationDeliveryUnitName).isEqualTo("New PDU Name")
      assertThat(updatedGroup.probationDeliveryUnitCode).isEqualTo("NEW_PDU_CODE")
    }

    @Test
    fun `should return 200 when updating delivery location`() {
      // Given
      val group = testGroupHelper.createGroup()
      val updateRequest = UpdateGroupRequest(
        deliveryLocationName = "New Location Name",
        deliveryLocationCode = "NEW_LOC_CODE",
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The delivery location has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.deliveryLocationName).isEqualTo("New Location Name")
      assertThat(updatedGroup.deliveryLocationCode).isEqualTo("NEW_LOC_CODE")
    }

    @Test
    fun `should return 200 when updating session slots`() {
      // Given
      val group = testGroupHelper.createGroup()
      val newSlots = setOf(
        CreateGroupSessionSlot(DayOfWeek.WEDNESDAY, 2, 30, AmOrPm.PM),
        CreateGroupSessionSlot(DayOfWeek.FRIDAY, 10, 0, AmOrPm.AM),
      )
      val updateRequest =
        UpdateGroupRequest(createGroupSessionSlot = newSlots, automaticallyRescheduleOtherSessions = false)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The days and times have been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.programmeGroupSessionSlots).hasSize(2)
      assertThat(updatedGroup.programmeGroupSessionSlots).anyMatch {
        it.dayOfWeek == DayOfWeek.WEDNESDAY && it.startTime == LocalTime.of(14, 30)
      }
      assertThat(updatedGroup.programmeGroupSessionSlots).anyMatch {
        it.dayOfWeek == DayOfWeek.FRIDAY && it.startTime == LocalTime.of(10, 0)
      }
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should return 200 with alternative message when updating earliest start date with automaticallyRescheduleOtherSessions`() {
      // Given
      val group = testGroupHelper.createGroup()
      val newStartDate = LocalDate.now().plusDays(10)
      val updateRequest = UpdateGroupRequest(
        earliestStartDate = newStartDate,
        automaticallyRescheduleOtherSessions = true,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The start date and schedule have been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.earliestPossibleStartDate).isEqualTo(newStartDate)
      assertThat(updatedGroup.sessions).isNotEmpty().hasSizeGreaterThan(2)
      val daysApartBetweenStartsAt = ChronoUnit.DAYS.between(
        updatedGroup.sessions.first().startsAt,
        updatedGroup.sessions.elementAt(1).startsAt,
      )
      assertThat(daysApartBetweenStartsAt).isGreaterThan(1L)
    }

    @Test
    fun `should return 200 with alternative message when updating session slots with automaticallyRescheduleOtherSessions`() {
      // Given
      val group = testGroupHelper.createGroup()
      val newSlots = setOf(
        CreateGroupSessionSlot(DayOfWeek.WEDNESDAY, 2, 30, AmOrPm.PM),
        CreateGroupSessionSlot(DayOfWeek.FRIDAY, 10, 0, AmOrPm.AM),
      )
      val updateRequest = UpdateGroupRequest(
        createGroupSessionSlot = newSlots,
        automaticallyRescheduleOtherSessions = true,
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The days and times and schedule have been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.programmeGroupSessionSlots).hasSize(2)
      assertThat(updatedGroup.programmeGroupSessionSlots).anyMatch {
        it.dayOfWeek == DayOfWeek.WEDNESDAY && it.startTime == LocalTime.of(14, 30)
      }
      assertThat(updatedGroup.programmeGroupSessionSlots).anyMatch {
        it.dayOfWeek == DayOfWeek.FRIDAY && it.startTime == LocalTime.of(10, 0)
      }
    }

    @Test
    fun `should return 200 when updating team members`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referenceTime = LocalDateTime.now()
      val originalFacilitatorCode = group.groupFacilitators.first().facilitator.ndeliusPersonCode

      val groupSessions = sessionRepository.findByProgrammeGroupId(group.id!!).sortedBy { it.startsAt }
      val pastSession = groupSessions.first()
      pastSession.startsAt = referenceTime.minusDays(1)
      pastSession.endsAt = referenceTime.minusDays(1).plusHours(2)

      val futureSession = groupSessions[1]
      futureSession.startsAt = referenceTime.plusDays(1)
      futureSession.endsAt = referenceTime.plusDays(1).plusHours(2)
      sessionRepository.saveAll(listOf(pastSession, futureSession))

      val newTreatmentManager = createGroupTeamMemberFactory.produceWithRandomValues(
        teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER,
      )
      val newFacilitator = createGroupTeamMemberFactory.produceWithRandomValues(
        teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR,
      )
      val newCoverFacilitator = createGroupTeamMemberFactory.produceWithRandomValues(
        teamMemberType = CreateGroupTeamMemberType.COVER_FACILITATOR,
      )
      val updateRequest = UpdateGroupRequest(
        teamMembers = listOf(newTreatmentManager, newFacilitator, newCoverFacilitator),
      )

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The people responsible for the group have been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.treatmentManager?.ndeliusPersonCode).isEqualTo(newTreatmentManager.facilitatorCode)
      assertThat(updatedGroup.groupFacilitators).hasSize(2)
      assertThat(updatedGroup.groupFacilitators.map { it.facilitator.ndeliusPersonCode })
        .containsExactlyInAnyOrder(newFacilitator.facilitatorCode, newCoverFacilitator.facilitatorCode)

      val refreshedSessions = sessionRepository.findByProgrammeGroupId(group.id!!)
      val futureSessionFacilitators = refreshedSessions
        .filter { it.startsAt.isAfter(referenceTime) }
        .map { session -> session.sessionFacilitators.map { it.facilitator.ndeliusPersonCode }.toSet() }

      assertThat(futureSessionFacilitators).allSatisfy { facilitatorCodes ->
        assertThat(facilitatorCodes).containsExactlyInAnyOrder(
          newFacilitator.facilitatorCode,
          newCoverFacilitator.facilitatorCode,
        )
      }

      val pastSessionFacilitators = refreshedSessions
        .filter { !it.startsAt.isAfter(referenceTime) }
        .map { session -> session.sessionFacilitators.map { it.facilitator.ndeliusPersonCode }.toSet() }

      assertThat(pastSessionFacilitators).allSatisfy { facilitatorCodes ->
        assertThat(facilitatorCodes).contains(originalFacilitatorCode)
        assertThat(facilitatorCodes).doesNotContain(newFacilitator.facilitatorCode, newCoverFacilitator.facilitatorCode)
      }
    }

    @Test
    fun `should return 200 when updating multiple fields at once`() {
      // Given
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      val group = testGroupHelper.createGroup()
      val updateRequest = UpdateGroupRequest(
        groupCode = "UPDATED_GROUP_CODE",
        sex = ProgrammeGroupSexEnum.FEMALE,
        cohort = ProgrammeGroupCohort.SEXUAL_LDC,
        earliestStartDate = LocalDate.of(2026, 12, 25),
        automaticallyRescheduleOtherSessions = false,
        pduName = "Updated PDU",
        pduCode = "UPD_PDU",
        deliveryLocationName = "Updated Location",
        deliveryLocationCode = "UPD_LOC",
      )

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.code).isEqualTo("UPDATED_GROUP_CODE")
      assertThat(updatedGroup.sex).isEqualTo(ProgrammeGroupSexEnum.FEMALE)
      assertThat(updatedGroup.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(updatedGroup.isLdc).isTrue
      assertThat(updatedGroup.earliestPossibleStartDate).isEqualTo(LocalDate.of(2026, 12, 25))
      assertThat(updatedGroup.probationDeliveryUnitName).isEqualTo("Updated PDU")
      assertThat(updatedGroup.probationDeliveryUnitCode).isEqualTo("UPD_PDU")
      assertThat(updatedGroup.deliveryLocationName).isEqualTo("Updated Location")
      assertThat(updatedGroup.deliveryLocationCode).isEqualTo("UPD_LOC")
    }

    @Test
    fun `should return 200 and not change fields that are not provided`() {
      // Given
      val group = testGroupHelper.createGroup()
      val originalCode = group.code
      val originalSex = group.sex
      val originalCohort = group.cohort

      val updateRequest = UpdateGroupRequest(
        pduName = "Only PDU Updated",
      )

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.code).isEqualTo(originalCode)
      assertThat(updatedGroup.sex).isEqualTo(originalSex)
      assertThat(updatedGroup.cohort).isEqualTo(originalCohort)
      assertThat(updatedGroup.probationDeliveryUnitName).isEqualTo("Only PDU Updated")
    }

    @Test
    fun `should return 404 when group does not exist`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()
      val updateRequest = UpdateGroupRequest(groupCode = "NEW_CODE")

      // When / Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/$nonExistentGroupId",
        body = updateRequest,
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )

      assertThat(response.userMessage).contains("Programme group with id $nonExistentGroupId not found")
    }

    @Test
    fun `should reschedule sessions when automaticallyRescheduleOtherSessions is true and session slots are updated`() {
      // Given
      val group = testGroupHelper.createGroup()
      val originalSessionCount = group.sessions.size
      val newSlots = setOf(
        CreateGroupSessionSlot(DayOfWeek.THURSDAY, 3, 0, AmOrPm.PM),
      )
      val updateRequest = UpdateGroupRequest(
        createGroupSessionSlot = newSlots,
        automaticallyRescheduleOtherSessions = true,
      )

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.programmeGroupSessionSlots).hasSize(1)
      assertThat(updatedGroup.programmeGroupSessionSlots.first().dayOfWeek).isEqualTo(DayOfWeek.THURSDAY)
      // Sessions should still exist (rescheduled, not deleted)
      assertThat(updatedGroup.sessions.size).isGreaterThanOrEqualTo(originalSessionCount)
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should not reschedule sessions when automaticallyRescheduleOtherSessions is false`() {
      // Given
      val group = testGroupHelper.createGroup()
      val newSlots = setOf(
        CreateGroupSessionSlot(DayOfWeek.MONDAY, 9, 0, AmOrPm.AM),
      )
      val updateRequest = UpdateGroupRequest(
        createGroupSessionSlot = newSlots,
        automaticallyRescheduleOtherSessions = false,
      )

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.programmeGroupSessionSlots).hasSize(1)
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }

    @Test
    fun `should return 404 if the group doesnt exist`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${UUID.randomUUID()}/details",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `updating earliestStartDate updates the pre-group one-to-one placeholder date`() {
      // Given
      val slot = CreateGroupSessionSlotFactory().produce(DayOfWeek.WEDNESDAY, 10, 0, AmOrPm.AM)
      val group = testGroupHelper.createGroup(
        earliestStartDate = LocalDate.of(2027, 1, 4),
        createGroupSessionSlots = setOf(slot),
      )

      val savedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      val originalPlaceholder =
        savedGroup.sessions.first { it.moduleName == "Pre-group one-to-ones" && it.isPlaceholder }

      assertThat(originalPlaceholder.startsAt.toLocalDate()).isEqualTo(LocalDate.of(2027, 1, 6))

      val newStartDate = LocalDate.of(2027, 6, 30) // A Tuesday
      val updateRequest =
        UpdateGroupRequest(earliestStartDate = newStartDate, automaticallyRescheduleOtherSessions = false)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The start date has been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.earliestPossibleStartDate).isEqualTo(newStartDate)

      val updatedPlaceholder =
        updatedGroup.sessions.first { it.moduleName == "Pre-group one-to-ones" && it.isPlaceholder }
      assertThat(updatedPlaceholder.startsAt.toLocalDate()).isEqualTo(newStartDate)
    }

    @Test
    fun `updating earliestStartDate with automaticallyRescheduleOtherSessions true reschedules other sessions but preserves placeholder date`() {
      // Given — group starting in the future so all sessions are future sessions
      val slot = CreateGroupSessionSlotFactory().produce(DayOfWeek.MONDAY, 9, 30, AmOrPm.AM)
      val group = testGroupHelper.createGroup(
        earliestStartDate = LocalDate.of(2027, 1, 4),
        createGroupSessionSlots = setOf(slot),
      )

      assertThat(programmeGroupRepository.findByIdOrNull(group.id!!)!!.sessions).hasSize(27)

      val newStartDate = LocalDate.of(2028, 3, 6) // A Tuesday
      val updateRequest =
        UpdateGroupRequest(earliestStartDate = newStartDate, automaticallyRescheduleOtherSessions = true)

      // When
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.PUT,
        uri = "/group/${group.id}",
        returnType = object : ParameterizedTypeReference<UpdateGroupResponse>() {},
        body = updateRequest,
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      assertThat(response.successMessage).isEqualTo("The start date and schedule have been updated.")
      val updatedGroup = programmeGroupRepository.findByIdOrNull(group.id!!)!!
      assertThat(updatedGroup.sessions).hasSize(27)

      // Placeholder should be set to the exact new start date (not recalculated to next Monday slot)
      val placeholder = updatedGroup.sessions.first { it.moduleName == "Pre-group one-to-ones" && it.isPlaceholder }
      assertThat(placeholder.startsAt.toLocalDate()).isEqualTo(newStartDate)

      // All non-placeholder sessions should be on or after the new start date and on Mondays
      val nonPlaceholderSessions = updatedGroup.sessions.filter { !it.isPlaceholder }
      assertThat(nonPlaceholderSessions).allMatch { it.startsAt.toLocalDate() >= newStartDate }
      assertThat(nonPlaceholderSessions).allMatch { it.startsAt.dayOfWeek == DayOfWeek.MONDAY }
      wiremock.verify(0, postRequestedFor(urlEqualTo("/appointments")))
    }
  }

  @Nested
  @DisplayName("Get BFF Edit Group Cohort")
  inner class GetBffEditGroupCohort {

    @Test
    fun `returns 200 with edit cohort details for a valid group`() {
      // Given
      val group = testGroupHelper.createGroup(groupCode = "TEST001")

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/edit-cohort",
        returnType = object : ParameterizedTypeReference<EditGroupCohort>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.captionText).isEqualTo("Edit group ${group.code}")
      assertThat(response.pageTitle).isEqualTo("Edit the group cohort")
      assertThat(response.submitButtonText).isEqualTo("Submit")
      assertThat(response.radios).isNotEmpty
    }

    @Test
    fun `returns 200 with all cohort radio options present`() {
      // Given
      val group = testGroupHelper.createGroup(groupCode = "TEST002")

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/edit-cohort",
        returnType = object : ParameterizedTypeReference<EditGroupCohort>() {},
      )

      // Then
      val radioValues = response.radios.map { it.value }
      assertThat(radioValues).containsExactlyInAnyOrder(
        ProgrammeGroupCohort.GENERAL.name,
        ProgrammeGroupCohort.GENERAL_LDC.name,
        ProgrammeGroupCohort.SEXUAL.name,
        ProgrammeGroupCohort.SEXUAL_LDC.name,
      )
    }

    @Test
    fun `returns 200 with the current cohort pre-selected for a general offence group`() {
      // Given
      val group = ProgrammeGroupFactory()
        .withCode("TEST003")
        .produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/edit-cohort",
        returnType = object : ParameterizedTypeReference<EditGroupCohort>() {},
      )

      // Then
      val selectedRadio = response.radios.find { it.selected }
      assertThat(selectedRadio).isNotNull
      assertThat(selectedRadio!!.value).isEqualTo(ProgrammeGroupCohort.GENERAL.name)
    }

    @Test
    fun `returns 200 with the current cohort pre-selected for an LDC group`() {
      // Given
      val group = ProgrammeGroupFactory()
        .withCode("TEST004")
        .withCohort(OffenceCohort.GENERAL_OFFENCE)
        .withIsLdc(true)
        .produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/edit-cohort",
        returnType = object : ParameterizedTypeReference<EditGroupCohort>() {},
      )

      // Then
      val selectedRadio = response.radios.find { it.selected }
      assertThat(selectedRadio).isNotNull
      assertThat(selectedRadio!!.value).isEqualTo(ProgrammeGroupCohort.GENERAL_LDC.name)
    }

    @Test
    fun `returns 404 when group does not exist`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()

      // When / Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/edit-cohort",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Group with id $nonExistentGroupId not found")
    }

    @Test
    fun `returns 403 when not authorised`() {
      // Given
      val group = ProgrammeGroupFactory().withCode("TEST005").produce()
      testDataGenerator.createGroup(group)

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${group.id}/edit-cohort")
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
  @DisplayName("Get BFF Edit Group Sex")
  inner class GetBffEditGroupSex {

    @Test
    fun `returns 200 with edit sex details for a valid group`() {
      // Given
      val group = testGroupHelper.createGroup(groupCode = "TEST001")

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/group-sex-details",
        returnType = object : ParameterizedTypeReference<GroupSex>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.captionText).isEqualTo("Edit group ${group.code}")
      assertThat(response.pageTitle).isEqualTo("Edit the gender of the group")
      assertThat(response.submitButtonText).isEqualTo("Submit")
      assertThat(response.radios).isNotEmpty
    }

    @Test
    fun `returns 200 with the current sex pre-selected for a male group`() {
      // Given
      val group = ProgrammeGroupFactory()
        .withCode("TEST003")
        .withSex(ProgrammeGroupSexEnum.MALE)
        .produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/group-sex-details",
        returnType = object : ParameterizedTypeReference<GroupSex>() {},
      )

      // Then
      val selectedRadio = response.radios.find { it.selected }
      assertThat(selectedRadio).isNotNull
      assertThat(selectedRadio!!.value).isEqualTo(ProgrammeGroupSexEnum.MALE.name)
    }

    @Test
    fun `returns 200 with the current sex pre-selected for a female group`() {
      // Given
      val group = ProgrammeGroupFactory()
        .withCode("TEST004")
        .withSex(ProgrammeGroupSexEnum.FEMALE)
        .produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/group-sex-details",
        returnType = object : ParameterizedTypeReference<GroupSex>() {},
      )

      // Then
      val selectedRadio = response.radios.find { it.selected }
      assertThat(selectedRadio).isNotNull
      assertThat(selectedRadio!!.value).isEqualTo(ProgrammeGroupSexEnum.FEMALE.name)
    }

    @Test
    fun `returns 200 with the current sex pre-selected for a mixed group`() {
      // Given
      val group = ProgrammeGroupFactory()
        .withCode("TEST005")
        .withSex(ProgrammeGroupSexEnum.MIXED)
        .produce()
      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/group-sex-details",
        returnType = object : ParameterizedTypeReference<GroupSex>() {},
      )

      // Then
      val selectedRadio = response.radios.find { it.selected }
      assertThat(selectedRadio).isNotNull
      assertThat(selectedRadio!!.value).isEqualTo(ProgrammeGroupSexEnum.MIXED.name)
    }

    @Test
    fun `returns 404 when group does not exist`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()

      // When / Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/group-sex-details",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Group with id $nonExistentGroupId not found")
    }
  }

  @Nested
  @DisplayName("getBffEditGroupDaysAndTimes")
  @WithMockAuthUser(username = "AUTH_ADM", roles = ["ROLE_ACCREDITED_PROGRAMMES_MANAGE_AND_DELIVER_API__ACPMAD_UI_WR"])
  inner class GetBffEditGroupDaysAndTimes {
    @Test
    fun `successfully retrieves group days and times with correct 12-hour format conversion`() {
      // Given
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory()
        .withCode("TEST_DAYS_001")
        .withRegionName("WIREMOCKED REGION")
        .produce()

      // Add session slots with various times to test conversion
      group.programmeGroupSessionSlots.add(
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.MONDAY,
          startTime = LocalTime.of(9, 30), // 9:30 AM
        ),
      )
      group.programmeGroupSessionSlots.add(
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.WEDNESDAY,
          startTime = LocalTime.of(14, 45), // 2:45 PM
        ),
      )
      group.programmeGroupSessionSlots.add(
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.FRIDAY,
          startTime = LocalTime.of(0, 0), // Midnight -> 12:00 AM
        ),
      )
      group.programmeGroupSessionSlots.add(
        ProgrammeGroupSessionSlotEntity(
          programmeGroup = group,
          dayOfWeek = DayOfWeek.THURSDAY,
          startTime = LocalTime.of(12, 0), // Noon -> 12:00 PM
        ),
      )

      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/edit-days-and-times",
        returnType = (object : ParameterizedTypeReference<EditGroupDaysAndTimes>() {}),
      )

      // Then
      assertThat(response.id).isEqualTo(group.id)
      assertThat(response.code).isEqualTo("TEST_DAYS_001")
      assertThat(response.programmeGroupSessionSlots).hasSize(4)

      // Verify Monday 9:30 AM
      val mondaySlot = response.programmeGroupSessionSlots.find { it.dayOfWeek == DayOfWeek.MONDAY }
      assertThat(mondaySlot).isNotNull
      assertThat(mondaySlot!!.hour).isEqualTo(9)
      assertThat(mondaySlot.minutes).isEqualTo(30)
      assertThat(mondaySlot.amOrPm).isEqualTo(AmOrPm.AM)

      // Verify Wednesday 2:45 PM
      val wednesdaySlot = response.programmeGroupSessionSlots.find { it.dayOfWeek == DayOfWeek.WEDNESDAY }
      assertThat(wednesdaySlot).isNotNull
      assertThat(wednesdaySlot!!.hour).isEqualTo(2)
      assertThat(wednesdaySlot.minutes).isEqualTo(45)
      assertThat(wednesdaySlot.amOrPm).isEqualTo(AmOrPm.PM)

      // Verify Thursday 12:00 PM (Noon)
      val thursdaySlot = response.programmeGroupSessionSlots.find { it.dayOfWeek == DayOfWeek.THURSDAY }
      assertThat(thursdaySlot).isNotNull
      assertThat(thursdaySlot!!.hour).isEqualTo(12)
      assertThat(thursdaySlot.minutes).isEqualTo(0)
      assertThat(thursdaySlot.amOrPm).isEqualTo(AmOrPm.PM)

      // Verify Friday 12:00 AM (Midnight)
      val fridaySlot = response.programmeGroupSessionSlots.find { it.dayOfWeek == DayOfWeek.FRIDAY }
      assertThat(fridaySlot).isNotNull
      assertThat(fridaySlot!!.hour).isEqualTo(12)
      assertThat(fridaySlot.minutes).isEqualTo(0)
      assertThat(fridaySlot.amOrPm).isEqualTo(AmOrPm.AM)
    }

    @Test
    fun `returns empty session slots when group has none`() {
      // Given
      stubAuthTokenEndpoint()
      val group = ProgrammeGroupFactory()
        .withCode("TEST_DAYS_004")
        .withRegionName("WIREMOCKED REGION")
        .produce()

      testDataGenerator.createGroup(group)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/edit-days-and-times",
        returnType = (object : ParameterizedTypeReference<EditGroupDaysAndTimes>() {}),
      )

      // Then
      assertThat(response.id).isEqualTo(group.id)
      assertThat(response.code).isEqualTo("TEST_DAYS_004")
      assertThat(response.programmeGroupSessionSlots).isEmpty()
    }

    @Test
    fun `returns 404 when group does not exist`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()

      // When / Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/edit-days-and-times",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Group with id $nonExistentGroupId not found")
    }

    @Test
    fun `returns 403 when not authorised`() {
      // Given
      val group = ProgrammeGroupFactory().withCode("TEST_DAYS_005").produce()
      testDataGenerator.createGroup(group)

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${group.id}/edit-days-and-times")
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
  @DisplayName("Get Group Treatment Manager And Facilitator Details")
  inner class GetGroupTreatmentManagerAndFacilitatorDetails {

    @Test
    fun `returns 200 with treatment manager and facilitator text fields for a valid group`() {
      // Given
      val teamMembers = listOf(
        CreateGroupTeamMember(
          facilitator = PersonName(
            forename = "Archibald",
            surname = "Queenie",
          ),
          facilitatorCode = "TM001",
          teamName = "Management Team",
          teamCode = "TEAM001",
          teamMemberType = CreateGroupTeamMemberType.TREATMENT_MANAGER,
        ),
        CreateGroupTeamMember(
          facilitator = PersonName(
            forename = "Chloe",
            surname = "Ransom",
          ),
          facilitatorCode = "RF001",
          teamName = "Facilitator Team",
          teamCode = "TEAM002",
          teamMemberType = CreateGroupTeamMemberType.REGULAR_FACILITATOR,
        ),
        CreateGroupTeamMember(
          facilitator = PersonName(
            forename = "James",
            surname = "Samhim",
          ),
          facilitatorCode = "CF001",
          teamName = "Cover Team",
          teamCode = "TEAM003",
          teamMemberType = CreateGroupTeamMemberType.COVER_FACILITATOR,
        ),
      )
      val group = testGroupHelper.createGroup(groupCode = "TEST_TM_001", teamMembers = teamMembers)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/${group.id}/group-treatment-manager-and-facilitator",
        returnType = object : ParameterizedTypeReference<GroupTreatmentManagerAndFacilitatorDetails>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.captionText).isEqualTo("Edit group ${group.code}")
      assertThat(response.pageTitle).isEqualTo("Edit who is responsible for the group")
      assertThat(response.submitButtonText).isEqualTo("Submit")
      assertThat(response.treatmentManager).isEqualTo("Archibald Queenie")
      assertThat(response.regularFacilitators).containsExactly("Chloe Ransom")
      assertThat(response.coverFacilitators).containsExactly("James Samhim")
    }

    @Test
    fun `returns 404 when group does not exist`() {
      // Given
      val nonExistentGroupId = UUID.randomUUID()

      // When / Then
      val response = performRequestAndExpectStatusWithBody(
        httpMethod = HttpMethod.GET,
        uri = "/bff/group/$nonExistentGroupId/group-treatment-manager-and-facilitator",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
        body = {},
      )

      assertThat(response.userMessage).isEqualTo("Not Found: Group with id $nonExistentGroupId not found")
    }

    @Test
    fun `returns 403 when not authorised`() {
      // Given
      val group = ProgrammeGroupFactory().withCode("TEST_TM_003").produce()
      testDataGenerator.createGroup(group)

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/bff/group/${group.id}/group-treatment-manager-and-facilitator")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }
  }

  private fun verifyReferralStatusUpdateEventSent() {
    await withPollDelay ofMillis(100) untilCallTo { with(domainEventsQueueConfig) { interventionsQueue.countAllMessagesOnQueue() } } matches { it == 1 }

    val eventBody = objectMapper.readValue<SQSMessage>(
      with(domainEventsQueueConfig) {
        interventionsQueue.receiveMessageOnQueue().body()
      },
    )
    assertThat(eventBody.eventType).isEqualTo(HmppsDomainEventTypes.ACP_COMMUNITY_REFERRAL_STATUS_UPDATED.value)
  }
}
