<script setup>
import AppSelect from '../components/AppSelect.vue'
import AppIcon from '../components/AppIcon.vue'
import AppDatePicker from '../components/AppDatePicker.vue'
import { useMealApp } from '../composables/useMealApp'

const { memoryForm, saving, memoryMonth, memories, saveMemory, loadMemories, deleteMemory } = useMealApp()
const mealOptions = [
  { value: '早餐', label: '早餐', hint: '清晨' },
  { value: '午餐', label: '午餐', hint: '日间' },
  { value: '晚餐', label: '晚餐', hint: '夜晚' },
]

function choosePhoto(event) {
  const [photo] = event.target.files || []
  if (photo) memoryForm.photo = photo
}
</script>

<template>
  <section class="page memories-page">
    <header class="page-heading"><span class="eyebrow">MEAL MEMORIES</span><h2>吃饭这件小事</h2><p>照片会忘记滤镜，但不会忘记当时和谁坐在一起。</p></header>
    <form class="memory-composer" @submit.prevent="saveMemory">
      <div class="memory-composer__copy"><strong>留住这一顿</strong><span>一张照片，一句话就够了。</span></div>
      <div class="form-grid"><AppDatePicker v-model="memoryForm.date" aria-label="选择回忆日期" /><AppSelect v-model="memoryForm.meal_type" :options="mealOptions" align="right" aria-label="选择回忆餐次" /></div>
      <textarea v-model="memoryForm.caption" maxlength="300" placeholder="今天这顿饭，有什么想记住的？"></textarea>
      <div class="photo-actions">
        <label class="photo-picker"><input type="file" accept="image/jpeg,image/png,image/webp" capture="environment" @click="$event.target.value = ''" @change="choosePhoto"><AppIcon name="image" /><span>拍照</span></label>
        <label class="photo-picker"><input type="file" accept="image/jpeg,image/png,image/webp" @click="$event.target.value = ''" @change="choosePhoto"><AppIcon name="image" /><span>从相册选择</span></label>
      </div>
      <p v-if="memoryForm.photo" class="selected-photo">已选择：{{ memoryForm.photo.name }}</p>
      <button class="button button--pink" :disabled="saving">{{ saving ? '正在收藏…' : '收进回忆' }}</button>
    </form>
    <div class="month-control"><AppDatePicker v-model="memoryMonth" mode="month" aria-label="选择回忆月份" @change="loadMemories" /><span>{{ memories.length }} 张回忆</span></div>
    <div v-if="memories.length" class="polaroid-wall">
      <article v-for="(memory, index) in memories" :key="memory.id" class="polaroid" :style="{ '--tilt': `${index % 2 ? 1.4 : -1.2}deg` }">
        <img :src="memory.photo_url" :alt="memory.caption || `${memory.date}的吃饭照片`" loading="lazy" decoding="async">
        <div><strong>{{ memory.date }} · {{ memory.meal_type }}</strong><p>{{ memory.caption || '这一顿，值得记住。' }}</p><small>{{ memory.created_by }} 收藏</small></div>
        <button @click="deleteMemory(memory)" aria-label="删除回忆"><AppIcon name="trash" /></button>
      </article>
    </div>
    <div v-else class="empty-invitation">这个月还没有照片。下一顿吃饭时，记得拍一张。</div>
  </section>
</template>
