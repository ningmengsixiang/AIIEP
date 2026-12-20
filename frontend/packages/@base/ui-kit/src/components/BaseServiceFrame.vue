<script setup lang="ts">
/**
 * BaseServiceFrame —— 外部服务内嵌页(Admin 监控 / SnailJob 控制台等)
 *
 * 先探测服务可达性:在线则全幅内嵌 iframe;未启动时展示降级卡片
 * (服务地址 + 重试 + 新窗口打开),不留白屏。
 */
import { onMounted, ref } from 'vue';

import { Button, Spin, Tag } from 'ant-design-vue';

defineOptions({ name: 'BaseServiceFrame' });

const props = defineProps<{
  /** 服务说明(降级卡片正文) */
  description?: string;
  /** 登录提示等辅助信息 */
  hint?: string;
  /** 服务名称 */
  serviceName: string;
  /** 服务完整地址 */
  url: string;
}>();

const state = ref<'checking' | 'offline' | 'online'>('checking');
const frameKey = ref(0);

async function probe() {
  state.value = 'checking';
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 6000);
  try {
    await fetch(props.url, {
      cache: 'no-store',
      mode: 'no-cors',
      signal: controller.signal,
    });
    state.value = 'online';
    frameKey.value++;
  } catch {
    state.value = 'offline';
  } finally {
    clearTimeout(timer);
  }
}

function openExternal() {
  window.open(props.url, '_blank', 'noopener');
}

onMounted(probe);
</script>

<template>
  <div class="h-full base-service-frame">
    <div class="base-service-frame__bar">
      <Tag
        :color="
          state === 'online'
            ? 'success'
            : state === 'offline'
              ? 'error'
              : 'processing'
        "
      >
        {{
          state === 'online'
            ? '服务在线'
            : state === 'offline'
              ? '服务未启动'
              : '检测中'
        }}
      </Tag>
      <span class="base-service-frame__url">{{ url }}</span>
      <div class="base-service-frame__actions">
        <Button size="small" @click="probe">重新检测</Button>
        <Button size="small" @click="openExternal">新窗口打开</Button>
      </div>
    </div>

    <div class="base-service-frame__body">
      <Spin v-if="state === 'checking'" class="base-service-frame__spin" />
      <iframe
        v-else-if="state === 'online'"
        :key="frameKey"
        class="base-service-frame__iframe"
        :src="url"
        :title="serviceName"
      ></iframe>
      <div v-else class="base-service-frame__offline">
        <div class="base-service-frame__offline-icon">
          <svg fill="none" height="40" viewBox="0 0 24 24" width="40">
            <path
              d="M12 2L3 7v6c0 5 3.8 8.4 9 9 5.2-.6 9-4 9-9V7l-9-5z"
              stroke="currentColor"
              stroke-linejoin="round"
              stroke-width="1.5"
            />
            <path
              d="M9.5 9.5l5 5m0-5l-5 5"
              stroke="currentColor"
              stroke-linecap="round"
              stroke-width="1.5"
            />
          </svg>
        </div>
        <div class="base-service-frame__offline-title">
          {{ serviceName }}暂未启动
        </div>
        <p class="base-service-frame__offline-desc">
          {{ description || '该页面内嵌独立部署的服务控制台,当前无法连接。' }}
        </p>
        <p class="base-service-frame__offline-addr">{{ url }}</p>
        <p v-if="hint" class="base-service-frame__offline-hint">{{ hint }}</p>
        <div class="base-service-frame__offline-actions">
          <Button type="primary" @click="probe">重新检测</Button>
          <Button @click="openExternal">新窗口打开</Button>
        </div>
      </div>
    </div>
  </div>
</template>
