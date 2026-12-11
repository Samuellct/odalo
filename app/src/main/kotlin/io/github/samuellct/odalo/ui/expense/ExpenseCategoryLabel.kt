package io.github.samuellct.odalo.ui.expense

import androidx.annotation.StringRes
import io.github.samuellct.odalo.R
import io.github.samuellct.odalo.domain.model.ExpenseCategory

@StringRes
fun ExpenseCategory.label(): Int = when (this) {
    ExpenseCategory.INSURANCE -> R.string.category_insurance
    ExpenseCategory.GARAGE_SERVICE -> R.string.category_garage_service
    ExpenseCategory.DIY_REPAIR -> R.string.category_diy_repair
    ExpenseCategory.PARTS_AND_ACCESSORIES -> R.string.category_parts
    ExpenseCategory.CLEANING -> R.string.category_cleaning
    ExpenseCategory.ACCIDENT_CLAIM -> R.string.category_accident
    ExpenseCategory.TOLL -> R.string.category_toll
    ExpenseCategory.PARKING -> R.string.category_parking
    ExpenseCategory.ROADWORTHINESS_TEST -> R.string.category_roadworthiness
    ExpenseCategory.OTHER -> R.string.category_other
}
