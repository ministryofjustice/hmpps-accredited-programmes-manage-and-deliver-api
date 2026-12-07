package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.PersonalDetailsFactory

class PersonalDetailsTest {

  @Test
  fun `name returns joined names when forename and surname are present`() {
    // Given
    val personalDetails = PersonalDetailsFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withPersonMiddleNames("William")
      .produce()

    // When
    val result = personalDetails.personName

    // Then
    assertThat(result.surname).isEqualTo("Smith")
    assertThat(result.middleNames).isEqualTo("William")
    assertThat(result.forename).isEqualTo("John")
  }

  @Test
  fun `name returns joined names without middle name when middle name is null`() {
    // Given
    val personalDetails = PersonalDetailsFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withPersonMiddleNames(null)
      .produce()

    // When
    val result = personalDetails.personName

    // Then
    assertThat(result.surname).isEqualTo("Smith")
    assertThat(result.middleNames).isNull()
    assertThat(result.forename).isEqualTo("John")
  }

  @Test
  fun `name returns joined names without middle name when middle name is blank`() {
    // Given
    val personalDetails = PersonalDetailsFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withPersonMiddleNames(" ")
      .produce()

    // When
    val result = personalDetails.personName
    assertThat(result.surname).isEqualTo("Smith")
    assertThat(result.middleNames).isEqualTo(" ")
    assertThat(result.forename).isEqualTo("John")
  }
}
