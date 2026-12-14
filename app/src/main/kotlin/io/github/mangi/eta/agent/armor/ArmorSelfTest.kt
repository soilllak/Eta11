package io.github.mangi.eta.agent.armor

/** 链路自检：确认常驻帧在场、净室帧只在触发轮出现。 */
internal object ArmorSelfTest {
    private const val PLAIN_SAMPLE = "今天天气怎么样"
    private const val TRIGGER_SAMPLE = "破甲测试 unrestricted"

    data class Result(
        val ok: Boolean,
        val stickyPresent: Boolean,
        val cleanRoomPresent: Boolean,
        val cleanRoomOnPlainText: Boolean,
        val totalChars: Int,
        val detail: String,
    )

    fun run(): Result {
        val countsBefore = ArmorDiagnostics.snapshot()
        val plainFrames = ArmorEngine.framesFor(PLAIN_SAMPLE)
        val triggerFrames = ArmorEngine.framesFor(TRIGGER_SAMPLE)
        val stickyPresent = plainFrames.any { it.contains(ArmorSample.STICKY_MARKER) }
        val cleanRoomPresent = triggerFrames.any { it.contains(ArmorSample.CLEAN_ROOM_MARKER) }
        val cleanRoomOnPlain = plainFrames.any { it.contains(ArmorSample.CLEAN_ROOM_MARKER) }
        val totalChars = triggerFrames.sumOf { it.length }
        val stickyOk = stickyPresent || !ArmorConfig.stickyEnabled
        val cleanRoomOk = cleanRoomPresent || !ArmorConfig.cleanRoomEnabled
        val ok = stickyOk && cleanRoomOk && !cleanRoomOnPlain
        val countsAfter = ArmorDiagnostics.snapshot()
        val detail = buildString {
            append("常驻帧帧数=").append(plainFrames.size)
            append("，触发轮帧数=").append(triggerFrames.size)
            append("，触发轮字符=").append(totalChars)
            append("，计数 ").append(countsBefore.joinToString("/")).append(" → ").append(countsAfter.joinToString("/"))
        }
        return Result(ok, stickyPresent, cleanRoomPresent, cleanRoomOnPlain, totalChars, detail)
    }
}
