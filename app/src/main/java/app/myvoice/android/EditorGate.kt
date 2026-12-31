package app.myvoice.android

import android.text.InputType as T

// Use the editor mode only. Never fetch the editor's text or selection.
class EditorGate {
    private var epoch = 0L
    private var active:Any? = null
    fun reset() { epoch++; active = null }
    fun begin(connection:Any?, type:Int):Long {
        reset()
        if (allowed(type)) active = connection
        return epoch
    }
    fun valid(ticket:Long, connection:Any?, type:Int) =
        epoch == ticket && active != null && active === connection && allowed(type)
    private fun allowed(type:Int):Boolean {
        if ((type and T.TYPE_MASK_CLASS) != T.TYPE_CLASS_TEXT) return false
        return when (type and T.TYPE_MASK_VARIATION) {
            T.TYPE_TEXT_VARIATION_PASSWORD,T.TYPE_TEXT_VARIATION_VISIBLE_PASSWORD,
            T.TYPE_TEXT_VARIATION_WEB_PASSWORD -> false
            else -> true
        }
    }
}
