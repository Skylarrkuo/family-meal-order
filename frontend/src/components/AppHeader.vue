<script setup>
import { useMealApp } from '../composables/useMealApp'

const { activeMembers, currentMemberId, navigate, logout } = useMealApp()
</script>

<template>
  <header class="app-header">
    <div class="brand-lockup" @click="navigate('table', '/')">
      <div class="brand-plates"><i></i><b>♥</b><i></i></div>
      <div><small>DEUX · TWO OF US</small><h1>双人份</h1></div>
    </div>
    <div class="identity-control">
      <span>我是</span>
      <select v-model.number="currentMemberId"><option v-for="member in activeMembers" :key="member.id" :value="member.id">{{ member.name }}</option></select>
      <button class="icon-button" title="退出" @click="logout">↗</button>
    </div>
  </header>
</template>
