<script setup>
import AppIcon from '../components/AppIcon.vue'
import { useMealApp } from '../composables/useMealApp'

const { sharedFavorites, availableMenu, activeMembers, currentMemberId, toggleFavorite } = useMealApp()
</script>

<template>
  <section class="page favorites-page">
    <header class="page-heading"><span class="eyebrow">TASTE MATCH</span><h2>我们喜欢的味道</h2><p>点亮自己的爱心，两颗心都亮起就是共同收藏。</p></header>
    <div v-if="sharedFavorites.length" class="shared-shelf"><span>共同喜欢</span><b v-for="item in sharedFavorites" :key="item.id">♥ {{ item.name }}</b></div>
    <div class="dish-library">
      <article v-for="item in availableMenu" :key="item.id" class="favorite-card" :class="{ shared: item.favorite_member_ids?.length >= 2 }">
        <div><small>{{ item.category }}</small><h3>{{ item.name }}</h3></div>
        <div class="favorite-seats"><span v-for="member in activeMembers" :key="member.id" :class="{ on: item.favorite_member_ids?.includes(member.id) }">{{ member.name.slice(0, 1) }}</span></div>
        <button class="heart-button" :class="{ active: item.favorite_member_ids?.includes(currentMemberId) }" :aria-label="item.favorite_member_ids?.includes(currentMemberId) ? '取消收藏' : '收藏菜品'" @click="toggleFavorite(item)"><AppIcon name="heart" /></button>
      </article>
    </div>
  </section>
</template>
