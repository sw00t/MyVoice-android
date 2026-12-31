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
    private val lifetime = IdleRelease(
        { task, delay -> main.postDelayed(task, delay) },
        { main.removeCallbacks(it) },
        { worker.execute(it) }
    ) {
        val old = engine
        engine = null
        old?.close()
    }
    fun attach() = lifetime.attach()
    fun detach() = lifetime.detach()
}

class Recording(
    private val onWords:(String,Boolean,Long)->Unit,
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
            val buffers = ClipBuffers()
            val stream = Segments(seconds,timeout,level) { source,count,overlap,gap ->
                if (!slots.tryAcquire()) {
                    problem.set("Processing fell behind. Last clip lost.")
                } else {
                    val pcm = buffers.copy(source, count)
                    worker.execute {
                        try {
                            if (!cancelled) {
                                val words = AudioCore.engine!!.transcribe(pcm,count)
                                post { onWords(words,overlap,gap) }
                            }
                        } catch (_:Exception) {
                            problem.set("Clip failed. Transcript incomplete.")
                        } finally { buffers.recycle(pcm); slots.release() }
                    }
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
