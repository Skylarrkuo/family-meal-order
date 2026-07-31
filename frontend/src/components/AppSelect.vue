<script setup>
import { computed, onBeforeUnmount, onMounted, ref, useId } from 'vue'

const props = defineProps({
  modelValue: { type: [String, Number], default: '' },
  options: { type: Array, required: true },
  placeholder: { type: String, default: '请选择' },
  ariaLabel: { type: String, default: '选择选项' },
  variant: { type: String, default: 'default' },
  align: { type: String, default: 'left' },
})

const emit = defineEmits(['update:modelValue', 'change'])
const root = ref(null)
const open = ref(false)
const activeIndex = ref(0)
const menuId = `app-select-${useId()}`
const selectedIndex = computed(() => props.options.findIndex(option => option.value === props.modelValue))
const selected = computed(() => props.options[selectedIndex.value] || null)

function marker(option, index = 0) {
  if (props.variant === 'member') return option?.label?.slice(0, 1) || '·'
  return ['●', '●', '●'][index % 3]
}

function openMenu() {
  open.value = true
  activeIndex.value = selectedIndex.value >= 0 ? selectedIndex.value : 0
}

function toggle() {
  if (open.value) open.value = false
  else openMenu()
}

function choose(option) {
  emit('update:modelValue', option.value)
  emit('change', option.value)
  open.value = false
}

function move(direction) {
  if (!open.value) return openMenu()
  const total = props.options.length
  if (total) activeIndex.value = (activeIndex.value + direction + total) % total
}

function confirmActive() {
  if (!open.value) return openMenu()
  const option = props.options[activeIndex.value]
  if (option) choose(option)
}

function closeOnOutside(event) {
  if (!root.value?.contains(event.target)) open.value = false
}

function onKeydown(event) {
  if (event.key === 'Escape') open.value = false
}

onMounted(() => {
  document.addEventListener('pointerdown', closeOnOutside)
  document.addEventListener('keydown', onKeydown)
})

onBeforeUnmount(() => {
  document.removeEventListener('pointerdown', closeOnOutside)
  document.removeEventListener('keydown', onKeydown)
})
</script>

<template>
  <div
    ref="root"
    class="app-select"
    :class="[`app-select--${variant}`, `app-select--align-${align}`, { open }]"
    @keydown.down.prevent="move(1)"
    @keydown.up.prevent="move(-1)"
    @keydown.enter.prevent="confirmActive"
    @keydown.tab="open = false"
  >
    <button
      type="button"
      class="app-select__trigger"
      :aria-label="ariaLabel"
      aria-haspopup="listbox"
      :aria-expanded="open"
      :aria-controls="menuId"
      @click="toggle"
    >
      <span class="app-select__marker" :data-index="Math.max(selectedIndex, 0)">{{ marker(selected, Math.max(selectedIndex, 0)) }}</span>
      <span class="app-select__value" :class="{ placeholder: !selected }">{{ selected?.label || placeholder }}</span>
      <i class="app-select__chevron" aria-hidden="true"></i>
    </button>
    <transition name="dropdown">
      <div v-if="open" :id="menuId" class="app-select__menu" role="listbox" :aria-label="ariaLabel">
        <button
          v-for="(option, optionIndex) in options"
          :id="`${menuId}-${optionIndex}`"
          :key="`${option.value}-${optionIndex}`"
          type="button"
          role="option"
          tabindex="-1"
          :aria-selected="option.value === modelValue"
          :class="{ selected: option.value === modelValue, active: optionIndex === activeIndex }"
          @mouseenter="activeIndex = optionIndex"
          @click="choose(option)"
        >
          <span class="app-select__marker" :data-index="optionIndex">{{ marker(option, optionIndex) }}</span>
          <span><strong>{{ option.label }}</strong><small v-if="option.hint">{{ option.hint }}</small></span>
          <b aria-hidden="true">✓</b>
        </button>
      </div>
    </transition>
  </div>
</template>
