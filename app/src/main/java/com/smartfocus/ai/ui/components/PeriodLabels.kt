package com.smartfocus.ai.ui.components

import androidx.annotation.StringRes
import com.smartfocus.ai.R
import com.smartfocus.ai.data.report.Period

@get:StringRes
val Period.label: Int
    get() = when (this) {
        Period.Today -> R.string.today
        Period.Yesterday -> R.string.period_yesterday
        Period.Week -> R.string.period_week
        Period.Month -> R.string.period_month
    }

/** The period as the end of a sentence, for example "in the last 7 days". */
@get:StringRes
val Period.inSentence: Int
    get() = when (this) {
        Period.Today -> R.string.period_in_today
        Period.Yesterday -> R.string.period_in_yesterday
        Period.Week -> R.string.period_in_week
        Period.Month -> R.string.period_in_month
    }
