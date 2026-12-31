package app.myvoice.android

import android.media.*
import android.os.Handler
import android.os.Looper
import java.io.File
import java.util.concurrent.Executors

// Only the serial worker may touch the shared model. Both UIs share one copy.
object AudioCore {
    val worker = Executors.newSingleThreadExecutor()
    val recorder = Executors.newSingleThreadExecutor()
    val slots = java.util.concurrent.Semaphore(5)
    var engine: Nano? = null
        private set
    fun prepare(file:File) {
        if (engine == null) {
            file.inputStream().use { Model.verify(it) }
            engine = Nano(file.absolutePath)
        }
    }
    private val main = Handler(Looper.getMainLooper())
    private val release = Runnable {
        worker.execute { engine?.close(); engine = null }
    }
    private var clients = 0
    fun attach() { clients++; main.removeCallbacks(release) }
    fun detach() { if (--clients == 0) main.postDelayed(release,60000) }
}

class Recording(
    private val onWords:(String,Boolean)->Unit,
    private val onTick:(Long,Int)->Unit,
    private val onDrain:()->Unit,
    private val onDone:(Long,Boolean,String?)->Unit
) {
    private val main = Handler(Looper.getMainLooper())
    private val recorder = AudioCore.recorder
    private val worker = AudioCore.worker
    private val slots = AudioCore.slots
    @Volatile private var cancelled = false
    @Volatile private var stop = false
    fun stop() { stop = true }
    fun cancel() { cancelled = true; stop = true }
    private fun post(f:()->Unit) { main.post { if (!cancelled) f() } }
    fun start(seconds:Int,timeout:Int,level:Int,offset:Long) {
        val problem = java.util.concurrent.atomic.AtomicReference<String?>(null)
        recorder.execute {
            var ticks = offset
            var auto = false
            val frame = ShortArray(Segments.FRAME)
            val stream = Segments(seconds,timeout,level) { pcm,overlap ->
                if (!slots.tryAcquire()) {
                    pcm.fill(0)
                    problem.set("Processing fell behind. Last clip lost.")
                } else worker.execute {
                    try {
                        if (!cancelled) {
                            val words = AudioCore.engine!!.transcribe(pcm,pcm.size)
                            post { onWords(words,overlap) }
                        }
                    } catch (_:Exception) {
                        problem.set("Clip failed. Transcript incomplete.")
                    } finally { pcm.fill(0); slots.release() }
                }
            }
            try {
                if (cancelled || stop) return@execute
                val mono = AudioFormat.CHANNEL_IN_MONO
                val fmt = AudioFormat.ENCODING_PCM_16BIT
                val mic = AudioRecord(MediaRecorder.AudioSource.MIC,16000,mono,fmt,
                    maxOf(16384,AudioRecord.getMinBufferSize(16000,mono,fmt)*2))
                try {
                    if (cancelled || stop) return@execute
                    mic.startRecording()
                    check(mic.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                    while (!stop && !cancelled && problem.get() == null) {
                        var pos = 0
                        while (pos < frame.size) {
                            val n = mic.read(frame,pos,frame.size-pos)
                            check(n > 0)
                            pos += n
                        }
                        ticks++
                        auto = stream.accept(frame)
                        if (auto) break
                        if (ticks % 20 == 0L) {
                            val sec = ticks/20
                            val pending = 5-slots.availablePermits()
                            post { if (!stop) onTick(sec,pending) }
                        }
                    }
                } finally {
                    try { if (mic.recordingState == AudioRecord.RECORDSTATE_RECORDING) mic.stop() }
                    finally { mic.release() }
                }
            } catch (_:Exception) {
                problem.set("Microphone interrupted. Check access.")
            } finally {
                frame.fill(0)
                if (!cancelled) {
                    post { onDrain() }
                    if (problem.get() == null) stream.finish()
                }
                stream.wipe()
                worker.execute { post { onDone(ticks,auto,problem.get()) } }
            }
        }
    }
}
