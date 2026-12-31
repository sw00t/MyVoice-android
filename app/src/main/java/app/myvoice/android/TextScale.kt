package app.myvoice.android

object TextScale {
    const val MIN = 6
    const val MAX = 16
    const val DEFAULT = 12
    fun clamp(value:Int) = value.coerceIn(MIN,MAX)
}
