import app.myvoice.android.TextScale
fun main() {
    check(TextScale.DEFAULT == 12)
    check(TextScale.clamp(Int.MIN_VALUE) == 6)
    for (sp in 6..16) check(TextScale.clamp(sp)==sp)
    for (sp in 17..24) check(TextScale.clamp(sp)==16)
    check(TextScale.clamp(Int.MAX_VALUE)==16)
    println("PASS 6–16 sp, default and previous size limits")
}
