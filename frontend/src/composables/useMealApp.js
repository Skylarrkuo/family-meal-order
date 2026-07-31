import { computed, inject, provide, reactive, ref, watch } from 'vue'
import { api, getCsrfToken } from '../services/api'

export const today = new Date().toISOString().slice(0, 10)
export const pageMap = {
  '/': 'table', '/summary': 'table', '/history': 'history',
  '/menu': 'favorites', '/memories': 'memories', '/recap': 'recap', '/admin': 'settings',
}

const mealAppKey = Symbol('meal-app')

export function createMealAppStore() {
  const page = ref(pageMap[location.pathname] || 'table')
  const selectedDate = ref(new URLSearchParams(location.search).get('date') || today)
  const currentMemberId = ref(Number(localStorage.getItem('currentMemberId')) || null)
  const members = ref([])
  const menu = ref([])
  const meals = ref([])
  const plans = ref([])
  const loading = ref(true)
  const toast = reactive({ show: false, message: '', type: 'info' })
  const recommendations = ref([])
  const recommending = ref(false)
  const orderEditorOpen = ref(false)
  const editingOrderId = ref(null)
  const orderDraft = reactive({ member_id: null, meal_type: '午餐', order_date: today, note: '', items: [] })
  const customDish = ref('')
  const cloneTarget = ref('')
  const cloneOrderId = ref(null)
  const memories = ref([])
  const memoryMonth = ref(today.slice(0, 7))
  const memoryForm = reactive({ date: today, meal_type: '晚餐', caption: '', photo: null })
  const recap = ref(null)
  const recapMonth = ref(today.slice(0, 7))
  const saving = ref(false)
  const newMenu = reactive({ name: '', category: '家常菜' })
  const newMember = ref('')
  const historyMonth = ref(today.slice(0, 7))
  const historyMemberId = ref('')
  const historyOrders = ref([])
  const tails = ref([])
  const newTail = ref('')
  const settingsStatus = ref({ wechat_configured: false, https_cookie: false, upload_limit_mb: 8 })

  const activeMembers = computed(() => members.value.filter(member => member.active))
  const availableMenu = computed(() => menu.value.filter(item => item.available))
  const selectedDateLabel = computed(() => {
    const value = new Date(`${selectedDate.value}T12:00:00`)
    return new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'short' }).format(value)
  })
  const sharedFavorites = computed(() => menu.value.filter(item => item.favorite_member_ids?.length >= 2))

  let toastTimer
  function notify(message, type = 'success') {
    toast.message = message
    toast.type = type
    toast.show = true
    clearTimeout(toastTimer)
    toastTimer = setTimeout(() => { toast.show = false }, 2600)
  }

  function memberName(id) {
    return members.value.find(member => member.id === id)?.name || '未知'
  }

  async function loadBootstrap() {
    loading.value = true
    try {
      const data = await api(`/api/app/bootstrap?date=${selectedDate.value}`)
      members.value = data.members
      menu.value = data.menu
      meals.value = data.meals
      plans.value = data.plans
      if (!currentMemberId.value || !activeMembers.value.some(member => member.id === currentMemberId.value)) {
        currentMemberId.value = activeMembers.value[0]?.id || null
      }
    } catch (error) { notify(error.message, 'error') }
    finally { loading.value = false }
  }

  async function loadMemories() {
    try { memories.value = await api(`/api/memories?month=${memoryMonth.value}`) }
    catch (error) { notify(error.message, 'error') }
  }

  async function loadRecap() {
    try { recap.value = await api(`/api/recap?month=${recapMonth.value}`) }
    catch (error) { notify(error.message, 'error') }
  }

  async function loadHistory() {
    try {
      const memberQuery = historyMemberId.value ? `&member_id=${historyMemberId.value}` : ''
      historyOrders.value = await api(`/api/orders/history?month=${historyMonth.value}${memberQuery}`)
    } catch (error) { notify(error.message, 'error') }
  }

  async function loadSettings() {
    try {
      const [tailData, statusData] = await Promise.all([api('/api/tails'), api('/api/settings/status')])
      tails.value = tailData
      settingsStatus.value = statusData
    } catch (error) { notify(error.message, 'error') }
  }

  function loadPageData(nextPage) {
    if (nextPage === 'memories') loadMemories()
    if (nextPage === 'recap') loadRecap()
    if (nextPage === 'history') loadHistory()
    if (nextPage === 'settings') loadSettings()
  }

  function navigate(nextPage, path) {
    page.value = nextPage
    history.pushState({}, '', path)
    window.scrollTo({ top: 0, behavior: 'smooth' })
    loadPageData(nextPage)
  }

  function handlePopState() {
    page.value = pageMap[location.pathname] || 'table'
    loadPageData(page.value)
  }

  function shiftDate(days) {
    const value = new Date(`${selectedDate.value}T12:00:00`)
    value.setDate(value.getDate() + days)
    selectedDate.value = value.toISOString().slice(0, 10)
  }

  function mealPlan(mealType) {
    return plans.value.find(plan => plan.meal_type === mealType)
  }

  function openNewOrder(mealType = '午餐', seededItems = []) {
    editingOrderId.value = null
    orderDraft.member_id = currentMemberId.value
    orderDraft.meal_type = mealType
    orderDraft.order_date = selectedDate.value
    orderDraft.note = ''
    orderDraft.items = seededItems.map(item => ({ menu_item_id: item.id, name: item.name, quantity: 1 }))
    customDish.value = ''
    orderEditorOpen.value = true
  }

  function openEditOrder(order) {
    editingOrderId.value = order.id
    orderDraft.member_id = order.member_id
    orderDraft.meal_type = order.meal_type
    orderDraft.order_date = order.order_date
    orderDraft.note = order.note || ''
    orderDraft.items = order.items.map(item => ({
      menu_item_id: item.menu_item_id, custom_name: item.custom_name,
      name: item.name, quantity: item.quantity,
    }))
    customDish.value = ''
    orderEditorOpen.value = true
  }

  function toggleDraftMenu(item) {
    const index = orderDraft.items.findIndex(entry => entry.menu_item_id === item.id)
    if (index >= 0) orderDraft.items.splice(index, 1)
    else orderDraft.items.push({ menu_item_id: item.id, name: item.name, quantity: 1 })
  }

  function isDraftSelected(id) {
    return orderDraft.items.some(item => item.menu_item_id === id)
  }

  function addCustomDish() {
    const name = customDish.value.trim()
    if (!name) return
    orderDraft.items.push({ custom_name: name, name, quantity: 1, category: '其他' })
    customDish.value = ''
  }

  async function saveOrder() {
    if (!orderDraft.member_id || !orderDraft.items.length) return notify('请选择点餐人和菜品', 'error')
    saving.value = true
    try {
      const payload = {
        member_id: Number(orderDraft.member_id), meal_type: orderDraft.meal_type,
        order_date: orderDraft.order_date, note: orderDraft.note,
        items: orderDraft.items.map(item => ({
          ...(item.menu_item_id ? { menu_item_id: item.menu_item_id } : { custom_name: item.name, category: item.category || '其他' }),
          quantity: Number(item.quantity),
        })),
      }
      const url = editingOrderId.value ? `/api/orders/${editingOrderId.value}` : '/api/orders'
      await api(url, { method: editingOrderId.value ? 'PUT' : 'POST', body: JSON.stringify(payload) })
      orderEditorOpen.value = false
      selectedDate.value = orderDraft.order_date
      await loadBootstrap()
      notify(editingOrderId.value ? '点餐已更新' : '已经放上餐桌啦')
    } catch (error) { notify(error.message, 'error') }
    finally { saving.value = false }
  }

  function openClone(order) {
    cloneOrderId.value = order.id
    const tomorrow = new Date(`${order.order_date || selectedDate.value}T12:00:00`)
    tomorrow.setDate(tomorrow.getDate() + 1)
    cloneTarget.value = tomorrow.toISOString().slice(0, 10)
  }

  async function cloneOrder() {
    try {
      await api(`/api/orders/${cloneOrderId.value}/clone`, {
        method: 'POST', body: JSON.stringify({ target_date: cloneTarget.value }),
      })
      cloneOrderId.value = null
      notify(`已复刻到 ${cloneTarget.value}`)
    } catch (error) { notify(error.message, 'error') }
  }

  async function deleteOrder(order) {
    if (!confirm(`删除${order.member}的这条点餐？`)) return
    try {
      await api(`/api/orders/${order.id}/delete`, { method: 'POST' })
      await loadBootstrap()
      notify('点餐已删除')
    } catch (error) { notify(error.message, 'error') }
  }

  async function loadRecommendations() {
    recommending.value = true
    try { recommendations.value = await api(`/api/recommendations?count=3&member_id=${currentMemberId.value || ''}`) }
    catch (error) { notify(error.message, 'error') }
    finally { recommending.value = false }
  }

  async function toggleFavorite(item) {
    if (!currentMemberId.value) return notify('先选择“我是谁”', 'error')
    const favorite = !item.favorite_member_ids?.includes(currentMemberId.value)
    try {
      await api('/api/favorites', {
        method: 'POST', body: JSON.stringify({ member_id: currentMemberId.value, menu_item_id: item.id, favorite }),
      })
      await loadBootstrap()
      notify(favorite ? '收进我的喜欢' : '已取消收藏')
    } catch (error) { notify(error.message, 'error') }
  }

  async function toggleConfirmation(mealType) {
    if (!currentMemberId.value) return notify('先选择“我是谁”', 'error')
    const plan = mealPlan(mealType)
    try {
      if (!plan) {
        const data = await api('/api/plans', {
          method: 'POST', body: JSON.stringify({ date: selectedDate.value, meal_type: mealType, created_by_id: currentMemberId.value }),
        })
        plans.value.push(data.plan)
        notify('已发起确认，等对方盖章')
        return
      }
      const confirmed = !plan.confirmed_member_ids.includes(currentMemberId.value)
      const data = await api(`/api/plans/${plan.id}/confirm`, {
        method: 'POST', body: JSON.stringify({ member_id: currentMemberId.value, confirmed }),
      })
      plans.value = plans.value.map(item => item.id === plan.id ? data.plan : item)
      notify(data.plan.status === 'confirmed' ? '两个人都确认啦！' : confirmed ? '你已确认' : '已撤回确认')
    } catch (error) { notify(error.message, 'error') }
  }

  async function sendNotify(mealType) {
    try {
      const data = await api('/api/notify', {
        method: 'POST', body: JSON.stringify({ date: selectedDate.value, meal_type: mealType }),
      })
      notify(data.message, data.partial ? 'info' : 'success')
      await loadBootstrap()
    } catch (error) { notify(error.message, 'error') }
  }

  async function saveMemory() {
    if (!memoryForm.photo) return notify('先选一张吃饭照片', 'error')
    if (!currentMemberId.value) return notify('先选择“我是谁”', 'error')
    const body = new FormData()
    body.append('date', memoryForm.date)
    body.append('meal_type', memoryForm.meal_type)
    body.append('caption', memoryForm.caption)
    body.append('created_by_id', String(currentMemberId.value))
    body.append('photo', memoryForm.photo)
    saving.value = true
    try {
      await api('/api/memories', { method: 'POST', body })
      memoryForm.caption = ''
      memoryForm.photo = null
      memoryMonth.value = memoryForm.date.slice(0, 7)
      await loadMemories()
      notify('这顿饭已经收进回忆')
    } catch (error) { notify(error.message, 'error') }
    finally { saving.value = false }
  }

  async function deleteMemory(memory) {
    if (!confirm('删除这张吃饭回忆？')) return
    try {
      await api(`/api/memories/${memory.id}`, { method: 'DELETE' })
      await loadMemories()
      notify('回忆已删除')
    } catch (error) { notify(error.message, 'error') }
  }

  async function addMenuItem() {
    try {
      await api('/api/menu', { method: 'POST', body: JSON.stringify(newMenu) })
      newMenu.name = ''
      await loadBootstrap()
      notify('菜品已加入菜单')
    } catch (error) { notify(error.message, 'error') }
  }

  async function toggleMenuAvailable(item) {
    try {
      await api(`/api/menu/${item.id}`, { method: 'PUT', body: JSON.stringify({ available: !item.available }) })
      await loadBootstrap()
    } catch (error) { notify(error.message, 'error') }
  }

  async function addMember() {
    const name = newMember.value.trim()
    if (!name) return
    try {
      await api('/api/members', { method: 'POST', body: JSON.stringify({ name, notify: true }) })
      newMember.value = ''
      await loadBootstrap()
      notify('新座位准备好了')
    } catch (error) { notify(error.message, 'error') }
  }

  async function toggleMemberActive(member) {
    try {
      await api(`/api/members/${member.id}`, {
        method: 'PUT', body: JSON.stringify({ active: !member.active, ...(!member.active ? {} : { notify: false }) }),
      })
      await loadBootstrap()
    } catch (error) { notify(error.message, 'error') }
  }

  async function saveMemberSettings(member) {
    try {
      await api(`/api/members/${member.id}`, {
        method: 'PUT', body: JSON.stringify({
          name: member.name, wechat_open_id: member.wechat_open_id || '', notify: Boolean(member.notify),
        }),
      })
      await loadBootstrap()
      notify('成员设置已保存')
    } catch (error) { notify(error.message, 'error') }
  }

  async function saveMenuSettings(item) {
    try {
      await api(`/api/menu/${item.id}`, {
        method: 'PUT', body: JSON.stringify({ name: item.name, category: item.category, description: item.description || '' }),
      })
      await loadBootstrap()
      notify('菜品已保存')
    } catch (error) { notify(error.message, 'error') }
  }

  async function addTail() {
    const content = newTail.value.trim()
    if (!content) return
    try {
      await api('/api/tails', { method: 'POST', body: JSON.stringify({ content }) })
      newTail.value = ''
      await loadSettings()
      notify('温馨寄语已添加')
    } catch (error) { notify(error.message, 'error') }
  }

  async function toggleTail(tail) {
    try {
      await api(`/api/tails/${tail.id}`, { method: 'PUT', body: JSON.stringify({ enabled: !tail.enabled }) })
      await loadSettings()
    } catch (error) { notify(error.message, 'error') }
  }

  async function deleteTail(tail) {
    if (!confirm('删除这条温馨寄语？')) return
    try {
      await api(`/api/tails/${tail.id}`, { method: 'DELETE' })
      await loadSettings()
      notify('寄语已删除')
    } catch (error) { notify(error.message, 'error') }
  }

  async function logout() {
    const body = new FormData()
    body.append('csrf_token', getCsrfToken())
    await fetch('/logout', { method: 'POST', body })
    location.href = '/login'
  }

  watch(selectedDate, async value => {
    const url = new URL(location.href)
    url.searchParams.set('date', value)
    history.replaceState({}, '', url)
    await loadBootstrap()
  })
  watch(currentMemberId, value => {
    if (value) localStorage.setItem('currentMemberId', value)
  })

  return {
    page, selectedDate, currentMemberId, members, menu, meals, plans, loading, toast,
    recommendations, recommending, orderEditorOpen, editingOrderId, orderDraft, customDish,
    cloneTarget, cloneOrderId, memories, memoryMonth, memoryForm, recap, recapMonth, saving,
    newMenu, newMember, historyMonth, historyMemberId, historyOrders, tails, newTail,
    settingsStatus, activeMembers, availableMenu, selectedDateLabel, sharedFavorites,
    notify, navigate, handlePopState, loadPageData, loadBootstrap, shiftDate, mealPlan, memberName,
    openNewOrder, openEditOrder, toggleDraftMenu, isDraftSelected, addCustomDish, saveOrder,
    openClone, cloneOrder, deleteOrder, loadRecommendations, toggleFavorite, toggleConfirmation,
    sendNotify, loadMemories, saveMemory, deleteMemory, loadRecap, loadHistory, addMenuItem,
    toggleMenuAvailable, addMember, toggleMemberActive, saveMemberSettings, saveMenuSettings,
    loadSettings, addTail, toggleTail, deleteTail, logout,
  }
}

export function provideMealApp(store) {
  provide(mealAppKey, store)
}

export function useMealApp() {
  const store = inject(mealAppKey)
  if (!store) throw new Error('Meal app store is not available')
  return store
}
