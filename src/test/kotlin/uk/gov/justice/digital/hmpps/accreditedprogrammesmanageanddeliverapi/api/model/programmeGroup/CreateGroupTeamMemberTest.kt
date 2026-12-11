package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.programmeGroup

import io.swagger.v3.core.converter.AnnotatedType
import io.swagger.v3.core.converter.ModelConverters
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.config.ObjectMapperConfig

class CreateGroupTeamMemberTest {
  @Test
  fun `team member can be resolved as part of the group details schema`() {
    val resolved = ModelConverters.getInstance(true).resolveAsResolvedSchema(AnnotatedType(GroupDetailsResponse::class.java))

    assertThat(resolved.referencedSchemas).containsKeys("GroupDetailsResponse", "CreateGroupTeamMember")
    val teamMember = resolved.referencedSchemas["CreateGroupTeamMember"]!!
    assertThat(teamMember.required).contains("facilitatorForename", "facilitatorSurname")
      .doesNotContain("facilitator", "_facilitator", "facilitatorMiddleNames")
  }

  @Test
  fun `team member serialises separate name properties`() {
    val mapper = ObjectMapperConfig().objectMapper()
    val member = mapper.readValue(
      """{"facilitatorForename":"A","facilitatorSurname":"Manager","facilitatorCode":"A","teamName":"Team","teamCode":"T","teamMemberType":"TREATMENT_MANAGER"}""",
      CreateGroupTeamMember::class.java,
    )
    val json = mapper.valueToTree<com.fasterxml.jackson.databind.JsonNode>(member)

    assertThat(json["facilitatorForename"].asText()).isEqualTo("A")
    assertThat(json["facilitatorSurname"].asText()).isEqualTo("Manager")
    assertThat(json["facilitatorMiddleNames"].isNull).isTrue()
    assertThat(json.has("facilitator")).isFalse()
    assertThat(json.has("_facilitator")).isFalse()
  }
}
