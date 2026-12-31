import app.myvoice.android.*
fun main() {
    val loud = ShortArray(800){1000}
    val air = ShortArray(800)
    var count = 0
    var total = 0L
    val stream = Segments(12,0,100) { pcm, overlap ->
        check(pcm.size <= 192000)
        check(overlap == (count > 0))
        total += pcm.size - if(overlap) 24000 else 0
        count++
        pcm.fill(0)
    }
    repeat(72000) { check(!stream.accept(loud)) }
    stream.finish()
    check(total == 3600L*16000)
    val clips = mutableListOf<Int>()
    val pauses = Segments(8,0,100) { pcm, overlap -> check(!overlap); clips.add(pcm.size) }
    repeat(2) {
        repeat(20) { pauses.accept(loud) }
        repeat(6000) { check(!pauses.accept(air)) }
    }
    pauses.finish()
    check(clips.size == 2)
    val auto = Segments(8,5,100) { _,_-> }
    repeat(99) { check(!auto.accept(air)) }
    auto.accept(loud)
    repeat(99) { check(!auto.accept(air)) }
    check(auto.accept(air))
    check(novel("Go to the store.","The store opens.",true)=="opens.")
    check(novel("very very","very very",false)=="very very")
    check(novel("a b","a b",true)=="")
    check(novel("Americans, ask.","Ask not what",true)=="not what")
    println("PASS 60 minutes simulated, $count segments, 5 minute pauses, timeout reset and overlap")
}
