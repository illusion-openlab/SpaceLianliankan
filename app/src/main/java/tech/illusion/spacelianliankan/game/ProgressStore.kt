package tech.illusion.spacelianliankan.game

import android.content.Context

/** Local-only persistence for the single "historical best score" stat (design-contract.md: no cloud,
 * no account — just one number in SharedPreferences, not a level/time pair). */
class ProgressStore(context: Context) {

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    /** Null means no run has ever finished — distinct from a first run scoring 0, which is why this
     * isn't just `getInt(..., 0)`. That distinction is what hides the start-page best-score line. */
    fun bestScore(): Int? = if (prefs.contains(KEY_BEST_SCORE)) prefs.getInt(KEY_BEST_SCORE, 0) else null

    /** Call once per finished run — success (all-clear) or failure both count, per product spec ch.7.
     * Does not fire mid-run at ordinary level-clear transitions. Returns true if this run set a new record. */
    fun submitScore(score: Int): Boolean {
        val current = bestScore()
        if (current != null && score <= current) return false
        prefs.edit().putInt(KEY_BEST_SCORE, score).apply()
        return true
    }

    private companion object {
        const val PREFS_NAME = "space_lianliankan_progress"
        const val KEY_BEST_SCORE = "best_score"
    }
}
