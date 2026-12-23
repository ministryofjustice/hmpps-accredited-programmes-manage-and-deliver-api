package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller

import io.swagger.v3.oas.annotations.Operation
import io.swagger.v3.oas.annotations.Parameter
import io.swagger.v3.oas.annotations.media.Content
import io.swagger.v3.oas.annotations.media.Schema
import io.swagger.v3.oas.annotations.responses.ApiResponse
import io.swagger.v3.oas.annotations.security.SecurityRequirement
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Profile
import org.springframework.http.MediaType
import org.springframework.http.ResponseEntity
import org.springframework.security.access.prepost.PreAuthorize
import org.springframework.web.bind.annotation.PathVariable
import org.springframework.web.bind.annotation.PostMapping
import org.springframework.web.bind.annotation.PutMapping
import org.springframework.web.bind.annotation.RequestBody
import org.springframework.web.bind.annotation.RestController
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ErrorResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralSentenceReferenceRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralSentenceReferenceResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.StatusUpdateResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.findAndReferInterventionApi.model.FindAndReferReferralDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.create.CreateReferralStatusHistory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.create.PopulatePersonalDetailsRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.AdminService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ReferralEventNumberResolverService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service.ReferralService
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.AuthenticationUtils
import java.util.UUID

data class PopulatePersonalDetailsResponse(val ids: List<String>)

data class CreateReferralResponse(val referralId: UUID)

/**
 * Controller for developer / admin operations - not for public (e.g. Web UI) use
 */
@RestController
@PreAuthorize("hasAnyRole('ROLE_ACCREDITED_PROGRAMMES_MANAGE_AND_DELIVER_API__ACPMAD_UI_WR')")
@Profile(value = ["dev", "local", "test", "preprod", "prod"])
class AdminController(
  private val adminService: AdminService,
  private val dispatcher: CoroutineDispatcher = Dispatchers.IO,
  private val referralService: ReferralService,
  private val authenticationUtils: AuthenticationUtils,
  private val referralEventNumberResolverService: ReferralEventNumberResolverService,
) {
  private val log = LoggerFactory.getLogger(this::class.java)

  @Operation(
    tags = ["Admin"],
    summary = "Populate personal details for referrals",
    operationId = "populatePersonalDetails",
    description = """For the specified Referrals ('*' represents a wildcard of all Referrals), re-fetch the 
      |Personal Details from nDelius.
      |
      |This is useful if new fields have been added, or new data is available from nDelius, and we wish to (re)fetch data
      |from nDelius as a way to update our data automatically.""",
    responses = [
      ApiResponse(
        responseCode = "200",
        description = "Update started (not completed, process is async)",
      ),
      ApiResponse(
        responseCode = "400",
        description = "Invalid request format or invalid UUID format",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
    security = [SecurityRequirement(name = "bearerAuth")],
  )
  @PostMapping("/admin/populate-personal-details", consumes = [MediaType.APPLICATION_JSON_VALUE])
  suspend fun populatePersonalDetails(
    @Parameter(
      description = """IDs of the Referrals to process.  Use "*" in the list to process all referrals.""",
      required = true,
    )
    @RequestBody request: PopulatePersonalDetailsRequest,
  ): ResponseEntity<PopulatePersonalDetailsResponse> {
    log.info("Received request to populate personal details for referrals: {}", request.referralIds)

    val containsWildcard = request.referralIds.contains("*")

    val parsedUuids: List<UUID> = if (!containsWildcard) {
      request.referralIds.mapNotNull { str ->
        try {
          UUID.fromString(str)
        } catch (_: IllegalArgumentException) {
          null
        }
      }
    } else {
      emptyList()
    }

    CoroutineScope(dispatcher).launch {
      try {
        if (containsWildcard) {
          log.info("Processing all referrals")
          adminService.refreshPersonalDetailsForAllReferrals()
        } else {
          log.info("Processing {} specific referrals", parsedUuids)
          adminService.refreshPersonalDetailsForReferrals(parsedUuids)
        }
      } catch (e: Exception) {
        log.error("Error during background processing of personal details", e)
      }
    }

    return ResponseEntity.ok(PopulatePersonalDetailsResponse(ids = request.referralIds))
  }

  @Operation(
    tags = ["Admin"],
    summary = "Clear down referrals with missing data",
    operationId = "clearMissingDataReferrals",
    description = "Clear down referrals that are missing Oasys and Delius data.",
    responses = [
      ApiResponse(
        responseCode = "200",
        description = "Update started (not completed, process is async)",
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
    security = [SecurityRequirement(name = "bearerAuth")],
  )
  @PostMapping("/admin/clear-missing-data-referrals")
  fun clearMissingDataReferrals(): ResponseEntity<Void> {
    try {
      adminService.cleanUpReferralsWithNoDeliusOrOasysData()
    } catch (e: Exception) {
      log.error("Error during cleanup", e)
    }
    return ResponseEntity.accepted().build()
  }

  @Operation(
    tags = ["Admin"],
    summary = "Force-update referral status",
    operationId = "updateReferralStatus",
    description = """For the specified referral force-update referral status.
      |
      |This is useful if the referral status is out of sync with nDelius, and we wish to update it to match the
      |nDelius status.
      |
      |The status change is recorded as SYSTEM rather than the user calling this endpoint, so nDelius records the
      |status change contact against the person's probation practitioner.""",
    responses = [
      ApiResponse(
        responseCode = "200",
        description = "Referral status update successful",
      ),
      ApiResponse(
        responseCode = "400",
        description = "Invalid request format or invalid UUID format",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
    security = [SecurityRequirement(name = "bearerAuth")],
  )
  @PostMapping("/admin/referral/{referralId}/force-status", consumes = [MediaType.APPLICATION_JSON_VALUE])
  fun updateReferralStatus(
    @PathVariable @Parameter(description = "The id (UUID) of a referral", required = true) referralId: UUID,
    @RequestBody request: CreateReferralStatusHistory,
  ): ResponseEntity<StatusUpdateResponse> {
    log.info("Received request to force-update referral status for referral ID: $referralId")
    val username = authenticationUtils.getUsername()
    val response = adminService.forceUpdateStatus(referralId, request, username)

    return ResponseEntity.ok(response)
  }

  @Operation(
    tags = ["Admin"],
    summary = "Repoint referral sentence reference",
    operationId = "repointReferralSentenceReference",
    description = "For the specified referral repoint the sentence reference",
    responses = [
      ApiResponse(
        responseCode = "200",
        description = "Repointed the referral sentence reference successful",
      ),
      ApiResponse(
        responseCode = "400",
        description = "Invalid request format or invalid UUID format",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
    security = [SecurityRequirement(name = "bearerAuth")],
  )
  @PostMapping("/admin/referral/{referralId}/repoint-sentence-reference", consumes = [MediaType.APPLICATION_JSON_VALUE])
  fun repointReferralSentenceReference(
    @PathVariable @Parameter(description = "The id (UUID) of a referral", required = true) referralId: UUID,
    @RequestBody request: ReferralSentenceReferenceRequest,
  ): ResponseEntity<ReferralSentenceReferenceResponse> {
    log.info("Received request to repoint referral sentence reference for referral ID: $referralId")
    val username = authenticationUtils.getUsername()
    val response = referralService.updateReferralSentenceReference(referralId, request, username)

    return ResponseEntity.ok(response)
  }

  @Operation(
    tags = ["Admin"],
    summary = "Resolve referral event numbers",
    operationId = "resolveReferralEventNumbers",
    description = """Find and resolve referrals with invalid event numbers by attempting to fetching the correct event number 
      |from the nDelius for the particular CRN associated with the referral.
      |
      |Referrals are left untouched when no specific Building Choices Requirement or Licence condition data is found in nDelius.""",
    responses = [
      ApiResponse(
        responseCode = "200",
        description = "Event number resolution completed successfully",
      ),
      ApiResponse(
        responseCode = "400",
        description = "Invalid request format",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
    security = [SecurityRequirement(name = "bearerAuth")],
  )
  @PutMapping("/admin/resolve-referral-event-numbers")
  fun resolveReferralEventNumbers(): ResponseEntity<Void> {
    referralEventNumberResolverService.resolveAllEventNumbers()
    return ResponseEntity.ok().build()
  }

  @Operation(
    tags = ["Admin"],
    summary = "Recreate missing referral",
    operationId = "createMissingReferral",
    description = """Create the specified missing referral from the Find and Refer referral details.
      |
      |This is useful when a referral may have been deleted by accident or is missing from our db from the IM migration.
      |It uses the same process as a referral created from a domain event, so personal details, sentence details, cohort,
      |LDC status and reporting location are all fetched from nDelius and OASys.
      |
      |If a referral already exists for the CRN, sourced from reference and sourced from type, a 409 is returned.
      |
      |Please note the person reference type must be CRN and the CRN must exist in nDelius or this will not work.""",
    responses = [
      ApiResponse(
        responseCode = "200",
        description = "Referral created successfully",
      ),
      ApiResponse(
        responseCode = "400",
        description = "Invalid request format or person reference type is not CRN",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "401",
        description = "Unauthorized",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
      ApiResponse(
        responseCode = "409",
        description = "The referral already exists",
        content = [Content(schema = Schema(implementation = ErrorResponse::class))],
      ),
    ],
    security = [SecurityRequirement(name = "bearerAuth")],
  )
  @PostMapping("/admin/referral/create-referral", consumes = [MediaType.APPLICATION_JSON_VALUE])
  fun createReferral(
    @RequestBody request: FindAndReferReferralDetails,
  ): ResponseEntity<CreateReferralResponse> {
    log.info("Received request to recreate referral for CRN: ${request.personReference} and sourced from reference: ${request.sourcedFromReference}")
    val referral = adminService.createMissingReferral(request)
    log.info("Recreate referral request complete, referral id: ${referral.id}")

    return ResponseEntity.ok(CreateReferralResponse(referralId = referral.id!!))
  }
}
