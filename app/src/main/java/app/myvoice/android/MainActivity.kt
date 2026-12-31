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
    private val recorder = Executors.newSingleThreadExecutor()
    private val slots = java.util.concurrent.Semaphore(5)
    private lateinit var pause: Button
    private lateinit var clear: Button
    private lateinit var options: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var duration: Spinner
    private lateinit var silence: Spinner
    private lateinit var sensitivity: Spinner
    private var elapsed = 0L
    private var tail = ""
    private var paused = false
    private var pausing = false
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
        label("MYVOICE     /     0.2 α2     •     OFFLINE",13f,mint)
        label("Long dictation",27f,Color.WHITE)
        label("Keep this screen open. Leaving clears your text.",15f,Color.LTGRAY)
        status = label("Import the Nano INT8 .onnx file to begin.",16f,mint)
        options = LinearLayout(this)
        root.addView(options,LinearLayout.LayoutParams(-1,-2))
        fun choice(title:String, values:List<String>, selected:Int): Spinner {
            val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            options.addView(column,LinearLayout.LayoutParams(0,-2,1f))
            column.addView(TextView(this).apply { text = title; setTextColor(Color.LTGRAY); textSize = 13f })
            return Spinner(this).apply {
                adapter = ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,values)
                setSelection(selected)
                column.addView(this,LinearLayout.LayoutParams(-1,-2))
            }
        }
        duration = choice("Clip limit",listOf("8 s","12 s","20 s"),1)
        silence = choice("Auto-stop",listOf("Off","5 s","15 s","30 s","60 s","5 min"),0)
        sensitivity = choice("Sensitivity",listOf("High","Normal","Low"),1)
        load = button("Import local model") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            },1)
        }
        action = button("Record") {
            if (recording) {
                end(false)
            } else if (paused) {
                paused = false
                resetControls()
                status.text = "Finished  •  ${elapsed/20} s"
            } else if (checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED) capture()
            else requestPermissions(arrayOf(permission),2)
        }
        action.backgroundTintList = android.content.res.ColorStateList.valueOf(mint)
        action.setTextColor(Color.BLACK)
        action.isEnabled = false
        pause = button("Pause") {
            if (paused) capture() else if (recording) end(true)
        }
        pause.visibility = View.GONE
        clear = button("Clear transcript") { output.text = ""; tail = "" }
        val display = getSharedPreferences("display", MODE_PRIVATE)
        val initialSize = display.getInt("transcript_sp",12).coerceIn(9,24)
        output = TextView(this).apply {
            textSize = initialSize.toFloat()
            setTextColor(Color.WHITE)
            isSaveEnabled = false
            setPadding(0,gap/2,0,gap/2)
        }
        scroll = ScrollView(this).apply { addView(output) }
        val sizeRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            orientation = LinearLayout.HORIZONTAL
        }
        val sizeLabel = TextView(this).apply {
            text = "Text  $initialSize sp"
            textSize = 13f
            setTextColor(mint)
            minWidth = (88 * resources.displayMetrics.density).toInt()
        }
        val slider = SeekBar(this).apply {
            min = 9
            max = 24
            progress = initialSize
            isSaveEnabled = false
            contentDescription = "Transcript text size in scaled pixels"
            minimumHeight = (48 * resources.displayMetrics.density).toInt()
            thumbTintList = android.content.res.ColorStateList.valueOf(mint)
            progressTintList = thumbTintList
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(bar:SeekBar, value:Int, fromUser:Boolean) {
                    val followEnd = !scroll.canScrollVertically(1)
                    output.textSize = value.toFloat()
                    sizeLabel.text = "Text  $value sp"
                    if (followEnd) scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                    if (fromUser) display.edit().putInt("transcript_sp",value).apply()
                }
                override fun onStartTrackingTouch(bar:SeekBar) {}
                override fun onStopTrackingTouch(bar:SeekBar) {}
            })
        }
        sizeRow.addView(sizeLabel)
        sizeRow.addView(slider,LinearLayout.LayoutParams(0,-2,1f))
        root.addView(sizeRow,LinearLayout.LayoutParams(-1,-2))
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        setContentView(root)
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

    private fun end(forPause:Boolean) {
        pausing = forPause
        stop = true
        action.isEnabled = false
        pause.isEnabled = false
        status.text = "Finishing queued speech…"
    }

    private fun capture() {
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission),2)
            return
        }
        val epoch = generation
        val seconds = listOf(8,12,20)[duration.selectedItemPosition]
        val timeout = listOf(0,5,15,30,60,300)[silence.selectedItemPosition]
        val level = listOf(45,110,320)[sensitivity.selectedItemPosition]
        if (!paused) {
            output.text = ""
            tail = ""
            elapsed = 0
        }
        val offset = elapsed
        paused = false
        pausing = false
        recording = true
        stop = false
        options.visibility = View.GONE
        clear.visibility = View.GONE
        pause.visibility = View.VISIBLE
        pause.text = "Pause"
        pause.isEnabled = true
        action.text = "Stop"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        status.text = "Listening…"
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
                        if (epoch == generation) {
                            val words = engine!!.transcribe(pcm,pcm.size)
                            runOnUiThread {
                                if (epoch == generation) {
                                    val more = novel(tail,words,overlap)
                                    if (more.isNotBlank()) {
                                        if (output.length() > 0) output.append(" ")
                                        output.append(more)
                                        tail = (tail+" "+more).takeLast(300)
                                        scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                                    }
                                }
                            }
                        }
                    } catch (_:Exception) {
                        problem.set("Clip failed. Transcript incomplete.")
                    } finally { pcm.fill(0); slots.release() }
                }
            }
            try {
                if (epoch != generation || stop) return@execute
                val mono = AudioFormat.CHANNEL_IN_MONO
                val fmt = AudioFormat.ENCODING_PCM_16BIT
                val mic = AudioRecord(MediaRecorder.AudioSource.MIC,16000,mono,fmt,
                    maxOf(16384,AudioRecord.getMinBufferSize(16000,mono,fmt)*2))
                try {
                    if (epoch != generation || stop) return@execute
                    mic.startRecording()
                    check(mic.recordingState == AudioRecord.RECORDSTATE_RECORDING)
                    while (!stop && epoch == generation && problem.get() == null) {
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
                            runOnUiThread {
                                if (epoch == generation && !stop)
                                    status.text = "Listening  •  $sec s  •  $pending pending"
                            }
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
                if (epoch == generation) {
                    runOnUiThread {
                        if (epoch == generation) {
                            action.isEnabled = false
                            pause.isEnabled = false
                            status.text = "Finishing queued speech…"
                        }
                    }
                    if (problem.get() == null) stream.finish()
                }
                stream.wipe()
                worker.execute {
                    runOnUiThread {
                        if (epoch == generation) {
                            elapsed = ticks
                            paused = pausing && problem.get() == null && !auto
                            resetControls()
                            val state = when {
                                paused -> "Paused"
                                auto -> "Silence limit reached"
                                else -> "Finished"
                            }
                            status.text = problem.get() ?: "$state  •  ${ticks/20} s"
                        }
                    }
                }
            }
        }
    }

    private fun resetControls() {
        window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        action.text = if (paused) "Finish" else "Record"
        action.isEnabled = ready
        options.visibility = if (paused) View.GONE else View.VISIBLE
        clear.visibility = options.visibility
        pause.visibility = if (paused) View.VISIBLE else View.GONE
        pause.text = "Resume"
        pause.isEnabled = true
        recording = false
    }

    override fun onPause() {
        generation++
        stop = true
        paused = false
        output.text = ""
        tail = ""
        if (ready) {
            status.text = "Ready  •  Nano INT8"
            resetControls()
        }
        super.onPause()
    }

    override fun onDestroy() {
        recorder.execute {
            worker.execute { engine?.close() }
            worker.shutdown()
        }
        recorder.shutdown()
        super.onDestroy()
    }
}
