<script lang="ts" setup>
import type { FocusDashboardOrg } from '#/api/focus/dashboard';

import { computed, onMounted, ref } from 'vue';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import { Button, Empty, message, Spin } from 'ant-design-vue';

import { getFocusDashboardOrgApi } from '#/api/focus/dashboard';

defineOptions({ name: 'FocusDashboardOrg' });

const loading = ref(false);
const data = ref<FocusDashboardOrg>({ weeklyTrend: [] });

const kpis = computed(() => [
  {
    key: 'child',
    label: '在册儿童',
    value: data.value.childCount ?? 0,
    suffix: '人',
  },
  {
    key: 'training',
    label: '本周完成训练',
    value: data.value.weekTrainingCount ?? 0,
    suffix: '人次',
  },
  {
    key: 'attendance',
    label: '本周排课出勤率',
    value: pct(data.value.attendanceRate),
    suffix: '%',
  },
  {
    key: 'assess',
    label: '评估完成率',
    value: pct(data.value.assessmentCompletionRate),
    suffix: '%',
  },
  {
    key: 'iep',
    label: 'IEP 覆盖率',
    value: pct(data.value.iepCoverageRate),
    suffix: '%',
  },
  {
    key: 'goal',
    label: '目标达成率',
    value: pct(data.value.goalAchievementRate),
    suffix: '%',
  },
  {
    key: 'report',
    label: '已签发报告',
    value: data.value.reportSignedCount ?? 0,
    suffix: '份',
  },
  {
    key: 'rescue',
    label: '救助活跃对象',
    value: data.value.rescueActiveCount ?? 0,
    suffix: '人',
  },
  {
    key: 'service',
    label: '当月救助服务',
    value: data.value.monthServiceCount ?? 0,
    suffix: '次',
  },
  {
    key: 'settlement',
    label: '待确认结算',
    value: data.value.settlementPendingCount ?? 0,
    suffix: '单',
  },
]);

const maxSessions = computed(() =>
  Math.max(
    1,
    ...(data.value.weeklyTrend ?? []).map((p) => p.sessionCount ?? 0),
  ),
);

function barWidth(count?: number) {
  return `${Math.max(4, Math.round(((count ?? 0) / maxSessions.value) * 100))}%`;
}

function pct(value?: number | string) {
  const n = Number(value ?? 0);
  return Number.isFinite(n) ? Math.round(n * 1000) / 10 : 0;
}

async function load() {
  loading.value = true;
  try {
    data.value = await getFocusDashboardOrgApi();
  } catch {
    message.warning('机构看板数据加载失败，请稍后重试');
  } finally {
    loading.value = false;
  }
}

onMounted(load);
</script>

<template>
  <BasePage>
    <template #extra>
      <div class="db-extra">
        <BaseStatusTag
          :text="`统计周：${data.weekStart || '-'} ~ ${data.weekEnd || '-'}`"
          tone="blue"
        />
        <Button :loading="loading" size="small" @click="load">刷新</Button>
      </div>
    </template>

    <Spin :spinning="loading">
      <div class="db-page">
        <div class="db-hero">
          <div>
            <div class="db-hero__title">
              {{ data.orgName || '机构运营看板' }}
            </div>
            <div class="db-hero__sub">
              儿童档案、评估、IEP、训练、报告与救助结算一屏总览（F11.1）
            </div>
          </div>
          <div class="db-hero__stamp">
            生成时间：
            {{
              data.generatedAt
                ? String(data.generatedAt).replace('T', ' ').slice(0, 19)
                : '-'
            }}
          </div>
        </div>

        <div class="db-grid">
          <div v-for="item in kpis" :key="item.key" class="db-card">
            <div class="db-card__label">{{ item.label }}</div>
            <div class="db-card__value">
              {{ item.value
              }}<span class="db-card__unit">{{ item.suffix }}</span>
            </div>
          </div>
        </div>

        <div class="db-section">
          <div class="db-section__title">近 8 周训练趋势</div>
          <Empty
            v-if="(data.weeklyTrend ?? []).length === 0"
            description="暂无周度训练数据"
          />
          <div v-else class="db-table-wrap">
            <table class="db-table">
              <thead>
                <tr>
                  <th>周起始</th>
                  <th>周结束</th>
                  <th>完成训练场次</th>
                  <th>趋势</th>
                  <th>排课出勤率</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="p in data.weeklyTrend" :key="p.weekStart">
                  <td>{{ p.weekStart || '-' }}</td>
                  <td>{{ p.weekEnd || '-' }}</td>
                  <td>{{ p.sessionCount ?? 0 }}</td>
                  <td>
                    <div class="db-bar">
                      <div
                        class="db-bar__inner"
                        :style="{ width: barWidth(p.sessionCount) }"
                      >
                        {{ '' }}
                      </div>
                    </div>
                  </td>
                  <td>{{ pct(p.attendanceRate) }}%</td>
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
.db-extra {
  display: flex;
  gap: 8px;
  align-items: center;
}

.db-page {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.db-hero {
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

.db-hero__title {
  font-size: 18px;
  font-weight: 600;
}

.db-hero__sub {
  margin-top: 4px;
  font-size: 13px;
  color: #667085;
}

.db-hero__stamp {
  font-size: 12px;
  color: #8c8c8c;
}

.db-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 12px;
}

.db-card {
  padding: 14px 16px;
  background: #fff;
  border: 1px solid #eceff5;
  border-radius: 10px;
}

.db-card__label {
  font-size: 13px;
  color: #667085;
}

.db-card__value {
  margin-top: 6px;
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
  color: #1d2939;
}

.db-card__unit {
  margin-left: 4px;
  font-size: 13px;
  font-weight: 400;
  color: #98a2b3;
}

.db-section {
  padding: 16px;
  background: #fff;
  border: 1px solid #eceff5;
  border-radius: 10px;
}

.db-section__title {
  margin-bottom: 12px;
  font-size: 15px;
  font-weight: 600;
}

.db-table-wrap {
  overflow-x: auto;
}

.db-table {
  width: 100%;
  font-size: 13px;
  border-collapse: collapse;
}

.db-table th,
.db-table td {
  padding: 10px 12px;
  text-align: left;
  border-bottom: 1px solid #f0f0f0;
}

.db-table th {
  font-weight: 500;
  color: #667085;
  background: #fafafa;
}

.db-bar {
  width: 160px;
  height: 10px;
  overflow: hidden;
  background: #f0f2f5;
  border-radius: 6px;
}

.db-bar__inner {
  height: 100%;
  background: #1677ff;
  border-radius: 6px;
}
</style>
