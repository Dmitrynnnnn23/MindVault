package com.example.ui.screens

import android.graphics.Paint
import android.graphics.Typeface
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FactCheck
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.res.ResourcesCompat
import coil.compose.AsyncImage
import com.example.R
import com.example.data.llm.DiagramEdge
import com.example.data.llm.DiagramNode
import com.example.data.llm.DiagramSpec
import com.example.data.local.AiArtifactKind
import com.example.data.local.KnowledgeGapEntity
import com.example.data.local.TopicAiArtifactEntity
import com.example.data.local.TopicEntity
import com.example.data.preferences.UserSettings
import com.example.ui.components.ElevatedPrimaryButton
import com.example.ui.components.OutlinedIconRing
import com.example.ui.components.TechCard
import com.example.ui.components.buttonDepthShadow
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.BorderSubtle
import com.example.ui.theme.CodeTextStyle
import com.example.ui.theme.CoralRedAccent
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.EmeraldAccent
import com.example.ui.theme.IndigoAccent
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.SurfaceLow
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary
import com.example.ui.theme.VioletAccent
import com.example.ui.theme.WhiteAccent
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

private enum class AiStudioTab(val label: String) {
    CHECK("Проверка"),
    DIAGRAMS("Диаграммы"),
    IMAGES("Картинки")
}

@Composable
fun TopicAiStudioSection(
    topic: TopicEntity,
    gaps: List<KnowledgeGapEntity>,
    artifacts: List<TopicAiArtifactEntity>,
    settings: UserSettings,
    isLlmBusy: Boolean,
    onRunKnowledgeCheck: (customFocus: String) -> Unit,
    onGenerateDiagram: (instruction: String) -> Unit,
    onRefineDiagram: (artifact: TopicAiArtifactEntity, instruction: String) -> Unit,
    onSaveEditedDiagram: (artifact: TopicAiArtifactEntity, updatedSpec: DiagramSpec) -> Unit,
    onGenerateImage: (prompt: String) -> Unit,
    onRegenerateImage: (artifact: TopicAiArtifactEntity, feedback: String) -> Unit,
    onDeleteArtifact: (TopicAiArtifactEntity) -> Unit,
    modifier: Modifier = Modifier
) {
    var activeTab by rememberSaveable { mutableStateOf(AiStudioTab.CHECK) }
    var checkFocus by rememberSaveable { mutableStateOf("") }
    var diagramPrompt by rememberSaveable { mutableStateOf("") }
    var imagePrompt by rememberSaveable { mutableStateOf("") }

    var editingDiagramArtifact by remember { mutableStateOf<Pair<TopicAiArtifactEntity, DiagramSpec>?>(null) }
    var refiningDiagramArtifact by remember { mutableStateOf<TopicAiArtifactEntity?>(null) }
    var regeneratingImageArtifact by remember { mutableStateOf<TopicAiArtifactEntity?>(null) }
    var fullscreenImageArtifact by remember { mutableStateOf<TopicAiArtifactEntity?>(null) }

    val checks = remember(artifacts) { artifacts.filter { it.kind == AiArtifactKind.KNOWLEDGE_CHECK } }
    val diagrams = remember(artifacts) { artifacts.filter { it.kind == AiArtifactKind.DIAGRAM } }
    val images = remember(artifacts) { artifacts.filter { it.kind == AiArtifactKind.IMAGE } }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 36.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!settings.isLlmConfigured) {
            item(key = "llm_not_configured") {
                TechCard(
                    modifier = Modifier.fillMaxWidth(),
                    borderColor = AmberAccent.copy(alpha = 0.55f)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Key,
                            contentDescription = null,
                            tint = AmberAccent,
                            ringSize = 34.dp,
                            iconSize = 18.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "API-ключ LLM не настроен",
                                style = MaterialTheme.typography.titleSmall,
                                color = AmberAccent
                            )
                            Text(
                                text = "Добавьте и проверьте рабочий API-ключ на вкладке «Сервисы», чтобы проверять знания и создавать диаграммы с картинками.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                }
            }
        } else {
            item(key = "llm_active_banner") {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard,
                    border = BorderStroke(
                        1.dp,
                        if (settings.llmKeyVerified) EmeraldAccent.copy(alpha = 0.45f) else BorderSubtle
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.AutoAwesome,
                                contentDescription = null,
                                tint = if (settings.llmKeyVerified) EmeraldAccent else CyanAccent,
                                ringSize = 28.dp,
                                iconSize = 15.dp
                            )
                            Text(
                                text = settings.llmVerifiedLabel.ifBlank {
                                    "${settings.llmProvider.displayName} · ${settings.llmTextModel}"
                                },
                                style = CodeTextStyle.copy(color = TextPrimary),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        if (isLlmBusy) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = CyanAccent
                            )
                        }
                    }
                }
            }
        }

        // Segmented sub-tabs
        item(key = "ai_tabs") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                AiStudioTab.entries.forEach { tab ->
                    val selected = activeTab == tab
                    val count = when (tab) {
                        AiStudioTab.CHECK -> checks.size
                        AiStudioTab.DIAGRAMS -> diagrams.size
                        AiStudioTab.IMAGES -> images.size
                    }
                    val accent = when (tab) {
                        AiStudioTab.CHECK -> EmeraldAccent
                        AiStudioTab.DIAGRAMS -> CyanAccent
                        AiStudioTab.IMAGES -> VioletAccent
                    }
                    val bgColor by animateColorAsState(
                        targetValue = if (selected) accent.copy(alpha = 0.2f) else SurfaceCard,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "ai_tab_bg"
                    )
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) accent else BorderSubtle,
                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                        label = "ai_tab_border"
                    )
                    val labelColor by animateColorAsState(
                        targetValue = if (selected) accent else TextSecondary,
                        animationSpec = tween(180, easing = FastOutSlowInEasing),
                        label = "ai_tab_label"
                    )
                    Surface(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { activeTab = tab }
                            .testTag("ai_tab_${tab.name.lowercase()}"),
                        shape = RoundedCornerShape(12.dp),
                        color = bgColor,
                        border = BorderStroke(1.dp, borderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 14.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (count > 0) "${tab.label} ($count)" else tab.label,
                                style = MaterialTheme.typography.labelLarge,
                                color = labelColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        when (activeTab) {
            AiStudioTab.CHECK -> {
                item(key = "check_controls") {
                    TechCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = EmeraldAccent.copy(alpha = 0.4f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.FactCheck,
                                contentDescription = null,
                                tint = EmeraldAccent,
                                ringSize = 32.dp,
                                iconSize = 17.dp
                            )
                            Text(
                                text = "Проверка понимания через LLM",
                                style = MaterialTheme.typography.titleMedium,
                                color = EmeraldAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Модель проанализирует ваши разделы «Что выучил», «Что понял своими словами», мысли и пробелы (${gaps.size}) и вернёт короткий структурированный разбор с оценкой.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = checkFocus,
                            onValueChange = { checkFocus = it },
                            label = { Text("На чём сфокусироваться (опционально)") },
                            placeholder = { Text("Например: проверь математическую точность и краевые случаи") },
                            singleLine = false,
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("llm_check_focus_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ElevatedPrimaryButton(
                            onClick = {
                                onRunKnowledgeCheck(checkFocus)
                                checkFocus = ""
                            },
                            enabled = settings.isLlmConfigured && !isLlmBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("llm_run_check_button")
                        ) {
                            if (isLlmBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Проверяю знания...")
                            } else {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.AutoAwesome,
                                    contentDescription = null,
                                    tint = if (settings.isLlmConfigured) ObsidianBg else TextMuted,
                                    ringColor = if (settings.isLlmConfigured) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                                    ringSize = 24.dp,
                                    iconSize = 14.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Проверить знания")
                            }
                        }
                    }
                }

                if (checks.isEmpty()) {
                    item(key = "checks_empty") {
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Проверок по теме «${topic.title}» пока нет. Заполните конспект и нажмите «Проверить знания».",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(checks, key = { it.id }) { check ->
                        KnowledgeCheckArtifactCard(
                            artifact = check,
                            onDelete = { onDeleteArtifact(check) }
                        )
                    }
                }
            }

            AiStudioTab.DIAGRAMS -> {
                item(key = "diagram_controls") {
                    TechCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = CyanAccent.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Hub,
                                contentDescription = null,
                                tint = CyanAccent,
                                ringSize = 32.dp,
                                iconSize = 17.dp
                            )
                            Text(
                                text = "Интерактивные диаграммы знаний",
                                style = MaterialTheme.typography.titleMedium,
                                color = CyanAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "LLM построит схему концепций и связей. Любую диаграмму можно править вручную (узлы, подписи, связи) или попросить LLM переделать.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = diagramPrompt,
                            onValueChange = { diagramPrompt = it },
                            label = { Text("Какую диаграмму построить?") },
                            placeholder = { Text("Например: блок-схема алгоритма / mindmap связей / архитектура") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("llm_diagram_prompt_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ElevatedPrimaryButton(
                            onClick = {
                                onGenerateDiagram(diagramPrompt)
                                diagramPrompt = ""
                            },
                            enabled = settings.isLlmConfigured && !isLlmBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("llm_generate_diagram_button")
                        ) {
                            if (isLlmBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Строю диаграмму...")
                            } else {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Hub,
                                    contentDescription = null,
                                    tint = if (settings.isLlmConfigured) ObsidianBg else TextMuted,
                                    ringColor = if (settings.isLlmConfigured) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                                    ringSize = 24.dp,
                                    iconSize = 14.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Создать диаграмму")
                            }
                        }
                    }
                }

                if (diagrams.isEmpty()) {
                    item(key = "diagrams_empty") {
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Диаграмм по этой теме пока нет. Создайте первую — она откроется как интерактивная схема, которую можно свободно редактировать.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(diagrams, key = { it.id }) { artifact ->
                        val spec = remember(artifact.content) {
                            DiagramSpec.fromJsonString(artifact.content, fallbackTitle = artifact.title)
                        }
                        if (spec != null) {
                            DiagramArtifactCard(
                                artifact = artifact,
                                spec = spec,
                                isBusy = isLlmBusy,
                                onEditManual = { editingDiagramArtifact = artifact to spec },
                                onRefineWithLlm = { refiningDiagramArtifact = artifact },
                                onDelete = { onDeleteArtifact(artifact) }
                            )
                        }
                    }
                }
            }

            AiStudioTab.IMAGES -> {
                item(key = "image_controls") {
                    TechCard(
                        modifier = Modifier.fillMaxWidth(),
                        borderColor = VioletAccent.copy(alpha = 0.45f)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                                tint = VioletAccent,
                                ringSize = 32.dp,
                                iconSize = 17.dp
                            )
                            Text(
                                text = "Картинки знаний через LLM",
                                style = MaterialTheme.typography.titleMedium,
                                color = VioletAccent
                            )
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Сгенерируйте визуальную инфографику или образ-ассоциацию для запоминания. Если картинка не понравится — нажмите «Переделать» и укажите правки.",
                            style = MaterialTheme.typography.bodySmall,
                            color = TextSecondary
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        OutlinedTextField(
                            value = imagePrompt,
                            onValueChange = { imagePrompt = it },
                            label = { Text("Описание картинки (опционально)") },
                            placeholder = { Text("Например: наглядная схема градиентного спуска на рельефе") },
                            maxLines = 3,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("llm_image_prompt_input")
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                        ElevatedPrimaryButton(
                            onClick = {
                                onGenerateImage(imagePrompt)
                                imagePrompt = ""
                            },
                            enabled = settings.isLlmConfigured && !isLlmBusy,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("llm_generate_image_button")
                        ) {
                            if (isLlmBusy) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = ObsidianBg
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Генерирую картинку...")
                            } else {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = null,
                                    tint = if (settings.isLlmConfigured) ObsidianBg else TextMuted,
                                    ringColor = if (settings.isLlmConfigured) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                                    ringSize = 24.dp,
                                    iconSize = 14.dp
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Создать картинку")
                            }
                        }
                    }
                }

                if (images.isEmpty()) {
                    item(key = "images_empty") {
                        TechCard(modifier = Modifier.fillMaxWidth()) {
                            Text(
                                text = "Сгенерированных картинок по теме «${topic.title}» пока нет.",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                    }
                } else {
                    items(images, key = { it.id }) { img ->
                        KnowledgeImageArtifactCard(
                            artifact = img,
                            isBusy = isLlmBusy,
                            onPreview = { fullscreenImageArtifact = img },
                            onRegenerate = { regeneratingImageArtifact = img },
                            onDelete = { onDeleteArtifact(img) }
                        )
                    }
                }
            }
        }
    }

    editingDiagramArtifact?.let { (artifact, spec) ->
        DiagramManualEditorDialog(
            initialSpec = spec,
            onDismiss = { editingDiagramArtifact = null },
            onSave = { updated ->
                onSaveEditedDiagram(artifact, updated)
                editingDiagramArtifact = null
            }
        )
    }

    refiningDiagramArtifact?.let { artifact ->
        AiFeedbackDialog(
            title = "Переделать диаграмму через LLM",
            hint = "Что изменить? Например: добавь узел «Ошибки», убери лишние связи, сделай схему иерархической",
            confirmText = "Переделать",
            accent = CyanAccent,
            onDismiss = { refiningDiagramArtifact = null },
            onConfirm = { feedback ->
                onRefineDiagram(artifact, feedback)
                refiningDiagramArtifact = null
            }
        )
    }

    regeneratingImageArtifact?.let { artifact ->
        AiFeedbackDialog(
            title = "Переделать картинку",
            hint = "Что не понравилось? Например: меньше текста, крупнее ключевые блоки, более контрастная инфографика",
            confirmText = "Перегенерировать",
            accent = VioletAccent,
            onDismiss = { regeneratingImageArtifact = null },
            onConfirm = { feedback ->
                onRegenerateImage(artifact, feedback)
                regeneratingImageArtifact = null
            }
        )
    }

    fullscreenImageArtifact?.let { artifact ->
        AlertDialog(
            onDismissRequest = { fullscreenImageArtifact = null },
            containerColor = SurfaceElevated,
            shape = RoundedCornerShape(20.dp),
            title = {
                Column {
                    Text(
                        text = artifact.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = TextPrimary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LlmModelBadge(modelName = artifact.modelName, accent = VioletAccent)
                }
            },
            text = {
                AsyncImage(
                    model = File(artifact.content),
                    contentDescription = artifact.title,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(ObsidianBg)
                )
            },
            confirmButton = {
                TextButton(onClick = { fullscreenImageArtifact = null }) {
                    Text("Закрыть", color = CyanAccent)
                }
            }
        )
    }
}

@Composable
private fun LlmModelBadge(
    modelName: String,
    accent: Color
) {
    Surface(
        shape = RoundedCornerShape(8.dp),
        color = accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Text(
            text = "LLM: ${modelName.ifBlank { "не указана" }}",
            style = CodeTextStyle.copy(color = accent),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun KnowledgeCheckArtifactCard(
    artifact: TopicAiArtifactEntity,
    onDelete: () -> Unit
) {
    val dateLabel = remember(artifact.createdAt) {
        SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault()).format(Date(artifact.createdAt))
    }

    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("knowledge_check_card_${artifact.id}"),
        borderColor = EmeraldAccent.copy(alpha = 0.4f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                LlmModelBadge(modelName = artifact.modelName, accent = EmeraldAccent)
            }
            IconButton(onClick = onDelete) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Удалить проверку",
                    tint = TextMuted,
                    ringSize = 30.dp,
                    iconSize = 16.dp
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = artifact.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary
        )
        Text(
            text = dateLabel,
            style = MaterialTheme.typography.labelSmall,
            color = TextMuted
        )
        Spacer(modifier = Modifier.height(10.dp))
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ObsidianBg,
            border = BorderStroke(1.dp, BorderSubtle),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(
                text = artifact.content,
                style = MaterialTheme.typography.bodyMedium,
                color = TextPrimary,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

@Composable
private fun DiagramArtifactCard(
    artifact: TopicAiArtifactEntity,
    spec: DiagramSpec,
    isBusy: Boolean,
    onEditManual: () -> Unit,
    onRefineWithLlm: () -> Unit,
    onDelete: () -> Unit
) {
    var selectedNodeId by remember(spec) { mutableStateOf<String?>(null) }
    val selectedNode = remember(spec, selectedNodeId) {
        spec.nodes.firstOrNull { it.id == selectedNodeId }
    }

    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("diagram_card_${artifact.id}"),
        borderColor = CyanAccent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = spec.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = TextPrimary
                )
                Spacer(modifier = Modifier.height(4.dp))
                LlmModelBadge(modelName = artifact.modelName, accent = CyanAccent)
            }
            IconButton(onClick = onDelete) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Удалить диаграмму",
                    tint = TextMuted,
                    ringSize = 30.dp,
                    iconSize = 16.dp
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        InteractiveDiagramCanvas(
            spec = spec,
            selectedNodeId = selectedNodeId,
            onSelectNode = { selectedNodeId = if (selectedNodeId == it) null else it },
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg)
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (selectedNode != null) {
            val accent = diagramTagColor(selectedNode.colorTag)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = accent.copy(alpha = 0.12f),
                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = selectedNode.label,
                        style = MaterialTheme.typography.titleSmall,
                        color = accent
                    )
                    if (selectedNode.detail.isNotBlank()) {
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = selectedNode.detail,
                            style = MaterialTheme.typography.bodySmall,
                            color = TextPrimary
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
        } else {
            Text(
                text = "Нажмите на узел, чтобы увидеть пояснение · Масштаб и панорамирование жестами",
                style = MaterialTheme.typography.labelSmall,
                color = TextMuted
            )
            Spacer(modifier = Modifier.height(8.dp))
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = onEditManual,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .weight(1f)
                    .buttonDepthShadow(shape = RoundedCornerShape(12.dp), elevation = 6.dp)
                    .testTag("diagram_edit_manual_${artifact.id}"),
                border = BorderStroke(0.75.dp, CyanAccent.copy(alpha = 0.7f))
            ) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    tint = CyanAccent,
                    ringSize = 24.dp,
                    iconSize = 13.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Править", color = CyanAccent)
            }
            ElevatedPrimaryButton(
                onClick = onRefineWithLlm,
                enabled = !isBusy,
                modifier = Modifier
                    .weight(1f)
                    .testTag("diagram_refine_llm_${artifact.id}")
            ) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                    tint = if (!isBusy) ObsidianBg else TextMuted,
                    ringColor = if (!isBusy) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                    ringSize = 24.dp,
                    iconSize = 13.dp
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("Переделать")
            }
        }
    }
}

@Composable
private fun InteractiveDiagramCanvas(
    spec: DiagramSpec,
    selectedNodeId: String?,
    onSelectNode: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val monoTypeface = remember(context) {
        runCatching { ResourcesCompat.getFont(context, R.font.jetbrains_mono) }.getOrNull()
            ?: Typeface.MONOSPACE
    }
    var scale by remember(spec) { mutableFloatStateOf(1f) }
    var pan by remember(spec) { mutableStateOf(Offset.Zero) }
    var lastCanvasSize by remember { mutableStateOf(Size.Zero) }

    val normalizedPositions = remember(spec) { computeDiagramNormalizedPositions(spec) }

    Canvas(
        modifier = modifier
            .pointerInput(spec) {
                detectTransformGestures { _, gesturePan, gestureZoom, _ ->
                    scale = (scale * gestureZoom).coerceIn(0.6f, 2.4f)
                    pan = Offset(
                        x = (pan.x + gesturePan.x).coerceIn(-600f, 600f),
                        y = (pan.y + gesturePan.y).coerceIn(-600f, 600f)
                    )
                }
            }
            .pointerInput(spec, scale, pan) {
                detectTapGestures { tapOffset ->
                    if (lastCanvasSize.width <= 0f || lastCanvasSize.height <= 0f) return@detectTapGestures
                    val center = Offset(lastCanvasSize.width / 2f, lastCanvasSize.height / 2f)
                    var bestId: String? = null
                    var bestDist = Float.MAX_VALUE
                    spec.nodes.forEach { node ->
                        val norm = normalizedPositions[node.id] ?: Offset(0.5f, 0.5f)
                        val base = Offset(
                            x = norm.x * lastCanvasSize.width,
                            y = norm.y * lastCanvasSize.height
                        )
                        val screen = Offset(
                            x = (base.x - center.x) * scale + center.x + pan.x,
                            y = (base.y - center.y) * scale + center.y + pan.y
                        )
                        val d = hypot(tapOffset.x - screen.x, tapOffset.y - screen.y)
                        if (d < 85f * scale && d < bestDist) {
                            bestDist = d
                            bestId = node.id
                        }
                    }
                    if (bestId != null) {
                        onSelectNode(bestId!!)
                    }
                }
            }
    ) {
        lastCanvasSize = size
        val center = Offset(size.width / 2f, size.height / 2f)

        // Subtle dark-tech dot grid
        val step = 36f
        var gx = 18f
        while (gx < size.width) {
            var gy = 18f
            while (gy < size.height) {
                drawCircle(
                    color = BorderSubtle.copy(alpha = 0.35f),
                    radius = 1.4f,
                    center = Offset(gx, gy)
                )
                gy += step
            }
            gx += step
        }

        fun toScreen(nodeId: String): Offset {
            val norm = normalizedPositions[nodeId] ?: Offset(0.5f, 0.5f)
            val base = Offset(norm.x * size.width, norm.y * size.height)
            return Offset(
                x = (base.x - center.x) * scale + center.x + pan.x,
                y = (base.y - center.y) * scale + center.y + pan.y
            )
        }

        val edgeLabelPaint = Paint().apply {
            isAntiAlias = true
            color = TextSecondary.toArgb()
            textSize = (23f * scale).coerceIn(17f, 30f)
            typeface = monoTypeface
            textAlign = Paint.Align.CENTER
        }

        // Draw directed edges
        spec.edges.forEach { edge ->
            val from = toScreen(edge.fromId)
            val to = toScreen(edge.toId)
            val angle = atan2(to.y - from.y, to.x - from.x)
            val boxOffset = 46f * scale
            val start = Offset(from.x + cos(angle) * boxOffset, from.y + sin(angle) * boxOffset)
            val end = Offset(to.x - cos(angle) * boxOffset, to.y - sin(angle) * boxOffset)

            drawLine(
                color = IndigoAccent.copy(alpha = 0.72f),
                start = start,
                end = end,
                strokeWidth = 2.6f * scale
            )

            // Arrowhead
            val arrowLen = 13f * scale
            val arrowAngle = 0.45f
            val path = Path().apply {
                moveTo(end.x, end.y)
                lineTo(
                    end.x - arrowLen * cos(angle - arrowAngle),
                    end.y - arrowLen * sin(angle - arrowAngle)
                )
                lineTo(
                    end.x - arrowLen * cos(angle + arrowAngle),
                    end.y - arrowLen * sin(angle + arrowAngle)
                )
                close()
            }
            drawPath(path = path, color = CyanAccent.copy(alpha = 0.9f))

            if (edge.label.isNotBlank()) {
                val mid = Offset((start.x + end.x) / 2f, (start.y + end.y) / 2f - 6f)
                drawContext.canvas.nativeCanvas.drawText(
                    edge.label.take(18),
                    mid.x,
                    mid.y,
                    edgeLabelPaint
                )
            }
        }

        val nodeTextPaint = Paint().apply {
            isAntiAlias = true
            color = TextPrimary.toArgb()
            textSize = (26f * scale).coerceIn(19f, 36f)
            typeface = Typeface.create(monoTypeface, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        // Draw nodes
        spec.nodes.forEach { node ->
            val pos = toScreen(node.id)
            val accent = diagramTagColor(node.colorTag)
            val isSelected = node.id == selectedNodeId
            val displayLabel = node.label.take(22)
            val textWidth = nodeTextPaint.measureText(displayLabel)
            val boxW = (textWidth + 40f * scale).coerceIn(135f * scale, 290f * scale)
            val boxH = 56f * scale
            val topLeft = Offset(pos.x - boxW / 2f, pos.y - boxH / 2f)

            if (isSelected) {
                drawRoundRect(
                    color = accent.copy(alpha = 0.25f),
                    topLeft = Offset(topLeft.x - 6f, topLeft.y - 6f),
                    size = Size(boxW + 12f, boxH + 12f),
                    cornerRadius = CornerRadius(18f * scale, 18f * scale)
                )
            }

            drawRoundRect(
                color = SurfaceLow,
                topLeft = topLeft,
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(14f * scale, 14f * scale)
            )
            drawRoundRect(
                color = if (isSelected) accent else accent.copy(alpha = 0.72f),
                topLeft = topLeft,
                size = Size(boxW, boxH),
                cornerRadius = CornerRadius(14f * scale, 14f * scale),
                style = Stroke(width = if (isSelected) 3.2f * scale else 2f * scale)
            )

            drawContext.canvas.nativeCanvas.drawText(
                displayLabel,
                pos.x,
                pos.y + (nodeTextPaint.textSize * 0.35f),
                nodeTextPaint
            )
        }
    }
}

private fun computeDiagramNormalizedPositions(spec: DiagramSpec): Map<String, Offset> {
    val nodes = spec.nodes
    if (nodes.isEmpty()) return emptyMap()
    if (nodes.size == 1) return mapOf(nodes.first().id to Offset(0.5f, 0.5f))

    return when (spec.layout.uppercase()) {
        "MINDMAP" -> {
            val map = mutableMapOf<String, Offset>()
            map[nodes.first().id] = Offset(0.5f, 0.5f)
            val outer = nodes.drop(1)
            outer.forEachIndexed { idx, node ->
                val angle = (2.0 * PI * idx / outer.size) - PI / 2.0
                val x = (0.5 + 0.34 * cos(angle)).toFloat().coerceIn(0.14f, 0.86f)
                val y = (0.5 + 0.34 * sin(angle)).toFloat().coerceIn(0.14f, 0.86f)
                map[node.id] = Offset(x, y)
            }
            map
        }

        "HIERARCHY" -> {
            // BFS levels from roots (in-degree 0)
            val inDegree = nodes.associate { it.id to 0 }.toMutableMap()
            val adj = nodes.associate { it.id to mutableListOf<String>() }
            spec.edges.forEach { e ->
                inDegree[e.toId] = (inDegree[e.toId] ?: 0) + 1
                adj[e.fromId]?.add(e.toId)
            }
            val level = mutableMapOf<String, Int>()
            val queue = ArrayDeque<String>()
            val roots = nodes.filter { (inDegree[it.id] ?: 0) == 0 }.ifEmpty { listOf(nodes.first()) }
            roots.forEach {
                level[it.id] = 0
                queue.add(it.id)
            }
            while (queue.isNotEmpty()) {
                val curr = queue.removeFirst()
                val curLv = level[curr] ?: 0
                adj[curr].orEmpty().forEach { next ->
                    if (next !in level) {
                        level[next] = curLv + 1
                        queue.add(next)
                    }
                }
            }
            nodes.forEach { if (it.id !in level) level[it.id] = 1 }
            val byLevel = nodes.groupBy { level[it.id] ?: 0 }.toSortedMap()
            val totalLevels = byLevel.size.coerceAtLeast(1)
            val map = mutableMapOf<String, Offset>()
            byLevel.entries.forEachIndexed { rowIdx, (_, rowNodes) ->
                val y = if (totalLevels == 1) 0.5f else 0.16f + (0.68f * rowIdx / (totalLevels - 1))
                rowNodes.forEachIndexed { colIdx, node ->
                    val x = (colIdx + 1f) / (rowNodes.size + 1f)
                    map[node.id] = Offset(x.coerceIn(0.14f, 0.86f), y)
                }
            }
            map
        }

        else -> {
            // FLOW: 2-3 balanced rows left-to-right snake or clean grid
            val cols = if (nodes.size <= 4) 2 else 3
            val rows = (nodes.size + cols - 1) / cols
            val map = mutableMapOf<String, Offset>()
            nodes.forEachIndexed { idx, node ->
                val r = idx / cols
                val c = idx % cols
                val nodesInRow = if (r == rows - 1) nodes.size - r * cols else cols
                val x = (c + 1f) / (nodesInRow + 1f)
                val y = if (rows == 1) 0.5f else 0.18f + (0.64f * r / (rows - 1))
                map[node.id] = Offset(x.coerceIn(0.15f, 0.85f), y)
            }
            map
        }
    }
}

private fun diagramTagColor(tag: String): Color = when (tag.lowercase()) {
    "indigo" -> IndigoAccent
    "emerald", "green" -> EmeraldAccent
    "amber", "yellow", "orange" -> AmberAccent
    "violet", "purple" -> VioletAccent
    "coral", "red" -> CoralRedAccent
    else -> CyanAccent
}

@Composable
private fun KnowledgeImageArtifactCard(
    artifact: TopicAiArtifactEntity,
    isBusy: Boolean,
    onPreview: () -> Unit,
    onRegenerate: () -> Unit,
    onDelete: () -> Unit
) {
    val file = remember(artifact.content) { File(artifact.content) }

    TechCard(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("knowledge_image_card_${artifact.id}"),
        borderColor = VioletAccent.copy(alpha = 0.45f)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(modifier = Modifier.weight(1f)) {
                LlmModelBadge(modelName = artifact.modelName, accent = VioletAccent)
            }
            IconButton(onClick = onDelete) {
                OutlinedIconRing(
                    imageVector = Icons.Outlined.Delete,
                    contentDescription = "Удалить картинку",
                    tint = TextMuted,
                    ringSize = 30.dp,
                    iconSize = 16.dp
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = artifact.title,
            style = MaterialTheme.typography.titleSmall,
            color = TextPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(1f)
                .clip(RoundedCornerShape(14.dp))
                .background(ObsidianBg)
                .clickable(onClick = onPreview)
        ) {
            AsyncImage(
                model = file,
                contentDescription = artifact.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            OutlinedIconRing(
                imageVector = Icons.Outlined.ZoomIn,
                contentDescription = "Открыть крупно",
                tint = TextPrimary,
                ringSize = 34.dp,
                iconSize = 18.dp,
                containerColor = ObsidianBg.copy(alpha = 0.72f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(10.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        ElevatedPrimaryButton(
            onClick = onRegenerate,
            enabled = !isBusy,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("regenerate_image_button_${artifact.id}")
        ) {
            OutlinedIconRing(
                imageVector = Icons.Outlined.Refresh,
                contentDescription = null,
                tint = if (!isBusy) ObsidianBg else TextMuted,
                ringColor = if (!isBusy) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                ringSize = 24.dp,
                iconSize = 14.dp
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text("Не понравилось — переделать")
        }
    }
}

@Composable
private fun DiagramManualEditorDialog(
    initialSpec: DiagramSpec,
    onDismiss: () -> Unit,
    onSave: (DiagramSpec) -> Unit
) {
    val colorTags = listOf("cyan", "indigo", "emerald", "amber", "violet", "coral")
    val layouts = listOf("FLOW" to "Поток", "HIERARCHY" to "Иерархия", "MINDMAP" to "Mindmap")

    var title by remember(initialSpec) { mutableStateOf(initialSpec.title) }
    var layout by remember(initialSpec) { mutableStateOf(initialSpec.layout) }
    var nodes by remember(initialSpec) { mutableStateOf(initialSpec.nodes) }
    var edges by remember(initialSpec) { mutableStateOf(initialSpec.edges) }

    var newNodeLabel by remember { mutableStateOf("") }
    var newNodeDetail by remember { mutableStateOf("") }
    var newNodeColor by remember { mutableStateOf("cyan") }

    var edgeFromId by remember(nodes) { mutableStateOf(nodes.firstOrNull()?.id ?: "") }
    var edgeToId by remember(nodes) { mutableStateOf(nodes.getOrNull(1)?.id ?: nodes.firstOrNull()?.id ?: "") }
    var edgeLabel by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = { Text("Редактор диаграммы", color = TextPrimary) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Заголовок диаграммы") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Раскладка", style = MaterialTheme.typography.labelLarge, color = TextSecondary)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    layouts.forEach { (code, ruLabel) ->
                        FilterChip(
                            selected = layout.equals(code, ignoreCase = true),
                            onClick = { layout = code },
                            label = { Text(ruLabel) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.2f),
                                selectedLabelColor = CyanAccent
                            )
                        )
                    }
                }

                Text("Узлы (${nodes.size})", style = MaterialTheme.typography.labelLarge, color = CyanAccent)
                nodes.forEachIndexed { idx, node ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, diagramTagColor(node.colorTag).copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                OutlinedTextField(
                                    value = node.label,
                                    onValueChange = { updatedText ->
                                        nodes = nodes.toMutableList().also {
                                            it[idx] = node.copy(label = updatedText)
                                        }
                                    },
                                    label = { Text("Подпись") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1f)
                                )
                                if (nodes.size > 1) {
                                    IconButton(
                                        onClick = {
                                            val removedId = node.id
                                            nodes = nodes.filterNot { it.id == removedId }
                                            edges = edges.filterNot { it.fromId == removedId || it.toId == removedId }
                                        }
                                    ) {
                                        OutlinedIconRing(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Удалить узел",
                                            tint = CoralRedAccent,
                                            ringSize = 30.dp,
                                            iconSize = 16.dp
                                        )
                                    }
                                }
                            }
                            OutlinedTextField(
                                value = node.detail,
                                onValueChange = { updatedDetail ->
                                    nodes = nodes.toMutableList().also {
                                        it[idx] = node.copy(detail = updatedDetail)
                                    }
                                },
                                label = { Text("Пояснение") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(colorTags) { tag ->
                                    val c = diagramTagColor(tag)
                                    val selected = node.colorTag == tag
                                    Box(
                                        modifier = Modifier
                                            .minimumInteractiveComponentSize()
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(c.copy(alpha = if (selected) 1f else 0.35f))
                                            .clickable {
                                                nodes = nodes.toMutableList().also {
                                                    it[idx] = node.copy(colorTag = tag)
                                                }
                                            }
                                    )
                                }
                            }
                        }
                    }
                }

                // Add node form
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg,
                    border = BorderStroke(1.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text("Новый узел", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                        OutlinedTextField(
                            value = newNodeLabel,
                            onValueChange = { newNodeLabel = it },
                            label = { Text("Название узла") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = newNodeDetail,
                            onValueChange = { newNodeDetail = it },
                            label = { Text("Пояснение (опционально)") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedButton(
                            onClick = {
                                if (newNodeLabel.isNotBlank()) {
                                    val nextId = "n_${System.currentTimeMillis() % 100000}_${nodes.size + 1}"
                                    nodes = nodes + DiagramNode(
                                        id = nextId,
                                        label = newNodeLabel.trim(),
                                        detail = newNodeDetail.trim(),
                                        colorTag = newNodeColor
                                    )
                                    newNodeLabel = ""
                                    newNodeDetail = ""
                                }
                            },
                            enabled = newNodeLabel.isNotBlank(),
                            border = BorderStroke(1.dp, CyanAccent),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = CyanAccent,
                                ringSize = 24.dp,
                                iconSize = 14.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить узел", color = CyanAccent)
                        }
                    }
                }

                // Edges section
                Text("Связи (${edges.size})", style = MaterialTheme.typography.labelLarge, color = IndigoAccent)
                val nodeById = remember(nodes) { nodes.associateBy { it.id } }
                edges.forEachIndexed { idx, edge ->
                    val fromLabel = nodeById[edge.fromId]?.label ?: edge.fromId
                    val toLabel = nodeById[edge.toId]?.label ?: edge.toId
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = SurfaceCard,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "$fromLabel → $toLabel",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = TextPrimary
                                )
                                if (edge.label.isNotBlank()) {
                                    Text(
                                        text = edge.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = IndigoAccent
                                    )
                                }
                            }
                            IconButton(
                                onClick = { edges = edges.toMutableList().also { it.removeAt(idx) } }
                            ) {
                                OutlinedIconRing(
                                    imageVector = Icons.Outlined.Delete,
                                    contentDescription = "Удалить связь",
                                    tint = TextMuted,
                                    ringSize = 28.dp,
                                    iconSize = 15.dp
                                )
                            }
                        }
                    }
                }

                if (nodes.size >= 2) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBg,
                        border = BorderStroke(1.dp, BorderSubtle),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text("Добавить связь", style = MaterialTheme.typography.labelLarge, color = TextPrimary)
                            Text("От узла:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(nodes) { n ->
                                    FilterChip(
                                        selected = edgeFromId == n.id,
                                        onClick = { edgeFromId = n.id },
                                        label = { Text(n.label.take(16)) }
                                    )
                                }
                            }
                            Text("К узлу:", style = MaterialTheme.typography.labelSmall, color = TextSecondary)
                            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                items(nodes) { n ->
                                    FilterChip(
                                        selected = edgeToId == n.id,
                                        onClick = { edgeToId = n.id },
                                        label = { Text(n.label.take(16)) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = edgeLabel,
                                onValueChange = { edgeLabel = it },
                                label = { Text("Подпись связи (опционально)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedButton(
                                onClick = {
                                    if (edgeFromId.isNotBlank() && edgeToId.isNotBlank() && edgeFromId != edgeToId) {
                                        edges = edges + DiagramEdge(
                                            fromId = edgeFromId,
                                            toId = edgeToId,
                                            label = edgeLabel.trim()
                                        )
                                        edgeLabel = ""
                                    }
                                },
                                enabled = edgeFromId.isNotBlank() && edgeToId.isNotBlank() && edgeFromId != edgeToId,
                                border = BorderStroke(1.dp, IndigoAccent),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Добавить связь", color = IndigoAccent)
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = TextSecondary) }
        },
        confirmButton = {
            ElevatedPrimaryButton(
                onClick = {
                    val cleanNodes = nodes.filter { it.label.isNotBlank() }
                    val validIds = cleanNodes.map { it.id }.toSet()
                    val cleanEdges = edges.filter { it.fromId in validIds && it.toId in validIds && it.fromId != it.toId }
                    if (cleanNodes.isNotEmpty()) {
                        onSave(
                            DiagramSpec(
                                title = title.trim().ifBlank { initialSpec.title },
                                layout = layout,
                                nodes = cleanNodes,
                                edges = cleanEdges
                            )
                        )
                    }
                },
                modifier = Modifier.testTag("diagram_editor_save_button")
            ) {
                Text("Сохранить")
            }
        }
    )
}

@Composable
private fun AiFeedbackDialog(
    title: String,
    hint: String,
    confirmText: String,
    accent: Color,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var feedback by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(20.dp),
        title = { Text(title, color = TextPrimary) },
        text = {
            OutlinedTextField(
                value = feedback,
                onValueChange = { feedback = it },
                label = { Text("Ваши правки") },
                placeholder = { Text(hint) },
                minLines = 3,
                maxLines = 5,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("ai_feedback_input")
            )
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Отмена", color = TextSecondary) }
        },
        confirmButton = {
            ElevatedPrimaryButton(
                onClick = { onConfirm(feedback.trim()) },
                enabled = feedback.isNotBlank(),
                modifier = Modifier.testTag("ai_feedback_confirm_button")
            ) {
                Text(confirmText)
            }
        }
    )
}
