import app.myvoice.android.*

fun main() {
    for (mask in 0..31) {
        val timer = InsertCountdown()
        val timed = mask and 1 != 0
        val accepted = mask and 2 != 0
        val enabled = mask and 4 != 0
        val visible = mask and 8 != 0
        val available = mask and 16 != 0
        var draft = true
        var attempts = 0
        var failures = 0
        var returned = false
        fun insert() = finishInsert(accepted,enabled,
            onFailure = { failures++ },
            onSuccess = { check(draft); draft = false },
            canReturn = { visible },
            switchBack = {
                check(!draft)
                attempts++
                returned = available
                available
            })
        if (timed) {
            timer.arm(3,0,true,true,true)
            for (ms in listOf(0L,1000L,2000L,3000L,3100L)) {
                if (timer.tick(3,ms,true)==0) insert()
            }
        } else insert()
        check(draft == !accepted)
        check(failures == if (accepted) 0 else 1)
        val shouldAttempt = accepted && enabled && visible
        check(attempts == if (shouldAttempt) 1 else 0)
        check(returned == (shouldAttempt && available))
    }
    println("PASS 32 manual/timed return cases, failure, preference, visibility, order and unavailable keyboard")
}
