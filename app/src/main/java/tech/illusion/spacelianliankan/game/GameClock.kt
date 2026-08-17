package tech.illusion.spacelianliankan.game

/** Pure Kotlin per-level countdown. Advancing is external (a Compose side runs [tick] once a second) —
 * this class only holds state and formats it, so it needs no coroutines or SDK to unit test. */
class GameClock(private val totalSeconds: Int) {

    var remainingSeconds: Int = totalSeconds
        private set

    val isExpired: Boolean get() = remainingSeconds <= 0

    /** design-contract.md state list: HUD countdown text turns `error` color at <=10s remaining. */
    val isLowTime: Boolean get() = remainingSeconds in 0..10

    fun tick() {
        if (remainingSeconds > 0) remainingSeconds--
    }

    fun reset() {
        remainingSeconds = totalSeconds
    }

    fun formatted(): String {
        val m = remainingSeconds / 60
        val s = remainingSeconds % 60
        return "%02d:%02d".format(m, s)
    }
}
