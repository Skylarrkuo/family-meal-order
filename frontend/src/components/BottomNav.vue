<script setup>
import AppIcon from './AppIcon.vue'
import { useMealApp } from '../composables/useMealApp'

const { page, navigate } = useMealApp()
</script>

<template>
  <nav class="bottom-nav">
    <button :class="{ active: page === 'table' || page === 'history' }" @click="navigate('table', '/')"><AppIcon name="table" /><span>餐桌</span></button>
    <button :class="{ active: page === 'favorites' }" @click="navigate('favorites', '/menu')"><AppIcon name="heart" /><span>喜欢</span></button>
    <button :class="{ active: page === 'memories' }" @click="navigate('memories', '/memories')"><AppIcon name="image" /><span>回忆</span></button>
    <button :class="{ active: page === 'recap' }" @click="navigate('recap', '/recap')"><AppIcon name="sparkles" /><span>月报</span></button>
    <button :class="{ active: page === 'settings' }" @click="navigate('settings', '/admin')"><AppIcon name="settings" /><span>设置</span></button>
  </nav>
</template>
