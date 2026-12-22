<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';
import type { TableColumnsType } from 'ant-design-vue';

import type {
  FocusGlobalIndexCandidate,
  FocusGlobalIndexDetail,
  FocusGlobalIndexLink,
} from '#/api/focus/globalIndex';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Descriptions,
  DescriptionsItem,
  Empty,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Spin,
  Table,
  Textarea,
} from 'ant-design-vue';

import {
  addFocusGlobalIndexLinkApi,
  getFocusGlobalIndexDetailApi,
  getFocusGlobalIndexListApi,
  mergeFocusGlobalIndexApi,
  rollbackFocusGlobalIndexApi,
  splitFocusGlobalIndexApi,
} from '#/api/focus/globalIndex';

defineOptions({ name: 'FocusGlobalIndexDetail' });

const STATUS_LABELS: Record<string, string> = {
  '1': '正常',
  '2': '已合并',
  '3': '已停用',
};
const STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'blue',
  '3': 'red',
};
const LINK_STATUS_LABELS: Record<string, string> = {
  '1': '有效',
  '2': '已拆分',
  '3': '已回滚',
};
const LINK_STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'orange',
  '3': 'red',
};
const SOURCE_LABELS: Record<string, string> = {
  '1': '筛查',
  '2': '机构建档',
  '3': '学校',
};
const MATCH_TYPE_LABELS: Record<string, string> = {
  ASSIST_KEY: '辅助键命中',
  BOTH: '匹配键 + 辅助键',
  MATCH_KEY: '匹配键命中',
};
const ASSIST_KEY_LABELS: Record<string, string> = {
  guardianIdTail4: '证件尾号4',
  guardianName: '监护人姓名',
  regionCode: '区域',
};

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:globalIndex:add'));
const canMerge = computed(() => hasPerm('focus:globalIndex:merge'));
const canSplit = computed(() => hasPerm('focus:globalIndex:split'));
const canRollback = computed(() => hasPerm('focus:globalIndex:rollback'));

const detailId = computed(() => {
  const param = route.params.id;
  const query = route.query.id;
  const value = Array.isArray(param) ? param[0] : (param ?? query);
  return value === undefined || value === null ? '' : String(value);
});

const loading = ref(false);
const detail = ref<FocusGlobalIndexDetail>();

function statusText(value?: string) {
  return value ? (STATUS_LABELS[value] ?? value) : '-';
}
function linkStatusText(value?: string) {
  return value ? (LINK_STATUS_LABELS[value] ?? value) : '-';
}
function sourceText(value?: string) {
  return value ? (SOURCE_LABELS[value] ?? value) : '-';
}
function matchTypeText(value?: string) {
  return value ? (MATCH_TYPE_LABELS[value] ?? value) : '-';
}
function assistKeysText(keys?: string[]) {
  if (!keys || keys.length === 0) return '-';
  return keys.map((k) => ASSIST_KEY_LABELS[k] ?? k).join('、');
}
function fmtTime(value?: string) {
  return value ? value.replace('T', ' ').slice(0, 19) : '-';
}

async function loadDetail() {
  if (!detailId.value) {
    message.warning('缺少主索引ID');
    return;
  }
  loading.value = true;
  try {
    detail.value = await getFocusGlobalIndexDetailApi(detailId.value);
  } finally {
    loading.value = false;
  }
}

function goList() {
  router.push('/platform-govern/child-index');
}
function goCandidate(candidate: FocusGlobalIndexCandidate) {
  if (!candidate.id) return;
  router.push({ path: `/platform-govern/child-index-detail/${candidate.id}` });
}

const linkColumns: TableColumnsType = [
  { key: 'tenant', title: '机构', width: 150 },
  { key: 'child', title: '机构内儿童档案', width: 170 },
  { key: 'sourceType', title: '来源', width: 64 },
  { key: 'linkStatus', title: '挂接状态', width: 88 },
  { key: 'linkedAt', title: '挂接时间', width: 150 },
  { key: 'unlinkedAt', title: '解除时间', width: 150 },
  { dataIndex: 'remark', key: 'remark', title: '备注', minWidth: 150 },
  { fixed: 'right', key: 'action', title: '操作', width: 76 },
];
const candidateColumns: TableColumnsType = [
  { dataIndex: 'globalNo', key: 'globalNo', title: 'GL 编号', width: 142 },
  { dataIndex: 'nameMask', key: 'nameMask', title: '姓名（脱敏）', width: 100 },
  { dataIndex: 'phoneTail4', key: 'phoneTail4', title: '手机尾号', width: 86 },
  { dataIndex: 'birthDate', key: 'birthDate', title: '出生日期', width: 106 },
  { key: 'matchType', title: '命中类型', width: 132 },
  { key: 'assistKeys', title: '辅助键', minWidth: 130 },
  { fixed: 'right', key: 'action', title: '操作', width: 128 },
];

/* ===== 人工复核合并 ===== */
interface SelectOption {
  label: string;
  value: number | string;
}
const mergeOpen = ref(false);
const mergeSubmitting = ref(false);
const mergeOptionsLoading = ref(false);
const mergeOptions = ref<SelectOption[]>([]);
const mergeSecondaryId = ref<number | string | undefined>();
const mergeReason = ref('');

async function loadMergeOptions() {
  mergeOptionsLoading.value = true;
  try {
    const res = await getFocusGlobalIndexListApi(
      { currentPage: 1, pageSize: 200 },
      { status: '1' },
    );
    mergeOptions.value = res.items
      .filter((item) => String(item.id) !== String(detail.value?.id))
      .map((item) => ({
        value: item.id,
        label: `${item.globalNo ?? item.id} · ${item.nameMask ?? '-'} · 尾号${item.phoneTail4 ?? '-'}`,
      }));
  } finally {
    mergeOptionsLoading.value = false;
  }
}

async function openMerge(preselectId?: number | string) {
  if (!detail.value || detail.value.status !== '1') {
    message.warning('仅正常状态的主索引可作为保留主索引发起合并');
    return;
  }
  mergeSecondaryId.value = preselectId;
  mergeReason.value = '';
  mergeOpen.value = true;
  await loadMergeOptions();
}

async function submitMerge() {
  const current = detail.value;
  if (!current) return;
  if (!mergeSecondaryId.value) {
    message.warning('请选择被合并主索引（secondary）');
    return;
  }
  if (String(mergeSecondaryId.value) === String(current.id)) {
    message.warning('不能将主索引合并到自身');
    return;
  }
  const reason = mergeReason.value.trim();
  if (!reason) {
    message.warning('请填写合并原因');
    return;
  }
  mergeSubmitting.value = true;
  try {
    const res = await mergeFocusGlobalIndexApi({
      primaryId: current.id,
      secondaryId: mergeSecondaryId.value,
      reason,
    });
    message.success(
      `合并完成：${res.secondaryGlobalNo} → ${res.primaryGlobalNo}；审计快照 ID ${res.mergeAuditId}，发布 E48`,
    );
    mergeOpen.value = false;
    await loadDetail();
  } finally {
    mergeSubmitting.value = false;
  }
}

/* ===== 拆分挂接 ===== */
const splitOpen = ref(false);
const splitSubmitting = ref(false);
const splitTarget = ref<FocusGlobalIndexLink>();
const splitReason = ref('');

function openSplit(link: FocusGlobalIndexLink) {
  splitTarget.value = link;
  splitReason.value = '';
  splitOpen.value = true;
}

async function submitSplit() {
  const link = splitTarget.value;
  if (!link) return;
  const reason = splitReason.value.trim();
  if (!reason) {
    message.warning('请填写拆分原因');
    return;
  }
  splitSubmitting.value = true;
  try {
    const res = await splitFocusGlobalIndexApi({
      linkId: link.linkId,
      reason,
    });
    const modeText =
      res.mode === 'ORIGINAL' ? '已恢复原主索引' : '已生成独立主索引';
    message.success(
      `${modeText} ${res.targetGlobalNo ?? res.targetGlobalId}，发布 E49 并写入审计`,
    );
    splitOpen.value = false;
    await loadDetail();
  } finally {
    splitSubmitting.value = false;
  }
}

/* ===== 按合并审计快照回滚 ===== */
const rollbackOpen = ref(false);
const rollbackSubmitting = ref(false);
const rollbackReason = ref('');

function openRollback() {
  if (!detail.value || detail.value.status !== '2' || !detail.value.mergeAuditId) {
    message.warning('当前主索引没有可回滚的合并快照');
    return;
  }
  rollbackReason.value = '';
  rollbackOpen.value = true;
}

async function submitRollback() {
  const current = detail.value;
  if (!current || !current.mergeAuditId) return;
  const reason = rollbackReason.value.trim();
  if (!reason) {
    message.warning('请填写回滚原因');
    return;
  }
  rollbackSubmitting.value = true;
  try {
    const res = await rollbackFocusGlobalIndexApi({
      mergeAuditId: current.mergeAuditId,
      secondaryId: current.id,
      reason,
    });
    message.success(
      `已按快照回滚，${res.secondaryGlobalNo ?? current.globalNo} 恢复为独立主索引，恢复有效挂接 ${res.restoredLinkCount ?? 0} 条`,
    );
    rollbackOpen.value = false;
    await loadDetail();
  } finally {
    rollbackSubmitting.value = false;
  }
}

/* ===== 新增机构挂接 ===== */
const addLinkOpen = ref(false);
const addLinkSubmitting = ref(false);
const addLinkForm = reactive({
  tenantId: '',
  childId: '',
  sourceType: '2',
  remark: '',
});

function openAddLink() {
  addLinkForm.tenantId = '';
  addLinkForm.childId = '';
  addLinkForm.sourceType = '2';
  addLinkForm.remark = '';
  addLinkOpen.value = true;
}

async function submitAddLink() {
  const current = detail.value;
  if (!current) return;
  const tenantId = addLinkForm.tenantId.trim();
  const childIdText = addLinkForm.childId.trim();
  if (!tenantId) {
    message.warning('请填写机构租户编号');
    return;
  }
  if (!/^\d+$/.test(childIdText)) {
    message.warning('儿童ID须为数字');
    return;
  }
  addLinkSubmitting.value = true;
  try {
    await addFocusGlobalIndexLinkApi(current.id, {
      tenantId,
      childId: Number(childIdText),
      sourceType: addLinkForm.sourceType,
      remark: addLinkForm.remark.trim() || undefined,
    });
    message.success('新增挂接成功，同租户同儿童仅保留 1 条有效挂接');
    addLinkOpen.value = false;
    await loadDetail();
  } finally {
    addLinkSubmitting.value = false;
  }
}

onMounted(loadDetail);
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button @click="goList">返回列表</Button>
      <span class="ml-2 text-base font-medium">
        {{ detail?.globalNo ? `主索引详情 · ${detail.globalNo}` : '主索引详情' }}
      </span>
      <BaseStatusTag
        v-if="detail"
        class="ml-2"
        :text="statusText(detail.status)"
        :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
      />
      <template v-if="detail">
        <Button
          v-if="detail.status === '1' && canMerge"
          class="ml-2"
          type="primary"
          @click="openMerge()"
        >
          合并
        </Button>
        <Button
          v-if="detail.status === '2' && detail.mergeAuditId && canRollback"
          class="ml-2"
          danger
          @click="openRollback"
        >
          回滚合并
        </Button>
        <Button
          v-if="detail.status === '1' && canAdd"
          class="ml-2"
          @click="openAddLink"
        >
          新增挂接
        </Button>
      </template>
      <span class="base-action-bar__tip">
        平台级主索引（F19.1 / AC-61）· 脱敏展示 · 全程审计
      </span>
    </div>

    <Alert
      v-if="detail?.status === '2'"
      class="mb-4"
      message="该主索引已被合并：有效挂接与儿童 gl_id 已迁移至保留主索引；可通过「回滚合并」按合并审计快照恢复（必须填写原因并写审计）。"
      show-icon
      type="info"
    />

    <Spin :spinning="loading">
      <template v-if="detail">
        <div class="gi-card">
          <div class="gi-card__title">Key 信息（脱敏）</div>
          <Descriptions bordered :column="3" size="small">
            <DescriptionsItem label="GL 编号">
              {{ detail.globalNo }}
            </DescriptionsItem>
            <DescriptionsItem label="姓名（脱敏）">
              {{ detail.nameMask || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="手机号后四位">
              {{ detail.phoneTail4 || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="出生日期">
              {{ detail.birthDate || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="区域">
              {{ detail.regionCode || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="状态">
              <BaseStatusTag
                :text="statusText(detail.status)"
                :tone="STATUS_TONE[detail.status ?? ''] ?? 'blue'"
              />
            </DescriptionsItem>
            <DescriptionsItem label="疑似重复标记">
              <BaseStatusTag
                v-if="detail.duplicateCandidateFlag === '1'"
                text="疑似重复（待人工复核）"
                tone="amber"
              />
              <span v-else>无</span>
            </DescriptionsItem>
            <DescriptionsItem label="有效挂接数">
              {{ detail.linkCount ?? 0 }}
            </DescriptionsItem>
            <DescriptionsItem label="监护人姓名（脱敏）">
              {{ detail.guardianNameMask || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="监护人证件尾号4位">
              {{ detail.guardianIdTail4 || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="合并入">
              {{ detail.mergedIntoNo || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="合并时间">
              {{ fmtTime(detail.mergedAt) }}
            </DescriptionsItem>
            <DescriptionsItem label="合并审计快照 ID">
              {{ detail.mergeAuditId ?? '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="创建时间">
              {{ fmtTime(detail.createTime) }}
            </DescriptionsItem>
            <DescriptionsItem label="更新时间">
              {{ fmtTime(detail.updateTime) }}
            </DescriptionsItem>
            <DescriptionsItem :span="3" label="备注">
              {{ detail.remark || '-' }}
            </DescriptionsItem>
          </Descriptions>
        </div>

        <div class="gi-card">
          <div class="gi-card__header">
            <div>
              <div class="gi-card__title mb-0">
                挂接档案（{{ detail.links?.length ?? 0 }}）
              </div>
              <div class="mt-1 text-xs text-gray-500">
                同租户同儿童仅 1 条有效挂接；拆分历史记录保留并标注已拆分 / 已回滚，不物理删除
              </div>
            </div>
            <Button
              v-if="detail.status === '1' && canAdd"
              size="small"
              @click="openAddLink"
            >
              新增挂接
            </Button>
          </div>
          <Table
            :columns="linkColumns"
            :data-source="detail.links ?? []"
            :pagination="false"
            :scroll="{ x: 1000 }"
            row-key="linkId"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'tenant'">
                <div class="font-medium">
                  {{ record.tenantName || record.tenantId || '-' }}
                </div>
                <div v-if="record.tenantName" class="text-xs text-gray-500">
                  {{ record.tenantId }}
                </div>
              </template>
              <template v-else-if="column.key === 'child'">
                <div>{{ record.childNameMask || '—' }}</div>
                <div class="text-xs text-gray-500">
                  {{ record.childNo || '—' }} / ID {{ record.childId ?? '-' }}
                </div>
              </template>
              <template v-else-if="column.key === 'sourceType'">
                {{ sourceText(record.sourceType) }}
              </template>
              <template v-else-if="column.key === 'linkStatus'">
                <BaseStatusTag
                  :text="linkStatusText(record.linkStatus)"
                  :tone="LINK_STATUS_TONE[record.linkStatus ?? ''] ?? 'blue'"
                />
              </template>
              <template v-else-if="column.key === 'linkedAt'">
                {{ fmtTime(record.linkedAt) }}
              </template>
              <template v-else-if="column.key === 'unlinkedAt'">
                {{ fmtTime(record.unlinkedAt) }}
              </template>
              <template v-else-if="column.key === 'action'">
                <Button
                  v-if="
                    record.linkStatus === '1' &&
                    detail.status === '1' &&
                    canSplit
                  "
                  danger
                  size="small"
                  type="link"
                  @click="openSplit(record as FocusGlobalIndexLink)"
                >
                  拆分
                </Button>
                <span v-else>-</span>
              </template>
            </template>
          </Table>
          <Empty
            v-if="!detail.links || detail.links.length === 0"
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            description="暂无挂接档案"
          />
        </div>

        <div class="gi-card">
          <div class="gi-card__title">疑似重复候选（detect · 仅提示不自动合并）</div>
          <Alert
            class="mb-3"
            message="匹配键：手机号 + 姓名 + 出生日期三者一致；辅助键：监护人姓名、证件尾号4位、区域，仅作人工复核参考。命中只置疑似重复标记，不会自动合并。"
            show-icon
            type="info"
          />
          <Table
            :columns="candidateColumns"
            :data-source="detail.duplicateCandidates ?? []"
            :pagination="false"
            :scroll="{ x: 900 }"
            row-key="id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'matchType'">
                <BaseStatusTag
                  :text="matchTypeText(record.matchType)"
                  :tone="record.matchType === 'MATCH_KEY' ? 'orange' : 'blue'"
                />
              </template>
              <template v-else-if="column.key === 'assistKeys'">
                {{ assistKeysText(record.matchedAssistKeys) }}
              </template>
              <template v-else-if="column.key === 'action'">
                <Button
                  size="small"
                  type="link"
                  @click="goCandidate(record as FocusGlobalIndexCandidate)"
                >
                  查看
                </Button>
                <Button
                  v-if="
                    detail.status === '1' &&
                    record.status === '1' &&
                    canMerge
                  "
                  size="small"
                  type="link"
                  @click="openMerge(record.id)"
                >
                  合并此候选
                </Button>
              </template>
            </template>
          </Table>
          <Empty
            v-if="!detail.duplicateCandidates || detail.duplicateCandidates.length === 0"
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            description="未发现疑似重复候选（辅助键检测受参数 focus.global-index.assist-keys.enabled 控制）"
          />
        </div>
      </template>
      <Empty v-else description="暂无主索引数据" />
    </Spin>

    <!-- 人工复核合并 -->
    <Modal
      v-model:open="mergeOpen"
      :confirm-loading="mergeSubmitting"
      ok-text="确认合并"
      title="人工复核合并主索引"
      width="640px"
      @ok="submitMerge"
    >
      <Alert
        class="mb-3"
        message="合并将把被合并主索引的有效挂接迁移到保留主索引、批量回填机构儿童 gl_id，并写入合并审计与可回滚快照（发布 E48）。必须由平台复核人填写原因。"
        show-icon
        type="warning"
      />
      <p v-if="detail" class="mb-3 text-sm text-gray-600">
        保留主索引（primary）：{{ detail.globalNo }} · {{ detail.nameMask }} ·
        手机尾号 {{ detail.phoneTail4 || '-' }} · 当前有效挂接
        {{ detail.linkCount ?? 0 }} 条
      </p>
      <Form layout="vertical">
        <FormItem label="被合并主索引（secondary）" required>
          <Select
            v-model:value="mergeSecondaryId"
            :loading="mergeOptionsLoading"
            :options="mergeOptions"
            option-filter-prop="label"
            placeholder="选择待合并的正常主索引"
            show-search
          />
        </FormItem>
        <FormItem label="合并原因" required>
          <Textarea
            v-model:value="mergeReason"
            :maxlength="500"
            placeholder="请填写人工复核依据（如：监护人确认同一儿童、跨机构重复建档）"
            :rows="3"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 拆分挂接 -->
    <Modal
      v-model:open="splitOpen"
      :confirm-loading="splitSubmitting"
      ok-text="确认拆分"
      :ok-button-props="{ danger: true }"
      title="拆分主索引挂接"
      width="600px"
      @ok="submitSplit"
    >
      <Alert
        class="mb-3"
        message="拆分将把该机构儿童的挂接从当前主索引移出：若来自历史合并则恢复原主索引；否则生成新的独立主索引（新 GL 编号）并迁移挂接。原挂接标「已拆分」保留，发布 E49 并写审计。"
        show-icon
        type="warning"
      />
      <p v-if="splitTarget" class="mb-3 text-sm text-gray-600">
        挂接档案：{{ splitTarget.tenantName || splitTarget.tenantId }} /
        {{ splitTarget.childNameMask || '-' }}（{{
          splitTarget.childNo || `ID ${splitTarget.childId}`
        }}）；挂接时间 {{ fmtTime(splitTarget.linkedAt) }}
      </p>
      <Form layout="vertical">
        <FormItem label="拆分原因" required>
          <Textarea
            v-model:value="splitReason"
            :maxlength="500"
            placeholder="请填写拆分原因（如：人工复核为不同儿童）"
            :rows="3"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 按合并审计快照回滚 -->
    <Modal
      v-model:open="rollbackOpen"
      :confirm-loading="rollbackSubmitting"
      ok-text="确认回滚"
      :ok-button-props="{ danger: true }"
      title="按合并审计快照回滚"
      width="600px"
      @ok="submitRollback"
    >
      <Alert
        class="mb-3"
        message="回滚将依据合并时的不可变审计快照恢复被合并主索引及其仍有效的挂接，同时回填机构儿童 gl_id；回滚原因必填并写审计，发布 E49。"
        show-icon
        type="warning"
      />
      <p v-if="detail" class="mb-3 text-sm text-gray-600">
        被合并主索引：{{ detail.globalNo }}（{{ detail.nameMask }}）；合并入
        {{ detail.mergedIntoNo || '-' }}；合并审计快照 ID
        {{ detail.mergeAuditId }}
      </p>
      <Form layout="vertical">
        <FormItem label="回滚原因" required>
          <Textarea
            v-model:value="rollbackReason"
            :maxlength="500"
            placeholder="请填写回滚原因（如：人工复核合并错误）"
            :rows="3"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 新增机构挂接 -->
    <Modal
      v-model:open="addLinkOpen"
      :confirm-loading="addLinkSubmitting"
      ok-text="确认挂接"
      title="新增机构儿童挂接"
      width="620px"
      @ok="submitAddLink"
    >
      <Alert
        class="mb-3"
        message="仅可挂接机构自有儿童档案（focus_child）；同一租户同一儿童仅允许 1 条有效挂接；平台侧不读取完整业务档案，写挂接审计。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="机构租户编号" required>
            <Input
              v-model:value="addLinkForm.tenantId"
              :maxlength="20"
              placeholder="如 100001"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="机构内儿童ID" required>
            <Input
              v-model:value="addLinkForm.childId"
              :maxlength="20"
              placeholder="focus_child.id"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="挂接来源" required>
            <Select
              v-model:value="addLinkForm.sourceType"
              :options="[
                { label: '筛查', value: '1' },
                { label: '机构建档', value: '2' },
                { label: '学校', value: '3' },
              ]"
            />
          </FormItem>
          <FormItem class="base-col-span-full" label="备注">
            <Textarea
              v-model:value="addLinkForm.remark"
              :maxlength="500"
              placeholder="可选，最多 500 字"
              :rows="2"
              show-count
            />
          </FormItem>
        </div>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.gi-card {
  padding: 16px;
  margin-bottom: 16px;
  background: #fff;
  border: 1px solid #e8ebf0;
  border-radius: 10px;
}

.gi-card__header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 12px;
}

.gi-card__title {
  margin-bottom: 12px;
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
}
</style>