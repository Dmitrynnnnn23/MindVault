package com.example

import android.content.Intent
import android.graphics.Color as AndroidColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.notifications.ReminderNotificationHelper
import com.example.ui.navigation.NodeMindApp
import com.example.ui.theme.NodeMindTheme
import com.example.ui.viewmodel.NodeMindViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: NodeMindViewModel by viewModels {
        val app = application as NodeMindApplication
        NodeMindViewModel.Factory(app.container)
    }

    private var deepLinkTopicId by mutableStateOf<Long?>(null)
    private var deepLinkGapId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT)
        )
        handleNotificationIntent(intent)

        setContent {
            NodeMindTheme {
                NodeMindApp(
                    viewModel = viewModel,
                    deepLinkTopicId = deepLinkTopicId,
                    deepLinkGapId = deepLinkGapId,
                    onDeepLinkConsumed = {
                        deepLinkTopicId = null
                        deepLinkGapId = null
                    }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    private fun handleNotificationIntent(intent: Intent?) {
        if (intent == null) return
        val topicId = intent.getLongExtra(ReminderNotificationHelper.EXTRA_OPEN_TOPIC_ID, -1L)
        val gapId = intent.getLongExtra(ReminderNotificationHelper.EXTRA_OPEN_GAP_ID, -1L)
        if (topicId > 0L) {
            deepLinkTopicId = topicId
            deepLinkGapId = gapId.takeIf { it > 0L }
        }
    }
}
