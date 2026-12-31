package app.myvoice.android

import ai.onnxruntime.*
import org.json.JSONObject
import java.io.*
import java.nio.*
import java.security.MessageDigest

object Model {
    const val size = 573395794L
    const val sha = "74a9968c0c22901cf722f6ed9db641baa3e9023f4b00e04a88fee9fb99823524"
    fun verify(input: InputStream, copy: OutputStream? = null) {
        val digest = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(256 * 1024)
        var n = 0L
        while (true) {
            val count = input.read(buf)
            if (count < 0) break
            n += count
            require(n <= size)
            digest.update(buf,0,count)
            copy?.write(buf,0,count)
        }
        require(n == size && digest.digest().joinToString("") { "%02x".format(it) } == sha)
    }
}

class Nano(path: String) : Closeable {
    private val env = OrtEnvironment.getEnvironment(OrtLoggingLevel.ORT_LOGGING_LEVEL_FATAL)
    private val session = OrtSession.SessionOptions().use {
        it.setIntraOpNumThreads(4)
        it.setInterOpNumThreads(1)
        env.createSession(path,it)
    }
    private val pieces = HashMap<Int,String>()
    private val prompt: LongArray
    init {
        try {
            val tokenizer = JSONObject(session.metadata.customMetadata["tokenizer"]!!)
            val vocab = tokenizer.getJSONObject("model").getJSONObject("vocab")
            for (key in vocab.keys()) pieces[vocab.getInt(key)] = key
            val added = tokenizer.getJSONArray("added_tokens")
            for (i in 0 until added.length()) {
                val token = added.getJSONObject(i)
                if (token.getBoolean("special")) pieces.remove(token.getInt("id"))
            }
            prompt = listOf("▁","<|startofcontext|>","<|startoftranscript|>",
                "<|pnc|>","<|verbatim|>","<|unklang|>").map { vocab.getLong(it) }.toLongArray()
        } catch (e: Exception) {
            session.close()
            throw e
        }
    }
    // Only the serial inference worker accesses this buffer.
    private var input: FloatBuffer? = null

    fun transcribe(pcm: ShortArray, count: Int): String {
        require(count in 320..560000 && count <= pcm.size)
        val data = input?.takeIf { it.capacity() >= count }
            ?: ByteBuffer.allocateDirect(count*4).order(ByteOrder.nativeOrder()).asFloatBuffer().also { input = it }
        data.clear()
        data.limit(count)
        try {
            for (i in 0 until count) data.put(i,pcm[i]/32768f)
            OnnxTensor.createTensor(env,data,longArrayOf(1,count.toLong())).use { audio ->
                OnnxTensor.createTensor(env,LongBuffer.wrap(prompt),longArrayOf(1,prompt.size.toLong())).use { p ->
                    session.run(mapOf("audio" to audio,"prompt" to p),setOf("token_ids")).use { out ->
                        val ids = out[0].value as LongArray
                        val bytes = ByteArrayOutputStream()
                        for (id in ids) {
                            val piece = pieces[id.toInt()] ?: continue
                            if (piece.length == 6 && piece.startsWith("<0x") && piece.endsWith(">"))
                                bytes.write(piece.substring(3,5).toInt(16))
                            else bytes.write(piece.replace('▁',' ').toByteArray())
                        }
                        return bytes.toString("UTF-8").removePrefix(" ")
                    }
                }
            }
        } finally {
            for (i in 0 until count) data.put(i,0f)
        }
    }
    override fun close() { input = null; session.close() }
}
