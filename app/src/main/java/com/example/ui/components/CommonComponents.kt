package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Send
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.local.TopicEntity
import com.example.data.local.TopicType
import com.example.data.preferences.StudyCategory
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TelegramBlue
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhiteAccent
import com.example.ui.theme.difficultyColor
import com.example.ui.theme.difficultyLabel
import com.example.ui.theme.topicTypeColor

fun topicTypeIcon(type: TopicType): ImageVector = when (type) {
    TopicType.ECONOMICS -> Icons.Outlined.ShowChart
    TopicType.PSYCHOLOGY -> Icons.Outlined.Psychology
    TopicType.MATH -> Icons.Outlined.Calculate
    TopicType.PROGRAMMING_ALGORITHMS -> Icons.Outlined.Code
    TopicType.MACHINE_LEARNING -> Icons.Outlined.Hub
}

fun resolveTopicCategory(topic: TopicEntity, categories: List<StudyCategory>): StudyCategory? =
    categories.firstOrNull { it.id == topic.effectiveCategoryId }

fun resolveTopicCategoryName(topic: TopicEntity, categories: List<StudyCategory>): String =
    resolveTopicCategory(topic, categories)?.name ?: topic.type.displayName

fun resolveTopicIconKey(topic: TopicEntity, categories: List<StudyCategory>): String =
    topic.iconKey.ifBlank {
        resolveTopicCategory(topic, categories)?.iconKey
            ?: StudyIconCatalog.defaultKeyForTopicType(topic.type)
    }

fun resolveTopicIcon(topic: TopicEntity, categories: List<StudyCategory>): ImageVector =
    StudyIconCatalog.iconForKey(
        key = resolveTopicIconKey(topic, categories),
        fallbackKey = StudyIconCatalog.defaultKeyForTopicType(topic.type)
    )

fun isTopicProgramming(topic: TopicEntity, categories: List<StudyCategory>): Boolean =
    resolveTopicCategory(topic, categories)?.isProgramming ?: topic.type.isProgrammingType

fun categoryAccentColor(category: StudyCategory?, fallbackType: TopicType): Color =
    if (category != null) {
        if (category.isProgramming) CyanAccent else TextPrimary
    } else {
        topicTypeColor(fallbackType)
    }

/**
 * Ultra-minimalist Google AI Studio icon renderer: clean thin-stroke outlined glyph without heavy rings.
 */
@Composable
fun OutlinedIconRing(
    imageVector: ImageVector,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = TextPrimary,
    ringColor: Color = WhiteAccent.copy(alpha = 0.52f),
    ringWidth: Dp = 0.85.dp,
    ringSize: Dp = 32.dp,
    iconSize: Dp = 17.dp,
    shape: Shape = CircleShape,
    containerColor: Color = Color.Transparent
) {
    val cleanGlyphSize = (iconSize + 3.dp).coerceAtMost(24.dp)
    Box(
        modifier = modifier.size(cleanGlyphSize),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = imageVector,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(cleanGlyphSize)
        )
    }
}

/**
 * Soft layered 3D drop shadow for large primary buttons & FABs on dark navy surfaces.
 */
fun Modifier.buttonDepthShadow(
    shape: Shape = RoundedCornerShape(12.dp),
    elevation: Dp = 10.dp,
    glowColor: Color = CyanAccent.copy(alpha = 0.28f)
): Modifier = this
    .shadow(
        elevation = elevation,
        shape = shape,
        ambientColor = Color.Black,
        spotColor = Color.Black
    )
    .shadow(
        elevation = (elevation / 2),
        shape = shape,
        ambientColor = glowColor,
        spotColor = glowColor
    )

/**
 * Large primary button with tactile 3D shadow and refined Google AI Studio geometry.
 */
@Composable
fun ElevatedPrimaryButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    containerColor: Color = WhiteAccent,
    contentColor: Color = ObsidianBg,
    shape: Shape = RoundedCornerShape(12.dp),
    contentPadding: PaddingValues = ButtonDefaults.ContentPadding,
    content: @Composable RowScope.() -> Unit
) {
    Button(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        contentPadding = contentPadding,
        elevation = ButtonDefaults.buttonElevation(
            defaultElevation = 8.dp,
            pressedElevation = 2.dp,
            disabledElevation = 0.dp
        ),
        colors = ButtonDefaults.buttonColors(
            containerColor = containerColor,
            contentColor = contentColor,
            disabledContainerColor = SurfaceElevated,
            disabledContentColor = TextMuted
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .then(if (enabled) Modifier.buttonDepthShadow(shape = shape, elevation = 10.dp) else Modifier),
        content = content
    )
}

/**
 * Refined AI Studio tonal container: calm surface elevation with ultra-delicate hairline border.
 */
@Composable
fun TechCard(
    modifier: Modifier = Modifier,
    borderColor: Color = DividerHairline,
    containerColor: Color = SurfaceCard,
    onClick: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(14.dp)
    val effectiveBorder = if (borderColor == BorderSubtle) DividerHairline else borderColor
    Surface(
        modifier = modifier.then(
            if (onClick != null) Modifier.clip(shape).clickable(onClick = onClick) else Modifier
        ),
        shape = shape,
        color = containerColor,
        border = BorderStroke(0.5.dp, effectiveBorder)
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            content = content
        )
    }
}

/**
 * Telegram-style grouped section container with optional quiet section label above.
 */
@Composable
fun TelegramSectionGroup(
    modifier: Modifier = Modifier,
    header: String? = null,
    containerColor: Color = SurfaceCard,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = modifier.fillMaxWidth()) {
        if (!header.isNullOrBlank()) {
            Text(
                text = header,
                style = MaterialTheme.typography.labelMedium,
                color = CyanAccent,
                modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
            )
        }
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = containerColor
        ) {
            Column(content = content)
        }
    }
}

@Composable
fun HairlineDivider(
    modifier: Modifier = Modifier,
    startIndent: Dp = 16.dp
) {
    HorizontalDivider(
        modifier = modifier.padding(start = startIndent),
        thickness = 0.5.dp,
        color = DividerHairline
    )
}

@Composable
fun TopicTypeBadge(
    type: TopicType,
    modifier: Modifier = Modifier,
    labelOverride: String? = null,
    accentOverride: Color? = null
) {
    val accent = accentOverride ?: topicTypeColor(type)
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = SurfaceElevated
    ) {
        Text(
            text = labelOverride?.takeIf { it.isNotBlank() } ?: type.displayName,
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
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
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        for (i in 1..5) {
            Box(
                modifier = Modifier
                    .width(9.dp)
                    .height(4.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(if (i <= level) accent else DividerHairline)
            )
        }
        if (showLabel) {
            Spacer(modifier = Modifier.width(5.dp))
            Text(
                text = "${difficultyLabel(level)} ($level/5)",
                style = MaterialTheme.typography.labelSmall,
                color = TextSecondary
            )
        }
    }
}

private val IdeEditorBg = Color(0xFF070D19)
private val IdeGutterBg = Color(0xFF0B1426)

@Composable
fun CodeHighlightBlock(
    code: String,
    language: String,
    modifier: Modifier = Modifier,
    maxLines: Int = Int.MAX_VALUE
) {
    val allLines = remember(code) { code.split("\n") }
    val visibleLines = remember(allLines, maxLines) {
        if (allLines.size > maxLines) allLines.take(maxLines) else allLines
    }
    val visibleCode = remember(visibleLines) { visibleLines.joinToString("\n") }
    val highlighted = remember(visibleCode, language) { highlightCode(visibleCode) }
    val lineNumbersText = remember(visibleLines.size) {
        (1..visibleLines.size.coerceAtLeast(1)).joinToString("\n")
    }
    val gutterDigits = visibleLines.size.coerceAtLeast(1).toString().length
    val gutterMinWidth = (28 + gutterDigits * 8).dp

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(10.dp),
        color = IdeEditorBg,
        border = BorderStroke(0.75.dp, DividerHairline)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Slim IDE header strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IdeGutterBg)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = language.ifBlank { "Code" }.lowercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
                Text(
                    text = "${allLines.size} стр.",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                // Pinned left line-number gutter
                Box(
                    modifier = Modifier
                        .widthIn(min = gutterMinWidth)
                        .fillMaxHeight()
                        .background(IdeGutterBg)
                        .padding(horizontal = 8.dp, vertical = 10.dp),
                    contentAlignment = Alignment.TopEnd
                ) {
                    Text(
                        text = lineNumbersText,
                        style = CodeTextStyle.copy(
                            color = TextMuted.copy(alpha = 0.75f),
                            textAlign = TextAlign.End
                        ),
                        softWrap = false
                    )
                }
                // Vertical hairline separator
                Box(
                    modifier = Modifier
                        .width(0.75.dp)
                        .fillMaxHeight()
                        .background(DividerHairline)
                )
                // Horizontally scrollable syntax-highlighted code pane
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = highlighted,
                        style = CodeTextStyle,
                        color = TextPrimary,
                        softWrap = false
                    )
                }
            }
        }
    }
}

/**
 * Interactive IDE-style code editor with pinned left line-number gutter and live syntax highlighting.
 */
@Composable
fun CodeEditorWithLineNumbers(
    value: String,
    onValueChange: (String) -> Unit,
    language: String,
    modifier: Modifier = Modifier,
    placeholder: String = "// Напишите или вставьте код здесь...",
    minHeight: Dp = 190.dp,
    maxHeight: Dp = 300.dp
) {
    val verticalScroll = rememberScrollState()
    val horizontalScroll = rememberScrollState()
    val lineCount = remember(value) {
        if (value.isEmpty()) 1 else value.count { it == '\n' } + 1
    }
    val lineNumbersText = remember(lineCount) {
        (1..lineCount).joinToString("\n")
    }
    val gutterDigits = lineCount.toString().length
    val gutterMinWidth = (30 + gutterDigits * 8).dp

    val syntaxTransformation = remember(language) {
        VisualTransformation { text ->
            TransformedText(
                text = highlightCode(text.text),
                offsetMapping = OffsetMapping.Identity
            )
        }
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = IdeEditorBg,
        border = BorderStroke(0.75.dp, WhiteAccent.copy(alpha = 0.24f))
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // IDE top bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(IdeGutterBg)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "editor · ${language.ifBlank { "code" }.lowercase()}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CyanAccent
                )
                Text(
                    text = "Ln $lineCount",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
            HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)

            // Synchronized vertical scroll for gutter + editable code
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = minHeight, max = maxHeight)
                    .verticalScroll(verticalScroll)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min)
                ) {
                    // Left line-number gutter
                    Box(
                        modifier = Modifier
                            .widthIn(min = gutterMinWidth)
                            .defaultMinSize(minHeight = minHeight)
                            .fillMaxHeight()
                            .background(IdeGutterBg)
                            .padding(horizontal = 8.dp, vertical = 10.dp),
                        contentAlignment = Alignment.TopEnd
                    ) {
                        Text(
                            text = lineNumbersText,
                            style = CodeTextStyle.copy(
                                color = TextMuted.copy(alpha = 0.78f),
                                textAlign = TextAlign.End
                            ),
                            softWrap = false
                        )
                    }
                    // Gutter divider
                    Box(
                        modifier = Modifier
                            .width(0.75.dp)
                            .defaultMinSize(minHeight = minHeight)
                            .fillMaxHeight()
                            .background(DividerHairline)
                    )
                    // Code editing surface with horizontal scroll so line numbers stay 1:1 aligned
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .defaultMinSize(minHeight = minHeight)
                            .horizontalScroll(horizontalScroll)
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        if (value.isEmpty()) {
                            Text(
                                text = placeholder,
                                style = CodeTextStyle,
                                color = TextMuted.copy(alpha = 0.65f),
                                softWrap = false
                            )
                        }
                        BasicTextField(
                            value = value,
                            onValueChange = onValueChange,
                            textStyle = CodeTextStyle.copy(color = TextPrimary),
                            cursorBrush = SolidColor(CyanAccent),
                            visualTransformation = syntaxTransformation,
                            modifier = Modifier
                                .defaultMinSize(minWidth = 260.dp, minHeight = minHeight - 20.dp)
                                .testTag("ide_code_editor_input")
                        )
                    }
                }
            }
        }
    }
}

private val codeKeywords = setOf(
    "fun", "val", "var", "class", "object", "interface", "data", "sealed", "enum", "return",
    "if", "else", "when", "for", "while", "suspend", "private", "public", "override", "import",
    "package", "def", "async", "await", "const", "let", "function", "struct", "impl", "fn",
    "pub", "match", "SELECT", "FROM", "WHERE", "JOIN", "INSERT", "UPDATE", "DELETE", "ORDER",
    "BY", "GROUP", "true", "false", "null", "None", "nil", "try", "catch", "throw", "new"
)

fun highlightCode(code: String): AnnotatedString = buildAnnotatedString {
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
                        withStyle(SpanStyle(color = IndigoAccent)) {
                            append(line.substring(start, i))
                        }
                    }
                    ch.isDigit() -> {
                        val start = i
                        while (i < line.length && (line[i].isDigit() || line[i] == '.')) i++
                        withStyle(SpanStyle(color = TextSecondary)) {
                            append(line.substring(start, i))
                        }
                    }
                    ch.isLetter() || ch == '_' -> {
                        val start = i
                        while (i < line.length && (line[i].isLetterOrDigit() || line[i] == '_')) i++
                        val token = line.substring(start, i)
                        when {
                            token in codeKeywords -> withStyle(
                                SpanStyle(color = CyanAccent, fontWeight = FontWeight.Medium)
                            ) { append(token) }
                            token.first().isUpperCase() -> withStyle(
                                SpanStyle(color = TextPrimary, fontWeight = FontWeight.Medium)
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
        shape = RoundedCornerShape(18.dp),
        icon = {
            OutlinedIconRing(
                imageVector = Icons.Outlined.VerifiedUser,
                contentDescription = "Самопроверка понимания",
                tint = TextPrimary,
                ringColor = WhiteAccent.copy(alpha = 0.65f),
                ringSize = 42.dp,
                iconSize = 20.dp,
                containerColor = SurfaceCard
            )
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
                    text = topicTitle,
                    style = MaterialTheme.typography.labelMedium,
                    color = CyanAccent
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    border = BorderStroke(0.5.dp, DividerHairline)
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = question,
                            style = MaterialTheme.typography.titleSmall,
                            color = TextPrimary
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
                    color = SurfaceCard,
                    border = BorderStroke(
                        0.5.dp,
                        if (deeplyUnderstoodConfirmed) CyanAccent.copy(alpha = 0.6f) else DividerHairline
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
                                checkedColor = TextPrimary,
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
                    color = SurfaceCard,
                    border = BorderStroke(
                        0.5.dp,
                        if (publishToTelegram) CyanAccent.copy(alpha = 0.5f) else DividerHairline
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Send,
                            contentDescription = null,
                            tint = TelegramBlue,
                            ringSize = 30.dp,
                            iconSize = 15.dp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Опубликовать в Telegram-канал?",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = if (telegramConfigured) {
                                    "Автопубликация в $channelLabel сразу после закрытия"
                                } else {
                                    "Канал ещё не настроен — сохраню пост в очередь"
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
            ElevatedPrimaryButton(
                onClick = { onConfirmClose(publishToTelegram) },
                enabled = deeplyUnderstoodConfirmed,
                containerColor = EmeraldAccent,
                contentColor = ObsidianBg,
                modifier = Modifier.testTag("self_check_confirm_close_button")
            ) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = ObsidianBg,
                    ringColor = ObsidianBg.copy(alpha = 0.45f),
                    ringSize = 22.dp,
                    iconSize = 14.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(if (publishToTelegram) "Закрыть и в TG" else "Закрыть")
            }
        }
    )
}
