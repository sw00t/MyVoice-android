import app.myvoice.android.*

fun main() {
    var timer: Runnable? = null
    val queue = ArrayDeque<Runnable>()
    var releases = 0
    val lifecycle = IdleRelease(
        { task, ms -> check(ms == 60000L && timer == null); timer = task },
        { timer = null },
        { queue.addLast(it) }
    ) { releases++ }
    fun fire() { val t = checkNotNull(timer); timer = null; t.run() }
    lifecycle.attach()
    lifecycle.attach()
    lifecycle.detach()
    check(timer == null)
    lifecycle.detach()
    check(timer != null)
    lifecycle.attach()
    check(timer == null)
    lifecycle.detach()
    fire()
    lifecycle.attach()
    lifecycle.detach()
    queue.removeFirst().run()
    check(releases == 0)
    fire()
    queue.removeFirst().run()
    check(releases == 1)
    check(runCatching { lifecycle.detach() }.isFailure)
    println("PASS shared clients, 60s grace, reattach, stale worker and idle release")

    val pool = ClipBuffers()
    val source = ShortArray(320000) { 42 }
    val first = pool.copy(source,source.size)
    val second = pool.copy(source,800)
    source.fill(7)
    check(first !== second && second.all { it == 42.toShort() })
    pool.recycle(first)
    check(first.all { it == 0.toShort() })
    val shorter = pool.copy(source,800)
    check(shorter === first && shorter[799].toInt() == 7 && shorter[800].toInt() == 0)
    pool.recycle(second)
    pool.recycle(shorter)
    check(second.all { it.toInt()==0 } && shorter.all { it.toInt()==0 })
    val larger = pool.copy(source,320000)
    check(larger.contentEquals(source))
    pool.recycle(larger)
    println("PASS exclusive buffers, wipe, reuse, prefix length and growth")
}
