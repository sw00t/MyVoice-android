import app.myvoice.android.*
import java.io.File
import java.nio.*
fun main(args: Array<String>) {
    check(runCatching { Model.verify("wrong".byteInputStream()) }.isFailure)
    File(args[0]).inputStream().use { Model.verify(it) }
    val raw = ByteBuffer.wrap(File(args[1]).readBytes()).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
    val pcm = ShortArray(raw.remaining())
    raw.get(pcm)
    Nano(args[0]).use {
        check(runCatching { it.transcribe(pcm,319) }.isFailure)
        val text = it.transcribe(pcm,pcm.size)
        check(text.contains("my fellow Americans") && text.endsWith("your country."))
        println("PASS model checksum, short input, CPU inference and decoding")
    }
}
