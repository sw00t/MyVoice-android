package app.myvoice.android

// The middle key toggles capture. A paused draft stays editable until explicitly inserted or cleared.
data class VoiceControls(val recording:Boolean, val busy:Boolean, val ready:Boolean,
                         val paused:Boolean, val draft:Boolean) {
    val centerLabel = if (recording) "Pause" else "Record"
    val canRecord = ready && !busy && (recording || !draft || paused)
    val canClear = !recording && !busy && (draft || paused)
    val canInsert = ready && !recording && !busy && draft
    val canSwitch = !recording && !busy && !draft
}
