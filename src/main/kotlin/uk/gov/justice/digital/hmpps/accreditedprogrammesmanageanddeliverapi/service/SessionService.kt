package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import org.slf4j.LoggerFactory
import org.springframework.context.annotation.Lazy
import org.springframework.data.repository.findByIdOrNull
import org.springframework.http.HttpStatus
import org.springframework.security.core.context.SecurityContextHolder
import org.springframework.stereotype.Service
import org.springframework.transaction.annotation.Transactional
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.EditSessionDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.RescheduleSessionDetails
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.Session
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.attendance.SessionAttendee
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.EditSessionAttendeesResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.RescheduleSessionRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.UserTeamMember
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.fromDateTime
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.recordAttendance.Option
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.recordAttendance.RecordSessionAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.recordAttendance.SessionAttendancePerson
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.recordAttendance.SessionPersonAttendance
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionDateAndTimeResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionFacilitatorRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.EditSessionFacilitatorsResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.session.toEditSessionFacilitator
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.toLocalTime
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.toSessionAttendee
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.sessionNotes.SessionNotes
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.toApi
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.ClientResult
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.UpdateAppointmentRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.UpdateAppointmentsRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.model.toUpdateAppointmentRequest
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.UNKNOWN_USER_USERNAME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.Constants.UUID_REGEX_PATTERN
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.AppointmentUpdateException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.BusinessException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.common.exception.NotFoundException
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.AttendeeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.NDeliusAppointmentEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralStatusDescriptionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionAttendanceNDeliusOutcomeEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionFacilitatorEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.currentOutcomeCode
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.latestByCreatedAt
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.toEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.FacilitatorType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.AFTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.ATTC
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionAttendanceNDeliusCode.UAAB
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.IntegrationActivityType.UPDATE_APPOINTMENT_N_DELIUS
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.ON_PROGRAMME
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralStatusType.SCHEDULED
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.UserActivityType.RECORD_ATTENDANCE
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupMembershipRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ProgrammeGroupRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralStatusDescriptionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionAttendanceOutcomeTypeRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.SessionRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.AuthenticationUtils
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.SessionNameContext
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.SessionNameFormatter
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils.formatTimeOfSession
import java.time.Clock
import java.time.Duration
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import java.util.UUID

@Service
@Transactional
class SessionService(
  private val sessionRepository: SessionRepository,
  private val scheduleService: ScheduleService,
  private val programmeGroupMembershipRepository: ProgrammeGroupMembershipRepository,
  private val facilitatorService: FacilitatorService,
  private val referralRepository: ReferralRepository,
  private val nDeliusIntegrationApiClient: NDeliusIntegrationApiClient,
  private val sessionAttendanceOutcomeTypeRepository: SessionAttendanceOutcomeTypeRepository,
  private val sessionNameFormatter: SessionNameFormatter,
  private val referralStatusService: ReferralStatusService,
  private val telemetryService: TelemetryService,
  private val authenticationUtils: AuthenticationUtils,
  private val userService: UserService,
  private val regionService: RegionService,
  private val clock: Clock,
  private val userAccessService: UserAccessService,
  private val nDeliusAppointmentRepository: NDeliusAppointmentRepository,
  @Lazy private val referralService: ReferralService,
  private val referralStatusDescriptionRepository: ReferralStatusDescriptionRepository,
  private val programmeGroupRepository: ProgrammeGroupRepository,
) {
  companion object {
    private val log = LoggerFactory.getLogger(this::class.java)
    private const val MISSING_APPOINTMENT_ERROR_MESSAGE = "Could not find appointments with references"
  }

  fun getSessionDetailsToEdit(sessionId: UUID): EditSessionDetails {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }
    return EditSessionDetails(
      sessionId = sessionId,
      groupCode = session.programmeGroup.code,
      sessionName = sessionNameFormatter.format(session, SessionNameContext.Default),
      sessionDate = session.startsAt.format(DateTimeFormatter.ofPattern("d/M/yyyy")),
      sessionStartTime = fromDateTime(session.startsAt),
      sessionEndTime = fromDateTime(session.endsAt),
      isEmptyGroup = !programmeGroupMembershipRepository.existsByProgrammeGroupId(session.programmeGroup.id!!),
    )
  }

  fun getRescheduleSessionDetails(sessionId: UUID): RescheduleSessionDetails {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }

    return RescheduleSessionDetails(
      sessionId = sessionId,
      sessionName = sessionNameFormatter.format(session, SessionNameContext.Default),
      previousSessionDateAndTime = formatPreviousSessionDateAndTime(session),
    )
  }

  fun rescheduleSessions(sessionId: UUID, request: RescheduleSessionRequest): EditSessionDateAndTimeResponse {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }

    val requestedStartTime = LocalDateTime.of(request.sessionStartDate, request.sessionStartTime.toLocalTime())
    val startOffset = Duration.between(session.startsAt, requestedStartTime)
    val requestedEndTime = LocalDateTime.of(
      request.sessionStartDate,
      request.sessionEndTime?.toLocalTime() ?: session.endsAt.plus(startOffset).toLocalTime(),
    )

    if (!requestedEndTime.isAfter(requestedStartTime)) {
      log.warn("Invalid reschedule request received for session with id: $sessionId. Requested end time $requestedEndTime is not after requested start time $requestedStartTime")
      throw BusinessException("The session end time must be after the session start time.")
    }

    // update the start and end times of the requested session
    session.startsAt = requestedStartTime
    session.endsAt = requestedEndTime

    // Reschedule later group sessions, place-holder one-to-ones, but not catch-up sessions. Only main group sessions
    // do this, matching the UI, so moving a one-to-one or a catch-up only ever moves that session.
    if (request.rescheduleOtherSessions && session.sessionType == SessionType.GROUP && !session.isCatchup) {
      val now = LocalDateTime.now(clock)

      // Empty groups (no membership, ever) may cascade-reschedule past sessions too: this supports
      // migrating in-flight groups that were created with an early start date and then rescheduled
      // from the point in the programme they are currently at. It is restricted to empty groups so we
      // never move past sessions that could have recorded attendance/outcomes.
      val isEmptyGroup = !programmeGroupMembershipRepository.existsByProgrammeGroupId(session.programmeGroup.id!!)

      // Select and order sessions that come AFTER the rescheduled session in template order
      // (module number then session number), not by the current scheduled date.
      // A date-based filter would miss sessions that are later in template order but
      // currently have an earlier date (e.g. due to a prior ordering bug).
      // For groups with members, only future sessions may be auto-rescheduled: past sessions must
      // never be moved. For empty groups, past sessions may also be cascaded.
      val subsequentGroupSessions = session.programmeGroup.sessions
        .asSequence()
        .filter { it.sessionType == SessionType.GROUP || it.isPlaceholder }
        .filter { it.id != session.id }
        .filter { !it.isCatchup }
        .filter { isEmptyGroup || it.startsAt > now }
        .filter {
          it.moduleNumber > session.moduleNumber ||
            (it.moduleNumber == session.moduleNumber && it.sessionNumber > session.sessionNumber)
        }
        .sortedWith(compareBy({ it.moduleNumber }, { it.sessionNumber }, { it.startsAt }))
        .toList()

      // For groups with members, anchor on the later of the edited session's new date and today, so
      // later sessions are never generated into the past. For empty groups, honour the edited
      // session's new date exactly so the schedule can be moved to any point.
      val anchorDate = if (isEmptyGroup) {
        session.startsAt.toLocalDate()
      } else {
        maxOf(session.startsAt.toLocalDate(), now.toLocalDate())
      }
      // Start from the day after the anchor so later sessions take the next available slots. This
      // works regardless of whether the rescheduled session is on a slot day: when it is, its own slot is
      // skipped; when it is not, the first available slot goes to the next session rather than being
      // consumed as if it were the rescheduled session's own.
      scheduleService.moveSessionsOntoSlots(
        slots = session.programmeGroup.programmeGroupSessionSlots,
        sessions = subsequentGroupSessions,
        startFrom = anchorDate.plusDays(1),
      )

      updateNDeliusAppointmentsForSessions(subsequentGroupSessions + session)
      return EditSessionDateAndTimeResponse("The date and time and schedule have been updated.")
    }

    updateNDeliusAppointmentsForSessions(listOf(session))

    return EditSessionDateAndTimeResponse("The date and time have been updated.")
  }

  /**
   * Reschedules a group's sessions onto its days and times after those, or its start date, have changed and the
   * user chose to update the schedule automatically. The group's existing sessions are moved in the same way as
   * when one session is moved with 'automatically move other sessions'. So sessions the user has added or deleted,
   * catch-ups, one-to-ones booked with a person, and changes to who attends a session are all kept.
   *
   * Groups with members only move their future sessions, starting no earlier than today or the day after their
   * most recent past session. Empty groups (no membership, ever) move every session from the start date, to
   * support migrating in-flight groups that were created with an early start date.
   */
  fun rescheduleSessionsForGroup(programmeGroupId: UUID) {
    val group = requireNotNull(programmeGroupRepository.findByIdOrNull(programmeGroupId)) {
      "Group must not be null"
    }
    val now = LocalDateTime.now(clock)
    val isEmptyGroup = !programmeGroupMembershipRepository.existsByProgrammeGroupId(programmeGroupId)

    // Main group sessions and one-to-one placeholders move, in template order (module number, then session number,
    // then date so two sessions of the same kind keep their order). Catch-ups and one-to-ones booked with a person
    // stay where they are.
    val sessionsToMove = group.sessions
      .filter { it.sessionType == SessionType.GROUP || it.isPlaceholder }
      .filter { !it.isCatchup }
      .filter { isEmptyGroup || it.startsAt > now }
      .sortedWith(compareBy({ it.moduleNumber }, { it.sessionNumber }, { it.startsAt }))

    val startFrom = if (isEmptyGroup) {
      group.earliestPossibleStartDate
    } else {
      // The latest of: the day after the most recent past session, so no moved session comes before it; the
      // group's start date, honoured when e.g. a future restart date was set; and today, so no session is moved
      // into the past.
      val mostRecentPastSession = group.sessions.filter { it.startsAt <= now }.maxByOrNull { it.startsAt }
      listOfNotNull(
        mostRecentPastSession?.startsAt?.toLocalDate()?.plusDays(1),
        group.earliestPossibleStartDate,
        now.toLocalDate(),
      ).max()
    }

    scheduleService.moveSessionsOntoSlots(group.programmeGroupSessionSlots, sessionsToMove, startFrom)
    updateNDeliusAppointmentsForSessions(sessionsToMove)
  }

  fun updateNDeliusAppointmentsForSessions(sessions: List<SessionEntity>) {
    val sessionsWithAppointment = sessions.filter { it.ndeliusAppointments.isNotEmpty() }.ifEmpty { return }
    // The outcome must be sent because nDelius clears it when none is sent. Notes must not be, because nDelius
    // appends them on every update and keeps the notes it already has when none are sent.
    val updateRequests =
      sessionsWithAppointment.flatMap { session ->
        session.ndeliusAppointments.map {
          it.toUpdateAppointmentRequest(outcome = it.currentOutcomeCode(), sessionNameFormatter = sessionNameFormatter)
        }
      }

    when (
      val response = nDeliusIntegrationApiClient.updateAppointmentsInDelius(UpdateAppointmentsRequest(updateRequests))
    ) {
      is ClientResult.Failure.StatusCode -> {
        handleUpdateAppointmentBadRequestResponseError(
          errorMessage = response.getErrorMessage(),
          responseStatusValue = response.status.value(),
          updateAppointmentRequestList = updateRequests,
          programmeGroupId = sessions.first().programmeGroup.id!!,
          exception = response.toException(),
        )
      }

      is ClientResult.Failure.Other -> {
        handleUpdateAppointmentResponseError(
          errorMessage = response.getErrorMessage(),
          exception = response.toException(),
        )
      }

      is ClientResult.Success -> {
        handleUpdateAppointmentResponseSuccess(
          logMessage = "${updateRequests.size} appointments updated in nDelius for sessions with ids: ${
            sessionsWithAppointment.map { it.id }.joinToString(", ")
          }",
        )
      }
    }
  }

  fun getSession(sessionId: UUID): Session {
    val entity = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session with id $sessionId not found.")
    }

    val username = authenticationUtils.getUsername()
    val caseReferenceNumbers = entity.attendees.map { attendee -> attendee.referral.crn }.toList()
    val usernameAccessMap = userAccessService.determineUserAccess(username, caseReferenceNumbers)

    return entity.toApi(sessionNameFormatter, usernameAccessMap)
  }

  fun getSessionAttendees(sessionId: UUID): EditSessionAttendeesResponse {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }
    val groupMembers = programmeGroupMembershipRepository.findAllActiveByProgrammeGroupId(session.programmeGroup.id!!)
    val sessionAttendees =
      groupMembers.map { groupMember -> groupMember.toSessionAttendee(session.attendees.map(AttendeeEntity::referralId)) }
    val username = authenticationUtils.getUsername()
    val caseReferenceNumbers = sessionAttendees.map { attendee -> attendee.crn }.toList()
    val usernameAccessMap = userAccessService.determineUserAccess(username, caseReferenceNumbers)
    sessionAttendees.forEach { attendee ->
      val access = usernameAccessMap[attendee.crn]
      attendee.isLimitedAccessOffender = access?.isLimitedAccessOffender
      attendee.isExcluded = access?.isExcluded
    }

    return EditSessionAttendeesResponse(
      sessionId = sessionId,
      sessionName = sessionNameFormatter.format(session, SessionNameContext.Default),
      sessionType = session.sessionType,
      isCatchup = session.isCatchup,
      attendees = sessionAttendees,
    )
  }

  fun getSessionFacilitators(sessionId: UUID): EditSessionFacilitatorsResponse {
    val username = authenticationUtils.getUsername()
    val userRegion = userService.getUserRegions(username).firstOrNull()

    val regionFacilitators: MutableList<UserTeamMember> =
      if (userRegion == null) {
        mutableListOf()
      } else {
        regionService.getTeamMembersByRegionCode(userRegion.code)
          .toMutableList()
      }

    return getSessionFacilitators(sessionId, regionFacilitators)
  }

  fun getSessionFacilitators(
    sessionId: UUID,
    regionFacilitators: MutableList<UserTeamMember>,
  ): EditSessionFacilitatorsResponse {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }

    val sessionFacilitatorCodes = session.sessionFacilitators.map { it.facilitatorCode }

    return EditSessionFacilitatorsResponse(
      pageTitle = "Edit ${sessionNameFormatter.format(session, SessionNameContext.Default)}",
      facilitators = regionFacilitators.map { it.toEditSessionFacilitator(sessionFacilitatorCodes) },
    )
  }

  fun editSessionFacilitators(
    sessionId: UUID,
    editSessionFacilitatorsRequest: List<EditSessionFacilitatorRequest>,
  ) {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }

    val sessionFacilitators = editSessionFacilitatorsRequest.map { facilitatorRequest ->
      val facilitatorEntity = facilitatorService.findOrCreateFacilitator(facilitatorRequest)

      SessionFacilitatorEntity(
        facilitator = facilitatorEntity,
        session = session,
        facilitatorType = FacilitatorType.REGULAR_FACILITATOR,
      )
    }.toMutableSet()

    session.sessionFacilitators.clear()
    session.sessionFacilitators.addAll(sessionFacilitators)

    sessionRepository.save(session)
    updateNDeliusAppointmentsForSessions(listOf(session))
  }

  // Deletes session and returns the deleted entity and a properly formatted session name as a string
  // e.g. 'Getting started 1 catch-up'
  fun deleteSession(sessionId: UUID): Pair<SessionEntity, String> {
    val sessionEntity = sessionRepository.findByIdOrNull(sessionId) ?: throw NotFoundException(
      "Session with id $sessionId not found.",
    )
    // We have to format the session name here before we delete it as there are some lazily loaded entities that will be removed after session deletion.
    val formattedSessionName = sessionNameFormatter.format(sessionEntity, SessionNameContext.Default)
    scheduleService.removeNDeliusAppointments(sessionEntity.ndeliusAppointments.toList(), listOf(sessionEntity))
    sessionRepository.delete(sessionEntity)
    return sessionEntity to formattedSessionName
  }

  fun updateSessionAttendees(sessionId: UUID, referralIds: List<UUID>): String {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }

    val currentReferralIds = session.attendees.map { it.referralId }.toSet()
    val newReferralIdsSet = referralIds.toSet()

    val addedReferralIds = newReferralIdsSet - currentReferralIds
    val removedReferralIds = currentReferralIds - newReferralIdsSet

    if (removedReferralIds.isNotEmpty() && session.startsAt.isBefore(LocalDateTime.now(clock))) {
      log.warn("Attempt to remove nDelius Appointment from a past session")
    }

    val addedNames = referralIds
      .filter { it in addedReferralIds }
      .map { referralId ->
        val referral = referralRepository.findById(referralId).orElseThrow {
          NotFoundException("Referral not found with id: $referralId")
        }
        "${referral.personForename} ${referral.personSurname}"
      }

    var removedNames = emptyList<String>()
    var nDeliusAppointmentsToRemove = emptyList<NDeliusAppointmentEntity>()

    // Only interested in future sessions for removal
    if (!session.startsAt.isBefore(LocalDateTime.now(clock))) {
      removedNames = session.attendees
        .filter { it.referralId in removedReferralIds }
        .map { "${it.personForename} ${it.personSurname}" }

      nDeliusAppointmentsToRemove = session.ndeliusAppointments
        .filter { it.referral.id in removedReferralIds }
        .toList()

      session.attendees.removeIf { it.referralId in removedReferralIds }
    }

    val newAttendees = addedReferralIds.map { referralId ->
      val referral = referralRepository.findById(referralId).orElseThrow {
        NotFoundException("Referral not found with id: $referralId")
      }
      AttendeeEntity(referral = referral, session = session)
    }

    session.attendees.addAll(newAttendees)
    sessionRepository.save(session)

    if (newAttendees.isNotEmpty()) {
      scheduleService.createNdeliusAppointmentsForSessions(newAttendees)
    }

    if (nDeliusAppointmentsToRemove.isNotEmpty()) {
      scheduleService.removeNDeliusAppointments(nDeliusAppointmentsToRemove, listOf(session))
    }

    val addedMessage = buildSessionAttendeesUpdateMessage(addedNames, "added to")
    val removedMessage = buildSessionAttendeesUpdateMessage(removedNames, "removed from")

    return if (addedMessage.isEmpty() && removedMessage.isEmpty()) "No changes were made" else "$addedMessage$removedMessage".trim()
  }

  fun buildSessionAttendeesUpdateMessage(names: List<String>, action: String): String {
    if (names.isEmpty()) return ""

    val joinedNames = names.joinToString(", ")
    val verb = if (names.size == 1) "has" else "have"
    return "$joinedNames $verb been $action this session. "
  }

  fun saveSessionAttendance(sessionId: UUID, sessionAttendance: SessionAttendance): SessionAttendance {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session not found with id: $sessionId")
    }

    val sessionAttendeeReferralIds = session.attendees.map { it.referralId }.toSet()
    val invalidReferralIds =
      sessionAttendance.attendees.map { it.referralId }.filterNot { it in sessionAttendeeReferralIds }
    if (invalidReferralIds.isNotEmpty()) {
      throw BusinessException(
        "Cannot record attendance for session $sessionId: referral ids ${invalidReferralIds.joinToString(", ")} are not attendees of this session",
      )
    }

    val latestAttendanceByReferralId = session.attendances
      .groupBy { it.groupMembership.referral.id }
      .mapValues { (_, attendances) ->
        attendances.maxWithOrNull(
          compareBy<SessionAttendanceEntity> { it.createdAt }
            .thenBy { it.recordedAt },
        )
      }

    // Only record attendees with something new either a first outcome or changed notes. Unchanged resubmissions
    // must not reach nDelius, which appends the notes on every update.
    val changedAttendees = sessionAttendance.attendees.filter { attendee ->
      val latestAttendance = latestAttendanceByReferralId[attendee.referralId] ?: return@filter true

      // Check if outcome has changed
      val outcomeChanged = attendee.outcomeCode != latestAttendance.outcomeType.code

      // Check if notes have changed (if new notes are provided)
      val submittedNotes = attendee.sessionNotes?.trim()
      val latestNotes = latestAttendance.notesHistory.maxByOrNull { it.createdAt }?.notes?.trim()
      val notesChanged = !submittedNotes.isNullOrEmpty() && submittedNotes != latestNotes

      // Include if either outcome or notes have changed
      outcomeChanged || notesChanged
    }

    if (changedAttendees.isEmpty()) {
      log.info("No new outcomes or session notes submitted for session with id: $sessionId, nothing to record")
      sessionAttendance.responseMessage = "Attendance saved for session $sessionId"
      return sessionAttendance
    }

    val createdByUsername = SecurityContextHolder.getContext().authentication?.name ?: UNKNOWN_USER_USERNAME
    val sessionAttendanceEntities = getSessionAttendanceFromAttendees(changedAttendees, session, createdByUsername)
    session.attendances.addAll(sessionAttendanceEntities)
    sessionRepository.save(session)

    log.info("Starting to update appointments in nDelius for ${changedAttendees.size} of ${sessionAttendance.attendees.size} submitted attendees for session with id: $sessionId")
    val updateAppointmentRequests = changedAttendees.mapNotNull { attendee ->
      val referralId = attendee.referralId
      val nDeliusAppointment = session.ndeliusAppointments.find { it.referral.id == referralId }

      // nDelius appends notes on every update, so when only the outcome has changed the notes must not be sent again
      val latestNotes =
        latestAttendanceByReferralId[referralId]?.notesHistory?.maxByOrNull { it.createdAt }?.notes?.trim()
      val notesToSend = attendee.sessionNotes.takeUnless { it?.trim() == latestNotes }

      nDeliusAppointment?.toUpdateAppointmentRequest(notesToSend, attendee.outcomeCode, sessionNameFormatter)
    }

    log.info("Updating ${updateAppointmentRequests.size} appointments in nDelius for session with id: $sessionId")
    if (updateAppointmentRequests.isNotEmpty()) {
      when (
        val response =
          nDeliusIntegrationApiClient.updateAppointmentsInDelius(UpdateAppointmentsRequest(updateAppointmentRequests))
      ) {
        is ClientResult.Failure.StatusCode -> {
          handleUpdateAppointmentBadRequestResponseError(
            errorMessage = response.getErrorMessage(),
            responseStatusValue = response.status.value(),
            updateAppointmentRequestList = updateAppointmentRequests,
            programmeGroupId = session.programmeGroup.id!!,
            exception = response.toException(),
          )
        }

        is ClientResult.Failure.Other -> {
          handleUpdateAppointmentResponseError(
            errorMessage = response.getErrorMessage(),
            exception = response.toException(),
          )
        }

        is ClientResult.Success -> {
          handleUpdateAppointmentResponseSuccess(
            logMessage = "${updateAppointmentRequests.size} appointments created in Ndelius for group with id: ${session.programmeGroup.id!!}",
          )
        }
      }
    }

    // If this is a post-programme review session, check if completion events should be published.
    val isPostProgrammeReviewSession =
      session.moduleSessionTemplate.module.isPostProgrammeModule() && !session.isPlaceholder
    if (isPostProgrammeReviewSession) {
      changedAttendees.forEach { attendee ->
        try {
          referralStatusService.checkAndPublishCompletionEvent(attendee.referralId)
        } catch (e: Exception) {
          log.error("Failed to check and publish completion event for referral with id: ${attendee.referralId}", e)
        }
      }
    }

    // If this is a pre-group one-to-one session, check if the programme started event should be published.
    val isPreGroupOneToOneSession =
      session.moduleSessionTemplate.module.isPreGroupModule() && !session.isPlaceholder
    if (isPreGroupOneToOneSession) {
      changedAttendees.forEach { attendee ->
        try {
          referralStatusService.checkAndPublishProgrammeStartedEvent(attendee.referralId)
        } catch (e: Exception) {
          log.error(
            "Failed to check and publish programme started event for referral with id: ${attendee.referralId}",
            e,
          )
        }
      }
    }

    changedAttendees.firstOrNull()?.let { attendee ->
      val referral = referralRepository.findByIdOrNull(attendee.referralId)
      telemetryService.logToAppInsights(
        referralEntity = referral,
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }

    publishCompletionEvent(session = session, changedAttendees = changedAttendees)
    logCreateAttendance(changedAttendees = changedAttendees)
    transitionReferralStatus(
      session = session,
      changedAttendees = changedAttendees,
      username = createdByUsername,
    )
    sessionAttendance.responseMessage = "Attendance saved for session $sessionId"

    return sessionAttendance
  }

  fun getRecordAttendanceBySessionId(sessionId: UUID, referralIds: List<UUID>?): RecordSessionAttendance {
    val session = sessionRepository.findById(sessionId)
      .orElseThrow { NotFoundException("Session not found with id: $sessionId") }
    val programmeGroup = session.programmeGroup

    val outcomeOptions = sessionAttendanceOutcomeTypeRepository.findAll().map(::getOptionFromOutcome)
    val referralIdFilter = referralIds?.toSet()

    val latestAttendanceByReferralId = session.attendances
      .groupBy { it.groupMembership.referral.id }
      .mapValues { (_, attendances) -> attendances.latestByCreatedAt() }

    val filteredAttendees = session.attendees.filter { attendee ->
      referralIdFilter == null || attendee.referralId in referralIdFilter
    }

    val userAccessMap = userAccessService.determineUserAccess(
      authenticationUtils.getUsername(),
      filteredAttendees.map { it.referral.crn },
    )

    return RecordSessionAttendance(
      sessionTitle = session.sessionName,
      sessionModule = sessionNameFormatter.format(session, SessionNameContext.RecordSessionAttendance),
      groupRegionName = programmeGroup.regionName,
      isCatchup = session.isCatchup,
      people = filteredAttendees.map { attendee ->
        val latestAttendance = latestAttendanceByReferralId[attendee.referralId]
        val latestSessionNotesHistory = latestAttendance?.notesHistory
          ?.maxByOrNull { it.createdAt }

        SessionAttendancePerson(
          referralId = attendee.referralId,
          name = PersonName(
            forename = attendee.personForename,
            surname = attendee.personSurname,
            middleNames = attendee.personMiddleNames,
          ),
          crn = attendee.referral.crn,
          attendance = latestAttendance?.let(::getSessionAttendance),
          options = outcomeOptions,
          sessionNotes = latestSessionNotesHistory?.notes,
          sessionNotesCreatedByFullName = latestSessionNotesHistory?.createdByFullName,
          isLao = userAccessMap[attendee.referral.crn]?.isLimitedAccessOffender ?: false,
          isExcluded = userAccessMap[attendee.referral.crn]?.isExcluded ?: false,
        )
      },
    )
  }

  fun getSessionNotes(sessionId: UUID, referralId: UUID): SessionNotes {
    val session = sessionRepository.findById(sessionId).orElseThrow {
      NotFoundException("Session with id $sessionId not found.")
    }

    val referral = referralRepository.findById(referralId).orElseThrow {
      NotFoundException("Referral with id $referralId not found.")
    }

    val personName = PersonName(
      forename = referral.personForename,
      surname = referral.personSurname,
      middleNames = referral.personMiddleNames,
    )
    val popName = "${referral.personForename} ${referral.personSurname}"
    val pageTitle = sessionNameFormatter.format(session, SessionNameContext.SessionNotes(popName))
    val outcomeText =
      getAttendanceTextFromOutcome(
        session.attendances.filter { it.groupMembership.referralId == referralId }
          .maxByOrNull { it.createdAt }?.outcomeType,
      )
    return SessionNotes.from(session, referralId, personName, outcomeText, pageTitle)
  }

  private fun getOptionFromOutcome(outcome: SessionAttendanceNDeliusOutcomeEntity): Option = when (outcome.code) {
    ATTC -> Option("Yes - attended", null, outcome.code.name)

    AFTC -> Option(
      "Attended but failed to comply",
      "For example, they could not participate because of drug or alcohol use",
      outcome.code.name,
    )

    UAAB -> Option("No - did not attend", null, outcome.code.name)
  }

  private fun getSessionAttendanceFromAttendees(
    attendees: List<SessionAttendee>?,
    session: SessionEntity,
    createdByUsername: String,
  ): List<SessionAttendanceEntity> {
    val programmeGroupId = session.programmeGroup.id!!
    val recordedByFacilitator =
      session.sessionFacilitators.find { it.facilitatorType == FacilitatorType.REGULAR_FACILITATOR }?.facilitator
        ?: throw BusinessException("Regular facilitator not found for session: ${session.id}")
    val user = userService.getUserByUsernameOrNull(createdByUsername)

    return attendees?.map { attendee ->
      val referralId = attendee.referralId
      // Include soft-deleted memberships so we can submit previous session attendance
      val groupMembershipEntity =
        programmeGroupMembershipRepository.findByReferralAndGroupIdsIncludingDeleted(referralId, programmeGroupId)
          ?: throw NotFoundException(
            "Programme group membership not found with referralId: $referralId and programmeGroupId: $programmeGroupId",
          )

      val outcomeType = sessionAttendanceOutcomeTypeRepository.findByCode(attendee.outcomeCode)
        ?: throw NotFoundException("Session attendance outcome type not found with code: ${attendee.outcomeCode}")

      attendee.toEntity(session, groupMembershipEntity, recordedByFacilitator, outcomeType, user?.name)
    }?.toList() ?: listOf()
  }

  private fun formatPreviousSessionDateAndTime(session: SessionEntity): String {
    val date = session.startsAt.format(DateTimeFormatter.ofPattern("EEEE d MMMM yyyy", Locale.ENGLISH))
    val time = formatTimeOfSession(session.startsAt.toLocalTime(), session.endsAt.toLocalTime())

    return "$date, $time"
  }

  private fun getSessionAttendance(
    attendance: SessionAttendanceEntity,
  ): SessionPersonAttendance? = when (attendance.outcomeType.code) {
    ATTC -> SessionPersonAttendance("Attended", attendance.outcomeType.code.name)
    AFTC -> SessionPersonAttendance("Attended but failed to comply", attendance.outcomeType.code.name)
    UAAB -> SessionPersonAttendance("Did not attend", attendance.outcomeType.code.name)
  }

  private fun getAttendanceTextFromOutcome(attendanceOutcome: SessionAttendanceNDeliusOutcomeEntity?): String = when (attendanceOutcome?.code) {
    UAAB -> "Did not attend"
    null -> "To be confirmed"
    else -> attendanceOutcome.description!!
  }

  private fun handleUpdateAppointmentBadRequestResponseError(
    errorMessage: String,
    responseStatusValue: Int,
    updateAppointmentRequestList: List<UpdateAppointmentRequest>,
    programmeGroupId: UUID,
    exception: Throwable,
  ) {
    if (responseStatusValue == HttpStatus.BAD_REQUEST.value() &&
      errorMessage.contains(MISSING_APPOINTMENT_ERROR_MESSAGE)
    ) {
      handleUpdateAppointmentResponseMissingAppointmentError(
        errorMessage = errorMessage,
        updateAppointmentRequests = updateAppointmentRequestList,
        programmeGroupId = programmeGroupId,
      )
    } else {
      handleUpdateAppointmentResponseError(
        errorMessage = errorMessage,
        exception = exception,
      )
    }
  }

  private fun handleUpdateAppointmentResponseError(errorMessage: String, exception: Throwable) {
    log.warn("Failure to update appointments: $errorMessage")
    telemetryService.logToAppInsights(
      eventName = "${UPDATE_APPOINTMENT_N_DELIUS.eventName}.failure",
      integrationActionType = UPDATE_APPOINTMENT_N_DELIUS.name,
      outcome = "failure",
    )
    throw AppointmentUpdateException("Failure to update appointments", exception)
  }

  private fun handleUpdateAppointmentResponseSuccess(logMessage: String) {
    log.info(logMessage)
    telemetryService.logToAppInsights(
      eventName = "${UPDATE_APPOINTMENT_N_DELIUS.eventName}.success",
      integrationActionType = UPDATE_APPOINTMENT_N_DELIUS.name,
      outcome = "success",
    )
  }

  private fun transitionReferralStatus(
    session: SessionEntity,
    changedAttendees: List<SessionAttendee>,
    username: String,
  ) {
    if (session.sessionType != SessionType.ONE_TO_ONE || !session.moduleName.startsWith("Pre-group")) return

    changedAttendees.forEach { attendee ->
      val optionalReferralEntity = referralRepository.findById(attendee.referralId)
      if (!optionalReferralEntity.isPresent) return@forEach
      val referralEntity = optionalReferralEntity.get()

      if (attendee.outcomeCode == ATTC) {
        if (referralEntity.statusHistories.first().referralStatusDescription.referralStatusType != SCHEDULED) return@forEach
        val referralStatusDescriptionOnProgrammeEntity =
          referralStatusDescriptionRepository.findByReferralStatusType(ON_PROGRAMME)
        updateReferralStatus(
          referralEntity = referralEntity,
          username = username,
          additionalDetails = attendee.additionalDetails,
          referralStatusDescriptionEntity = referralStatusDescriptionOnProgrammeEntity!!,
        )
      } else {
        if (referralEntity.statusHistories.first().referralStatusDescription.referralStatusType == ON_PROGRAMME) {
          val attendeePastOneToOneSessions = sessionRepository.findByProgrammeGroupIdAndReferralIdAndSessionType(
            programmeGroupId = session.programmeGroup.id!!,
            referralId = attendee.referralId,
            sessionType = SessionType.ONE_TO_ONE,
          )

          val attendeePastAttendedOneToOneSessions = attendeePastOneToOneSessions.filter { sessionEntity ->
            sessionEntity.moduleName.startsWith("Pre-group") &&
              sessionEntity.attendances
                .filter { it.groupMembership.referralId == referralEntity.id }
                .latestByCreatedAt()
                ?.outcomeType?.code == ATTC
          }

          if (attendeePastAttendedOneToOneSessions.isEmpty()) {
            val referralStatusDescriptionScheduledEntity =
              referralStatusDescriptionRepository.findByReferralStatusType(SCHEDULED)

            updateReferralStatus(
              referralEntity = referralEntity,
              username = username,
              additionalDetails = attendee.additionalDetails,
              referralStatusDescriptionEntity = referralStatusDescriptionScheduledEntity!!,
            )
          }
        }
      }
    }
  }

  private fun updateReferralStatus(
    referralEntity: ReferralEntity,
    username: String,
    additionalDetails: String?,
    referralStatusDescriptionEntity: ReferralStatusDescriptionEntity,
  ) {
    log.info(
      "Auto-transitioning referral {} to {} after Pre-group attendance recorded",
      referralEntity.id,
      referralStatusDescriptionEntity.referralStatusType.name,
    )
    referralService.updateStatus(
      referral = referralEntity,
      referralStatusDescriptionId = referralStatusDescriptionEntity.id,
      createdBy = username,
      additionalDetails = additionalDetails,
      forceUpdate = true,
    )
  }

  private fun logCreateAttendance(
    changedAttendees: List<SessionAttendee>,
  ) {
    changedAttendees.firstOrNull()?.let { attendee ->
      val referral = referralRepository.findByIdOrNull(attendee.referralId)
      telemetryService.logToAppInsights(
        referralEntity = referral,
        eventName = "Session.create-attendance.success",
        activityType = RECORD_ATTENDANCE.name,
        toReferralStatusId = null,
        appliedBy = null,
      )
    }
  }

  private fun publishCompletionEvent(
    session: SessionEntity,
    changedAttendees: List<SessionAttendee>,
  ) {
    val isPostProgrammeReviewSession =
      session.moduleSessionTemplate.module.isPostProgrammeModule() && !session.isPlaceholder
    if (isPostProgrammeReviewSession) {
      changedAttendees.forEach { attendee ->
        try {
          referralStatusService.checkAndPublishCompletionEvent(attendee.referralId)
        } catch (e: Exception) {
          log.error("Failed to check and publish completion event for referral with id: ${attendee.referralId}", e)
        }
      }
    }
  }

  private fun handleUpdateAppointmentResponseMissingAppointmentError(
    errorMessage: String,
    updateAppointmentRequests: List<UpdateAppointmentRequest>,
    programmeGroupId: UUID,
  ) {
    log.warn("Failure to update appointments in NDelius, due to missing appointment IDs, error message: $errorMessage")
    val uuidRegex = Regex(UUID_REGEX_PATTERN)
    val missingNDeliusAppointmentIdSet: Set<String> = uuidRegex.findAll(errorMessage).map { it.value }.toSet()
    if (missingNDeliusAppointmentIdSet.isEmpty()) return

    val missingNDeliusAppointmentEntityList = mutableListOf<NDeliusAppointmentEntity>()
    val missingUpdateAppointmentRequestList =
      updateAppointmentRequests.filter { missingNDeliusAppointmentIdSet.contains(it.reference.toString()) }

    // In a fixed order, so that two requests needing the same rows lock them the same way round and can't deadlock
    missingNDeliusAppointmentIdSet.sorted().forEach { missingNDeliusAppointmentIdString ->
      val nDeliusAppointmentId = UUID.fromString(missingNDeliusAppointmentIdString)
      val nDeliusAppointmentList =
        nDeliusAppointmentRepository.findByNdeliusAppointmentId(nDeliusAppointmentId)
      missingNDeliusAppointmentEntityList.addAll(nDeliusAppointmentList)
    }

    val updateNonMissingAppointmentRequestList: List<UpdateAppointmentRequest> =
      updateAppointmentRequests.filter { updateAppointmentRequest ->
        !missingNDeliusAppointmentIdSet.contains(updateAppointmentRequest.reference.toString())
      }

    if (updateNonMissingAppointmentRequestList.isNotEmpty()) {
      when (
        val response =
          nDeliusIntegrationApiClient.updateAppointmentsInDelius(
            UpdateAppointmentsRequest(
              updateNonMissingAppointmentRequestList,
            ),
          )
      ) {
        is ClientResult.Failure ->
          handleUpdateAppointmentResponseError(
            errorMessage = response.getErrorMessage(),
            exception = response.toException(),
          )

        is ClientResult.Success ->
          handleUpdateAppointmentResponseSuccess(
            logMessage = "${updateAppointmentRequests.size} appointments created in Ndelius for group with id: $programmeGroupId",
          )
      }
    }

    // Recreating the missing contacts must be the last nDelius call. A failure after it would roll back their new
    // references, leaving contacts in nDelius that we no longer have references for.
    scheduleService.recreateMissingNDeliusAppointments(
      nDeliusAppointmentEntities = missingNDeliusAppointmentEntityList,
      updateAppointmentRequests = missingUpdateAppointmentRequestList,
    )
  }
}
