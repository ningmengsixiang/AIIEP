<script setup lang="ts">
defineProps<{ name: 'students' | 'quick' | 'strategies' | 'queue' | 'itinerant' }>();
</script>

<template>
  <svg
    class="tab-svg"
    viewBox="0 0 24 24"
    width="22"
    height="22"
    fill="none"
    stroke="currentColor"
    stroke-width="1.8"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
  >
    <template v-if="name === 'students'">
      <circle cx="9" cy="8" r="3.2" />
      <path d="M3.5 19c.4-3 2.6-4.8 5.5-4.8s5.1 1.8 5.5 4.8" />
      <path d="M16 7.2a2.6 2.6 0 0 1 0 5.1" />
      <path d="M17.2 14.6c1.8.6 3 2.1 3.3 4.4" />
    </template>
    <template v-else-if="name === 'quick'">
      <rect x="5" y="4" width="14" height="17" rx="3" />
      <path d="M9 4.5V3.8c0-.7.5-1.3 1.2-1.3h3.6c.7 0 1.2.6 1.2 1.3v.7" />
      <path d="M8.5 11h4.2M8.5 15h6.8" />
      <path d="M14.2 10.6l1.2 1.2 2-2" />
    </template>
    <template v-else-if="name === 'strategies'">
      <rect x="3.8" y="7" width="13" height="13" rx="3" />
      <path d="M8 7V5.8A2.3 2.3 0 0 1 10.3 3.5h7A2.3 2.3 0 0 1 19.6 5.8v7A2.3 2.3 0 0 1 17.3 15H16" />
      <path d="M10.3 12.1l1.4 1.4 2.9-2.9" />
    </template>
    <template v-else-if="name === 'queue'">
      <path d="M4.5 6.5A2.5 2.5 0 0 1 7 4h10a2.5 2.5 0 0 1 2.5 2.5v7A2.5 2.5 0 0 1 17 16H9.4l-3.7 2.6a.8.8 0 0 1-1.2-.7V6.5Z" />
      <path d="M8.2 8.6h7.6M8.2 11.8h4.8" />
    </template>
    <template v-else>
      <path d="M12 21s6.4-5.4 6.4-10.2A6.4 6.4 0 0 0 5.6 10.8C5.6 15.6 12 21 12 21Z" />
      <circle cx="12" cy="10.7" r="2.3" />
    </template>
  </svg>
</template>

<style scoped>
.tab-svg { display: block; }
</style>