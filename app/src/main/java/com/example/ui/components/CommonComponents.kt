package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoGraph
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.example.data.local.TopicType
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.difficultyColor
import com.example.ui.theme.difficultyLabel
import com.example.ui.theme.topicTypeColor

fun topicTypeIcon(type: TopicType): ImageVector = when (type) {
    TopicType.ECONOMICS -> Icons.Rounded.AutoGraph
    TopicType.PSYCHOLOGY -> Icons.Rounded.Psychology
    TopicType.MATH -> Icons.Rounded.Calculate
    TopicType.PROGRAMMING_ALGORITHMS -> Icons.Rounded.Code
    TopicType.MACHINE_LEARNING -> Icons.Rounded.Hub
}

@Composable
fun TechCard(
    modifier: Modifier = Modifier,
    borderColor: Color = BorderSubtle,
    containerColor: Color = SurfaceCard,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(16.dp)
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

@Composable
fun TopicTypeBadge(
    type: TopicType,
    modifier: Modifier = Modifier
) {
    val color = topicTypeColor(type)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = color.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = topicTypeIcon(type),
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = type.displayName,
                style = MaterialTheme.typography.labelMedium,
                color = color,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
fun DifficultyMeter(
    difficulty: Int,
    showLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val level = difficulty.coerceIn(1, 5)
    val accent = difficultyColor(level)
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        for (i in 1..5) {
            Box(
                modifier = Modifier
                    .width(10.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
                    .background(if (i <= level) accent else BorderSubtle)
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.width(4.dp))
            Text(
                text = "${difficultyLabel(level)} ($level/5)",
                style = MaterialTheme.typography.labelSmall,
                color = accent
            )
        }
    }
}

@Composable
fun CodeHighlightBlock(
    code: String,
    language: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val highlighted = remember(code, language) { highlightCode(code) }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(ObsidianBg)
            .padding(12.dp)
    ) {
        Text(
            text = highlighted,
            style = CodeTextStyle,
            color = TextPrimary,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private val codeKeywords = setOf(
    "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "return",
    "if", "else", "when", "for", "while", "suspend", "private", "public", "override", "import",
    "package", "def", "async", "await", "const", "let", "function", "struct", "impl", "fn",
    "pub", "match", "SELECT", "FROM", "WHERE", "JOIN", "INSERT", "UPDATE", "DELETE", "ORDER",
    "BY", "GROUP", "true", "false", "null", "None", "nil", "try", "catch", "throw", "new"
)

private fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
    val lines = code.split("\n")
    lines.forEachIndexed { lineIdx, line ->
        val trimmed = line.trimStart()
        if (trimmed.startsWith("//") || trimmed.startsWith("#") || trimmed.startsWith("--")) {
            withStyle(SpanStyle(color = TextMuted)) {
                append(line)
            }
        } else {
            var i = 0
            while (i < line.length) {
                val ch = line[i]
                when {
                    ch == '"' || ch == '\'' -> {
                        val quote = ch
                        val start = i
                        i++
                        while (i < line.length && line[i] != quote) {
                            if (line[i] == '\\' && i + 1 < line.length) i++
                            i++
                        }
                        if (i < line.length) i++
                        withStyle(SpanStyle(color = EmeraldAccent)) {
                            append(line.substring(start, i))
                        }
                    }
                    ch.isDigit() -> {
                        val start = i
                        while (i < line.length && (line[i].isDigit() || line[i] == '.')) i++
                        withStyle(SpanStyle(color = AmberAccent)) {
                            append(line.substring(start, i))
                        }
                    }
                    ch.isLetter() || ch == '_' -> {
                        val start = i
                        while (i < line.length && (line[i].isLetterOrDigit() || line[i] == '_')) i++
                        val token = line.substring(start, i)
                        when {
                            token in codeKeywords -> withStyle(
                                SpanStyle(color = VioletAccent, fontWeight = FontWeight.SemiBold)
                            ) { append(token) }
                            token.first().isUpperCase() -> withStyle(
                                SpanStyle(color = CyanAccent)
                            ) { append(token) }
                            else -> append(token)
                        }
                    }
                    else -> {
                        append(ch)
                        i++
                    }
                }
            }
        }
        if (lineIdx < lines.lastIndex) append("\n")
    }
}

@Composable
fun GapSelfCheckCloseDialog(
    topicTitle: String,
    question: String,
    explanation: String,
    defaultPublishToTelegram: Boolean,
    telegramConfigured: Boolean,
    channelLabel: String,
    onDismiss: () -> Unit,
    onConfirmClose: (publishToTelegram: Boolean) -> Unit
) {
    var deeplyUnderstoodConfirmed by remember { mutableStateOf(false) }
    var publishToTelegram by remember { mutableStateOf(defaultPublishToTelegram) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(EmeraldAccent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.VerifiedUser,
                    contentDescription = "Самопроверка понимания",
                    tint = EmeraldAccent,
                    modifier = Modifier.size(26.dp)
                )
            }
        },
        title = {
            Text(
                text = "Проверка перед закрытием",
                style = MaterialTheme.typography.titleLarge,
                color = TextPrimary
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "Тема: $topicTitle",
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, BorderSubtle)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = question,
                            style = MaterialTheme.typography.titleSmall,
                            color = AmberAccent
                        )
                        Text(
                            text = explanation.trim(),
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary,
                            maxLines = 5,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Mandatory understanding verification gate
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { deeplyUnderstoodConfirmed = !deeplyUnderstoodConfirmed }
                        .testTag("self_check_confirm_checkbox"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (deeplyUnderstoodConfirmed) {
                        EmeraldAccent.copy(alpha = 0.12f)
                    } else {
                        SurfaceCard
                    },
                    border = BorderStroke(
                        1.dp,
                        if (deeplyUnderstoodConfirmed) EmeraldAccent.copy(alpha = 0.6f) else BorderSubtle
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = deeplyUnderstoodConfirmed,
                            onCheckedChange = { deeplyUnderstoodConfirmed = it },
                            colors = CheckboxDefaults.colors(
                                checkedColor = EmeraldAccent,
                                checkmarkColor = ObsidianBg
                            )
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Точно ли я понял этот вопрос в нужной мне степени и смогу объяснить его своими словами без подсказок?",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }

                // Telegram channel publication decision
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { publishToTelegram = !publishToTelegram }
                        .testTag("self_check_telegram_switch"),
                    shape = RoundedCornerShape(12.dp),
                    color = if (publishToTelegram) {
                        TelegramBlue.copy(alpha = 0.12f)
                    } else {
                        SurfaceCard
                    },
                    border = BorderStroke(
                        1.dp,
                        if (publishToTelegram) TelegramBlue.copy(alpha = 0.55f) else BorderSubtle
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = null,
                            tint = TelegramBlue,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Опубликовать объяснение в Telegram-канал?",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (telegramConfigured) {
                                    "Автопубликация в $channelLabel сразу после закрытия"
                                } else {
                                    "Канал ещё не настроен — сохраню пост в очередь синхронизации"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = publishToTelegram,
                            onCheckedChange = { publishToTelegram = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = TelegramBlue
                            )
                        )
                    }
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("self_check_cancel_button")
            ) {
                Text("Доработать", color = TextSecondary)
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmClose(publishToTelegram) },
                enabled = deeplyUnderstoodConfirmed,
                colors = ButtonDefaults.buttonColors(
                    containerColor = EmeraldAccent,
                    contentColor = ObsidianBg,
                    disabledContainerColor = BorderSubtle,
                    disabledContentColor = TextMuted
                ),
                modifier = Modifier.testTag("self_check_confirm_close_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (publishToTelegram) "Закрыть и в TG" else "Закрыть вопрос")
            }
        }
    )
}
