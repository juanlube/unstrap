package org.openstrap.app.data.settings

/** Target for full history sync while a strap session is connected; Android may defer a sleeping process. */
@Suppress("MagicNumber")
enum class BackgroundSyncInterval(val minutes: Int?) {
    ORIGINAL(null),
    FIFTEEN(15),
    THIRTY(30),
    SIXTY(60);

    val millis: Long? get() = minutes?.times(60_000L)

    fun due(nowMs: Long, lastFullMs: Long?, lastAttemptMs: Long?): Boolean {
        val interval = millis ?: return false
        val last = maxOf(lastFullMs ?: 0L, lastAttemptMs ?: 0L)
        return last == 0L || nowMs - last >= interval
    }

    companion object {
        fun defaultFor(applicationId: String): BackgroundSyncInterval =
            if (applicationId.endsWith(".dev")) FIFTEEN else ORIGINAL
    }
}
