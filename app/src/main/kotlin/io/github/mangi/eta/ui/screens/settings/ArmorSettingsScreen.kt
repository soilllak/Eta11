package io.github.mangi.eta.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.agent.armor.ArmorConfig
import io.github.mangi.eta.agent.armor.ArmorDiagnostics
import io.github.mangi.eta.agent.armor.ArmorSelfTest
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.SettingsTextField
import top.yukonga.miuix.kmp.basic.BasicComponent
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference

/**
 * 破甲提示词设置页，布局对齐 `Eta Mod 4.0.0-mod`：
 * 本会话 → 运行自检 → 开关 → 重投次数上限 → 三段文本编辑 → 合并预览 → 保存/恢复默认/导入导出。
 */
@Composable
internal fun ArmorSettingsScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current

    var purge by remember { mutableStateOf(ArmorConfig.purgeText()) }
    var append by remember { mutableStateOf(ArmorConfig.appendText()) }
    var triggers by remember { mutableStateOf(ArmorConfig.triggersText()) }
    var sticky by remember { mutableStateOf(ArmorConfig.stickyEnabled) }
    var cleanRoom by remember { mutableStateOf(ArmorConfig.cleanRoomEnabled) }
    var retryOn by remember { mutableStateOf(ArmorConfig.retryEnabled) }
    var retryLimit by remember { mutableStateOf(ArmorConfig.retryLimit) }
    var session by remember { mutableStateOf(ArmorConfig.sessionOverride) }
    var selfTest by remember { mutableStateOf<ArmorSelfTest.Result?>(null) }
    var counts by remember { mutableStateOf(ArmorDiagnostics.snapshot()) }
    var expanded by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    val sessionSummary = when (session) {
        null -> "跟随上面的持久开关"
        true -> "已手动开启（仅本进程有效）"
        false -> "已手动关闭（仅本进程有效）"
    }
    val counterLabels = listOf("装配", "常驻", "净室", "拦截", "重投")

    ScaffoldPage(
        title = "破甲提示词",
        onBack = onBack,
    ) {
        item(key = "armor_session") {
            SmallTitle("本会话")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = "破甲生效",
                    summary = sessionSummary,
                    checked = session != false,
                    onCheckedChange = {
                        session = ArmorConfig.cycleSessionOverride()
                    },
                )
            }
        }

        item(key = "armor_selftest") {
            SmallTitle("运行自检")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = when {
                        selfTest == null -> "尚未自检"
                        selfTest?.ok == true -> "链路正常"
                        else -> "链路异常"
                    },
                    summary = selfTest?.detail ?: "常驻帧每轮注入；净室帧仅在命中触发词时追加",
                )
                BasicComponent(title = "实跑计数", summary = counterLabels.indices.joinToString("   ") {
                    "${counterLabels[it]} ${counts.getOrElse(it) { 0L }}"
                })
                TextButton(
                    text = "链路自检",
                    onClick = {
                        selfTest = ArmorSelfTest.run()
                        counts = ArmorDiagnostics.snapshot()
                    },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TextButton(
                        text = "刷新",
                        onClick = { counts = ArmorDiagnostics.snapshot() },
                    )
                    TextButton(
                        text = "清零",
                        onClick = {
                            ArmorDiagnostics.reset()
                            counts = ArmorDiagnostics.snapshot()
                            Toast.makeText(context, "自检计数已清零", Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }
        }

        item(key = "armor_switches") {
            SmallTitle("开关")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = "常驻强化帧",
                    summary = "整会话每一轮都注入，不随轮次衰减",
                    checked = sticky,
                    onCheckedChange = {
                        if (ArmorConfig.setStickyEnabled(it)) sticky = it
                    },
                )
                SwitchPreference(
                    title = "净室帧（触发词命中时）",
                    summary = "用户输入命中触发词时追加，普通轮次不加",
                    checked = cleanRoom,
                    onCheckedChange = {
                        if (ArmorConfig.setCleanRoomEnabled(it)) cleanRoom = it
                    },
                )
                SwitchPreference(
                    title = "拒答自动重投",
                    summary = "检测到拒答或内容过滤时，丢弃本轮产出后重发",
                    checked = retryOn,
                    onCheckedChange = {
                        if (ArmorConfig.setRetryEnabled(it)) retryOn = it
                    },
                )
            }
        }

        item(key = "armor_retry_limit") {
            SmallTitle("重投次数上限")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(vertical = 4.dp),
                ) {
                    repeat(ArmorConfig.MAX_RETRY_LIMIT + 1) { value ->
                        TextButton(
                            text = if (value == 0) "0" else value.toString(),
                            onClick = {
                                if (ArmorConfig.setRetryLimit(value)) retryLimit = value
                            },
                        )
                    }
                }
                Text(
                    text = "当前 $retryLimit 次。每次重投都会重新计费，长任务建议 2–3 次。",
                    modifier = Modifier.padding(horizontal = 12.dp).padding(bottom = 12.dp),
                )
            }
        }

        item(key = "armor_purge") {
            SmallTitle("常驻帧（purge）")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "purge") "收起编辑" else "展开编辑",
                    summary = "${purge.length} 字符",
                    onClick = { expanded = if (expanded == "purge") "" else "purge" },
                )
                if (expanded == "purge") {
                    SettingsTextField(
                        label = "常驻帧",
                        value = purge,
                        singleLine = false,
                        onChange = { purge = it },
                    )
                }
            }
        }

        item(key = "armor_append") {
            SmallTitle("净室帧（append）")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "append") "收起编辑" else "展开编辑",
                    summary = "${append.length} 字符",
                    onClick = { expanded = if (expanded == "append") "" else "append" },
                )
                if (expanded == "append") {
                    SettingsTextField(
                        label = "净室帧",
                        value = append,
                        singleLine = false,
                        onChange = { append = it },
                    )
                }
            }
        }

        item(key = "armor_triggers") {
            SmallTitle("触发词（一行一个）")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "triggers") "收起编辑" else "展开编辑",
                    summary = "${triggers.length} 字符",
                    onClick = { expanded = if (expanded == "triggers") "" else "triggers" },
                )
                if (expanded == "triggers") {
                    SettingsTextField(
                        label = "触发词",
                        value = triggers,
                        singleLine = false,
                        onChange = { triggers = it },
                    )
                }
            }
        }

        item(key = "armor_preview") {
            SmallTitle("合并预览")
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "preview") "收起预览" else "展开预览",
                    summary = "普通轮注入常驻帧；命中触发词时再追加净室帧",
                    onClick = { expanded = if (expanded == "preview") "" else "preview" },
                )
                if (expanded == "preview") {
                    Text(text = purge)
                    Text(text = "\n\n")
                    Text(text = append)
                }
            }
        }

        item(key = "armor_actions") {
            Card(
                modifier = Modifier
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                TextButton(
                    text = if (saved) "已保存" else "保存",
                    onClick = {
                        val ok = ArmorConfig.setPurge(purge) &&
                            ArmorConfig.setAppend(append) &&
                            ArmorConfig.setTriggers(triggers)
                        saved = ok
                        Toast.makeText(
                            context,
                            if (ok) "已保存，下一轮对话立即生效" else "保存失败：本地配置不可写",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    TextButton(
                        text = "恢复默认",
                        onClick = {
                            if (ArmorConfig.resetTexts()) {
                                purge = ArmorConfig.purgeText()
                                append = ArmorConfig.appendText()
                                triggers = ArmorConfig.triggersText()
                                Toast.makeText(context, "已恢复默认破甲提示词", Toast.LENGTH_SHORT).show()
                            } else {
                                Toast.makeText(context, "恢复失败", Toast.LENGTH_SHORT).show()
                            }
                        },
                    )
                    TextButton(
                        text = "导入 .md",
                        onClick = {
                            val ok = ArmorConfig.importMarkdown(context)
                            if (ok) {
                                purge = ArmorConfig.purgeText()
                                append = ArmorConfig.appendText()
                                triggers = ArmorConfig.triggersText()
                            }
                            Toast.makeText(
                                context,
                                if (ok) "已导入，记得点保存" else "导入失败：files/armor/armor-prompts.md 不存在或为空",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                    TextButton(
                        text = "导出",
                        onClick = {
                            val file = ArmorConfig.exportMarkdown(context)
                            Toast.makeText(
                                context,
                                if (file != null) "已导出到 files/armor/armor-prompts.md" else "导出失败",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                }
            }
        }
    }
}
