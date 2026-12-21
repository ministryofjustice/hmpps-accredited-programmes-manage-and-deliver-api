package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import org.slf4j.LoggerFactory
import org.springframework.context.ApplicationEventPublisher
import org.springframework.data.repository.findByIdOrNull
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.controller.OpenOrClosed
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralStatusInfo
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.ReferralStatusTransitions
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.eventDetails.ReferralCompletionData
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.eventDetails.ReferralStartData
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toApi
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toCurrentGroupDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toCurrentStatus
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toSuggestedStatus
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.DEFAULT_CREATED_BY_VALUE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.MODULE_NAME_PREFIX_PRE_GROUP
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.BusinessException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.NotFoundException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ProgrammeGroupMembershipEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralStatusDescriptionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType.ONE_TO_ONE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.listener.ReferralProgrammeCompleteEvent
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event.listener.ReferralProgrammeStartedEvent
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupMembershipRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusTransitionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceRepository
import java.time.LocalDateTime
import java.util.UUID

@Service
@Transactional
class ReferralStatusService(
  private val referralStatusTransitionRepository: ReferralStatusTransitionRepository,
  private val referralStatusHistoryRepository: ReferralStatusHistoryRepository,
  private val referralStatusDescriptionRepository: ReferralStatusDescriptionRepository,
  private val programmeGroupMembershipRepository: ProgrammeGroupMembershipRepository,
  private val referralRepository: ReferralRepository,
  private val sessionAttendanceRepository: SessionAttendanceRepository,
  private val applicationEventPublisher: ApplicationEventPublisher,
  private val userService: UserService,
) {

  private val log = LoggerFactory.getLogger(this::class.java)

  fun getStatusTransitionsForReferral(referralId: UUID): ReferralStatusTransitions? {
    val currentStatus =
      referralStatusHistoryRepository.findFirstByReferralIdOrderByCreatedAtDesc(referralId) ?: return null
    val availableStatusesToDisplay =
      referralStatusTransitionRepository.findByFromStatusIdAndIsVisibleTrueOrderByPriorityAsc(currentStatus.referralStatusDescription.id)

    val statuses = availableStatusesToDisplay.map { it.toStatus.toApi(it.description) }

    // There will only ever be one isSuggested is true transition from each status
    val suggestedStatus =
      referralStatusTransitionRepository.findFirstByFromStatusIdAndIsSuggestedTrue(currentStatus.referralStatusDescription.id)

    val currentGroupMembership = programmeGroupMembershipRepository.findCurrentGroupByReferralId(referralId)
    val preGroupAttendances = currentGroupMembership?.attendances?.filter { attendanceEntity ->
      attendanceEntity.session.sessionType == ONE_TO_ONE &&
        attendanceEntity.session.moduleName.startsWith(MODULE_NAME_PREFIX_PRE_GROUP)
    }

    return ReferralStatusTransitions(
      currentStatus = currentStatus.toCurrentStatus(),
      availableStatuses = statuses,
      suggestedStatus = suggestedStatus?.toSuggestedStatus(),
      currentGroupDetails = currentGroupMembership?.toCurrentGroupDetails(
        personName = PersonName(currentStatus.referral.personForename, currentStatus.referral.personMiddleNames, currentStatus.referral.personSurname),
        sessionAttendances = preGroupAttendances,
      ),
    )
  }

  fun getAllStatuses(): List<ReferralStatusDescriptionEntity> = referralStatusDescriptionRepository.findAllByDeletedAtIsNull().sortedBy { it.referralStatusType }

  fun getOpenOrClosedStatuses(openOrClosed: OpenOrClosed): List<ReferralStatusDescriptionEntity> {
    val isClosed = openOrClosed === OpenOrClosed.CLOSED
    return referralStatusDescriptionRepository.findAllByIsClosedAndDeletedAtIsNull(isClosed)
  }

  fun getOpenOrClosedStatusesDescriptions(openOrClosed: OpenOrClosed) = getOpenOrClosedStatuses(openOrClosed).map { it.referralStatusType.displayName }

  fun getStatusChangeDetailsForReferral(referralId: UUID): ReferralStatusInfo {
    val statusHistory =
      referralStatusHistoryRepository.findFirstByReferralIdOrderByCreatedAtDesc(referralId)
        ?: throw NotFoundException("Referral with id: $referralId could not be found.")

    val referral = statusHistory.referral
    val sourcedFrom = referral.sourcedFrom
    val eventId = referral.eventId
    val eventNumber = referral.eventNumber

    requireNotNull(sourcedFrom) { "SourcedFrom must not be null" }
    requireNotNull(eventId) { "EventId must not be null" }
    requireNotNull(eventNumber) { "EventNumber must not be null" }

    // Map our M&D status description to a more readable string
    // e.g. Awaiting allocation -> The person is ready to be allocated to a programme group.
    val statusInfo =
      ReferralStatusType.fromDisplayName(statusHistory.referralStatusDescription.referralStatusType.displayName)

    return ReferralStatusInfo(
      newStatus = statusInfo,
      sourcedFromEntityType = sourcedFrom,
      sourcedFromEntityId = eventId.toLong(),
      eventNumber = eventNumber,
      notes = statusHistory.additionalDetails,
      description = statusInfo.description,
      username = resolveUsername(statusHistory.createdBy, referral.crn),
    )
  }

  fun getCompletionDataForReferral(referralId: UUID): ReferralCompletionData {
    val referral = referralRepository.findByIdOrNull(referralId)
      ?: throw NotFoundException("Referral with id $referralId not found")

    val eventId = requireNotNull(referral.eventId) { "EventId must not be null" }

    val currentGroupMembership = referral.programmeGroupMemberships.maxByOrNull { it.createdAt }
      ?: throw NotFoundException("No group membership found for referral $referralId")

    val (postProgrammeReviewSession, attendance) = findPostProgrammeReviewAttendance(currentGroupMembership)
      ?: throw NotFoundException("No attendance record found for referral $referralId in post-programme review session")

    val attended = attendance.outcomeType.attendance == true
    val complied = attendance.outcomeType.compliant

    if (!attended || !complied) {
      throw BusinessException("Referral $referralId did not attend or comply with the post-programme review session")
    }
    // Delius terminates the requirement or licence condition on this date: the date the person's first booked
    // post-programme review in this group was scheduled for, before any re-arranging, or the date the review took
    // place if that was earlier (e.g. it was brought forward). Catch-ups and reviews booked later never count, and a
    // deleted review drops out so the next one booked is used. Reviews booked before original dates were recorded use
    // their current date.
    val firstBookedPostProgrammeReview = currentGroupMembership.programmeGroup.sessions
      .filter { it.moduleSessionTemplate.module.isPostProgrammeModule() && !it.isPlaceholder && !it.isCatchup }
      .filter { session -> session.attendees.any { it.referralId == referralId } }
      .minWithOrNull(compareBy { it.createdAt })
    val firstScheduledFor = firstBookedPostProgrammeReview?.let { it.originalStartsAt ?: it.startsAt }
      ?: postProgrammeReviewSession.startsAt
    val completedAt = minOf(firstScheduledFor, postProgrammeReviewSession.startsAt)

    return ReferralCompletionData(
      licReqId = eventId,
      licReqCompletedAt = completedAt,
      sourcedFromEntityType = referral.sourcedFrom!!,
    )
  }

  fun checkAndPublishCompletionEvent(referralId: UUID): Boolean {
    val referral = referralRepository.findByIdOrNull(referralId) ?: return false

    // Check if the referral status is "Programme complete"
    val currentStatus = referralStatusHistoryRepository.findFirstByReferralIdOrderByCreatedAtDesc(referralId)
    if (currentStatus?.referralStatusDescription?.referralStatusType != ReferralStatusType.PROGRAMME_COMPLETE) {
      log.debug(
        "Referral is not in Programme complete status, not publishing completion event for referral: {}",
        referralId,
      )
      return false
    }

    // Check if the referral has attended and complied with the post-programme review
    if (!hasValidPostProgrammeReviewAttendance(referral)) {
      log.debug(
        "No valid post programme review attendance, not publishing completion event for referral: {}",
        referralId,
      )
      return false
    }
    // Publish the completion event
    applicationEventPublisher.publishEvent(ReferralProgrammeCompleteEvent(referral.id!!))

    return true
  }

  fun getStartDataForReferral(referralId: UUID): ReferralStartData {
    val referral = referralRepository.findByIdOrNull(referralId)
      ?: throw NotFoundException("Referral with id $referralId not found")

    val eventId = requireNotNull(referral.eventId) { "EventId must not be null" }

    val actualStartDate = referral.actualStartDate
      ?: throw NotFoundException("No actual start date recorded for referral $referralId")

    return ReferralStartData(
      licReqId = eventId,
      licReqStartedAt = actualStartDate,
      sourcedFromEntityType = referral.sourcedFrom!!,
    )
  }

  /**
   * The Actual Start Date for a referral's requirement/licence condition is the date of the first
   * pre-group one-to-one session that was attended. This is only ever set once: once an actual start
   * date has been recorded, subsequent pre-group one-to-ones (attended or not) must not overwrite it.
   */
  fun checkAndPublishProgrammeStartedEvent(referralId: UUID): Boolean {
    val referral = referralRepository.findByIdOrNull(referralId) ?: return false

    if (referral.actualStartDate != null) {
      log.debug(
        "Actual start date already recorded, not publishing programme started event for referral: {}",
        referralId,
      )
      return false
    }

    val currentGroupMembership = referral.programmeGroupMemberships.maxByOrNull { it.createdAt } ?: return false

    val (preGroupOneToOneSession, _) = findFirstAttendedPreGroupOneToOne(currentGroupMembership) ?: return false

    referral.actualStartDate = preGroupOneToOneSession.startsAt
    referralRepository.save(referral)

    applicationEventPublisher.publishEvent(ReferralProgrammeStartedEvent(referral.id!!))

    return true
  }

  /**
   * A referral can have multiple pre-group one-to-one sessions (e.g. following a non-attendance).
   * We look at all non-placeholder pre-group one-to-one sessions, in chronological order, and return
   * the first one that was actually attended and complied with (outcome "Attended - Complied", ATTC)
   * against this membership. Outcomes such as "Attended - Failed to Comply" (AFTC) or any non-attendance
   * do not count, so the actual start date stays blank until the programme is genuinely started.
   */
  private fun findFirstAttendedPreGroupOneToOne(
    currentGroupMembership: ProgrammeGroupMembershipEntity,
  ): Pair<SessionEntity, SessionAttendanceEntity>? = currentGroupMembership.programmeGroup.sessions
    .filter { it.moduleSessionTemplate.module.isPreGroupModule() && !it.isPlaceholder }
    .sortedBy { it.startsAt }
    .mapNotNull { session ->
      sessionAttendanceRepository.findFirstBySessionIdAndGroupMembershipIdOrderByRecordedAtDesc(
        sessionId = session.id!!,
        groupMembershipId = currentGroupMembership.id!!,
      )?.let { session to it }
    }
    .firstOrNull { (_, attendance) ->
      attendance.outcomeType.attendance == true && attendance.outcomeType.compliant == true
    }

  private fun hasValidPostProgrammeReviewAttendance(referral: ReferralEntity): Boolean {
    val currentGroupMembership = referral.programmeGroupMemberships.maxByOrNull { it.createdAt } ?: return false

    val (_, attendance) = findPostProgrammeReviewAttendance(currentGroupMembership) ?: return false

    val attended = attendance.outcomeType.attendance == true
    val complied = attendance.outcomeType.compliant == true

    return attended && complied
  }

  /**
   * A programme group can contain multiple post-programme review sessions (one per referral),
   * so we can't just pick the first post-programme session in the group. Instead, we look at
   * all non-placeholder post-programme sessions and keep the one that actually has an attendance
   * recorded against this membership, taking the most recent by recorded date if there is more
   * than one.
   */
  private fun findPostProgrammeReviewAttendance(
    currentGroupMembership: ProgrammeGroupMembershipEntity,
  ): Pair<SessionEntity, SessionAttendanceEntity>? = currentGroupMembership.programmeGroup.sessions
    .filter { it.moduleSessionTemplate.module.isPostProgrammeModule() && !it.isPlaceholder }
    .mapNotNull { session ->
      sessionAttendanceRepository.findFirstBySessionIdAndGroupMembershipIdOrderByRecordedAtDesc(
        sessionId = session.id!!,
        groupMembershipId = currentGroupMembership.id!!,
      )?.let { session to it }
    }
    .maxByOrNull { (_, attendance) -> attendance.recordedAt ?: LocalDateTime.MIN }

  /**
   * When Delius makes a call to retrieve the status info for a referral they need to have a real username present to assign
   * the contact to. In our service we have some automated status changes that get associated with [DEFAULT_CREATED_BY_VALUE]
   * we don't want to change this in our service but for any status with this user we can retrieve the Probation Practitioner username
   * and send that to Delius to be assigned to the contact, falling back to [DEFAULT_CREATED_BY_VALUE] if the call fails.
   */
  private fun resolveUsername(createdBy: String, crn: String): String {
    if (createdBy != DEFAULT_CREATED_BY_VALUE) return createdBy

    val probationPractitioner = try {
      userService.getPersonalDetailsByIdentifier(crn).probationPractitioner
    } catch (ex: Exception) {
      log.warn("Failed to fetch personal details from nDelius for CRN $crn: ${ex.message}")
      null
    }

    if (probationPractitioner == null) {
      log.warn("No probation practitioner found in nDelius for CRN $crn, falling back to $DEFAULT_CREATED_BY_VALUE")
      return DEFAULT_CREATED_BY_VALUE
    }

    return probationPractitioner.code
  }
}
