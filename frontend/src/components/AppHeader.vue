<script setup>
import { computed } from 'vue'
import AppIcon from './AppIcon.vue'
import AppSelect from './AppSelect.vue'
import BrandMark from './BrandMark.vue'
import { useMealApp } from '../composables/useMealApp'

const { activeMembers, currentMemberId, navigate, logout } = useMealApp()
const memberOptions = computed(() => activeMembers.value.map(member => ({ value: member.id, label: member.name })))

function replayGuide() {
  window.dispatchEvent(new CustomEvent('meal-app:show-guide'))
}

</script>

<template>
  <header class="app-header">
    <button class="brand-lockup" type="button" aria-label="回到餐桌首页" @click="navigate('table', '/')">
      <BrandMark />
      <div><small>DEUX · TWO OF US</small><h1>双人份</h1></div>
    </button>
    <div class="identity-control">
      <span>我是</span>
      <AppSelect v-model="currentMemberId" :options="memberOptions" variant="member" align="right" aria-label="选择当前成员" />
      <button class="icon-button guide-replay" type="button" title="查看使用引导" aria-label="查看使用引导" @click="replayGuide"><AppIcon name="help" /></button>
      <button class="icon-button" type="button" title="退出登录" aria-label="退出登录" @click="logout"><AppIcon name="logout" /></button>
    </div>
  </header>
</template>
