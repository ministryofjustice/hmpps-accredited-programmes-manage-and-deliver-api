package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity

import jakarta.annotation.Nullable
import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EntityListeners
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.OneToMany
import jakarta.persistence.OneToOne
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import jakarta.persistence.Transient
import jakarta.validation.constraints.NotNull
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.data.annotation.LastModifiedDate
import org.springframework.data.jpa.domain.support.AuditingEntityListener
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.DEFAULT_CREATED_BY_VALUE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.InterventionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SettingType
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "referral")
@EntityListeners(AuditingEntityListener::class)
class ReferralEntity(
  @Id
  @GeneratedValue
  @Column(name = "id")
  var id: UUID? = null,

  @Nullable
  @Column(name = "person_forename")
  var personForename: String? = null,

  @Nullable
  @Column(name = "person_middle_names")
  var personMiddleNames: String? = null,

  @Nullable
  @Column(name = "person_surname")
  var personSurname: String? = null,

  @Nullable
  @Column(name = "person_forename")
  var personForename: String? = null,

  @Nullable
  @Column(name = "person_middle_names")
  var personMiddleNames: String? = null,

  @Nullable
  @Column(name = "person_surname")
  var personSurname: String? = null,

  @NotNull
  @Column(name = "crn")
  var crn: String,

  @NotNull
  @Column(name = "intervention_type")
  @Enumerated(EnumType.STRING)
  var interventionType: InterventionType,

  @Column(name = "intervention_name")
  var interventionName: String? = null,

  @NotNull
  @Column(name = "setting")
  @Enumerated(EnumType.STRING)
  var setting: SettingType,

  @Column(name = "created_at")
  @CreatedDate
  var createdAt: LocalDateTime = LocalDateTime.now(),

  @NotNull
  @Column(name = "created_by")
  @CreatedBy
  var createdBy: String = DEFAULT_CREATED_BY_VALUE,

  @OneToMany(
    mappedBy = "referral",
    fetch = FetchType.EAGER,
    cascade = [CascadeType.ALL],
    orphanRemoval = true,
  )
  @OrderBy("createdAt DESC")
  var statusHistories: MutableList<ReferralStatusHistoryEntity> = mutableListOf(),

  @Nullable
  @Column("sourced_from")
  @Enumerated(EnumType.STRING)
  var sourcedFrom: ReferralEntitySourcedFrom? = null,

  //  This is an alias to the sourced_from_id, i.e. the Requirement or Licence ID
  @Nullable
  @Column("event_id")
  var eventId: String? = null,

  //  The Delius event number representing a specific court case event
  @Nullable
  @Column("event_number")
  var eventNumber: Int? = null,

  @Nullable
  @Column("sentence_end_date")
  var sentenceEndDate: LocalDate? = null,

  @Nullable
  @Column("licence_expiry_date")
  var licenceExpiryDate: LocalDate? = null,

  @Nullable
  @Column("sex")
  var sex: String? = null,

  @Nullable
  @Column("date_of_birth")
  var dateOfBirth: LocalDate? = null,

  @Nullable
  @OneToOne(
    fetch = FetchType.LAZY,
    mappedBy = "referral",
    cascade = [CascadeType.REMOVE],
    orphanRemoval = true,
  )
  var deliveryLocationPreferences: DeliveryLocationPreferenceEntity? = null,

  @OneToMany(
    fetch = FetchType.LAZY,
    cascade = [CascadeType.ALL],
    mappedBy = "referral",
    orphanRemoval = true,
  )
  var referralLdcHistories: MutableSet<ReferralLdcHistoryEntity> = mutableSetOf(),

  @OneToMany(
    mappedBy = "referral",
    fetch = FetchType.EAGER,
    cascade = [CascadeType.ALL],
    orphanRemoval = true,
  )
  @OrderBy("createdAt DESC")
  var referralCohortHistories: MutableSet<ReferralCohortHistoryEntity> = mutableSetOf(),

  @Nullable
  @OneToOne(
    fetch = FetchType.LAZY,
    mappedBy = "referral",
    cascade = [CascadeType.REMOVE],
    orphanRemoval = true,
  )
  var referralReportingLocation: ReferralReportingLocationEntity? = null,

  @OneToMany(
    fetch = FetchType.LAZY,
    cascade = [CascadeType.ALL],
    mappedBy = "referral",
    orphanRemoval = true,
  )
  var programmeGroupMemberships: MutableSet<ProgrammeGroupMembershipEntity> = mutableSetOf(),

  @Nullable
  @OneToOne(
    fetch = FetchType.LAZY,
    mappedBy = "referral",
    cascade = [CascadeType.REMOVE],
    orphanRemoval = true,
  )
  var referralMotivationBackgroundAndNonAssociations: ReferralMotivationBackgroundAndNonAssociationsEntity? = null,

  @Nullable
  @OneToOne(
    fetch = FetchType.LAZY,
    mappedBy = "referral",
    cascade = [CascadeType.REMOVE],
    orphanRemoval = true,
  )
  var availability: AvailabilityEntity? = null,

  @NotNull
  @Column(name = "updated_at")
  @LastModifiedDate
  var updatedAt: LocalDateTime = LocalDateTime.now(),

  // The date and time of the first attended pre-group one-to-one session, used as the Actual Start Date
  // for the requirement/licence condition in nDelius. Set once and never overwritten.
  @Nullable
  @Column(name = "actual_start_date")
  var actualStartDate: LocalDateTime? = null,
) {
  @get:Transient
  val personName: String
    get() = listOfNotNull(personForename, personMiddleNames, personSurname).filter { it.isNotBlank() }.joinToString(" ")
}

enum class ReferralEntitySourcedFrom(val displayName: String) {
  REQUIREMENT("Requirement"),
  LICENCE_CONDITION("Licence Condition"),
}
