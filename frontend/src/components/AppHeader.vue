<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { useMealApp } from '../composables/useMealApp'

const { activeMembers, currentMemberId, navigate, logout } = useMealApp()
const memberMenuOpen = ref(false)
const memberMenu = ref(null)
const currentMember = computed(() => activeMembers.value.find(member => member.id === currentMemberId.value))

function chooseMember(id) {
  currentMemberId.value = id
  memberMenuOpen.value = false
}

function closeOnOutside(event) {
  if (!memberMenu.value?.contains(event.target)) memberMenuOpen.value = false
}

function closeOnEscape(event) {
  if (event.key === 'Escape') memberMenuOpen.value = false
}

function replayGuide() {
  window.dispatchEvent(new CustomEvent('meal-app:show-guide'))
}

onMounted(() => {
  document.addEventListener('pointerdown', closeOnOutside)
  document.addEventListener('keydown', closeOnEscape)
})

onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', closeOnOutside)
  document.removeEventListener('keydown', closeOnEscape)
})
</script>

<template>
  <header class="app-header">
    <div class="brand-lockup" @click="navigate('table', '/')">
      <div class="brand-plates"><i></i><b>♥</b><i></i></div>
      <div><small>DEUX · TWO OF US</small><h1>双人份</h1></div>
    </div>
    <div class="identity-control">
      <span>我是</span>
      <div ref="memberMenu" class="member-select" :class="{ open: memberMenuOpen }">
        <button
          class="member-select__trigger"
          type="button"
          aria-haspopup="listbox"
          :aria-expanded="memberMenuOpen"
          @click="memberMenuOpen = !memberMenuOpen"
        >
          <span class="member-avatar">{{ currentMember?.name?.slice(0, 1) || '·' }}</span>
          <span class="member-select__name">{{ currentMember?.name || '选择成员' }}</span>
          <i aria-hidden="true"></i>
        </button>
        <transition name="dropdown">
          <div v-if="memberMenuOpen" class="member-select__menu" role="listbox" aria-label="选择当前成员">
            <small>今天是谁在点餐？</small>
            <button
              v-for="member in activeMembers"
              :key="member.id"
              type="button"
              role="option"
              :aria-selected="member.id === currentMemberId"
              :class="{ selected: member.id === currentMemberId }"
              @click="chooseMember(member.id)"
            >
              <span class="member-avatar">{{ member.name.slice(0, 1) }}</span>
              <strong>{{ member.name }}</strong>
              <b aria-hidden="true">✓</b>
            </button>
          </div>
        </transition>
      </div>
      <button class="icon-button guide-replay" type="button" title="查看使用引导" aria-label="查看使用引导" @click="replayGuide">?</button>
      <button class="icon-button" title="退出" @click="logout">↗</button>
    </div>
  </header>
</template>
