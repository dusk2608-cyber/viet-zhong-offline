package com.vietzhong.offline

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.SmartToy
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.vietzhong.offline.ui.TranslatorViewModel
import com.vietzhong.offline.ui.components.FullscreenCardDialog
import com.vietzhong.offline.ui.screens.ChatScreen
import com.vietzhong.offline.ui.screens.ModelScreen
import com.vietzhong.offline.ui.screens.PhrasebookScreen
import com.vietzhong.offline.ui.screens.TranslateScreen
import com.vietzhong.offline.ui.theme.VietZhongTheme

class MainActivity : ComponentActivity() {
    private val viewModel: TranslatorViewModel by viewModels()

    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            VietZhongTheme {
                val state by viewModel.uiState.collectAsState()
                val ttsStatus by viewModel.ttsStatus.collectAsState()
                var selectedTab by remember { mutableIntStateOf(0) }
                val snackbarHostState = remember { SnackbarHostState() }

                LaunchedEffect(state.errorMessage) {
                    val err = state.errorMessage
                    if (!err.isNullOrBlank()) {
                        snackbarHostState.showSnackbar(err)
                        viewModel.clearError()
                    }
                }

                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = {
                                Text(
                                    when (selectedTab) {
                                        0 -> "Dịch Việt ↔ Trung Offline"
                                        1 -> "Hỏi đáp AI Offline"
                                        2 -> "Sổ tay Du lịch Trung Quốc"
                                        else -> "Quản lý Model AI & Giọng đọc"
                                    }
                                )
                            }
                        )
                    },
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        NavigationBar {
                            NavigationBarItem(
                                selected = selectedTab == 0,
                                onClick = { selectedTab = 0 },
                                icon = { Icon(Icons.Default.Translate, contentDescription = null) },
                                label = { Text("Dịch AI") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 1,
                                onClick = { selectedTab = 1 },
                                icon = { Icon(Icons.Default.Chat, contentDescription = null) },
                                label = { Text("Hỏi đáp") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 2,
                                onClick = { selectedTab = 2 },
                                icon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                                label = { Text("Sổ tay") }
                            )
                            NavigationBarItem(
                                selected = selectedTab == 3,
                                onClick = { selectedTab = 3 },
                                icon = { Icon(Icons.Default.SmartToy, contentDescription = null) },
                                label = { Text("Model AI") }
                            )
                        }
                    }
                ) { innerPadding ->
                    Box(modifier = Modifier.padding(innerPadding)) {
                        when (selectedTab) {
                            0 -> TranslateScreen(
                                state = state,
                                onSwapLanguages = viewModel::swapLanguages,
                                onInputChange = viewModel::updateInputText,
                                onClearInput = viewModel::clearInput,
                                onTranslate = viewModel::translate,
                                onStop = viewModel::stopTranslation,
                                onSpeakChinese = viewModel::speakChinese,
                                onSpeakVietnamese = viewModel::speakVietnamese,
                                onShowFullscreen = viewModel::showFullscreen,
                                onSelectHistory = { item ->
                                    if (state.viToZh != item.viToZh) {
                                        viewModel.swapLanguages()
                                    }
                                    viewModel.updateInputText(item.sourceText)
                                },
                                onClearHistory = viewModel::clearHistory,
                                onGoToModels = { selectedTab = 3 }
                            )
                            1 -> ChatScreen(
                                state = state,
                                onInputChange = viewModel::updateChatInput,
                                onSend = viewModel::sendChatMessage,
                                onStop = viewModel::stopChat,
                                onClearChat = viewModel::clearChat,
                                onGoToModels = { selectedTab = 3 }
                            )
                            2 -> PhrasebookScreen(
                                onSpeakChinese = viewModel::speakChinese,
                                onShowFullscreen = viewModel::showFullscreen
                            )
                            3 -> ModelScreen(
                                state = state,
                                catalog = viewModel.getCatalog(),
                                ttsStatus = ttsStatus,
                                onDownloadModel = viewModel::downloadModel,
                                onCancelDownload = viewModel::cancelDownload,
                                onLoadModel = viewModel::loadModel,
                                onDeleteModel = viewModel::deleteModel,
                                onImportLocalModel = viewModel::importLocalModel,
                                onOpenTtsSettings = viewModel::openTtsSettings
                            )
                        }
                    }

                    state.fullscreenCard?.let { card ->
                        FullscreenCardDialog(
                            data = card,
                            onSpeak = {
                                if (card.isChinesePrimary) viewModel.speakChinese(card.primaryText)
                                else viewModel.speakVietnamese(card.primaryText)
                            },
                            onDismiss = viewModel::dismissFullscreen
                        )
                    }
                }
            }
        }
    }
}
