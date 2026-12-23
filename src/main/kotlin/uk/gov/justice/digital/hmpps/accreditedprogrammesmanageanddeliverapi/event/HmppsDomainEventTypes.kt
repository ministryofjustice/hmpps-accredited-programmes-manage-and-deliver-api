package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.event

enum class HmppsDomainEventTypes(val value: String) {
  ACP_COMMUNITY_PROGRAMME_COMPLETE("accredited-programmes-community.programme.complete"),
  ACP_COMMUNITY_PROGRAMME_STARTED("accredited-programmes-community.programme.started"),
  ACP_COMMUNITY_REFERRAL_STATUS_UPDATED("accredited-programmes-community.referral.status-updated"),
  INTERVENTIONS_COMMUNITY_REFERRAL_CREATED("interventions.community-referral.created"),
  INTERVENTIONS_COMMUNITY_REFERRAL_IMPORTED("interventions.community-referral.imported"),
  PROBATION_CASE_MERGE_COMPLETED("probation-case.merge.completed"),
  PROBATION_CASE_UNMERGE_COMPLETED("probation-case.unmerge.completed"),
  PROBATION_CASE_SENTENCE_DELETED("probation-case.sentence.deleted"),
  PROBATION_CASE_REQUIREMENT_CREATED("probation-case.requirement.created"),
  PROBATION_CASE_LICENCE_CONDITION_CREATED("probation-case.licence-condition.created"),
  ACP_M_AND_D_REFERRAL_DETAILS_UPDATED("accredited-programmes-manage-and-deliver.referral.details-updated"),
}
