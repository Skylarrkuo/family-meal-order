<script setup>
import { useMealApp } from '../composables/useMealApp'

const { cloneOrderId, cloneTarget, cloneOrder } = useMealApp()
</script>

<template>
  <div v-if="cloneOrderId" class="modal-backdrop" @click.self="cloneOrderId = null">
    <section class="mini-modal"><span class="eyebrow">QUICK COPY</span><h2>把这份点餐复刻到</h2><input v-model="cloneTarget" type="date"><div><button class="text-button" @click="cloneOrderId = null">取消</button><button class="button button--primary" @click="cloneOrder">确认复刻</button></div></section>
  </div>
</template>
