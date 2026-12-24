package com.example.money.ui.util

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.example.money.R
import java.util.Locale

/**
 * Maps stored category keys (`other`, `OTHER`, `food`, `Debt`, …) to UI labels.
 * Custom user-entered names stay unchanged.
 */
object CategoryLocalization {

    fun canonicalKey(raw: String?): String =
        raw.orEmpty().trim().lowercase(Locale.ROOT)

    @StringRes
    fun labelRes(raw: String?): Int? = when (canonicalKey(raw)) {
        "", "other" -> R.string.category_other
        "food" -> R.string.category_food
        "rent" -> R.string.category_rent
        "debt", "долг" -> R.string.category_debt
        "unexpected_income" -> R.string.luck_cat_income
        "savings" -> R.string.luck_cat_savings
        "luck" -> R.string.luck_cat_luck
        "gift" -> R.string.luck_cat_gift
        "credit_card" -> R.string.loan_category_credit_card
        "consumer" -> R.string.loan_category_consumer
        "auto" -> R.string.loan_category_auto
        "mortgage" -> R.string.loan_category_mortgage
        "education" -> R.string.loan_category_education
        else -> null
    }

    fun display(context: Context, raw: String?): String {
        val res = labelRes(raw)
        if (res != null) return context.getString(res)
        val trimmed = raw.orEmpty().trim()
        return trimmed.ifBlank { context.getString(R.string.category_other) }
    }

    fun isKnownKey(raw: String?): Boolean = labelRes(raw) != null
}

@Composable
fun localizedCategoryLabel(raw: String?): String {
    val res = CategoryLocalization.labelRes(raw)
    if (res != null) return stringResource(res)
    val trimmed = raw.orEmpty().trim()
    return trimmed.ifBlank { stringResource(R.string.category_other) }
}
