package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity

import jakarta.persistence.CascadeType
import jakarta.persistence.Column
import jakarta.persistence.Entity
import jakarta.persistence.EnumType
import jakarta.persistence.Enumerated
import jakarta.persistence.FetchType
import jakarta.persistence.GeneratedValue
import jakarta.persistence.Id
import jakarta.persistence.JoinColumn
import jakarta.persistence.ManyToOne
import jakarta.persistence.OneToMany
import jakarta.persistence.OrderBy
import jakarta.persistence.Table
import jakarta.validation.constraints.NotNull
import org.hibernate.annotations.OnDelete
import org.hibernate.annotations.OnDeleteAction
import org.springframework.data.annotation.CreatedBy
import org.springframework.data.annotation.CreatedDate
import org.springframework.security.core.context.SecurityContextHolder
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.ProgrammeGroupSexEnum
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.UNKNOWN_USER_USERNAME
import java.time.LocalDate
import java.time.LocalDateTime
import java.util.UUID

@Entity
@Table(name = "programme_group")
class ProgrammeGroupEntity(
  @Id
  @GeneratedValue
  @Column(name = "id")
  var id: UUID? = null,

  @NotNull
  @Column(name = "code")
  var code: String,

  @NotNull
  @Column(name = "cohort")
  @Enumerated(EnumType.STRING)
  var cohort: OffenceCohort,

  @NotNull
  @Column(name = "sex")
  @Enumerated(EnumType.STRING)
  var sex: ProgrammeGroupSexEnum,

  @NotNull
  @Column(name = "is_ldc")
  var isLdc: Boolean,

  @NotNull
  @Column(name = "created_at")
  @CreatedDate
  var createdAt: LocalDateTime = LocalDateTime.now(),

  @NotNull
  @Column(name = "created_by_username")
  @CreatedBy
  var createdByUsername: String? = SecurityContextHolder.getContext().authentication?.name ?: UNKNOWN_USER_USERNAME,

  @Column(name = "updated_at")
  var updatedAt: LocalDateTime? = null,

  @Column(name = "updated_by_username")
  var updatedByUsername: String? = null,

  @Column(name = "deleted_at")
  var deletedAt: LocalDateTime? = null,

  @Column(name = "deleted_by_username")
  var deletedByUsername: String? = null,

  @NotNull
  @Column(name = "region_name")
  var regionName: String,

  @NotNull
  @Column(name = "delivery_location_name")
  var deliveryLocationName: String,

  @NotNull
  @Column(name = "delivery_location_code")
  var deliveryLocationCode: String,

  @NotNull
  @Column(name = "probation_delivery_unit_name")
  var probationDeliveryUnitName: String,

  @NotNull
  @Column(name = "probation_delivery_unit_code")
  var probationDeliveryUnitCode: String,

  @NotNull
  @Column(name = "earliest_possible_start_date")
  var earliestPossibleStartDate: LocalDate,

  @Column(name = "started_at_date")
  var startedAtDate: LocalDate? = null,

  @OneToMany(
    fetch = FetchType.LAZY,
    cascade = [CascadeType.ALL],
    mappedBy = "programmeGroup",
    orphanRemoval = true,
  )
  var programmeGroupSessionSlots: MutableSet<ProgrammeGroupSessionSlotEntity> = mutableSetOf(),

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "treatment_manager_id", referencedColumnName = "id")
  var treatmentManager: FacilitatorEntity? = null,

  @OneToMany(orphanRemoval = true, fetch = FetchType.LAZY, cascade = [CascadeType.ALL], mappedBy = "programmeGroup")
  val groupFacilitators: MutableSet<ProgrammeGroupFacilitatorEntity> = mutableSetOf(),

  @ManyToOne(fetch = FetchType.LAZY)
  @JoinColumn(name = "accredited_programme_template_id", referencedColumnName = "id")
  @OnDelete(action = OnDeleteAction.SET_NULL)
  var accreditedProgrammeTemplate: AccreditedProgrammeTemplateEntity? = null,

  @OneToMany(
    fetch = FetchType.LAZY,
    cascade = [CascadeType.ALL],
    orphanRemoval = true,
    mappedBy = "programmeGroup",
  )
  @OrderBy("startsAt ASC")
  var sessions: MutableSet<SessionEntity> = mutableSetOf(),

  @OneToMany(fetch = FetchType.LAZY, mappedBy = "programmeGroup")
  var programmeGroupMemberships: MutableSet<ProgrammeGroupMembershipEntity> = mutableSetOf(),

)
