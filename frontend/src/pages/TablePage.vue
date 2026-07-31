<script setup>
import AppIcon from '../components/AppIcon.vue'
import AppDatePicker from '../components/AppDatePicker.vue'
import { useMealApp, today } from '../composables/useMealApp'

const {
  selectedDate, selectedDateLabel, recommendations, recommending, loading, meals,
  activeMembers, currentMemberId, navigate, shiftDate, loadRecommendations,
  openNewOrder, mealPlan, openEditOrder, openClone, deleteOrder,
  toggleConfirmation, sendNotify,
} = useMealApp()
</script>

<template>
  <section class="page table-page">
    <div class="date-ribbon">
      <button @click="shiftDate(-1)" aria-label="前一天"><AppIcon name="chevron-left" /></button>
      <AppDatePicker v-model="selectedDate" variant="ribbon" :eyebrow="selectedDate === today ? '今天' : '计划日'" :display-label="selectedDateLabel" aria-label="选择用餐日期" />
      <button @click="shiftDate(1)" aria-label="后一天"><AppIcon name="chevron-right" /></button>
    </div>
    <div class="table-subnav"><button @click="navigate('history', '/history')">翻翻以前吃过什么 →</button></div>

    <section class="recommendation-card">
      <div><span class="eyebrow">今晚灵感</span><h2>别纠结，交给餐桌</h2><p>偏爱共同收藏，也会避开最近常吃的菜。</p></div>
      <button class="button button--ink" :disabled="recommending" @click="loadRecommendations">{{ recommending ? '正在想…' : '帮我们选' }}</button>
      <div v-if="recommendations.length" class="recommendation-result">
        <button v-for="item in recommendations" :key="item.id" class="dish-ticket">{{ item.name }}<small>{{ item.recently_eaten ? '最近吃过' : '久违了' }}</small></button>
        <button class="button button--pink" @click="openNewOrder('晚餐', recommendations)">就吃这组</button>
      </div>
    </section>

    <div v-if="loading" class="loading-card">正在摆好今天的餐具…</div>
    <div v-else class="meal-stack">
      <article v-for="meal in meals" :key="meal.meal_type" class="meal-board" :class="`meal-board--${meal.meal_type}`">
        <header class="meal-board__header">
          <div><span class="meal-dot"></span><h2>{{ meal.meal_type }}</h2><small>{{ meal.orders.length ? `${meal.orders.length} 份心愿` : '还没有人点餐' }}</small></div>
          <button class="button button--small" @click="openNewOrder(meal.meal_type)">＋ 点餐</button>
        </header>

        <div v-if="meal.items.length" class="aggregate-strip">
          <span class="aggregate-label">合起来要准备</span>
          <span v-for="item in meal.items" :key="item.name" class="aggregate-chip">{{ item.name }}<b>×{{ item.quantity }}</b></span>
        </div>

        <div class="order-grid">
          <div v-for="order in meal.orders" :key="order.id" class="order-note-card">
            <div class="order-note-card__top"><strong>{{ order.member }}</strong><span :class="`state state--${order.status}`">{{ order.status === 'sent' ? '已通知' : order.status === 'partial' ? '部分通知' : '待通知' }}</span></div>
            <div class="order-dishes"><span v-for="item in order.items" :key="`${item.name}-${item.quantity}`">{{ item.name }}<b v-if="item.quantity > 1">×{{ item.quantity }}</b></span></div>
            <p v-if="order.note">“{{ order.note }}”</p>
            <div class="mini-actions"><button @click="openEditOrder(order)">编辑</button><button @click="openClone(order)">复刻</button><button @click="deleteOrder(order)">删除</button></div>
          </div>
        </div>

        <footer v-if="meal.orders.length" class="agreement-bar" :class="{ confirmed: mealPlan(meal.meal_type)?.status === 'confirmed' }">
          <div>
            <strong>{{ mealPlan(meal.meal_type)?.status === 'confirmed' ? '这顿饭，说定了' : '等两个人都点头' }}</strong>
            <div class="seat-stamps"><span v-for="member in activeMembers" :key="member.id" :class="{ stamped: mealPlan(meal.meal_type)?.confirmed_member_ids.includes(member.id) }">{{ member.name.slice(0, 1) }}</span></div>
          </div>
          <div class="agreement-actions">
            <button class="button button--small" @click="toggleConfirmation(meal.meal_type)">{{ mealPlan(meal.meal_type)?.confirmed_member_ids.includes(currentMemberId) ? '撤回' : '我确认' }}</button>
            <button class="text-button" @click="sendNotify(meal.meal_type)">发通知</button>
          </div>
        </footer>
      </article>
    </div>
  </section>
</template>
