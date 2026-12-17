package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model

import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import jakarta.validation.constraints.NotNull

@Schema(description = "Details of a person's name that has been referred by a referral")
data class PersonName(
  @field:NotNull(message = "The forename must not be null")
  @field:Schema(
    example = "John",
    required = true,
    description = "The forename of a person",
  )
  @get:JsonProperty("forename", required = true)
  var forename: String,

  @field:Schema(
    description = "The middle names of a person",
    example = "Oliver",
    required = false,
  )
  val middleNames: String? = null,

  @field:NotNull(message = "The surname must not be null")
  @field:Schema(
    description = "The surname of a person",
    example = "Smith",
    required = true,
  )
  @get:JsonProperty("surname", required = true)
  var surname: String,
)
