<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { FocusChild } from '#/api/focus/child';
import type {
  FocusScreenLeadDetail,
  FocusScreenLeadOwner,
} from '#/api/focus/screenLead';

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

import { getFocusChildListApi } from '#/api/focus/child';
import {
  assignFocusScreenLeadApi,
  closeFocusScreenLeadApi,
  convertFocusScreenLeadApi,
  getFocusScreenLeadDetailApi,
  getFocusScreenLeadOwnersApi,
  moveFocusScreenLeadApi,
  reopenFocusScreenLeadApi,
} from '#/api/focus/screenLead';

defineOptions({ name: 'FocusScreenLeadDetail' });

const STATUS_LABELS: Record<string, string> = {
  '0': '待联系',
  '1': '已预约',
  '2': '已到店',
  '3': '已评估',
  '4': '已关闭',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'teal',
  '3': 'green',
  '4': 'red',
};
const LEVEL_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'amber',
  '3': 'red',
};
const SOURCE_LABELS: Record<string, string> = {
  '1': '筛查转介',
  '2': '机构转介',
  '3': '手动录入',
  '4': '活动',
};
const CLOSED_REASON_OPTIONS = [
  { label: '重复线索（7 天内可重开）', value: '1' },
  { label: '无意向', value: '2' },
  { label: '已流失', value: '3' },
  { label: '超时未跟进', value: '4' },
  { label: '其他', value: '5' },
];
const NEXT_STATUS: Record<string, string> = { '0': '1', '1': '2', '2': '3' };

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}

const loading = ref(true);
const detail = ref<FocusScreenLeadDetail>();
const owners = ref<FocusScreenLeadOwner[]>([]);
const children = ref<FocusChild[]>([]);
const id = computed(() => String(route.params.id ?? ''));

const canAssign = computed(
  () => detail.value?.canAssign && hasPerm('focus:screenLead:assign'),
);
const canMove = computed(
  () => Boolean(detail.value?.canMove && detail.value?.status && NEXT_STATUS[detail.value.status] && hasPerm('focus:screenLead:follow')),
);
const canConvert = computed(
  () => detail.value?.canConvert && hasPerm('focus:screenLead:convert'),
);
const canClose = computed(
  () => detail.value?.canClose && hasPerm('focus:screenLead:close'),
);
const canReopen = computed(
  () => detail.value?.canReopen && hasPerm('focus:screenLead:reopen'),
);
const nextStatus = computed(() => NEXT_STATUS[detail.value?.status ?? ''] ?? '');
const nextStatusLabel = computed(() => STATUS_LABELS[nextStatus.value] ?? '下一步');

const ownerOptions = computed(() =>
  owners.value.map((u) => ({
    label: `${u.nickName || u.userName || u.userId}`,
    value: String(u.userId),
  })),
);
const childOptions = computed(() =>
  children.value.map((c) => ({
    label: `${c.name ?? '未命名'}${c.childNo ? ` · ${c.childNo}` : ''}`,
    value: String(c.id),
  })),
);

async function load() {
  loading.value = true;
  try {
    detail.value = await getFocusScreenLeadDetailApi(id.value);
  } catch (error: any) {
    message.error(error?.message || '加载线索详情失败');
  } finally {
    loading.value = false;
  }
}

async function loadMeta() {
  const [ownerRes, childRes] = await Promise.all([
    getFocusScreenLeadOwnersApi().catch(() => []),
    getFocusChildListApi({ currentPage: 1, pageSize: 300 }, {}).catch(() => ({ items: [] })),
  ]);
  owners.value = ownerRes;
  children.value = childRes.items ?? [];
}

onMounted(async () => {
  await Promise.all([load(), loadMeta()]);
});

/* ===== 分配负责人 ===== */
const assignOpen = ref(false);
const assignSubmitting = ref(false);
const assignForm = reactive({ ownerUserId: '', note: '' });
function openAssign() {
  assignForm.ownerUserId = detail.value?.ownerUserId ? String(detail.value.ownerUserId) : '';
  assignForm.note = '';
  assignOpen.value = true;
}
async function submitAssign() {
  if (!assignForm.ownerUserId) {
    message.warning('请选择负责人');
    return;
  }
  assignSubmitting.value = true;
  try {
    detail.value = await assignFocusScreenLeadApi(id.value, {
      ownerUserId: assignForm.ownerUserId,
      note: assignForm.note.trim() || undefined,
    });
    assignOpen.value = false;
    message.success('负责人分配成功');
  } finally {
    assignSubmitting.value = false;
  }
}

/* ===== 状态推进 ===== */
const moveOpen = ref(false);
const moveSubmitting = ref(false);
const moveForm = reactive({ note: '' });
function openMove() {
  moveForm.note = '';
  moveOpen.value = true;
}
async function submitMove() {
  const note = moveForm.note.trim();
  if (!note) {
    message.warning('请填写跟进记录');
    return;
  }
  moveSubmitting.value = true;
  const targetStatus = nextStatus.value;
  const targetLabel = nextStatusLabel.value;
  try {
    detail.value = await moveFocusScreenLeadApi(id.value, {
      toStatus: targetStatus,
      note,
    });
    moveOpen.value = false;
    message.success(`已推进至「${targetLabel}」`);
  } finally {
    moveSubmitting.value = false;
  }
}

/* ===== 转建档 ===== */
const convertOpen = ref(false);
const convertSubmitting = ref(false);
const convertForm = reactive({ childId: '', note: '' });
function openConvert() {
  convertForm.childId = '';
  convertForm.note = '';
  convertOpen.value = true;
}
async function submitConvert() {
  if (!convertForm.childId) {
    message.warning('请选择已建档儿童');
    return;
  }
  convertSubmitting.value = true;
  try {
    detail.value = await convertFocusScreenLeadApi(id.value, {
      childId: convertForm.childId,
      note: convertForm.note.trim() || undefined,
    });
    convertOpen.value = false;
    message.success('线索转建档成功');
  } finally {
    convertSubmitting.value = false;
  }
}

/* ===== 关闭线索 ===== */
const closeOpen = ref(false);
const closeSubmitting = ref(false);
const closeForm = reactive({ closedReason: '', note: '' });
function openClose() {
  closeForm.closedReason = '';
  closeForm.note = '';
  closeOpen.value = true;
}
async function submitClose() {
  if (!closeForm.closedReason) {
    message.warning('请选择关闭原因');
    return;
  }
  if (!closeForm.note.trim()) {
    message.warning('请填写关闭备注');
    return;
  }
  closeSubmitting.value = true;
  try {
    detail.value = await closeFocusScreenLeadApi(id.value, {
      closedReason: closeForm.closedReason,
      note: closeForm.note.trim(),
    });
    closeOpen.value = false;
    message.success('线索已关闭');
  } finally {
    closeSubmitting.value = false;
  }
}

/* ===== 重开线索 ===== */
const reopenOpen = ref(false);
const reopenSubmitting = ref(false);
const reopenForm = reactive({ note: '' });
function openReopen() {
  reopenForm.note = '';
  reopenOpen.value = true;
}
async function submitReopen() {
  reopenSubmitting.value = true;
  try {
    detail.value = await reopenFocusScreenLeadApi(id.value, {
      note: reopenForm.note.trim() || undefined,
    });
    reopenOpen.value = false;
    message.success('线索已重开');
  } finally {
    reopenSubmitting.value = false;
  }
}

function fmtTime(v?: string) {
  return v ? String(v).replace('T', ' ').slice(0, 16) : '-';
}
</script>

<template>
  <BasePage>
    <div class="mb-3 flex items-center justify-between">
      <Space>
        <Button data-testid="lead-back-btn" @click="router.push('/screen/lead')">返回列表</Button>
        <span class="text-base font-medium">{{ detail?.leadNo ?? '筛查线索详情' }}</span>
        <BaseStatusTag
          v-if="detail"
          :text="detail.statusLabel || STATUS_LABELS[detail.status ?? ''] || detail.status || '-'"
          :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
        />
      </Space>
      <Space v-if="detail">
        <Button
          v-if="canAssign"
          data-testid="lead-assign-btn"
          @click="openAssign"
        >
          分配负责人
        </Button>
        <Button
          v-if="canMove"
          type="primary"
          data-testid="lead-move-btn"
          @click="openMove"
        >
          推进至「{{ nextStatusLabel }}」
        </Button>
        <Button
          v-if="canConvert"
          data-testid="lead-convert-btn"
          @click="openConvert"
        >
          转建档
        </Button>
        <Button
          v-else-if="detail.convertedChildId"
          disabled
          data-testid="lead-converted-btn"
        >
          已转建档
        </Button>
        <Button
          v-if="canClose"
          danger
          data-testid="lead-close-btn"
          @click="openClose"
        >
          关闭线索
        </Button>
        <Button
          v-if="canReopen"
          type="primary"
          data-testid="lead-reopen-btn"
          @click="openReopen"
        >
          重开线索
        </Button>
      </Space>
    </div>

    <Spin :spinning="loading">
      <Alert
        v-if="detail?.status === '4'"
        class="mb-3"
        :message="`线索已关闭：${detail.closedReasonLabel || detail.closedReason || '—'}。${detail.canReopen ? '关闭原因为重复线索且未超过 7 天，可重开。' : '仅关闭原因为「重复线索」且关闭未超过 7 天的线索可重开。'}`"
        show-icon
        type="warning"
      />
      <Alert
        v-if="detail?.convertedChildId"
        class="mb-3"
        :message="`线索已转建档，关联儿童 ID：${detail.convertedChildId}，不能重复转换。`"
        show-icon
        type="success"
      />

      <Card class="mb-3" size="small" title="基本信息">
        <Descriptions v-if="detail" :column="3" bordered size="small">
          <DescriptionsItem label="线索编号">{{ detail.leadNo || '-' }}</DescriptionsItem>
          <DescriptionsItem label="当前状态">
            {{ detail.statusLabel || STATUS_LABELS[detail.status ?? ''] || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="来源">
            {{ detail.sourceLabel || SOURCE_LABELS[detail.source ?? ''] || '-' }}
          </DescriptionsItem>
          <DescriptionsItem label="儿童姓名（脱敏）">
            <span data-testid="lead-detail-child-name">{{ detail.childName || '-' }}</span>
          </DescriptionsItem>
          <DescriptionsItem label="手机号（脱敏）">
            <span data-testid="lead-detail-phone">{{ detail.phoneMask || '-' }}</span>
          </DescriptionsItem>
          <DescriptionsItem label="筛查等级">
            <BaseStatusTag
              v-if="detail.resultLabel"
              :text="detail.resultLabel"
              :tone="LEVEL_TONE[detail.resultLevel ?? ''] ?? 'blue'"
            />
            <span v-else class="text-gray-400">—（需有效共享授权）</span>
          </DescriptionsItem>
          <DescriptionsItem label="负责人">
            <span data-testid="lead-detail-owner">{{ detail.ownerName || '未分配' }}</span>
          </DescriptionsItem>
          <DescriptionsItem label="最近跟进">
            {{ fmtTime(detail.lastFollowAt) }}
          </DescriptionsItem>
          <DescriptionsItem label="创建时间">
            {{ fmtTime(detail.createdAt) }}
          </DescriptionsItem>
          <DescriptionsItem label="源筛查记录 ID">
            {{ detail.screenId ?? '-' }}
          </DescriptionsItem>
          <DescriptionsItem v-if="detail.closedReason" label="关闭原因">
            {{ detail.closedReasonLabel || detail.closedReason }}
          </DescriptionsItem>
          <DescriptionsItem v-if="detail.convertedChildId" label="已转建档儿童 ID">
            {{ detail.convertedChildId }}
          </DescriptionsItem>
        </Descriptions>
      </Card>

      <Card class="mb-3" size="small" title="源筛查摘要" data-testid="lead-source-card">
        <template v-if="detail?.sourceSummaryAvailable && detail?.sourceSummary">
          <Alert
            class="mb-3"
            message="当前机构持有家长确认的有效共享授权，以下为授权范围内的源筛查摘要；不构成医学诊断。"
            show-icon
            type="info"
          />
          <div data-testid="lead-source-summary">
            <Descriptions :column="3" bordered size="small">
              <DescriptionsItem label="筛查记录">
                {{ detail.sourceSummary.screenNo || detail.sourceSummary.screenId }}
              </DescriptionsItem>
              <DescriptionsItem label="三档提示">
                <BaseStatusTag
                  v-if="detail.sourceSummary.resultLabel"
                  :text="detail.sourceSummary.resultLabel"
                  :tone="LEVEL_TONE[detail.sourceSummary.resultLevel ?? ''] ?? 'blue'"
                />
                <span v-else>-</span>
              </DescriptionsItem>
              <DescriptionsItem label="分析完成时间">
                {{ fmtTime(detail.sourceSummary.finishedAt) }}
              </DescriptionsItem>
              <DescriptionsItem label="共享授权编号">
                {{ detail.sourceSummary.grantNo || '-' }}
              </DescriptionsItem>
              <DescriptionsItem label="授权到期时间" :span="2">
                {{ fmtTime(detail.sourceSummary.grantExpireAt) }}
              </DescriptionsItem>
              <DescriptionsItem
                v-if="detail.sourceSummary.dimScores?.length"
                label="维度观察"
                :span="3"
              >
                <div class="flex flex-wrap gap-2">
                  <span
                    v-for="d in detail.sourceSummary.dimScores"
                    :key="d.code"
                    class="rounded bg-gray-100 px-2 py-0.5 text-xs dark:bg-gray-800"
                  >
                    {{ d.name }}：{{ d.score }}
                  </span>
                </div>
              </DescriptionsItem>
              <DescriptionsItem
                v-if="detail.sourceSummary.nextSteps"
                label="下一步建议"
                :span="3"
              >
                {{ detail.sourceSummary.nextSteps }}
              </DescriptionsItem>
              <DescriptionsItem label="固定声明" :span="3">
                {{ detail.sourceSummary.statement || '本筛查结果仅用于早期发展风险提示，不构成医学诊断。' }}
              </DescriptionsItem>
            </Descriptions>
          </div>
        </template>
        <Alert
          v-else
          data-testid="lead-source-unavailable"
          message="未持有有效共享授权或源筛查记录不可用，源筛查摘要不予展示（授权到期或撤回后自动隐藏）。"
          show-icon
          type="warning"
        />
      </Card>

      <Card size="small" title="跟进时间线" data-testid="lead-follow-card">
        <Timeline v-if="detail?.follows?.length" data-testid="lead-follow-timeline">
          <TimelineItem
            v-for="f in detail.follows"
            :key="f.id"
            :color="f.toStatus === '4' ? 'red' : f.fromStatus === f.toStatus ? 'blue' : 'green'"
          >
            <div class="font-medium">
              {{ f.fromStatusLabel || f.fromStatus }}
              <span class="mx-1 text-gray-400">→</span>
              {{ f.toStatusLabel || f.toStatus }}
              <span class="ml-2 text-xs font-normal text-gray-400">
                {{ fmtTime(f.createdAt) }}
                <template v-if="f.operatorName"> · {{ f.operatorName }}</template>
              </span>
            </div>
            <div v-if="f.note" class="mt-1 text-sm text-gray-600">{{ f.note }}</div>
          </TimelineItem>
        </Timeline>
        <div v-else class="text-sm text-gray-400" data-testid="lead-follow-empty">
          暂无跟进记录
        </div>
      </Card>
    </Spin>

    <!-- 分配负责人 -->
    <Modal
      v-model:open="assignOpen"
      :confirm-loading="assignSubmitting"
      ok-text="确认分配"
      title="分配线索负责人"
      @ok="submitAssign"
    >
      <div class="space-y-3" data-testid="lead-assign-modal">
        <div>
          <div class="mb-1 text-sm">负责人（必填）</div>
          <Select
            v-model:value="assignForm.ownerUserId"
            :options="ownerOptions"
            class="w-full"
            placeholder="请选择本机构启用用户"
            show-search
          />
        </div>
        <div>
          <div class="mb-1 text-sm">分配备注（选填）</div>
          <Textarea
            v-model:value="assignForm.note"
            :maxlength="200"
            :rows="3"
            placeholder="如：按区域分配跟进"
          />
        </div>
      </div>
    </Modal>

    <!-- 状态推进 -->
    <Modal
      v-model:open="moveOpen"
      :confirm-loading="moveSubmitting"
      :ok-text="`确认推进至${nextStatusLabel}`"
      :title="`状态推进 · ${detail?.leadNo ?? ''}`"
      @ok="submitMove"
    >
      <div class="space-y-3" data-testid="lead-move-modal">
        <Alert
          :message="`将线索由「${detail?.statusLabel ?? ''}」推进至「${nextStatusLabel}」，仅允许按 待联系 → 已预约 → 已到店 → 已评估 顺序推进。`"
          show-icon
          type="info"
        />
        <div>
          <div class="mb-1 text-sm">跟进记录（必填）</div>
          <Textarea
            v-model:value="moveForm.note"
            data-testid="lead-move-note"
            :maxlength="500"
            :rows="4"
            placeholder="记录本次沟通或到店情况，写入跟进时间线"
            show-count
          />
        </div>
      </div>
    </Modal>

    <!-- 转建档 -->
    <Modal
      v-model:open="convertOpen"
      :confirm-loading="convertSubmitting"
      :ok-text="detail?.convertedChildId ? '已转建档' : '确认转建档'"
      ok-type="primary"
      :title="`线索转建档 · ${detail?.leadNo ?? ''}`"
      @ok="submitConvert"
    >
      <div class="space-y-3" data-testid="lead-convert-modal">
        <Alert
          message="转建档后线索将关联本机构已建档儿童，按钮置灰且不可重复转换。"
          show-icon
          type="info"
        />
        <div>
          <div class="mb-1 text-sm">已建档儿童（必填）</div>
          <Select
            v-model:value="convertForm.childId"
            :options="childOptions"
            class="w-full"
            placeholder="请选择本机构已建档儿童"
            show-search
          />
        </div>
        <div>
          <div class="mb-1 text-sm">转建档备注（选填）</div>
          <Textarea
            v-model:value="convertForm.note"
            :maxlength="500"
            :rows="3"
            placeholder="如：已到店完成评估并建档"
          />
        </div>
      </div>
    </Modal>

    <!-- 关闭线索 -->
    <Modal
      v-model:open="closeOpen"
      :confirm-loading="closeSubmitting"
      ok-text="确认关闭"
      ok-type="danger"
      :title="`关闭线索 · ${detail?.leadNo ?? ''}`"
      @ok="submitClose"
    >
      <div class="space-y-3" data-testid="lead-close-modal">
        <Alert
          message="关闭必须选择原因并填写备注；仅关闭原因为「重复线索」且未超过 7 天可重开。"
          show-icon
          type="warning"
        />
        <div>
          <div class="mb-1 text-sm">关闭原因（必填）</div>
          <Select
            v-model:value="closeForm.closedReason"
            :options="CLOSED_REASON_OPTIONS"
            class="w-full"
            placeholder="请选择关闭原因"
          />
        </div>
        <div>
          <div class="mb-1 text-sm">关闭备注（必填）</div>
          <Textarea
            v-model:value="closeForm.note"
            data-testid="lead-close-note"
            :maxlength="500"
            :rows="4"
            placeholder="请填写关闭备注，写入跟进时间线与审计"
            show-count
          />
        </div>
      </div>
    </Modal>

    <!-- 重开线索 -->
    <Modal
      v-model:open="reopenOpen"
      :confirm-loading="reopenSubmitting"
      ok-text="确认重开"
      ok-type="primary"
      title="重开线索"
      @ok="submitReopen"
    >
      <div class="space-y-3" data-testid="lead-reopen-modal">
        <Alert
          message="仅关闭原因为「重复线索」且关闭未超过 7 天的线索可重开，重开后回到「待联系」。"
          show-icon
          type="info"
        />
        <div>
          <div class="mb-1 text-sm">重开说明（选填）</div>
          <Textarea
            v-model:value="reopenForm.note"
            :maxlength="500"
            :rows="3"
            placeholder="如：核实后非重复线索，重新联系"
            show-count
          />
        </div>
      </div>
    </Modal>
  </BasePage>
</template>
