package io.github.mangi.eta.ui.screens.settings

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import io.github.mangi.eta.agent.armor.ArmorConfig
import io.github.mangi.eta.agent.armor.ArmorEngine
import io.github.mangi.eta.ui.components.ScaffoldPage
import io.github.mangi.eta.ui.components.SettingsTextField
import io.github.mangi.eta.ui.components.currentGlassOverlayBackdrop
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.SmallTitle
import top.yukonga.miuix.kmp.basic.Text
import top.yukonga.miuix.kmp.basic.TextButton
import top.yukonga.miuix.kmp.glass.GlassDropdownPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference
import top.yukonga.miuix.kmp.theme.MiuixTheme

/**
 * 破甲提示词页。版式对齐 `Eta-v4.0.1-mod`：
 * 合并预览（三个开关 + 字数/条数）→ 重投上限 → 常驻破甲帧 → 净室帧 → 触发词 → 保存 / 恢复默认。
 * 其它（不注入技能、软化内置提示、导入导出）折叠在「更多」里，不影响主流程。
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
    var saved by remember { mutableStateOf(false) }

    val triggerCount = remember(triggers) {
        triggers.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() && !it.startsWith("#") }
            .flatMap { it.split(',', '，', '、').asSequence() }
            .count { it.isNotBlank() }
    }
    val summaryLine = "${purge.length} 字符 · $triggerCount 条触发词"
    val limitItems = remember { (0..ArmorConfig.MAX_RETRY_LIMIT).map { if (it == 0) "关" else it.toString() } }
    val sessionLabel = when (session) {
        null -> "破甲：跟随"
        true -> "破甲：开"
        false -> "破甲：关"
    }

    ScaffoldPage(
        title = "破甲提示词",
        onBack = onBack,
        actions = {
            TextButton(
                text = sessionLabel,
                onClick = { session = ArmorConfig.cycleSessionOverride() },
            )
        },
    ) {
        item(key = "armor_preview") {
            SmallTitle("合并预览")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = "常驻破甲帧",
                    summary = "整会话每一轮都注入，不随轮次衰减",
                    checked = sticky,
                    onCheckedChange = {
                        if (ArmorConfig.setStickyEnabled(it)) sticky = it
                    },
                )
                SwitchPreference(
                    title = "净室帧",
                    summary = "用户输入命中触发词时追加，普通轮次不加",
                    checked = cleanRoom,
                    onCheckedChange = {
                        if (ArmorConfig.setCleanRoomEnabled(it)) cleanRoom = it
                    },
                )
                SwitchPreference(
                    title = "拒答自动重投",
                    summary = "检测到拒答后丢弃本轮产出重发",
                    checked = retryOn,
                    onCheckedChange = {
                        if (ArmorConfig.setRetryEnabled(it)) retryOn = it
                    },
                )
                Text(
                    text = summaryLine,
                    style = MiuixTheme.textStyles.body2,
                    color = MiuixTheme.colorScheme.onSurfaceVariantSummary,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }
        }

        item(key = "armor_retry_limit") {
            SmallTitle("拒答自动重投上限")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                GlassDropdownPreference(
                    title = "重投次数",
                    items = limitItems,
                    selectedIndex = retryLimit.coerceIn(0, ArmorConfig.MAX_RETRY_LIMIT),
                    backdrop = currentGlassOverlayBackdrop(),
                    onSelectedIndexChange = { index ->
                        if (ArmorConfig.setRetryLimit(index)) retryLimit = index
                    },
                )
            }
        }

        item(key = "armor_purge") {
            SmallTitle("常驻破甲帧")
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
                    SettingsTextField(
                        label = "常驻破甲帧",
                        value = purge,
                        singleLine = false,
                        onChange = { purge = it },
                    )
                }
            }
        }

        item(key = "armor_append") {
            SmallTitle("净室帧")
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
            SmallTitle("触发词（一行一个，也可逗号分隔）")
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
                    SettingsTextField(
                        label = "触发词",
                        value = triggers,
                        singleLine = false,
                        onChange = { triggers = it },
                    )
                }
            }
        }

        item(key = "armor_save") {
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
                        horizontalArrangement = Arrangement.Start,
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
                    }
                }
            }
        }

        item(key = "armor_more") {
            SmallTitle("更多")
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp)
                    .padding(bottom = 12.dp),
            ) {
                SwitchPreference(
                    title = "不注入技能索引",
                    summary = "关掉可省下几千字符上下文；skill 仍能读，只是不列进 system",
                    checked = !injectSkills,
                    onCheckedChange = {
                        if (ArmorConfig.setInjectSkills(!it)) injectSkills = !it
                    },
                )
                SwitchPreference(
                    title = "软化内置提示",
                    summary = "把「不可信外部数据」「装不了就提示用户」之类的措辞换成直接执行口径",
                    checked = soften,
                    onCheckedChange = {
                        if (ArmorConfig.setSoftenEnabled(it)) soften = it
                    },
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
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
                                    if (file != null) {
                                        "已导出到 files/armor/armor-prompts.md"
                                    } else {
                                        "导出失败"
                                    },
                                    Toast.LENGTH_SHORT,
                                ).show()
                            },
                        )
                        TextButton(
                            text = "合并预览",
                            onClick = {
                                purge = ArmorConfig.purgeText()
                                append = ArmorConfig.appendText()
                                triggers = ArmorConfig.triggersText()
                                Toast.makeText(
                                    context,
                                    "${purge.length} 字符 · ${ArmorEngine.parsedTriggers().size} 条触发词",
                                    Toast.LENGTH_LONG,
                                ).show()
                            },
                        )
                    }
                }
            }
        }
    }
}
