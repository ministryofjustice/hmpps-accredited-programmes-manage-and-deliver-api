package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.subjectAccessRequest

import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.PersonName
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.FacilitatorEntity

data class SubjectAccessRequestFacilitator(
  val personName: PersonName,
)

fun FacilitatorEntity.toApi() = SubjectAccessRequestFacilitator(
  personName = PersonName(forename = personForename, middleNames = personMiddleNames, surname = personSurname),
)
