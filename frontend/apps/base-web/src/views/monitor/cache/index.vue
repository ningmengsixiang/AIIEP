<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

import { BasePage } from '@base/ui-kit';
import { Button, Descriptions, DescriptionsItem, Table } from 'ant-design-vue';

import { getCacheInfoApi } from '#/api/system-admin';

defineOptions({ name: 'MonitorCache' });

const router = useRouter();
const loading = ref(false);
const info = ref<Record<string, string>>({});
const dbSize = ref(0);
const commandStats = ref<{ name: string; value: string }[]>([]);

async function loadCache() {
  loading.value = true;
  try {
    const data = await getCacheInfoApi();
    info.value = (data.info as Record<string, string>) ?? {};
    dbSize.value = Number(data.dbSize ?? 0);
    commandStats.value =
      (data.commandStats as { name: string; value: string }[]) ?? [];
  } finally {
    loading.value = false;
  }
}

onMounted(loadCache);

const commandColumns = [
  { key: 'name', title: 'Redis 命令', dataIndex: 'name' },
  { key: 'value', title: '调用次数', dataIndex: 'value', width: 160 },
];

const totalCalls = computed(() =>
  commandStats.value.reduce((sum, item) => sum + Number(item.value || 0), 0),
);
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button :loading="loading" @click="loadCache">刷新</Button>
      <Button @click="router.push('/monitor/cacheList')">缓存列表</Button>
    </div>

    <div class="flex flex-col gap-4">
      <div class="base-panel">
        <div class="base-panel__title">基本信息</div>
        <Descriptions :column="3" bordered size="small">
          <DescriptionsItem label="Redis 版本">
            {{ info.redis_version || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="运行模式">
            {{ info.redis_mode || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="端口">
            {{ info.tcp_port || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="客户端数">
            {{ info.connected_clients || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="运行时间(天)">
            {{ info.uptime_in_days || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="Redis 键值">
            {{ dbSize }}
          </DescriptionsItem>
          <DescriptionsItem label="使用内存">
            {{ info.used_memory_human || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="内存峰值">
            {{ info.used_memory_peak_human || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="内存配置">
            {{ info.maxmemory_human || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="使用 CPU">
            {{ info.used_cpu_user_children || info.used_cpu_sys || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="AOF 是否开启">
            {{ info.aof_enabled === '1' ? '开启' : '关闭' }}
          </DescriptionsItem>
          <DescriptionsItem label="RDB 是否开启">
            {{ info.rdb_last_bgsave_status || '—' }}
          </DescriptionsItem>
        </Descriptions>
      </div>

      <div class="base-panel">
        <div class="base-panel__title">
          命令统计
          <span class="ml-2 text-xs font-normal text-gray-400">
            共 {{ commandStats.length }} 类命令,累计调用 {{ totalCalls }} 次
          </span>
        </div>
        <Table
          :columns="commandColumns"
          :data-source="commandStats"
          :pagination="false"
          :row-key="(row: { name: string }) => row.name"
          size="small"
          :scroll="{ y: 360 }"
        />
      </div>
    </div>
  </BasePage>
</template>

<style scoped>
.base-panel {
  padding: 16px;
  background-color: var(--ant-color-bg-container, #fff);
  border-radius: 8px;
}

.base-panel__title {
  margin-bottom: 12px;
  font-size: 14px;
  font-weight: 600;
}
</style>
