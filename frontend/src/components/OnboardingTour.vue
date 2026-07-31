<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useMealApp } from '../composables/useMealApp'
import BrandMark from './BrandMark.vue'

const STORAGE_KEY = 'deux-onboarding-complete-v1'
const steps = [
  {
    target: '.app-select--member',
    eyebrow: '先认领座位',
    title: '告诉餐桌你是谁',
    body: '点这里切换当前成员。收藏、点餐和确认都会记在你的名字下。',
    side: 'bottom',
  },
  {
    target: '.date-ribbon',
    eyebrow: '安排哪一天',
    title: '左右翻动用餐日期',
    body: '用箭头切换前后日期，也可以直接点击中间的日期快速选择。',
    side: 'bottom',
  },
  {
    target: '.meal-board .meal-board__header .button',
    eyebrow: '把心愿放上桌',
    title: '从一顿饭开始点餐',
    body: '点击“＋ 点餐”挑菜、写备注。两个人确认后，这顿饭就说定了。',
    side: 'top',
  },
  {
    target: '.bottom-nav',
    eyebrow: '不只是今天',
    title: '从这里逛遍你们的餐桌',
    body: '收藏喜欢的菜、保存吃饭回忆、查看月报；之后也能用右上角的问号重看引导。',
    side: 'top',
  },
]

const open = ref(false)
const index = ref(0)
const targetRect = ref(null)
const cardStyle = ref({})
const current = computed(() => steps[index.value])
const { page, navigate } = useMealApp()
let positionFrame = 0
let initialTimer = 0

function schedulePosition() {
  if (positionFrame) return
  positionFrame = requestAnimationFrame(() => {
    positionFrame = 0
    updatePosition()
  })
}

function togglePositionListeners(enabled) {
  const method = enabled ? 'addEventListener' : 'removeEventListener'
  window[method]('resize', schedulePosition)
  window[method]('scroll', schedulePosition, true)
  window[method]('keydown', onKeydown)
}

function waitForLayout(delay = 180) {
  return new Promise(resolve => setTimeout(resolve, delay))
}

async function focusCurrentTarget() {
  await nextTick()
  const element = document.querySelector(current.value.target)
  if (element) {
    const rect = element.getBoundingClientRect()
    const outsideViewport = rect.top < 84 || rect.bottom > window.innerHeight - 84
    if (outsideViewport) {
      element.scrollIntoView({ behavior: 'smooth', block: 'center' })
      await waitForLayout(320)
    }
  }
  updatePosition()
}

function updatePosition() {
  if (!open.value) return
  const element = document.querySelector(current.value.target)
  if (!element) {
    targetRect.value = null
    cardStyle.value = { left: '50%', top: '50%', transform: 'translate(-50%, -50%)' }
    return
  }

  const rect = element.getBoundingClientRect()
  const padding = 8
  targetRect.value = {
    left: Math.max(8, rect.left - padding),
    top: Math.max(8, rect.top - padding),
    width: Math.min(window.innerWidth - 16, rect.width + padding * 2),
    height: Math.min(window.innerHeight - 16, rect.height + padding * 2),
  }

  const cardWidth = Math.min(360, window.innerWidth - 28)
  const gap = 18
  const preferredTop = current.value.side === 'top'
    ? rect.top - gap - 230
    : rect.bottom + gap
  const top = Math.max(14, Math.min(preferredTop, window.innerHeight - 260))
  const left = Math.max(14, Math.min(rect.left + rect.width / 2 - cardWidth / 2, window.innerWidth - cardWidth - 14))
  cardStyle.value = { width: `${cardWidth}px`, left: `${left}px`, top: `${top}px` }
}

async function showTour() {
  if (page.value !== 'table') {
    navigate('table', '/')
    await waitForLayout()
  }
  index.value = 0
  open.value = true
  await focusCurrentTarget()
}

function closeTour(completed = true) {
  open.value = false
  if (completed) localStorage.setItem(STORAGE_KEY, '1')
}

async function next() {
  if (index.value === steps.length - 1) return closeTour()
  index.value += 1
  await focusCurrentTarget()
}

async function previous() {
  if (!index.value) return
  index.value -= 1
  await focusCurrentTarget()
}

function onKeydown(event) {
  if (!open.value) return
  if (event.key === 'Escape') closeTour()
  if (event.key === 'ArrowRight') next()
  if (event.key === 'ArrowLeft') previous()
}

onMounted(() => {
  window.addEventListener('meal-app:show-guide', showTour)
  if (!localStorage.getItem(STORAGE_KEY)) initialTimer = window.setTimeout(showTour, 700)
})

watch(open, enabled => togglePositionListeners(enabled))

onBeforeUnmount(() => {
  togglePositionListeners(false)
  window.removeEventListener('meal-app:show-guide', showTour)
  cancelAnimationFrame(positionFrame)
  clearTimeout(initialTimer)
})
</script>

<template>
  <Teleport to="body">
    <transition name="tour-fade">
      <div v-if="open" class="onboarding" role="dialog" aria-modal="true" aria-labelledby="tour-title">
        <div class="onboarding__veil"></div>
        <div
          v-if="targetRect"
          class="onboarding__spotlight"
          :style="{
            left: `${targetRect.left}px`, top: `${targetRect.top}px`,
            width: `${targetRect.width}px`, height: `${targetRect.height}px`,
          }"
        ></div>
        <section class="onboarding__card" :style="cardStyle">
          <header>
            <span class="onboarding__eyebrow">{{ current.eyebrow }}</span>
            <button type="button" aria-label="跳过引导" @click="closeTour()">跳过</button>
          </header>
          <BrandMark class="onboarding__brand-mark" />
          <h2 id="tour-title">{{ current.title }}</h2>
          <p>{{ current.body }}</p>
          <footer>
            <div class="onboarding__dots" aria-label="引导进度">
              <i v-for="(_, stepIndex) in steps" :key="stepIndex" :class="{ active: stepIndex === index }"></i>
            </div>
            <div>
              <button v-if="index" type="button" class="tour-back" @click="previous">上一步</button>
              <button type="button" class="button button--primary" @click="next">{{ index === steps.length - 1 ? '开始使用' : '下一步' }}</button>
            </div>
          </footer>
        </section>
      </div>
    </transition>
  </Teleport>
</template>
