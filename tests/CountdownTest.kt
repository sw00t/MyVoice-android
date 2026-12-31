import app.myvoice.android.InsertCountdown
fun main() {
    val c = InsertCountdown()
    fun arm() = c.arm(1,0,true,true,true)
    for (mode in 0..7) {
        c.arm(1,0,mode and 1 != 0,mode and 2 != 0,mode and 4 != 0)
        check(c.active == (mode==7))
    }
    for (second in 0..2) check(c.tick(1,second*1000L,true)==3-second)
    check(c.tick(1,2999,true)==1)
    check(c.tick(1,3000,true)==0)
    check(c.tick(1,3001,true)==-1)
    arm(); c.cancel(); check(c.tick(1,3000,true)==-1)
    arm(); check(c.tick(2,3000,true)==-1)
    arm(); check(c.tick(1,3000,false)==-1)
    arm(); check(c.tick(1,3600,true)==-1)
    println("PASS 3-2-1, no early or duplicate insert, cancellation, invalid field, stale timer, manual mode")
}
