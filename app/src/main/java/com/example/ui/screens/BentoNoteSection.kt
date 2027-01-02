package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatIndentDecrease
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.local.NoteBlockCodec
import com.example.data.local.NoteBlockData
import com.example.data.local.NoteBlockRevision
import com.example.ui.components.CompiledMathFormula
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.MathFormulaCompiler
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.RichNoteContent
import com.example.ui.components.buttonDepthShadow
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.WhiteAccent
import kotlinx.coroutines.launch

private const val AUTO_SAVE_REVISION_LABEL = "Автосохранение"
private const val MAX_AUTO_SAVED_REVISIONS = 20

private data class BentoBlockItem(
    val uid: Long,
    val data: NoteBlockData
)

private fun appendAutoRevisionIfChanged(current: NoteBlockData): NoteBlockData {
    val trimmed = current.text.trim()
    if (trimmed.isEmpty()) return current
    val latestText = current.revisions.firstOrNull()?.text?.trim()
    if (latestText == trimmed) return current

    val snapshot = NoteBlockRevision(
        label = AUTO_SAVE_REVISION_LABEL,
        text = current.text,
        dateMillis = current.dateMillis,
        savedAt = System.currentTimeMillis()
    )
    val combined = listOf(snapshot) + current.revisions
    var autoCount = 0
    val pruned = combined.filter { rev ->
        if (rev.label == AUTO_SAVE_REVISION_LABEL) {
            autoCount++
            autoCount <= MAX_AUTO_SAVED_REVISIONS
        } else {
            true
        }
    }
    return current.copy(revisions = pruned)
}

private data class FormulaTemplate(
    val label: String,
    val insertText: String,
    val cursorBackOffset: Int
)

private val quickFormulaTemplates = listOf(
    FormulaTemplate("$$ … $$", "\n$$\n\n$$\n", 4),
    FormulaTemplate("$ … $", "$ $", 1),
    FormulaTemplate("a/b", "\\frac{}{}", 3),
    FormulaTemplate("√x", "\\sqrt{}", 1),
    FormulaTemplate("∑", "\\sum_{i=1}^{n} ", 0),
    FormulaTemplate("∫", "\\int_{0}^{\\infty} ", 0),
    FormulaTemplate("lim", "\\lim_{x \\to 0} ", 0),
    FormulaTemplate("x²", "^{2}", 0),
    FormulaTemplate("xᵢ", "_{i}", 0),
    FormulaTemplate("α", "\\alpha", 0),
    FormulaTemplate("β", "\\beta", 0),
    FormulaTemplate("π", "\\pi", 0),
    FormulaTemplate("→", "\\to ", 0),
    FormulaTemplate("≤", "\\le ", 0),
    FormulaTemplate("≥", "\\ge ", 0),
    FormulaTemplate("±", "\\pm ", 0),
    FormulaTemplate("∞", "\\infty", 0)
)

/**
 * Full-screen Bento list + dedicated full-screen rich notes editor supporting:
 * - Hierarchical bullets & nested sub-points (with smart Enter continuation)
 * - Auto-compiling LaTeX math formulas ($...$ and $$...$$)
 * - Optional attached date per note block
 * - Multiple saved versions (revision snapshots) per note block
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FullScreenBentoNoteSection(
    topicTitle: String,
    sectionTitle: String,
    starterSentence: String,
    initialRawText: String,
    onBack: (encodedText: String) -> Unit,
    onSave: (encodedText: String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var lastSavedRaw by remember(sectionTitle) { mutableStateOf(initialRawText) }
    var nextUid by remember(sectionTitle) { mutableLongStateOf(100L) }
    var blocks by remember(sectionTitle) {
        val decoded = NoteBlockCodec.decodeRich(initialRawText)
        val initialItems = if (decoded.isEmpty()) {
            listOf(BentoBlockItem(uid = 1L, data = NoteBlockData(text = starterSentence)))
        } else {
            decoded.mapIndexed { idx, data -> BentoBlockItem(uid = (idx + 1).toLong(), data = data) }
        }
        mutableStateOf(initialItems)
    }

    var editingUid by remember(sectionTitle) { mutableStateOf<Long?>(null) }
    var editingInitialText by remember(sectionTitle) { mutableStateOf<String?>(null) }

    val currentEncoded = remember(blocks, lastSavedRaw, starterSentence) {
        NoteBlockCodec.encodeRichNormalized(
            blocks = blocks.map { it.data },
            savedInitialRaw = lastSavedRaw,
            starterSentence = starterSentence
        )
    }
    val savedNormalized = remember(lastSavedRaw) {
        NoteBlockCodec.encodeRich(NoteBlockCodec.decodeRich(lastSavedRaw))
    }
    val hasChanges = currentEncoded != savedNormalized
    val filledCount = remember(currentEncoded) {
        NoteBlockCodec.blockCount(currentEncoded)
    }

    fun persistNow(updatedList: List<BentoBlockItem> = blocks, forceSave: Boolean = false) {
        val encoded = NoteBlockCodec.encodeRichNormalized(
            blocks = updatedList.map { it.data },
            savedInitialRaw = lastSavedRaw,
            starterSentence = starterSentence
        )
        if (forceSave || encoded != savedNormalized) {
            lastSavedRaw = encoded
            onSave(encoded)
        }
    }

    fun updateBlock(uid: Long, persistImmediately: Boolean = false, transform: (NoteBlockData) -> NoteBlockData) {
        val updated = blocks.map {
            if (it.uid == uid) it.copy(data = transform(it.data)) else it
        }
        blocks = updated
        if (persistImmediately) {
            persistNow(updated, forceSave = true)
        }
    }

    fun openBlockForEditing(item: BentoBlockItem) {
        editingInitialText = item.data.text
        editingUid = item.uid
    }

    fun finishBlockEditing(uid: Long) {
        val target = blocks.firstOrNull { it.uid == uid }
        val changedSinceOpen = target != null && target.data.text.trim() != editingInitialText?.trim()
        val cleaned = if (
            target != null &&
            blocks.size > 1 &&
            target.data.text.isBlank() &&
            target.data.revisions.isEmpty()
        ) {
            blocks.filterNot { it.uid == uid }
        } else {
            blocks.map { item ->
                if (item.uid == uid && changedSinceOpen) {
                    item.copy(data = appendAutoRevisionIfChanged(item.data))
                } else {
                    item
                }
            }
        }
        blocks = cleaned
        editingUid = null
        editingInitialText = null
        persistNow(cleaned, forceSave = true)
    }

    fun addNewBlock() {
        val trimmedExisting = blocks.filterIndexed { idx, item ->
            item.data.text.isNotBlank() || item.data.revisions.isNotEmpty() || idx == 0
        }
        val uid = nextUid++
        val updated = trimmedExisting + BentoBlockItem(
            uid = uid,
            data = NoteBlockData(text = "", dateMillis = System.currentTimeMillis())
        )
        blocks = updated
        editingInitialText = ""
        editingUid = uid
        persistNow(updated)
        scope.launch {
            listState.animateScrollToItem(updated.lastIndex.coerceAtLeast(0))
        }
    }

    fun deleteBlock(uid: Long) {
        val remaining = blocks.filterNot { it.uid == uid }
        val updated = if (remaining.isEmpty()) {
            val freshUid = nextUid++
            editingUid = null
            editingInitialText = null
            listOf(BentoBlockItem(uid = freshUid, data = NoteBlockData(text = "")))
        } else {
            if (editingUid == uid) {
                editingUid = null
                editingInitialText = null
            }
            remaining
        }
        blocks = updated
        persistNow(updated, forceSave = true)
    }

    val latestBlocks by rememberUpdatedState(blocks)
    val latestEditingUid by rememberUpdatedState(editingUid)
    val latestEditingInitialText by rememberUpdatedState(editingInitialText)
    val latestLastSavedRaw by rememberUpdatedState(lastSavedRaw)
    val latestOnSave by rememberUpdatedState(onSave)

    DisposableEffect(sectionTitle) {
        onDispose {
            val activeUid = latestEditingUid
            val finalBlocks = if (activeUid != null) {
                val target = latestBlocks.firstOrNull { it.uid == activeUid }
                val changedSinceOpen = target != null && target.data.text.trim() != latestEditingInitialText?.trim()
                if (changedSinceOpen) {
                    latestBlocks.map { item ->
                        if (item.uid == activeUid) item.copy(data = appendAutoRevisionIfChanged(item.data)) else item
                    }
                } else {
                    latestBlocks
                }
            } else {
                latestBlocks
            }
            val encoded = NoteBlockCodec.encodeRichNormalized(
                blocks = finalBlocks.map { it.data },
                savedInitialRaw = latestLastSavedRaw,
                starterSentence = starterSentence
            )
            val normalizedSaved = NoteBlockCodec.encodeRich(NoteBlockCodec.decodeRich(latestLastSavedRaw))
            if (encoded != normalizedSaved) {
                latestOnSave(encoded)
            }
        }
    }

    BackHandler {
        val activeUid = editingUid
        if (activeUid != null) {
            finishBlockEditing(activeUid)
        } else {
            onBack(currentEncoded)
        }
    }

    AnimatedContent(
        targetState = editingUid,
        transitionSpec = {
            if (targetState != null && initialState == null) {
                (slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { it / 4 }
                ) + fadeIn(tween(200, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(200, easing = FastOutSlowInEasing),
                            targetOffsetX = { -it / 10 }
                        ) + fadeOut(tween(160))
                    )
            } else if (targetState == null && initialState != null) {
                (slideInHorizontally(
                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                    initialOffsetX = { -it / 8 }
                ) + fadeIn(tween(200, easing = FastOutSlowInEasing)))
                    .togetherWith(
                        slideOutHorizontally(
                            animationSpec = tween(220, easing = FastOutSlowInEasing),
                            targetOffsetX = { it / 4 }
                        ) + fadeOut(tween(160))
                    )
            } else {
                fadeIn(tween(180)) togetherWith fadeOut(tween(150))
            }
        },
        label = "bento_block_fullscreen_transition"
    ) { activeUid ->
        val activeIndex = if (activeUid != null) blocks.indexOfFirst { it.uid == activeUid } else -1
        val activeBlock = if (activeIndex >= 0) blocks[activeIndex] else null

        if (activeBlock != null) {
            FullScreenSingleBlockEditor(
                blockUid = activeBlock.uid,
                index = activeIndex,
                sectionTitle = sectionTitle,
                topicTitle = topicTitle,
                blockData = activeBlock.data,
                placeholder = if (activeIndex == 0) starterSentence else "Запишите мысль, пункты или формулу...",
                canDelete = blocks.size > 1 || activeBlock.data.text.isNotBlank() || activeBlock.data.revisions.isNotEmpty(),
                onTextChange = { updatedText ->
                    updateBlock(activeBlock.uid) { it.copy(text = updatedText) }
                },
                onDateChange = { newDateMillis ->
                    updateBlock(activeBlock.uid, persistImmediately = true) {
                        it.copy(dateMillis = newDateMillis)
                    }
                },
                onSaveRevision = { label ->
                    updateBlock(activeBlock.uid, persistImmediately = true) { current ->
                        val manualCount = current.revisions.count { it.label != AUTO_SAVE_REVISION_LABEL } + 1
                        val cleanLabel = label.trim().ifBlank { "Сохранение #$manualCount" }
                        val snapshot = NoteBlockRevision(
                            label = cleanLabel,
                            text = current.text,
                            dateMillis = current.dateMillis,
                            savedAt = System.currentTimeMillis()
                        )
                        current.copy(revisions = listOf(snapshot) + current.revisions)
                    }
                },
                onRestoreRevision = { revision ->
                    updateBlock(activeBlock.uid, persistImmediately = true) { current ->
                        val currentTrim = current.text.trim()
                        val alreadySaved = current.revisions.any { it.text.trim() == currentTrim }
                        val updatedRevs = if (currentTrim.isNotEmpty() && !alreadySaved && currentTrim != revision.text.trim()) {
                            listOf(
                                NoteBlockRevision(
                                    label = "Автобэкап перед откатом",
                                    text = current.text,
                                    dateMillis = current.dateMillis,
                                    savedAt = System.currentTimeMillis()
                                )
                            ) + current.revisions
                        } else {
                            current.revisions
                        }
                        current.copy(
                            text = revision.text,
                            dateMillis = revision.dateMillis ?: current.dateMillis,
                            revisions = updatedRevs
                        )
                    }
                },
                onDeleteRevision = { revId ->
                    updateBlock(activeBlock.uid, persistImmediately = true) { current ->
                        current.copy(revisions = current.revisions.filterNot { it.id == revId })
                    }
                },
                onDone = { finishBlockEditing(activeBlock.uid) },
                onDelete = { deleteBlock(activeBlock.uid) }
            )
        } else {
            Scaffold(
                containerColor = ObsidianBg,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
                topBar = {
                    Column {
                        TopAppBar(
                            windowInsets = WindowInsets(0, 0, 0, 0),
                            title = {
                                Column {
                                    Text(
                                        text = sectionTitle,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = TextPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = if (filledCount > 0) {
                                            "$topicTitle · ${formatBlocksCountRu(filledCount)}"
                                        } else {
                                            topicTitle
                                        },
                                        style = MaterialTheme.typography.labelSmall,
                                        color = TextMuted,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = { onBack(currentEncoded) },
                                    modifier = Modifier.testTag("section_fullscreen_back_button")
                                ) {
                                    OutlinedIconRing(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = "Вернуться к теме",
                                        tint = TextPrimary,
                                        ringSize = 34.dp,
                                        iconSize = 18.dp
                                    )
                                }
                            },
                            actions = {
                                if (hasChanges) {
                                    IconButton(
                                        onClick = { persistNow(forceSave = true) },
                                        modifier = Modifier.testTag("section_note_save_button")
                                    ) {
                                        OutlinedIconRing(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "Сохранить блоки",
                                            tint = CyanAccent,
                                            ringSize = 34.dp,
                                            iconSize = 18.dp
                                        )
                                    }
                                }
                            },
                            colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
                        )
                        HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                    }
                },
                floatingActionButton = {
                    FloatingActionButton(
                        onClick = { addNewBlock() },
                        containerColor = WhiteAccent,
                        contentColor = ObsidianBg,
                        shape = CircleShape,
                        elevation = FloatingActionButtonDefaults.elevation(
                            defaultElevation = 10.dp,
                            pressedElevation = 4.dp
                        ),
                        modifier = Modifier
                            .size(58.dp)
                            .buttonDepthShadow(shape = CircleShape, elevation = 12.dp)
                            .testTag("bento_add_fab")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = "Добавить мысль",
                            tint = ObsidianBg,
                            ringSize = 36.dp,
                            iconSize = 22.dp
                        )
                    }
                }
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.TopCenter
                ) {
                    LazyColumn(
                        state = listState,
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 16.dp,
                            bottom = 104.dp
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 680.dp)
                            .testTag("bento_grid")
                    ) {
                        itemsIndexed(
                            items = blocks,
                            key = { _, item -> item.uid }
                        ) { index, item ->
                            BentoThoughtTile(
                                index = index,
                                data = item.data,
                                placeholder = if (index == 0) starterSentence else "Запишите отдельную мысль или вывод...",
                                canDelete = blocks.size > 1 || item.data.text.isNotBlank() || item.data.revisions.isNotEmpty(),
                                onOpenFullScreen = { openBlockForEditing(item) },
                                onDelete = { deleteBlock(item.uid) }
                            )
                        }

                        item(key = "bento_add_tile") {
                            BentoAddThoughtTile(
                                onClick = { addNewBlock() }
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Full-screen distraction-free notes editor with:
 * - Bullet & nested sub-point formatting + smart Enter list continuation
 * - Automatic live LaTeX math formula compilation
 * - Attached date picker
 * - Multiple saved versions (snapshots) with restore/delete history
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FullScreenSingleBlockEditor(
    blockUid: Long,
    index: Int,
    sectionTitle: String,
    topicTitle: String,
    blockData: NoteBlockData,
    placeholder: String,
    canDelete: Boolean,
    onTextChange: (String) -> Unit,
    onDateChange: (Long?) -> Unit,
    onSaveRevision: (label: String) -> Unit,
    onRestoreRevision: (NoteBlockRevision) -> Unit,
    onDeleteRevision: (String) -> Unit,
    onDone: () -> Unit,
    onDelete: () -> Unit
) {
    val indexLabel = remember(index) { String.format("%02d", index + 1) }
    val focusRequester = remember { FocusRequester() }
    val scrollState = rememberScrollState()

    var fieldValue by remember(blockUid) {
        mutableStateOf(
            TextFieldValue(
                text = blockData.text,
                selection = TextRange(blockData.text.length)
            )
        )
    }

    // Keep editor synced if a revision was restored externally
    LaunchedEffect(blockData.text) {
        if (blockData.text != fieldValue.text) {
            fieldValue = TextFieldValue(
                text = blockData.text,
                selection = TextRange(blockData.text.length)
            )
        }
    }

    var isPreviewMode by remember(blockUid) { mutableStateOf(false) }
    var showFormulaPalette by remember(blockUid) { mutableStateOf(false) }
    var showLiveFormulaStrip by remember(blockUid) { mutableStateOf(true) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showSaveVersionDialog by remember { mutableStateOf(false) }
    var showVersionHistoryDialog by remember { mutableStateOf(false) }
    var saveFeedbackText by remember { mutableStateOf<String?>(null) }

    val liveFormulas = remember(fieldValue.text) {
        MathFormulaCompiler.extractFormulas(fieldValue.text)
    }

    LaunchedEffect(blockUid, isPreviewMode) {
        if (!isPreviewMode) {
            runCatching { focusRequester.requestFocus() }
        }
    }

    LaunchedEffect(saveFeedbackText) {
        if (saveFeedbackText != null) {
            kotlinx.coroutines.delay(2000)
            saveFeedbackText = null
        }
    }

    fun applyFieldChange(newVal: TextFieldValue) {
        fieldValue = newVal
        onTextChange(newVal.text)
    }

    fun handleUserTyping(updated: TextFieldValue) {
        val processed = handleSmartListEnter(previous = fieldValue, updated = updated)
        applyFieldChange(processed)
    }

    fun insertAtCursor(snippet: String, cursorBackOffset: Int = 0) {
        val text = fieldValue.text
        val start = fieldValue.selection.start.coerceIn(0, text.length)
        val end = fieldValue.selection.end.coerceIn(0, text.length)
        val newText = text.substring(0, start) + snippet + text.substring(end)
        val newCursor = (start + snippet.length - cursorBackOffset).coerceIn(0, newText.length)
        applyFieldChange(TextFieldValue(text = newText, selection = TextRange(newCursor)))
    }

    Scaffold(
        containerColor = ObsidianBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column {
                TopAppBar(
                    windowInsets = WindowInsets(0, 0, 0, 0),
                    title = {
                        Column {
                            Text(
                                text = "$sectionTitle · $indexLabel",
                                style = MaterialTheme.typography.titleMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = buildString {
                                    append(topicTitle)
                                    blockData.dateMillis?.let {
                                        append(" · ")
                                        append(NoteBlockCodec.formatDateShort(it))
                                    }
                                    if (saveFeedbackText != null) {
                                        append(" · ")
                                        append(saveFeedbackText)
                                    }
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = if (saveFeedbackText != null) CyanAccent else TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    },
                    navigationIcon = {
                        IconButton(
                            onClick = onDone,
                            modifier = Modifier.testTag("bento_fullscreen_back_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "Сохранить и вернуться",
                                tint = TextPrimary,
                                ringSize = 34.dp,
                                iconSize = 18.dp
                            )
                        }
                    },
                    actions = {
                        // Save new version snapshot
                        IconButton(
                            onClick = { showSaveVersionDialog = true },
                            enabled = fieldValue.text.isNotBlank(),
                            modifier = Modifier.testTag("bento_save_version_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.BookmarkAdd,
                                contentDescription = "Сохранить версию текста",
                                tint = if (fieldValue.text.isNotBlank()) CyanAccent else TextMuted,
                                ringSize = 32.dp,
                                iconSize = 18.dp
                            )
                        }
                        // Version history button with subtle active dot
                        IconButton(
                            onClick = { showVersionHistoryDialog = true },
                            modifier = Modifier.testTag("bento_version_history_button")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.History,
                                    contentDescription = "История сохранений (${blockData.revisions.size})",
                                    tint = if (blockData.revisions.isNotEmpty()) TextPrimary else TextMuted,
                                    ringSize = 32.dp,
                                    iconSize = 18.dp
                                )
                                if (blockData.revisions.isNotEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(CyanAccent)
                                    )
                                }
                            }
                        }
                        if (canDelete) {
                            IconButton(
                                onClick = onDelete,
                                modifier = Modifier.testTag("bento_fullscreen_delete_button")
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Удалить блок",
                                    tint = TextMuted,
                                    ringSize = 32.dp,
                                    iconSize = 18.dp
                                )
                            }
                        }
                        IconButton(
                            onClick = onDone,
                            modifier = Modifier.testTag("bento_block_done_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = "Готово",
                                tint = CyanAccent,
                                ringSize = 34.dp,
                                iconSize = 20.dp
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = ObsidianBg)
                )
                HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)

                // Slim Notes & Formula Formatting Toolbar
                Surface(
                    color = SurfaceLow,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            NotesToolbarChip(
                                icon = Icons.AutoMirrored.Outlined.FormatListBulleted,
                                label = "Пункт",
                                active = false,
                                onClick = {
                                    isPreviewMode = false
                                    applyFieldChange(toggleBulletOnCurrentLine(fieldValue))
                                },
                                modifier = Modifier.testTag("notes_toolbar_bullet")
                            )
                            NotesToolbarChip(
                                icon = Icons.Outlined.Remove,
                                label = "Подпункт",
                                active = false,
                                onClick = {
                                    isPreviewMode = false
                                    applyFieldChange(addOrIndentSubPoint(fieldValue))
                                },
                                modifier = Modifier.testTag("notes_toolbar_subpoint")
                            )
                            NotesToolbarChip(
                                icon = Icons.AutoMirrored.Outlined.FormatIndentDecrease,
                                label = "Назад",
                                active = false,
                                onClick = {
                                    isPreviewMode = false
                                    applyFieldChange(outdentCurrentLine(fieldValue))
                                },
                                modifier = Modifier.testTag("notes_toolbar_outdent")
                            )
                            NotesToolbarChip(
                                icon = Icons.Outlined.Functions,
                                label = "Формула",
                                active = showFormulaPalette,
                                onClick = {
                                    isPreviewMode = false
                                    showFormulaPalette = !showFormulaPalette
                                },
                                modifier = Modifier.testTag("notes_toolbar_formula")
                            )
                            NotesToolbarChip(
                                icon = Icons.Outlined.CalendarToday,
                                label = blockData.dateMillis?.let { NoteBlockCodec.formatDateShort(it) } ?: "Дата",
                                active = blockData.dateMillis != null,
                                onClick = { showDatePicker = true },
                                modifier = Modifier.testTag("notes_toolbar_date")
                            )
                            NotesToolbarChip(
                                icon = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                                label = if (isPreviewMode) "Редактор" else "Просмотр",
                                active = isPreviewMode,
                                onClick = { isPreviewMode = !isPreviewMode },
                                modifier = Modifier.testTag("notes_toolbar_preview")
                            )
                        }

                        // Expandable Quick LaTeX Formula Palette
                        AnimatedVisibility(
                            visible = showFormulaPalette && !isPreviewMode,
                            enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(160)),
                            exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                                LazyRow(
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    items(quickFormulaTemplates) { tpl ->
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = ObsidianBg,
                                            border = BorderStroke(0.6.dp, CyanAccent.copy(alpha = 0.35f)),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(8.dp))
                                                .clickable {
                                                    insertAtCursor(tpl.insertText, tpl.cursorBackOffset)
                                                }
                                        ) {
                                            Text(
                                                text = tpl.label,
                                                style = CodeTextStyle.copy(color = CyanAccent),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                    }
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(ObsidianBg)
                .padding(innerPadding)
        ) {
            // Compact collapsible live-compiled formulas strip (never swallows the text editor)
            AnimatedVisibility(
                visible = !isPreviewMode && liveFormulas.isNotEmpty(),
                enter = expandVertically(tween(200, easing = FastOutSlowInEasing)) + fadeIn(tween(180)),
                exit = shrinkVertically(tween(180, easing = FastOutSlowInEasing)) + fadeOut(tween(140))
            ) {
                Surface(
                    color = Color(0xFF070D19),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        if (showLiveFormulaStrip) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 86.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                LazyRow(
                                    modifier = Modifier.weight(1f),
                                    contentPadding = PaddingValues(start = 14.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    itemsIndexed(liveFormulas) { fIdx, expr ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = SurfaceCard,
                                            border = BorderStroke(0.6.dp, CyanAccent.copy(alpha = 0.32f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                if (liveFormulas.size > 1) {
                                                    Text(
                                                        text = "#${fIdx + 1}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = TextMuted
                                                    )
                                                }
                                                CompiledMathFormula(
                                                    latex = expr,
                                                    fontSize = 14.sp,
                                                    color = WhiteAccent,
                                                    scrollable = false
                                                )
                                            }
                                        }
                                    }
                                }
                                IconButton(
                                    onClick = { showLiveFormulaStrip = false },
                                    modifier = Modifier.testTag("hide_live_formula_strip_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = "Свернуть превью формул",
                                        tint = TextMuted,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { showLiveFormulaStrip = true }
                                    .padding(horizontal = 16.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Формулы (${liveFormulas.size}) · нажмите, чтобы развернуть",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = CyanAccent
                                )
                                Icon(
                                    imageVector = Icons.Outlined.Functions,
                                    contentDescription = "Показать превью формул",
                                    tint = CyanAccent,
                                    modifier = Modifier.size(15.dp)
                                )
                            }
                        }
                        HorizontalDivider(thickness = 0.5.dp, color = DividerHairline)
                    }
                }
            }

            // Smooth transition between Full-Screen Editor and Full-Screen Compiled View
            AnimatedContent(
                targetState = isPreviewMode,
                transitionSpec = {
                    fadeIn(tween(190, easing = FastOutSlowInEasing))
                        .togetherWith(fadeOut(tween(140)))
                },
                label = "editor_preview_toggle",
                modifier = Modifier.weight(1f)
            ) { preview ->
                if (preview) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (blockData.dateMillis != null) {
                            Text(
                                text = NoteBlockCodec.formatDateShort(blockData.dateMillis),
                                style = MaterialTheme.typography.labelMedium,
                                color = CyanAccent
                            )
                        }
                        if (fieldValue.text.isBlank()) {
                            Text(
                                text = "Текст пока пуст — переключитесь в «Редактор», чтобы добавить пункты и формулы.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = TextMuted
                            )
                        } else {
                            RichNoteContent(
                                text = fieldValue.text,
                                textColor = TextPrimary
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(horizontal = 20.dp, vertical = 18.dp)
                    ) {
                        if (fieldValue.text.isEmpty()) {
                            Text(
                                text = "$placeholder\n\nСовет: используйте «Пункт» / «Подпункт» или формулы в формате \$x^2 + y^2 = r^2\$ и \$\$\\frac{a}{b}\$\$",
                                style = MaterialTheme.typography.bodyLarge.copy(lineHeight = 26.sp),
                                color = TextMuted.copy(alpha = 0.65f),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        BasicTextField(
                            value = fieldValue,
                            onValueChange = { handleUserTyping(it) },
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = TextPrimary,
                                lineHeight = 26.sp
                            ),
                            cursorBrush = SolidColor(CyanAccent),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 200.dp)
                                .focusRequester(focusRequester)
                                .testTag("bento_block_editor")
                        )
                    }
                }
            }
        }
    }

    // Material 3 DatePickerDialog to attach/change/remove date
    if (showDatePicker) {
        val pickerState = rememberDatePickerState(
            initialSelectedDateMillis = blockData.dateMillis ?: System.currentTimeMillis()
        )
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            colors = DatePickerDefaults.colors(containerColor = SurfaceElevated),
            confirmButton = {
                TextButton(
                    onClick = {
                        onDateChange(pickerState.selectedDateMillis ?: System.currentTimeMillis())
                        showDatePicker = false
                    }
                ) {
                    Text("Выбрать", color = CyanAccent)
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (blockData.dateMillis != null) {
                        TextButton(
                            onClick = {
                                onDateChange(null)
                                showDatePicker = false
                            }
                        ) {
                            Text("Убрать", color = TextMuted)
                        }
                    }
                    TextButton(onClick = { showDatePicker = false }) {
                        Text("Отмена", color = TextSecondary)
                    }
                }
            }
        ) {
            DatePicker(
                state = pickerState,
                colors = DatePickerDefaults.colors(
                    containerColor = SurfaceElevated,
                    selectedDayContainerColor = CyanAccent,
                    selectedDayContentColor = ObsidianBg,
                    todayDateBorderColor = CyanAccent,
                    todayContentColor = CyanAccent
                )
            )
        }
    }

    // Save Version Snapshot Dialog
    if (showSaveVersionDialog) {
        var versionLabel by remember { mutableStateOf("") }
        val nextNum = blockData.revisions.size + 1
        AlertDialog(
            onDismissRequest = { showSaveVersionDialog = false },
            containerColor = SurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            title = {
                Text(
                    text = "Новое сохранение текста",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Текущий текст будет сохранён как отдельная версия — вы сможете вернуться к нему в любой момент.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                    OutlinedTextField(
                        value = versionLabel,
                        onValueChange = { versionLabel = it },
                        label = { Text("Название версии (опционально)") },
                        placeholder = { Text("Например: Черновик $nextNum или После лекции") },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("save_version_label_input")
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showSaveVersionDialog = false }) {
                    Text("Отмена", color = TextSecondary)
                }
            },
            confirmButton = {
                ElevatedPrimaryButton(
                    onClick = {
                        onSaveRevision(versionLabel)
                        saveFeedbackText = "Сохранение #$nextNum"
                        showSaveVersionDialog = false
                    },
                    modifier = Modifier.testTag("save_version_confirm_button")
                ) {
                    Text("Сохранить версию")
                }
            }
        )
    }

    // Version History Dialog
    if (showVersionHistoryDialog) {
        AlertDialog(
            onDismissRequest = { showVersionHistoryDialog = false },
            containerColor = SurfaceElevated,
            shape = RoundedCornerShape(18.dp),
            title = {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "Сохранения текста",
                        style = MaterialTheme.typography.titleLarge,
                        color = TextPrimary
                    )
                    Text(
                        text = if (blockData.revisions.isEmpty()) {
                            "Пока нет сохранённых версий"
                        } else {
                            "Всего версий: ${blockData.revisions.size}"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = CyanAccent
                    )
                }
            },
            text = {
                if (blockData.revisions.isEmpty()) {
                    Text(
                        text = "Версии сохраняются автоматически при редактировании и закрытии блока. Также вы можете в любой момент сохранить именованную версию через значок закладки сверху.",
                        style = MaterialTheme.typography.bodySmall,
                        color = TextSecondary
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 360.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(blockData.revisions, key = { it.id }) { rev ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = ObsidianBg,
                                border = BorderStroke(0.6.dp, DividerHairline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = rev.label.ifBlank { "Сохранение" },
                                                style = MaterialTheme.typography.titleSmall,
                                                color = TextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = buildString {
                                                    append(NoteBlockCodec.formatDateTimeShort(rev.savedAt))
                                                    rev.dateMillis?.let {
                                                        append(" · дата ")
                                                        append(NoteBlockCodec.formatDateShort(it))
                                                    }
                                                },
                                                style = MaterialTheme.typography.labelSmall,
                                                color = TextMuted
                                            )
                                        }
                                        IconButton(onClick = { onDeleteRevision(rev.id) }) {
                                            OutlinedIconRing(
                                                imageVector = Icons.Outlined.Delete,
                                                contentDescription = "Удалить сохранение",
                                                tint = TextMuted,
                                                ringSize = 26.dp,
                                                iconSize = 15.dp
                                            )
                                        }
                                    }

                                    RichNoteContent(
                                        text = rev.text,
                                        textColor = TextSecondary,
                                        maxBlocksToShow = 4
                                    )

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                onRestoreRevision(rev)
                                                saveFeedbackText = "Восстановлено"
                                                showVersionHistoryDialog = false
                                            },
                                            modifier = Modifier.testTag("restore_version_${rev.id}")
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Restore,
                                                contentDescription = null,
                                                tint = CyanAccent,
                                                modifier = Modifier.size(16.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Восстановить", color = CyanAccent)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showVersionHistoryDialog = false }) {
                    Text("Закрыть", color = TextPrimary)
                }
            }
        )
    }
}

@Composable
private fun NotesToolbarChip(
    icon: ImageVector,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) CyanAccent.copy(alpha = 0.16f) else SurfaceCard,
        border = BorderStroke(
            width = 0.6.dp,
            color = if (active) CyanAccent.copy(alpha = 0.65f) else DividerHairline
        ),
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (active) CyanAccent else TextSecondary,
                modifier = Modifier.size(17.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (active) CyanAccent else TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun BentoThoughtTile(
    index: Int,
    data: NoteBlockData,
    placeholder: String,
    canDelete: Boolean,
    onOpenFullScreen: () -> Unit,
    onDelete: () -> Unit
) {
    val tileShape = RoundedCornerShape(18.dp)
    val indexLabel = remember(index) { String.format("%02d", index + 1) }

    Surface(
        shape = tileShape,
        color = SurfaceCard,
        border = BorderStroke(0.75.dp, WhiteAccent.copy(alpha = 0.14f)),
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 4.dp,
                shape = tileShape,
                ambientColor = Color.Black,
                spotColor = Color.Black
            )
            .clip(tileShape)
            .clickable(onClick = onOpenFullScreen)
            .testTag("bento_block_card_$index")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = ObsidianBg.copy(alpha = 0.65f),
                        border = BorderStroke(0.6.dp, WhiteAccent.copy(alpha = 0.2f))
                    ) {
                        Text(
                            text = indexLabel,
                            style = CodeTextStyle.copy(
                                color = CyanAccent,
                                fontWeight = FontWeight.Medium
                            ),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }

                    data.dateMillis?.let { millis ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarToday,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = NoteBlockCodec.formatDateShort(millis),
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted
                            )
                        }
                    }

                    if (data.revisions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = CyanAccent.copy(alpha = 0.12f)
                        ) {
                            Text(
                                text = "${data.revisions.size} сохр.",
                                style = MaterialTheme.typography.labelSmall,
                                color = CyanAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }

                if (canDelete) {
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("bento_block_delete_$index")
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "Удалить блок",
                            tint = TextMuted,
                            ringSize = 26.dp,
                            iconSize = 15.dp
                        )
                    }
                }
            }

            if (data.text.isBlank()) {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyLarge,
                    color = TextMuted,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(end = 8.dp, top = 2.dp, bottom = 4.dp)
                )
            } else {
                RichNoteContent(
                    text = data.text,
                    textColor = TextPrimary,
                    maxBlocksToShow = 8,
                    modifier = Modifier.padding(end = 8.dp, top = 2.dp, bottom = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun BentoAddThoughtTile(
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Surface(
        shape = shape,
        color = SurfaceCard.copy(alpha = 0.55f),
        border = BorderStroke(0.85.dp, WhiteAccent.copy(alpha = 0.24f)),
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 68.dp)
            .buttonDepthShadow(shape = shape, elevation = 6.dp)
            .clip(shape)
            .clickable(onClick = onClick)
            .testTag("bento_add_tile")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedIconRing(
                imageVector = Icons.Outlined.Add,
                contentDescription = null,
                tint = WhiteAccent,
                ringSize = 28.dp,
                iconSize = 16.dp
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = "Добавить мысль",
                style = MaterialTheme.typography.titleSmall,
                color = TextPrimary
            )
        }
    }
}

// --- Notes-style bullet & nested sub-point editing helpers ---

private fun findCurrentLineRange(text: String, cursor: Int): IntRange {
    val safeCursor = cursor.coerceIn(0, text.length)
    val lineStart = text.lastIndexOf('\n', (safeCursor - 1).coerceAtLeast(0)).let { idx ->
        if (safeCursor == 0 || idx < 0) 0 else idx + 1
    }
    val lineEnd = text.indexOf('\n', safeCursor).let { idx ->
        if (idx < 0) text.length else idx
    }
    return lineStart..lineEnd
}

private fun toggleBulletOnCurrentLine(value: TextFieldValue): TextFieldValue {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    val range = findCurrentLineRange(text, cursor)
    val line = text.substring(range.first, range.last)
    val trimmed = line.trimStart()
    val newLine = when {
        trimmed.startsWith("• ") -> trimmed.removePrefix("• ")
        trimmed.startsWith("– ") -> "• " + trimmed.removePrefix("– ")
        trimmed.startsWith("— ") -> "• " + trimmed.removePrefix("— ")
        trimmed.startsWith("◦ ") -> "• " + trimmed.removePrefix("◦ ")
        trimmed.startsWith("▪ ") -> "• " + trimmed.removePrefix("▪ ")
        trimmed.startsWith("- ") || trimmed.startsWith("* ") -> "• " + trimmed.drop(2)
        else -> "• $trimmed"
    }
    val delta = newLine.length - line.length
    val updatedText = text.substring(0, range.first) + newLine + text.substring(range.last)
    val newCursor = (cursor + delta).coerceIn(range.first, range.first + newLine.length)
    return TextFieldValue(text = updatedText, selection = TextRange(newCursor))
}

private fun addOrIndentSubPoint(value: TextFieldValue): TextFieldValue {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    val range = findCurrentLineRange(text, cursor)
    val line = text.substring(range.first, range.last)
    val leadingSpaces = line.takeWhile { it == ' ' }.length
    val trimmed = line.trimStart()

    // If current line already has content & cursor is at its end, insert a fresh dash sub-point line below!
    if (trimmed.isNotEmpty() && cursor == range.last && hasListPrefix(trimmed)) {
        val nextIndent = (leadingSpaces + 2).coerceAtMost(6)
        val marker = markerForIndent(nextIndent)
        val insertion = "\n" + " ".repeat(nextIndent) + marker
        val updatedText = text.substring(0, cursor) + insertion + text.substring(cursor)
        return TextFieldValue(text = updatedText, selection = TextRange(cursor + insertion.length))
    }

    // Otherwise indent current line one sub-level deeper with dash marker
    val nextIndent = (leadingSpaces + 2).coerceAtMost(6)
    val contentWithoutMarker = stripListMarker(trimmed)
    val marker = markerForIndent(nextIndent)
    val newLine = " ".repeat(nextIndent) + marker + contentWithoutMarker
    val delta = newLine.length - line.length
    val updatedText = text.substring(0, range.first) + newLine + text.substring(range.last)
    val newCursor = (cursor + delta).coerceIn(range.first, range.first + newLine.length)
    return TextFieldValue(text = updatedText, selection = TextRange(newCursor))
}

private fun outdentCurrentLine(value: TextFieldValue): TextFieldValue {
    val text = value.text
    val cursor = value.selection.start.coerceIn(0, text.length)
    val range = findCurrentLineRange(text, cursor)
    val line = text.substring(range.first, range.last)
    val leadingSpaces = line.takeWhile { it == ' ' }.length
    val trimmed = line.trimStart()
    val contentWithoutMarker = stripListMarker(trimmed)

    val newLine = when {
        leadingSpaces >= 2 -> {
            val nextIndent = (leadingSpaces - 2).coerceAtLeast(0)
            " ".repeat(nextIndent) + markerForIndent(nextIndent) + contentWithoutMarker
        }
        hasListPrefix(trimmed) -> contentWithoutMarker
        else -> line
    }
    val delta = newLine.length - line.length
    val updatedText = text.substring(0, range.first) + newLine + text.substring(range.last)
    val newCursor = (cursor + delta).coerceIn(range.first, range.first + newLine.length)
    return TextFieldValue(text = updatedText, selection = TextRange(newCursor))
}

private fun handleSmartListEnter(
    previous: TextFieldValue,
    updated: TextFieldValue
): TextFieldValue {
    // Only intercept a single inserted '\n'
    if (updated.text.length != previous.text.length + 1) return updated
    val newCursor = updated.selection.start
    if (newCursor <= 0 || updated.text[newCursor - 1] != '\n') return updated

    val prevLineStart = updated.text.lastIndexOf('\n', (newCursor - 2).coerceAtLeast(0)).let { idx ->
        if (newCursor == 1 || idx < 0) 0 else idx + 1
    }
    val prevLine = updated.text.substring(prevLineStart, newCursor - 1)
    val indent = prevLine.takeWhile { it == ' ' }
    val trimmed = prevLine.trimStart()

    val numberedMatch = Regex("""^(\d+)([.)])\s(.*)$""").find(trimmed)
    val prefixAndRest: Pair<String, String>? = when {
        trimmed.startsWith("• ") -> "$indent• " to trimmed.removePrefix("• ")
        trimmed.startsWith("– ") -> "$indent– " to trimmed.removePrefix("– ")
        trimmed.startsWith("— ") -> "$indent– " to trimmed.removePrefix("— ")
        trimmed.startsWith("◦ ") -> "$indent– " to trimmed.removePrefix("◦ ")
        trimmed.startsWith("▪ ") -> "$indent– " to trimmed.removePrefix("▪ ")
        trimmed.startsWith("- ") -> "$indent– " to trimmed.removePrefix("- ")
        numberedMatch != null -> {
            val nextNum = (numberedMatch.groupValues[1].toIntOrNull() ?: 1) + 1
            val sep = numberedMatch.groupValues[2]
            "$indent$nextNum$sep " to numberedMatch.groupValues[3]
        }
        else -> null
    }

    if (prefixAndRest == null) return updated
    val (nextPrefix, restContent) = prefixAndRest

    // Pressing Enter on an empty bullet cleanly ends the list
    if (restContent.isBlank()) {
        val cleaned = updated.text.substring(0, prevLineStart) + updated.text.substring(newCursor)
        return TextFieldValue(text = cleaned, selection = TextRange(prevLineStart))
    }

    val withNextBullet = updated.text.substring(0, newCursor) + nextPrefix + updated.text.substring(newCursor)
    return TextFieldValue(
        text = withNextBullet,
        selection = TextRange(newCursor + nextPrefix.length)
    )
}

private fun hasListPrefix(trimmed: String): Boolean =
    trimmed.startsWith("• ") ||
        trimmed.startsWith("– ") ||
        trimmed.startsWith("— ") ||
        trimmed.startsWith("◦ ") ||
        trimmed.startsWith("▪ ") ||
        trimmed.startsWith("- ") ||
        trimmed.startsWith("* ")

private fun markerForIndent(indentSpaces: Int): String = when {
    indentSpaces <= 0 -> "• "
    else -> "– "
}

private fun stripListMarker(trimmed: String): String = when {
    trimmed.startsWith("• ") -> trimmed.removePrefix("• ")
    trimmed.startsWith("– ") -> trimmed.removePrefix("– ")
    trimmed.startsWith("— ") -> trimmed.removePrefix("— ")
    trimmed.startsWith("◦ ") -> trimmed.removePrefix("◦ ")
    trimmed.startsWith("▪ ") -> trimmed.removePrefix("▪ ")
    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> trimmed.drop(2)
    else -> trimmed
}

private fun formatBlocksCountRu(count: Int): String {
    val mod100 = count % 100
    val mod10 = count % 10
    val word = when {
        mod100 in 11..14 -> "блоков"
        mod10 == 1 -> "блок"
        mod10 in 2..4 -> "блока"
        else -> "блоков"
    }
    return "$count $word"
}
