package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration

import io.swagger.v3.core.converter.ModelConverters
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.Referral
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupItem
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupScheduleOverview
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupScheduleOverviewSession
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.GroupSessionResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup.ScheduleIndividualSessionDetailsResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.sessionNotes.SessionNotes

class DateSchemaResolutionTest {
  @Test
  fun `formatted date fields resolve as strings without an ISO format`() {
    val fields = mapOf(
      GroupItem::class.java to listOf("sentenceEndDate", "licenceExpiryDate"),
      GroupScheduleOverview::class.java to listOf("preGroupOneToOneStartDate", "gettingStartedModuleStartDate", "endDate"),
      GroupScheduleOverviewSession::class.java to listOf("date"),
      GroupSessionResponse::class.java to listOf("date", "unformattedEndDate"),
      ScheduleIndividualSessionDetailsResponse::class.java to listOf("suggestedDate"),
      Referral::class.java to listOf("createdAt"),
      SessionNotes::class.java to listOf("lastUpdatedDate", "sessionDate"),
    )
    fields.forEach { (model, names) ->
      val properties = ModelConverters.getInstance().readAll(model).getValue(model.simpleName).properties
      names.forEach { name ->
        val schema = properties.getValue(name)
        assertThat(schema.type).describedAs("${model.simpleName}.$name type").isEqualTo("string")
        assertThat(schema.format).describedAs("${model.simpleName}.$name format").isNull()
        assertThat(schema.example).describedAs("${model.simpleName}.$name example").isNotNull()
      }
    }
  }
}
