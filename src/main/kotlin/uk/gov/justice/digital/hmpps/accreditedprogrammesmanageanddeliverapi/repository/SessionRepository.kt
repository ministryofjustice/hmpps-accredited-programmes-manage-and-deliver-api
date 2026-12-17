package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository

import org.springframework.data.jpa.repository.EntityGraph
import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.data.jpa.repository.Query
import org.springframework.stereotype.Repository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.SessionEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.type.SessionType
import java.util.UUID

@Repository
interface SessionRepository : JpaRepository<SessionEntity, UUID> {

  fun findByModuleSessionTemplateIdAndProgrammeGroupId(
    moduleSessionTemplateId: UUID,
    programmeGroupId: UUID,
  ): List<SessionEntity>

  fun findByProgrammeGroupId(programmeGroupId: UUID): List<SessionEntity>

  @Query(
    "SELECT DISTINCT s FROM SessionEntity s " +
      "JOIN s.attendees a " +
      "WHERE s.programmeGroup.id = :programmeGroupId " +
      "AND a.referral.id = :referralId " +
      "AND s.moduleSessionTemplate.sessionType = :sessionType",
  )
  fun findByProgrammeGroupIdAndReferralIdAndSessionType(
    programmeGroupId: UUID,
    referralId: UUID,
    sessionType: SessionType,
  ): List<SessionEntity>

  @EntityGraph(attributePaths = ["attendees", "attendees.referral"])
  fun findAllByProgrammeGroupIdIn(programmeGroupIds: Collection<UUID>): List<SessionEntity>

  @Query(
    "SELECT DISTINCT s FROM SessionEntity s " +
      "WHERE s.moduleSessionTemplate.id = :moduleSessionTemplateId " +
      "AND s.programmeGroup.id = :programmeGroupId " +
      "AND s.isCatchup = false",
  )
  fun findByModuleSessionTemplateIdAndProgrammeGroupIdWhenNotCatchUp(
    moduleSessionTemplateId: UUID,
    programmeGroupId: UUID,
  ): List<SessionEntity>
}
