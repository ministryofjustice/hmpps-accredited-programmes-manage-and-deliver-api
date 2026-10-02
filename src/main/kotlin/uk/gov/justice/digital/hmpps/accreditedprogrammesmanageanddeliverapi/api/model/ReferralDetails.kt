package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model

import com.fasterxml.jackson.annotation.JsonFormat
import com.fasterxml.jackson.annotation.JsonProperty
import io.swagger.v3.oas.annotations.media.Schema
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ldc.LdcStatus
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.NDeliusPersonalDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.getNameAsString
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupMembershipEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralStatusDescriptionEntity
import java.time.LocalDate
import java.util.UUID

data class ReferralDetails(
  @field:Schema(
    example = "c98151f4-4081-4c65-9f98-54e63a328c8d",
    required = true,
    description = "The unique id of this referral.",
  )
  @get:JsonProperty("id", required = true)
  val id: UUID,

  @field:Schema(
    example = "X933590",
    required = true,
    description = "The crn associated with this referral.",
  )
  @get:JsonProperty("crn", required = true)
  val crn: String,

  @field:Schema(
    example = "John Doe",
    required = true,
    description = "The name of the person associated with this referral.",
  )
  @get:JsonProperty("_personName", required = true)
  @param:JsonProperty("_personName")
  private val _personName: String,

  @field:Schema(
    example = "John",
    required = false,
    description = "The forename of the person being referred.",
  )
  @get:JsonProperty("personForename", required = false)
  val personForename: String? = null,

  @field:Schema(
    example = "Smith",
    required = false,
    description = "The surname of the person being referred.",
  )
  @get:JsonProperty("personSurname", required = false)
  val personSurname: String? = null,

  @field:Schema(
    example = "William",
    required = false,
    description = "The middle names of the person being referred.",
  )
  @get:JsonProperty("personMiddleNames", required = false)
  val personMiddleNames: String? = null,

  @field:Schema(
    example = "Building Choices",
    required = true,
    description = "The name of the Intervention for this referral.",
  )
  @get:JsonProperty("interventionName", required = true)
  val interventionName: String,

  @field:Schema(
    example = "11 June 2023",
    required = true,
    description = "Timestamp of when this referral was created.",
  )
  @get:JsonFormat(pattern = "d MMMM yyyy")
  @get:JsonProperty("createdAt", required = true)
  val createdAt: LocalDate,

  @field:Schema(
    example = "15 March 1985",
    required = true,
    description = "The date of birth of the person being referred.",
  )
  @get:JsonProperty("dateOfBirth", required = true)
  @get:JsonFormat(pattern = "d MMMM yyyy")
  val dateOfBirth: LocalDate,

  @field:Schema(
    example = "Tom Saunders",
    required = true,
    description = "The name of the probation practitioner associated with this referral.",
  )
  @get:JsonProperty("probationPractitionerName", required = true)
  val probationPractitionerName: String?,

  @field:Schema(
    example = "tom.saunders@justice.gov.uk",
    required = true,
    description = "The email of the probation practitioner associated with this referral.",
  )
  @get:JsonProperty("probationPractitionerEmail", required = false)
  val probationPractitionerEmail: String? = null,

  @field:Schema(
    example = "SEXUAL_OFFENCE",
    required = true,
    description = "The offence cohort this referral is classified as.",
  )
  @get:JsonProperty("cohort", required = true)
  val cohort: OffenceCohort,

  @field:Schema(
    example = "True",
    required = true,
    description = "Does the person this referral is associated with have LDC needs",
  )
  @get:JsonProperty("hasLdc", required = true)
  val hasLdc: Boolean = LdcStatus.NO_LDC.value,

  @field:Schema(
    example = "May need an LDC-adapted programme (Building Choices Plus)",
    required = true,
    description = "The text to display in the UI for the LDC status of this referral",
  )
  @get:JsonProperty("hasLdcDisplayText", required = true)
  val hasLdcDisplayText: String = LdcStatus.NO_LDC.displayText,

  @field:Schema(
    example = "may need an LDC-adapted programme (Building Choices Plus).",
    required = true,
    description = "The text to display in the UI success banner after updating the LDC status of this referral",
  )
  @get:JsonProperty("hasLdcSuccessMessageText", required = true)
  val hasLdcSuccessMessageText: String = LdcStatus.NO_LDC.successMessageText,

  @field:Schema(
    example = "Awaiting assessment",
    required = true,
    description = "The display name of the Referral's current Status",
  )
  @get:JsonProperty("currentStatusDescription", required = true)
  val currentStatusDescription: String,

  @field:Schema(
    example = "ABC111",
    required = false,
    description = "The code of the currently allocated group",
  )
  @get:JsonProperty("currentlyAllocatedGroupCode", required = false)
  val currentlyAllocatedGroupCode: String?,

  @field:Schema(
    example = "c98151f4-4081-4c65-9f98-54e63a328c8d",
    required = false,
    description = "The unique code of the currently allocated group",
  )
  @get:JsonProperty("currentlyAllocatedGroupId", required = false)
  val currentlyAllocatedGroupId: UUID?,

  @field:Schema(
    example = "North London PDU",
    required = false,
    description = "The probation delivery unit responsible for this referral.",
  )
  @get:JsonProperty("pdu", required = true)
  val pdu: String,

  @field:Schema(
    example = "Team A",
    required = false,
    description = "The reporting team responsible for this referral.",
  )
  @get:JsonProperty("reportingTeam", required = true)
  val reportingTeam: String,

  @field:Schema(
    example = "false",
    required = true,
    description = "Whether the person associated with this referral is a Limited Access Offender (LAO).",
  )
  @get:JsonProperty("isLAO", required = true)
  val isLAO: Boolean,
) {
  @get:Schema(
    example = "John Doe",
    required = true,
    description = "The name of the person associated with this referral.",
  )
  @get:JsonProperty("personName", required = true)
  val personName: String
    get() = if (personForename != null && personSurname != null) {
      listOfNotNull(personForename, personMiddleNames, personSurname).filter { it.isNotBlank() }.joinToString(" ")
    } else {
      _personName
    }

  companion object {
    private const val DEFAULT_INTERVENTION_NAME_VALUE = "UNKNOWN_INTERVENTION"
    private const val DEFAULT_STATUS_DESCRIPTION_VALUE = "UNKNOWN_STATUS_DESCRIPTION"
    private const val DEFAULT_VALUE = "Unknown"

    fun toModel(
      referral: ReferralEntity,
      nDeliusPersonalDetails: NDeliusPersonalDetails,
      hasLdc: Boolean? = false,
      latestReferralStatus: ReferralStatusDescriptionEntity?,
      currentlyAllocatedGroup: ProgrammeGroupMembershipEntity?,
      cohort: OffenceCohort?,
      isLAO: Boolean,
    ): ReferralDetails = ReferralDetails(
      id = referral.id!!,
      crn = referral.crn,
      _personName = nDeliusPersonalDetails.name.getNameAsString(),
      personForename = nDeliusPersonalDetails.name.forename,
      personMiddleNames = nDeliusPersonalDetails.name.middleNames,
      personSurname = nDeliusPersonalDetails.name.surname,
      interventionName = referral.interventionName ?: DEFAULT_INTERVENTION_NAME_VALUE,
      createdAt = referral.createdAt.toLocalDate(),
      dateOfBirth = LocalDate.parse(nDeliusPersonalDetails.dateOfBirth),
      probationPractitionerName = nDeliusPersonalDetails.probationPractitioner?.name?.getNameAsString(),
      probationPractitionerEmail = nDeliusPersonalDetails.probationPractitioner?.email,
      cohort = cohort ?: OffenceCohort.GENERAL_OFFENCE,
      hasLdc = LdcStatus.fromBoolean(hasLdc).value,
      hasLdcDisplayText = LdcStatus.getDisplayText(hasLdc),
      hasLdcSuccessMessageText = LdcStatus.getSuccessMessageText(hasLdc),
      currentStatusDescription = latestReferralStatus?.description ?: DEFAULT_STATUS_DESCRIPTION_VALUE,
      currentlyAllocatedGroupCode = currentlyAllocatedGroup?.programmeGroup?.code,
      currentlyAllocatedGroupId = currentlyAllocatedGroup?.programmeGroup?.id,
      pdu = referral.referralReportingLocation?.pduName ?: DEFAULT_VALUE,
      reportingTeam = referral.referralReportingLocation?.reportingTeam ?: DEFAULT_VALUE,
      isLAO = isLAO,
    )

    /**
     * Fallback when nDelius personal details are unavailable — uses stored referral data.
     * The page still loads with whatever data was previously persisted.
     */
    fun toModelFromStoredData(
      referral: ReferralEntity,
      hasLdc: Boolean? = false,
      latestReferralStatus: ReferralStatusDescriptionEntity?,
      currentlyAllocatedGroup: ProgrammeGroupMembershipEntity?,
      cohort: OffenceCohort?,
      isLAO: Boolean = true,
    ): ReferralDetails = ReferralDetails(
      id = referral.id!!,
      crn = referral.crn,
      _personName = referral.personName,
      personForename = referral.personForename,
      personSurname = referral.personSurname,
      personMiddleNames = referral.personMiddleNames,
      interventionName = referral.interventionName ?: DEFAULT_INTERVENTION_NAME_VALUE,
      createdAt = referral.createdAt.toLocalDate(),
      dateOfBirth = referral.dateOfBirth ?: LocalDate.EPOCH,
      probationPractitionerName = null,
      probationPractitionerEmail = null,
      cohort = cohort ?: OffenceCohort.GENERAL_OFFENCE,
      hasLdc = LdcStatus.fromBoolean(hasLdc).value,
      hasLdcDisplayText = LdcStatus.getDisplayText(hasLdc),
      hasLdcSuccessMessageText = LdcStatus.getSuccessMessageText(hasLdc),
      currentStatusDescription = latestReferralStatus?.description ?: DEFAULT_STATUS_DESCRIPTION_VALUE,
      currentlyAllocatedGroupCode = currentlyAllocatedGroup?.programmeGroup?.code,
      currentlyAllocatedGroupId = currentlyAllocatedGroup?.programmeGroup?.id,
      pdu = referral.referralReportingLocation?.pduName ?: DEFAULT_VALUE,
      reportingTeam = referral.referralReportingLocation?.reportingTeam ?: DEFAULT_VALUE,
      isLAO = isLAO,
    )
  }
}
