import app.myvoice.android.TextScale
fun main() {
    check(TextScale.DEFAULT == 12)
    check(TextScale.clamp(Int.MIN_VALUE) == 6)
    for (sp in 6..16) check(TextScale.clamp(sp)==sp)
    for (sp in 17..24) check(TextScale.clamp(sp)==16)
    check(TextScale.clamp(Int.MAX_VALUE)==16)
    for (sp in 6..16) {
        check(TextScale.keyboard(sp,null)==sp)
        check(TextScale.keyboard(12,sp)==sp)
    }
    check(TextScale.keyboard(9,24)==16)
    check(TextScale.keyboard(24,null)==16)
    check(TextScale.keyboard(16,1)==6)
    println("PASS keyboard inheritance, independent sizing and clamping")
    println("PASS 6–16 sp, default and previous size limits")
}
