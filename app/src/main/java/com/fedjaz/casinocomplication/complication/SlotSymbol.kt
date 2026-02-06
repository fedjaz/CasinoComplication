package com.fedjaz.casinocomplication.complication

import androidx.annotation.DrawableRes
import com.fedjaz.casinocomplication.R

enum class SlotSymbol(val display: String, @DrawableRes val iconRes: Int) {
    SEVEN("7", R.drawable.ic_seven),
    HORSESHOE("Horseshoe", R.drawable.ic_horseshoe),
    LEMON("Lemon", R.drawable.ic_lemon),
    CHERRY("Cherry", R.drawable.ic_cherry);

    companion object {
        fun random(): SlotSymbol = entries.random()

        fun fromOrdinal(ordinal: Int): SlotSymbol =
            entries.getOrElse(ordinal) { SEVEN }
    }
}
