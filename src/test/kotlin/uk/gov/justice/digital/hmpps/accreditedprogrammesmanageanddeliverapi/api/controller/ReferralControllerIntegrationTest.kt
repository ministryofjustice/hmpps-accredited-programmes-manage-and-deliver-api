package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.DisplayName
import org.junit.jupiter.api.Nested
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.core.ParameterizedTypeReference
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatus
import org.springframework.http.MediaType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.DeliveryLocationPreferences
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ErrorResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonalDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralStatusTransitions
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralWithStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.RemoveReferralFromGroupStatusTransitions
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.SentenceInformation
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.AttendanceHistoryResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendee
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ldc.LdcStatus
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CodeDescription
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.FullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusApiProbationDeliveryUnit
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusCaseRequirementOrLicenceConditionResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusSentenceResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.RequirementOrLicenceConditionManager
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.RequirementStaff
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.getNameAsString
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.oasysApi.model.Ldc
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomFullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.DeliveryLocationPreferenceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ModuleSessionTemplateEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.PreferredDeliveryLocationEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.PreferredDeliveryLocationProbationDeliveryUnitEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.Pathway
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.ATTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.FacilitatorEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPersonalDetailsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusSentenceResponseFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.OffenceFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.OffencesFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralCohortHistoryFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralLdcHistoryFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralStatusHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionAttendanceEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.SessionNotesHistoryEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UserDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.ProgrammeGroupMembershipFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.programmeGroup.SessionFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration.IntegrationTestBase
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ALLOCATION
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.AWAITING_ASSESSMENT
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.ON_PROGRAMME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.create.CreateReferralStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.update.UpdateCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceOutcomeTypeRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ProgrammeGroupMembershipService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.Utils.createCodeDescriptionList
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

class ReferralControllerIntegrationTest : IntegrationTestBase() {

  @Autowired
  private lateinit var programmeGroupMembershipService: ProgrammeGroupMembershipService

  @Autowired
  private lateinit var referralStatusDescriptionRepository: ReferralStatusDescriptionRepository

  @Autowired
  private lateinit var referralRepository: ReferralRepository

  @Autowired
  private lateinit var sessionRepository: SessionRepository

  @Autowired
  private lateinit var sessionAttendanceOutcomeTypeRepository: SessionAttendanceOutcomeTypeRepository

  private val readOnlyRole = "ROLE_ACCREDITED_PROGRAMMES__MANAGE_AND_DELIVER_OCI_READ_ONLY"

  @BeforeEach
  fun setup() {
    testDataCleaner.cleanAllTables()

    stubAuthTokenEndpoint()
    probationAccessControlApiStubs.stubOpenAccessForAnyCrn()
    manageUsersApiStubs.clearAllStubs()
  }

  @Nested
  @DisplayName("Get referral-details endpoint")
  inner class GetReferralDetails {
    @Test
    fun `should return referral details object with personal details when access granted is true`() {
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
      val forename = nDeliusPersonalDetails.name.forename
      val surname = nDeliusPersonalDetails.name.surname
      val middleNames = nDeliusPersonalDetails.name.middleNames

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.interventionName).isEqualTo(savedReferral.interventionName)
      assertThat(response.currentStatusDescription).isEqualTo("Awaiting allocation")
      assertThat(response.personName.forename).isEqualTo(forename)
      assertThat(response.personName.surname).isEqualTo(surname)
      assertThat(response.personName.middleNames).isEqualTo(middleNames)
      assertThat(response.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
      assertThat(response.createdAt).isEqualTo(savedReferral.createdAt.toLocalDate())
      assertThat(response.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(response.probationPractitionerName)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner!!.name.getNameAsString())
      assertThat(response.probationPractitionerEmail)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner.email)
      assertThat(response.currentlyAllocatedGroupCode).isEqualTo(groupCode)
      assertThat(response.currentlyAllocatedGroupId).isEqualTo(group.id)
      assertThat(response.pdu).isEqualTo(nDeliusPersonalDetails.probationDeliveryUnit.description)
      assertThat(response.reportingTeam).isEqualTo(nDeliusPersonalDetails.team.description)
      assertThat(response.isLAO).isFalse()
    }

    @Test
    fun `should return referral details object default false LDC status when access granted is true`() {
      val createdAt = LocalDateTime.now()
      val referralEntity = ReferralEntityFactory()
        .withCreatedAt(createdAt)
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory =
        ReferralCohortHistoryFactory().withCohort(OffenceCohort.SEXUAL_OFFENCE).withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()
      val forename = nDeliusPersonalDetails.name.forename
      val surname = nDeliusPersonalDetails.name.surname
      val middleNames = nDeliusPersonalDetails.name.middleNames

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.interventionName).isEqualTo(savedReferral.interventionName)
      assertThat(response.personName.forename).isEqualTo(forename)
      assertThat(response.personName.surname).isEqualTo(surname)
      assertThat(response.personName.middleNames).isEqualTo(middleNames)
      assertThat(response.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
      assertThat(response.createdAt).isEqualTo(savedReferral.createdAt.toLocalDate())
      assertThat(response.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(response.probationPractitionerName)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner!!.name.getNameAsString())
      assertThat(response.probationPractitionerEmail)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner.email)
      assertThat(response.hasLdc).isEqualTo(LdcStatus.NO_LDC.value)
      assertThat(response.hasLdcDisplayText).isEqualTo(LdcStatus.NO_LDC.displayText)
      assertThat(response.hasLdcSuccessMessageText).isEqualTo(LdcStatus.NO_LDC.successMessageText)
      assertThat(response.currentlyAllocatedGroupId).isNull()
      assertThat(response.currentlyAllocatedGroupCode).isNull()
      assertThat(response.isLAO).isFalse()
    }

    @Test
    fun `should return referral details object with true LDC status when access granted is true`() {
      // Given
      val createdAt = LocalDateTime.now()
      val referralEntity = ReferralEntityFactory()
        .withCreatedAt(createdAt)
        .produce()
      val ldcHistories = ReferralLdcHistoryFactory()
        .withReferral(referralEntity)
        .withHasLdc(true)
        .withCreatedBy("MOCK_USER")
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory, ldcHistories),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()
      val forename = nDeliusPersonalDetails.name.forename
      val surname = nDeliusPersonalDetails.name.surname
      val middleNames = nDeliusPersonalDetails.name.middleNames

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      oasysApiStubs.stubSuccessfulPniResponseWithLdc(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.interventionName).isEqualTo(savedReferral.interventionName)
      assertThat(response.personName.forename).isEqualTo(forename)
      assertThat(response.personName.surname).isEqualTo(surname)
      assertThat(response.personName.middleNames).isEqualTo(middleNames)
      assertThat(response.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
      assertThat(response.createdAt).isEqualTo(savedReferral.createdAt.toLocalDate())
      assertThat(response.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(response.probationPractitionerName)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner!!.name.getNameAsString())
      assertThat(response.probationPractitionerEmail)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner.email)
      assertThat(response.hasLdc).isEqualTo(LdcStatus.HAS_LDC.value)
      assertThat(response.hasLdcDisplayText).isEqualTo(LdcStatus.HAS_LDC.displayText)
      assertThat(response.hasLdcSuccessMessageText).isEqualTo(LdcStatus.HAS_LDC.successMessageText)
      assertThat(response.currentlyAllocatedGroupId).isNull()
      assertThat(response.currentlyAllocatedGroupCode).isNull()
      assertThat(response.pdu).isEqualTo(nDeliusPersonalDetails.probationDeliveryUnit.description)
      assertThat(response.reportingTeam).isEqualTo(nDeliusPersonalDetails.team.description)
      assertThat(response.isLAO).isFalse()
    }

    @Test
    fun `should return referral details object with personal details when access granted is true and no middle name`() {
      // Given
      val createdAt = LocalDateTime.now()
      val referralEntity = ReferralEntityFactory()
        .withCreatedAt(createdAt)
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      val fullName = randomFullName(middleName = null)

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().withName(fullName).produce()
      val forename = nDeliusPersonalDetails.name.forename
      val surname = nDeliusPersonalDetails.name.surname
      val middleNames = nDeliusPersonalDetails.name.middleNames

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)
      oasysApiStubs.stubSuccessfulPniResponseWithLdc(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.interventionName).isEqualTo(savedReferral.interventionName)
      assertThat(response.personName.forename).isEqualTo(forename)
      assertThat(response.personName.surname).isEqualTo(surname)
      assertThat(response.personName.middleNames).isEqualTo(middleNames)
      assertThat(response.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
      assertThat(response.createdAt).isEqualTo(savedReferral.createdAt.toLocalDate())
      assertThat(response.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
      assertThat(response.probationPractitionerName)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner!!.name.getNameAsString())
      assertThat(response.probationPractitionerEmail)
        .isEqualTo(nDeliusPersonalDetails.probationPractitioner.email)
      assertThat(response.currentlyAllocatedGroupId).isNull()
      assertThat(response.currentlyAllocatedGroupCode).isNull()
      assertThat(response.pdu).isEqualTo(nDeliusPersonalDetails.probationDeliveryUnit.description)
      assertThat(response.reportingTeam).isEqualTo(nDeliusPersonalDetails.team.description)
      assertThat(response.isLAO).isFalse()
    }

    @Test
    fun `should return forbidden when nDelius access is denied`() {
      // Given
      nDeliusApiStubs.stubAccessCheck(granted = true)

      val referralEntity = ReferralEntityFactory().produce()
      nDeliusApiStubs.stubAccessCheckMixed(
        excludedCrns = listOf(referralEntity.crn),
      )
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      oasysApiStubs.stubSuccessfulPniResponseWithLdc(referralEntity.crn)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      // When & Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.FORBIDDEN.value(),
      )
    }

    @Test
    fun `should return forbidden when authenticated user is present in PAC excludedFrom`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        referralEntity.crn,
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange("AUTH_ADM")),
      )

      // When & Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.FORBIDDEN.value(),
      )
    }

    @Test
    fun `should return 404 when referral is not found`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${UUID.randomUUID()}",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should update LDC status when PNI response indicates LDC is present with subTotal 3 or higher`() {
      // Given
      val referralEntity = ReferralEntityFactory()
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      // Stub PNI response with LDC subTotal >= 3 (threshold)
      val ldcWithHighSubTotal = Ldc(
        score = 0,
        subTotal = 4, // >= 3, so hasLdc() should return true
      )
      oasysApiStubs.stubSuccessfulPniResponseWithLdc(referralEntity.crn, ldcWithHighSubTotal)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)

      val updatedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      assertThat(updatedReferral.referralLdcHistories).isNotEmpty()
      val latestLdcEntry = updatedReferral.referralLdcHistories.maxByOrNull { it.createdAt!! }
      assertThat(latestLdcEntry?.hasLdc).isTrue()
    }

    @Test
    fun `should not indicate LDC when PNI response has low LDC subTotal below 3`() {
      // Given
      val referralEntity = ReferralEntityFactory()
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      // Stub PNI response with LDC subTotal < 3 (threshold)
      val ldcWithLowSubTotal = Ldc(
        score = 5,
        subTotal = 2, // < 3, so hasLdc() should return false
      )
      oasysApiStubs.stubSuccessfulPniResponseWithLdc(referralEntity.crn, ldcWithLowSubTotal)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)

      val updatedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      assertThat(updatedReferral.referralLdcHistories).isNotEmpty()
      val latestLdcEntry = updatedReferral.referralLdcHistories.maxByOrNull { it.createdAt!! }
      assertThat(latestLdcEntry?.hasLdc).isFalse()
    }

    @Test
    fun `should not update LDC when PNI response has null LDC assessment`() {
      // Given
      val referralEntity = ReferralEntityFactory()
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      // Stub PNI response without LDC (default factory creates null LDC)
      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)

      val updatedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      assertThat(updatedReferral.referralLdcHistories).isNotEmpty()
      val latestLdcEntry = updatedReferral.referralLdcHistories.maxByOrNull { it.createdAt!! }
      assertThat(latestLdcEntry?.hasLdc).isFalse()
    }

    @Test
    fun `should update cohort when user has not overwritten cohort entry and cohort has changed`() {
      // Given
      val referralEntity = ReferralEntityFactory()
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)

      val updatedReferral = referralRepository.findByCrn(referralEntity.crn).first()
      assertThat(updatedReferral.referralCohortHistories).isNotEmpty()
      val latestCohortEntry = updatedReferral.referralCohortHistories.maxByOrNull { it.createdAt }
      assertThat(latestCohortEntry?.cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
    }

    @Test
    fun `should not update cohort when user has overwritten cohort entry and cohort has changed`() {
      // Given
      val referralEntity = ReferralEntityFactory()
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory =
        ReferralCohortHistoryFactory()
          .withReferral(referralEntity)
          .withCohort(OffenceCohort.GENERAL_OFFENCE)
          .withCreatedBy("TEST_USER").produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)

      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)

      val updatedReferral = referralRepository.findByCrn(referralEntity.crn).first()
      assertThat(updatedReferral.referralCohortHistories).isNotEmpty()
      val latestCohortEntry = updatedReferral.referralCohortHistories.maxByOrNull { it.createdAt }
      assertThat(latestCohortEntry?.cohort).isEqualTo(OffenceCohort.GENERAL_OFFENCE)
    }

    @Test
    fun `should return referral details when another user is excluded`() {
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

      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)
      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // The authenticated test user is AUTH_ADM; another user is excluded.
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        referralEntity.crn,
        excludedFrom = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange("EXCLUDED_USER")),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.isLAO).isTrue()
    }

    @Test
    fun `should return referral details when authenticated user is only in restrictedTo`() {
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

      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)
      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // restrictedTo alone must not trigger ReferralService's exclusion guard.
      probationAccessControlApiStubs.stubCaseAccessByCrn(
        referralEntity.crn,
        restrictedTo = listOf(probationAccessControlApiStubs.createAllCaseAccessUsernameRange("AUTHORIZED_USER")),
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.isLAO).isTrue()
    }

    @Test
    fun `should return referral details with isLAO false when offender has no excluded or restricted access`() {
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

      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      val nDeliusPersonalDetails = NDeliusPersonalDetailsFactory().produce()

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(referralEntity.crn, referralEntity.eventNumber)
      oasysApiStubs.stubSuccessfulPniResponse(referralEntity.crn)

      // Stub explicit open access (no excludedFrom or restrictedTo)
      probationAccessControlApiStubs.stubCaseAccessByCrn(referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralDetails>() {},
      )

      // Then
      assertThat(response.id).isEqualTo(savedReferral.id)
      assertThat(response.crn).isEqualTo(savedReferral.crn)
      assertThat(response.isLAO).isFalse()
    }
  }

  @Nested
  @DisplayName("Get personal details endpoint")
  inner class GetPersonalDetails {
    @Test
    fun `should resolve and persist event number when referral event number is zero`() {
      val nDeliusPersonalDetails =
        NDeliusPersonalDetailsFactory().withDateOfBirth(LocalDate.of(1990, 1, 1)).produce()
      val referralEntity = ReferralEntityFactory()
        .withCrn(nDeliusPersonalDetails.crn)
        .withEventNumber(0)
        .withSourcedFrom(ReferralEntitySourcedFrom.REQUIREMENT)
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      val primaryPdu = NDeliusApiProbationDeliveryUnit(
        code = "PDU001",
        description = "East Sussex",
      )

      val primaryOffices = listOf(
        CodeDescription(
          code = "OFFICE-CODE-123",
          description = "Brighton and Hove: Probation Office",
        ),
      )

      val managerDetails = RequirementOrLicenceConditionManager(
        staff = RequirementStaff(
          code = "STAFF001",
          name = FullName(forename = "Jane", surname = "Smith"),
        ),
        team = CodeDescription("TEAM001", "Primary Team"),
        probationDeliveryUnit = primaryPdu,
        region = CodeDescription(code = "REGION001", description = "Test Region"),
        officeLocations = primaryOffices,
      )

      val requirementResponse = NDeliusCaseRequirementOrLicenceConditionResponse(
        manager = managerDetails,
        probationDeliveryUnits = emptyList(),
        eventNumber = 3,
      )
      nDeliusApiStubs.stubSuccessfulRequirementManagerResponse(
        referralEntity.crn,
        referralEntity.eventId!!,
        requirementResponse,
      )

      performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/personal-details",
        returnType = object : ParameterizedTypeReference<PersonalDetails>() {},
      )

      val updatedReferral = referralRepository.findById(savedReferral.id!!).orElseThrow()
      assertThat(updatedReferral.eventNumber).isEqualTo(3)
    }

    @Test
    fun `should return personal details when access granted is true`() {
      val nDeliusPersonalDetails =
        NDeliusPersonalDetailsFactory().withDateOfBirth(LocalDate.of(1990, 1, 1)).produce()
      val referralEntity = ReferralEntityFactory()
        .withCrn(nDeliusPersonalDetails.crn)
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${referralEntity.id}/personal-details",
        returnType = object : ParameterizedTypeReference<PersonalDetails>() {},
      )

      assertThat(response).hasFieldOrProperty("crn")
      assertThat(response).hasFieldOrProperty("personName")
      assertThat(response).hasFieldOrProperty("dateOfBirth")
      assertThat(response).hasFieldOrProperty("ethnicity")
      assertThat(response).hasFieldOrProperty("age")
      assertThat(response).hasFieldOrProperty("gender")
      assertThat(response).hasFieldOrProperty("setting")
      assertThat(response).hasFieldOrProperty("probationDeliveryUnit")

      assertThat(response.crn).isEqualTo(nDeliusPersonalDetails.crn)
      assertThat(response.personName.forename).isEqualTo(nDeliusPersonalDetails.name.forename)
      assertThat(response.personName.surname).isEqualTo(nDeliusPersonalDetails.name.surname)
      assertThat(response.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
      assertThat(response.ethnicity).isEqualTo(nDeliusPersonalDetails.ethnicity?.description)
      assertThat(response.age).isEqualTo(nDeliusPersonalDetails.age)
      assertThat(response.gender).isEqualTo(nDeliusPersonalDetails.sex.description)
      assertThat(response.setting).isEqualTo(referralEntity.setting)
      assertThat(response.probationDeliveryUnit)
        .isEqualTo(nDeliusPersonalDetails.probationDeliveryUnit.description)
    }

    @Test
    fun `should return personal details when access granted is true when ethnicity is null`() {
      val nDeliusPersonalDetails =
        NDeliusPersonalDetailsFactory().withEthnicity(null).withDateOfBirth(LocalDate.of(1990, 1, 1)).produce()
      val referralEntity = ReferralEntityFactory()
        .withCrn(nDeliusPersonalDetails.crn)
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)
      nDeliusApiStubs.stubPersonalDetailsResponse(nDeliusPersonalDetails)
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${referralEntity.id}/personal-details",
        returnType = object : ParameterizedTypeReference<PersonalDetails>() {},
      )

      assertThat(response).hasFieldOrProperty("crn")
      assertThat(response).hasFieldOrProperty("personName")
      assertThat(response).hasFieldOrProperty("dateOfBirth")
      assertThat(response).hasFieldOrProperty("ethnicity")
      assertThat(response).hasFieldOrProperty("age")
      assertThat(response).hasFieldOrProperty("gender")
      assertThat(response).hasFieldOrProperty("setting")
      assertThat(response).hasFieldOrProperty("probationDeliveryUnit")

      assertThat(response.crn).isEqualTo(nDeliusPersonalDetails.crn)
      assertThat(response.personName.forename).isEqualTo(nDeliusPersonalDetails.name.forename)
      assertThat(response.personName.surname).isEqualTo(nDeliusPersonalDetails.name.surname)
      assertThat(response.dateOfBirth).isEqualTo(nDeliusPersonalDetails.dateOfBirth)
      assertThat(response.ethnicity).isNull()
      assertThat(response.age).isEqualTo(nDeliusPersonalDetails.age)
      assertThat(response.gender).isEqualTo(nDeliusPersonalDetails.sex.description)
      assertThat(response.setting).isEqualTo(referralEntity.setting)
      assertThat(response.probationDeliveryUnit)
        .isEqualTo(nDeliusPersonalDetails.probationDeliveryUnit.description)
    }

    @Test
    fun `should return 404 when referral is not found`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${UUID.randomUUID()}/personal-details",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get offence history endpoint")
  inner class GetOffenceHistory {
    @Test
    fun `should return offence history for existing referral with offence history`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      val offences = OffencesFactory()
        .withMainOffence(
          OffenceFactory()
            .withMainCategoryCode("56")
            .withSubCategoryCode("01")
            .withMainCategoryDescription("Stealing from shops and stalls")
            .withSubCategoryDescription("Not eating enough vegetables")
            .withDate(LocalDate.of(2023, 1, 1))
            .produce(),
        )
        .withAdditionalOffences(
          listOf(
            OffenceFactory()
              .withMainCategoryCode("23")
              .withSubCategoryCode("13")
              .withMainCategoryDescription("Jaywalking")
              .withSubCategoryDescription("Steeple chase")
              .withDate(LocalDate.of(2020, 6, 13))
              .produce(),
          ),
        ).produce()

      nDeliusApiStubs.stubSuccessfulOffencesResponse(
        referralEntity.crn,
        referralEntity.eventNumber.toString(),
        offences,
      )
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/offence-history",
        returnType = object : ParameterizedTypeReference<OffenceHistory>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.mainOffence.offence).isEqualTo("Stealing from shops and stalls")
      assertThat(response.mainOffence.offenceCode).isEqualTo("56")
      assertThat(response.mainOffence.categoryCode).isEqualTo("01")
      assertThat(response.mainOffence.category).isEqualTo("Not eating enough vegetables")
      assertThat(response.mainOffence.offenceDate).isEqualTo(LocalDate.of(2023, 1, 1))
      assertThat(response.importedDate).isEqualTo(LocalDate.now())

      assertThat(response.additionalOffences).hasSize(1)
      val additionalOffence = response.additionalOffences[0]
      assertThat(additionalOffence.offence).isEqualTo("Jaywalking")
      assertThat(additionalOffence.offenceCode).isEqualTo("23")
      assertThat(additionalOffence.categoryCode).isEqualTo("13")
      assertThat(additionalOffence.category).isEqualTo("Steeple chase")
      assertThat(additionalOffence.offenceDate).isEqualTo(LocalDate.of(2020, 6, 13))
    }

    @Test
    fun `should return forbidden when access denied`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/referral-details/${savedReferral.id}/offence-history")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `should return 404 when referral is not found`() {
      // Given
      val unknownReferralId = UUID.randomUUID()

      // When & Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/$unknownReferralId/offence-history",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 404 when referral exists but no offence history exists for referral`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      nDeliusApiStubs.stubNotFoundOffencesResponse(savedReferral.crn, savedReferral.eventNumber.toString())
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      // When & Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/offence-history",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return BAD REQUEST 400 when attempting to find offence history for a referral without an event number`() {
      // Given
      val referralEntity = ReferralEntityFactory()
        .withEventNumber(null)
        .produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      // When & Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/offence-history",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.BAD_REQUEST.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get sentence information endpoint")
  inner class GetSentenceInformation {
    @Test
    fun `should return sentence information for a referral on a licence condition`() {
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val nDeliusSentenceResponse: NDeliusSentenceResponse = NDeliusSentenceResponseFactory()
        .withLicenceConditions(createCodeDescriptionList(2))
        .withLicenceExpiryDate(LocalDate.now().plusYears(1))
        .produce()
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(
        referralEntity.crn,
        referralEntity.eventNumber,
        nDeliusSentenceResponse,
      )
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${referralEntity.id}/sentence-information",
        returnType = object : ParameterizedTypeReference<SentenceInformation>() {},
      )

      assertThat(response).hasFieldOrProperty("sentenceType")
      assertThat(response).hasFieldOrProperty("releaseType")
      assertThat(response).hasFieldOrProperty("licenceConditions")
      assertThat(response).hasFieldOrProperty("licenceEndDate")
      assertThat(response).hasFieldOrProperty("postSentenceSupervisionStartDate")
      assertThat(response).hasFieldOrProperty("postSentenceSupervisionEndDate")
      assertThat(response).hasFieldOrProperty("twoThirdsPoint")
      assertThat(response).hasFieldOrProperty("orderRequirements")
      assertThat(response).hasFieldOrProperty("orderEndDate")
      assertThat(response).hasFieldOrProperty("dateRetrieved")

      assertThat(response.sentenceType).isEqualTo(nDeliusSentenceResponse.description)
      assertThat(response.releaseType).isEqualTo(nDeliusSentenceResponse.releaseType)
      assertThat(response.licenceEndDate).isEqualTo(nDeliusSentenceResponse.licenceExpiryDate)
      assertThat(response.postSentenceSupervisionStartDate)
        .isEqualTo(nDeliusSentenceResponse.licenceExpiryDate!!.plusDays(1))
    }

    @Test
    fun `should throw error when event number is null`() {
      val referralEntity = ReferralEntityFactory().withEventNumber(null).produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${referralEntity.id}/sentence-information",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.BAD_REQUEST.value(),
      )
    }

    @Test
    fun `should return forbidden when access denied`() {
      nDeliusApiStubs.stubAccessCheck(granted = false)
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      nDeliusApiStubs.stubSuccessfulSentenceInformationResponse(
        referralEntity.crn,
        referralEntity.eventNumber,
      )

      webTestClient
        .method(HttpMethod.GET)
        .uri("/referral-details/${referralEntity.id}/sentence-information")
        .contentType(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_OTHER")))
        .accept(MediaType.APPLICATION_JSON)
        .exchange()
        .expectStatus().isEqualTo(HttpStatus.FORBIDDEN)
        .expectBody(object : ParameterizedTypeReference<ErrorResponse>() {})
        .returnResult().responseBody!!
    }

    @Test
    fun `should return 404 when referral is not found`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${UUID.randomUUID()}/sentence-information",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Update the Status of a Referral")
  inner class UpdateReferralStatusHistory {
    @Test
    fun `should update the Status of a Referral that exists`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()

      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )

      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )

      assertThat(testDataGenerator.getReferralById(referralEntity.id!!).statusHistories).hasSize(1)
      val userFullName = "John Smith"
      manageUsersApiStubs.stubUserResponse(UserDtoFactory().withName(userFullName).produce())

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.POST,
        uri = "/referral/${referralEntity.id}/status-history",
        body = CreateReferralStatusHistory(
          referralStatusDescriptionId = UUID.fromString("76b2f8d8-260c-4766-a716-de9325292609"),
          additionalDetails = "This is a test comment",
        ),
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      val updatedReferralResult = testDataGenerator.getReferralById(referralEntity.id!!)
      assertThat(updatedReferralResult.statusHistories).hasSize(2)
      assertThat(
        updatedReferralResult.statusHistories.first().additionalDetails,
      ).isEqualTo("This is a test comment")
      assertThat(updatedReferralResult.statusHistories.first().createdByFullName).isEqualTo(userFullName)
    }
  }

  @Nested
  @DisplayName("Get the Referral Status history for a Referral")
  inner class GetReferralStatusHistory {
    @Test
    fun `should get the Referral Status history for a Referral that exists`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()

      val userFullName = "John Smith"
      val statusHistory = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.of(2025, 9, 1, 12, 0))
        .withCreatedByFullName(userFullName)
        .produce(
          referralEntity,
          referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
        )

      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )

      val secondStatusHistory = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.of(2025, 9, 15, 20, 30))
        .withCreatedByFullName(userFullName)
        .produce(
          referralEntity,
          referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)!!,
        )

      testDataGenerator.createReferralStatusHistory(secondStatusHistory)

      assertThat(testDataGenerator.getReferralById(referralEntity.id!!).statusHistories).hasSize(2)

      // When
      val body = performRequestAndExpectStatusAndReturnBody(
        httpMethod = HttpMethod.GET,
        uri = "/referral/${referralEntity.id}/status-history",
        body = CreateReferralStatusHistory(
          referralStatusDescriptionId = UUID.fromString("76b2f8d8-260c-4766-a716-de9325292609"),
          additionalDetails = "This is a test comment",
        ),
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      // Then
      body.jsonPath("$[0].referralStatusDescriptionId")
        .isEqualTo(referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)?.id)
      body.jsonPath("$[0].referralStatusDescriptionName").isEqualTo("Awaiting assessment")
      body.jsonPath("$[0].updatedByFullName").isEqualTo(userFullName)

      body.jsonPath("$[1].referralStatusDescriptionId")
        .isEqualTo(referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id)
      body.jsonPath("$[1].referralStatusDescriptionName").isEqualTo("Awaiting allocation")
      body.jsonPath("$[1].updatedByFullName").isEqualTo(userFullName)
    }
  }

  @Nested
  @DisplayName("Multi-Endpoint Concurrent Requests avoid deadlock")
  inner class MultiEndpointConcurrentRequests {
    @Test
    fun `should handle concurrent requests to multiple different endpoints without deadlock`() {
      // Test may have issues when run as part of full build due to large number of calls.
      // Works at time of writing, but may need to be re-evaluated if test fails in future.
      val groupAllocateGroup = testGroupHelper.createGroup(groupCode = "MULTI_GROUP_ALLOC")
      val addToGroupGroup = testGroupHelper.createGroup(groupCode = "MULTI_GROUP_ADD")

      // Create 6 referrals - 2 for status updates, 1 each for other operations
      val statusUpdateReferrals = listOf(
        testReferralHelper.createReferral(crn = "MULTIEND00001"),
        testReferralHelper.createReferral(crn = "MULTIEND00002"),
      )
      val cohortUpdateReferrals = listOf(
        testReferralHelper.createReferral(crn = "MULTIEND00003"),
      )
      val groupAllocateReferrals = listOf(
        testReferralHelper.createReferral(crn = "MULTIEND00004"),
      )
      val directStatusUpdateReferrals = listOf(
        testReferralHelper.createReferral(crn = "MULTIEND00005"),
      )
      val addToGroupReferrals = listOf(
        testReferralHelper.createReferral(crn = "MULTIEND00006"),
      )

      // Mock nDelius to validate sentence data exists (required by new allocation validation)
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val startLatch = java.util.concurrent.CountDownLatch(1)
      val failures = mutableListOf<String>()

      // When: Spawn 6 threads - 2 for status updates, 1 each for other endpoint types, all starting simultaneously
      val statusUpdateThreads = statusUpdateReferrals.map { referral ->
        kotlin.concurrent.thread {
          try {
            startLatch.await()
            // Awaiting allocation is a valid transition from the initial 'Awaiting assessment' state
            val awaitingAllocation =
              referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id
            performRequestAndExpectStatus(
              httpMethod = HttpMethod.POST,
              uri = "/referral/${referral.id}/status-history",
              body = CreateReferralStatusHistory(
                referralStatusDescriptionId = awaitingAllocation!!,
                additionalDetails = "multi-endpoint-status-update",
              ),
              expectedResponseStatus = HttpStatus.OK.value(),
            )
          } catch (ex: Throwable) {
            failures.add("Status update failed for ${referral.crn}: ${ex.javaClass.simpleName}: ${ex.message}")
          }
        }
      }

      val cohortUpdateThreads = cohortUpdateReferrals.map { referral ->
        kotlin.concurrent.thread {
          try {
            startLatch.await()
            performRequestAndExpectStatus(
              httpMethod = HttpMethod.PUT,
              uri = "/referral/${referral.id}/update-cohort",
              body = UpdateCohort(OffenceCohort.SEXUAL_OFFENCE),
              expectedResponseStatus = HttpStatus.OK.value(),
            )
          } catch (ex: Throwable) {
            failures.add("Cohort update failed for ${referral.crn}: ${ex.javaClass.simpleName}: ${ex.message}")
          }
        }
      }

      val groupAllocateThreads = groupAllocateReferrals.map { referral ->
        kotlin.concurrent.thread {
          try {
            startLatch.await()
            val allocateRequest =
              uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AllocateToGroupRequest(
                additionalDetails = "multi-endpoint-group-allocate",
              )
            performRequestAndExpectStatus(
              httpMethod = HttpMethod.POST,
              uri = "/group/${groupAllocateGroup.id}/allocate/${referral.id}",
              body = allocateRequest,
              expectedResponseStatus = HttpStatus.OK.value(),
            )
          } catch (ex: Throwable) {
            failures.add("Group allocate failed for ${referral.crn}: ${ex.javaClass.simpleName}: ${ex.message}")
          }
        }
      }

      val directStatusUpdateThreads = directStatusUpdateReferrals.map { referral ->
        kotlin.concurrent.thread {
          try {
            startLatch.await()
            // Awaiting allocation is a valid transition from the initial 'Awaiting assessment' state
            val awaitingAllocation =
              referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)?.id
            performRequestAndExpectStatus(
              httpMethod = HttpMethod.POST,
              uri = "/referral/${referral.id}/status-history",
              body = CreateReferralStatusHistory(
                referralStatusDescriptionId = awaitingAllocation!!,
                additionalDetails = "direct-status-update-test",
              ),
              expectedResponseStatus = HttpStatus.OK.value(),
            )
          } catch (ex: Throwable) {
            failures.add("Direct status update failed for ${referral.crn}: ${ex.javaClass.simpleName}: ${ex.message}")
          }
        }
      }

      val addToGroupThreads = addToGroupReferrals.map { referral ->
        kotlin.concurrent.thread {
          try {
            startLatch.await()
            val allocateRequest =
              uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.AllocateToGroupRequest(
                additionalDetails = "add-to-group-test",
              )
            performRequestAndExpectStatus(
              httpMethod = HttpMethod.POST,
              uri = "/group/${addToGroupGroup.id}/allocate/${referral.id}",
              body = allocateRequest,
              expectedResponseStatus = HttpStatus.OK.value(),
            )
          } catch (ex: Throwable) {
            failures.add("Add to group failed for ${referral.crn}: ${ex.javaClass.simpleName}: ${ex.message}")
          }
        }
      }

      // Start all threads simultaneously
      startLatch.countDown()
      val allThreads =
        statusUpdateThreads + cohortUpdateThreads + groupAllocateThreads + directStatusUpdateThreads + addToGroupThreads
      allThreads.forEach { it.join() }

      // Then: Assert all operations completed successfully
      assertThat(failures).isEmpty()
    }
  }

  @Nested
  @DisplayName("Update cohort of referral")
  inner class UpdateReferralCohort {
    @Test
    fun `should update referral with cohort information`() {
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory =
        ReferralCohortHistoryFactory().withReferral(referralEntity).withCohort(OffenceCohort.SEXUAL_OFFENCE).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/referral/${referralEntity.id}/update-cohort",
        body = UpdateCohort(OffenceCohort.SEXUAL_OFFENCE),
        expectedResponseStatus = HttpStatus.OK.value(),
      )

      val referralById = testDataGenerator.getReferralById(referralEntity.id!!)
      assertThat(referralById.referralCohortHistories.first().cohort).isEqualTo(OffenceCohort.SEXUAL_OFFENCE)
    }

    @Test
    fun `should return 404 when referral is not found`() {
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.PUT,
        uri = "/referral/${UUID.randomUUID()}/update-cohort",
        body = UpdateCohort(OffenceCohort.SEXUAL_OFFENCE),
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get manager for referral endpoint")
  inner class GetManagerForReferral {
    @Test
    fun `should return manager details when requirement is found`() {
      val crn = "X123456"
      val eventId = "REQ001"
      val referralEntity = ReferralEntityFactory()
        .withCrn(crn)
        .withEventId(eventId)
        .withSourcedFrom(null)
        .produce()

      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )
      val savedReferral = referralRepository.findByCrn(crn)[0]

      // Use the existing wiremock mappings that return successful responses for requirement lookup
      nDeliusApiStubs.stubAccessCheck(granted = true, crn)
      val expectedManager = RequirementOrLicenceConditionManager(
        staff = RequirementStaff(
          code = "STAFF001",
          name = FullName(forename = "Wiremocked-Sarah", surname = "Johnson"),
        ),
        team = CodeDescription(code = "TEAM001", description = "(Wiremocked) Community Offender Management Team"),
        probationDeliveryUnit = NDeliusApiProbationDeliveryUnit(
          code = "PDU001",
          description = "(Wiremocked) London PDU",
        ),
        region = CodeDescription(code = "REGION001", description = "Test Region"),
        officeLocations = listOf(
          CodeDescription(code = "OFF001", description = "(Wiremocked) Waterloo Office"),
          CodeDescription(code = "OFF002", description = "(Wiremocked) Victoria Office"),
        ),
      )

      val requirementResponse =
        NDeliusCaseRequirementOrLicenceConditionResponse(manager = expectedManager, eventNumber = 1)
      nDeliusApiStubs.stubSuccessfulRequirementManagerResponse("X123456", "REQ001", requirementResponse)

      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/manager",
        returnType = object : ParameterizedTypeReference<RequirementOrLicenceConditionManager>() {},
      )

      // Verify the response contains the mocked data from nDeliusMock.json
      assertThat(response.staff.code).isEqualTo("STAFF001")
      assertThat(response.staff.name.forename).isEqualTo("Wiremocked-Sarah")
      assertThat(response.staff.name.surname).isEqualTo("Johnson")
      assertThat(response.team.code).isEqualTo("TEAM001")
      assertThat(response.team.description).isEqualTo("(Wiremocked) Community Offender Management Team")
      assertThat(response.probationDeliveryUnit.code).isEqualTo("PDU001")
      assertThat(response.probationDeliveryUnit.description).isEqualTo("(Wiremocked) London PDU")
      assertThat(response.officeLocations).hasSize(2)
      assertThat(response.officeLocations[0].code).isEqualTo("OFF001")
      assertThat(response.officeLocations[0].description).isEqualTo("(Wiremocked) Waterloo Office")
      assertThat(response.officeLocations[1].code).isEqualTo("OFF002")
      assertThat(response.officeLocations[1].description).isEqualTo("(Wiremocked) Victoria Office")
    }

    @Test
    fun `should return 404 when referral does not exist`() {
      val nonExistentReferralId = UUID.randomUUID()

      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/$nonExistentReferralId/manager",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get preferred delivery locations for referral endpoint")
  inner class GetPreferredDeliveryLocations {
    @Test
    fun `should return preferred delivery locations when referral has delivery location preferences`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val probationDeliveryUnit = PreferredDeliveryLocationProbationDeliveryUnitEntity(
        id = null,
        deliusCode = "PDU001",
        deliusDescription = "Test PDU",
      )
      testDataGenerator.createPreferredDeliveryLocationProbationDeliveryUnit(probationDeliveryUnit)

      val deliveryLocationPreference = DeliveryLocationPreferenceEntity(
        referral = savedReferral,
        locationsCannotAttendText = "Cannot attend evening sessions",
      )

      val preferredLocation1 = PreferredDeliveryLocationEntity(
        deliusCode = "LOC001",
        deliusDescription = "London Office",
        preferredDeliveryLocationProbationDeliveryUnit = probationDeliveryUnit,
      )
      testDataGenerator.createPreferredDeliveryLocation(preferredLocation1)
      val preferredLocation2 = PreferredDeliveryLocationEntity(
        deliusCode = "LOC002",
        deliusDescription = "Manchester Office",
        preferredDeliveryLocationProbationDeliveryUnit = probationDeliveryUnit,
      )
      testDataGenerator.createPreferredDeliveryLocation(preferredLocation2)

      deliveryLocationPreference.preferredDeliveryLocations = mutableSetOf(preferredLocation1, preferredLocation2)

      testDataGenerator.createDeliveryLocationPreference(deliveryLocationPreference)

      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/delivery-location-preferences",
        returnType = object : ParameterizedTypeReference<DeliveryLocationPreferences>() {},
      )

      // Then
      assertThat(response.canAttendLocations).hasSize(2)
      assertThat(response.canAttendLocations).containsExactlyInAnyOrder("London Office", "Manchester Office")
      assertThat(response.cannotAttendLocations).isEqualTo("Cannot attend evening sessions")
    }

    @Test
    fun `should return empty DeliveryLocationPreferences when referral has no delivery location preferences`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val probationDeliveryUnit = PreferredDeliveryLocationProbationDeliveryUnitEntity(
        deliusCode = "PDU001",
        deliusDescription = "Test PDU",
      )
      testDataGenerator.createPreferredDeliveryLocationProbationDeliveryUnit(probationDeliveryUnit)
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/delivery-location-preferences",
        returnType = object : ParameterizedTypeReference<DeliveryLocationPreferences>() {},
      )

      // Then
      assertThat(response.canAttendLocations).isEmpty()
      assertThat(response.cannotAttendLocations).isNull()
      assertThat(response.createdBy).isNull()
      assertThat(response.lastUpdatedAt).isNull()
    }

    @Test
    fun `should return 404 when referral does not exist`() {
      // Given
      val nonExistentReferralId = UUID.randomUUID()

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/$nonExistentReferralId/delivery-location-preferences",
        object : ParameterizedTypeReference<ErrorResponse>() {},
        HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return 200 with empty delivery location preferences when delivery location details do not exist for referral`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      nDeliusApiStubs.stubAccessCheck(granted = true, referralEntity.crn)

      // When
      val result = performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/referral-details/${savedReferral.id}/delivery-location-preferences",
        object : ParameterizedTypeReference<DeliveryLocationPreferences>() {},
        HttpStatus.OK.value(),
      )

      assertThat(result.cannotAttendLocations).isNull()
      assertThat(result.canAttendLocations).isEmpty()
      assertThat(result.lastUpdatedAt).isNull()
    }
  }

  @Nested
  @DisplayName("Get possible transitions endpoint")
  inner class GetStatusTransitionsForReferral {
    @Test
    fun `should return the status data for the ui form based on a referral id`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/status-transitions/referral/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralStatusTransitions>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.currentStatus.title).isEqualTo("Awaiting assessment")
      assertThat(response.availableStatuses).isNotEmpty
      assertThat(response.availableStatuses.first { it.status == "Awaiting allocation" }.transitionDescription)
        .isEqualTo("The person has been assessed as suitable and can be allocated to a group, either for the first time or if they have been bus-stopped.")
    }

    @Test
    fun `should return filter out statuses when isVisible false`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]
      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/status-transitions/referral/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralStatusTransitions>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.currentStatus.title).isEqualTo("On programme")
      assertThat(response.availableStatuses).isNotEmpty
      assertThat(response.availableStatuses.map { it.status }).doesNotContain("Programme complete")
    }

    @Test
    fun `should return attendance history as part of the referral status transitions`() {
      // Given
      val programmeTemplate = testDataGenerator.createAccreditedProgrammeTemplate("Test Programme")
      val module = testDataGenerator.createModule(programmeTemplate, "Pre-group one-to-one", 1)
      val sessionTemplate = testDataGenerator.createModuleSessionTemplate(
        ModuleSessionTemplateEntity(
          module = module,
          sessionNumber = 2,
          sessionType = SessionType.ONE_TO_ONE,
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

      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      testDataGenerator.createReferralWithStatusHistory(referralEntity, statusHistory)
      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      val programmeGroupMembershipList = testDataGenerator.allocateReferralsToGroup(listOf(savedReferral), group)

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

      testDataGenerator.createNDeliusAppointment(session, savedReferral)

      assertThat(session.sessionFacilitators).isEmpty()
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      stubAuthTokenEndpoint()

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/status-transitions/referral/${savedReferral.id}",
        returnType = object : ParameterizedTypeReference<ReferralStatusTransitions>() {},
      )

      // Then
      assertThat(response).isNotNull()
      assertThat(response.currentGroupDetails).isNotNull()
      assertThat(response.currentGroupDetails?.attendanceHistories).isNotEmpty()
      assertThat(response.currentGroupDetails?.attendanceHistories[0]?.attendanceStatus).isEqualTo("Attended - Complied")
      assertThat(response.currentGroupDetails?.attendanceHistories[0]?.hasNotes).isTrue()
      assertThat(response.currentGroupDetails?.attendanceHistories[0]?.sessionName).isEqualTo("Test Session Template")
      assertThat(response.currentGroupDetails?.attendanceHistories[0]?.isCatchup).isFalse()
    }

    @Test
    fun `should return empty list when referral status description does not exist`() {
      // Given
      val nonExistentId = UUID.randomUUID()

      // When
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "bff/status-transitions/referral/$nonExistentId",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }
  }

  @Nested
  @DisplayName("Get possible transitions endpoint for Remove from Group form")
  inner class GetRemoveFromGroupStatusTransitions {
    @Test
    fun `should return the status data for the ui form based on a referral id`() {
      // Given
      val theGroup = testGroupHelper.createGroup(groupCode = "AAA111")
      nDeliusApiStubs.stubSuccessfulPostAppointmentsResponse()

      val referralEntity = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ALLOCATION)!!,
      )

      programmeGroupMembershipService.allocateReferralToGroup(referralEntity.id!!, theGroup.id!!, "", "")

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/remove-from-group/${referralEntity.id}",
        returnType = object : ParameterizedTypeReference<RemoveReferralFromGroupStatusTransitions>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.currentStatus.title).isEqualTo("Scheduled")
      assertThat(response.availableStatuses).isNotEmpty
    }

    @Test
    fun `should return the correct ordered status for a referral with an On programme status`() {
      // Given
      testDataCleaner.cleanAllTables()

      val referralEntity = testReferralHelper.createReferralAndUpdateStatus(
        referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)!!,
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/remove-from-group/${referralEntity.id}",
        returnType = object : ParameterizedTypeReference<RemoveReferralFromGroupStatusTransitions>() {},
      )

      // Then
      assertThat(response).isNotNull
      assertThat(response.currentStatus.title).isEqualTo("On programme")
      assertThat(response.availableStatuses).isNotEmpty
      assertThat(response.availableStatuses).hasSize(8)
      assertThat(response.availableStatuses.map { it.status }).containsOnly(
        "Breach",
        "Recall",
        "Return to court",
        "Awaiting assessment",
        "Awaiting allocation",
        "Suitable but not ready",
        "On hold",
        "Withdrawn",
      )
      assertThat(response.availableStatuses.map { it.status }).containsSequence(
        "Awaiting assessment",
        "Awaiting allocation",
        "Suitable but not ready",
        "Return to court",
        "Breach",
        "Recall",
        "On hold",
        "Withdrawn",
      )
    }
  }

  @Nested
  @DisplayName("Get referral attendance history endpoint")
  inner class GetReferralAttendanceHistory {
    private fun moveGroupSessionsIntoThePast(groupId: UUID) {
      val sessions = sessionRepository.findByProgrammeGroupId(groupId)
      sessions.forEach { session ->
        session.startsAt = session.startsAt.minusWeeks(8)
        session.endsAt = session.endsAt.minusWeeks(8)
      }
      sessionRepository.saveAll(sessions)
    }

    @Test
    fun `should return attendance history with sessions when referral has attended sessions`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      testGroupHelper.allocateToGroup(group, referral)
      moveGroupSessionsIntoThePast(group.id!!)

      val session = sessionRepository.findByProgrammeGroupId(group.id!!).find { it.sessionType == SessionType.GROUP }!!
      val attendee = session.attendees.first()

      // Record first attendance
      val firstAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.ATTC,
            sessionNotes = "First attendance notes",
          ),
        ),
      )
      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()
      performRequestAndExpectStatusWithBody(
        expectedResponseStatus = HttpStatus.CREATED.value(),
        httpMethod = HttpMethod.POST,
        uri = "/session/${session.id}/attendance",
        body = firstAttendanceRequest,
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
      )

      // Record second attendance (updating the same attendee on the same session)
      val secondAttendanceRequest = SessionAttendance(
        attendees = listOf(
          SessionAttendee(
            referralId = attendee.referralId,
            outcomeCode = SessionAttendanceNDeliusCode.ATTC,
            sessionNotes = "Second attendance notes",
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

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/referral/${referral.id}/attendance-history",
        returnType = object : ParameterizedTypeReference<AttendanceHistoryResponse>() {},
      )

      // Then
      assertThat(response.popName.forename).isEqualTo("Alex")
      assertThat(response.popName.surname).isEqualTo("River")
      assertThat(response.currentlyAllocatedGroupCode).isEqualTo(group.code)
      assertThat(response.currentlyAllocatedGroupId).isEqualTo(group.id)
      assertThat(response.attendanceHistory).hasSizeGreaterThan(1)
      val attendedSession = response.attendanceHistory.single { it.sessionId == session.id }
      assertThat(attendedSession.attendanceStatus).isEqualTo("Attended - Complied")
      assertThat(attendedSession.hasNotes).isTrue()
      assertThat(attendedSession.groupId).isEqualTo(group.id)
      assertThat(attendedSession.popName.forename).isEqualTo("Alex")
      assertThat(attendedSession.popName.surname).isEqualTo("River")
      assertThat(attendedSession.sessionName).isEqualTo("Getting started 1")
      assertThat(attendedSession.isCatchup).isFalse()
    }

    @Test
    fun `should return sessions when referral has no attendance recorded`() {
      // Given
      val group = testGroupHelper.createGroup(earliestStartDate = LocalDate.now().minusWeeks(4))
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      testGroupHelper.allocateToGroup(group, referral)
      moveGroupSessionsIntoThePast(group.id!!)

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/referral/${referral.id}/attendance-history",
        returnType = object : ParameterizedTypeReference<AttendanceHistoryResponse>() {},
      )

      // Then
      assertThat(response.popName.forename).isEqualTo("Alex")
      assertThat(response.popName.surname).isEqualTo("River")
      assertThat(response.currentlyAllocatedGroupCode).isEqualTo(group.code)
      assertThat(response.currentlyAllocatedGroupId).isEqualTo(group.id)
      assertThat(response.attendanceHistory).isNotEmpty()
      assertThat(response.attendanceHistory).allMatch { it.attendanceStatus == "To be confirmed" }
    }

    @Test
    fun `should return attendance history with null group when referral is not allocated`() {
      // Given
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/referral/${referral.id}/attendance-history",
        returnType = object : ParameterizedTypeReference<AttendanceHistoryResponse>() {},
      )

      // Then
      assertThat(response.popName.forename).isEqualTo("Alex")
      assertThat(response.popName.surname).isEqualTo("River")
      assertThat(response.currentlyAllocatedGroupCode).isNull()
      assertThat(response.currentlyAllocatedGroupId).isNull()
      assertThat(response.attendanceHistory).isEmpty()
    }

    @Test
    fun `should return 404 when referral is not found`() {
      // Given
      val unknownReferralId = UUID.randomUUID()

      // When & Then
      performRequestAndExpectStatus(
        httpMethod = HttpMethod.GET,
        uri = "/bff/referral/$unknownReferralId/attendance-history",
        returnType = object : ParameterizedTypeReference<ErrorResponse>() {},
        expectedResponseStatus = HttpStatus.NOT_FOUND.value(),
      )
    }

    @Test
    fun `should return attendance history in session date order`() {
      // Given
      val group = testGroupHelper.createGroup()
      val referral = testReferralHelper.createReferral(personForename = "Alex", personSurname = "River")
      testGroupHelper.allocateToGroup(group, referral)
      moveGroupSessionsIntoThePast(group.id!!)

      val groupSessions = sessionRepository.findByProgrammeGroupId(group.id!!)
        .filter { it.sessionType == SessionType.GROUP }
        .sortedBy { it.startsAt }

      val earlierSession = groupSessions[0]
      val laterSession = groupSessions[1]

      nDeliusApiStubs.stubSuccessfulPutAppointmentsResponse()

      // Record attendance on the later session first
      performRequestAndExpectStatusWithBody(
        expectedResponseStatus = HttpStatus.CREATED.value(),
        httpMethod = HttpMethod.POST,
        uri = "/session/${laterSession.id}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = laterSession.attendees.first().referralId,
              outcomeCode = SessionAttendanceNDeliusCode.ATTC,
              sessionNotes = "Later session notes",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
      )

      // Record attendance on the earlier session second
      performRequestAndExpectStatusWithBody(
        expectedResponseStatus = HttpStatus.CREATED.value(),
        httpMethod = HttpMethod.POST,
        uri = "/session/${earlierSession.id}/attendance",
        body = SessionAttendance(
          attendees = listOf(
            SessionAttendee(
              referralId = earlierSession.attendees.first().referralId,
              outcomeCode = SessionAttendanceNDeliusCode.ATTC,
              sessionNotes = "Earlier session notes",
            ),
          ),
        ),
        returnType = object : ParameterizedTypeReference<SessionAttendance>() {},
      )

      // When
      val response = performRequestAndExpectOk(
        httpMethod = HttpMethod.GET,
        uri = "/bff/referral/${referral.id}/attendance-history",
        returnType = object : ParameterizedTypeReference<AttendanceHistoryResponse>() {},
      )

      // Then
      assertThat(response.attendanceHistory).hasSizeGreaterThan(2)
      assertThat(response.attendanceHistory.map { it.unformattedDate }).isSortedAccordingTo(compareBy { it })
    }
  }

  @Nested
  @DisplayName("Get referrals with status history endpoint")
  inner class GetReferralsWithStatusHistory {
    @Test
    fun `should return 200 with single referral and its status history`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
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

      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      // When
      val response = webTestClient
        .method(HttpMethod.GET)
        .uri("/crn/${savedReferral.crn}/status-history")
        .accept(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(readOnlyRole)))
        .exchange()
        .expectStatus().isOk
        .expectBodyList(ReferralWithStatusHistory::class.java)
        .returnResult().responseBody!!

      // Then
      assertThat(response).hasSize(1)
      val referralWithHistory = response[0]
      assertThat(referralWithHistory.id).isEqualTo(savedReferral.id)
      assertThat(referralWithHistory.crn).isEqualTo(savedReferral.crn)
      assertThat(referralWithHistory.personName).isEqualTo(savedReferral.personName)
      assertThat(referralWithHistory.createdAt).isEqualTo(savedReferral.createdAt)
      assertThat(referralWithHistory.statusHistory).hasSize(1)
      assertThat(referralWithHistory.statusHistory[0].referralStatusDescriptionName).isEqualTo("Awaiting assessment")
    }

    @Test
    fun `should return 200 with multiple referrals and their status histories for the same CRN`() {
      // Given
      val crn = "X123456"
      val referral1 = ReferralEntityFactory().withCrn(crn).produce()
      val status1 = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.of(2025, 9, 24, 15, 0))
        .produce(
          referral1,
          referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
        )
      val cohort1 = ReferralCohortHistoryFactory().withReferral(referral1).produce()

      testDataGenerator.createReferralWithFields(referral1, listOf(status1, cohort1))

      val referral2 = ReferralEntityFactory().withCrn(crn).produce()
      val status2 = ReferralStatusHistoryEntityFactory()
        .withCreatedAt(LocalDateTime.of(2025, 9, 25, 10, 0))
        .produce(
          referral2,
          referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)!!,
        )
      val cohort2 = ReferralCohortHistoryFactory().withReferral(referral2).produce()

      testDataGenerator.createReferralWithFields(referral2, listOf(status2, cohort2))

      // When
      val response = webTestClient
        .method(HttpMethod.GET)
        .uri("/crn/$crn/status-history")
        .accept(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(readOnlyRole)))
        .exchange()
        .expectStatus().isOk
        .expectBodyList(ReferralWithStatusHistory::class.java)
        .returnResult().responseBody!!

      // Then
      assertThat(response).hasSize(2)
      assertThat(response).allMatch { it.crn == crn }
      val statuses = response.flatMap { it.statusHistory }.map { it.referralStatusDescriptionName }
      assertThat(statuses).containsExactlyInAnyOrder("Awaiting assessment", "On programme")
    }

    @Test
    fun `should return 404 when no referrals exist for CRN`() {
      // Given
      val nonExistentCrn = "X999999"

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/crn/$nonExistentCrn/status-history")
        .accept(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf(readOnlyRole)))
        .exchange()
        .expectStatus().isNotFound
    }

    @Test
    fun `should return 403 when unauthorised`() {
      // Given
      val referralEntity = ReferralEntityFactory().produce()
      val statusHistory = ReferralStatusHistoryEntityFactory().produce(
        referralEntity,
        referralStatusDescriptionRepository.findByReferralStatusType(AWAITING_ASSESSMENT)!!,
      )
      val cohortHistory = ReferralCohortHistoryFactory().withReferral(referralEntity).produce()

      testDataGenerator.createReferralWithFields(
        referralEntity,
        listOf(statusHistory, cohortHistory),
      )

      val savedReferral = referralRepository.findByCrn(referralEntity.crn)[0]

      // When & Then
      webTestClient
        .method(HttpMethod.GET)
        .uri("/crn/${savedReferral.crn}/status-history")
        .accept(MediaType.APPLICATION_JSON)
        .headers(setAuthorisation(roles = listOf("ROLE_WRONG_ROLE")))
        .exchange()
        .expectStatus().isForbidden
    }
  }
}
