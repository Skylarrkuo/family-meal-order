<script setup>
import { useMealApp } from '../composables/useMealApp'

const {
  orderEditorOpen, editingOrderId, orderDraft, activeMembers, availableMenu,
  customDish, saving, isDraftSelected, toggleDraftMenu, addCustomDish, saveOrder,
} = useMealApp()
</script>

<template>
  <div v-if="orderEditorOpen" class="modal-backdrop" @click.self="orderEditorOpen = false">
    <section class="order-editor">
      <header><div><span class="eyebrow">ORDER NOTE</span><h2>{{ editingOrderId ? '修改这份心愿' : '今天想吃什么' }}</h2></div><button @click="orderEditorOpen = false">×</button></header>
      <div class="form-grid form-grid--three"><label>日期<input v-model="orderDraft.order_date" type="date"></label><label>点餐人<select v-model.number="orderDraft.member_id"><option v-for="member in activeMembers" :key="member.id" :value="member.id">{{ member.name }}</option></select></label><label>餐次<select v-model="orderDraft.meal_type"><option>早餐</option><option>午餐</option><option>晚餐</option></select></label></div>
      <div class="editor-menu"><button v-for="item in availableMenu" :key="item.id" :class="{ selected: isDraftSelected(item.id) }" @click="toggleDraftMenu(item)">{{ item.name }}</button></div>
      <div class="custom-row"><input v-model="customDish" maxlength="100" placeholder="菜单之外还想吃…" @keyup.enter="addCustomDish"><button @click="addCustomDish">添加</button></div>
      <div class="chosen-list"><div v-for="(item, index) in orderDraft.items" :key="`${item.menu_item_id || item.name}-${index}`"><span>{{ item.name }}</span><input v-model.number="item.quantity" type="number" min="1" max="99"><button @click="orderDraft.items.splice(index, 1)">×</button></div></div>
      <textarea v-model="orderDraft.note" maxlength="200" placeholder="口味、做法或想说的话"></textarea>
      <footer><button class="text-button" @click="orderEditorOpen = false">取消</button><button class="button button--primary" :disabled="saving" @click="saveOrder">{{ saving ? '保存中…' : '放上餐桌' }}</button></footer>
    </section>
  </div>
</template>
