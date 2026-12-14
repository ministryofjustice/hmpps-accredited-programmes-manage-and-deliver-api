package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonInclude
import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.GroupWaitlistItemViewEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import java.time.LocalDate
import java.time.Period
import java.util.UUID

@JsonInclude(JsonInclude.Include.NON_NULL)
data class GroupItem(
  @get:Schema(
    example = "1ff57cea-352c-4a99-8f66-3e626aac3265",
    required = true,
    description = "The UUID of the referral.",
  )
  @get:JsonProperty("referralId", required = true)
  val referralId: UUID,

  @get:Schema(
    example = "REQUIREMENT",
    required = false,
    description = "The type of entity (Licence Condition or Requirement) that caused the Referral to be created in our system",
  )
  @get:JsonProperty("sourcedFrom", required = false)
  val sourcedFrom: ReferralEntitySourcedFrom? = null,

  @get:Schema(
    example = "X933590",
    required = true,
    description = "The crn associated with this referral.",
  )
  @get:JsonProperty("crn", required = true)
  val crn: String,

  @get:Schema(
    example = "false",
    required = true,
    description = "Whether the referral is Limited Access Offender (LAO) status.",
  )
  @get:JsonProperty("isLimitedAccessOffender", required = true)
  val isLimitedAccessOffender: Boolean,

  @get:Schema(
    example = "false",
    required = true,
    description = "Whether the logged-in user is excludded from viewing Limited Access Offenders (LAO) data.",
  )
  @get:JsonProperty("isExcluded", required = true)
  val isExcluded: Boolean,

  @get:Schema(
    required = true,
    description = "The name of the person associated with this referral.",
  )
  @get:JsonProperty("personName", required = true)
  val personName: PersonName,

  @get:Schema(
    example = "1 January 2030",
    required = false,
    description = "The end date of the person's sentence, in d MMMM yyyy format.",
    implementation = String::class,
  )
  @get:JsonProperty("sentenceEndDate", required = false)
  @get:JsonFormat(pattern = "d MMMM yyyy")
  val sentenceEndDate: LocalDate?,

  @get:Schema(
    example = "1 January 2030",
    required = false,
    description = "The licence expiry date, in d MMMM yyyy format. Populated for licence cases and null for requirement cases.",
    implementation = String::class,
  )
  @get:JsonProperty("licenceExpiryDate", required = false)
  @get:JsonFormat(pattern = "d MMMM yyyy")
  var licenceExpiryDate: LocalDate? = null,

  @get:Schema(
    example = "SEXUAL_OFFENCE",
    required = false,
    description = "The offence cohort this referral is classified as.",
  )
  @get:JsonProperty("cohort", required = false)
  val cohort: OffenceCohort? = null,

  @get:Schema(
    example = "True",
    required = false,
    description = "Does the person this referral is associated with have LDC needs.",
  )
  @get:JsonProperty("hasLdc", required = false)
  val hasLdc: Boolean? = null,

  @get:Schema(
    example = "43",
    required = false,
    description = "The age of the person.",
  )
  @get:JsonProperty("age", required = false)
  val age: Int? = null,

  @get:Schema(
    example = "Male",
    required = false,
    description = "The sex of the person.",
  )
  @get:JsonProperty("sex", required = false)
  val sex: String? = null,

  @get:Schema(
    example = "Durham",
    required = false,
    description = "The PDU this referral is associated with.",
  )
  @get:JsonProperty("pdu", required = false)
  val pdu: String? = null,

  @get:Schema(
    example = "Durham Team 1",
    required = false,
    description = "The reporting team this referral is associated with.",
  )
  @get:JsonProperty("reportingTeam", required = false)
  val reportingTeam: String? = null,

  @get:Schema(
    example = "Awaiting assessment",
    required = true,
    description = "The display name of the Referral's current Status",
  )
  @get:JsonProperty("status", required = true)
  val status: String,

  @get:Schema(
    example = "purple",
    required = true,
    description = "The colour label for the current Status",
  )
  @get:JsonProperty("statusColour", required = true)
  val statusColour: String,

  @get:Schema(
    example = "56470228-3893-450f-b4bc-97b21e18b887",
    required = false,
    description = "The unique Id of the group that the referral is assigned to.",
  )
  @get:JsonProperty("activeProgrammeGroupId", required = false)
  val activeProgrammeGroupId: UUID? = null,
)

fun GroupWaitlistItemViewEntity.toApi(isLimitedAccessOffender: Boolean = false, isExcluded: Boolean = false) = GroupItem(
  referralId = referralId,
  sourcedFrom = sourcedFrom,
  crn = crn,
  isLimitedAccessOffender = isLimitedAccessOffender,
  isExcluded = isExcluded,
  personName = PersonName(forename = personForename!!, middleNames = personMiddleNames, surname = personSurname!!),
  sentenceEndDate = sentenceEndDate,
  licenceExpiryDate = licenceExpiryDate,
  cohort = cohort.let { OffenceCohort.fromDisplayName(it) },
  hasLdc = hasLdc,
  age = dateOfBirth?.calculateAge(),
  sex = sex,
  pdu = pduName,
  reportingTeam = reportingTeam,
  status = status,
  statusColour = statusColour,
  activeProgrammeGroupId = activeProgrammeGroupId,
)

private fun LocalDate.calculateAge(): Int = Period.between(this, LocalDate.now()).years
