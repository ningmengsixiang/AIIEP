<script lang="ts" setup>
import type { FocusDashboardWorkload } from '#/api/focus/dashboard';

import { computed, onMounted, ref } from 'vue';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import { Button, DatePicker, Empty, message, Spin } from 'ant-design-vue';

import { getFocusDashboardWorkloadApi } from '#/api/focus/dashboard';

defineOptions({ name: 'FocusDashboardWorkload' });

function monthStart() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-01`;
}
function today() {
  const d = new Date();
  return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`;
}

const loading = ref(false);
const range = ref<[string, string]>([monthStart(), today()]);
const data = ref<FocusDashboardWorkload>({ teachers: [] });

const summary = computed(() => [
  { label: '统计教师', value: data.value.teacherCount ?? 0, unit: '人' },
  {
    label: '完成训练场次',
    value: data.value.totalSessionCount ?? 0,
    unit: '场',
  },
  { label: '训练总时长', value: data.value.totalMinutes ?? 0, unit: '分钟' },
  {
    label: '人均场次',
    value: Number(data.value.avgSessionsPerTeacher ?? 0),
    unit: '场',
  },
  {
    label: '人均时长',
    value: Number(data.value.avgMinutesPerTeacher ?? 0),
    unit: '分钟',
  },
]);

function pct(value?: number | string) {
  const n = Number(value ?? 0);
  return Number.isFinite(n) ? `${Math.round(n * 100) / 100}%` : '0%';
}

async function load() {
  loading.value = true;
  try {
    data.value = await getFocusDashboardWorkloadApi({
      from: range.value?.[0],
      to: range.value?.[1],
    });
  } catch {
    message.warning('工作量数据加载失败，请稍后重试');
  } finally {
    loading.value = false;
  }
}

onMounted(load);
</script>

<template>
  <BasePage>
    <template #extra>
      <div class="wl-extra">
        <DatePicker.RangePicker
          v-model:value="range"
          :allow-clear="false"
          format="YYYY-MM-DD"
          size="small"
          value-format="YYYY-MM-DD"
        />
        <Button :loading="loading" size="small" type="primary" @click="load">
          查询
        </Button>
      </div>
    </template>

    <Spin :spinning="loading">
      <div class="wl-page">
        <div class="wl-hero">
          <div>
            <div class="wl-hero__title">教师工作量看板</div>
            <div class="wl-hero__sub">
              统计周期：{{ data.from || range?.[0] || '-' }} ~
              {{ data.to || range?.[1] || '-' }}（F11.2）
            </div>
          </div>
          <BaseStatusTag
            text="非管理员仅可查看本人数据；管理员可查看相关教职工"
            tone="blue"
          />
        </div>

        <div class="wl-grid">
          <div v-for="item in summary" :key="item.label" class="wl-card">
            <div class="wl-card__label">{{ item.label }}</div>
            <div class="wl-card__value">
              {{ item.value }}<span class="wl-card__unit">{{ item.unit }}</span>
            </div>
          </div>
        </div>

        <div class="wl-section">
          <div class="wl-section__title">工作量明细</div>
          <Empty
            v-if="(data.teachers ?? []).length === 0"
            description="所选周期暂无工作量数据"
          />
          <div v-else class="wl-table-wrap">
            <table class="wl-table">
              <thead>
                <tr>
                  <th>教师</th>
                  <th>角色</th>
                  <th>个案数</th>
                  <th>已完成评估</th>
                  <th>完成训练场次</th>
                  <th>训练时长（分钟）</th>
                  <th>报告数</th>
                  <th>排课出勤率</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="t in data.teachers" :key="t.userId">
                  <td>
                    <div class="wl-strong">
                      {{ t.nickName || t.userName || '-' }}
                    </div>
                    <div class="wl-sub">{{ t.userName || '-' }}</div>
                  </td>
                  <td>{{ t.roleNames || '-' }}</td>
                  <td>{{ t.childCount ?? 0 }}</td>
                  <td>{{ t.assessmentCount ?? 0 }}</td>
                  <td>{{ t.sessionCount ?? 0 }}</td>
                  <td>{{ t.totalMinutes ?? 0 }}</td>
                  <td>{{ t.reportCount ?? 0 }}</td>
                  <td>{{ pct(t.attendanceRate) }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </div>
      </div>
    </Spin>
  </BasePage>
</template>

<style scoped>
.wl-extra {
  display: flex;
  gap: 8px;
  align-items: center;
}

.wl-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.wl-hero {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: #f0f5ff;
  border: 1px solid #d6e4ff;
  border-radius: 12px;
}

.wl-hero__title {
  font-size: 18px;
  font-weight: 600;
}

.wl-hero__sub {
  margin-top: 4px;
  font-size: 13px;
  color: #667085;
}

.wl-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(170px, 1fr));
  gap: 12px;
}

.wl-card {
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #eceff5;
  border-radius: 10px;
}

.wl-card__label {
  font-size: 13px;
  color: #667085;
}

.wl-card__value {
  margin-top: 6px;
  font-size: 24px;
  font-weight: 700;
  color: #1d2939;
}

.wl-card__unit {
  margin-left: 4px;
  font-size: 12px;
  font-weight: 400;
  color: #98a2b3;
}

.wl-section {
  padding: 16px;
  background: #fff;
  border: 1px solid #eceff5;
  border-radius: 10px;
}

.wl-section__title {
  margin-bottom: 12px;
  font-size: 15px;
  font-weight: 600;
}

.wl-table-wrap {
  overflow-x: auto;
}

.wl-table {
  width: 100%;
  font-size: 13px;
  border-collapse: collapse;
}

.wl-table th,
.wl-table td {
  padding: 10px 12px;
  text-align: left;
  border-bottom: 1px solid #f0f0f0;
}

.wl-table th {
  font-weight: 500;
  color: #667085;
  background: #fafafa;
}

.wl-strong {
  font-weight: 500;
}

.wl-sub {
  font-size: 12px;
  color: #8c8c8c;
}
</style>
