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
  fun `group details response is documented as an object with its actual fields`() {
    val docs = webTestClient.get()
      .uri("/v3/api-docs")
      .exchange()
      .expectStatus().isOk
      .expectBody(String::class.java)
      .returnResult().responseBody!!
      .let(objectMapper::readTree)

    val response = docs["paths"]["/bff/group/{groupId}/details"]["get"]["responses"]["200"]["content"]["application/json"]["schema"]
    assertThat(response["\$ref"].asText()).isEqualTo("#/components/schemas/GroupDetailsResponse")

    val schema = docs["components"]["schemas"]["GroupDetailsResponse"]
    assertThat(schema["type"].asText()).isEqualTo("object")
    assertThat(schema["required"].map { it.asText() }).containsExactlyInAnyOrder(
      "id", "code", "regionName", "pduName", "pduCode", "deliveryLocation", "deliveryLocationCode",
      "cohort", "sex", "daysAndTimes", "currentlyAllocatedNumber", "treatmentManager", "facilitators",
    )
    val properties = schema["properties"]
    assertThat(properties["startDate"]["type"].map { it.asText() }).containsExactlyInAnyOrder("string", "null")
    assertThat(properties["startDate"].has("format")).isFalse()
    assertThat(properties["coverFacilitators"]["type"].map { it.asText() }).containsExactlyInAnyOrder("array", "null")
    assertThat(properties["cohort"]["enum"].map { it.asText() })
      .containsExactlyInAnyOrder("General offence", "General offence LDC", "Sexual offence", "Sexual offence LDC")
    assertThat(properties["sex"]["enum"].map { it.asText() }).containsExactlyInAnyOrder("Male", "Female", "Mixed")

    val teamMember = docs["components"]["schemas"]["CreateGroupTeamMember"]
    val teamMemberProperties = teamMember["properties"]
    assertThat(teamMember["required"].map { it.asText() })
      .containsExactlyInAnyOrder("facilitatorForename", "facilitatorSurname", "facilitatorCode", "teamName", "teamCode", "teamMemberType")
    assertThat(teamMemberProperties["facilitatorMiddleNames"]["type"].map { it.asText() }).containsExactlyInAnyOrder("string", "null")

    try {
      val group = testGroupHelper.createGroup()
      val body = webTestClient.get()
        .uri("/bff/group/${group.id}/details")
        .headers(setAuthorisation())
        .exchange()
        .expectStatus().isOk
        .expectBody(String::class.java)
        .returnResult().responseBody!!
        .let(objectMapper::readTree)

      assertThat(body.isObject).isTrue()
      schema["required"].forEach { assertThat(body.hasNonNull(it.asText())).isTrue() }
      assertThat(properties["cohort"]["enum"].map { it.asText() }).contains(body["cohort"].asText())
      assertThat(properties["sex"]["enum"].map { it.asText() }).contains(body["sex"].asText())
      assertThat(body["coverFacilitators"].isArray).isTrue()
      teamMember["required"].forEach { assertThat(body["treatmentManager"].hasNonNull(it.asText())).isTrue() }
    } finally {
      testDataCleaner.cleanAllTables()
    }
  }
}
