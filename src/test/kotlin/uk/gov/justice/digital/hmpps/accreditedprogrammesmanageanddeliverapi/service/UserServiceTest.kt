package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import io.mockk.every
import io.mockk.junit5.MockKExtension
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.junit.jupiter.api.extension.ExtendWith
import org.springframework.http.HttpMethod
import org.springframework.http.HttpStatusCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.ClientResult
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.manageUsersApi.ManageUsersApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.CodeDescription
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.LimitedAccessOffenderCheck
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.LimitedAccessOffenderCheckResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeam
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusUserTeams
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.probationAccessControlApi.ProbationAccessControlApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.randomFullName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.NDeliusPersonalDetailsFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.UserDtoFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.IntegrationActivityType.GET_LIMITED_ACCESS_OFFENDER_N_DELIUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.UserRegionOverrideRepository
import uk.gov.justice.hmpps.kotlin.auth.HmppsAuthenticationHolder

@ExtendWith(MockKExtension::class)
class UserServiceTest {

  private val nDeliusIntegrationApiClient: NDeliusIntegrationApiClient = mockk()
  private val hmppsAuthenticationHolder: HmppsAuthenticationHolder = mockk()
  private val telemetryService: TelemetryService = mockk()
  private val userRegionOverrideRepository: UserRegionOverrideRepository = mockk()
  private val manageUsersApiClient: ManageUsersApiClient = mockk()
  private val probationAccessControlApiClient: ProbationAccessControlApiClient = mockk()
  private val service =
    UserService(
      nDeliusIntegrationApiClient,
      hmppsAuthenticationHolder,
      telemetryService,
      userRegionOverrideRepository,
      manageUsersApiClient,
      probationAccessControlApiClient,
    )

  @BeforeEach
  fun setUp() {
    every { hmppsAuthenticationHolder.username } returns null
    every { userRegionOverrideRepository.findActiveRegionNamesByUsername(any()) } returns emptyList()
  }

  @Test
  fun `getUserRegionNames should merge nDelius regions with manual overrides`() {
    val username = "jsmith"
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { nDeliusIntegrationApiClient.getTeamsForUser(username) } returns ClientResult.Success(
      body = NDeliusUserTeams(
        teams = listOf(
          NDeliusUserTeam(
            code = "TEAM-1",
            description = "Team One",
            pdu = CodeDescription("PDU1", "PDU One"),
            region = CodeDescription("REGION1", "North East"),
          ),
          NDeliusUserTeam(
            code = "TEAM-2",
            description = "Team Two",
            pdu = CodeDescription("PDU2", "PDU Two"),
            region = CodeDescription("REGION2", "Yorkshire and the Humber"),
          ),
        ),
      ),
      status = HttpStatusCode.valueOf(200),
    )
    every {
      userRegionOverrideRepository.findActiveRegionNamesByUsername(username)
    } returns listOf("South West", "North East")

    val regions = service.getUserRegionNames(username)

    assertEquals(listOf("North East", "Yorkshire and the Humber", "South West"), regions)
  }

  @Test
  fun `getUserRegionNames should return manual overrides when nDelius teams cannot be loaded`() {
    val username = "jsmith"
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit
    every { nDeliusIntegrationApiClient.getTeamsForUser(username) } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/user/$username/teams",
      status = HttpStatusCode.valueOf(500),
      body = """{"error":"Unable to fetch teams"}""",
    )
    every {
      userRegionOverrideRepository.findActiveRegionNamesByUsername(username)
    } returns listOf("Manual Region")

    val regions = service.getUserRegionNames(username)

    assertEquals(listOf("Manual Region"), regions)
  }

  @Test
  fun `getServiceUserByIdentifier should return service user when client call is successful`() {
    // Given
    val identifier = "X123456"
    val personalDetails = NDeliusPersonalDetailsFactory().produce()
    val accessResponse = LimitedAccessOffenderCheckResponse(
      access = listOf(
        LimitedAccessOffenderCheck(
          crn = identifier,
          userExcluded = false,
          userRestricted = false,
        ),
      ),
    )
    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(any(), listOf(identifier))
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { nDeliusIntegrationApiClient.getPersonalDetails(identifier) } returns
      ClientResult.Success(body = personalDetails, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.getPersonalDetailsByIdentifier(identifier)

    // Then
    assertEquals(personalDetails.name, result.name)
    assertEquals(personalDetails.crn, result.crn)
    assertEquals(personalDetails.dateOfBirth, result.dateOfBirth)
    assertEquals(personalDetails.sex, result.sex)
    assertEquals(personalDetails.ethnicity, result.ethnicity)
    assertEquals(personalDetails.age, result.age)
    assertEquals(personalDetails.probationPractitioner, result.probationPractitioner)
    assertEquals(personalDetails.probationDeliveryUnit, result.probationDeliveryUnit)

    verify { nDeliusIntegrationApiClient.getPersonalDetails(identifier) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "PersonalDetails.get-nDelius.success",
        integrationActionType = "GET_PERSONAL_DETAILS_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `getServiceUserByIdentifier should return service user when client call is successful and missing middle name`() {
    // Given
    val fullName = randomFullName(middleName = null)
    val identifier = "X123456"
    val personalDetails = NDeliusPersonalDetailsFactory().withName(fullName).produce()
    val accessResponse = LimitedAccessOffenderCheckResponse(
      access = listOf(
        LimitedAccessOffenderCheck(
          crn = identifier,
          userExcluded = false,
          userRestricted = false,
        ),
      ),
    )
    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(any(), listOf(identifier))
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { nDeliusIntegrationApiClient.getPersonalDetails(identifier) } returns
      ClientResult.Success(body = personalDetails, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.getPersonalDetailsByIdentifier(identifier)

    // Then
    assertEquals(personalDetails.name, result.name)
    assertEquals(personalDetails.crn, result.crn)
    assertEquals(personalDetails.dateOfBirth, result.dateOfBirth)
    assertEquals(personalDetails.sex, result.sex)
    assertEquals(personalDetails.ethnicity, result.ethnicity)
    assertEquals(personalDetails.age, result.age)
    assertEquals(personalDetails.probationPractitioner, result.probationPractitioner)
    assertEquals(personalDetails.probationDeliveryUnit, result.probationDeliveryUnit)

    verify { nDeliusIntegrationApiClient.getPersonalDetails(identifier) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "PersonalDetails.get-nDelius.success",
        integrationActionType = "GET_PERSONAL_DETAILS_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `getAccessibleOffenders should return only CRNs the user has access to`() {
    // Given
    val username = "jsmith"
    val identifiers = listOf("X123456", "Y654321", "Z111111")
    val accessResponse = LimitedAccessOffenderCheckResponse(
      access = listOf(
        LimitedAccessOffenderCheck(crn = "X123456", userExcluded = false, userRestricted = false), // allowed
        LimitedAccessOffenderCheck(crn = "Y654321", userExcluded = true, userRestricted = false), // excluded
        LimitedAccessOffenderCheck(crn = "Z111111", userExcluded = false, userRestricted = true), // restricted
      ),
    )

    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, identifiers)
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.getAccessibleOffenders(username, identifiers)

    // Then
    assertEquals(setOf("X123456"), result)
    verify { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, identifiers) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "LimitedAccessOffender.get-nDelius.success",
        integrationActionType = "GET_LIMITED_ACCESS_OFFENDER_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `getAccessibleOffenders should return empty set without calling nDelius when no identifiers are provided`() {
    // Given
    val username = "jsmith"

    // When
    val result = service.getAccessibleOffenders(username, emptyList())

    // Then
    assertEquals(emptySet<String>(), result)
    verify(exactly = 0) { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(any(), any()) }
  }

  @Test
  fun `checkIfAuthenticatedDeliusUserHasAccessToServiceUser should return true when user has access`() {
    // Given
    val username = "jsmith"
    val identifier = "X123456"
    val accessResponse = LimitedAccessOffenderCheckResponse(
      access = listOf(
        LimitedAccessOffenderCheck(
          crn = identifier,
          userExcluded = false,
          userRestricted = false,
        ),
      ),
    )

    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier))
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.hasAccessToLimitedAccessOffender(username, identifier)

    // Then
    assertTrue(result)
    verify { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier)) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "LimitedAccessOffender.get-nDelius.success",
        integrationActionType = GET_LIMITED_ACCESS_OFFENDER_N_DELIUS.name,
        outcome = "success",
      )
    }
  }

  @Test
  fun `checkIfAuthenticatedDeliusUserHasAccessToServiceUser should return false when user is restricted or excluded`() {
    // Given
    val username = "jsmith"
    val identifier = "X123456"
    val accessResponse = LimitedAccessOffenderCheckResponse(
      access = listOf(
        LimitedAccessOffenderCheck(
          crn = identifier,
          userExcluded = false,
          userRestricted = true,
        ),
      ),
    )

    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier))
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.hasAccessToLimitedAccessOffender(username, identifier)

    // Then
    assertFalse(result)
    verify { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier)) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "LimitedAccessOffender.get-nDelius.success",
        integrationActionType = "GET_LIMITED_ACCESS_OFFENDER_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `checkIfAuthenticatedDeliusUserHasAccessToServiceUser should return false when no matching CRN found`() {
    // Given
    val username = "jsmith"
    val identifier = "X123456"
    val accessResponse = LimitedAccessOffenderCheckResponse(
      access = listOf(
        LimitedAccessOffenderCheck(
          crn = "Y654321", // Different CRN
          userExcluded = false,
          userRestricted = false,
        ),
      ),
    )

    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier))
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.hasAccessToLimitedAccessOffender(username, identifier)

    // Then
    assertFalse(result)
    verify { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier)) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "LimitedAccessOffender.get-nDelius.success",
        integrationActionType = "GET_LIMITED_ACCESS_OFFENDER_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `checkIfAuthenticatedDeliusUserHasAccessToServiceUser should return false when access list is empty`() {
    val username = "jsmith"
    val identifier = "X123456"
    val accessResponse = LimitedAccessOffenderCheckResponse(access = emptyList())

    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier))
    } returns ClientResult.Success(body = accessResponse, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    val result = service.hasAccessToLimitedAccessOffender(username, identifier)

    assertFalse(result)
    verify { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier)) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "LimitedAccessOffender.get-nDelius.success",
        integrationActionType = "GET_LIMITED_ACCESS_OFFENDER_N_DELIUS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `checkIfAuthenticatedDeliusUserHasAccessToServiceUser should throw exception when client call fails`() {
    // Given
    val username = "jsmith"
    val identifier = "X123456"

    every {
      nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier))
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.POST,
      path = "/user/$username/access",
      status = HttpStatusCode.valueOf(500),
      body = """{"error":"Access check failed"}""",
    )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception = assertThrows<RuntimeException> {
      service.hasAccessToLimitedAccessOffender(username, identifier)
    }

    // Then
    assertTrue(exception.message!!.contains("Unable to complete POST request"))
    verify { nDeliusIntegrationApiClient.verifyLimitedAccessOffenderCheck(username, listOf(identifier)) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "LimitedAccessOffender.get-nDelius.failure",
        integrationActionType = "GET_LIMITED_ACCESS_OFFENDER_N_DELIUS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `should get user by username`() {
    // Given
    val username = "jsmith"
    val userDto = UserDtoFactory().produce()
    every {
      manageUsersApiClient.getUserDetails(username)
    } returns ClientResult.Success(body = userDto, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.getUserByUsername(username)

    // Then
    assertThat(result).isNotNull()
    assertThat(result.username).isEqualTo(userDto.username)
    assertThat(result.name).isEqualTo(userDto.name)
    assertThat(result.active).isEqualTo(userDto.active)
    verify { manageUsersApiClient.getUserDetails(username) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "User.get-manageUsers.success",
        integrationActionType = "GET_USER_MANAGE_USERS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `should get user by username on call to getUserByUsernameOrNull`() {
    // Given
    val username = "jsmith"
    val userDto = UserDtoFactory().produce()
    every {
      manageUsersApiClient.getUserDetails(username)
    } returns ClientResult.Success(body = userDto, status = HttpStatusCode.valueOf(200))
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.getUserByUsernameOrNull(username)

    // Then
    assertThat(result).isNotNull()
    assertThat(result!!.username).isEqualTo(userDto.username)
    assertThat(result.name).isEqualTo(userDto.name)
    assertThat(result.active).isEqualTo(userDto.active)
    verify { manageUsersApiClient.getUserDetails(username) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "User.get-manageUsers.success",
        integrationActionType = "GET_USER_MANAGE_USERS",
        outcome = "success",
      )
    }
  }

  @Test
  fun `getUserByUsernameOrNull should return null without calling manage users for the SYSTEM user`() {
    // When
    val result = service.getUserByUsernameOrNull("SYSTEM")

    // Then
    assertThat(result).isNull()
    verify(exactly = 0) { manageUsersApiClient.getUserDetails(any()) }
  }

  @Test
  fun `get user by username should throw exception when client call fails`() {
    // Given
    val username = "jsmith"

    every {
      manageUsersApiClient.getUserDetails(username)
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/users/$username",
      status = HttpStatusCode.valueOf(500),
      body = """{"error":"User get failed"}""",
    )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val exception = assertThrows<RuntimeException> {
      service.getUserByUsername(username)
    }

    // Then
    assertTrue(exception.message!!.contains("Unable to complete GET request"))
    verify { manageUsersApiClient.getUserDetails(username) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "User.get-manageUsers.failure",
        integrationActionType = "GET_USER_MANAGE_USERS",
        outcome = "failure",
      )
    }
  }

  @Test
  fun `get user by username should return null when client call fails`() {
    // Given
    val username = "jsmith"

    every {
      manageUsersApiClient.getUserDetails(username)
    } returns ClientResult.Failure.StatusCode(
      method = HttpMethod.GET,
      path = "/users/$username",
      status = HttpStatusCode.valueOf(500),
      body = """{"error":"User get failed"}""",
    )
    every { telemetryService.logToAppInsights(any(), any(), any()) } returns Unit

    // When
    val result = service.getUserByUsernameOrNull(username)

    // Then
    assertThat(result).isNull()
    verify { manageUsersApiClient.getUserDetails(username) }
    verify {
      telemetryService.logToAppInsights(
        eventName = "User.get-manageUsers.failure",
        integrationActionType = "GET_USER_MANAGE_USERS",
        outcome = "failure",
      )
    }
  }
}
