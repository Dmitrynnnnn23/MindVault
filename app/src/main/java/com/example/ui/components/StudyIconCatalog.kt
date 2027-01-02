package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.AutoStories
import androidx.compose.material.icons.outlined.Balance
import androidx.compose.material.icons.outlined.Biotech
import androidx.compose.material.icons.outlined.Bolt
import androidx.compose.material.icons.outlined.Brush
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Calculate
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeveloperBoard
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Engineering
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Functions
import androidx.compose.material.icons.outlined.Gavel
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Handshake
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Hub
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.MedicalServices
import androidx.compose.material.icons.outlined.Memory
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PieChart
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.outlined.RocketLaunch
import androidx.compose.material.icons.outlined.Savings
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.ShowChart
import androidx.compose.material.icons.outlined.SmartToy
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Terminal
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.TopicType
import com.example.ui.theme.CyanAccent
import com.example.ui.theme.DividerHairline
import com.example.ui.theme.ObsidianBg
import com.example.ui.theme.SurfaceCard
import com.example.ui.theme.SurfaceElevated
import com.example.ui.theme.TextMuted
import com.example.ui.theme.TextPrimary
import com.example.ui.theme.TextSecondary

enum class StudyIconGroup(val displayName: String) {
    ALL("Все 50"),
    SCIENCE("Наука"),
    TECH("IT и код"),
    ECONOMICS("Экономика"),
    HUMANITIES("Гуманитарные"),
    CREATIVE("Навыки")
}

data class StudyIconOption(
    val key: String,
    val label: String,
    val icon: ImageVector,
    val group: StudyIconGroup
)

/**
 * Curated catalog of 50 minimalist outlined icons for study topics and custom directions.
 */
object StudyIconCatalog {
    val all: List<StudyIconOption> = listOf(
        // Science & Math (10)
        StudyIconOption("calculate", "Математика", Icons.Outlined.Calculate, StudyIconGroup.SCIENCE),
        StudyIconOption("functions", "Формулы", Icons.Outlined.Functions, StudyIconGroup.SCIENCE),
        StudyIconOption("science", "Наука", Icons.Outlined.Science, StudyIconGroup.SCIENCE),
        StudyIconOption("biotech", "Биология", Icons.Outlined.Biotech, StudyIconGroup.SCIENCE),
        StudyIconOption("bolt", "Физика", Icons.Outlined.Bolt, StudyIconGroup.SCIENCE),
        StudyIconOption("rocket_launch", "Космос", Icons.Outlined.RocketLaunch, StudyIconGroup.SCIENCE),
        StudyIconOption("eco", "Экология", Icons.Outlined.Eco, StudyIconGroup.SCIENCE),
        StudyIconOption("medical_services", "Медицина", Icons.Outlined.MedicalServices, StudyIconGroup.SCIENCE),
        StudyIconOption("engineering", "Инженерия", Icons.Outlined.Engineering, StudyIconGroup.SCIENCE),
        StudyIconOption("explore", "Исследование", Icons.Outlined.Explore, StudyIconGroup.SCIENCE),

        // IT, Algorithms & AI (10)
        StudyIconOption("code", "Алгоритмы / Код", Icons.Outlined.Code, StudyIconGroup.TECH),
        StudyIconOption("hub", "Нейросети / ML", Icons.Outlined.Hub, StudyIconGroup.TECH),
        StudyIconOption("terminal", "Терминал", Icons.Outlined.Terminal, StudyIconGroup.TECH),
        StudyIconOption("memory", "Архитектура", Icons.Outlined.Memory, StudyIconGroup.TECH),
        StudyIconOption("storage", "Базы данных", Icons.Outlined.Storage, StudyIconGroup.TECH),
        StudyIconOption("cloud", "Облака", Icons.Outlined.Cloud, StudyIconGroup.TECH),
        StudyIconOption("security", "Безопасность", Icons.Outlined.Security, StudyIconGroup.TECH),
        StudyIconOption("bug_report", "Тестирование", Icons.Outlined.BugReport, StudyIconGroup.TECH),
        StudyIconOption("developer_board", "Электроника", Icons.Outlined.DeveloperBoard, StudyIconGroup.TECH),
        StudyIconOption("smart_toy", "ИИ / Роботы", Icons.Outlined.SmartToy, StudyIconGroup.TECH),

        // Economics, Finance & Management (10)
        StudyIconOption("show_chart", "Экономика", Icons.Outlined.ShowChart, StudyIconGroup.ECONOMICS),
        StudyIconOption("account_balance", "Финансы", Icons.Outlined.AccountBalance, StudyIconGroup.ECONOMICS),
        StudyIconOption("trending_up", "Рынки", Icons.AutoMirrored.Outlined.TrendingUp, StudyIconGroup.ECONOMICS),
        StudyIconOption("pie_chart", "Аналитика", Icons.Outlined.PieChart, StudyIconGroup.ECONOMICS),
        StudyIconOption("savings", "Инвестиции", Icons.Outlined.Savings, StudyIconGroup.ECONOMICS),
        StudyIconOption("gavel", "Право", Icons.Outlined.Gavel, StudyIconGroup.ECONOMICS),
        StudyIconOption("groups", "Менеджмент", Icons.Outlined.Groups, StudyIconGroup.ECONOMICS),
        StudyIconOption("campaign", "Маркетинг", Icons.Outlined.Campaign, StudyIconGroup.ECONOMICS),
        StudyIconOption("handshake", "Переговоры", Icons.Outlined.Handshake, StudyIconGroup.ECONOMICS),
        StudyIconOption("extension", "Логика", Icons.Outlined.Extension, StudyIconGroup.ECONOMICS),

        // Humanities, Philosophy & Languages (10)
        StudyIconOption("psychology", "Психология", Icons.Outlined.Psychology, StudyIconGroup.HUMANITIES),
        StudyIconOption("balance", "Философия", Icons.Outlined.Balance, StudyIconGroup.HUMANITIES),
        StudyIconOption("history_edu", "История", Icons.Outlined.HistoryEdu, StudyIconGroup.HUMANITIES),
        StudyIconOption("public", "География", Icons.Outlined.Public, StudyIconGroup.HUMANITIES),
        StudyIconOption("translate", "Языки", Icons.Outlined.Translate, StudyIconGroup.HUMANITIES),
        StudyIconOption("menu_book", "Литература", Icons.AutoMirrored.Outlined.MenuBook, StudyIconGroup.HUMANITIES),
        StudyIconOption("auto_stories", "Конспекты", Icons.Outlined.AutoStories, StudyIconGroup.HUMANITIES),
        StudyIconOption("edit_note", "Письмо", Icons.Outlined.EditNote, StudyIconGroup.HUMANITIES),
        StudyIconOption("school", "Учёба", Icons.Outlined.School, StudyIconGroup.HUMANITIES),
        StudyIconOption("self_improvement", "Стоицизм", Icons.Outlined.SelfImprovement, StudyIconGroup.HUMANITIES),

        // Creative, Design, Health & General (10)
        StudyIconOption("architecture", "Дизайн", Icons.Outlined.Architecture, StudyIconGroup.CREATIVE),
        StudyIconOption("palette", "Искусство", Icons.Outlined.Palette, StudyIconGroup.CREATIVE),
        StudyIconOption("brush", "Рисование", Icons.Outlined.Brush, StudyIconGroup.CREATIVE),
        StudyIconOption("music_note", "Музыка", Icons.Outlined.MusicNote, StudyIconGroup.CREATIVE),
        StudyIconOption("movie", "Кино", Icons.Outlined.Movie, StudyIconGroup.CREATIVE),
        StudyIconOption("photo_camera", "Фото", Icons.Outlined.PhotoCamera, StudyIconGroup.CREATIVE),
        StudyIconOption("lightbulb", "Инсайты", Icons.Outlined.Lightbulb, StudyIconGroup.CREATIVE),
        StudyIconOption("favorite_border", "Здоровье", Icons.Outlined.FavoriteBorder, StudyIconGroup.CREATIVE),
        StudyIconOption("fitness_center", "Спорт", Icons.Outlined.FitnessCenter, StudyIconGroup.CREATIVE),
        StudyIconOption("star_outline", "Особое", Icons.Outlined.StarOutline, StudyIconGroup.CREATIVE)
    )

    private val byKey: Map<String, StudyIconOption> = all.associateBy { it.key }

    fun defaultKeyForTopicType(type: TopicType): String = when (type) {
        TopicType.ECONOMICS -> "show_chart"
        TopicType.PSYCHOLOGY -> "psychology"
        TopicType.MATH -> "calculate"
        TopicType.PROGRAMMING_ALGORITHMS -> "code"
        TopicType.MACHINE_LEARNING -> "hub"
    }

    fun optionForKey(key: String?): StudyIconOption? =
        if (key.isNullOrBlank()) null else byKey[key]

    fun iconForKey(key: String?, fallbackKey: String = "lightbulb"): ImageVector =
        byKey[key]?.icon ?: byKey[fallbackKey]?.icon ?: Icons.Outlined.Lightbulb

    fun labelForKey(key: String?): String =
        byKey[key]?.label ?: "По умолчанию"

    /**
     * Suggests the best matching icon key for base and common study subjects (Russian & English).
     */
    fun suggestIconKeyForName(name: String): String? {
        val q = name.trim().lowercase()
        if (q.isEmpty()) return null
        return when {
            q.contains("ml") || q.contains("маш") && q.contains("обуч") ||
                q.contains("нейр") || q.contains("machine") || q.contains("deep") -> "hub"
            q.contains("алгоритм") || q.contains("программ") || q.contains("код") ||
                q.contains("kotlin") || q.contains("python") || q.contains("java") ||
                q.contains("c++") || q.contains("rust") || q.contains("разработ") -> "code"
            q.contains("матем") || q.contains("алгебр") || q.contains("геометр") ||
                q.contains("матан") || q.contains("вероятн") || q.contains("статист") ||
                q.contains("math") -> "calculate"
            q.contains("эконом") || q.contains("макро") || q.contains("микро") ||
                q.contains("econ") -> "show_chart"
            q.contains("психолог") || q.contains("когнит") || q.contains("мозг") ||
                q.contains("psych") -> "psychology"
            q.contains("финанс") || q.contains("банк") || q.contains("бухг") -> "account_balance"
            q.contains("инвест") || q.contains("трейд") || q.contains("бирж") -> "trending_up"
            q.contains("аналит") || q.contains("data") || q.contains("данн") -> "pie_chart"
            q.contains("физик") || q.contains("механ") || q.contains("квант") -> "bolt"
            q.contains("биолог") || q.contains("генет") || q.contains("биох") -> "biotech"
            q.contains("хим") || q.contains("наук") -> "science"
            q.contains("медиц") || q.contains("анатом") -> "medical_services"
            q.contains("космос") || q.contains("астрон") -> "rocket_launch"
            q.contains("баз") || q.contains("sql") -> "storage"
            q.contains("безопасн") || q.contains("крипт") -> "security"
            q.contains("ии") || q.contains("ai") || q.contains("робот") -> "smart_toy"
            q.contains("философ") || q.contains("стоиц") -> "balance"
            q.contains("истор") -> "history_edu"
            q.contains("язык") || q.contains("англ") || q.contains("english") -> "translate"
            q.contains("литерат") || q.contains("книг") -> "menu_book"
            q.contains("прав") || q.contains("юрис") || q.contains("закон") -> "gavel"
            q.contains("маркет") -> "campaign"
            q.contains("менедж") || q.contains("управл") -> "groups"
            q.contains("дизайн") || q.contains("архитект") -> "architecture"
            q.contains("музык") -> "music_note"
            q.contains("спорт") || q.contains("трен") -> "fitness_center"
            else -> null
        }
    }

    fun isLikelyProgrammingName(name: String): Boolean {
        val q = name.trim().lowercase()
        return q.contains("алгоритм") || q.contains("программ") || q.contains("код") ||
            q.contains("ml") || q.contains("маш") && q.contains("обуч") ||
            q.contains("нейр") || q.contains("kotlin") || q.contains("python") ||
            q.contains("java") || q.contains("c++") || q.contains("rust") ||
            q.contains("sql") || q.contains("разработ") || q.contains("devops")
    }
}

/**
 * Interactive 50-icon selector dialog with search and group filter chips.
 */
@Composable
fun StudyIconPickerDialog(
    selectedKey: String,
    title: String = "Выберите иконку (50)",
    allowResetToDefault: Boolean = false,
    onDismiss: () -> Unit,
    onSelect: (String) -> Unit
) {
    var search by remember { mutableStateOf("") }
    var activeGroup by remember { mutableStateOf(StudyIconGroup.ALL) }

    val filteredIcons = remember(search, activeGroup) {
        StudyIconCatalog.all.filter { item ->
            val groupMatch = activeGroup == StudyIconGroup.ALL || item.group == activeGroup
            val queryMatch = search.isBlank() ||
                item.label.contains(search, ignoreCase = true) ||
                item.key.contains(search, ignoreCase = true)
            groupMatch && queryMatch
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
                Text(
                    text = "Показано ${filteredIcons.size} из ${StudyIconCatalog.all.size}",
                    style = MaterialTheme.typography.labelSmall,
                    color = TextMuted
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("Поиск иконки (физика, код, право…)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("icon_picker_search")
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(StudyIconGroup.entries) { grp ->
                        val selected = activeGroup == grp
                        FilterChip(
                            selected = selected,
                            onClick = { activeGroup = grp },
                            label = { Text(grp.displayName) },
                            modifier = Modifier.heightIn(min = 48.dp),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CyanAccent.copy(alpha = 0.22f),
                                selectedLabelColor = CyanAccent,
                                containerColor = SurfaceCard,
                                labelColor = TextSecondary
                            )
                        )
                    }
                }

                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 68.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 4.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(290.dp)
                        .testTag("icon_picker_grid")
                ) {
                    items(filteredIcons, key = { it.key }) { option ->
                        val isSelected = option.key == selectedKey
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) CyanAccent.copy(alpha = 0.18f) else ObsidianBg,
                            border = BorderStroke(
                                width = if (isSelected) 1.dp else 0.5.dp,
                                color = if (isSelected) CyanAccent else DividerHairline
                            ),
                            modifier = Modifier
                                .heightIn(min = 66.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { onSelect(option.key) }
                                .testTag("icon_option_${option.key}")
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp, vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = option.icon,
                                    contentDescription = option.label,
                                    tint = if (isSelected) CyanAccent else TextPrimary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = option.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) CyanAccent else TextMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                if (allowResetToDefault && selectedKey.isNotBlank()) {
                    TextButton(onClick = { onSelect("") }) {
                        Text("Как у раздела", color = TextMuted)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Закрыть", color = TextSecondary)
                }
            }
        },
        confirmButton = {}
    )
}

/**
 * Compact clickable icon preview button used inside Create/Edit Topic & Category dialogs.
 */
@Composable
fun StudyIconSelectorRow(
    selectedIconKey: String,
    fallbackIconKey: String,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activeKey = selectedIconKey.ifBlank { fallbackIconKey }
    val option = StudyIconCatalog.optionForKey(activeKey)
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = SurfaceCard,
        border = BorderStroke(0.6.dp, DividerHairline),
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = ObsidianBg,
                    border = BorderStroke(0.6.dp, CyanAccent.copy(alpha = 0.4f)),
                    modifier = Modifier.size(36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = option?.icon ?: StudyIconCatalog.iconForKey(activeKey),
                            contentDescription = option?.label ?: label,
                            tint = CyanAccent,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(1.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelSmall,
                        color = TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = option?.label ?: "Выбрать из 50",
                        style = MaterialTheme.typography.bodyMedium,
                        color = TextPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = "Изменить",
                style = MaterialTheme.typography.labelMedium,
                color = CyanAccent,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
