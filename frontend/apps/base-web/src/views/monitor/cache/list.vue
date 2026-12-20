<script lang="ts" setup>
import type { CacheNameItem } from '#/api/system-admin';

import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

import { BasePage } from '@base/ui-kit';
import { Button, Input, message, Modal, Table } from 'ant-design-vue';

import {
  clearCacheAllApi,
  clearCacheKeyApi,
  clearCacheNameApi,
  getCacheKeysApi,
  getCacheNamesApi,
  getCacheValueApi,
} from '#/api/system-admin';

defineOptions({ name: 'MonitorCacheList' });

const router = useRouter();
const names = ref<CacheNameItem[]>([]);
const currentName = ref('');
const keys = ref<string[]>([]);
const loading = ref(false);
const keyword = ref('');

async function loadNames() {
  names.value = await getCacheNamesApi();
  if (!currentName.value && names.value.length > 0) {
    const first = names.value[0];
    if (first) currentName.value = first.cacheName;
  }
  await loadKeys();
}

async function loadKeys() {
  if (!currentName.value) {
    keys.value = [];
    return;
  }
  loading.value = true;
  try {
    keys.value = await getCacheKeysApi(currentName.value);
  } finally {
    loading.value = false;
  }
}

onMounted(loadNames);

function selectName(name: string) {
  if (currentName.value === name) {
    return;
  }
  currentName.value = name;
  loadKeys();
}

const keyColumns = [
  { key: 'key', title: '缓存键名', dataIndex: 'key' },
  { key: 'action', title: '操作', width: 130 },
];

const valueOpen = ref(false);
const valueText = ref('');
const valueTitle = ref('');

const filteredNames = () => {
  const text = keyword.value.trim();
  if (!text) {
    return names.value;
  }
  return names.value.filter(
    (item) => item.remark?.includes(text) || item.cacheName.includes(text),
  );
};

async function viewValue(key: string) {
  const data = await getCacheValueApi(currentName.value, key);
  const raw = data?.cacheValue ?? '';
  try {
    valueText.value = JSON.stringify(JSON.parse(raw), null, 2);
  } catch {
    valueText.value = raw;
  }
  valueTitle.value = key;
  valueOpen.value = true;
}

function removeKey(key: string) {
  Modal.confirm({
    content: `确认删除缓存键「${key}」?`,
    okText: '删除',
    okType: 'danger',
    onOk: async () => {
      await clearCacheKeyApi(key);
      message.success('已删除');
      await loadKeys();
    },
    title: '删除缓存键',
  });
}

function clearCurrent() {
  Modal.confirm({
    content: `确认清空「${currentName.value}」下的全部缓存?`,
    okText: '清空',
    okType: 'danger',
    onOk: async () => {
      await clearCacheNameApi(currentName.value);
      message.success('已清空');
      await loadKeys();
    },
    title: '清空当前缓存',
  });
}

function clearAll() {
  Modal.confirm({
    content:
      '将清除全部 Redis 缓存,包含登录会话与验证码,所有用户需要重新登录。确认继续?',
    okText: '清空全部',
    okType: 'danger',
    onOk: async () => {
      await clearCacheAllApi();
      message.success('已清空全部缓存');
      await loadNames();
    },
    title: '清空全部缓存',
  });
}
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button :loading="loading" @click="loadNames">刷新</Button>
      <Button @click="router.push('/monitor/cache')">缓存监控</Button>
      <Button danger @click="clearAll">清空全部</Button>
    </div>

    <div class="flex gap-4">
      <div class="base-cache-names">
        <div class="base-cache-names__title">缓存列表</div>
        <Input
          v-model:value="keyword"
          allow-clear
          placeholder="搜索缓存名称"
          size="small"
        />
        <div class="mt-2 flex flex-col gap-1">
          <button
            v-for="item in filteredNames()"
            :key="item.cacheName"
            class="base-cache-name"
            :class="[
              currentName === item.cacheName ? 'base-cache-name--active' : '',
            ]"
            type="button"
            @click="selectName(item.cacheName)"
          >
            <span class="font-medium">{{ item.remark || item.cacheName }}</span>
            <span class="text-xs text-gray-400">{{ item.cacheName }}</span>
          </button>
        </div>
      </div>

      <div class="base-cache-detail">
        <div class="mb-3 flex items-center justify-between">
          <div class="text-sm text-gray-500">
            当前缓存:{{ currentName || '—' }},共 {{ keys.length }} 个键
          </div>
          <Button danger size="small" @click="clearCurrent">
            清空当前缓存
          </Button>
        </div>
        <Table
          :columns="keyColumns"
          :data-source="keys.map((key) => ({ key }))"
          :loading="loading"
          :pagination="false"
          :row-key="(row: { key: string }) => row.key"
          :scroll="{ y: 'calc(100vh - 380px)' }"
          size="small"
        >
          <template #bodyCell="{ column, record }">
            <template v-if="column.key === 'key'">
              <span class="break-all">{{ record.key }}</span>
            </template>
            <template v-else-if="column.key === 'action'">
              <Button size="small" type="link" @click="viewValue(record.key)">
                查看
              </Button>
              <Button
                danger
                size="small"
                type="link"
                @click="removeKey(record.key)"
              >
                删除
              </Button>
            </template>
          </template>
        </Table>
      </div>
    </div>

    <Modal
      v-model:open="valueOpen"
      :footer="null"
      :title="`缓存内容 · ${valueTitle}`"
      wrap-class-name="base-modal-lg"
    >
      <pre class="base-cache-value">{{ valueText || '(空)' }}</pre>
    </Modal>
  </BasePage>
</template>

<style scoped>
.base-cache-names {
  flex: none;
  width: 240px;
  padding: 12px;
  background-color: var(--ant-color-bg-container, #fff);
  border-radius: 8px;
}

.base-cache-names__title {
  margin-bottom: 8px;
  font-size: 14px;
  font-weight: 600;
}

.base-cache-name {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 8px 10px;
  font-size: 13px;
  text-align: left;
  cursor: pointer;
  background: transparent;
  border: none;
  border-radius: 6px;
}

.base-cache-name:hover {
  background-color: rgb(22 119 255 / 6%);
}

.base-cache-name--active {
  color: #1677ff;
  background-color: rgb(22 119 255 / 10%);
}

.base-cache-detail {
  flex: 1;
  min-width: 0;
  padding: 12px;
  background-color: var(--ant-color-bg-container, #fff);
  border-radius: 8px;
}

.base-cache-value {
  max-height: 60vh;
  padding: 12px;
  overflow: auto;
  font-size: 12px;
  line-height: 1.6;
  word-break: break-all;
  white-space: pre-wrap;
  background-color: rgb(0 0 0 / 4%);
  border-radius: 6px;
}
</style>
