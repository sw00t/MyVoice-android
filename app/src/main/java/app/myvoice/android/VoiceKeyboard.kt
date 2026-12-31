package app.myvoice.android

import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.inputmethodservice.InputMethodService
import android.os.Handler
import android.os.Looper
import android.view.*
import android.view.inputmethod.*
import android.widget.*
import java.io.File

class VoiceKeyboard : InputMethodService() {
    private val gate = EditorGate()
    private var ticket = 0L
    private val main = Handler(Looper.getMainLooper())
    private val prefs by lazy { getSharedPreferences("display", MODE_PRIVATE) }
    private lateinit var panel: LinearLayout
    private lateinit var status: TextView
    private lateinit var preview: TextView
    private lateinit var scroll: ScrollView
    private lateinit var record: Button
    private lateinit var pause: Button
    private lateinit var insert: Button
    private lateinit var clear: Button
    private var session: Recording? = null
    private var attached = false
    private var paused = false
    private var pausing = false
    private var ticks = 0L
    private var ready = false
    private var busy = false
    private val mint = Color.rgb(113,233,198)
    private fun dp(n:Int) = (resources.displayMetrics.density*n).toInt()
    private fun type() = currentInputEditorInfo?.inputType ?: 0
    private fun valid(t:Long) = gate.valid(t,currentInputConnection,type())
    override fun onEvaluateFullscreenMode() = false
    override fun onCreateInputView(): View {
        discard()
        window.window?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.BLACK)
            setPadding(dp(12),dp(6),dp(12),dp(8))
            importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
            importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
        }
        fun row() = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            panel.addView(this,LinearLayout.LayoutParams(-1,-2))
        }
        fun key(parent:LinearLayout,title:String, weight:Float, click:()->Unit) =
            Button(this).apply {
                text = title
                textSize = 14f
                isAllCaps = false
                minWidth = 0
                setPadding(0,0,0,0)
                backgroundTintList = ColorStateList.valueOf(Color.rgb(29,35,35))
                setTextColor(Color.WHITE)
                setOnClickListener { click() }
                parent.addView(this,LinearLayout.LayoutParams(0,dp(50),weight))
            }
        val top = row()
        status = TextView(this).apply {
            textSize = 13f
            setTextColor(mint)
            top.addView(this,LinearLayout.LayoutParams(0,-2,2.3f))
        }
        key(top,"Keyboards",1f) {
            // Do not invalidate the field if the user dismisses the system picker.
            // Actual keyboard changes invalidate it through the input lifecycle.
            if (session != null) end(false)
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }
        preview = TextView(this).apply {
            isSaveEnabled = false
            setTextColor(Color.WHITE)
            setHintTextColor(Color.LTGRAY)
            hint = "Review here. Insert sends text to the active field."
        }
        scroll = ScrollView(this).apply { addView(preview) }
        panel.addView(scroll,LinearLayout.LayoutParams(-1,dp(100)))
        val bar = row()
        record = key(bar,"Record",1.15f) {
            if (session != null) end(false) else start()
        }
        record.backgroundTintList = ColorStateList.valueOf(mint)
        record.setTextColor(Color.BLACK)
        pause = key(bar,"Pause",1f) { if (paused) start() else end(true) }
        clear = key(bar,"Clear",0.85f) {
            clearDraft()
            render("MyVoice  •  Ready")
        }
        insert = key(bar,"Insert",1f) { commit() }
        render("MyVoice")
        return panel
    }
    private fun clearDraft() {
        preview.text = ""
        paused = false
        ticks = 0
    }
    private fun render(message:String) {
        status.text = message
        val running = session != null
        val draft = preview.length() > 0
        panel.keepScreenOn = running
        record.text = if (running) "Stop" else "Record"
        record.isEnabled = ready && !busy && (running || (!draft && !paused))
        pause.text = if (paused) "Resume" else "Pause"
        pause.isEnabled = ready && !busy && (running || paused)
        clear.isEnabled = !running && (draft || paused)
        insert.isEnabled = ready && !running && draft
        for (button in listOf(record,pause,clear,insert)) button.alpha = if (button.isEnabled) 1f else 0.42f
    }
    private fun discard() {
        gate.reset()
        session?.cancel()
        session = null
        ready = false
        busy = false
        if (attached) { AudioCore.detach(); attached = false }
        if (::preview.isInitialized) {
            clearDraft()
            render("MyVoice")
        }
    }
    override fun onStartInput(attribute:EditorInfo?,restarting:Boolean) {
        discard()
        super.onStartInput(attribute,restarting)
    }
    override fun onStartInputView(info:EditorInfo?,restarting:Boolean) {
        super.onStartInputView(info,restarting)
        discard()
        if (!::panel.isInitialized) return
        preview.textSize = TextScale.clamp(prefs.getInt("transcript_sp",TextScale.DEFAULT)).toFloat()
        val t = gate.begin(currentInputConnection,info?.inputType ?: 0)
        ticket = t
        if (!valid(t)) { render("Unavailable in this field"); return }
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            render("Allow microphone in MyVoice first")
            return
        }
        val file = File(noBackupFilesDir,"nano.onnx")
        if (!file.exists()) { render("Import model in MyVoice first"); return }
        AudioCore.attach()
        attached = true
        render("MyVoice  •  Loading…")
        AudioCore.worker.execute {
            val ok = try { AudioCore.prepare(file); true } catch (_:Exception) { false }
            main.post {
                if (valid(t)) {
                    ready = ok
                    render(if (ok) "MyVoice  •  Ready" else "Check model in MyVoice")
                }
            }
        }
    }
    private fun start() {
        val t = ticket
        if (!ready || busy || session != null || !valid(t)) return
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            discard()
            render("Check microphone permission")
            return
        }
        fun setting(i:Int, fallback:Int, values:List<Int>) =
            values[prefs.getInt("option_$i",fallback).coerceIn(0,values.lastIndex)]
        paused = false
        pausing = false
        val run = Recording({ words,overlap ->
            if (valid(t)) {
                val part = novel(preview.text.takeLast(300).toString(),words,overlap)
                if (part.isNotBlank()) {
                    if (preview.length()>0) preview.append(" ")
                    preview.append(part)
                    scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
                }
            } else discard()
        },{ sec,pending ->
            if (valid(t)) status.text = "Listening  •  $sec s  •  $pending pending" else discard()
        },{ busy = true; render("Finishing…") },{ elapsed,auto,error ->
            if (valid(t)) {
                session = null
                ticks = elapsed
                busy = false
                paused = pausing && !auto && error == null
                if (!paused) ticks = 0
                render(error ?: when {
                    paused -> "Paused"
                    preview.length() == 0 -> "No speech detected"
                    else -> "Review before inserting"
                })
            } else discard()
        })
        session = run
        render("Listening…")
        run.start(setting(0,1,listOf(8,12,20)),setting(1,0,listOf(0,5,15,30,60,300)),
            setting(2,1,listOf(45,110,320)),ticks)
    }
    private fun end(forPause:Boolean) {
        pausing = forPause
        busy = true
        session?.stop()
        render("Finishing…")
    }
    private fun commit() {
        val c = currentInputConnection
        if (c == null || !gate.valid(ticket,c,type())) { discard(); return }
        if (!ready || session != null || preview.length()==0) return
        val t = ticket
        val accepted = try { c.commitText(preview.text.toString(),1) } catch (_:RuntimeException) { false }
        if (ticket != t) return
        if (!valid(t)) { discard(); return }
        if (accepted) clearDraft()
        render(if (accepted) "Inserted" else "Insert failed • Check field")
    }
    override fun onFinishInputView(finishingInput:Boolean) { discard(); super.onFinishInputView(finishingInput) }
    override fun onFinishInput() { discard(); super.onFinishInput() }
    override fun onWindowHidden() { discard(); super.onWindowHidden() }
    override fun onDestroy() { discard(); super.onDestroy() }
}
