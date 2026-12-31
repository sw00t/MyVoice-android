package app.myvoice.android

// Clients and timers run on the main thread. Only the serial model worker releases.
internal class IdleRelease(
    private val schedule: (Runnable, Long) -> Unit,
    private val cancel: (Runnable) -> Unit,
    private val enqueue: (Runnable) -> Unit,
    private val release: () -> Unit
) {
    private var clients = 0
    @Volatile private var idle: Runnable? = null

    fun attach() {
        clients++
        val pending = idle ?: return
        idle = null
        cancel(pending)
    }

    fun detach() {
        check(clients > 0)
        if (--clients != 0) return
        val ticket = object : Runnable {
            override fun run() {
                val expected = this
                enqueue(Runnable {
                    // A new client may have arrived after the timer fired.
                    if (idle === expected) release()
                })
            }
        }
        idle = ticket
        schedule(ticket, 60_000L)
    }
}
