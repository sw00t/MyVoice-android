import app.myvoice.android.*
import java.io.File
import java.nio.*
fun main(args:Array<String>) {
    val raw = ByteBuffer.wrap(File(args[1]).readBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    var result = ""
    Nano(args[0]).use { engine ->
        val stream = Segments(8,0,45) { pcm,overlap ->
            val text = engine.transcribe(pcm,pcm.size)
            pcm.fill(0)
            result += " "+novel(result,text,overlap)
        }
        val frame = ShortArray(800)
        repeat(4) {
            raw.rewind()
            while (raw.remaining() >= 800) {
                raw.get(frame)
                stream.accept(frame)
            }
        }
        stream.finish()
    }
    println(result)
    check(Regex("""\bask\b""",RegexOption.IGNORE_CASE).findAll(result).count()==8)
    check(Regex("fellow Americans",RegexOption.IGNORE_CASE).findAll(result).count()==4)
}
