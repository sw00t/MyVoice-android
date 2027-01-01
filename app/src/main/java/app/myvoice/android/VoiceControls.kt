package app.myvoice.android

// The middle key toggles capture. Only a completed manual pause can arm automatic insertion.
data class VoiceControls(val recording:Boolean, val busy:Boolean, val ready:Boolean,
                         val paused:Boolean, val draft:Boolean) {
    val canRecord = ready && !busy && (recording || !draft || paused)
    val canClear = !recording && !busy && (draft || paused)
    val canInsert = ready && !recording && !busy && draft
    val canSwitch = !recording && !busy && !draft
}

// No transcript or editor object is retained by this timer.
class InsertCountdown {
    private var field:Long? = null
    private var deadline = 0L
    val active get() = field != null
    fun cancel() { field = null }
    fun arm(ticket:Long, now:Long, enabled:Boolean, manualPause:Boolean, hasText:Boolean) {
        cancel()
        if (enabled && manualPause && hasText) {
            field = ticket
            deadline = now + 3000L
        }
    }
    // Positive = seconds left. Zero is a single-use authorization. Negative = cancel.
    fun tick(ticket:Long,now:Long,eligible:Boolean):Int {
        val delta = deadline - now
        if (field != ticket || !eligible || delta < -500) {
            cancel()
            return -1
        }
        if (delta > 0) return ((delta + 999)/1000).toInt()
        cancel()
        return 0
    }
}

// Both insertion paths arrive here only after revalidating the original field.
// Clear before switching because Android can tear down the input view immediately.
internal fun finishInsert(accepted:Boolean, autoReturn:Boolean,
                          onFailure:()->Unit, onSuccess:()->Unit,
                          canReturn:()->Boolean, switchBack:()->Boolean) {
    if (!accepted) {
        onFailure()
        return
    }
    onSuccess()
    // A missing previous keyboard leaves MyVoice ready. Never open the picker automatically.
    if (autoReturn && canReturn()) switchBack()
}
