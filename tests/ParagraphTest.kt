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
    for (text in listOf("Maybe...", "Maybe…", "Maybe. . .", "Maybe..", "Maybe….",
                        "“Maybe...”", "(Maybe…)", "Maybe....  ", "Maybe.\u00a0.\u00a0.")) {
        val guarded = Paragraphs(3,true)
        check(guarded.append(text,"more",false,80)==" more") { "Split after $text" }
        check(guarded.append(text,"",false,60)=="")
        check(guarded.append(text,"more",false,0)==" more")
        check(guarded.append("Now finished.","Next",false,60)=="\n\nNext")
        check(Paragraphs(3,false).append(text,"more",false,80)=="\n\nmore")
    }
    println("PASS dotted and Unicode pauses, quotes, blank clips and subsequent sentences")
    val smart = Paragraphs(2,true)
    for (text in listOf("First.", "Ready?", "Done!", "“Done!”", "(Done.)", "End。")) {
        check(smart.append(text,"Next",false,39)==" Next")
        check(smart.append(text,"Next",false,40)=="\n\nNext")
    }
    for (text in listOf("Wait,", "Still speaking", "Maybe…")) {
        check(smart.append(text,"more",false,60)==" more")
    }
    check(smart.append("Done.","",false,40)=="")
    check(smart.append("Done.","Next",false,0)=="\n\nNext")
    check(smart.append("Next.","Again",false,0)==" Again")
    check(Paragraphs(0,true).append("Done.","More",false,400)==" More")
    check(Paragraphs(2).append("Still","more",false,40)=="\n\nmore")
    println("PASS optional sentence punctuation, quotes, empty clips and original mode")
    val gaps = mutableListOf<Long>()
    val continuous = Segments(8,0,100) { _,_,_,frames -> gaps.add(frames) }
    repeat(400) { continuous.accept(loud) }
    continuous.finish()
    check(gaps.size>1 && gaps.all { it==0L })
    println("PASS paragraphs off, 2/3/5s thresholds, long silence, empty clips and forced cuts")
}
