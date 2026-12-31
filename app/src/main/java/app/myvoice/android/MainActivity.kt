package app.myvoice.android

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.media.*
import android.os.Bundle
import android.view.*
import android.widget.*
import java.io.File
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val worker = Executors.newSingleThreadExecutor()
    private val model by lazy { File(noBackupFilesDir,"nano.onnx") }
    private var engine: Nano? = null // worker thread only
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var action: Button
    private lateinit var load: Button
    private var ready = false
    private var recording = false
    @Volatile private var stop = false
    @Volatile private var generation = 0
    private val permission = android.Manifest.permission.RECORD_AUDIO

    override fun onCreate(saved: Bundle?) {
        super.onCreate(saved)
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        val gap = (resources.displayMetrics.density*22).toInt()
        root.setOnApplyWindowInsetsListener { v,w ->
            val b = w.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
            v.setPadding(gap+b.left,gap+b.top,gap+b.right,gap+b.bottom)
            w
        }
        val mint = Color.rgb(113,233,198)
        fun label(value:String, size:Float, color:Int) = TextView(this).apply {
            text = value
            textSize = size
            setTextColor(color)
            setPadding(0,gap/3,0,gap/3)
            isSaveEnabled = false
            root.addView(this)
        }
        fun button(title:String, click:()->Unit) = Button(this).apply {
            text = title
            isAllCaps = false
            textSize = 17f
            setOnClickListener { click() }
            root.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        label("MYVOICE     /     0.1     •     OFFLINE",13f,mint)
        label("Voice test",32f,Color.WHITE)
        label("One clip up to 30 seconds. Leaving this screen clears the transcript and cancels capture.",16f,Color.LTGRAY)
        status = label("Import the verified Nano INT8 .onnx file to begin.",16f,mint)
        load = button("Import local model") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            },1)
        }
        action = button("Record") {
            if (recording) {
                stop = true
                action.isEnabled = false
                status.text = "Finishing clip…"
            } else if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) capture()
            else requestPermissions(arrayOf(permission),2)
        }
        action.backgroundTintList = android.content.res.ColorStateList.valueOf(mint)
        action.setTextColor(Color.BLACK)
        action.isEnabled = false
        output = label("",21f,Color.WHITE)
        button("Clear transcript") { output.text = "" }
        setContentView(ScrollView(this).apply { addView(root) })
        if (model.exists()) initialize(null)
    }

    override fun onActivityResult(request:Int,result:Int,data:Intent?) {
        super.onActivityResult(request,result,data)
        if (request == 1 && result == RESULT_OK) data?.data?.let { initialize(it) }
    }

    override fun onRequestPermissionsResult(request:Int, perms:Array<out String>, results:IntArray) {
        super.onRequestPermissionsResult(request,perms,results)
        status.text = if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED)
            "Microphone enabled. Tap Record to start." else "Microphone access is required to record."
    }

    private fun initialize(uri: android.net.Uri?) {
        load.isEnabled = false
        status.text = "Checking model and starting Nano…"
        worker.execute {
            var message = "Model check failed. Select the original INT8 file."
            try {
                if (uri != null) {
                    val temp = File.createTempFile("import",".tmp",noBackupFilesDir)
                    try {
                        contentResolver.openInputStream(uri)!!.use { input ->
                            temp.outputStream().use { Model.verify(input,it) }
                        }
                        check(temp.renameTo(model))
                    } finally { temp.delete() }
                } else model.inputStream().use { Model.verify(it) }
                message = "Could not initialize Nano on this device."
                engine = Nano(model.absolutePath)
                message = "Ready  •  Nano INT8"
            } catch (_: Exception) { /* No audio, paths or exceptions in logs. */ }
            val ok = engine != null
            runOnUiThread {
                ready = ok
                status.text = message
                load.isEnabled = !ok
                load.visibility = if (ok) View.GONE else View.VISIBLE
                action.isEnabled = ok
            }
        }
    }

    private fun capture() {
        val epoch = generation
        recording = true
        stop = false
        output.text = ""
        action.text = "Stop and transcribe"
        status.text = "Listening…"
        worker.execute {
            val pcm = ShortArray(30*16000)
            var n = 0
            var result = ""
            var message = "Microphone unavailable. Check access and retry."
            try {
                val mono = AudioFormat.CHANNEL_IN_MONO
                val fmt = AudioFormat.ENCODING_PCM_16BIT
                if (epoch != generation || stop) return@execute
                val mic = AudioRecord(MediaRecorder.AudioSource.MIC,16000,mono,fmt,
                    maxOf(8192,AudioRecord.getMinBufferSize(16000,mono,fmt)*2))
                try {
                    if (epoch != generation || stop) return@execute
                    mic.startRecording()
                    check(mic.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                    while (!stop && epoch == generation && n < pcm.size) {
                        val count = mic.read(pcm,n,minOf(800,pcm.size-n))
                        check(count > 0)
                        n += count
                        if (n % 16000 == 0) {
                            val sec = n/16000
                            runOnUiThread { if (epoch == generation && !stop) status.text = "Listening  •  $sec / 30 s" }
                        }
                    }
                } finally {
                    try { if (mic.recordingState == AudioRecord.RECORDSTATE_RECORDING) mic.stop() }
                    finally { mic.release() }
                }
                if (epoch != generation) return@execute
                runOnUiThread {
                    if (epoch == generation) {
                        action.isEnabled = false
                        status.text = "Transcribing on device…"
                    }
                }
                if (n < 1600) message = "Clip too short. Try again."
                else {
                    message = "Transcription failed on this device."
                    val start = android.os.SystemClock.elapsedRealtime()
                    result = engine!!.transcribe(pcm,n)
                    val ms = android.os.SystemClock.elapsedRealtime()-start
                    message = if (result.isBlank()) "No speech recognized." else "Audio  ${n/16} ms    /    Processing  $ms ms"
                }
            } catch (_: Exception) { /* Show only the fixed status. */ }
            finally {
                pcm.fill(0)
                runOnUiThread {
                    if (epoch == generation) {
                        output.text = result
                        status.text = message
                        resetControls()
                    }
                }
            }
        }
    }

    private fun resetControls() {
        action.text = "Record"
        action.isEnabled = ready
        recording = false
    }

    override fun onPause() {
        generation++
        stop = true
        output.text = ""
        if (ready) {
            status.text = "Ready  •  Nano INT8"
            resetControls()
        }
        super.onPause()
    }

    override fun onDestroy() {
        worker.execute { engine?.close() }
        worker.shutdown()
        super.onDestroy()
    }
}
