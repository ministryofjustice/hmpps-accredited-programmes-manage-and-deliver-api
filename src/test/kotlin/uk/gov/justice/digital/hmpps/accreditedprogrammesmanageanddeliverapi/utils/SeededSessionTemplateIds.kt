package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.utils

import java.util.UUID

/**
 * Building Choices module session templates seeded by Flyway.
 */
object SeededSessionTemplateIds {
  val PRE_GROUP: UUID = UUID.fromString("1bcaf371-e624-4034-a13b-5ae2e9921bd4")
  val BRINGING_IT_ALL_TOGETHER_ONE: UUID = UUID.fromString("d697eb19-5b8d-4455-c4e5-30172a3b4c5d")
  val BRINGING_IT_ALL_TOGETHER_THREE: UUID = UUID.fromString("f8b90d3b-7daf-4677-e607-50172a3b4c5d")
  val POST_PROGRAMME_REVIEW: UUID = UUID.fromString("fb60da35-7de1-4d25-a03d-6ff2c9baec3f")
}
