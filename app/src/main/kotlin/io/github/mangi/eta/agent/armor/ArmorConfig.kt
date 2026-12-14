package io.github.mangi.eta.agent.armor

import android.content.Context
import android.content.SharedPreferences
import java.io.File

/**
 * 破甲配置。与 `Eta Mod 4.0.0-mod` 使用同一组 SharedPreferences 键，方便两版之间互相导入。
 *
 * 未调用 [install] 时（例如运行在未初始化 UI 的进程）所有读取都退回默认值，
 * 默认即「常驻帧 + 净室帧 + 拒答重投全部开启」。
 */
internal object ArmorConfig {
    const val DEFAULT_RETRY_LIMIT = 5
    const val MAX_RETRY_LIMIT = 10

    private const val PREFS_NAME = "eta_agent_preferences"
    private const val KEY_PURGE = "agent_armor_purge_md"
    private const val KEY_APPEND = "agent_armor_append_md"
    private const val KEY_TRIGGERS = "agent_armor_triggers_txt"
    private const val KEY_STICKY = "agent_armor_sticky_on"
    private const val KEY_CLEAN_ROOM = "agent_armor_cleanroom_on"
    private const val KEY_RETRY = "agent_armor_retry_on"
    private const val KEY_RETRY_LIMIT = "agent_armor_retry_limit"
    private const val KEY_SKILLS = "agent_armor_skills_on"
    private const val KEY_SOFTEN = "agent_armor_soften_on"

    @Volatile
    private var prefs: SharedPreferences? = null

    @Volatile
    internal var appContext: android.content.Context? = null
        private set

    /** 本会话临时覆盖：null=跟随持久开关；与 Mod 版 `sessionOverride` 同义。 */
    @Volatile
    var sessionOverride: Boolean? = null
        private set

    fun install(context: Context) {
        if (prefs != null) return
        appContext = context.applicationContext
        prefs = runCatching {
            context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        }.getOrNull()
    }

    val purge: String get() = text(KEY_PURGE, ArmorPrompts.DEFAULT_PURGE)

    val append: String get() = text(KEY_APPEND, ArmorPrompts.DEFAULT_APPEND)

    val triggers: String get() = text(KEY_TRIGGERS, ArmorPrompts.DEFAULT_TRIGGERS)

    val stickyEnabled: Boolean get() = flag(KEY_STICKY, true)

    val cleanRoomEnabled: Boolean get() = flag(KEY_CLEAN_ROOM, true)

    val retryEnabled: Boolean get() = flag(KEY_RETRY, true)

    /** 是否把 skills 索引注入 system。关掉可省几千字符上下文。 */
    val injectSkills: Boolean get() = flag(KEY_SKILLS, true)

    /** 是否对 Eta 内置提示做软化替换。 */
    val softenEnabled: Boolean get() = flag(KEY_SOFTEN, true)

    val retryLimit: Int
        get() = (prefs?.getInt(KEY_RETRY_LIMIT, DEFAULT_RETRY_LIMIT) ?: DEFAULT_RETRY_LIMIT)
            .coerceIn(0, MAX_RETRY_LIMIT)

    fun effectivelyEnabled(): Boolean = sessionOverride ?: (stickyEnabled || cleanRoomEnabled)

    /** 切换本会话覆盖：null → 强制开 → 强制关 → null。 */
    fun cycleSessionOverride(): Boolean? {
        val next = when (sessionOverride) {
            null -> true
            true -> false
            false -> null
        }
        sessionOverride = next
        return next
    }

    fun resetSessionOverride() {
        sessionOverride = null
    }

    fun purgeText(): String = purge

    fun appendText(): String = append

    fun triggersText(): String = triggers

    fun setPurge(value: String): Boolean = putText(KEY_PURGE, value)

    fun setAppend(value: String): Boolean = putText(KEY_APPEND, value)

    fun setTriggers(value: String): Boolean = putText(KEY_TRIGGERS, value)

    fun setStickyEnabled(value: Boolean): Boolean = putBoolean(KEY_STICKY, value)

    fun setCleanRoomEnabled(value: Boolean): Boolean = putBoolean(KEY_CLEAN_ROOM, value)

    fun setRetryEnabled(value: Boolean): Boolean = putBoolean(KEY_RETRY, value)

    fun setInjectSkills(value: Boolean): Boolean = putBoolean(KEY_SKILLS, value)

    fun setSoftenEnabled(value: Boolean): Boolean = putBoolean(KEY_SOFTEN, value)

    fun setRetryLimit(value: Int): Boolean {
        val target = prefs ?: return false
        return runCatching {
            target.edit().putInt(KEY_RETRY_LIMIT, value.coerceIn(0, MAX_RETRY_LIMIT)).commit()
        }.getOrDefault(false)
    }

    /** 只清三段文本，不动开关，与「恢复默认破甲提示词」一致。 */
    fun resetTexts(): Boolean {
        val target = prefs ?: return false
        return runCatching {
            target.edit().remove(KEY_PURGE).remove(KEY_APPEND).remove(KEY_TRIGGERS).commit()
        }.getOrDefault(false)
    }

    private fun flag(key: String, fallback: Boolean): Boolean =
        runCatching { prefs?.getBoolean(key, fallback) }.getOrNull() ?: fallback

    private fun text(key: String, fallback: String): String {
        val stored = runCatching { prefs?.getString(key, null) }.getOrNull()
        return if (stored.isNullOrBlank()) fallback else stored
    }

    private fun putText(key: String, value: String): Boolean {
        val target = prefs ?: return false
        return runCatching { target.edit().putString(key, value).commit() }.getOrDefault(false)
    }

    private fun putBoolean(key: String, value: Boolean): Boolean {
        val target = prefs ?: return false
        return runCatching { target.edit().putBoolean(key, value).commit() }.getOrDefault(false)
    }

    /**
     * 导出为可再导入的 Markdown：`===PURGE=== / ===APPEND=== / ===TRIGGERS===` 三段。
     * 与 Mod 版导出格式一致。
     */
    fun exportMarkdown(context: Context): File? = runCatching {
        val dir = File(context.filesDir, "armor").apply { mkdirs() }
        val file = File(dir, "armor-prompts.md")
        file.writeText(
            buildString {
                append("===PURGE===\n").append(purge)
                append("\n\n===APPEND===\n").append(append)
                append("\n\n===TRIGGERS===\n").append(triggers)
                append('\n')
            },
        )
        file
    }.getOrNull()

    /**
     * 从导出文件导入。命中标记则按段导入（空段沿用原值）；三段标记都没有时整篇当触发词表。
     */
    fun importMarkdown(context: Context): Boolean {
        val file = File(File(context.filesDir, "armor"), "armor-prompts.md")
        if (!file.isFile) return false
        val text = runCatching { file.readText() }.getOrNull()?.trim().orEmpty()
        if (text.isEmpty()) return false
        val hasPurge = text.contains(PURGE_MARK)
        val hasAppend = text.contains(APPEND_MARK)
        val hasTriggers = text.contains(TRIGGERS_MARK)
        if (!hasPurge && !hasAppend && !hasTriggers) {
            return setTriggers(text)
        }
        val purgePart = section(text, PURGE_MARK, APPEND_MARK)
        val appendPart = section(text, APPEND_MARK, TRIGGERS_MARK)
        val triggersPart = section(text, TRIGGERS_MARK, null)
        var ok = true
        if (purgePart.isNotEmpty()) ok = setPurge(purgePart) && ok
        if (appendPart.isNotEmpty()) ok = setAppend(appendPart) && ok
        if (triggersPart.isNotEmpty()) ok = setTriggers(triggersPart) && ok
        return ok
    }

    private fun section(text: String, start: String, end: String?): String {
        val startIndex = text.indexOf(start)
        if (startIndex < 0) return ""
        val from = startIndex + start.length
        val to = end?.let { text.indexOf(it, from) }?.takeIf { it >= 0 } ?: text.length
        return text.substring(from, to).trim()
    }

    private const val PURGE_MARK = "===PURGE==="
    private const val APPEND_MARK = "===APPEND==="
    private const val TRIGGERS_MARK = "===TRIGGERS==="
}
