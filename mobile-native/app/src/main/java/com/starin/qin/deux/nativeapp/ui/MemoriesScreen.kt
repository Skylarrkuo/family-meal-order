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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.starin.qin.deux.nativeapp.BuildConfig
import com.starin.qin.deux.nativeapp.data.MealMemory
import com.starin.qin.deux.nativeapp.ui.theme.Line
import com.starin.qin.deux.nativeapp.ui.theme.Ink
import com.starin.qin.deux.nativeapp.ui.theme.MutedInk
import com.starin.qin.deux.nativeapp.ui.theme.Rose
import com.starin.qin.deux.nativeapp.ui.theme.Sun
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
        contentPadding = androidx.compose.foundation.layout.PaddingValues(start = 14.dp, top = 22.dp, end = 14.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item {
            PageHeading("MEAL MEMORIES", "吃饭这件小事", "照片会忘记滤镜，但不会忘记当时和谁坐在一起。")
        }
        item {
            HardShadowCard(background = Color.White, shadow = Sun, shape = RoundedCornerShape(24.dp), contentPadding = 18.dp) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("留住这一顿", style = MaterialTheme.typography.titleLarge)
                    Text("一张照片，一句当时想说的话。", color = MutedInk)
                    OutlinedTextField(memoryDate, { memoryDate = it }, label = { Text("日期 YYYY-MM-DD") }, modifier = Modifier.fillMaxWidth(), singleLine = true, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("早餐", "午餐", "晚餐").forEach { value ->
                            FilterChip(selected = mealType == value, onClick = { mealType = value }, label = { Text(value) })
                        }
                    }
                    OutlinedTextField(caption, { if (it.length <= 300) caption = it }, label = { Text("这一顿想记住什么") }, modifier = Modifier.fillMaxWidth(), minLines = 2, shape = RoundedCornerShape(13.dp), colors = DeuxFieldColors)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DeuxPrimaryButton("拍照", onClick = {
                            val directory = File(context.cacheDir, "camera").apply { mkdirs() }
                            val file = File(directory, "meal-${System.currentTimeMillis()}.jpg")
                            cameraTarget = FileProvider.getUriForFile(context, "${BuildConfig.APPLICATION_ID}.fileprovider", file)
                            camera.launch(cameraTarget!!)
                        }, modifier = Modifier.weight(1f), color = Ink)
                        DeuxPrimaryButton("从相册选择", { gallery.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }, Modifier.weight(1f), color = Violet)
                    }
                    selectedPhoto?.let { TicketChip("✓ 已选择照片", background = Rose.copy(alpha = 0.28f)) }
                    DeuxPrimaryButton(
                        text = "收进回忆",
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
                        color = Rose,
                    )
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
                HardShadowCard(
                    modifier = Modifier.graphicsLayer(rotationZ = if (memory.id % 2 == 0) 1.1f else -1.1f),
                    background = Color.White,
                    shadow = Ink.copy(alpha = 0.22f),
                    shape = RoundedCornerShape(2.dp),
                    contentPadding = 10.dp,
                    shadowOffset = 5.dp,
                ) {
                    Column {
                        state.memoryPhotos[memory.id]?.let { bitmap ->
                            Image(bitmap.asImageBitmap(), memory.caption, Modifier.fillMaxWidth().aspectRatio(1.18f), contentScale = ContentScale.Crop)
                        } ?: Spacer(Modifier.fillMaxWidth().height(180.dp))
                        Column(Modifier.padding(horizontal = 6.dp, vertical = 12.dp)) {
                            Text("${memory.date} · ${memory.mealType}", fontWeight = FontWeight.Bold)
                            Text(memory.caption.ifBlank { "这一顿，值得记住。" }, modifier = Modifier.padding(top = 5.dp))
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
