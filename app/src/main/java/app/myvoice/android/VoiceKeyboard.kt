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
    private lateinit var switcher: Button
    private lateinit var guide: TextView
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
        fun key(parent:LinearLayout,title:String, height:Int, width:Int, fill:Int, ink:Int,
                click:()->Unit) = Button(this).apply {
            val circle = height == 74
            val target = maxOf(49,height)
            val pad = (dp(target)-dp(height))/2
            val face = android.graphics.drawable.GradientDrawable().apply {
                shape = if (circle) android.graphics.drawable.GradientDrawable.OVAL
                        else android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = dp(height)/2f
                setColor(fill)
            }
            val ripple = android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x36FFFFFF),face,null)
            stateListAnimator = null
            elevation = 0f
            backgroundTintList = null
            background = android.graphics.drawable.InsetDrawable(ripple,0,pad,0,dp(target)-dp(height)-pad)
            minWidth = 0
            minHeight = 0
            minimumWidth = 0
            minimumHeight = 0
            setPadding(0,0,0,0)
            gravity = Gravity.CENTER
            includeFontPadding = false
            text = title
            textSize = if (circle) 15f else if (height==30) 12f else 14f
            isAllCaps = false
            setSingleLine(true)
            setTextColor(ink)
            setTypeface(android.graphics.Typeface.create("sans-serif-medium",0))
            setOnClickListener { click() }
            val params = if (width==0) LinearLayout.LayoutParams(0,dp(target),1f)
                         else LinearLayout.LayoutParams(dp(width),dp(target))
            if (circle) params.setMargins(dp(16),0,dp(16),0)
            parent.addView(this,params)
        }
        val top = row()
        TextView(this).apply {
            text = "●  OFFLINE"
            textSize = 10f
            letterSpacing = 0.06f
            setTextColor(Color.rgb(122,179,160))
            setPadding(dp(3),0,dp(12),0)
            top.addView(this)
        }
        status = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(191,203,200))
            top.addView(this,LinearLayout.LayoutParams(0,-2,1f))
        }
        fun picker() {
            getSystemService(InputMethodManager::class.java).showInputMethodPicker()
        }
        switcher = key(top,"Keyboards",30,84,Color.rgb(29,35,35),Color.LTGRAY) {
            val switched = try { switchToPreviousInputMethod() } catch (_:RuntimeException) { false }
            if (!switched) picker()
        }
        switcher.contentDescription = "Previous keyboard. Hold for keyboard list."
        switcher.setOnLongClickListener { picker(); true }
        val field = FrameLayout(this).apply {
            background = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(14).toFloat()
                setColor(Color.rgb(12,15,16))
            }
        }
        preview = TextView(this).apply {
            isSaveEnabled = false
            setTextColor(Color.WHITE)
            setPadding(dp(12),dp(9),dp(12),dp(9))
        }
        scroll = ScrollView(this).apply { addView(preview) }
        field.addView(scroll,FrameLayout.LayoutParams(-1,-1))
        guide = TextView(this).apply {
            text = "Review here. Insert sends text to the active field."
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(18),0,dp(18),0)
            setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.ITALIC)
            setTextColor(Color.rgb(141,148,150))
        }
        field.addView(guide,FrameLayout.LayoutParams(-1,-1))
        panel.addView(field,LinearLayout.LayoutParams(-1,dp(100)))
        val bar = row().apply { setPadding(dp(6),dp(10),dp(6),dp(2)) }
        clear = key(bar,"Clear",25,0,Color.rgb(39,43,48),Color.WHITE) {
            clearDraft()
            render("Ready")
        }
        record = key(bar,"Record",74,74,Color.rgb(211,36,57),Color.WHITE) {
            if (session != null) end() else start()
        }
        insert = key(bar,"Insert",25,0,mint,Color.BLACK) { commit() }
        render("MyVoice")
        return panel
    }
    private fun clearDraft() {
        preview.text = ""
        guide.visibility = View.VISIBLE
        paused = false
        ticks = 0
    }
    private fun render(message:String) {
        status.text = message
        val ui = VoiceControls(session != null,busy,ready,paused,preview.length()>0)
        panel.keepScreenOn = ui.recording
        record.text = ui.centerLabel
        record.contentDescription = if (paused) "Resume recording" else ui.centerLabel
        record.isEnabled = ui.canRecord
        clear.isEnabled = ui.canClear
        insert.isEnabled = ui.canInsert
        switcher.isEnabled = ui.canSwitch
        for (button in listOf(record,clear,insert,switcher))
            button.alpha = if (button.isEnabled) 1f else 0.48f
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
        render("Loading…")
        AudioCore.worker.execute {
            val ok = try { AudioCore.prepare(file); true } catch (_:Exception) { false }
            main.post {
                if (valid(t)) {
                    ready = ok
                    render(if (ok) "Ready" else "Check model in MyVoice")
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
                    guide.visibility = View.GONE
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
                    paused -> "Paused  •  Record to resume"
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
    private fun end() {
        pausing = true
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
