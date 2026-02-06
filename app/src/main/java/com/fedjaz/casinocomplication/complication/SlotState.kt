package com.fedjaz.casinocomplication.complication

import android.content.Context
import android.content.SharedPreferences

class SlotState(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    var reel1: SlotSymbol
        get() = SlotSymbol.fromOrdinal(prefs.getInt(KEY_REEL1, SlotSymbol.SEVEN.ordinal))
        set(value) = prefs.edit().putInt(KEY_REEL1, value.ordinal).apply()

    var reel2: SlotSymbol
        get() = SlotSymbol.fromOrdinal(prefs.getInt(KEY_REEL2, SlotSymbol.HORSESHOE.ordinal))
        set(value) = prefs.edit().putInt(KEY_REEL2, value.ordinal).apply()

    var reel3: SlotSymbol
        get() = SlotSymbol.fromOrdinal(prefs.getInt(KEY_REEL3, SlotSymbol.LEMON.ordinal))
        set(value) = prefs.edit().putInt(KEY_REEL3, value.ordinal).apply()

    /**
     * In-memory spinning guard. NOT persisted to SharedPreferences so it
     * automatically resets when the process dies (restart, reinstall, OOM kill).
     * This prevents the flag from getting stuck permanently.
     */
    var isSpinning: Boolean
        get() = spinning
        set(value) { spinning = value }

    fun reels(): List<SlotSymbol> = listOf(reel1, reel2, reel3)

    fun saveReels(r1: SlotSymbol, r2: SlotSymbol, r3: SlotSymbol) {
        prefs.edit()
            .putInt(KEY_REEL1, r1.ordinal)
            .putInt(KEY_REEL2, r2.ordinal)
            .putInt(KEY_REEL3, r3.ordinal)
            .apply()
    }

    companion object {
        private const val PREFS_NAME = "slot_state"
        private const val KEY_REEL1 = "reel1"
        private const val KEY_REEL2 = "reel2"
        private const val KEY_REEL3 = "reel3"
        /** Process-local spinning flag shared by all spin mechanisms. */
        @Volatile
        var spinning = false

        /** When true, complications render blank so the overlay can replace them. */
        @Volatile
        var blank = false
    }
}
