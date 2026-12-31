import app.myvoice.android.*

fun main() {
    val loud = ShortArray(800) { 1000 }
    val quiet = ShortArray(800)
    fun dictate(seconds:Int, gap:Int):String {
        var out = ""
        val formatter = Paragraphs(seconds)
        val stream = Segments(8,0,100) { _,_,overlap,frames ->
            out += formatter.append(out,if (out.isEmpty()) "First." else "Next.",overlap,frames)
        }
        repeat(120) { stream.accept(quiet) }
        repeat(20) { stream.accept(loud) }
        repeat(gap) { check(!stream.accept(quiet)) }
        repeat(20) { stream.accept(loud) }
        repeat(120) { stream.accept(quiet) }
        stream.finish()
        return out
    }
    check(dictate(0,6000)=="First. Next.")
    for (s in listOf(2,3,5)) {
        check(dictate(s,s*20-1)=="First. Next.")
        check(dictate(s,s*20)=="First.\n\nNext.")
        check(dictate(s,6000)=="First.\n\nNext.")
    }
    val formatter = Paragraphs(3)
    check(formatter.append("One"," ",false,60)=="")
    check(formatter.append("One","Two",false,0)=="\n\nTwo")
    check(formatter.append("One Two","Two three",true,0)==" three")
    val gaps = mutableListOf<Long>()
    val continuous = Segments(8,0,100) { _,_,_,frames -> gaps.add(frames) }
    repeat(400) { continuous.accept(loud) }
    continuous.finish()
    check(gaps.size>1 && gaps.all { it==0L })
    println("PASS paragraphs off, 2/3/5s thresholds, long silence, empty clips and forced cuts")
}
