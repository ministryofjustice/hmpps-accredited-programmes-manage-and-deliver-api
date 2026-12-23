package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import io.mockk.Runs
import io.mockk.every
import io.mockk.just
import io.mockk.mockk
import io.mockk.verify
import org.assertj.core.api.Assertions.assertThat
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.transaction.support.TransactionTemplate
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.api.model.StatusUpdateResponse
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.CreateReferralStatusHistoryFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.factory.ReferralEntityFactory
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository
import java.util.UUID

class AdminServiceTest {
  private val referralRepository: ReferralRepository = mockk()
  private val referralService: ReferralService = mockk()
  private val sentenceService: SentenceService = mockk()
  private val nDeliusIntegrationApiClient: NDeliusIntegrationApiClient = mockk()
  private val pniService: PniService = mockk()
  private val nDeliusAppointmentRepository: NDeliusAppointmentRepository = mockk()
  private val transactionTemplate: TransactionTemplate = mockk()
  private val messageHistoryRepository: MessageHistoryRepository = mockk()
  private val telemetryService: TelemetryService = mockk()

  private lateinit var adminService: AdminService

  @BeforeEach
  fun beforeEach() {
    adminService = AdminService(
      referralRepository = referralRepository,
      referralService = referralService,
      sentenceService = sentenceService,
      nDeliusIntegrationApiClient = nDeliusIntegrationApiClient,
      pniService = pniService,
      nDeliusAppointmentRepository = nDeliusAppointmentRepository,
      transactionTemplate = transactionTemplate,
      messageHistoryRepository = messageHistoryRepository,
      telemetryService = telemetryService,
    )
  }

  @Test
  fun `forceUpdateStatus records the status change as SYSTEM and the support user in telemetry`() {
    // Given
    val referral = ReferralEntityFactory().withId(UUID.randomUUID()).produce()
    val request = CreateReferralStatusHistoryFactory().produce()
    val statusUpdateResponse = mockk<StatusUpdateResponse>()
    every { referralService.getReferralById(referral.id!!) } returns referral
    every { referralService.updateStatus(any(), any(), any(), any(), any()) } returns statusUpdateResponse
    every { telemetryService.logToAppInsights(any(), any(), any(), any(), any()) } just Runs

    // When
    val result = adminService.forceUpdateStatus(referral.id!!, request, "SUPPORT_USER")

    // Then
    assertThat(result).isEqualTo(statusUpdateResponse)
    verify {
      referralService.updateStatus(
        referral,
        request.referralStatusDescriptionId,
        request.additionalDetails,
        "SYSTEM",
        forceUpdate = true,
      )
    }
    verify {
      telemetryService.logToAppInsights(
        referral,
        "Referral.admin-update-status.success",
        "UPDATE_REFERRAL_STATUS",
        request.referralStatusDescriptionId,
        "SUPPORT_USER",
      )
    }
  }
}
