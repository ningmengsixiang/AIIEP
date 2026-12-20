<script lang="ts" setup>
import type { FlowTimelineRow } from '#/api/flowable';

import { Empty, Timeline, TimelineItem } from 'ant-design-vue';
import dayjs from 'dayjs';

import { useFlowUserNames } from '../userNames';

defineProps<{ rows: FlowTimelineRow[] }>();

const { nameOf: userNameOf } = useFlowUserNames();

const typeLabels: Record<string, string> = {
  addsign: '加签',
  agree: '同意',
  assign: '指派',
  attach: '附件',
  budget: '预算校验',
  cc: '抄送',
  delegate: '委派',
  reject: '驳回',
  remind: '超时提醒',
  removeSign: '减签',
  transfer: '转办',
  urge: '催办',
  withdraw: '撤回',
};

function typeLabel(type?: string) {
  return type ? (typeLabels[type] ?? type) : '意见';
}

function dotColor(row: FlowTimelineRow) {
  if (row.status === 'running') return 'blue';
  if (row.status === 'comment') return 'gray';
  return 'green';
}

/** 节点耗时:已结束按起止时间,进行中按当前时间 */
function durationText(row: FlowTimelineRow) {
  if (!row.startTime) return '';
  const start = dayjs(row.startTime);
  if (!start.isValid()) return '';
  const end = row.endTime ? dayjs(row.endTime) : dayjs();
  if (!end.isValid()) return '';
  const minutes = Math.max(0, end.diff(start, 'minute'));
  if (minutes < 1) return '耗时不足 1 分钟';
  if (minutes < 60) return `耗时 ${minutes} 分钟`;
  const hours = Math.floor(minutes / 60);
  if (hours < 24) {
    const rest = minutes % 60;
    return `耗时 ${hours} 小时${rest > 0 ? ` ${rest} 分钟` : ''}`;
  }
  const days = Math.floor(hours / 24);
  const restHours = hours % 24;
  return `耗时 ${days} 天${restHours > 0 ? ` ${restHours} 小时` : ''}`;
}
</script>

<template>
  <Timeline v-if="rows.length > 0" class="pt-4">
    <TimelineItem
      v-for="(row, index) in rows"
      :key="`${row.taskId ?? row.startTime}-${index}`"
      :color="dotColor(row)"
    >
      <div class="flex flex-wrap items-center gap-x-2 gap-y-1">
        <span class="font-medium">{{ row.nodeName }}</span>
        <span
          v-if="row.status === 'running'"
          class="text-xs text-[var(--base-primary)]"
        >
          进行中
        </span>
        <span class="text-xs text-[var(--base-neutral-500)]">
          {{ userNameOf(row.assignee) || '—' }}
          <template v-if="row.startTime"> · {{ row.startTime }}</template>
          <template v-if="durationText(row)">
            · {{ durationText(row) }}
          </template>
        </span>
      </div>
      <div
        v-for="(msg, msgIndex) in row.messages ?? []"
        :key="msgIndex"
        class="mt-1 text-sm"
      >
        <span class="mr-1 text-[var(--base-neutral-500)]">
          [{{ typeLabel(msg.type) }}]
        </span>
        <span>{{ msg.message }}</span>
        <span class="ml-1 text-xs text-[var(--base-neutral-400)]">{{
          msg.time
        }}</span>
      </div>
    </TimelineItem>
  </Timeline>
  <Empty v-else description="暂无审批记录" />
</template>
