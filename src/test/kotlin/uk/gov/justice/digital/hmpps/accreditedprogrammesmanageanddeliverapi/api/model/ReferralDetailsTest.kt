package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model

import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.Test
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralDetailsFactory

class ReferralDetailsTest {

  @Test
  fun `personName returns joined names when forename and surname are present`() {
    // Given
    val referralDetails = ReferralDetailsFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withPersonMiddleNames("William")
      .produce()

    // When
    val result = referralDetails.personName

    // Then
    assertThat(result.surname).isEqualTo("Smith")
    assertThat(result.forename).isEqualTo("John")
    assertThat(result.middleNames).isEqualTo("William")
  }

  @Test
  fun `personName returns joined names without middle name when middle name is null`() {
    // Given
    val referralDetails = ReferralDetailsFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withPersonMiddleNames(null)
      .produce()

    // When
    val result = referralDetails.personName

    // Then
    assertThat(result.surname).isEqualTo("Smith")
    assertThat(result.forename).isEqualTo("John")
    assertThat(result.middleNames).isNull()
  }

  @Test
  fun `personName returns joined names without middle name when middle name is blank`() {
    // Given
    val referralDetails = ReferralDetailsFactory()
      .withPersonForename("John")
      .withPersonSurname("Smith")
      .withPersonMiddleNames(" ")
      .produce()

    // When
    val result = referralDetails.personName

    // Then
    assertThat(result.surname).isEqualTo("Smith")
    assertThat(result.forename).isEqualTo("John")
    assertThat(result.middleNames).isEqualTo(" ")
  }
}
