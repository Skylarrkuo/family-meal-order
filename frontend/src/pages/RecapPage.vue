<script setup>
import AppDatePicker from '../components/AppDatePicker.vue'
import { useMealApp } from '../composables/useMealApp'

const { recap, recapMonth, loadRecap } = useMealApp()
</script>

<template>
  <section class="page recap-page">
    <header class="page-heading"><span class="eyebrow">MONTHLY POSTCARD</span><h2>这个月，我们吃得怎样</h2></header>
    <div class="month-control"><AppDatePicker v-model="recapMonth" mode="month" aria-label="选择月报月份" @change="loadRecap" /></div>
    <article v-if="recap" class="recap-postcard">
      <div class="recap-photo" :style="recap.cover_photo_url ? { backgroundImage: `url(${recap.cover_photo_url})` } : {}"><span v-if="!recap.cover_photo_url">♥</span></div>
      <div class="recap-copy"><span class="eyebrow">{{ recap.month }}</span><h2>{{ recap.meal_days }} 天一起好好吃饭</h2><p>留下 {{ recap.order_count }} 份点餐心愿，收藏了 {{ recap.memory_count }} 张照片。</p></div>
      <div class="recap-numbers"><div><b>{{ recap.shared_favorite_count }}</b><span>共同喜欢</span></div><div><b>{{ recap.order_count }}</b><span>次点餐</span></div><div><b>{{ recap.memory_count }}</b><span>张回忆</span></div></div>
      <div class="top-flavors"><span>本月常驻菜单</span><ol><li v-for="item in recap.top_items" :key="item.name"><b>{{ item.name }}</b><em>×{{ item.quantity }}</em></li></ol></div>
    </article>
  </section>
</template>
