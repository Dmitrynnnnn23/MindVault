package com.example.ui.components

import android.annotation.SuppressLint
import android.content.Intent
import android.net.Uri
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.MusicOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.audio.StoicMusicEngine
import com.example.audio.YouTubeUrlParser
import com.example.data.preferences.UserSettings
import com.example.data.preferences.YoutubeMusicTrack
import com.example.ui.theme.BorderSubtle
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

/**
 * Manages the built-in Stoic ambient synthesizer lifecycle and renders a compact, collapsible
 * YouTube embed bar when the user selects one of their saved YouTube music links.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StoicMusicHost(
    settings: UserSettings,
    onDisableMusic: () -> Unit,
    onOpenMusicManager: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val ambientEngine = remember { StoicMusicEngine() }
    var isForeground by remember { mutableStateOf(true) }
    var expandYoutubeVideo by remember { mutableStateOf(false) }

    val activeYoutubeTrack = remember(settings.activeMusicTrackId, settings.youtubeTracks) {
        if (settings.activeMusicTrackId == UserSettings.AMBIENT_TRACK_ID) {
            null
        } else {
            settings.youtubeTracks.firstOrNull { it.id == settings.activeMusicTrackId }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isForeground = true
                Lifecycle.Event.ON_STOP -> isForeground = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            ambientEngine.stop()
        }
    }

    // Drive the offline Stoic ambient synthesizer when enabled & ambient is selected
    LaunchedEffect(settings.stoicMusicEnabled, activeYoutubeTrack, isForeground) {
        if (settings.stoicMusicEnabled && activeYoutubeTrack == null && isForeground) {
            ambientEngine.start()
        } else {
            ambientEngine.stop()
        }
    }

    // Collapsible YouTube embed bar when a YouTube track is actively selected & music is ON
    val showYoutubeBar = settings.stoicMusicEnabled && activeYoutubeTrack != null && isForeground
    AnimatedVisibility(
        visible = showYoutubeBar,
        enter = expandVertically() + fadeIn(),
        exit = shrinkVertically() + fadeOut(),
        modifier = modifier
    ) {
        activeYoutubeTrack?.let { track ->
            Surface(
                color = SurfaceLow,
                border = BorderStroke(0.5.dp, DividerHairline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenMusicManager() }
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.MusicNote,
                            contentDescription = null,
                            tint = CyanAccent,
                            ringSize = 26.dp,
                            iconSize = 14.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = track.title,
                                style = MaterialTheme.typography.labelMedium,
                                color = TextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "YouTube · стоический фон",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextMuted,
                                maxLines = 1
                            )
                        }
                        IconButton(onClick = { expandYoutubeVideo = !expandYoutubeVideo }) {
                            OutlinedIconRing(
                                imageVector = if (expandYoutubeVideo) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = if (expandYoutubeVideo) "Свернуть плеер" else "Развернуть плеер",
                                tint = TextSecondary,
                                ringSize = 28.dp,
                                iconSize = 15.dp
                            )
                        }
                        IconButton(
                            onClick = {
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(track.url)))
                                }
                            }
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = "Открыть в YouTube",
                                tint = TextSecondary,
                                ringSize = 28.dp,
                                iconSize = 14.dp
                            )
                        }
                        IconButton(
                            onClick = onDisableMusic,
                            modifier = Modifier.testTag("music_bar_mute_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.MusicOff,
                                contentDescription = "Выключить музыку",
                                tint = TextPrimary,
                                ringSize = 28.dp,
                                iconSize = 14.dp
                            )
                        }
                    }

                    // Keep WebView mounted cleanly so playback persists while navigating
                    val embedHtml = remember(track.videoId) {
                        """
                        <!DOCTYPE html>
                        <html>
                        <head>
                          <meta name="viewport" content="width=device-width, initial-scale=1.0">
                          <style>
                            html, body { margin:0; padding:0; background:#0A1120; width:100%; height:100%; overflow:hidden; }
                            iframe { border:0; width:100%; height:100%; }
                          </style>
                        </head>
                        <body>
                          <iframe
                            src="https://www.youtube-nocookie.com/embed/${track.videoId}?autoplay=1&loop=1&playlist=${track.videoId}&playsinline=1&rel=0"
                            allow="autoplay; encrypted-media; picture-in-picture"
                            allowfullscreen>
                          </iframe>
                        </body>
                        </html>
                        """.trimIndent()
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (expandYoutubeVideo) 190.dp else 1.dp)
                            .background(ObsidianBg)
                    ) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    tag = track.videoId
                                    this.settings.javaScriptEnabled = true
                                    this.settings.domStorageEnabled = true
                                    this.settings.mediaPlaybackRequiresUserGesture = false
                                    this.settings.mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
                                    webViewClient = WebViewClient()
                                    webChromeClient = WebChromeClient()
                                    loadDataWithBaseURL(
                                        "https://www.youtube-nocookie.com",
                                        embedHtml,
                                        "text/html",
                                        "utf-8",
                                        null
                                    )
                                }
                            },
                            update = { webView ->
                                val currentTag = webView.tag as? String
                                if (currentTag != track.videoId) {
                                    webView.tag = track.videoId
                                    webView.loadDataWithBaseURL(
                                        "https://www.youtube-nocookie.com",
                                        embedHtml,
                                        "text/html",
                                        "utf-8",
                                        null
                                    )
                                }
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}

/**
 * Minimalist Stoic Music Manager dialog: master ON/OFF switch, offline Stoic Ambient option,
 * and custom YouTube music links list.
 */
@Composable
fun StoicMusicDialog(
    settings: UserSettings,
    onToggleEnabled: (Boolean) -> Unit,
    onSelectTrack: (String) -> Unit,
    onAddYoutubeTrack: (title: String, url: String, videoId: String) -> Unit,
    onRemoveYoutubeTrack: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var urlInput by remember { mutableStateOf("") }
    var titleInput by remember { mutableStateOf("") }
    var urlError by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = SurfaceElevated,
        shape = RoundedCornerShape(18.dp),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedIconRing(
                    imageVector = if (settings.stoicMusicEnabled) Icons.Outlined.MusicNote else Icons.Outlined.MusicOff,
                    contentDescription = null,
                    tint = if (settings.stoicMusicEnabled) CyanAccent else TextMuted,
                    ringSize = 34.dp,
                    iconSize = 18.dp
                )
                Text(
                    text = "Стоическая музыка",
                    style = MaterialTheme.typography.titleLarge,
                    color = TextPrimary
                )
            }
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Master ON/OFF toggle
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SurfaceCard,
                    border = BorderStroke(0.75.dp, DividerHairline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (settings.stoicMusicEnabled) "Музыка включена" else "Музыка выключена",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Фоновое звучание во время учёбы",
                                style = MaterialTheme.typography.bodySmall,
                                color = TextSecondary
                            )
                        }
                        Switch(
                            checked = settings.stoicMusicEnabled,
                            onCheckedChange = onToggleEnabled,
                            modifier = Modifier.testTag("stoic_music_master_switch"),
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = ObsidianBg,
                                checkedTrackColor = CyanAccent
                            )
                        )
                    }
                }

                // Built-in Stoic Ambient source
                val ambientSelected = settings.activeMusicTrackId == UserSettings.AMBIENT_TRACK_ID
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (ambientSelected) CyanAccent.copy(alpha = 0.14f) else SurfaceCard,
                    border = BorderStroke(
                        width = if (ambientSelected) 1.dp else 0.75.dp,
                        color = if (ambientSelected) CyanAccent.copy(alpha = 0.7f) else DividerHairline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            onSelectTrack(UserSettings.AMBIENT_TRACK_ID)
                            if (!settings.stoicMusicEnabled) onToggleEnabled(true)
                        }
                        .testTag("music_source_ambient")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedIconRing(
                            imageVector = Icons.Outlined.Spa,
                            contentDescription = null,
                            tint = if (ambientSelected) CyanAccent else TextSecondary,
                            ringSize = 30.dp,
                            iconSize = 16.dp
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Стоический эмбиент",
                                style = MaterialTheme.typography.titleSmall,
                                color = TextPrimary
                            )
                            Text(
                                text = "Встроенный офлайн-фон (D-Dorian)",
                                style = MaterialTheme.typography.labelSmall,
                                color = TextSecondary
                            )
                        }
                    }
                }

                // Saved YouTube tracks
                if (settings.youtubeTracks.isNotEmpty()) {
                    Text(
                        text = "Мои ссылки YouTube",
                        style = MaterialTheme.typography.labelMedium,
                        color = TextSecondary
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        settings.youtubeTracks.forEach { track ->
                            val selected = settings.activeMusicTrackId == track.id
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) CyanAccent.copy(alpha = 0.14f) else SurfaceCard,
                                border = BorderStroke(
                                    width = if (selected) 1.dp else 0.75.dp,
                                    color = if (selected) CyanAccent.copy(alpha = 0.7f) else DividerHairline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        onSelectTrack(track.id)
                                        if (!settings.stoicMusicEnabled) onToggleEnabled(true)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedIconRing(
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = null,
                                        tint = if (selected) CyanAccent else TextSecondary,
                                        ringSize = 28.dp,
                                        iconSize = 15.dp
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = TextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = track.url,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    IconButton(onClick = { onRemoveYoutubeTrack(track.id) }) {
                                        OutlinedIconRing(
                                            imageVector = Icons.Outlined.Delete,
                                            contentDescription = "Удалить трек",
                                            tint = TextMuted,
                                            ringSize = 28.dp,
                                            iconSize = 14.dp
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Add YouTube link form
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBg.copy(alpha = 0.65f),
                    border = BorderStroke(0.75.dp, BorderSubtle),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Добавить ссылку с YouTube",
                            style = MaterialTheme.typography.labelLarge,
                            color = TextPrimary
                        )
                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = { titleInput = it },
                            label = { Text("Название (опционально)") },
                            placeholder = { Text("Например: Марк Аврелий · эмбиент") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_yt_title_input")
                        )
                        OutlinedTextField(
                            value = urlInput,
                            onValueChange = {
                                urlInput = it
                                urlError = null
                            },
                            label = { Text("Ссылка YouTube *") },
                            placeholder = { Text("https://youtu.be/...") },
                            singleLine = true,
                            isError = urlError != null,
                            supportingText = urlError?.let { err -> { Text(err) } },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_yt_url_input")
                        )
                        ElevatedPrimaryButton(
                            onClick = {
                                val videoId = YouTubeUrlParser.extractVideoId(urlInput)
                                if (videoId == null) {
                                    urlError = "Вставьте корректную ссылку YouTube (youtu.be или youtube.com/watch?v=...)"
                                } else {
                                    val cleanTitle = titleInput.trim().ifBlank { "YouTube · $videoId" }
                                    onAddYoutubeTrack(cleanTitle, urlInput.trim(), videoId)
                                    titleInput = ""
                                    urlInput = ""
                                    urlError = null
                                }
                            },
                            enabled = urlInput.isNotBlank(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("music_yt_add_button")
                        ) {
                            OutlinedIconRing(
                                imageVector = Icons.Outlined.Add,
                                contentDescription = null,
                                tint = if (urlInput.isNotBlank()) ObsidianBg else TextMuted,
                                ringColor = if (urlInput.isNotBlank()) ObsidianBg.copy(alpha = 0.35f) else WhiteAccent.copy(alpha = 0.3f),
                                ringSize = 22.dp,
                                iconSize = 14.dp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Добавить и включить")
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Закрыть", color = CyanAccent)
            }
        }
    )
}
