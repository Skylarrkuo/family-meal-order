<script setup>
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'
import AppDatePicker from './AppDatePicker.vue'
import AppSelect from './AppSelect.vue'
import { useMealApp } from '../composables/useMealApp'

const {
  orderEditorOpen, editingOrderId, orderDraft, activeMembers, availableMenu,
  customDish, saving, isDraftSelected, toggleDraftMenu, addCustomDish, saveOrder,
} = useMealApp()

const memberOptions = computed(() => activeMembers.value.map(member => ({ value: member.id, label: member.name })))
const mealOptions = [
  { value: '早餐', label: '早餐', hint: '开启一天' },
  { value: '午餐', label: '午餐', hint: '好好吃饭' },
  { value: '晚餐', label: '晚餐', hint: '坐下来聊聊' },
]
</script>

<template>
  <div v-if="orderEditorOpen" class="modal-backdrop" @click.self="orderEditorOpen = false">
    <section class="order-editor">
      <header><div><span class="eyebrow">ORDER NOTE</span><h2>{{ editingOrderId ? '修改这份心愿' : '今天想吃什么' }}</h2></div><button aria-label="关闭点餐" @click="orderEditorOpen = false"><AppIcon name="close" /></button></header>
      <div class="form-grid form-grid--three"><label>日期<AppDatePicker v-model="orderDraft.order_date" aria-label="选择点餐日期" /></label><label>点餐人<AppSelect v-model="orderDraft.member_id" :options="memberOptions" variant="member" aria-label="选择点餐人" /></label><label>餐次<AppSelect v-model="orderDraft.meal_type" :options="mealOptions" align="right" aria-label="选择餐次" /></label></div>
      <div class="editor-menu"><button v-for="item in availableMenu" :key="item.id" :class="{ selected: isDraftSelected(item.id) }" @click="toggleDraftMenu(item)">{{ item.name }}</button></div>
      <div class="custom-row"><input v-model="customDish" maxlength="100" placeholder="菜单之外还想吃…" @keyup.enter="addCustomDish"><button @click="addCustomDish">添加</button></div>
      <div class="chosen-list"><div v-for="(item, index) in orderDraft.items" :key="`${item.menu_item_id || item.name}-${index}`"><span>{{ item.name }}</span><input v-model.number="item.quantity" type="number" min="1" max="99"><button aria-label="移除菜品" @click="orderDraft.items.splice(index, 1)"><AppIcon name="close" /></button></div></div>
      <textarea v-model="orderDraft.note" maxlength="200" placeholder="口味、做法或想说的话"></textarea>
      <footer><button class="text-button" @click="orderEditorOpen = false">取消</button><button class="button button--primary" :disabled="saving" @click="saveOrder">{{ saving ? '保存中…' : '放上餐桌' }}</button></footer>
    </section>
  </div>
</template>
