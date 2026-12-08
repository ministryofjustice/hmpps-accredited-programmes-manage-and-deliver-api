package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model

import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import java.time.LocalDateTime
import java.util.UUID

data class ReferralWithStatusHistory(
  @Schema(
    example = "c98151f4-4081-4c65-9f98-54e63a328c8d",
    required = true,
    description = "The unique id of this referral.",
  )
  @get:JsonProperty("id", required = true)
  val id: UUID,

  @Schema(
    example = "John Doe",
    required = true,
    description = "The name of the person associated with this referral.",
  )
  @get:JsonProperty("personName", required = true)
  val personName: String,

  @Schema(
    example = "X12345",
    required = true,
    description = "The CRN identifier of the person associated with this referral.",
  )
  @get:JsonProperty("crn", required = true)
  val crn: String,

  @Schema(
    example = "2025-07-09T10:15:30",
    required = true,
    description = "The date and time that this referral was created.",
  )
  @get:JsonProperty("createdAt", required = true)
  val createdAt: LocalDateTime,

  @Schema(
    required = true,
    description = "The complete status history for this referral, ordered chronologically.",
  )
  @get:JsonProperty("statusHistory", required = true)
  val statusHistory: List<ReferralStatusHistory>,
)

fun ReferralEntity.toApiWithStatusHistory(): ReferralWithStatusHistory = ReferralWithStatusHistory(
  id = id!!,
  personName = personName,
  crn = crn,
  createdAt = createdAt,
  statusHistory = statusHistories.sortedBy { it.createdAt }.map { it.toApi() },
)
