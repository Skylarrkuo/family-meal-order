<script setup>
import { defineAsyncComponent, onBeforeUnmount, onMounted } from 'vue'
import AppHeader from './components/AppHeader.vue'
import BottomNav from './components/BottomNav.vue'
import CloneDialog from './components/CloneDialog.vue'
import OrderEditor from './components/OrderEditor.vue'
import OnboardingTour from './components/OnboardingTour.vue'
import { createMealAppStore, provideMealApp } from './composables/useMealApp'

const TablePage = defineAsyncComponent(() => import('./pages/TablePage.vue'))
const HistoryPage = defineAsyncComponent(() => import('./pages/HistoryPage.vue'))
const FavoritesPage = defineAsyncComponent(() => import('./pages/FavoritesPage.vue'))
const MemoriesPage = defineAsyncComponent(() => import('./pages/MemoriesPage.vue'))
const RecapPage = defineAsyncComponent(() => import('./pages/RecapPage.vue'))
const SettingsPage = defineAsyncComponent(() => import('./pages/SettingsPage.vue'))

const store = createMealAppStore()
provideMealApp(store)
const { page, toast, handlePopState, loadBootstrap, loadPageData } = store

onMounted(() => {
  window.addEventListener('popstate', handlePopState)
  loadBootstrap()
  loadPageData(page.value)
})

onBeforeUnmount(() => window.removeEventListener('popstate', handlePopState))
</script>

<template>
  <div class="app-shell">
    <AppHeader />
    <main>
      <TablePage v-if="page === 'table'" />
      <HistoryPage v-else-if="page === 'history'" />
      <FavoritesPage v-else-if="page === 'favorites'" />
      <MemoriesPage v-else-if="page === 'memories'" />
      <RecapPage v-else-if="page === 'recap'" />
      <SettingsPage v-else />
    </main>
    <BottomNav />
    <transition name="toast"><div v-if="toast.show" class="toast" :class="`toast--${toast.type}`">{{ toast.message }}</div></transition>
    <OrderEditor />
    <CloneDialog />
    <OnboardingTour />
  </div>
</template>
