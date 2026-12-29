package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification

import jakarta.persistence.criteria.CriteriaBuilder
import jakarta.persistence.criteria.CriteriaQuery
import jakarta.persistence.criteria.Join
import jakarta.persistence.criteria.Predicate
import jakarta.persistence.criteria.Root
import jakarta.persistence.criteria.Subquery
import org.springframework.data.jpa.domain.Specification
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.OffenceCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ProgrammeGroupCohort
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.GroupPageByRegionTab
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.type.ProgrammeGroupSexEnum
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ModuleEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ModuleSessionTemplateEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupMembershipEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceNDeliusOutcomeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import java.time.LocalDate
import java.time.LocalDateTime
import kotlin.jvm.java

fun getProgrammeGroupsSpecification(
  groupCode: String?,
  pdus: List<String>?,
  deliveryLocations: List<String>?,
  cohort: List<ProgrammeGroupCohort>?,
  sex: List<String>?,
  regionNames: Collection<String>?,
): Specification<ProgrammeGroupEntity> = Specification { root, _, cb ->
  val predicates = mutableListOf<Predicate>()

  // Exclude soft-deleted
  predicates.add(cb.isNull(root.get<LocalDateTime>("deletedAt")))

  groupCode?.let {
    predicates.add(cb.like(cb.lower(root.get("code")), "%$groupCode%".lowercase()))
  }

  pdus?.let {
    if (pdus.isNotEmpty()) {
      predicates.add(root.get<String>("probationDeliveryUnitName").`in`(it))
    }
  }

  deliveryLocations?.let { locations ->
    if (locations.isNotEmpty()) {
      val orPredicates = locations.map { deliveryLocation ->
        cb.equal(root.get<String>("deliveryLocationName"), deliveryLocation)
      }
      predicates.add(cb.or(*orPredicates.toTypedArray()))
    }
  }

  cohort?.takeIf { it.isNotEmpty() }?.let { cohorts ->
    val cohortPredicates = cohorts.map {
      val (offenceType, hasLdc) = ProgrammeGroupCohort.toOffenceTypeAndLdc(it)
      cb.and(
        cb.equal(root.get<OffenceCohort>("cohort"), offenceType),
        cb.equal(root.get<Boolean>("isLdc"), hasLdc),
      )
    }
    predicates.add(cb.or(*cohortPredicates.toTypedArray()))
  }

  sex?.takeIf { it.isNotEmpty() }?.let {
    predicates.add(root.get<ProgrammeGroupSexEnum>("sex").`in`(it))
  }

  regionNames?.let {
    if (it.isNotEmpty()) {
      predicates.add(root.get<String>("regionName").`in`(it))
    }
  }

  cb.and(*predicates.toTypedArray())
}

private const val BRINGING_IT_ALL_TOGETHER_MODULE_NAME = "bringing it all together"
private const val BRINGING_IT_ALL_TOGETHER_FINAL_SESSION_NUMBER = 3
private const val POST_PROGRAMME_MODULE_NAME_PATTERN = "post-programme%"

/**
 * Splits groups between the "Not started or in progress" and "Complete" tabs. The two tabs are exact
 * complements of each other (the "other tab" total in the service relies on this).
 *
 * A group is complete when it has no PoPs assigned (no active memberships) and at least one of:
 *  - a PoP has an attended outcome for Bringing it all together 3 (BIAT3) in this group, which covers
 *    post-programme reviews not being booked via the service
 *  - a PoP has an attended and complied post-programme review in this group, so groups completed under
 *    the previous rules stay complete
 *  - the post-programme reviews deadline has passed, which covers abandoned groups
 *
 * Every rule is a correlated EXISTS subquery rather than a join from the group root, so the query
 * never fans out into duplicate group rows and paging/counting stays accurate.
 */
fun getProgrammeGroupsByRegionTabSpecification(
  selectedTab: GroupPageByRegionTab,
): Specification<ProgrammeGroupEntity> = Specification { root, query, cb ->
  val isComplete = isGroupComplete(query, cb, root)

  when (selectedTab) {
    GroupPageByRegionTab.NOT_STARTED_OR_IN_PROGRESS -> cb.not(isComplete)
    GroupPageByRegionTab.COMPLETE -> isComplete
  }
}

fun isGroupComplete(
  query: CriteriaQuery<*>,
  cb: CriteriaBuilder,
  root: Root<ProgrammeGroupEntity>,
): Predicate = cb.and(
  cb.not(hasActiveMembership(query, cb, root)),
  cb.or(
    hasAttendedBringingItAllTogetherThree(query, cb, root),
    hasAttendedPostProgrammeReview(query, cb, root),
    hasPostProgrammeReviewDeadlinePassed(query, cb, root),
  ),
)

fun hasActiveMembership(
  query: CriteriaQuery<*>,
  cb: CriteriaBuilder,
  root: Root<ProgrammeGroupEntity>,
): Predicate {
  val activeMembershipSubquery = query.subquery(Long::class.java)
  val membershipRoot = activeMembershipSubquery.from(ProgrammeGroupMembershipEntity::class.java)

  activeMembershipSubquery.select(cb.literal(1L))
  activeMembershipSubquery.where(
    cb.equal(membershipRoot.get<ProgrammeGroupEntity>("programmeGroup"), root),
    cb.isNull(membershipRoot.get<LocalDateTime>("deletedAt")),
  )

  return cb.exists(activeMembershipSubquery)
}

/**
 * Includes catch-up sessions, as they share the BIAT3 session template.
 */
fun hasAttendedBringingItAllTogetherThree(
  query: CriteriaQuery<*>,
  cb: CriteriaBuilder,
  root: Root<ProgrammeGroupEntity>,
): Predicate = hasMemberWithLatestAttendanceInGroup(
  query = query,
  cb = cb,
  root = root,
  requireCompliance = false,
) { moduleSessionTemplateJoin, moduleJoin ->
  cb.and(
    cb.equal(cb.lower(moduleJoin.get("name")), BRINGING_IT_ALL_TOGETHER_MODULE_NAME),
    cb.equal(moduleSessionTemplateJoin.get<Int>("sessionNumber"), BRINGING_IT_ALL_TOGETHER_FINAL_SESSION_NUMBER),
  )
}

fun hasAttendedPostProgrammeReview(
  query: CriteriaQuery<*>,
  cb: CriteriaBuilder,
  root: Root<ProgrammeGroupEntity>,
): Predicate = hasMemberWithLatestAttendanceInGroup(
  query = query,
  cb = cb,
  root = root,
  requireCompliance = true,
) { _, moduleJoin ->
  cb.like(cb.lower(moduleJoin.get("name")), POST_PROGRAMME_MODULE_NAME_PATTERN)
}

/**
 * The post-programme reviews deadline is the date of the group's post-programme reviews placeholder
 * session. It has passed once that date is before today.
 */
fun hasPostProgrammeReviewDeadlinePassed(
  query: CriteriaQuery<*>,
  cb: CriteriaBuilder,
  root: Root<ProgrammeGroupEntity>,
): Predicate {
  val deadlineSubquery = query.subquery(Long::class.java)
  val sessionRoot = deadlineSubquery.from(SessionEntity::class.java)
  val moduleJoin = sessionRoot
    .join<SessionEntity, ModuleSessionTemplateEntity>("moduleSessionTemplate")
    .join<ModuleSessionTemplateEntity, ModuleEntity>("module")

  deadlineSubquery.select(cb.literal(1L))
  deadlineSubquery.where(
    cb.equal(sessionRoot.get<ProgrammeGroupEntity>("programmeGroup"), root),
    cb.isTrue(sessionRoot.get("isPlaceholder")),
    cb.like(cb.lower(moduleJoin.get("name")), POST_PROGRAMME_MODULE_NAME_PATTERN),
    cb.lessThan(sessionRoot.get("startsAt"), LocalDate.now().atStartOfDay()),
  )

  return cb.exists(deadlineSubquery)
}

/**
 * Whether any PoP in the group, active or removed, has an attended outcome for a session in this group
 * matching [isTargetSession].
 *
 * Attendance is append-only (changing an outcome inserts a new row), so only the latest attendance per
 * session and membership counts. This mirrors [uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.latestByCreatedAt]:
 * latest createdAt, then createdBy, then outcome code.
 */
private fun hasMemberWithLatestAttendanceInGroup(
  query: CriteriaQuery<*>,
  cb: CriteriaBuilder,
  root: Root<ProgrammeGroupEntity>,
  requireCompliance: Boolean,
  isTargetSession: (
    Join<SessionEntity, ModuleSessionTemplateEntity>,
    Join<ModuleSessionTemplateEntity, ModuleEntity>,
  ) -> Predicate,
): Predicate {
  val attendanceSubquery = query.subquery(Long::class.java)
  val attendanceRoot = attendanceSubquery.from(SessionAttendanceEntity::class.java)
  val sessionJoin = attendanceRoot.join<SessionAttendanceEntity, SessionEntity>("session")
  val membershipJoin = attendanceRoot.join<SessionAttendanceEntity, ProgrammeGroupMembershipEntity>("groupMembership")
  val moduleSessionTemplateJoin = sessionJoin.join<SessionEntity, ModuleSessionTemplateEntity>("moduleSessionTemplate")
  val moduleJoin = moduleSessionTemplateJoin.join<ModuleSessionTemplateEntity, ModuleEntity>("module")
  val outcomeJoin = attendanceRoot.join<SessionAttendanceEntity, SessionAttendanceNDeliusOutcomeEntity>("outcomeType")

  val predicates = mutableListOf(
    cb.equal(sessionJoin.get<ProgrammeGroupEntity>("programmeGroup"), root),
    cb.equal(membershipJoin.get<ProgrammeGroupEntity>("programmeGroup"), root),
    cb.isFalse(sessionJoin.get("isPlaceholder")),
    isTargetSession(moduleSessionTemplateJoin, moduleJoin),
    cb.isTrue(outcomeJoin.get("attendance")),
    cb.not(hasNewerAttendance(attendanceSubquery, cb, attendanceRoot)),
  )
  if (requireCompliance) {
    predicates.add(cb.isTrue(outcomeJoin.get("compliant")))
  }

  attendanceSubquery.select(cb.literal(1L))
  attendanceSubquery.where(*predicates.toTypedArray())

  return cb.exists(attendanceSubquery)
}

private fun hasNewerAttendance(
  parentSubquery: Subquery<Long>,
  cb: CriteriaBuilder,
  attendanceRoot: Root<SessionAttendanceEntity>,
): Predicate {
  val newerAttendanceSubquery = parentSubquery.subquery(Long::class.java)
  val newerAttendanceRoot = newerAttendanceSubquery.from(SessionAttendanceEntity::class.java)

  val createdAt = attendanceRoot.get<LocalDateTime>("createdAt")
  val newerCreatedAt = newerAttendanceRoot.get<LocalDateTime>("createdAt")
  val createdBy = attendanceRoot.get<String>("createdBy")
  val newerCreatedBy = newerAttendanceRoot.get<String>("createdBy")
  val outcomeCode = attendanceRoot.get<SessionAttendanceNDeliusOutcomeEntity>("outcomeType").get<String>("code")
  val newerOutcomeCode = newerAttendanceRoot.get<SessionAttendanceNDeliusOutcomeEntity>("outcomeType").get<String>("code")

  newerAttendanceSubquery.select(cb.literal(1L))
  newerAttendanceSubquery.where(
    cb.equal(newerAttendanceRoot.get<SessionEntity>("session"), attendanceRoot.get<SessionEntity>("session")),
    cb.equal(
      newerAttendanceRoot.get<ProgrammeGroupMembershipEntity>("groupMembership"),
      attendanceRoot.get<ProgrammeGroupMembershipEntity>("groupMembership"),
    ),
    cb.or(
      cb.greaterThan(newerCreatedAt, createdAt),
      cb.and(cb.equal(newerCreatedAt, createdAt), cb.greaterThan(newerCreatedBy, createdBy)),
      cb.and(
        cb.equal(newerCreatedAt, createdAt),
        cb.equal(newerCreatedBy, createdBy),
        cb.greaterThan(newerOutcomeCode, outcomeCode),
      ),
    ),
  )

  return cb.exists(newerAttendanceSubquery)
}
