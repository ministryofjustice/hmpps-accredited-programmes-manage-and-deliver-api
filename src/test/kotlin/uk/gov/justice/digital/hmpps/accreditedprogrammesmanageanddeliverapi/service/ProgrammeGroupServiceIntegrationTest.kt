package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.data.domain.Pageable
import org.springframework.data.repository.findByIdOrNull
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AmOrPm
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupScheduleOverviewSession
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ProgrammeGroupCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.CreateGroupTeamMemberType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.GroupPageByRegionTab
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.ProgrammeGroupSexEnum
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.ProgrammeGroupSexEnum.MALE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CodeDescription
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeam
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeams
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.NotFoundException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ModuleSessionTemplateEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupFacilitatorEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupMembershipEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupSessionSlotEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.UserRegionOverrideEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.latestByCreatedAt
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.FacilitatorType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.AFTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.ATTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.UAAB
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.FacilitatorEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceNDeliusOutcomeEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupRequestFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupSessionSlotFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.CreateGroupTeamMemberFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.SessionFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.PROGRAMME_COMPLETE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ModuleRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ModuleSessionTemplateRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceOutcomeTypeRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.UserRegionOverrideRepository
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import java.util.UUID

class ProgrammeGroupServiceIntegrationTest : IntegrationTestBase() {

  // Real Building Choices session templates seeded by Flyway
  private companion object {
    val PRE_GROUP_TEMPLATE_ID: UUID = UUID.fromString("1bcaf371-e624-4034-a13b-5ae2e9921bd4")
    val BIAT1_TEMPLATE_ID: UUID = UUID.fromString("d697eb19-5b8d-4455-c4e5-30172a3b4c5d")
    val BIAT3_TEMPLATE_ID: UUID = UUID.fromString("f8b90d3b-7daf-4677-e607-50172a3b4c5d")
    val PPR_TEMPLATE_ID: UUID = UUID.fromString("fb60da35-7de1-4d25-a03d-6ff2c9baec3f")
  }

  @Autowired
  private lateinit var service: ProgrammeGroupService

  @Autowired
  private lateinit var programmeGroupRepository: ProgrammeGroupRepository

  @Autowired
  private lateinit var moduleSessionTemplateRepository: ModuleSessionTemplateRepository

  @Autowired
  private lateinit var moduleRepository: ModuleRepository

  @Autowired
  private lateinit var referralStatusDescriptionRepository: ReferralStatusDescriptionRepository

  @Autowired
  private lateinit var sessionAttendanceOutcomeTypeRepository: SessionAttendanceOutcomeTypeRepository

  @Autowired
  private lateinit var userRegionOverrideRepository: UserRegionOverrideRepository

  @Nested
  @DisplayName("getProgrammeGroupsForRegion")
  inner class GetProgrammeGroupsForRegion {
    val pageable: Pageable = Pageable.ofSize(10)

    @BeforeEach
    fun setup() {
      nDeliusApiStubs.clearAllStubs()
      govUkApiStubs.stubBankHolidaysResponse()

      stubAuthTokenEndpoint()

      // Given
      nDeliusApiStubs.stubUserTeamsResponse(
        "the_username",
        NDeliusUserTeams(
          listOf(
            NDeliusUserTeam(
              code = "the_code",
              "The Team Description",
              pdu = CodeDescription("PDU_CODE", "PDU Description"),
              region = CodeDescription("REGION_CODE", "Region Description"),
            ),
          ),
        ),
      )

      testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(ProgrammeGroupSexEnum.MALE)
          .withCode("THE_GROUP_CODE")
          .withProbationDeliveryUnit("PDU Description", "PDU_CODE")
          .withDeliveryLocation("Location One", "LOC_ONE")
          .withRegionName("Region Description")
          .withEarliestStartDate(LocalDate.now().plusDays(1))
          .produce(),
      )

      testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(ProgrammeGroupSexEnum.FEMALE)
          .withCode("GROUP_TWO_CODE")
          .withProbationDeliveryUnit("Another PDU Description", "ANOTHER_PDU_CODE")
          .withDeliveryLocation("Location Two", "LOC_TWO")
          .withRegionName("Region Description")
          .withEarliestStartDate(LocalDate.now().plusDays(1))
          .produce(),
      )

      testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(ProgrammeGroupSexEnum.MALE)
          .withCode("GROUP_THREE_CODE")
          .withProbationDeliveryUnit("PDU Description", "PDU_CODE")
          .withRegionName("Region Description")
          .withEarliestStartDate(LocalDate.now().plusDays(1))
          .produce(),
      )

      testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(ProgrammeGroupSexEnum.MALE)
          .withCode("GROUP_FOUR_CODE")
          .withRegionName("Another Region")
          .produce(),
      )

      testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withCode("THE_FEMALE_GROUP_CODE")
          .withSex(ProgrammeGroupSexEnum.FEMALE)
          .withRegionName("Region Description")
          .withEarliestStartDate(LocalDate.now().plusDays(1))
          .produce(),
      )

      testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withCode("GROUP_SIX_CODE")
          .withSex(ProgrammeGroupSexEnum.FEMALE)
          .withRegionName("Another Region")
          .produce(),
      )
    }

    @AfterEach
    fun tearDown() {
      testDataCleaner.cleanAllTables()
    }

    @Test
    fun `Throwing an error if the User is not part of any teams`() {
      // Given
      nDeliusApiStubs.stubUserTeamsResponse(
        "the_username",
        NDeliusUserTeams(
          emptyList(),
        ),
      )

      // When
      val exception = assertThrows<NotFoundException> {
        service.getProgrammeGroupsForRegion(
          pageable,
          groupCode = null,
          pdus = null,
          deliveryLocations = null,
          cohort = null,
          sex = null,
          selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
          username = "the_username",
        )
      }

      assertThat(exception).hasMessageContaining("Cannot find any regions (or teams) for user the_username")
    }

    @ParameterizedTest
    @CsvSource(
      delimiter = '|',
      value = [
        "MALE | THE_GROUP_CODE;GROUP_THREE_CODE",
        "FEMALE | GROUP_TWO_CODE;THE_FEMALE_GROUP_CODE",
      ],
    )
    fun `Returning the ProgrammeGroups for a Region`(sex: String, expectedCodes: String) {
      // When
      val programmeGroups = service.getProgrammeGroupsForRegion(
        pageable = Pageable.ofSize(10),
        groupCode = null,
        pdus = null,
        deliveryLocations = null,
        cohort = null,
        sex = listOf(sex),
        selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
        username = "the_username",
      )

      // Then
      assertThat(programmeGroups.pagedGroupData.totalElements).isEqualTo(2)
      assertThat(programmeGroups.pagedGroupData.map { it.code })
        .containsExactlyInAnyOrderElementsOf(expectedCodes.split(";"))
      // Scenario 1: pdu not specified - should return all unique PDU names
      assertThat(programmeGroups.probationDeliveryUnitNames).containsExactlyInAnyOrder(
        "PDU Description",
        "Another PDU Description",
        "Test PDU 1",
      )
      // deliveryLocationNames should be null when pdu is not specified
      assertThat(programmeGroups.deliveryLocationNames).isNull()
    }

    @ParameterizedTest
    @CsvSource(
      delimiter = '|',
      value = [
        "MALE | THE_GROUP_CODE;GROUP_THREE_CODE;GROUP_FOUR_CODE",
        "FEMALE | GROUP_TWO_CODE;THE_FEMALE_GROUP_CODE;GROUP_SIX_CODE",
      ],
    )
    fun `Returning the ProgrammeGroups for all effective regions including manual overrides`(
      sex: String,
      expectedCodes: String,
    ) {
      // Given
      userRegionOverrideRepository.save(
        UserRegionOverrideEntity(
          username = "the_username",
          regionName = "Another Region",
          createdAt = LocalDateTime.now(),
          createdBy = "AUTH_ADM",
        ),
      )

      // When
      val programmeGroups = service.getProgrammeGroupsForRegion(
        pageable = Pageable.ofSize(10),
        groupCode = null,
        pdus = null,
        deliveryLocations = null,
        cohort = null,
        sex = listOf(sex),
        selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
        username = "the_username",
      )

      // Then
      assertThat(programmeGroups.pagedGroupData.totalElements).isEqualTo(3)
      assertThat(programmeGroups.pagedGroupData.map { it.code })
        .containsExactlyInAnyOrderElementsOf(expectedCodes.split(";"))
    }

    @ParameterizedTest
    @CsvSource(
      delimiter = '|',
      value = [
        "MALE | THE_GROUP_CODE;GROUP_THREE_CODE",
        "FEMALE | GROUP_TWO_CODE;THE_FEMALE_GROUP_CODE",
      ],
    )
    fun `Returning ProgrammeGroups when nDelius has no teams but manual override exists`(
      sex: String,
      expectedCodes: String,
    ) {
      // Given
      nDeliusApiStubs.stubUserTeamsResponse("the_username", NDeliusUserTeams(emptyList()))
      userRegionOverrideRepository.save(
        UserRegionOverrideEntity(
          username = "the_username",
          regionName = "Region Description",
          createdAt = LocalDateTime.now(),
          createdBy = "AUTH_ADM",
        ),
      )

      // When
      val programmeGroups = service.getProgrammeGroupsForRegion(
        pageable = Pageable.ofSize(10),
        groupCode = null,
        pdus = null,
        deliveryLocations = null,
        cohort = null,
        sex = listOf(sex),
        selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
        username = "the_username",
      )

      // Then
      assertThat(programmeGroups.pagedGroupData.totalElements).isEqualTo(2)
      assertThat(programmeGroups.pagedGroupData.map { it.code })
        .containsExactlyInAnyOrderElementsOf(expectedCodes.split(";"))
    }

    @Test
    fun `Partial matching the group code`() {
      // When
      val programmeGroups = service.getProgrammeGroupsForRegion(
        pageable = Pageable.ofSize(10),
        groupCode = "THE_G",
        pdus = null,
        deliveryLocations = null,
        cohort = null,
        sex = null,
        selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
        username = "the_username",
      )

      // Then
      assertThat(programmeGroups.pagedGroupData.totalElements).isEqualTo(1)
      assertThat(programmeGroups.pagedGroupData.first().code).isEqualTo("THE_GROUP_CODE")
    }

    @ParameterizedTest
    @CsvSource(
      delimiter = '|',
      value = [
        "MALE | PDU Description | THE_GROUP_CODE;GROUP_THREE_CODE | Location One;Delivery Location 1",
        "FEMALE | Another PDU Description | GROUP_TWO_CODE | Location Two",
      ],
    )
    fun `Returns unique delivery locations when pdu is specified`(
      sex: String,
      pdu: String,
      expectedCodes: String,
      expectedLocations: String,
    ) {
      // When - filtering by specific PDU
      val programmeGroups = service.getProgrammeGroupsForRegion(
        pageable = Pageable.ofSize(10),
        groupCode = null,
        pdus = listOf(pdu),
        deliveryLocations = null,
        cohort = null,
        sex = listOf(sex),
        selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
        username = "the_username",
      )

      // Then
      val expected = expectedCodes.split(";")
      assertThat(programmeGroups.pagedGroupData.totalElements).isEqualTo(expected.size.toLong())
      assertThat(programmeGroups.pagedGroupData.map { it.code }).containsExactlyInAnyOrderElementsOf(expected)
      assertThat(programmeGroups.probationDeliveryUnitNames).containsExactly(
        "Another PDU Description",
        "PDU Description",
        "Test PDU 1",
      )
      assertThat(programmeGroups.deliveryLocationNames)
        .containsExactlyInAnyOrderElementsOf(expectedLocations.split(";"))
    }

    @ParameterizedTest
    @EnumSource(value = ProgrammeGroupSexEnum::class, names = ["MALE", "FEMALE"])
    fun `NOT_STARTED_OR_IN_PROGRESS should return groups that have at least one referral without Programme complete status`(
      sex: ProgrammeGroupSexEnum,
    ) {
      // Given a group that has all referrals completed (should be in COMPLETE tab)
      val completedGroup = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(sex)
          .withCode("COMPLETED_GROUP")
          .withRegionName("Region Description")
          .withEarliestStartDate(LocalDate.now().minusDays(10))
          .withDeletedAt(LocalDateTime.now())
          .produce(),
      )
      val referral1 = testDataGenerator.createReferral(personForename = "Person", personSurname = "1", crn = "CRN1")
      val statusComplete = referralStatusDescriptionRepository.findByReferralStatusType(PROGRAMME_COMPLETE)!!
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory()
          .produce(
            referral = referral1,
            referralStatusDescription = statusComplete,
          ),
      )
      val memberships = testDataGenerator.allocateReferralsToGroup(listOf(referral1), completedGroup)

      // Setup post-programme review attendance to make it "complete"
      val template = testDataGenerator.createAccreditedProgrammeTemplate("Template")
      val module = testDataGenerator.createModule(template, "post-programme review", 1)
      val moduleSessionTemplate = testDataGenerator.createModuleSessionTemplate(
        module = module,
        name = "Post Programme Session",
        sessionNumber = 1,
      )
      val session = testDataGenerator.createSession(
        SessionFactory(programmeGroup = completedGroup, moduleSessionTemplate = moduleSessionTemplate).produce(),
      )
      val outcome = sessionAttendanceOutcomeTypeRepository.findByCode(SessionAttendanceNDeliusCode.ATTC)
        ?: testDataGenerator.createSessionAttendanceOutcome(
          SessionAttendanceNDeliusOutcomeEntityFactory().withCode(SessionAttendanceNDeliusCode.ATTC).produce(),
        )
      testDataGenerator.createSessionAttendance(
        SessionAttendanceEntity(
          session = session,
          groupMembership = memberships.first(),
          outcomeType = outcome,
        ),
      )

      // Given a group that has one completed and one not completed referral (should be in NOT_STARTED_OR_IN_PROGRESS tab)
      val partiallyCompletedGroup = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(sex)
          .withCode("PARTIALLY_COMPLETED_GROUP")
          .withRegionName("Region Description")
          .withEarliestStartDate(LocalDate.now().minusDays(10))
          .produce(),
      )
      val referral2 =
        testDataGenerator.createReferral(personForename = "Person", personSurname = "2", crn = "CRN2") // Completed
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory()
          .produce(
            referral = referral2,
            referralStatusDescription = statusComplete,
          ),
      )
      val referral3 =
        testDataGenerator.createReferral(personForename = "Person", personSurname = "3", crn = "CRN3") // Not completed
      testDataGenerator.allocateReferralsToGroup(listOf(referral2, referral3), partiallyCompletedGroup)

      // When
      val programmeGroups = service.getProgrammeGroupsForRegion(
        pageable = Pageable.ofSize(10),
        groupCode = null,
        pdus = null,
        deliveryLocations = null,
        cohort = null,
        sex = listOf(sex.name),
        selectedTab = GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
        username = "the_username",
      )

      // Then
      assertThat(programmeGroups.pagedGroupData.map { it.code }).contains("PARTIALLY_COMPLETED_GROUP")
      assertThat(programmeGroups.pagedGroupData.map { it.code }).doesNotContain("COMPLETED_GROUP")
    }

    @ParameterizedTest
    @EnumSource(value = ProgrammeGroupSexEnum::class, names = ["MALE", "FEMALE"])
    fun `COMPLETE should include a group where every active member completed and a member was removed early without completing`(
      sex: ProgrammeGroupSexEnum,
    ) {
      val group = createStartedGroup("COMPLETED_WITH_DROPOUT", sex)

      val completer =
        createReferralWithProgrammeCompleteStatus(personForename = "Completer", personSurname = "", crn = "CRN_C")
      val completerMembership =
        testDataGenerator.allocateReferralsToGroup(listOf(completer), group, deletedAt = LocalDateTime.now()).first()
      createAttendedPostProgrammeReview(group, completerMembership)

      val dropout = testDataGenerator.createReferral(personForename = "Dropout", personSurname = "One", crn = "CRN_D")
      testDataGenerator.allocateReferralsToGroup(listOf(dropout), group, deletedAt = LocalDateTime.now())

      assertThat(groupCodesForTab(GroupPageByRegionTab.COMPLETE, sex)).contains("COMPLETED_WITH_DROPOUT")
      assertThat(
        groupCodesForTab(
          GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
          sex,
        ),
      ).doesNotContain("COMPLETED_WITH_DROPOUT")
    }

    @ParameterizedTest
    @EnumSource(value = ProgrammeGroupSexEnum::class, names = ["MALE", "FEMALE"])
    fun `a group where every member was removed early without completing is not complete`(sex: ProgrammeGroupSexEnum) {
      val group = createStartedGroup("ALL_DROPOUTS", sex)
      val referralOne =
        testDataGenerator.createReferral(personForename = "Dropout", personSurname = "One", crn = "CRN_D1")
      val referralTwo =
        testDataGenerator.createReferral(personForename = "Dropout", personSurname = "Two", crn = "CRN_D2")
      testDataGenerator.allocateReferralsToGroup(
        listOf(referralOne, referralTwo),
        group,
        deletedAt = LocalDateTime.now(),
      )

      assertThat(groupCodesForTab(GroupPageByRegionTab.COMPLETE, sex)).doesNotContain("ALL_DROPOUTS")
      assertThat(groupCodesForTab(GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS, sex)).contains("ALL_DROPOUTS")
    }

    @ParameterizedTest
    @EnumSource(value = ProgrammeGroupSexEnum::class, names = ["MALE", "FEMALE"])
    fun `a group is not complete while a member is still active and working through the programme`(sex: ProgrammeGroupSexEnum) {
      val group = createStartedGroup("PARTIALLY_ACTIVE", sex)

      val completer =
        createReferralWithProgrammeCompleteStatus(personForename = "Completer", personSurname = "", crn = "CRN_PC")
      val completerMembership =
        testDataGenerator.allocateReferralsToGroup(listOf(completer), group, deletedAt = LocalDateTime.now()).first()
      createAttendedPostProgrammeReview(group, completerMembership)

      val inProgress =
        testDataGenerator.createReferral(personForename = "In", personSurname = "Progress", crn = "CRN_IP")
      testDataGenerator.allocateReferralsToGroup(listOf(inProgress), group)

      assertThat(groupCodesForTab(GroupPageByRegionTab.COMPLETE, sex)).doesNotContain("PARTIALLY_ACTIVE")
      assertThat(groupCodesForTab(GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS, sex)).contains("PARTIALLY_ACTIVE")
    }

    @ParameterizedTest
    @EnumSource(value = ProgrammeGroupSexEnum::class, names = ["MALE", "FEMALE"])
    fun `a group is not complete when a member's only post-programme review attendance belongs to a different group`(sex: ProgrammeGroupSexEnum) {
      val group = createStartedGroup("GROUP_AWAITING_COMPLETION", sex)
      val otherGroup = createStartedGroup("GROUP_WITH_THE_REVIEW", sex)

      val referral =
        createReferralWithProgrammeCompleteStatus(personForename = "Cross", personSurname = "Group", crn = "CRN_XG")
      val membership =
        testDataGenerator.allocateReferralsToGroup(listOf(referral), group, deletedAt = LocalDateTime.now()).first()

      val template = testDataGenerator.createAccreditedProgrammeTemplate("Template GROUP_WITH_THE_REVIEW")
      val module = testDataGenerator.createModule(template, "post-programme review", 1)
      val moduleSessionTemplate = testDataGenerator.createModuleSessionTemplate(
        module = module,
        name = "Post Programme Session",
        sessionNumber = 1,
      )
      val otherGroupSession = testDataGenerator.createSession(
        SessionFactory(programmeGroup = otherGroup, moduleSessionTemplate = moduleSessionTemplate).produce(),
      )
      testDataGenerator.createSessionAttendance(
        SessionAttendanceEntity(
          session = otherGroupSession,
          groupMembership = membership,
          outcomeType = attendedCompliedOutcome(),
        ),
      )

      assertThat(groupCodesForTab(GroupPageByRegionTab.COMPLETE, sex)).doesNotContain("GROUP_AWAITING_COMPLETION")
      assertThat(
        groupCodesForTab(
          GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS,
          sex,
        ),
      ).contains("GROUP_AWAITING_COMPLETION")
      assertThat(groupCodesForTab(GroupPageByRegionTab.COMPLETE, sex)).doesNotContain("GROUP_WITH_THE_REVIEW")
    }

    @ParameterizedTest
    @EnumSource(value = SessionAttendanceNDeliusCode::class, names = ["ATTC", "AFTC"])
    fun `a group with no PoPs assigned is complete when a PoP has an attended outcome for Bringing it all together 3`(
      outcomeCode: SessionAttendanceNDeliusCode,
    ) {
      val group = createStartedGroup("BIAT3_ATTENDED", MALE)
      val membership = createRemovedMembership(group, "CRN_B1")
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      recordAttendance(session, membership, outcomeCode)

      assertGroupIsOnlyInTab("BIAT3_ATTENDED", GroupPageByRegionTab.COMPLETE)
    }

    @Test
    fun `a group is not complete when the only Bringing it all together 3 outcome is did not attend`() {
      val group = createStartedGroup("BIAT3_NOT_ATTENDED", MALE)
      val membership = createRemovedMembership(group, "CRN_B2")
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      recordAttendance(session, membership, UAAB)

      assertGroupIsOnlyInTab("BIAT3_NOT_ATTENDED", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group is not complete when a PoP is still assigned even if Bringing it all together 3 was attended`() {
      val group = createStartedGroup("BIAT3_WITH_ACTIVE_POP", MALE)
      val removedMembership = createRemovedMembership(group, "CRN_B3")
      val activeReferral = testDataGenerator.createReferral(personForename = "Still", personSurname = "Here", crn = "CRN_B4")
      testDataGenerator.allocateReferralsToGroup(listOf(activeReferral), group)
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      recordAttendance(session, removedMembership, ATTC)

      assertGroupIsOnlyInTab("BIAT3_WITH_ACTIVE_POP", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group is complete when Bringing it all together 3 was attended at a catch-up session`() {
      val group = createStartedGroup("BIAT3_CATCH_UP", MALE)
      val membership = createRemovedMembership(group, "CRN_B5")
      val missedSession = createSession(group, BIAT3_TEMPLATE_ID, startsAt = LocalDateTime.now().minusDays(7))
      recordAttendance(missedSession, membership, UAAB)
      val catchUpSession = createSession(group, BIAT3_TEMPLATE_ID, isCatchup = true)
      recordAttendance(catchUpSession, membership, ATTC)

      assertGroupIsOnlyInTab("BIAT3_CATCH_UP", GroupPageByRegionTab.COMPLETE)
    }

    @Test
    fun `a group is not complete when only an earlier Bringing it all together session was attended`() {
      val group = createStartedGroup("BIAT1_ATTENDED", MALE)
      val membership = createRemovedMembership(group, "CRN_B6")
      val session = createSession(group, BIAT1_TEMPLATE_ID)
      recordAttendance(session, membership, ATTC)

      assertGroupIsOnlyInTab("BIAT1_ATTENDED", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group is not complete when an attended Bringing it all together 3 outcome was later changed to did not attend`() {
      val group = createStartedGroup("BIAT3_CORRECTED_TO_UAAB", MALE)
      val membership = createRemovedMembership(group, "CRN_B7")
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      recordAttendance(session, membership, ATTC, createdAt = LocalDateTime.now().minusHours(2))
      recordAttendance(session, membership, UAAB, createdAt = LocalDateTime.now().minusHours(1))

      assertGroupIsOnlyInTab("BIAT3_CORRECTED_TO_UAAB", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group is complete when a did not attend Bringing it all together 3 outcome was later changed to attended`() {
      val group = createStartedGroup("BIAT3_CORRECTED_TO_ATTC", MALE)
      val membership = createRemovedMembership(group, "CRN_B8")
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      recordAttendance(session, membership, UAAB, createdAt = LocalDateTime.now().minusHours(2))
      recordAttendance(session, membership, ATTC, createdAt = LocalDateTime.now().minusHours(1))

      assertGroupIsOnlyInTab("BIAT3_CORRECTED_TO_ATTC", GroupPageByRegionTab.COMPLETE)
    }

    @ParameterizedTest
    @CsvSource(
      delimiter = '|',
      value = [
        // Same createdAt: the alphabetically highest createdBy is the latest
        "A_USER | ATTC | Z_USER | UAAB | NOT_STARTED_OR_IN_PROGRESS",
        "A_USER | UAAB | Z_USER | ATTC | COMPLETE",
        // Same createdAt and createdBy: the alphabetically highest outcome code is the latest
        "A_USER | ATTC | A_USER | UAAB | NOT_STARTED_OR_IN_PROGRESS",
      ],
    )
    fun `the latest attendance tie-break matches the attendance shown to users`(
      firstCreatedBy: String,
      firstOutcome: SessionAttendanceNDeliusCode,
      secondCreatedBy: String,
      secondOutcome: SessionAttendanceNDeliusCode,
      expectedTab: GroupPageByRegionTab,
    ) {
      val group = createStartedGroup("BIAT3_TIE_BREAK", MALE)
      val membership = createRemovedMembership(group, "CRN_B9")
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      val sameCreatedAt = LocalDateTime.now().minusHours(1).withNano(0)
      val first = recordAttendance(session, membership, firstOutcome, sameCreatedAt, firstCreatedBy)
      val second = recordAttendance(session, membership, secondOutcome, sameCreatedAt, secondCreatedBy)

      assertThat(listOf(first, second).latestByCreatedAt()!!.outcomeType.code).isEqualTo(
        if (expectedTab == GroupPageByRegionTab.COMPLETE) ATTC else UAAB,
      )
      assertGroupIsOnlyInTab("BIAT3_TIE_BREAK", expectedTab)
    }

    @Test
    fun `a group is not complete when the Bringing it all together 3 attendance belongs to a PoP from a different group`() {
      val group = createStartedGroup("BIAT3_OTHER_GROUP_SESSION", MALE)
      val otherGroup = createStartedGroup("BIAT3_OTHER_GROUP_MEMBER", MALE)
      val otherGroupMembership = createRemovedMembership(otherGroup, "CRN_B10")
      val session = createSession(group, BIAT3_TEMPLATE_ID)
      recordAttendance(session, otherGroupMembership, ATTC)

      assertGroupIsOnlyInTab("BIAT3_OTHER_GROUP_SESSION", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
      assertGroupIsOnlyInTab("BIAT3_OTHER_GROUP_MEMBER", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `an abandoned group that never had any PoPs is complete once the post-programme reviews deadline has passed`() {
      val group = createStartedGroup("ABANDONED_EMPTY", MALE)
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDate.now().minusDays(1).atTime(23, 59), isPlaceholder = true)

      assertGroupIsOnlyInTab("ABANDONED_EMPTY", GroupPageByRegionTab.COMPLETE)
    }

    @Test
    fun `an abandoned group whose PoPs were all removed is complete once the post-programme reviews deadline has passed`() {
      val group = createStartedGroup("ABANDONED_ALL_REMOVED", MALE)
      createRemovedMembership(group, "CRN_D10")
      createRemovedMembership(group, "CRN_D11")
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(1), isPlaceholder = true)

      assertGroupIsOnlyInTab("ABANDONED_ALL_REMOVED", GroupPageByRegionTab.COMPLETE)
    }

    @ParameterizedTest
    @CsvSource(
      "0, 0", // deadline is today, at midnight
      "0, 23", // deadline is today, later on
      "7, 0", // deadline is in the future
    )
    fun `a group is not complete while the post-programme reviews deadline has not passed`(
      daysFromToday: Long,
      hour: Int,
    ) {
      val group = createStartedGroup("DEADLINE_NOT_PASSED", MALE)
      createSession(
        group,
        PPR_TEMPLATE_ID,
        startsAt = LocalDate.now().plusDays(daysFromToday).atTime(hour, 0),
        isPlaceholder = true,
      )

      assertGroupIsOnlyInTab("DEADLINE_NOT_PASSED", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group is not complete when the post-programme reviews deadline has passed but a PoP is still assigned`() {
      val group = createStartedGroup("DEADLINE_PASSED_ACTIVE_POP", MALE)
      val activeReferral = testDataGenerator.createReferral(personForename = "Still", personSurname = "Here", crn = "CRN_D12")
      testDataGenerator.allocateReferralsToGroup(listOf(activeReferral), group)
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(1), isPlaceholder = true)

      assertGroupIsOnlyInTab("DEADLINE_PASSED_ACTIVE_POP", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a past post-programme review that is not the placeholder is not treated as the deadline`() {
      val group = createStartedGroup("PAST_PPR_NOT_PLACEHOLDER", MALE)
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(1), isPlaceholder = false)

      assertGroupIsOnlyInTab("PAST_PPR_NOT_PLACEHOLDER", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a past placeholder from a module other than post-programme reviews is not treated as the deadline`() {
      val group = createStartedGroup("PAST_PRE_GROUP_PLACEHOLDER", MALE)
      createSession(group, PRE_GROUP_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(1), isPlaceholder = true)

      assertGroupIsOnlyInTab("PAST_PRE_GROUP_PLACEHOLDER", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group with no PoPs is complete when a PoP attended and complied with their post-programme review before the deadline`() {
      val group = createStartedGroup("PPR_ATTENDED_BEFORE_DEADLINE", MALE)
      val membership = createRemovedMembership(group, "CRN_P1")
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().plusWeeks(2), isPlaceholder = true)
      val review = createSession(group, PPR_TEMPLATE_ID)
      recordAttendance(review, membership, ATTC)

      assertGroupIsOnlyInTab("PPR_ATTENDED_BEFORE_DEADLINE", GroupPageByRegionTab.COMPLETE)
    }

    @Test
    fun `a post-programme review that was attended but not complied with does not complete the group`() {
      val group = createStartedGroup("PPR_FAILED_TO_COMPLY", MALE)
      val membership = createRemovedMembership(group, "CRN_P2")
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().plusWeeks(2), isPlaceholder = true)
      val review = createSession(group, PPR_TEMPLATE_ID)
      recordAttendance(review, membership, AFTC)

      assertGroupIsOnlyInTab("PPR_FAILED_TO_COMPLY", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group with no PoPs and no sessions is not complete`() {
      createStartedGroup("EMPTY_NO_SESSIONS", MALE)

      assertGroupIsOnlyInTab("EMPTY_NO_SESSIONS", GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)
    }

    @Test
    fun `a group matching every completion rule many times over is returned once and tab totals stay consistent`() {
      val group = createStartedGroup("MANY_MATCHES", MALE)
      createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(1), isPlaceholder = true)
      val biat3 = createSession(group, BIAT3_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(8))
      val biat3CatchUp = createSession(group, BIAT3_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(7), isCatchup = true)
      val review = createSession(group, PPR_TEMPLATE_ID, startsAt = LocalDateTime.now().minusWeeks(2))
      (1..3).forEach {
        val membership = createRemovedMembership(group, "CRN_M$it")
        recordAttendance(biat3, membership, ATTC)
        recordAttendance(biat3CatchUp, membership, AFTC)
        recordAttendance(review, membership, ATTC)
      }

      val complete = getGroupsForTab(GroupPageByRegionTab.COMPLETE)
      val notStartedOrInProgress = getGroupsForTab(GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS)

      assertThat(complete.pagedGroupData.content.map { it.code }).containsExactly("MANY_MATCHES")
      assertThat(complete.pagedGroupData.totalElements).isEqualTo(1)
      assertThat(complete.otherTabTotal.toLong()).isEqualTo(notStartedOrInProgress.pagedGroupData.totalElements)
      assertThat(notStartedOrInProgress.otherTabTotal.toLong()).isEqualTo(complete.pagedGroupData.totalElements)
    }

    private fun createRemovedMembership(group: ProgrammeGroupEntity, crn: String): ProgrammeGroupMembershipEntity {
      val referral = testDataGenerator.createReferral(personForename = "Removed", personSurname = crn, crn = crn)
      return testDataGenerator.allocateReferralsToGroup(listOf(referral), group, deletedAt = LocalDateTime.now()).first()
    }

    private fun createSession(
      group: ProgrammeGroupEntity,
      moduleSessionTemplateId: UUID,
      startsAt: LocalDateTime = LocalDateTime.now().minusDays(1),
      isPlaceholder: Boolean = false,
      isCatchup: Boolean = false,
    ): SessionEntity = testDataGenerator.createSession(
      SessionFactory(
        programmeGroup = group,
        moduleSessionTemplate = moduleSessionTemplateRepository.findByIdOrNull(moduleSessionTemplateId)!!,
      )
        .withStartsAt(startsAt)
        .withEndsAt(startsAt.plusHours(1))
        .withIsPlaceholder(isPlaceholder)
        .withIsCatchup(isCatchup)
        .produce(),
    )

    private fun recordAttendance(
      session: SessionEntity,
      membership: ProgrammeGroupMembershipEntity,
      outcomeCode: SessionAttendanceNDeliusCode,
      createdAt: LocalDateTime = LocalDateTime.now(),
      createdBy: String = "FACILITATOR",
    ): SessionAttendanceEntity = testDataGenerator.createSessionAttendance(
      SessionAttendanceEntity(
        session = session,
        groupMembership = membership,
        outcomeType = sessionAttendanceOutcomeTypeRepository.findByCode(outcomeCode)!!,
        createdAt = createdAt,
        createdBy = createdBy,
      ),
    )

    private fun getGroupsForTab(tab: GroupPageByRegionTab) = service.getProgrammeGroupsForRegion(
      pageable = pageable,
      groupCode = null,
      pdus = null,
      deliveryLocations = null,
      cohort = null,
      sex = listOf(MALE.name),
      selectedTab = tab,
      username = "the_username",
    )

    private fun assertGroupIsOnlyInTab(code: String, expectedTab: GroupPageByRegionTab) {
      val otherTab = GroupPageByRegionTab.entries.single { it != expectedTab }
      assertThat(groupCodesForTab(expectedTab, MALE)).containsOnlyOnce(code)
      assertThat(groupCodesForTab(otherTab, MALE)).doesNotContain(code)
    }

    private fun createStartedGroup(code: String, sex: ProgrammeGroupSexEnum): ProgrammeGroupEntity = testDataGenerator.createGroup(
      ProgrammeGroupFactory()
        .withSex(sex)
        .withCode(code)
        .withRegionName("Region Description")
        .withEarliestStartDate(LocalDate.now().minusDays(10))
        .produce(),
    )

    private fun createReferralWithProgrammeCompleteStatus(
      personForename: String,
      personSurname: String,
      crn: String,
    ): ReferralEntity {
      val referral =
        testDataGenerator.createReferral(personForename = personForename, personSurname = personSurname, crn = crn)
      testDataGenerator.creatReferralStatusHistory(
        ReferralStatusHistoryEntityFactory().produce(
          referral = referral,
          referralStatusDescription = referralStatusDescriptionRepository.findByReferralStatusType(PROGRAMME_COMPLETE)!!,
        ),
      )
      return referral
    }

    private fun createAttendedPostProgrammeReview(
      group: ProgrammeGroupEntity,
      membership: ProgrammeGroupMembershipEntity,
    ) {
      val template = testDataGenerator.createAccreditedProgrammeTemplate("Template ${group.code}")
      val module = testDataGenerator.createModule(template, "post-programme review", 1)
      val moduleSessionTemplate = testDataGenerator.createModuleSessionTemplate(
        module = module,
        name = "Post Programme Session",
        sessionNumber = 1,
      )
      val session = testDataGenerator.createSession(
        SessionFactory(programmeGroup = group, moduleSessionTemplate = moduleSessionTemplate).produce(),
      )
      testDataGenerator.createSessionAttendance(
        SessionAttendanceEntity(
          session = session,
          groupMembership = membership,
          outcomeType = attendedCompliedOutcome(),
        ),
      )
    }

    private fun attendedCompliedOutcome() = sessionAttendanceOutcomeTypeRepository.findByCode(SessionAttendanceNDeliusCode.ATTC)
      ?: testDataGenerator.createSessionAttendanceOutcome(
        SessionAttendanceNDeliusOutcomeEntityFactory().withCode(SessionAttendanceNDeliusCode.ATTC).produce(),
      )

    private fun groupCodesForTab(tab: GroupPageByRegionTab, sex: ProgrammeGroupSexEnum): List<String> = service.getProgrammeGroupsForRegion(
      pageable = pageable,
      groupCode = null,
      pdus = null,
      deliveryLocations = null,
      cohort = null,
      sex = listOf(sex.name),
      selectedTab = tab,
      username = "the_username",
    ).pagedGroupData.content.map { it.code }
  }

  @Nested
  @DisplayName("createGroup")
  inner class CreateGroup {
    @Test
    fun `should schedule the Sessions for a Programme Group`() {
      // Given
      stubAuthTokenEndpoint()
      govUkApiStubs.stubBankHolidaysResponse()
      nDeliusApiStubs.stubUserTeamsResponse(
        "the_username",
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

      val slots = mutableSetOf(
        CreateGroupSessionSlotFactory().produce(
          dayOfWeek = DayOfWeek.MONDAY,
          hour = 10,
          minutes = 0,
          amOrPm = AmOrPm.AM,
        ),
        CreateGroupSessionSlotFactory().produce(
          dayOfWeek = DayOfWeek.FRIDAY,
          hour = 5,
          minutes = 30,
          amOrPm = AmOrPm.PM,
        ),
      )

      val teamMembers = listOf(
        CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.TREATMENT_MANAGER).produce(),
        CreateGroupTeamMemberFactory().withTeamMemberType(CreateGroupTeamMemberType.REGULAR_FACILITATOR).produce(),
      )

      val createProgrammeGroup = CreateGroupRequestFactory().produce(
        groupCode = "THE_GROUPCODE",
        cohort = ProgrammeGroupCohort.GENERAL,
        sex = ProgrammeGroupSexEnum.MALE,
        pduName = "THE_PDU_NAME",
        pduCode = "THE_PDU_CODE",
        deliveryLocationName = "THE_DELIVERYLOCATIONNAME",
        deliveryLocationCode = "THE_DELIVERYLOCATIONCODE",
        teamMembers = teamMembers,
        earliestStartDate = LocalDate.of(2025, 3, 25),
        createGroupSessionSlot = slots,
      )

      // When
      service.createGroup(createProgrammeGroup, "the_username")

      // Then
      val foundGroup = programmeGroupRepository.findByCode("THE_GROUPCODE")!!

      val friday28thAt17h30: LocalDateTime = LocalDateTime
        .of(2025, 3, 28, 17, 30)
        .atZone(ZoneId.of("Europe/London"))
        .toLocalDateTime()

      // 3 week buffer between 1st pre group session and the rest
      // and skip the bank holiday friday and monday slot
      val friday25thAprilAt17h30InBst: LocalDateTime = LocalDateTime
        .of(2025, 4, 25, 17, 30)
        .atZone(ZoneId.of("Europe/London"))
        .toLocalDateTime()

      // Check that when we go over the BST/DST switch our time of session is not changed as we only care about the
      // wall clock time of the session.
      assertThat(
        foundGroup.sessions.find {
          it.startsAt == friday28thAt17h30
        },
      ).isNotNull

      assertThat(
        foundGroup.sessions.find {
          it.startsAt == friday25thAprilAt17h30InBst
        },
      ).isNotNull
    }
  }

  @Nested
  @DisplayName("getScheduleOverviewForGroup")
  inner class GetScheduleOverviewForGroup {

    private lateinit var groupId: UUID
    private lateinit var preGroupModuleSessions: List<ModuleSessionTemplateEntity>
    private lateinit var gettingStartedModuleSessions: List<ModuleSessionTemplateEntity>
    private lateinit var regularModuleSessions: List<ModuleSessionTemplateEntity>
    private lateinit var postProgrammeReviewSessions: List<ModuleSessionTemplateEntity>
    private lateinit var programmeGroup: ProgrammeGroupEntity

    @AfterEach
    fun tearDown() {
      testDataCleaner.cleanAllTables()
    }

    @BeforeEach
    fun setup() {
      // Get template
      val template = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      assertThat(template).isNotNull
      val buildingChoicesTemplateId = template.id!!

      // Get modules
      val modules = moduleRepository.findByAccreditedProgrammeTemplateId(buildingChoicesTemplateId)
      assertThat(modules).isNotEmpty

      // Find Pre-Group module
      val preGroupModule = modules.find { it.name.startsWith("Pre-group") }
      assertThat(preGroupModule).isNotNull
      val preGroupModuleId = preGroupModule!!.id!!

      // Find Getting Started module
      val gettingStartedModule = modules.find { it.name.startsWith("Getting started") }
      assertThat(gettingStartedModule).isNotNull
      val gettingStartedModuleId = gettingStartedModule!!.id!!

      // Find regular module - skip Pre-group, Getting Started, and Post-programme modules
      val regularModule = modules.find {
        !it.name.startsWith("Pre-group") &&
          !it.name.startsWith("Getting started") &&
          !it.name.startsWith("Post-programme")
      }
      assertThat(regularModule).isNotNull
      val regularModuleId = regularModule!!.id!!

      // Find Post-programme review module
      val postProgrammeReviewModule = modules.find { it.name.startsWith("Post-programme") }
      assertThat(postProgrammeReviewModule).isNotNull
      val postProgrammeReviewModuleId = postProgrammeReviewModule!!.id!!

      // Create a test group associated with Building Choices template
      programmeGroup = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withSex(ProgrammeGroupSexEnum.MALE)
          .withCode("SCHEDULE_GROUP")
          .withRegionName("Test Region")
          .withAccreditedProgrammeTemplate(template)
          .withEarliestStartDate(LocalDate.now().plusDays(1))
          .produce(),
      )
      groupId = programmeGroup.id!!

      gettingStartedModuleSessions = moduleSessionTemplateRepository.findByModuleId(gettingStartedModuleId)
      preGroupModuleSessions = moduleSessionTemplateRepository.findByModuleId(preGroupModuleId)
      regularModuleSessions = moduleSessionTemplateRepository.findByModuleId(regularModuleId)
      postProgrammeReviewSessions = moduleSessionTemplateRepository.findByModuleId(postProgrammeReviewModuleId)
    }

    @Test
    fun `should return the group schedule with correctly derived start and end dates`() {
      // Given
      // Create getting started session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.first { it.name.startsWith("Getting started") && it.sessionType == SessionType.ONE_TO_ONE })
          .withStartsAt(LocalDateTime.of(2026, 6, 15, 12, 0))
          .withEndsAt(LocalDateTime.of(2026, 6, 15, 14, 0))
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create pre-group session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(preGroupModuleSessions.first { it.name.startsWith("Pre-group") })
          .withStartsAt(LocalDateTime.of(2026, 6, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 6, 1, 11, 0))
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create regular session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withStartsAt(LocalDateTime.of(2026, 7, 20, 15, 30))
          .withEndsAt(LocalDateTime.of(2026, 7, 20, 17, 30))
          .withIsPlaceholder(false)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then
      assertThat(schedule).isNotNull
      assertThat(schedule.groupCode).isEqualTo("SCHEDULE_GROUP")
      assertThat(schedule.preGroupOneToOneStartDate).isEqualTo("2026-06-01")
      assertThat(schedule.gettingStartedModuleStartDate).isEqualTo("2026-06-15")
      assertThat(schedule.endDate).isEqualTo("2026-07-20")

      assertThat(schedule.sessions).isNotEmpty

      // Verify individual session formatting
      val gettingStartedSession = schedule.sessions.find { it.name.startsWith("Getting started") }
      assertThat(gettingStartedSession).isNotNull
      assertThat(gettingStartedSession!!.time).isEqualTo("Various times")
      assertThat(gettingStartedSession.type).isEqualTo("Individual")
      assertThat(gettingStartedSession.date).isEqualTo(schedule.gettingStartedModuleStartDate)

      val preGroupSession = schedule.sessions.find { it.name.startsWith("Pre-group") }
      assertThat(preGroupSession!!.type).isEqualTo("Individual")
      assertThat(preGroupSession.time).isEqualTo("Various times")
      assertThat(preGroupSession.date).isEqualTo(schedule.preGroupOneToOneStartDate)

      val lastSession = schedule.sessions.last()
      assertThat(lastSession.date).isEqualTo(schedule.endDate)
    }

    @Test
    fun `should return group schedule with various times formatting if placeholder set`() {
      // Given
      // Create getting started session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.first { it.name.startsWith("Getting started") })
          .withStartsAt(LocalDateTime.of(2026, 6, 15, 12, 0))
          .withEndsAt(LocalDateTime.of(2026, 6, 15, 14, 0))
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create pre-group session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(preGroupModuleSessions.first { it.name.startsWith("Pre-group") })
          .withStartsAt(LocalDateTime.of(2026, 6, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 6, 1, 11, 0))
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create regular session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first())
          .withStartsAt(LocalDateTime.of(2026, 7, 20, 15, 30))
          .withEndsAt(LocalDateTime.of(2026, 7, 20, 17, 30))
          .withIsPlaceholder(true)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then
      assertThat(schedule).isNotNull
      assertThat(schedule.groupCode).isEqualTo("SCHEDULE_GROUP")
      assertThat(schedule.preGroupOneToOneStartDate).isEqualTo("2026-06-01")
      assertThat(schedule.gettingStartedModuleStartDate).isEqualTo("2026-06-15")
      assertThat(schedule.endDate).isEqualTo("2026-07-20")

      assertThat(schedule.sessions).isNotEmpty

      // Verify individual session formatting
      val gettingStartedSession = schedule.sessions.find { it.name.startsWith("Getting started") }
      assertThat(gettingStartedSession).isNotNull
      assertThat(gettingStartedSession!!.time).isEqualTo("Various times")
      assertThat(gettingStartedSession.type).isEqualTo("Individual")
      assertThat(gettingStartedSession.date).isEqualTo(schedule.gettingStartedModuleStartDate)

      val preGroupSession = schedule.sessions.find { it.name.startsWith("Pre-group") }
      assertThat(preGroupSession!!.type).isEqualTo("Individual")
      assertThat(preGroupSession.time).isEqualTo("Various times")
      assertThat(preGroupSession.date).isEqualTo(schedule.preGroupOneToOneStartDate)

      val lastSession = schedule.sessions.last()
      assertThat(lastSession.date).isEqualTo(schedule.endDate)
    }

    @Test
    fun `should not return any individual non placeholder sessions in the schedule`() {
      // Given
      // Create getting started session group session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.find { it.sessionType == SessionType.GROUP }!!)
          .withIsPlaceholder(false)
          .produce(),
      )
      // Create getting started session individual placeholder
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.find { it.sessionType == SessionType.ONE_TO_ONE }!!)
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create getting started session individual non-placeholder
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.find { it.sessionType == SessionType.ONE_TO_ONE }!!)
          .withIsPlaceholder(false)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then
      assertThat(schedule).isNotNull
      assertThat(schedule.sessions).isNotEmpty
      assertThat(schedule.sessions).hasSize(2)
      assertThat(schedule.sessions).extracting<String>(GroupScheduleOverviewSession::type)
        .containsOnlyOnce("Individual")
        .containsOnlyOnce("Group")
    }

    @Test
    fun `should return group schedule with session names in the correct format`() {
      // Given
      // Create getting started session ONE-TO-ONE placeholder
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.first { it.name.startsWith("Getting started") && it.sessionType == SessionType.ONE_TO_ONE })
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create pre-group session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(preGroupModuleSessions.first { it.name.startsWith("Pre-group") && it.sessionType == SessionType.ONE_TO_ONE })
          .withIsPlaceholder(true)
          .produce(),
      )
      // Create post-programme review session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(postProgrammeReviewSessions.first { it.sessionType == SessionType.ONE_TO_ONE })
          .withIsPlaceholder(true)
          .produce(),
      )

      // Create regular group session
      val regularSession = testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withIsPlaceholder(false)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then
      assertThat(schedule.sessions).isNotNull
      val sessionNames = schedule.sessions.map(GroupScheduleOverviewSession::name)
      assertThat(sessionNames).contains("Pre-group one-to-ones")
      assertThat(sessionNames).contains("Getting started one-to-ones")
      assertThat(sessionNames).contains("Post-programme review deadline")
      assertThat(sessionNames).contains("${regularSession.moduleName} ${regularSession.sessionNumber}")
    }

    @Test
    fun `should not return catch-up sessions in the schedule overview`() {
      // Given - a mix of sessions that are catch-up and non-catch-up
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first())
          .withStartsAt(LocalDateTime.of(2026, 7, 20, 15, 30))
          .withEndsAt(LocalDateTime.of(2026, 7, 20, 17, 30))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first())
          .withStartsAt(LocalDateTime.of(2026, 7, 27, 15, 30))
          .withEndsAt(LocalDateTime.of(2026, 7, 27, 17, 30))
          .withIsPlaceholder(false)
          .withIsCatchup(true)
          .produce(),
      )
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.last())
          .withStartsAt(LocalDateTime.of(2026, 7, 27, 15, 30))
          .withEndsAt(LocalDateTime.of(2026, 7, 27, 17, 30))
          .withIsPlaceholder(false)
          .withIsCatchup(true)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then - only the non-catch-up session should be returned
      assertThat(schedule.sessions).hasSize(1)
      assertThat(schedule.sessions.first().date).isEqualTo(LocalDate.of(2026, 7, 20))
    }

    @Test
    fun `should throw NotFoundException if group does not exist`() {
      val randomId = UUID.randomUUID()
      val exception = assertThrows<NotFoundException> {
        service.getScheduleOverviewForGroup(randomId)
      }
      assertThat(exception.message).isEqualTo("Group with id $randomId not found")
    }

    @Test
    fun `should throw NotFoundException when group has no sessions`() {
      // Given
      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory().withCode("EMPTY_SCHED").produce(),
      )

      // When/Then
      val exception = assertThrows<NotFoundException> {
        service.getScheduleOverviewForGroup(group.id!!)
      }

      assertThat(exception.message).isEqualTo("No sessions found for group ${group.id}")
    }

    @Test
    fun `should return sessions sorted by date and time ascending`() {
      // Given - create sessions in random date order to prove sorting is applied
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withStartsAt(LocalDateTime.of(2026, 9, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 9, 1, 12, 0))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withStartsAt(LocalDateTime.of(2026, 7, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 7, 1, 12, 0))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withStartsAt(LocalDateTime.of(2026, 8, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 8, 1, 12, 0))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withStartsAt(LocalDateTime.of(2026, 8, 1, 8, 0))
          .withEndsAt(LocalDateTime.of(2026, 8, 1, 10, 0))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then - sessions should be in ascending date order
      assertThat(schedule.sessions).hasSize(4)
      assertThat(schedule.sessions[0].date).isEqualTo(LocalDate.of(2026, 7, 1))
      assertThat(schedule.sessions[1].date).isEqualTo(LocalDate.of(2026, 8, 1))
      assertThat(schedule.sessions[2].date).isEqualTo(LocalDate.of(2026, 8, 1))
      assertThat(schedule.sessions[1].time).isEqualTo("8am to 10am")
      assertThat(schedule.sessions[2].time).isEqualTo("10am to midday")
      assertThat(schedule.sessions[3].date).isEqualTo(LocalDate.of(2026, 9, 1))
    }

    @Test
    fun `should return sessions on the same date with Various times (placeholder) sessions appearing before timed sessions`() {
      // Given - a placeholder one-to-one and a group session on the same date
      // The placeholder has "Various times" and should sort as midnight (before the 10am group session)
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(regularModuleSessions.first { it.sessionType == SessionType.GROUP })
          .withStartsAt(LocalDateTime.of(2026, 7, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 7, 1, 12, 0))
          .withIsPlaceholder(false)
          .withIsCatchup(false)
          .produce(),
      )
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(programmeGroup)
          .withModuleSessionTemplate(gettingStartedModuleSessions.first { it.sessionType == SessionType.ONE_TO_ONE })
          .withStartsAt(LocalDateTime.of(2026, 7, 1, 9, 0))
          .withEndsAt(LocalDateTime.of(2026, 7, 1, 10, 0))
          .withIsPlaceholder(true)
          .withIsCatchup(false)
          .produce(),
      )

      // When
      val schedule = service.getScheduleOverviewForGroup(programmeGroup.id!!)

      // Then - on the same date, the placeholder session ("Various times" = midnight) should come before the group session
      assertThat(schedule.sessions).hasSize(2)
      assertThat(schedule.sessions[0].time).isEqualTo("Various times")
      assertThat(schedule.sessions[1].time).isNotEqualTo("Various times")
    }
  }

  @Nested
  @DisplayName("getGroupDetails")
  inner class GetGroupDetails {

    @AfterEach
    fun tearDown() {
      testDataCleaner.cleanAllTables()
    }

    @Test
    fun `should return group details with correctly formatted data`() {
      // Given
      val treatmentManager =
        testDataGenerator.createFacilitator(
          FacilitatorEntityFactory().withPersonForename("Alex").withPersonSurname("River").produce(),
        )
      val facilitator1 =
        testDataGenerator.createFacilitator(
          FacilitatorEntityFactory().withPersonForename("Archibald").withPersonSurname("Quentin")
            .withNdeliusPersonCode("1111").produce(),
        )
      val facilitator2 =
        testDataGenerator.createFacilitator(
          FacilitatorEntityFactory().withPersonForename("Jane").withPersonSurname("Doe").withNdeliusPersonCode("2222")
            .produce(),
        )
      val coverFacilitator =
        testDataGenerator.createFacilitator(
          FacilitatorEntityFactory().withPersonForename("John").withPersonSurname("Doe").withNdeliusPersonCode("3333")
            .produce(),
        )
      val template = accreditedProgrammeTemplateRepository.getBuildingChoicesTemplate()
      val buildingChoicesTemplateId = template.id!!

      // Get modules
      val modules = moduleRepository.findByAccreditedProgrammeTemplateId(buildingChoicesTemplateId)
      assertThat(modules).isNotEmpty

      // Find Pre-Group module
      val preGroupModule = modules.find { it.name.startsWith("Pre-group") }
      assertThat(preGroupModule).isNotNull
      val preGroupModuleId = preGroupModule!!.id!!

      val group = testDataGenerator.createGroup(
        ProgrammeGroupFactory()
          .withCode("TEST_GROUP_001")
          .withRegionName("Test Region")
          .withAccreditedProgrammeTemplate(template)
          .withProbationDeliveryUnit("Test PDU", "PDU001")
          .withDeliveryLocation("Test Location", "LOC001")
          .withSex(ProgrammeGroupSexEnum.MALE)
          .withCohort(OffenceCohort.GENERAL_OFFENCE)
          .withIsLdc(true)
          .withEarliestStartDate(LocalDate.of(2026, 4, 1))
          .withTreatmentManager(treatmentManager)
          .produce(),
      )

      val preGroupModuleSessions = moduleSessionTemplateRepository.findByModuleId(preGroupModuleId)

      // Create pre-group session
      testDataGenerator.createSession(
        SessionFactory()
          .withProgrammeGroup(group)
          .withModuleSessionTemplate(preGroupModuleSessions.first { it.name.startsWith("Pre-group") })
          .withStartsAt(LocalDateTime.of(2026, 6, 1, 10, 0))
          .withEndsAt(LocalDateTime.of(2026, 6, 1, 11, 0))
          .withIsPlaceholder(true)
          .produce(),
      )

      // Add session slots to the group
      val sessionSlot1 = ProgrammeGroupSessionSlotEntity(
        programmeGroup = group,
        dayOfWeek = DayOfWeek.MONDAY,
        startTime = java.time.LocalTime.of(12, 0),
      )
      val sessionSlot2 = ProgrammeGroupSessionSlotEntity(
        programmeGroup = group,
        dayOfWeek = DayOfWeek.THURSDAY,
        startTime = java.time.LocalTime.of(14, 30),
      )

      group.programmeGroupSessionSlots.add(sessionSlot1)
      group.programmeGroupSessionSlots.add(sessionSlot2)

      // Create facilitators and associate them with the group
      val programmeGroupFacilitator1 = ProgrammeGroupFacilitatorEntity(
        facilitator = facilitator1,
        programmeGroup = group,
        facilitatorType = FacilitatorType.REGULAR_FACILITATOR,
      )
      val programmeGroupFacilitator2 = ProgrammeGroupFacilitatorEntity(
        facilitator = facilitator2,
        programmeGroup = group,
        facilitatorType = FacilitatorType.REGULAR_FACILITATOR,
      )
      val programmeGroupCoverFacilitator = ProgrammeGroupFacilitatorEntity(
        facilitator = coverFacilitator,
        programmeGroup = group,
        facilitatorType = FacilitatorType.COVER_FACILITATOR,
      )

      group.groupFacilitators.add(programmeGroupFacilitator1)
      group.groupFacilitators.add(programmeGroupFacilitator2)
      group.groupFacilitators.add(programmeGroupCoverFacilitator)

      programmeGroupRepository.saveAndFlush(group)
      val referral1 = testDataGenerator.createReferral(personForename = "Person", personSurname = "1", crn = "CRN1")
      val referral2 = testDataGenerator.createReferral(personForename = "Person", personSurname = "2", crn = "CRN2")
      val referral3 = testDataGenerator.createReferral(personForename = "Person", personSurname = "3", crn = "CRN3")

      testDataGenerator.allocateReferralsToGroup(listOf(referral1, referral2), group)
      testDataGenerator.addUnallocatedReferralsToGroup(listOf(referral3), group)

      // When
      val result = service.getGroupDetails(group.id!!)

      // Then
      assertThat(result).isNotNull
      assertThat(result.id).isEqualTo(group.id)
      assertThat(result.code).isEqualTo("TEST_GROUP_001")
      assertThat(result.regionName).isEqualTo("Test Region")
      assertThat(result.startDate).isEqualTo("2026-06-01")
      assertThat(result.pduName).isEqualTo("Test PDU")
      assertThat(result.pduCode).isEqualTo("PDU001")
      assertThat(result.deliveryLocation).isEqualTo("Test Location")
      assertThat(result.deliveryLocationCode).isEqualTo("LOC001")
      assertThat(result.sex).isEqualTo("Male")
      assertThat(result.cohort).isEqualTo("General offence LDC")
      assertThat(result.daysAndTimes).containsExactlyInAnyOrder(
        "Mondays, midday to 2:30pm",
        "Thursdays, 2:30pm to 5pm",
      )
      assertThat(result.treatmentManager.facilitatorForename).isEqualTo(treatmentManager.personForename)
      assertThat(result.treatmentManager.facilitatorSurname).isEqualTo(treatmentManager.personSurname)
      assertThat(result.treatmentManager.facilitatorCode).isEqualTo(treatmentManager.ndeliusPersonCode)
      assertThat(result.treatmentManager.teamCode).isEqualTo(treatmentManager.ndeliusTeamCode)
      assertThat(result.treatmentManager.teamName).isEqualTo(treatmentManager.ndeliusTeamName)
      assertThat(result.currentlyAllocatedNumber).isEqualTo(2)
      assertThat(result.facilitators).anyMatch { it.facilitatorForename == "Archibald" && it.facilitatorSurname == "Quentin" && it.facilitatorCode == "1111" }
      assertThat(result.facilitators).anyMatch { it.facilitatorForename == "Jane" && it.facilitatorSurname == "Doe" }
      assertThat(result.coverFacilitators!!).anyMatch { it.facilitatorForename == "John" && it.facilitatorSurname == "Doe" && it.facilitatorCode == "3333" }
    }
  }
}
