package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model

/**
 * Flags in our accredited-programmes-community namespace in https://github.com/ministryofjustice/hmpps-feature-flags
 */
enum class FeatureFlag(val key: String) {
  CREATE_REFERRALS_FROM_PROBATION_CASE_EVENTS("create-referrals-from-probation-case-events"),
}
