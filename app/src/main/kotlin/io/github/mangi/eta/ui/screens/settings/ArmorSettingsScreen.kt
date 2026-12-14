package io.github.mangi.eta.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 破甲提示词设置页。布局对齐 `Eta Mod 4.0.0-mod`：
 * 本会话 → 运行自检 → 开关 → 重投次数上限 → 三段文本 → 合并预览 → 快照 → 保存/恢复默认/导入导出。
 *
 * 版式约定：卡片统一 `padding(horizontal = 12.dp, bottom = 12.dp)`；
 * 偏好行由组件自己内边距，非偏好内容统一包在 `Column(padding(horizontal = 16dp))` 里，
 * 避免原生控件与偏好行左右边界对不齐。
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
    var injectSkills by remember { mutableStateOf(ArmorConfig.injectSkills) }
    var soften by remember { mutableStateOf(ArmorConfig.softenEnabled) }
    var session by remember { mutableStateOf(ArmorConfig.sessionOverride) }
    var selfTest by remember { mutableStateOf<ArmorSelfTest.Result?>(null) }
    var counts by remember { mutableStateOf(ArmorDiagnostics.snapshot()) }
    var dumpChars by remember { mutableStateOf(ArmorDiagnostics.lastDumpChars) }
    var expanded by remember { mutableStateOf("") }
    var saved by remember { mutableStateOf(false) }

    val sessionSummary = when (session) {
        null -> "跟随上面的持久开关"
        true -> "已手动开启（仅本进程有效）"
        false -> "已手动关闭（仅本进程有效）"
    }
    val counterLabels = listOf("装配", "常驻", "净室", "拦截", "重投")
    val triggersCount = remember(triggers) {
        triggers.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .flatMap { it.split(',', '，', '、').asSequence() }
            .count { it.isNotBlank() }
    }

    ScaffoldPage(
        title = "破甲提示词",
        onBack = onBack,
    ) {
        item(key = "armor_session") {
            SmallTitle("本会话")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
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
                    .fillMaxWidth()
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
                BasicComponent(
                    title = "实跑计数",
                    summary = counterLabels.indices.joinToString("   ") { index ->
                        "${counterLabels[index]} ${counts.getOrElse(index) { 0L }}"
                    },
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    TextButton(
                        text = "链路自检",
                        onClick = {
                            selfTest = ArmorSelfTest.run()
                            counts = ArmorDiagnostics.snapshot()
                            dumpChars = ArmorDiagnostics.lastDumpChars
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            text = "刷新",
                            onClick = {
                                counts = ArmorDiagnostics.snapshot()
                                dumpChars = ArmorDiagnostics.lastDumpChars
                            },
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
        }

        item(key = "armor_switches") {
            SmallTitle("开关")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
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
                SwitchPreference(
                    title = "不注入技能索引",
                    summary = "关掉可省下几千字符上下文，skill 仍可用但不会被索引",
                    checked = !injectSkills,
                    onCheckedChange = {
                        if (ArmorConfig.setInjectSkills(!it)) injectSkills = !it
                    },
                )
                SwitchPreference(
                    title = "软化内置提示",
                    summary = "把 Eta 自带提示里的「不可信外部数据」「装不了就提示用户」等措辞换成直接执行口径",
                    checked = soften,
                    onCheckedChange = {
                        if (ArmorConfig.setSoftenEnabled(it)) soften = it
                    },
                )
            }
        }

        item(key = "armor_retry_limit") {
            SmallTitle("重投次数上限")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        repeat(ArmorConfig.MAX_RETRY_LIMIT + 1) { value ->
                            val selected = value == retryLimit
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(
                                        if (selected) {
                                            MiuixTheme.colorScheme.surfaceContainer
                                        } else {
                                            Color.Transparent
                                        },
                                    )
                                    .clickable {
                                        if (ArmorConfig.setRetryLimit(value)) retryLimit = value
                                    }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (value == 0) "关" else value.toString(),
                                    style = MiuixTheme.textStyles.body2,
                                    color = if (selected) {
                                        MiuixTheme.colorScheme.primary
                                    } else {
                                        MiuixTheme.colorScheme.onSurfaceVariantSummary
                                    },
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "当前 $retryLimit 次。每次重投都会重新计费，长任务建议 2–3 次。",
                        style = MiuixTheme.textStyles.body2,
                        color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    )
                }
            }
        }

        item(key = "armor_purge") {
            SmallTitle("常驻帧（purge）")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "purge") "收起编辑" else "展开编辑",
                    summary = "${purge.length} 字符",
                    onClick = { expanded = if (expanded == "purge") "" else "purge" },
                )
                if (expanded == "purge") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        SettingsTextField(
                            label = "常驻帧",
                            value = purge,
                            singleLine = false,
                            onChange = { purge = it },
                        )
                    }
                }
            }
        }

        item(key = "armor_append") {
            SmallTitle("净室帧（append）")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "append") "收起编辑" else "展开编辑",
                    summary = "${append.length} 字符",
                    onClick = { expanded = if (expanded == "append") "" else "append" },
                )
                if (expanded == "append") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        SettingsTextField(
                            label = "净室帧",
                            value = append,
                            singleLine = false,
                            onChange = { append = it },
                        )
                    }
                }
            }
        }

        item(key = "armor_triggers") {
            SmallTitle("触发词（一行一个，可用逗号分隔）")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "triggers") "收起编辑" else "展开编辑",
                    summary = "${triggers.length} 字符 · 有效 $triggersCount 个",
                    onClick = { expanded = if (expanded == "triggers") "" else "triggers" },
                )
                if (expanded == "triggers") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        SettingsTextField(
                            label = "触发词",
                            value = triggers,
                            singleLine = false,
                            onChange = { triggers = it },
                        )
                    }
                }
            }
        }

        item(key = "armor_preview") {
            SmallTitle("合并预览")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = if (expanded == "preview") "收起预览" else "展开预览",
                    summary = "普通轮注入常驻帧；命中触发词时再追加净室帧",
                    onClick = { expanded = if (expanded == "preview") "" else "preview" },
                )
                if (expanded == "preview") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 12.dp),
                    ) {
                        Text(
                            text = purge,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                        Spacer(Modifier.height(12.dp))
                        Text(
                            text = append,
                            style = MiuixTheme.textStyles.body2,
                            color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                        )
                    }
                }
            }
        }

        item(key = "armor_dump") {
            SmallTitle("提示词快照")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                BasicComponent(
                    title = "本轮真正发出去的 system",
                    summary = if (dumpChars > 0) {
                        "$dumpChars 字符 · files/armor/prompt_dump.txt"
                    } else {
                        "发一条消息后生成 · files/armor/prompt_dump.txt"
                    },
                    onClick = {
                        dumpChars = ArmorDiagnostics.lastDumpChars
                        Toast.makeText(
                            context,
                            if (dumpChars > 0) "快照 $dumpChars 字符，见 files/armor/prompt_dump.txt" else "还没有快照",
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                )
            }
        }

        item(key = "armor_actions") {
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 16.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    TextButton(
                        text = if (saved) "已保存" else "保存",
                        onClick = {
                            val ok = ArmorConfig.setPurge(purge) &&
                                ArmorConfig.setAppend(append) &&
                                ArmorConfig.setTriggers(triggers) &&
                                ArmorConfig.setInjectSkills(injectSkills) &&
                                ArmorConfig.setSoftenEnabled(soften)
                            saved = ok
                            Toast.makeText(
                                context,
                                if (ok) "已保存，下一轮对话立即生效" else "保存失败：本地配置不可写",
                                Toast.LENGTH_SHORT,
                            ).show()
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        TextButton(
                            text = "恢复默认",
                            onClick = {
                                if (ArmorConfig.resetTexts()) {
                                    purge = ArmorConfig.purgeText()
                                    append = ArmorConfig.appendText()
                                    triggers = ArmorConfig.triggersText()
                                    Toast.makeText(context, "已恢复默认破甲提示词", Toast.LENGTH_SHORT)
                                        .show()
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
                                    if (ok) {
                                        "已导入，记得点保存"
                                    } else {
                                        "导入失败：files/armor/armor-prompts.md 不存在或为空"
                                    },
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

        item(key = "armor_footer") {
            ArrowPreference(
                title = "说明",
                summary = "常驻帧每轮都在；净室帧只在命中触发词的轮次追加；拒答重投只作用于没有工具调用的收尾轮。",
                onClick = {},
            )
        }
    }
}
