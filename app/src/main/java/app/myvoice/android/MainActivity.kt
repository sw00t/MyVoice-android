package app.myvoice.android

import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.os.Bundle
import android.view.*
import android.widget.*
import java.io.File


class MainActivity : Activity() {
    private val worker = AudioCore.worker
    private val model by lazy { File(noBackupFilesDir,"nano.onnx") }
    private var session: Recording? = null
    private lateinit var status: TextView
    private lateinit var output: TextView
    private lateinit var action: Button
    private lateinit var load: Button
    private var ready = false
    private lateinit var pause: Button
    private lateinit var clear: Button
    private lateinit var options: LinearLayout
    private lateinit var scroll: ScrollView
    private lateinit var duration: Spinner
    private lateinit var paragraphs: Spinner
    private lateinit var silence: Spinner
    private lateinit var sensitivity: Spinner
    private var elapsed = 0L
    private var tail = ""
    private var paused = false
    private var pausing = false
    private var recording = false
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
        fun button(title:String, parent:LinearLayout = root, click:()->Unit) = Button(this).apply {
            text = title
            isAllCaps = false
            textSize = 17f
            setOnClickListener { click() }
            minWidth = 0
            minHeight = (52 * resources.displayMetrics.density).toInt()
            if (parent === root) parent.addView(this,LinearLayout.LayoutParams(-1,-2))
            else {
                setPadding(gap/4,0,gap/4,0)
                parent.addView(this,LinearLayout.LayoutParams(0,-2,1f))
            }
        }
        label("MyVoice $BUILD_LABEL  •  Offline     Test keyboard ›",13f,mint).apply {
            minimumHeight = (48 * resources.displayMetrics.density).toInt()
            gravity = Gravity.CENTER_VERTICAL
            setOnClickListener {
                if (!recording && !paused && !initializing) testKeyboard()
            }
        }
        val shortcuts = LinearLayout(this)
        root.addView(shortcuts,LinearLayout.LayoutParams(-1,-2))
        val setup = button("Enable MyVoice",shortcuts) {
            startActivity(Intent(android.provider.Settings.ACTION_INPUT_METHOD_SETTINGS))
        }
        val picker = button("Choose keyboard",shortcuts) {
            getSystemService(android.view.inputmethod.InputMethodManager::class.java).showInputMethodPicker()
        }
        for (link in listOf(setup,picker)) {
            link.setTextColor(mint)
            link.textSize = 15f
            link.backgroundTintList = android.content.res.ColorStateList.valueOf(Color.rgb(23,32,31))
        }
        label("Keep this screen open. Leaving clears your text.",15f,Color.LTGRAY)
        status = label("Import the Nano INT8 .onnx file to begin.",16f,mint)
        options = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val choices = LinearLayout(this)
        options.addView(choices,LinearLayout.LayoutParams(-1,-2))
        root.addView(options,LinearLayout.LayoutParams(-1,-2))
        fun choice(title:String, values:List<String>, selected:Int): Spinner {
            val column = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
            choices.addView(column,LinearLayout.LayoutParams(0,-2,1f))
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
        val paragraphRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        paragraphRow.addView(TextView(this).apply {
            text = "New paragraph after silence"
            textSize = 14f
            setTextColor(Color.LTGRAY)
        }, LinearLayout.LayoutParams(0,-2,1f))
        paragraphs = Spinner(this).apply {
            contentDescription = "New paragraph after silence"
            adapter = ArrayAdapter(this@MainActivity,android.R.layout.simple_spinner_dropdown_item,
                Paragraphs.choices.map { if (it == 0) "Off" else "$it s" })
            paragraphRow.addView(this,LinearLayout.LayoutParams(
                (96 * resources.displayMetrics.density).toInt(),(48 * resources.displayMetrics.density).toInt()))
        }
        options.addView(paragraphRow,LinearLayout.LayoutParams(-1,-2))
        load = button("Import local model") {
            startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).apply {
                type = "*/*"
                addCategory(Intent.CATEGORY_OPENABLE)
                putExtra(Intent.EXTRA_LOCAL_ONLY,true)
            },1)
        }
        val prefs = getSharedPreferences("display",MODE_PRIVATE)
        fun optionSwitch(label:String, key:String, defaultOn:Boolean = true) = Switch(this).apply {
            text = label
            textSize = 14f
            minHeight = (48 * resources.displayMetrics.density).toInt()
            setTextColor(Color.LTGRAY)
            isChecked = prefs.getBoolean(key,defaultOn)
            setOnCheckedChangeListener { _,enabled ->
                prefs.edit().putBoolean(key,enabled).apply()
            }
        }
        val sentenceOnly = optionSwitch("Only break after sentence punctuation","sentence_only",false)
        sentenceOnly.visibility = if (prefs.getInt("option_3",0) == 0) View.GONE else View.VISIBLE
        options.addView(sentenceOnly,LinearLayout.LayoutParams(-1,-2))
        fun keyboardOption(label:String, key:String) = root.addView(
            optionSwitch(label,key), LinearLayout.LayoutParams(-1,-2))
        keyboardOption("Keyboard auto-insert after pause  •  3 s","auto_insert")
        keyboardOption("Return to previous keyboard after insert","auto_return")
        listOf(duration,silence,sensitivity,paragraphs).forEachIndexed { i, spinner ->
            val key = "option_$i"
            spinner.setSelection(prefs.getInt(key,spinner.selectedItemPosition).coerceIn(0,spinner.count-1))
            spinner.onItemSelectedListener = object : AdapterView.OnItemSelectedListener {
                override fun onItemSelected(parent:AdapterView<*>, v:View?, pos:Int, id:Long) {
                    if (spinner === paragraphs) sentenceOnly.visibility = if (pos == 0) View.GONE else View.VISIBLE
                    prefs.edit().putInt(key,pos).apply()
                }
                override fun onNothingSelected(parent:AdapterView<*>) {}
            }
        }
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        clear = button("Clear transcript",controls) { output.text = ""; tail = "" }
        clear.textSize = 16f
        pause = button("Pause",controls) {
            if (paused) capture() else if (recording) end(true)
        }
        pause.visibility = View.GONE
        action = button("Record",controls) {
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
        val initialSize = TextScale.clamp(prefs.getInt("transcript_sp",TextScale.DEFAULT))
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
            min = TextScale.MIN
            max = TextScale.MAX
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
                    if (fromUser) prefs.edit().putInt("transcript_sp",value).apply()
                }
                override fun onStartTrackingTouch(bar:SeekBar) {}
                override fun onStopTrackingTouch(bar:SeekBar) {}
            })
        }
        sizeRow.addView(sizeLabel)
        sizeRow.addView(slider,LinearLayout.LayoutParams(0,-2,1f))
        root.addView(sizeRow,LinearLayout.LayoutParams(-1,-2))
        root.addView(scroll,LinearLayout.LayoutParams(-1,0,1f))
        root.addView(controls,LinearLayout.LayoutParams(-1,-2))
        setContentView(root)
    }

    private var testDialog: android.app.AlertDialog? = null

    // Temporary local fields for keyboard testing. No text is read or saved.
    private fun testKeyboard() {
        val box = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        fun field(label:String, variation:Int) = EditText(this).apply {
            inputType = android.text.InputType.TYPE_CLASS_TEXT or variation or
                android.text.InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS
            hint = label
            isSaveEnabled = false
            setFreezesText(false)
            imeOptions = android.view.inputmethod.EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
            box.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        val normal = field("Dictate sample text here",0)
        val secret = field("Password test • leave empty",android.text.InputType.TYPE_TEXT_VARIATION_PASSWORD)
        val dialog = android.app.AlertDialog.Builder(this)
            .setTitle("Test keyboard")
            .setMessage("Use sample text only. Tap the second field without typing. MyVoice should disable recording and insertion.")
            .setView(box)
            .setPositiveButton("Done",null)
            .create()
        dialog.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        testDialog = dialog
        dialog.setOnDismissListener {
            normal.setText("")
            secret.setText("")
            if (testDialog === dialog) testDialog = null
        }
        dialog.show()
    }

    private var generation = 0
    private var initializing = false
    private var pendingCheck = false

    override fun onStart() {
        super.onStart()
        AudioCore.attach()
        if (!initializing && (pendingCheck || model.exists())) initialize(null)
        pendingCheck = false
    }

    override fun onStop() {
        generation++
        pendingCheck = initializing
        initializing = false
        ready = false
        action.isEnabled = false
        load.isEnabled = true
        AudioCore.detach()
        super.onStop()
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
        val ticket = ++generation
        initializing = true
        ready = false
        action.isEnabled = false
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
                }
                message = "Could not initialize Nano on this device."
                AudioCore.prepare(model)
                message = "Ready  •  Nano INT8"
            } catch (_: Exception) { /* No audio, paths or exceptions in logs. */ }
            val ok = AudioCore.engine != null
            runOnUiThread {
                if (ticket != generation) return@runOnUiThread
                initializing = false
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
        session?.stop()
        action.isEnabled = false
        pause.isEnabled = false
        status.text = "Finishing queued speech…"
    }

    private fun capture() {
        if (checkSelfPermission(permission) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(permission),2)
            return
        }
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
        options.visibility = View.GONE
        clear.visibility = View.GONE
        pause.visibility = View.VISIBLE
        pause.text = "Pause"
        pause.isEnabled = true
        action.text = "Stop"
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        status.text = "Listening…"
        val formatter = Paragraphs(Paragraphs.choices[paragraphs.selectedItemPosition],
            getSharedPreferences("display",MODE_PRIVATE).getBoolean("sentence_only",false))
        session = Recording({ words,overlap,gap ->
            val more = formatter.append(tail,words,overlap,gap)
            if (more.isNotBlank()) {
                output.append(more)
                tail = (tail+more).takeLast(300)
                scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
            }
        }, { sec,pending ->
            status.text = "Listening  •  $sec s  •  $pending pending"
        }, {
            action.isEnabled = false
            pause.isEnabled = false
            status.text = "Finishing queued speech…"
        }, { ticks,auto,error ->
            session = null
            elapsed = ticks
            paused = pausing && error == null && !auto
            resetControls()
            val state = when {
                paused -> "Paused"
                auto -> "Silence limit reached"
                else -> "Finished"
            }
            status.text = error ?: "$state  •  ${ticks/20} s"
        }).also { it.start(seconds,timeout,level,offset) }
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
        testDialog?.dismiss()
        session?.cancel()
        session = null
        paused = false
        output.text = ""
        tail = ""
        if (ready) {
            status.text = "Ready  •  Nano INT8"
            resetControls()
        }
        super.onPause()
    }
}
