<script setup>
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import AppIcon from './AppIcon.vue'

const props = defineProps({
  modelValue: { type: String, default: '' },
  mode: { type: String, default: 'date' },
  align: { type: String, default: 'left' },
  variant: { type: String, default: 'field' },
  eyebrow: { type: String, default: '' },
  displayLabel: { type: String, default: '' },
  ariaLabel: { type: String, default: '选择日期' },
})
const emit = defineEmits(['update:modelValue', 'change'])
const root = ref(null)
const open = ref(false)
const cursor = ref('')
const weekdays = ['一', '二', '三', '四', '五', '六', '日']
const monthNames = ['一月', '二月', '三月', '四月', '五月', '六月', '七月', '八月', '九月', '十月', '十一月', '十二月']
const todayValue = new Date().toISOString().slice(0, 10)

function resetCursor() {
  const fallback = new Date().toISOString().slice(0, 7)
  cursor.value = (props.modelValue || fallback).slice(0, 7)
}
watch(() => props.modelValue, resetCursor, { immediate: true })

const cursorYear = computed(() => Number(cursor.value.slice(0, 4)))
const cursorMonth = computed(() => Number(cursor.value.slice(5, 7)))
const title = computed(() => props.mode === 'month' ? `${cursorYear.value} 年` : `${cursorYear.value} 年 ${cursorMonth.value} 月`)
const formattedValue = computed(() => {
  if (props.displayLabel) return props.displayLabel
  if (!props.modelValue) return props.mode === 'month' ? '选择月份' : '选择日期'
  if (props.mode === 'month') return `${Number(props.modelValue.slice(5, 7))} 月 · ${props.modelValue.slice(0, 4)}`
  const date = new Date(`${props.modelValue}T12:00:00`)
  return new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'short' }).format(date)
})
const days = computed(() => {
  const first = new Date(cursorYear.value, cursorMonth.value - 1, 1)
  const offset = (first.getDay() + 6) % 7
  const count = new Date(cursorYear.value, cursorMonth.value, 0).getDate()
  return Array.from({ length: 42 }, (_, index) => {
    const day = index - offset + 1
    if (day < 1 || day > count) return null
    return `${cursor.value}-${String(day).padStart(2, '0')}`
  })
})

function shift(amount) {
  if (props.mode === 'month') {
    cursor.value = `${cursorYear.value + amount}-${String(cursorMonth.value).padStart(2, '0')}`
    return
  }
  const date = new Date(cursorYear.value, cursorMonth.value - 1 + amount, 1)
  cursor.value = `${date.getFullYear()}-${String(date.getMonth() + 1).padStart(2, '0')}`
}
function choose(value) {
  emit('update:modelValue', value)
  emit('change', value)
  open.value = false
}
function chooseMonth(index) { choose(`${cursorYear.value}-${String(index + 1).padStart(2, '0')}`) }
function chooseCurrent() { choose(todayValue.slice(0, props.mode === 'month' ? 7 : 10)) }
function closeOnOutside(event) { if (!root.value?.contains(event.target)) open.value = false }
function closeOnEscape(event) { if (event.key === 'Escape') open.value = false }
onMounted(() => { document.addEventListener('pointerdown', closeOnOutside); document.addEventListener('keydown', closeOnEscape) })
onBeforeUnmount(() => { document.removeEventListener('pointerdown', closeOnOutside); document.removeEventListener('keydown', closeOnEscape) })
</script>

<template>
  <div ref="root" class="date-picker" :class="[`date-picker--${variant}`, `date-picker--align-${align}`, { open }]">
    <button type="button" class="date-picker__trigger" :aria-label="ariaLabel" aria-haspopup="dialog" :aria-expanded="open" @click="open = !open">
      <span v-if="eyebrow" class="date-picker__eyebrow">{{ eyebrow }}</span>
      <AppIcon v-else name="calendar" />
      <strong>{{ formattedValue }}</strong>
      <AppIcon name="chevron-down" />
    </button>
    <transition name="dropdown">
      <section v-if="open" class="date-picker__panel" role="dialog" :aria-label="ariaLabel">
        <header><button type="button" aria-label="上一页" @click="shift(-1)"><AppIcon name="chevron-left" /></button><strong>{{ title }}</strong><button type="button" aria-label="下一页" @click="shift(1)"><AppIcon name="chevron-right" /></button></header>
        <template v-if="mode === 'date'">
          <div class="date-picker__week"><span v-for="day in weekdays" :key="day">{{ day }}</span></div>
          <div class="date-picker__days"><button v-for="(value, index) in days" :key="index" type="button" :disabled="!value" :class="{ selected: value === modelValue, today: value === todayValue }" @click="value && choose(value)">{{ value ? Number(value.slice(-2)) : '' }}</button></div>
        </template>
        <div v-else class="date-picker__months"><button v-for="(month, index) in monthNames" :key="month" type="button" :class="{ selected: `${cursorYear}-${String(index + 1).padStart(2, '0')}` === modelValue }" @click="chooseMonth(index)">{{ month }}</button></div>
        <footer><button type="button" @click="chooseCurrent">{{ mode === 'month' ? '回到本月' : '回到今天' }}</button><span>选择后自动关闭</span></footer>
      </section>
    </transition>
  </div>
</template>
