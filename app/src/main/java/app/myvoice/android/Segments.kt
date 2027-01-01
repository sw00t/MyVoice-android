package app.myvoice.android

// Keep just one wiped spare per recording. Queued clips stay exclusively owned.
internal class ClipBuffers {
    private val spare = java.util.concurrent.atomic.AtomicReference<ShortArray?>()
    fun copy(source: ShortArray, count: Int): ShortArray {
        val cached = spare.getAndSet(null)
        val target = if (cached != null && cached.size >= count) cached else ShortArray(count)
        source.copyInto(target, endIndex = count)
        return target
    }
    fun recycle(buffer: ShortArray) {
        buffer.fill(0)
        spare.compareAndSet(null, buffer)
    }
}

// The prefix [0, count) is borrowed only for the duration of the callback.
class Segments(seconds:Int, private val timeout:Int, private val level:Int,
               private val emit:(ShortArray, Int, Boolean, Long)->Unit) {
    companion object { const val FRAME = 800 } // 50 ms
    private val data = ShortArray(seconds * 16000)
    private var used = 0
    private var quiet = 0L
    private var leadingQuiet = 0L
    private var fresh = false
    private var overlap = false
    fun accept(frame:ShortArray):Boolean {
        require(frame.size == FRAME)
        var energy = 0L
        for (v in frame) energy += v*v
        if (energy >= level.toLong()*level*FRAME) {
            if (!fresh) leadingQuiet = quiet
            quiet = 0
            fresh = true
        } else quiet++
        frame.copyInto(data,used)
        used += FRAME
        when {
            fresh && quiet >= 15 -> flush(false)
            !fresh && quiet >= 15 -> {
                // Keep only a short lead-in during silence.
                if (used >= 15*FRAME) {
                    data.copyInto(data,0,used-6*FRAME,used)
                    used = 6*FRAME
                    data.fill(0,used)
                    overlap = false
                }
            }
            used == data.size -> flush(true)
        }
        return timeout > 0 && quiet >= timeout*20L
    }
    private fun flush(carry:Boolean) {
        if (fresh) emit(data,used,overlap,leadingQuiet)
        if (carry) data.copyInto(data,0,used-30*FRAME,used)
        used = if (carry) 30*FRAME else 0
        data.fill(0,used)
        overlap = carry
        fresh = false
    }
    fun finish() = flush(false)
    fun wipe() { data.fill(0) }
}

// Only remove repeated words where audio actually overlapped.
fun novel(previous:String, next:String, overlap:Boolean):String {
    if (!overlap) return next.trim()
    val words = Regex("[\\p{L}\\p{N}']+")
    val a = words.findAll(previous.takeLast(300)).toList()
    val b = words.findAll(next).take(14).toList()
    for (n in minOf(a.size,b.size,13) downTo 1) {
        if ((0 until n).all { a[a.size-n+it].value.equals(b[it].value,true) })
            return if (b.size == n) "" else next.substring(b[n].range.first)
    }
    return next.trim()
}

// Silence is measured in captured 50 ms frames, never in inference or UI time.
internal class Paragraphs(private val seconds:Int, private val sentenceOnly:Boolean = false) {
    companion object { val choices = listOf(0,2,3,5) }
    private var pending = false
    private fun endsSentence(text:String):Boolean {
        val end = text.indexOfLast { !it.isWhitespace() && it !in "’”»)]}\"'" }
        if (end < 0) return false
        if (text[end] != '.') return text[end] in "!?。！？"
        // A dotted pause ("...", ". . ." or "….") is a continuation.
        var before = end - 1
        while (before >= 0 && text[before].isWhitespace()) before--
        return before >= 0 && text[before] !in ".…"
    }
    fun append(previous:String, words:String, overlap:Boolean, gap:Long):String {
        if (seconds > 0 && gap >= seconds * 20L) pending = true
        val more = novel(previous, words, overlap)
        if (more.isBlank()) return ""
        val separator = when {
            previous.isEmpty() -> ""
            pending && (!sentenceOnly || endsSentence(previous)) -> "\n\n"
            else -> " "
        }
        pending = false
        return separator + more
    }
}
