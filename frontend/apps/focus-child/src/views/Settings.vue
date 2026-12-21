<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

import BigButton from '#/components/BigButton.vue';
import { useAuthStore } from '#/stores/auth';
import { useOfflineStore } from '#/stores/offline';
import { getDeviceId } from '#/utils/deviceId';
import {
  getSpeechVolume,
  isMotionEnabled,
  isSpeechEnabled,
  setMotionEnabled,
  setSpeechEnabled,
  setSpeechVolume,
} from '#/utils/preferences';
import { speak, stopSpeaking } from '#/utils/speech';

defineOptions({ name: 'SettingsView' });

const router = useRouter();
const auth = useAuthStore();
const offline = useOfflineStore();

const speechEnabled = ref(isSpeechEnabled());
const motionEnabled = ref(isMotionEnabled());
const volume = ref(getSpeechVolume());
const deviceId = ref('');

function toggleSpeech(): void {
  speechEnabled.value = !speechEnabled.value;
  setSpeechEnabled(speechEnabled.value);
  if (speechEnabled.value) {
    speak('朗读已经打开，老师会读给你听');
  } else {
    stopSpeaking();
  }
}

function toggleMotion(): void {
  motionEnabled.value = !motionEnabled.value;
  setMotionEnabled(motionEnabled.value);
}

function onVolumeChange(): void {
  setSpeechVolume(volume.value);
  if (speechEnabled.value) {
    speak('听听这个声音大小可以吗');
  }
}

async function handleLogout(): Promise<void> {
  stopSpeaking();
  await auth.logout();
  offline.reset();
  await router.replace({ name: 'login' });
}

onMounted(() => {
  deviceId.value = getDeviceId();
  offline.loadQueue();
});
</script>

<template>
  <main class="settings-page child-page">
    <header class="settings-head">
      <RouterLink class="child-icon-button" to="/"> ← 回到任务 </RouterLink>
      <h1 class="settings-title">设置</h1>
      <span class="settings-head__spacer"></span>
    </header>

    <section class="settings-panel glass-panel">
      <div class="settings-profile">
        <div class="settings-profile__mark" aria-hidden="true">☁</div>
        <div>
          <p class="settings-profile__eyebrow">
            {{ auth.tenantName || '云端同行 · 儿童端' }}
          </p>
          <p class="settings-profile__name">
            {{ auth.operator?.name || '老师' }}
          </p>
        </div>
      </div>

      <div class="settings-row">
        <div class="settings-row__info">
          <p class="settings-row__title">指导语朗读</p>
          <p class="settings-row__desc">
            打开后，每道任务会自动读一遍；也可以随时点“再听一遍”。
          </p>
        </div>
        <button
          :aria-checked="speechEnabled"
          class="settings-switch"
          :class="[{ 'settings-switch--on': speechEnabled }]"
          role="switch"
          type="button"
          @click="toggleSpeech"
        >
          <span class="settings-switch__thumb"></span>
        </button>
      </div>

      <div class="settings-row">
        <div class="settings-row__info">
          <p class="settings-row__title">朗读音量</p>
          <p class="settings-row__desc">调到老师和孩子都觉得舒服的大小。</p>
        </div>
        <input
          v-model.number="volume"
          :disabled="!speechEnabled"
          aria-label="朗读音量"
          class="settings-range"
          max="1"
          min="0"
          step="0.1"
          type="range"
          @change="onVolumeChange"
        />
      </div>

      <div class="settings-row">
        <div class="settings-row__info">
          <p class="settings-row__title">云朵动效</p>
          <p class="settings-row__desc">
            关闭后云朵会安静下来，适合容易分心的小朋友。
          </p>
        </div>
        <button
          :aria-checked="motionEnabled"
          class="settings-switch"
          :class="[{ 'settings-switch--on': motionEnabled }]"
          role="switch"
          type="button"
          @click="toggleMotion"
        >
          <span class="settings-switch__thumb"></span>
        </button>
      </div>

      <div class="settings-device">
        <span class="settings-device__label">本机设备编号</span>
        <span class="settings-device__value">{{ deviceId }}</span>
      </div>

      <div class="settings-actions">
        <BigButton tone="ghost" @click="handleLogout">退出登录</BigButton>
      </div>
    </section>

    <p class="settings-foot">空闲 10 分钟会自动退出登录，保护小朋友的信息。</p>
  </main>
</template>

<style scoped>
.settings-page {
  width: min(760px, 100%);
}

.settings-head {
  display: flex;
  gap: var(--space-3);
  align-items: center;
  justify-content: space-between;
  margin-bottom: var(--space-5);
}

.settings-title {
  margin: 0;
  font-size: 30px;
  color: var(--ink-700);
}

.settings-head__spacer {
  width: var(--tap-child-lg);
}

.settings-panel {
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
  padding: var(--space-8);
}

.settings-profile {
  display: flex;
  gap: var(--space-4);
  align-items: center;
  padding-bottom: var(--space-5);
  border-bottom: 1px solid var(--line-cool);
}

.settings-profile__mark {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 64px;
  height: 64px;
  font-size: 32px;
  color: var(--aiep-purple-700);
  background: var(--aiep-purple-100);
  border-radius: var(--radius-lg);
}

.settings-profile__eyebrow {
  margin: 0 0 var(--space-1);
  font-size: 15px;
  font-weight: 600;
  color: var(--ink-500);
}

.settings-profile__name {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: var(--ink-700);
}

.settings-row {
  display: flex;
  gap: var(--space-5);
  align-items: center;
  justify-content: space-between;
  padding-bottom: var(--space-5);
  border-bottom: 1px solid var(--line-cool);
}

.settings-row__info {
  flex: 1;
  min-width: 0;
}

.settings-row__title {
  margin: 0 0 var(--space-1);
  font-size: 19px;
  font-weight: 700;
  color: var(--ink-700);
}

.settings-row__desc {
  margin: 0;
  font-size: 15px;
  line-height: 1.55;
  color: var(--ink-500);
}

.settings-switch {
  position: relative;
  flex: 0 0 auto;
  width: 76px;
  height: 44px;
  padding: 0;
  background: var(--line-cool);
  border: 0;
  border-radius: var(--radius-pill);
  transition: background var(--dur-fast) var(--ease-soft);
}

.settings-switch--on {
  background: var(--aiep-purple-500);
}

.settings-switch__thumb {
  position: absolute;
  top: 4px;
  left: 4px;
  display: block;
  width: 36px;
  height: 36px;
  background: var(--bg-white);
  border-radius: 50%;
  box-shadow: var(--shadow-1);
  transition: transform var(--dur-fast) var(--ease-bounce);
}

.settings-switch--on .settings-switch__thumb {
  transform: translateX(32px);
}

.settings-range {
  flex: 0 0 auto;
  width: 180px;
  height: var(--tap-child);
  accent-color: var(--aiep-purple-500);
}

.settings-device {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  justify-content: space-between;
  font-size: 15px;
  color: var(--ink-500);
}

.settings-device__label {
  font-weight: 600;
}

.settings-device__value {
  padding: var(--space-1) var(--space-3);
  font-family: var(--font-child);
  background: var(--sky-mist);
  border-radius: var(--radius-sm);
}

.settings-actions {
  display: flex;
  justify-content: flex-end;
}

.settings-foot {
  margin: var(--space-5) 0 0;
  font-size: 14px;
  color: var(--ink-500);
  text-align: center;
}

@media (max-width: 640px) {
  .settings-panel {
    padding: var(--space-5);
  }

  .settings-row {
    align-items: flex-start;
  }

  .settings-range {
    width: 120px;
  }
}
</style>
