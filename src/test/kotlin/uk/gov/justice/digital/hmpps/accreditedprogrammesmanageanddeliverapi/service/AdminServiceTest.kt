package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.service

import io.mockk.mockk
import org.junit.jupiter.api.BeforeEach
import org.springframework.transaction.support.TransactionTemplate
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.client.nDeliusIntegrationApi.NDeliusIntegrationApiClient
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.MessageHistoryRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.NDeliusAppointmentRepository
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.ReferralRepository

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
}
