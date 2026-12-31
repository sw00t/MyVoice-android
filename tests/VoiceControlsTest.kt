import app.myvoice.android.VoiceControls

fun main() {
    val idle = VoiceControls(false,false,true,false,false)
    check(idle.canRecord && idle.canSwitch && !idle.canClear && !idle.canInsert)
    val active = idle.copy(recording=true,draft=true)
    check(active.centerLabel=="Pause" && active.canRecord && !active.canSwitch)
    check(!active.canInsert && !active.canClear)
    check(!active.copy(busy=true).canRecord)
    val paused = idle.copy(paused=true,draft=true)
    check(paused.centerLabel=="Record" && paused.canRecord && paused.canInsert && paused.canClear && !paused.canSwitch)
    val review = paused.copy(paused=false)
    check(!review.canRecord && review.canInsert && review.canClear)
    check(idle.copy(ready=false).canSwitch)
    for (mask in 0..31) {
        fun flag(n:Int) = (mask and n)!=0
        val u=VoiceControls(flag(1),flag(2),flag(4),flag(8),flag(16))
        if (u.recording || u.busy) check(!u.canInsert && !u.canSwitch && !u.canClear)
        if (!u.draft || !u.ready) check(!u.canInsert)
        if (!u.ready || u.busy) check(!u.canRecord)
        if (u.draft) check(!u.canSwitch)
    }
    println("PASS 32 keyboard states including pause/resume, insertion and keyboard switching")
}
