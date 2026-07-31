<script setup>
defineProps({ name: { type: String, required: true } })
</script>

<template>
  <svg class="app-icon" viewBox="0 0 24 24" fill="none" aria-hidden="true">
    <template v-if="name === 'table'">
      <circle cx="12" cy="12" r="6.2" />
      <circle cx="12" cy="12" r="2.4" />
      <path d="M4 4v6M2.5 4v3.2A1.5 1.5 0 0 0 4 8.7a1.5 1.5 0 0 0 1.5-1.5V4M4 8.7V20M20 4v16M17.8 10h2.2M17.8 4v6" />
    </template>
    <path v-else-if="name === 'heart'" d="M20.8 5.7a5.3 5.3 0 0 0-7.5 0L12 7l-1.3-1.3a5.3 5.3 0 0 0-7.5 7.5L12 22l8.8-8.8a5.3 5.3 0 0 0 0-7.5Z" />
    <template v-else-if="name === 'image'">
      <rect x="3" y="4" width="18" height="16" rx="3" />
      <circle cx="8.5" cy="9" r="1.5" />
      <path d="m4.5 17 4.2-4.2a2 2 0 0 1 2.8 0l1.2 1.2 1.6-1.6a2 2 0 0 1 2.8 0l3.4 3.4" />
    </template>
    <template v-else-if="name === 'sparkles'">
      <path d="m12 2 1.2 3.3L16.5 6.5l-3.3 1.2L12 11l-1.2-3.3-3.3-1.2 3.3-1.2L12 2ZM18.5 12l.8 2.2 2.2.8-2.2.8-.8 2.2-.8-2.2-2.2-.8 2.2-.8.8-2.2ZM6 13l1.1 3 2.9 1.1-2.9 1.1-1.1 3-1.1-3L2 17.1 4.9 16 6 13Z" />
    </template>
    <template v-else-if="name === 'settings'">
      <path d="M4 6h10M18 6h2M4 12h2M10 12h10M4 18h7M15 18h5" />
      <circle cx="16" cy="6" r="2" /><circle cx="8" cy="12" r="2" /><circle cx="13" cy="18" r="2" />
    </template>
    <template v-else-if="name === 'help'">
      <circle cx="12" cy="12" r="9" /><path d="M9.7 9a2.5 2.5 0 1 1 3.7 2.2c-.9.5-1.4 1.1-1.4 2.3" /><path d="M12 17.2h.01" />
    </template>
    <template v-else-if="name === 'logout'">
      <path d="M10 5H6.5A2.5 2.5 0 0 0 4 7.5v9A2.5 2.5 0 0 0 6.5 19H10M14 8l4 4-4 4M9 12h9" />
    </template>
    <path v-else-if="name === 'chevron-left'" d="m15 18-6-6 6-6" />
    <path v-else-if="name === 'chevron-right'" d="m9 18 6-6-6-6" />
    <path v-else-if="name === 'chevron-down'" d="m6 9 6 6 6-6" />
    <template v-else-if="name === 'calendar'">
      <rect x="3" y="5" width="18" height="16" rx="3" /><path d="M8 3v4M16 3v4M3 10h18" />
    </template>
    <path v-else-if="name === 'close'" d="M6 6l12 12M18 6 6 18" />
    <template v-else-if="name === 'trash'">
      <path d="M4 7h16M9 7V4h6v3M7 7l1 13h8l1-13M10 11v5M14 11v5" />
    </template>
  </svg>
</template>
