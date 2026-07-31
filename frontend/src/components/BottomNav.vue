<script setup>
import { useMealApp } from '../composables/useMealApp'

const { page, navigate } = useMealApp()
</script>

<template>
  <nav class="bottom-nav">
    <button :class="{ active: page === 'table' || page === 'history' }" @click="navigate('table', '/')"><i>⌂</i><span>餐桌</span></button>
    <button :class="{ active: page === 'favorites' }" @click="navigate('favorites', '/menu')"><i>♥</i><span>喜欢</span></button>
    <button :class="{ active: page === 'memories' }" @click="navigate('memories', '/memories')"><i>▣</i><span>回忆</span></button>
    <button :class="{ active: page === 'recap' }" @click="navigate('recap', '/recap')"><i>✦</i><span>月报</span></button>
    <button :class="{ active: page === 'settings' }" @click="navigate('settings', '/admin')"><i>⚙</i><span>设置</span></button>
  </nav>
</template>
