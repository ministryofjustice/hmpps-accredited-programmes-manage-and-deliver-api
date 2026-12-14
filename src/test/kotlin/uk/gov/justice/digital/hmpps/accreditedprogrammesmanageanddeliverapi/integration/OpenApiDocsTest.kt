package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.integration

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import org.springframework.http.MediaType

class OpenApiDocsTest : IntegrationTestBase() {

  @Test
  fun `open api docs are available`() {
    webTestClient.get()
      .uri("/swagger-ui/index.html?configUrl=/v3/api-docs")
      .accept(MediaType.APPLICATION_JSON)
      .exchange()
      .expectStatus().isOk
  }

  @Test
  fun `open api docs redirect to correct page`() {
    webTestClient.get()
      .uri("/swagger-ui.html")
      .accept(MediaType.APPLICATION_JSON)
      .exchange()
      .expectStatus().is3xxRedirection
      .expectHeader().value("Location") { it.contains("/swagger-ui/index.html?configUrl=/v3/api-docs/swagger-config") }
  }

  @Test
  fun `formatted response dates are documented as strings without an ISO format`() {
    val body = webTestClient.get()
      .uri("/v3/api-docs")
      .accept(MediaType.APPLICATION_JSON)
      .exchange()
      .expectStatus().isOk
      .expectBody()
      .returnResult().responseBody!!
    val schemas = objectMapper.readTree(body).path("components").path("schemas")
    val examples = mapOf(
      "GroupItem" to mapOf("sentenceEndDate" to "1 January 2030", "licenceExpiryDate" to "1 January 2030"),
      "GroupScheduleOverview" to mapOf(
        "preGroupOneToOneStartDate" to "Monday 22 June 2026",
        "gettingStartedModuleStartDate" to "Monday 22 June 2026",
        "endDate" to "Tuesday 22 September 2026",
      ),
      "GroupScheduleOverviewSession" to mapOf("date" to "Monday 22 June 2026"),
      "GroupSessionResponse" to mapOf("date" to "Thursday 12 January 2023", "unformattedEndDate" to "2023-01-12 13:30:00"),
      "ScheduleIndividualSessionDetailsResponse" to mapOf("suggestedDate" to "22/06/2026"),
      "Referral" to mapOf("createdAt" to "2025-07-09T10:15:30"),
      "SessionNotes" to mapOf("lastUpdatedDate" to "19 March 2026", "sessionDate" to "21 July 2025"),
    )
    val requiredTypes = setOf(
      "GroupScheduleOverviewSession.date",
      "GroupSessionResponse.date",
      "GroupSessionResponse.unformattedEndDate",
      "Referral.createdAt",
    )

    examples.forEach { (model, fields) ->
      fields.forEach { (field, example) ->
        val schema = schemas.path(model).path("properties").path(field)
        val type = schema.path("type")
        val types = if (type.isArray) type.map { it.asText() } else listOf(type.asText())
        val expectedTypes = if ("$model.$field" in requiredTypes) listOf("string") else listOf("string", "null")
        assertThat(types).describedAs("$model.$field type").containsExactlyInAnyOrderElementsOf(expectedTypes)
        assertThat(schema.has("format")).describedAs("$model.$field format").isFalse()
        assertThat(schema.path("example").asText()).describedAs("$model.$field example").isEqualTo(example)
      }
    }
  }
}
