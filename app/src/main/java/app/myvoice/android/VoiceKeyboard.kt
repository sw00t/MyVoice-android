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
    private lateinit var header: LinearLayout
    private lateinit var sizes: LinearLayout
    private lateinit var sizeSlider: SeekBar
    private lateinit var sizeKey: Button
    private val sizing get() = sizes.visibility == View.VISIBLE
    private lateinit var status: TextView
    private lateinit var preview: TextView
    private lateinit var scroll: ScrollView
    private lateinit var record: Button
    private lateinit var pauseKey: ImageButton
    private val countdown = InsertCountdown()
    private val clock = object : Runnable {
        override fun run() {
            if (!countdown.active) return
            if (!valid(ticket) || !isInputViewShown || !panel.isShown) { discard(); return }
            val safe = ready && paused && !busy && session == null && preview.length()>0 &&
                !sizing && !sizeKey.isPressed && !record.isPressed && !clear.isPressed && !insert.isPressed &&
                prefs.getBoolean("auto_insert",true)
            when (val left = countdown.tick(ticket,android.os.SystemClock.elapsedRealtime(),safe)) {
                -1 -> holdDraft()
                0 -> commit()
                else -> {
                    insert.text = "Insert  ·  $left"
                    insert.contentDescription = "Inserting in $left seconds. Tap to cancel."
                    status.text = "Tap Insert to cancel"
                    main.postDelayed(this,1000L)
                }
            }
        }
    }
    private fun cancelTimer() {
        main.removeCallbacks(clock)
        countdown.cancel()
        insert.text = "Insert"
        insert.contentDescription = "Insert transcript"
    }
    private fun holdDraft() {
        cancelTimer()
        status.text = "Paused  •  Review draft"
    }
    override fun onUpdateSelection(oldSelStart:Int,oldSelEnd:Int,newSelStart:Int,newSelEnd:Int,
                                   candidatesStart:Int,candidatesEnd:Int) {
        super.onUpdateSelection(oldSelStart,oldSelEnd,newSelStart,newSelEnd,candidatesStart,candidatesEnd)
        if (countdown.active && (oldSelStart != newSelStart || oldSelEnd != newSelEnd)) holdDraft()
    }
    private lateinit var switcher: ImageButton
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
    private fun previousKeyboard() = try {
        switchToPreviousInputMethod()
    } catch (_:RuntimeException) { false }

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
        fun key(parent:LinearLayout,title:String, heightDp:Int, widthDp:Int, fill:Int, ink:Int,
                click:()->Unit) = Button(this).apply {
            val center = widthDp == 74
            val target = maxOf(49,heightDp)
            val pad = (dp(target)-dp(heightDp))/2
            val face = android.graphics.drawable.GradientDrawable().apply {
                shape = android.graphics.drawable.GradientDrawable.RECTANGLE
                cornerRadius = if (center) dp(8).toFloat() else dp(heightDp)/2f
                setColor(fill)
            }
            val ripple = android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x36FFFFFF),face,null)
            stateListAnimator = null
            elevation = 0f
            backgroundTintList = null
            background = android.graphics.drawable.InsetDrawable(ripple,0,pad,0,dp(target)-dp(heightDp)-pad)
            minWidth = 0
            minHeight = 0
            minimumWidth = 0
            minimumHeight = 0
            setPadding(0,0,0,0)
            gravity = Gravity.CENTER
            includeFontPadding = false
            text = title
            textSize = if (center) 15f else if (heightDp==30) 12f else 14f
            isAllCaps = false
            setSingleLine(true)
            setTextColor(ink)
            setTypeface(android.graphics.Typeface.create("sans-serif-medium",0))
            setOnClickListener { click() }
            val params = if (widthDp==0) LinearLayout.LayoutParams(0,dp(target),1f)
                         else LinearLayout.LayoutParams(dp(widthDp),dp(target))
            if (center) params.setMargins(dp(16),0,dp(16),0)
            parent.addView(this,params)
        }
        val top = row()
        header = top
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
        val dark = Color.rgb(29,35,35)
        sizeKey = key(top,"Aa",30,48,dark,mint) {
            if (countdown.active) holdDraft()
            showSizes(true)
        }.apply {
            textSize = 15f
            contentDescription = "Adjust keyboard transcript size"
            (layoutParams as LinearLayout.LayoutParams).marginEnd = dp(6)
            setOnTouchListener { _, event ->
                if (event.actionMasked == MotionEvent.ACTION_DOWN && countdown.active) holdDraft()
                false
            }
        }
        switcher = ImageButton(this).apply {
            val face = android.graphics.drawable.GradientDrawable().apply {
                cornerRadius = dp(15).toFloat()
                setColor(dark)
            }
            val ripple = android.graphics.drawable.RippleDrawable(
                ColorStateList.valueOf(0x36FFFFFF),face,null)
            val inset = (dp(49)-dp(30))/2
            backgroundTintList = null
            background = android.graphics.drawable.InsetDrawable(ripple,0,inset,0,dp(49)-dp(30)-inset)
            setPadding(0,0,0,0)
            imageTintList = null
            scaleType = ImageView.ScaleType.CENTER
            setImageResource(KEYBOARD_ART)
            contentDescription = "Previous keyboard. Hold for keyboard list."
            setOnClickListener {
                if (!previousKeyboard()) picker()
            }
            setOnLongClickListener { picker(); true }
            top.addView(this,LinearLayout.LayoutParams(dp(58),dp(49)))
        }
        // Swap the header in place so the draft and recording controls stay put.
        sizes = row().apply { visibility = View.GONE }
        val value = TextView(this).apply {
            setTextColor(mint)
            textSize = 13f
            gravity = Gravity.CENTER
            sizes.addView(this,LinearLayout.LayoutParams(dp(52),dp(49)))
        }
        sizeSlider = SeekBar(this).apply {
            min = TextScale.MIN
            max = TextScale.MAX
            isSaveEnabled = false
            contentDescription = "Keyboard transcript size in scaled pixels"
            thumbTintList = ColorStateList.valueOf(mint)
            progressTintList = thumbTintList
            sizes.addView(this,LinearLayout.LayoutParams(0,dp(49),1f))
        }
        key(sizes,"Done",30,66,dark,mint) { showSizes(false) }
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
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(dp(18),0,dp(18),0)
            setTypeface(android.graphics.Typeface.DEFAULT,android.graphics.Typeface.ITALIC)
            setTextColor(Color.rgb(141,148,150))
        }
        field.addView(guide,FrameLayout.LayoutParams(-1,-1))
        panel.addView(field,LinearLayout.LayoutParams(-1,dp(125)))
        fun applySize(sp:Int) {
            val atEnd = !scroll.canScrollVertically(1)
            preview.textSize = sp.toFloat()
            value.text = "$sp sp"
            if (sizing) guide.textSize = sp.toFloat()
            if (atEnd && preview.length() > 0) scroll.post { scroll.fullScroll(View.FOCUS_DOWN) }
        }
        sizeSlider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar:SeekBar, sp:Int, fromUser:Boolean) {
                applySize(sp)
                if (fromUser) prefs.edit().putInt("keyboard_sp",sp).apply()
            }
            override fun onStartTrackingTouch(bar:SeekBar) {}
            override fun onStopTrackingTouch(bar:SeekBar) {}
        })
        applySize(sizeSlider.progress)
        val bar = row().apply { setPadding(dp(6),dp(10),dp(6),dp(2)) }
        clear = key(bar,"Clear",25,0,Color.rgb(39,43,48),Color.WHITE) {
            clearDraft()
            render("Ready")
        }
        record = key(bar,"Record",29,74,Color.rgb(211,36,57),Color.WHITE) {
            if (session == null) start()
        }
        // Independent native image key. The orange face and bars are a single vector.
        pauseKey = ImageButton(this).apply {
            background = null
            imageTintList = null
            setPadding(0,0,0,0)
            scaleType = ImageView.ScaleType.CENTER
            setImageResource(PAUSE_ART)
            contentDescription = "Pause recording"
            visibility = View.GONE
            setOnClickListener { if (session != null && !busy) end() }
            bar.addView(this,LinearLayout.LayoutParams(dp(74),dp(49)).apply {
                setMargins(dp(16),0,dp(16),0)
            })
        }
        insert = key(bar,"Insert",25,0,mint,Color.BLACK) {
            if (countdown.active) holdDraft() else commit()
        }
        // Cancel on touch-down so a press spanning the deadline cannot commit on release.
        var cancelling = false
        insert.setOnTouchListener { _,event ->
            if (event.actionMasked == MotionEvent.ACTION_DOWN) {
                cancelling = countdown.active
                if (cancelling) holdDraft()
            }
            val consume = cancelling
            if (event.actionMasked == MotionEvent.ACTION_UP || event.actionMasked == MotionEvent.ACTION_CANCEL)
                cancelling = false
            consume
        }
        render("MyVoice")
        showSizes(false)
        return panel
    }
    private fun showSizes(open:Boolean) {
        header.visibility = if (open) View.GONE else View.VISIBLE
        sizes.visibility = if (open) View.VISIBLE else View.GONE
        guide.textSize = if (open) sizeSlider.progress.toFloat() else 13f
        guide.text = when {
            open -> "Your transcript will look this size."
            prefs.getBoolean("auto_insert",true) -> "Tap pause to insert after 3 seconds."
            else -> "Review here. Insert sends text to the active field."
        }
    }
    private fun clearDraft() {
        showSizes(false)
        cancelTimer()
        preview.text = ""
        guide.visibility = View.VISIBLE
        paused = false
        ticks = 0
    }
    private fun render(message:String) {
        status.text = message
        val ui = VoiceControls(session != null,busy,ready,paused,preview.length()>0)
        panel.keepScreenOn = ui.recording
        record.visibility = if (ui.recording) View.GONE else View.VISIBLE
        pauseKey.visibility = if (ui.recording) View.VISIBLE else View.GONE
        record.contentDescription = if (paused) "Resume recording" else "Record"
        record.isEnabled = !ui.recording && ui.canRecord
        pauseKey.isEnabled = ui.recording && ui.canRecord
        pauseKey.alpha = if (busy) 0.48f else 1f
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
        sizeSlider.progress = TextScale.keyboard(
            prefs.getInt("transcript_sp",TextScale.DEFAULT),
            if (prefs.contains("keyboard_sp")) prefs.getInt("keyboard_sp",TextScale.DEFAULT) else null)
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
        cancelTimer()
        fun setting(i:Int, fallback:Int, values:List<Int>) =
            values[prefs.getInt("option_$i",fallback).coerceIn(0,values.lastIndex)]
        paused = false
        pausing = false
        val formatter = Paragraphs(setting(3,0,Paragraphs.choices),prefs.getBoolean("sentence_only",false))
        val run = Recording({ words,overlap,gap ->
            if (valid(t)) {
                val part = formatter.append(preview.text.takeLast(300).toString(),words,overlap,gap)
                if (part.isNotBlank()) {
                    guide.visibility = View.GONE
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
                countdown.arm(t,android.os.SystemClock.elapsedRealtime(),
                    prefs.getBoolean("auto_insert",true) && !sizing && !sizeKey.isPressed,paused,preview.length()>0)
                if (countdown.active) clock.run()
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
        cancelTimer()
        val c = currentInputConnection
        if (c == null || !gate.valid(ticket,c,type())) { discard(); return }
        if (!ready || session != null || preview.length()==0) return
        val t = ticket
        val accepted = try { c.commitText(preview.text.toString(),1) } catch (_:RuntimeException) { false }
        if (ticket != t) return
        if (!valid(t)) { discard(); return }
        finishInsert(accepted, prefs.getBoolean("auto_return",true),
            onFailure = { render("Insert failed • Check field") },
            onSuccess = { clearDraft(); render("Inserted") },
            canReturn = { valid(t) && isInputViewShown && panel.isShown },
            switchBack = { previousKeyboard() })
    }
    override fun onFinishInputView(finishingInput:Boolean) { discard(); super.onFinishInputView(finishingInput) }
    override fun onFinishInput() { discard(); super.onFinishInput() }
    override fun onWindowHidden() { discard(); super.onWindowHidden() }
    override fun onDestroy() { discard(); super.onDestroy() }
}
