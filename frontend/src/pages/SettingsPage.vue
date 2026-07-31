<script setup>
import { useMealApp } from '../composables/useMealApp'

const {
  settingsStatus, newMember, members, newMenu, menu, newTail, tails,
  addMember, saveMemberSettings, toggleMemberActive, addMenuItem,
  saveMenuSettings, toggleMenuAvailable, addTail, toggleTail, deleteTail,
} = useMealApp()
</script>

<template>
  <section class="page settings-page">
    <header class="page-heading"><span class="eyebrow">TABLE SETTINGS</span><h2>餐桌设置</h2><p>座位和菜单都在这里整理。</p></header>
    <div class="config-notice" :class="{ ready: settingsStatus.wechat_configured }"><b>{{ settingsStatus.wechat_configured ? '微信通知已就绪' : '微信通知尚未配置' }}</b><span>{{ settingsStatus.wechat_configured ? '可以从餐桌按餐次发送通知。' : '在 .env 中补齐 WECHAT_APP_ID、SECRET 和 TEMPLATE_ID。' }}</span></div>
    <article class="settings-card">
      <h3>座位与通知</h3>
      <form class="inline-form" @submit.prevent="addMember"><input v-model="newMember" maxlength="50" placeholder="新成员昵称"><button class="button button--small">添加</button></form>
      <div class="setting-editor-list">
        <div v-for="member in members" :key="member.id" class="setting-editor" :class="{ muted: !member.active }">
          <div class="setting-editor__fields"><input v-model="member.name" maxlength="50" aria-label="成员昵称"><input v-model="member.wechat_open_id" maxlength="100" placeholder="微信 OpenID（可选）" aria-label="微信 OpenID"></div>
          <label class="check-control"><input v-model="member.notify" type="checkbox" :disabled="!member.active"><span>接收通知</span></label>
          <div class="setting-editor__actions"><button @click="saveMemberSettings(member)">保存</button><button @click="toggleMemberActive(member)">{{ member.active ? '停用' : '启用' }}</button></div>
        </div>
      </div>
    </article>
    <article class="settings-card">
      <h3>菜单</h3>
      <form class="inline-form inline-form--menu" @submit.prevent="addMenuItem"><input v-model="newMenu.name" maxlength="100" placeholder="菜名"><input v-model="newMenu.category" maxlength="50" placeholder="分类"><button class="button button--small">添加</button></form>
      <div class="setting-editor-list menu-setting-list">
        <div v-for="item in menu" :key="item.id" class="setting-editor setting-editor--dish" :class="{ muted: !item.available }">
          <div class="setting-editor__fields"><input v-model="item.name" maxlength="100" aria-label="菜名"><input v-model="item.category" maxlength="50" aria-label="分类"><input v-model="item.description" maxlength="200" placeholder="描述（可选）" aria-label="菜品描述"></div>
          <div class="setting-editor__actions"><button @click="saveMenuSettings(item)">保存</button><button @click="toggleMenuAvailable(item)">{{ item.available ? '下架' : '上架' }}</button></div>
        </div>
      </div>
    </article>
    <article class="settings-card">
      <h3>温馨寄语</h3><p class="settings-hint">微信通知会从内置寄语和启用的自定义寄语中随机选择。</p>
      <form class="inline-form" @submit.prevent="addTail"><input v-model="newTail" maxlength="200" placeholder="写一句只属于你们的话"><button class="button button--small">添加</button></form>
      <div class="tail-list"><div v-for="tail in tails" :key="tail.id" :class="{ muted: !tail.enabled }"><span>♥ {{ tail.content }}</span><div><button @click="toggleTail(tail)">{{ tail.enabled ? '禁用' : '启用' }}</button><button @click="deleteTail(tail)">删除</button></div></div></div>
    </article>
  </section>
</template>
