package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.eventDetails

import com.fasterxml.jackson.annotation.JsonFormat
import io.swagger.v3.oas.annotations.media.Schema
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import java.time.LocalDateTime

@Schema(description = "Completion data for a referral")
data class ReferralCompletionData(
  @Schema(description = "The ID of the requirement or licence-condition associated with this referral", required = true)
  val licReqId: String,
  @Schema(
    description = "The date and time the person's first post-programme review was scheduled for, before any re-arranging, or the date and time it took place if that was earlier. This should be used as the termination date for the requirement/licence condition",
    required = true,
    example = "2025-04-01T09:30:00.000Z",
  )
  @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd'T'HH:mm:ss.SSS'Z'")
  val licReqCompletedAt: LocalDateTime,
  @Schema(description = "The type of entity from which this status change was sourced", required = true)
  val sourcedFromEntityType: ReferralEntitySourcedFrom,
)
