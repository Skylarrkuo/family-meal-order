package com.starin.qin.deux.nativeapp.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.starin.qin.deux.nativeapp.data.AppBootstrap
import com.starin.qin.deux.nativeapp.data.CustomTail
import com.starin.qin.deux.nativeapp.data.MealMemory
import com.starin.qin.deux.nativeapp.data.MealOrder
import com.starin.qin.deux.nativeapp.data.MealPlan
import com.starin.qin.deux.nativeapp.data.Member
import com.starin.qin.deux.nativeapp.data.MenuDish
import com.starin.qin.deux.nativeapp.data.MobileConfig
import com.starin.qin.deux.nativeapp.data.MonthlyRecap
import com.starin.qin.deux.nativeapp.data.OrderDraft
import com.starin.qin.deux.nativeapp.data.Recommendation
import com.starin.qin.deux.nativeapp.data.SessionRepository
import com.starin.qin.deux.nativeapp.data.SettingsStatus
import com.starin.qin.deux.nativeapp.network.ApiException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.YearMonth

data class DeuxUiState(
    val checkingSession: Boolean = true,
    val authenticated: Boolean = false,
    val busy: Boolean = false,
    val selectedDate: String = LocalDate.now().toString(),
    val currentMemberId: Int? = null,
    val bootstrap: AppBootstrap? = null,
    val config: MobileConfig? = null,
    val recommendations: List<Recommendation> = emptyList(),
    val historyMonth: String = YearMonth.now().toString(),
    val historyMemberId: Int? = null,
    val history: List<MealOrder> = emptyList(),
    val memoryMonth: String = YearMonth.now().toString(),
    val memories: List<MealMemory> = emptyList(),
    val memoryPhotos: Map<Int, Bitmap> = emptyMap(),
    val recapMonth: String = YearMonth.now().toString(),
    val recap: MonthlyRecap? = null,
    val recapCover: Bitmap? = null,
    val settingsStatus: SettingsStatus? = null,
    val tails: List<CustomTail> = emptyList(),
    val error: String? = null,
    val message: String? = null,
)

class DeuxViewModel(private val repository: SessionRepository) : ViewModel() {
    private val _uiState = MutableStateFlow(DeuxUiState())
    val uiState: StateFlow<DeuxUiState> = _uiState.asStateFlow()

    init { restoreSession() }

    fun restoreSession() = viewModelScope.launch {
        runCatching { repository.restoreSession() }
            .onSuccess { session ->
                _uiState.update { it.copy(checkingSession = false, authenticated = session.authenticated, error = null) }
                if (session.authenticated) loadInitialData()
            }
            .onFailure { error ->
                _uiState.update { it.copy(checkingSession = false, authenticated = false, error = error.userMessage()) }
            }
    }

    fun login(password: String) = launchAction {
        repository.login(password)
        _uiState.update { it.copy(authenticated = true) }
        loadInitialData()
    }

    fun logout() = viewModelScope.launch {
        runCatching { repository.logout() }
        _uiState.value = DeuxUiState(checkingSession = false)
    }

    private suspend fun loadInitialData() {
        _uiState.update { it.copy(busy = true, error = null) }
        try {
            val config = repository.loadMobileConfig()
            val date = config.serverDate
            val bootstrap = repository.loadBootstrap(date)
            val activeIds = bootstrap.members.filter { it.active }.map { it.id }
            val memberId = repository.savedMemberId()?.takeIf { it in activeIds } ?: activeIds.firstOrNull()
            if (memberId != null) repository.saveMemberId(memberId)
            _uiState.update {
                it.copy(
                    busy = false,
                    selectedDate = date,
                    config = config,
                    bootstrap = bootstrap,
                    currentMemberId = memberId,
                )
            }
        } catch (error: Throwable) {
            handleFailure(error)
        }
    }

    fun refreshBootstrap(message: String? = null) = viewModelScope.launch {
        loadBootstrap(_uiState.value.selectedDate, message)
    }

    fun shiftDate(days: Long) {
        val date = LocalDate.parse(_uiState.value.selectedDate).plusDays(days).toString()
        selectDate(date)
    }

    fun selectDate(date: String) {
        _uiState.update { it.copy(selectedDate = date) }
        viewModelScope.launch { loadBootstrap(date) }
    }

    fun selectMember(memberId: Int) {
        repository.saveMemberId(memberId)
        _uiState.update { it.copy(currentMemberId = memberId) }
    }

    private suspend fun loadBootstrap(date: String, message: String? = null) {
        _uiState.update { it.copy(busy = true, error = null) }
        try {
            val bootstrap = repository.loadBootstrap(date)
            _uiState.update { it.copy(busy = false, bootstrap = bootstrap, message = message) }
        } catch (error: Throwable) { handleFailure(error) }
    }

    fun loadRecommendations() = launchAction {
        val memberId = requireMember()
        val recommendations = repository.loadRecommendations(memberId)
        _uiState.update { it.copy(recommendations = recommendations, message = "为你们挑了三道") }
    }

    fun saveOrder(draft: OrderDraft, editingOrderId: Int?) = launchAction {
        repository.saveOrder(draft, editingOrderId)
        loadBootstrap(draft.orderDate, if (editingOrderId == null) "已经放上餐桌啦" else "点餐已更新")
    }

    fun deleteOrder(orderId: Int) = launchAction {
        repository.deleteOrder(orderId)
        loadBootstrap(_uiState.value.selectedDate, "点餐已删除")
    }

    fun cloneOrder(orderId: Int, targetDate: String, mealType: String? = null) = launchAction {
        repository.cloneOrder(orderId, targetDate, mealType)
        _uiState.update { it.copy(message = "已复刻到 $targetDate") }
    }

    fun toggleFavorite(dish: MenuDish) = launchAction {
        val memberId = requireMember()
        repository.setFavorite(memberId, dish.id, memberId !in dish.favoriteMemberIds)
        loadBootstrap(_uiState.value.selectedDate, if (memberId in dish.favoriteMemberIds) "已取消收藏" else "收进我的喜欢")
    }

    fun toggleConfirmation(mealType: String) = launchAction {
        val state = _uiState.value
        val memberId = requireMember()
        val plan = state.bootstrap?.plans?.find { it.mealType == mealType }
        repository.toggleConfirmation(plan, state.selectedDate, mealType, memberId)
        loadBootstrap(state.selectedDate, "确认状态已更新")
    }

    fun sendNotification(mealType: String) = launchAction {
        val message = repository.sendNotification(_uiState.value.selectedDate, mealType)
        loadBootstrap(_uiState.value.selectedDate, message)
    }

    fun setHistoryMonth(month: String) {
        _uiState.update { it.copy(historyMonth = month) }
        loadHistory()
    }

    fun setHistoryMember(memberId: Int?) {
        _uiState.update { it.copy(historyMemberId = memberId) }
        loadHistory()
    }

    fun loadHistory() = launchAction {
        val state = _uiState.value
        _uiState.update { it.copy(history = repository.loadHistory(state.historyMonth, state.historyMemberId)) }
    }

    fun setMemoryMonth(month: String) {
        _uiState.update { it.copy(memoryMonth = month) }
        loadMemories()
    }

    fun loadMemories() = launchAction {
        refreshMemories()
    }

    private suspend fun refreshMemories() {
        val memories = repository.loadMemories(_uiState.value.memoryMonth)
        _uiState.update { it.copy(memories = memories, memoryPhotos = emptyMap()) }
        memories.forEach { memory ->
            runCatching { repository.loadMemoryPhoto(memory.photoUrl) }.onSuccess { bytes ->
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.let { bitmap ->
                    _uiState.update { state -> state.copy(memoryPhotos = state.memoryPhotos + (memory.id to bitmap)) }
                }
            }
        }
    }

    fun uploadMemory(uri: Uri, date: String, mealType: String, caption: String) = launchAction {
        val config = _uiState.value.config ?: repository.loadMobileConfig()
        repository.uploadMemory(uri, date, mealType, caption, requireMember(), config)
        _uiState.update { it.copy(memoryMonth = YearMonth.from(LocalDate.parse(date)).toString(), message = "这顿饭已经收进回忆") }
        refreshMemories()
    }

    fun deleteMemory(id: Int) = launchAction {
        repository.deleteMemory(id)
        refreshMemories()
        _uiState.update { it.copy(message = "回忆已删除") }
    }

    fun setRecapMonth(month: String) {
        _uiState.update { it.copy(recapMonth = month) }
        loadRecap()
    }

    fun loadRecap() = launchAction {
        val recap = repository.loadRecap(_uiState.value.recapMonth)
        val cover = recap.coverPhotoUrl?.let { path ->
            runCatching {
                val bytes = repository.loadMemoryPhoto(path)
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            }.getOrNull()
        }
        _uiState.update { it.copy(recap = recap, recapCover = cover) }
    }

    fun loadSettings() = launchAction {
        val status = repository.loadSettingsStatus()
        val tails = repository.loadTails()
        _uiState.update { it.copy(settingsStatus = status, tails = tails) }
    }

    fun addMember(name: String) = launchAction {
        repository.addMember(name)
        loadBootstrap(_uiState.value.selectedDate, "成员已添加")
    }

    fun updateMember(member: Member) = launchAction {
        repository.updateMember(member)
        loadBootstrap(_uiState.value.selectedDate, "成员设置已保存")
    }

    fun addMenuDish(name: String, category: String) = launchAction {
        repository.addMenuDish(name, category)
        loadBootstrap(_uiState.value.selectedDate, "菜品已加入菜单")
    }

    fun updateMenuDish(dish: MenuDish) = launchAction {
        repository.updateMenuDish(dish)
        loadBootstrap(_uiState.value.selectedDate, "菜品已保存")
    }

    fun addTail(content: String) = launchAction {
        repository.addTail(content)
        _uiState.update { it.copy(tails = repository.loadTails(), message = "温馨寄语已添加") }
    }

    fun toggleTail(tail: CustomTail) = launchAction {
        repository.updateTail(tail.copy(enabled = !tail.enabled))
        _uiState.update { it.copy(tails = repository.loadTails()) }
    }

    fun deleteTail(id: Int) = launchAction {
        repository.deleteTail(id)
        _uiState.update { it.copy(tails = repository.loadTails(), message = "寄语已删除") }
    }

    fun clearNotice() = _uiState.update { it.copy(error = null, message = null) }

    private fun launchAction(action: suspend () -> Unit) = viewModelScope.launch {
        _uiState.update { it.copy(busy = true, error = null) }
        try {
            action()
            _uiState.update { it.copy(busy = false) }
        } catch (error: Throwable) { handleFailure(error) }
    }

    private suspend fun handleFailure(error: Throwable) {
        if (error is ApiException && error.statusCode == 401) {
            runCatching { repository.logout() }
            _uiState.value = DeuxUiState(checkingSession = false, error = "登录状态已失效")
        } else {
            _uiState.update { it.copy(checkingSession = false, busy = false, error = error.userMessage()) }
        }
    }

    private fun requireMember(): Int = _uiState.value.currentMemberId
        ?: throw ApiException(null, "请先选择“我是谁”")

    private fun Throwable.userMessage(): String = message ?: "操作失败，请稍后重试"
}

class DeuxViewModelFactory(private val repository: SessionRepository) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T = DeuxViewModel(repository) as T
}
