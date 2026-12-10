package io.github.samuellct.odalo.domain.model

/** Non-fuel expense categories. Stored by name: adding a value needs no schema migration. */
enum class ExpenseCategory {
    INSURANCE,
    GARAGE_SERVICE,
    DIY_REPAIR,
    PARTS_AND_ACCESSORIES,
    CLEANING,
    ACCIDENT_CLAIM,
    TOLL,
    PARKING,
    ROADWORTHINESS_TEST,
    OTHER,
}
