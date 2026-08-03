package com.starin.qin.deux.nativeapp.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.starin.qin.deux.nativeapp.ui.theme.Canvas
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Sun
import com.starin.qin.deux.nativeapp.ui.theme.Violet

@Composable
fun DeuxApp(viewModel: DeuxViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when {
        state.checkingSession -> NativeSplash()
        !state.authenticated -> LoginScreen(state, viewModel::login, viewModel::restoreSession)
        else -> MainShell(state, viewModel)
    }
}

@Composable
private fun NativeSplash() {
    Box(Modifier.fillMaxSize().background(Canvas), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            DoubleRingMark(Modifier.size(132.dp))
            Spacer(Modifier.height(24.dp))
            Text("正在摆好两个人的餐桌", color = MutedInk)
        }
    }
}

@Composable
private fun LoginScreen(state: DeuxUiState, onLogin: (String) -> Unit, onRetry: () -> Unit) {
    var password by remember { mutableStateOf("") }
    val focusManager = LocalFocusManager.current
    Box(Modifier.fillMaxSize().background(Canvas).imePadding().padding(horizontal = 24.dp)) {
        Canvas(Modifier.fillMaxSize()) {
            drawCircle(Rose.copy(alpha = 0.14f), size.minDimension * 0.20f, Offset(0f, size.height * 0.18f))
            drawCircle(Sun.copy(alpha = 0.20f), size.minDimension * 0.17f, Offset(size.width, size.height * 0.82f))
        }
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            item {
                DoubleRingMark(Modifier.size(112.dp))
                Spacer(Modifier.height(22.dp))
                Text("DEUX · TWO OF US", style = MaterialTheme.typography.labelMedium, color = Violet)
                Text("进入双人份", style = MaterialTheme.typography.displaySmall, color = Ink)
                Text("输入我们约定的密码，继续决定今天吃什么。", color = MutedInk, textAlign = TextAlign.Center)
                Spacer(Modifier.height(24.dp))
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    shape = RoundedCornerShape(28.dp),
                    elevation = CardDefaults.cardElevation(4.dp),
                ) {
                    Column(Modifier.padding(22.dp)) {
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            modifier = Modifier.fillMaxWidth(),
                            enabled = !state.busy,
                            singleLine = true,
                            label = { Text("共享密码") },
                            visualTransformation = PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus(); onLogin(password) }),
                            shape = RoundedCornerShape(18.dp),
                        )
                        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(top = 10.dp)) }
                        Spacer(Modifier.height(16.dp))
                        Button(
                            onClick = { focusManager.clearFocus(); onLogin(password) },
                            enabled = password.isNotBlank() && !state.busy,
                            modifier = Modifier.fillMaxWidth().height(54.dp),
                            shape = RoundedCornerShape(18.dp),
                        ) {
                            if (state.busy) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                            else Text("一起开饭", fontWeight = FontWeight.Bold)
                        }
                        if (state.error?.contains("连接") == true) {
                            Button(onClick = onRetry, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)) { Text("重新连接") }
                        }
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

private data class NativeTab(val label: String, val glyph: String)

@Composable
private fun MainShell(state: DeuxUiState, viewModel: DeuxViewModel) {
    val tabs = remember {
        listOf(
            NativeTab("餐桌", "⌂"), NativeTab("喜欢", "♥"), NativeTab("历史", "↺"),
            NativeTab("回忆", "▣"), NativeTab("设置", "···"),
        )
    }
    var selected by remember { mutableIntStateOf(0) }
    val snackbar = remember { SnackbarHostState() }
    val notice = state.error ?: state.message
    LaunchedEffect(notice) {
        if (notice != null) {
            snackbar.showSnackbar(notice)
            viewModel.clearNotice()
        }
    }
    LaunchedEffect(selected) {
        when (selected) {
            2 -> { viewModel.loadHistory(); viewModel.loadRecap() }
            3 -> viewModel.loadMemories()
            4 -> viewModel.loadSettings()
        }
    }

    Scaffold(
        containerColor = Canvas,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                tabs.forEachIndexed { index, tab ->
                    NavigationBarItem(
                        selected = selected == index,
                        onClick = { selected = index },
                        icon = { Text(tab.glyph, fontWeight = FontWeight.Bold) },
                        label = { Text(tab.label) },
                    )
                }
            }
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            when (selected) {
                0 -> TableScreen(state, viewModel)
                1 -> FavoritesScreen(state, viewModel)
                2 -> HistoryScreen(state, viewModel)
                3 -> MemoriesScreen(state, viewModel)
                else -> SettingsScreen(state, viewModel)
            }
            if (state.busy) {
                Box(Modifier.fillMaxSize().background(Canvas.copy(alpha = 0.46f)), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        }
    }
}

@Composable
fun DoubleRingMark(modifier: Modifier = Modifier) {
    Canvas(modifier.semantics { contentDescription = "双人份双环标志" }) {
        val stroke = size.minDimension * 0.105f
        val radius = size.minDimension * 0.24f
        val ringY = size.height * 0.42f
        drawCircle(Violet, radius, Offset(size.width * 0.38f, ringY), style = Stroke(stroke))
        drawCircle(Rose, radius, Offset(size.width * 0.62f, ringY), style = Stroke(stroke))
        val railY = size.height * 0.78f
        drawLine(Ink, Offset(size.width * 0.18f, railY), Offset(size.width * 0.82f, railY), strokeWidth = stroke * 0.72f, cap = StrokeCap.Round)
        drawCircle(Ink, stroke * 0.72f, Offset(size.width * 0.5f, railY))
        drawCircle(Sun, stroke * 0.46f, Offset(size.width * 0.5f, railY))
    }
}
