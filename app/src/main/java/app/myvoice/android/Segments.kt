package app.myvoice.android

// Single producer. Ownership of each emitted copy passes to the consumer.
class Segments(seconds:Int, private val timeout:Int, private val level:Int,
               private val emit:(ShortArray, Boolean)->Unit) {
    companion object { const val FRAME = 800 } // 50 ms
    private val data = ShortArray(seconds * 16000)
    private var used = 0
    private var quiet = 0L
    private var fresh = false
    private var overlap = false
    fun accept(frame:ShortArray):Boolean {
        require(frame.size == FRAME)
        var energy = 0L
        for (v in frame) energy += v*v
        if (energy >= level.toLong()*level*FRAME) {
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
        if (fresh) emit(data.copyOf(used),overlap)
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
