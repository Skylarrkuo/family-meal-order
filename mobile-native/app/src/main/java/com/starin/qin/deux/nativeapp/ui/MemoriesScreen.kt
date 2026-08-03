package com.starin.qin.deux.nativeapp.ui

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.starin.qin.deux.nativeapp.BuildConfig
import com.starin.qin.deux.nativeapp.data.MealMemory
import com.starin.qin.deux.nativeapp.ui.theme.Line
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Violet
import java.io.File
import java.time.LocalDate

@Composable
fun MemoriesScreen(state: DeuxUiState, viewModel: DeuxViewModel) {
    val context = LocalContext.current
    var selectedPhoto by remember { mutableStateOf<Uri?>(null) }
    var cameraTarget by remember { mutableStateOf<Uri?>(null) }
    var memoryDate by remember { mutableStateOf(state.config?.serverDate ?: LocalDate.now().toString()) }
    var mealType by remember { mutableStateOf("晚餐") }
    var caption by remember { mutableStateOf("") }
    var deleteMemory by remember { mutableStateOf<MealMemory?>(null) }

    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) selectedPhoto = uri
    }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { success ->
        if (success) selectedPhoto = cameraTarget
    }

    LazyColumn(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        item {
            Text("MEAL MEMORIES", style = MaterialTheme.typography.labelMedium, color = Violet)
            Text("吃饭这件小事", style = MaterialTheme.typography.headlineMedium)
            Text("照片会忘记滤镜，但不会忘记当时和谁坐在一起。", color = MutedInk)
        }
        item {
            Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(24.dp), border = BorderStroke(1.dp, Line)) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("留住这一顿", style = MaterialTheme.typography.titleLarge)
                    OutlinedTextField(memoryDate, { memoryDate = it }, label = { Text("日期 YYYY-MM-DD") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("早餐", "午餐", "晚餐").forEach { value ->
                            FilterChip(selected = mealType == value, onClick = { mealType = value }, label = { Text(value) })
                        }
                    }
                    OutlinedTextField(caption, { if (it.length <= 300) caption = it }, label = { Text("这一顿想记住什么") }, modifier = Modifier.fillMaxWidth(), minLines = 2)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = {
                            val directory = File(context.cacheDir, "camera").apply { mkdirs() }
                            val file = File(directory, "meal-${System.currentTimeMillis()}.jpg")
                            cameraTarget = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                            camera.launch(cameraTarget!!)
                        }) { Text("拍照") }
                        OutlinedButton(onClick = { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) { Text("从相册选择") }
                    }
                    selectedPhoto?.let { Text("已选择照片", color = Rose, fontWeight = FontWeight.Bold) }
                    Button(
                        onClick = {
                            selectedPhoto?.let { uri ->
                                if (runCatching { LocalDate.parse(memoryDate) }.isSuccess) {
                                    viewModel.uploadMemory(uri, memoryDate, mealType, caption)
                                    selectedPhoto = null
                                    caption = ""
                                }
                            }
                        },
                        enabled = selectedPhoto != null,
                        modifier = Modifier.fillMaxWidth(),
                    ) { Text("收进回忆") }
                }
            }
        }
        item {
            MonthStepper(state.memoryMonth, viewModel::setMemoryMonth)
            Text("${state.memories.size} 张回忆", color = MutedInk)
        }
        if (state.memories.isEmpty()) {
            item { EmptyInvitation("这个月还没有照片。下一顿吃饭时，记得拍一张。") }
        } else {
            items(state.memories, key = { it.id }) { memory ->
                Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface), shape = RoundedCornerShape(22.dp), border = BorderStroke(1.dp, Line)) {
                    Column {
                        state.memoryPhotos[memory.id]?.let { bitmap ->
                            Image(bitmap.asImageBitmap(), memory.caption, Modifier.fillMaxWidth().aspectRatio(4f / 3f).clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)), contentScale = ContentScale.Crop)
                        } ?: Spacer(Modifier.fillMaxWidth().height(150.dp))
                        Column(Modifier.padding(16.dp)) {
                            Text("${memory.date} · ${memory.mealType}", fontWeight = FontWeight.Bold)
                            Text(memory.caption.ifBlank { "这一顿，值得记住。" })
                            Row {
                                Text("${memory.createdBy} 收藏", color = MutedInk, modifier = Modifier.weight(1f))
                                TextButton(onClick = { deleteMemory = memory }) { Text("删除", color = MaterialTheme.colorScheme.error) }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteMemory?.let { memory ->
        ConfirmDialog(
            title = "删除这张回忆？",
            message = memory.caption.ifBlank { "照片删除后无法恢复。" },
            confirmLabel = "删除",
            onDismiss = { deleteMemory = null },
            onConfirm = { viewModel.deleteMemory(memory.id); deleteMemory = null },
        )
    }
}
