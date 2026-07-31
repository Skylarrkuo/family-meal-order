<script setup>
import { useMealApp } from '../composables/useMealApp'

const { historyMonth, historyMemberId, historyOrders, members, loadHistory, navigate, openClone } = useMealApp()
</script>

<template>
  <section class="page history-page">
    <header class="page-heading"><span class="eyebrow">MEAL ARCHIVE</span><h2>以前吃过什么</h2><p>按月份和成员翻找，也可以把喜欢的一顿快速复刻。</p></header>
    <div class="history-filters">
      <input v-model="historyMonth" type="month" @change="loadHistory">
      <select v-model="historyMemberId" @change="loadHistory"><option value="">全部成员</option><option v-for="member in members" :key="member.id" :value="member.id">{{ member.name }}</option></select>
      <button class="button button--small" @click="navigate('table', '/')">回到餐桌</button>
    </div>
    <div v-if="historyOrders.length" class="history-timeline">
      <article v-for="order in historyOrders" :key="order.id" class="history-entry">
        <time>{{ order.order_date.slice(5).replace('-', '/') }}</time>
        <div><header><strong>{{ order.member }}</strong><span>{{ order.meal_type }}</span></header><p><b v-for="item in order.items" :key="item.name">{{ item.name }}{{ item.quantity > 1 ? `×${item.quantity}` : '' }}</b></p><small v-if="order.note">“{{ order.note }}”</small></div>
        <button @click="openClone(order)">复刻</button>
      </article>
    </div>
    <div v-else class="empty-invitation">这个月没有点餐记录，换个月份看看。</div>
  </section>
</template>
