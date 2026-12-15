package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository

import org.springframework.data.jpa.repository.JpaRepository
import org.springframework.stereotype.Repository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.FacilitatorEntity
import java.util.UUID

@Repository
interface FacilitatorRepository : JpaRepository<FacilitatorEntity, UUID> {
  fun findByNdeliusPersonCode(ndeliusPersonCode: String): FacilitatorEntity?
}
