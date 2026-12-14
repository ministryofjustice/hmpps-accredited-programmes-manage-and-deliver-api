package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverters
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.config.ObjectMapperConfig

class CreateGroupTeamMemberTest {
  @Test
  fun `team member can be resolved as part of the group details schema`() {
    val resolved =
      ModelConverters.getInstance(true).resolveAsResolvedSchema(AnnotatedType(GroupDetailsResponse::class.java))

    assertThat(resolved.referencedSchemas).containsKeys("GroupDetailsResponse", "CreateGroupTeamMember", "PersonName")
    val teamMember = resolved.referencedSchemas["CreateGroupTeamMember"]!!
    assertThat(teamMember.required).containsExactlyInAnyOrder(
      "facilitator",
      "facilitatorCode",
      "teamName",
      "teamCode",
      "teamMemberType",
    )
  }

  @Test
  fun `team member serialises facilitator property`() {
    val mapper = ObjectMapperConfig().objectMapper()
    val member = mapper.readValue(
      """{"facilitator":{"forename":"A","surname":"Manager"},"facilitatorCode":"A","teamName":"Team","teamCode":"T","teamMemberType":"TREATMENT_MANAGER"}""",
      CreateGroupTeamMember::class.java,
    )
    val json = mapper.valueToTree<com.fasterxml.jackson.databind.JsonNode>(member)

    assertThat(json["facilitator"]["forename"].asText()).isEqualTo("A")
    assertThat(json["facilitator"]["surname"].asText()).isEqualTo("Manager")
    assertThat(json["facilitator"]["middleNames"].isNull).isTrue()
    assertThat(json["facilitatorCode"].asText()).isEqualTo("A")
    assertThat(json["teamName"].asText()).isEqualTo("Team")
    assertThat(json["teamCode"].asText()).isEqualTo("T")
    assertThat(json["teamMemberType"].asText()).isEqualTo("TREATMENT_MANAGER")
  }
}
