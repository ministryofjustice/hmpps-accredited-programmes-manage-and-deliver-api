package uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.repository.specification

import jakarta.persistence.criteria.CriteriaBuilder
import jakarta.persistence.criteria.CriteriaQuery
import jakarta.persistence.criteria.Nulls
import jakarta.persistence.criteria.Predicate
import jakarta.persistence.criteria.Root
import org.springframework.data.domain.Sort
import org.springframework.data.jpa.domain.Specification
import org.springframework.data.jpa.repository.query.QueryUtils
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralCaseListItemViewEntity
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.entity.ReferralEntitySourcedFrom
import uk.gov.justice.digital.hmpps.accreditedprogrammesmanageanddeliverapi.model.ReferralCaseListCriteria
import java.time.LocalDate
import java.util.UUID

fun getReferralCaseListItemSpecification(
  possibleStatuses: List<String>,
  criteria: ReferralCaseListCriteria,
): Specification<ReferralCaseListItemViewEntity> = Specification { root: Root<ReferralCaseListItemViewEntity>, _: CriteriaQuery<*>?, criteriaBuilder: CriteriaBuilder ->
  val predicates: MutableList<Predicate> = mutableListOf()
  val caseReferenceNumberOrPersonName = criteria.caseReferenceNumberOrPersonName
  val offenceCohortAndLdcPairs = criteria.offenceCohortAndLdcPairs

  possibleStatuses.let {
    predicates.add(
      root.get<String>("status").`in`(possibleStatuses),
    )
  }

  caseReferenceNumberOrPersonName?.let {
    val searchPattern = "%$caseReferenceNumberOrPersonName%".lowercase()
    predicates.add(
      criteriaBuilder.or(
        criteriaBuilder.like(
          criteriaBuilder.lower(
            criteriaBuilder.concat(
              criteriaBuilder.concat(
                criteriaBuilder.concat(
                  criteriaBuilder.concat(root.get("personForename"), " "),
                  root.get("personMiddleNames"),
                ),
                " ",
              ),
              root.get("personSurname"),
            ),
          ),
          searchPattern,
        ),
        criteriaBuilder.like(
          criteriaBuilder.lower(
            criteriaBuilder.concat(
              criteriaBuilder.concat(root.get("personForename"), " "),
              root.get("personSurname"),
            ),
          ),
          searchPattern,
        ),
        criteriaBuilder.like(
          criteriaBuilder.lower(root.get("crn")),
          searchPattern,
        ),
      ),
    )
  }

  if (offenceCohortAndLdcPairs.isNotEmpty()) {
    val cohortPredicates = offenceCohortAndLdcPairs.map { (cohort, hasLdc) ->
      criteriaBuilder.and(
        criteriaBuilder.equal(root.get<String>("cohort"), cohort.name),
        criteriaBuilder.equal(root.get<Boolean>("hasLdc"), hasLdc),
      )
    }
    predicates.add(criteriaBuilder.or(*cohortPredicates.toTypedArray()))
  }

  criteria.statuses?.takeIf { it.isNotEmpty() }?.let {
    predicates.add(
      root.get<String>("status").`in`(it),
    )
  }

  criteria.sexes?.takeIf { it.isNotEmpty() }?.let {
    predicates.add(
      root.get<String>("sex").`in`(it),
    )
  }

  criteria.probationDeliveryUnits?.takeIf { it.isNotEmpty() }?.let {
    predicates.add(
      root.get<String>("pduName").`in`(it),
    )
  }

  criteria.reportingTeams?.takeIf { it.isNotEmpty() }?.let {
    predicates.add(
      root.get<String>("reportingTeam").`in`(it),
    )
  }

  criteriaBuilder.and(*predicates.toTypedArray())
}

fun excludeCrns(
  baseSpec: Specification<ReferralCaseListItemViewEntity>,
  crnsToLeaveOut: Collection<String>,
): Specification<ReferralCaseListItemViewEntity> = Specification { root, query, builder ->
  val basePredicate = baseSpec.toPredicate(root, query, builder)
  if (crnsToLeaveOut.isEmpty()) {
    basePredicate
  } else {
    builder.and(basePredicate, builder.not(root.get<String>("crn").`in`(crnsToLeaveOut)))
  }
}

fun withRegionNames(
  baseSpec: Specification<ReferralCaseListItemViewEntity>,
  regionNames: Collection<String>,
): Specification<ReferralCaseListItemViewEntity> = Specification { root, query, builder ->
  val basePredicate = baseSpec.toPredicate(root, query, builder)
  val regionPredicate = root.get<String>("regionName").`in`(regionNames)
  builder.and(basePredicate, regionPredicate)
}

fun withCaseListOrder(
  baseSpec: Specification<ReferralCaseListItemViewEntity>,
  restrictedCrns: Collection<String>,
  sort: Sort,
): Specification<ReferralCaseListItemViewEntity> = Specification { root, query, builder ->
  val crn = root.get<String>("crn")
  val restrictedOrders = if (restrictedCrns.isEmpty()) {
    emptyList()
  } else {
    listOf(
      builder.asc(builder.selectCase<Int>().`when`(crn.`in`(restrictedCrns), 1).otherwise(0)),
      builder.asc(builder.selectCase<String>().`when`(crn.`in`(restrictedCrns), crn).otherwise(builder.nullLiteral(String::class.java))),
    )
  }

  val requestedOrders = sort.toList().flatMap { order ->
    if (order.property == "sentenceEndDate") {
      val sentenceEndDate = root.get<LocalDate>("sentenceEndDate")
      val shownEndDate = builder.selectCase<LocalDate>()
        .`when`(
          builder.equal(root.get<ReferralEntitySourcedFrom>("sentenceEndDateSource"), ReferralEntitySourcedFrom.LICENCE_CONDITION),
          builder.coalesce(root.get("licenceExpiryDate"), sentenceEndDate),
        )
        .otherwise(sentenceEndDate)
      listOf(if (order.isAscending) builder.asc(shownEndDate, Nulls.FIRST) else builder.desc(shownEndDate, Nulls.LAST))
    } else {
      QueryUtils.toOrders(Sort.by(order), root, builder)
    }
  }

  query.orderBy(
    buildList {
      addAll(restrictedOrders)
      addAll(requestedOrders)
      add(builder.asc(root.get<UUID>("referralId")))
    },
  )
  baseSpec.toPredicate(root, query, builder)
}
