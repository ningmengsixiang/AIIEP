<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { FocusReferralLoopDetail } from '#/api/focus/referralLoop';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Card,
  Descriptions,
  DescriptionsItem,
  message,
  Modal,
  Select,
  Space,
  Spin,
  Textarea,
  Timeline,
  TimelineItem,
} from 'ant-design-vue';

import {
  actionFocusReferralLoopApi,
  getFocusReferralLoopDetailApi,
} from '#/api/focus/referralLoop';

defineOptions({ name: 'FocusReferralLoopDetail' });

const STATUS_LABELS: Record<string, string> = {
  '0': '草稿',
  '1': '待家长确认',
  '2': '待接收',
  '3': '已接案',
  '4': '服务中',
  '5': '已完成',
  '6': '已关闭',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '0': 'blue',
  '1': 'amber',
  '2': 'blue',
  '3': 'teal',
  '4': 'purple',
  '5': 'green',
  '6': 'red',
};
const SOURCE_LABELS: Record<string, string> = {
  '1': '筛查转介',
  '2': '机构转介',
  '3': '手动转介',
};
const SCOPE_LABELS: Record<string, string> = {
  '1': '仅报告摘要',
  '2': '报告全文',
  '3': '评估',
  '4': '计划',
};
const CLOSE_LABELS: Record<string, string> = {
  '1': '家长拒绝',
  '2': '接收拒收',
  '3': '超时过期',
  '4': '发起方撤回',
  '5': '其他',
};
const EVENT_LABELS: Record<string, string> = {
  draft: '创建草稿',
  submit: '提交家长确认',
  confirm: '家长确认',
  withdraw: '发起方撤回',
  resend: '重发新单',
  accept: '接案',
  reject: '拒收',
  start: '开始服务',
  complete: '完成服务',
  close: '关闭',
  expire: '超时关闭',
};

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}

const loading = ref(true);
const detail = ref<FocusReferralLoopDetail>();
const id = computed(() => String(route.params.id ?? ''));

const canSubmit = computed(
  () =>
    detail.value?.status === '0' &&
    detail.value?.direction === 'out' &&
    hasPerm('focus:referralLoop:submit'),
);
const canConfirmParent = computed(
  () =>
    detail.value?.status === '1' &&
    detail.value?.direction === 'out' &&
    hasPerm('focus:referralLoop:submit'),
);
const canWithdraw = computed(
  () =>
    detail.value?.status === '1' &&
    detail.value?.direction === 'out' &&
    hasPerm('focus:referralLoop:withdraw'),
);
const canResend = computed(
  () =>
    detail.value?.status === '6' &&
    detail.value?.direction === 'out' &&
    hasPerm('focus:referralLoop:resend'),
);
const canAccept = computed(
  () =>
    detail.value?.status === '2' &&
    detail.value?.direction === 'in' &&
    hasPerm('focus:referralLoop:accept'),
);
const canReject = computed(
  () =>
    detail.value?.status === '2' &&
    detail.value?.direction === 'in' &&
    hasPerm('focus:referralLoop:reject'),
);
const canStart = computed(
  () =>
    detail.value?.status === '3' &&
    detail.value?.direction === 'in' &&
    hasPerm('focus:referralLoop:start'),
);
const canComplete = computed(
  () =>
    detail.value?.status === '4' &&
    detail.value?.direction === 'in' &&
    hasPerm('focus:referralLoop:complete'),
);
const canClose = computed(() => {
  const s = detail.value?.status;
  return s !== undefined && s !== '5' && s !== '6' && hasPerm('focus:referralLoop:complete');
});

async function load() {
  loading.value = true;
  try {
    detail.value = await getFocusReferralLoopDetailApi(id.value);
  } finally {
    loading.value = false;
  }
}
onMounted(load);

/* ===== 动作弹窗 ===== */
const actionOpen = ref(false);
const actionSubmitting = ref(false);
const actionForm = reactive({
  action: '',
  label: '',
  reason: '',
  closeType: '5',
});
const closeOptions = Object.entries(CLOSE_LABELS).map(([value, label]) => ({
  label,
  value,
}));
const reasonRequired = computed(() =>
  ['close', 'reject', 'withdraw'].includes(actionForm.action),
);

function openAction(action: string, label: string) {
  actionForm.action = action;
  actionForm.label = label;
  actionForm.reason = '';
  actionForm.closeType = '5';
  actionOpen.value = true;
}

async function submitAction() {
  const reason = actionForm.reason.trim();
  if (reasonRequired.value && !reason) {
    message.warning('请填写原因');
    return;
  }
  actionSubmitting.value = true;
  try {
    const res = await actionFocusReferralLoopApi(id.value, actionForm.action, {
      reason: reason || undefined,
      closeType: actionForm.action === 'close' ? actionForm.closeType : undefined,
    });
    actionOpen.value = false;
    if (actionForm.action === 'resend' && res.newReferralId) {
      message.success(`已重发新单：${res.newReferralNo ?? res.newReferralId}`);
      await router.push({ path: `/lifecycle/loop-detail/${res.newReferralId}` });
      await load();
      return;
    }
    message.success(`${actionForm.label}成功`);
    await load();
  } finally {
    actionSubmitting.value = false;
  }
}
</script>

<template>
  <BasePage>
    <div class="mb-3 flex items-center justify-between">
      <Space>
        <Button @click="router.push('/lifecycle/loop')">返回列表</Button>
        <span class="text-base font-medium">{{ detail?.referralNo ?? '转介详情' }}</span>
        <BaseStatusTag
          v-if="detail"
          :text="STATUS_LABELS[detail.status ?? ''] ?? detail.status ?? '-'
          "
          :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
        />
        <BaseStatusTag
          v-if="detail?.direction"
          :text="detail.direction === 'out' ? '转出' : '转入'"
          :tone="detail.direction === 'out' ? 'blue' : 'purple'"
        />
      </Space>
      <Space v-if="detail">
        <Button v-if="canSubmit" type="primary" @click="openAction('submit', '提交家长确认')">
          提交家长确认
        </Button>
        <Button v-if="canConfirmParent" type="primary" @click="openAction('confirm-parent', '家长确认转介')">
          家长确认
        </Button>
        <Button v-if="canWithdraw" danger @click="openAction('withdraw', '撤回')">
          撤回
        </Button>
        <Button v-if="canResend" type="primary" @click="openAction('resend', '重发新单')">
          重发新单
        </Button>
        <Button v-if="canAccept" type="primary" @click="openAction('accept', '接案')">
          接案
        </Button>
        <Button v-if="canReject" danger @click="openAction('reject', '拒收')">
          拒收
        </Button>
        <Button v-if="canStart" type="primary" @click="openAction('start', '开始服务')">
          开始服务
        </Button>
        <Button v-if="canComplete" type="primary" @click="openAction('complete', '完成服务')">
          完成服务
        </Button>
        <Button v-if="canClose" @click="openAction('close', '关闭转介')">
          关闭
        </Button>
      </Space>
    </div>

    <Spin :spinning="loading">
      <Alert
        v-if="detail && detail.direction === 'out' && detail.status === '1'"
        class="mb-3"
        message="待家长确认：请由家长在有效期内确认；确认后自动生成共享授权（SG）并进入待接收。"
        show-icon
        type="warning"
      />
      <Alert
        v-if="detail && detail.direction === 'out' && detail.status === '2'"
        class="mb-3"
        message="家长已确认，等待接收机构接案。"
        show-icon
        type="info"
      />
      <Alert
        v-if="detail && detail.direction === 'in' && detail.status === '2'"
        class="mb-3"
        message="待接收：请核对转介用途与共享范围后接案或拒收；7 天内未处理将超时关闭。"
        show-icon
        type="info"
      />

      <Card class="mb-3" size="small" title="转介主信息">
        <Descriptions v-if="detail" :column="3" bordered size="small">
          <DescriptionsItem label="转介编号">{{ detail.referralNo }}</DescriptionsItem>
          <DescriptionsItem label="来源">{{ SOURCE_LABELS[detail.sourceType ?? ''] ?? detail.sourceType }}</DescriptionsItem>
          <DescriptionsItem label="当前状态">
            {{ STATUS_LABELS[detail.status ?? ''] ?? detail.status }}
          </DescriptionsItem>
          <DescriptionsItem label="儿童（脱敏）">{{ detail.childName ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="儿童 ID">{{ detail.childId ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="全域主索引 ID">{{ detail.globalId ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="发起机构">
            {{ detail.fromTenantName || detail.fromTenantId }}
          </DescriptionsItem>
          <DescriptionsItem label="接收机构">
            {{ detail.toTenantName || detail.toTenantId }}
          </DescriptionsItem>
          <DescriptionsItem label="来源筛查记录 ID">{{ detail.sourceScreenId ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="共享范围">
            {{ SCOPE_LABELS[detail.shareScope ?? ''] ?? detail.shareScope }}（{{ detail.shareDays }} 天）
          </DescriptionsItem>
          <DescriptionsItem label="家长确认时间">{{ detail.parentConfirmedAt ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="共享授权 ID">{{ detail.grantId ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="到期时间">{{ detail.expireAt ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="提醒时间">
            {{ detail.remindAt ?? '-' }}
            <span v-if="detail.remindSentAt" class="text-xs text-gray-400">（已提醒 {{ detail.remindSentAt }}）</span>
          </DescriptionsItem>
          <DescriptionsItem label="接案时间">{{ detail.acceptedAt ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="开始服务时间">{{ detail.serviceStartedAt ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="完成时间">{{ detail.finishedAt ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="父转介单 ID">{{ detail.parentReferralId ?? '-' }}</DescriptionsItem>
          <DescriptionsItem label="转介用途" :span="3">{{ detail.purpose }}</DescriptionsItem>
          <DescriptionsItem v-if="detail.closeType" label="关闭类型">
            {{ CLOSE_LABELS[detail.closeType] ?? detail.closeType }}
          </DescriptionsItem>
          <DescriptionsItem v-if="detail.closeReason" label="关闭原因" :span="2">
            {{ detail.closeReason }}
          </DescriptionsItem>
        </Descriptions>
      </Card>

      <Card size="small" title="闭环事件时间线">
        <Timeline v-if="detail?.events?.length">
          <TimelineItem
            v-for="event in detail.events"
            :key="event.id"
            :color="event.action === 'expire' || event.action === 'reject' ? 'red' : 'blue'"
          >
            <div class="font-medium">
              {{ EVENT_LABELS[event.action ?? ''] ?? event.action }}
              <span class="ml-2 text-xs font-normal text-gray-400">
                {{ event.createTime }}
                <template v-if="event.operatorName"> · {{ event.operatorName }}</template>
              </span>
            </div>
            <div v-if="event.note" class="mt-1 text-sm text-gray-600">{{ event.note }}</div>
          </TimelineItem>
        </Timeline>
        <div v-else class="text-sm text-gray-400">暂无事件</div>
      </Card>
    </Spin>

    <Modal
      v-model:open="actionOpen"
      :confirm-loading="actionSubmitting"
      :ok-text="`确认${actionForm.label}`"
      :title="`${actionForm.label} · ${detail?.referralNo ?? ''}`"
      width="560px"
      @ok="submitAction"
    >
      <div class="space-y-3">
        <div v-if="actionForm.action === 'close'">
          <div class="mb-1 text-sm">关闭类型</div>
          <Select v-model:value="actionForm.closeType" :options="closeOptions" class="w-full" />
        </div>
        <div>
          <div class="mb-1 text-sm">
            {{ reasonRequired ? '原因（必填）' : '备注（可选）' }}
          </div>
          <Textarea
            v-model:value="actionForm.reason"
            :maxlength="500"
            :rows="4"
            :placeholder="reasonRequired ? '请填写原因，写入事件时间线与审计' : '可选备注'"
            show-count
          />
        </div>
      </div>
    </Modal>
  </BasePage>
</template>