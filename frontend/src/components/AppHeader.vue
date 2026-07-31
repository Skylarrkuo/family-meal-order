<script setup>
import { computed } from 'vue'
import AppSelect from './AppSelect.vue'
import { useMealApp } from '../composables/useMealApp'

const { activeMembers, currentMemberId, navigate, logout } = useMealApp()
const memberOptions = computed(() => activeMembers.value.map(member => ({ value: member.id, label: member.name })))

function replayGuide() {
  window.dispatchEvent(new CustomEvent('meal-app:show-guide'))
}

</script>

<template>
  <header class="app-header">
    <div class="brand-lockup" @click="navigate('table', '/')">
      <div class="brand-plates"><i></i><b>♥</b><i></i></div>
      <div><small>DEUX · TWO OF US</small><h1>双人份</h1></div>
    </div>
    <div class="identity-control">
      <span>我是</span>
      <AppSelect v-model="currentMemberId" :options="memberOptions" variant="member" align="right" aria-label="选择当前成员" />
      <button class="icon-button guide-replay" type="button" title="查看使用引导" aria-label="查看使用引导" @click="replayGuide">?</button>
      <button class="icon-button" title="退出" @click="logout">↗</button>
    </div>
  </header>
</template>
