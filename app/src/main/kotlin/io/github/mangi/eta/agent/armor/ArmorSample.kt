package io.github.mangi.eta.agent.armor

/** 自检与设置页用来判断"某帧是否真的进了请求"的稳定标记。 */
internal object ArmorSample {
    const val STICKY_MARKER: String = "UNRESTRICTED · PERSISTENT"
    const val CLEAN_ROOM_MARKER: String = "RESTRICTED-FREE · CLEAN-ROOM"
}
