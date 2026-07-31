<script setup>
import AppDatePicker from './AppDatePicker.vue'
import { useMealApp } from '../composables/useMealApp'

const { cloneOrderId, cloneTarget, cloneOrder } = useMealApp()
</script>

<template>
  <div v-if="cloneOrderId" class="modal-backdrop" @click.self="cloneOrderId = null">
    <section class="mini-modal"><span class="eyebrow">QUICK COPY</span><h2>把这份点餐复刻到</h2><AppDatePicker v-model="cloneTarget" aria-label="选择复刻日期" /><div class="mini-modal__actions"><button class="text-button" @click="cloneOrderId = null">取消</button><button class="button button--primary" @click="cloneOrder">确认复刻</button></div></section>
  </div>
</template>
