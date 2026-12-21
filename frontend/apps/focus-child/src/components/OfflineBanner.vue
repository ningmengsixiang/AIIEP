<script lang="ts" setup>
defineOptions({ name: 'OfflineBanner' });

defineProps<{
  online: boolean;
  pendingCount: number;
}>();
</script>

<template>
  <div v-if="!online || pendingCount > 0" class="offline-banner" role="status">
    <span class="offline-banner__icon" aria-hidden="true">☁</span>
    <span class="offline-banner__text">
      {{
        online
          ? `有 ${pendingCount} 项记录还在本机，联网后会自动同步`
          : '现在没有网络，任务会先记在本机，联网后再继续'
      }}
    </span>
    <RouterLink
      v-if="pendingCount > 0"
      class="offline-banner__link"
      to="/offline"
    >
      看看待同步
    </RouterLink>
  </div>
</template>

<style scoped>
.offline-banner {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-3);
  align-items: center;
  padding: var(--space-3) var(--space-5);
  margin-bottom: var(--space-5);
  font-size: 16px;
  font-weight: 600;
  color: var(--state-warn);
  background: var(--state-warn-bg);
  border-radius: var(--radius-lg);
  box-shadow: var(--shadow-1);
}

.offline-banner__icon {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  font-size: 20px;
  color: var(--aiep-purple-700);
  background: var(--cloud);
  border-radius: 50%;
}

.offline-banner__text {
  flex: 1;
  min-width: 220px;
}

.offline-banner__link {
  display: inline-flex;
  align-items: center;
  min-height: var(--tap-child);
  padding: 0 var(--space-4);
  font-weight: 700;
  color: var(--aiep-purple-700);
  text-decoration: none;
  background: var(--cloud);
  border-radius: var(--radius-pill);
}
</style>
