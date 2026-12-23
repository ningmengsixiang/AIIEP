<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { FocusDtxScene } from '#/api/focus/dtxScene';

import { computed, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Checkbox,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import {
  approveFocusDtxSceneApi,
  createFocusDtxSceneApi,
  getFocusDtxSceneDetailApi,
  getFocusDtxSceneListApi,
  newVersionFocusDtxSceneApi,
  offlineFocusDtxSceneApi,
  submitFocusDtxSceneApi,
  updateFocusDtxSceneApi,
} from '#/api/focus/dtxScene';

defineOptions({ name: 'FocusDtxSceneList' });

const STATUS_OPTIONS = [
  { label: '草稿', value: '0' },
  { label: '待审', value: '1' },
  { label: '已上架', value: '2' },
  { label: '已下架', value: '3' },
];
const TYPE_OPTIONS = [
  { label: 'VR社交情景', value: '1' },
  { label: '互动游戏化', value: '2' },
  { label: '大模型对话', value: '3' },
];
const CARRIER_OPTIONS = [
  { label: 'WebXR', value: '1' },
  { label: '桌面降级', value: '2' },
  { label: '平板', value: '3' },
];
const STATUS_TONE: Record<string, BaseTone> = { '0': 'amber', '1': 'blue', '2': 'green', '3': 'red' };

const DEFAULT_SCRIPT = JSON.stringify(
  {
    nodes: [{ id: 'start', title: '开始', prompt: '和 NPC 打招呼并轮流完成挑战' }],
    dialogs: [
      {
        intent: 'greet',
        reply: '你好呀，{name}！我们一起完成今天的练习吧。',
        emotionBranches: { happy: '你看起来很有精神！', anxious: '慢慢来，我会等你。', angry: '我们先深呼吸一下。' },
        safetyFallback: '我们先休息一下，老师会来陪你。',
      },
    ],
  },
  null,
  2,
);

const tableRef = ref<any>();
const modalOpen = ref(false);
const modalMode = ref<'create' | 'edit'>('create');
const editingId = ref<number | string>();
const offlineOpen = ref(false);
const offlineTarget = ref<FocusDtxScene>();
const offlineReason = ref('');
const saving = ref(false);

const form = reactive({
  sceneCode: '',
  name: '',
  versionNo: 'v1',
  sceneType: '1',
  carrier: '1',
  ageRange: '3-10',
  durationMin: 15,
  completionRule: '',
  scriptText: DEFAULT_SCRIPT,
  voicePrompt: true,
  iconPrompt: true,
  noCountdown: true,
  pauseAllowed: true,
});

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    { component: 'Input', componentProps: { 'data-testid': 'dtx-scene-keyword', placeholder: '场景编码 / 名称' }, fieldName: 'keyword', label: '关键字' },
    { component: 'Select', componentProps: { allowClear: true, options: STATUS_OPTIONS, placeholder: '全部状态' }, fieldName: 'status', label: '状态' },
    { component: 'Select', componentProps: { allowClear: true, options: TYPE_OPTIONS, placeholder: '全部类型' }, fieldName: 'sceneType', label: '场景类型' },
    { component: 'Select', componentProps: { allowClear: true, options: CARRIER_OPTIONS, placeholder: '全部载体' }, fieldName: 'carrier', label: '载体' },
  ],
  submitOnEnter: true,
}));

const gridOptions = computed<VxeTableGridOptions>(() => ({
  columns: [
    { title: '序号', type: 'seq', width: 50 },
    { field: 'sceneCode', title: '场景编码', width: 124 },
    { field: 'name', title: '场景名称', width: 128 },
    { field: 'versionNo', title: '版本', width: 72 },
    { field: 'sceneTypeLabel', title: '类型', width: 112 },
    { field: 'carrierLabel', title: '载体', width: 88 },
    { field: 'ageRange', title: '适用年龄', width: 88 },
    { field: 'status', slots: { default: 'status' }, title: '状态', width: 82 },
    { field: 'accessibilityReady', slots: { default: 'acc' }, title: '无障碍', width: 82 },
    { field: 'sensitivityVersion', title: '敏感词版本', width: 94 },
    { field: 'completionRule', title: '完成条件', minWidth: 200, showOverflow: 'tooltip' },
    { field: 'actions', fixed: 'right', slots: { default: 'action' }, title: '操作', width: 280 },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: { query: async ({ page }, formValues) => await getFocusDtxSceneListApi(page, formValues ?? {}) },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
}));

function resetForm() {
  form.sceneCode = '';
  form.name = '';
  form.versionNo = 'v1';
  form.sceneType = '1';
  form.carrier = '1';
  form.ageRange = '3-10';
  form.durationMin = 15;
  form.completionRule = '';
  form.scriptText = DEFAULT_SCRIPT;
  form.voicePrompt = true;
  form.iconPrompt = true;
  form.noCountdown = true;
  form.pauseAllowed = true;
}

function openCreate() {
  modalMode.value = 'create';
  editingId.value = undefined;
  resetForm();
  modalOpen.value = true;
}

async function openEdit(row: FocusDtxScene) {
  const d = await getFocusDtxSceneDetailApi(row.id);
  modalMode.value = 'edit';
  editingId.value = row.id;
  form.sceneCode = d.sceneCode ?? '';
  form.name = d.name ?? '';
  form.versionNo = d.versionNo ?? 'v1';
  form.sceneType = d.sceneType ?? '1';
  form.carrier = d.carrier ?? '1';
  form.ageRange = d.ageRange ?? '3-10';
  form.durationMin = d.durationMin ?? 15;
  form.completionRule = d.completionRule ?? '';
  form.scriptText = JSON.stringify(d.scriptJson ?? JSON.parse(DEFAULT_SCRIPT), null, 2);
  form.voicePrompt = d.accessibilityJson?.voicePrompt ?? true;
  form.iconPrompt = d.accessibilityJson?.iconPrompt ?? true;
  form.noCountdown = d.accessibilityJson?.noCountdown ?? true;
  form.pauseAllowed = d.accessibilityJson?.pauseAllowed ?? true;
  modalOpen.value = true;
}

function buildPayload() {
  let scriptJson: any;
  try {
    scriptJson = JSON.parse(form.scriptText);
  } catch {
    message.error('场景脚本 JSON 格式不合法');
    throw new Error('bad script');
  }
  return {
    sceneCode: form.sceneCode.trim(),
    name: form.name.trim(),
    versionNo: form.versionNo.trim(),
    sceneType: form.sceneType,
    carrier: form.carrier,
    ageRange: form.ageRange,
    durationMin: form.durationMin,
    completionRule: form.completionRule,
    scriptJson,
    targetSkillsJson: ['轮流等待', '共同注意', '按序完成'],
    difficultyJson: { level: 1, maxLevel: 4, adaptive: true },
    assetsLicenseJson: { license: 'AI-IEP 原创课程素材', commercialUse: false },
    accessibilityJson: {
      voicePrompt: form.voicePrompt,
      iconPrompt: form.iconPrompt,
      noCountdown: form.noCountdown,
      pauseAllowed: form.pauseAllowed,
    },
    sensitivityVersion: 'v1',
  };
}

async function submitForm() {
  if (!form.name.trim() || !form.sceneCode.trim()) {
    message.warning('请填写场景编码与名称');
    return;
  }
  saving.value = true;
  try {
    const payload = buildPayload();
    if (modalMode.value === 'create') {
      await createFocusDtxSceneApi(payload);
      message.success('场景草稿已创建');
    } else {
      await updateFocusDtxSceneApi(editingId.value!, payload);
      message.success('场景已保存为草稿');
    }
    modalOpen.value = false;
    tableRef.value?.gridApi?.query?.();
  } catch (error: any) {
    if (error?.message !== 'bad script') message.error(error?.message || '保存失败');
  } finally {
    saving.value = false;
  }
}

async function doSubmit(row: FocusDtxScene) {
  await submitFocusDtxSceneApi(row.id);
  message.success('已提交审核');
  tableRef.value?.gridApi?.query?.();
}
async function doApprove(row: FocusDtxScene) {
  try {
    await approveFocusDtxSceneApi(row.id, '合规审查通过');
    message.success('审核上架成功');
    tableRef.value?.gridApi?.query?.();
  } catch (error: any) {
    message.error(error?.message || '审核失败');
  }
}
function openOffline(row: FocusDtxScene) {
  offlineTarget.value = row;
  offlineReason.value = '';
  offlineOpen.value = true;
}
async function doOffline() {
  if (!offlineTarget.value) return;
  await offlineFocusDtxSceneApi(offlineTarget.value.id, offlineReason.value.trim() || undefined);
  message.success('场景已下架');
  offlineOpen.value = false;
  tableRef.value?.gridApi?.query?.();
}
async function doNewVersion(row: FocusDtxScene) {
  try {
    const created = await newVersionFocusDtxSceneApi(row.id);
    message.success(`已创建新版本 ${created.versionNo ?? ''} 草稿`);
    tableRef.value?.gridApi?.query?.();
  } catch (error: any) {
    message.error(error?.message || '创建新版本失败');
  }
}
function preview(row: FocusDtxScene) {
  const base = (import.meta.env.VITE_CHILD_APP_URL as string) || 'http://127.0.0.1:5780';
  window.open(`${base}/dtx?scene=${encodeURIComponent(row.sceneCode || '')}`, '_blank');
}
</script>

<template>
  <BaseSearchTablePage ref="tableRef" :form-options="formOptions" :grid-options="gridOptions">
    <template #actions>
      <div class="flex items-center gap-3">
        <Button type="primary" data-testid="dtx-scene-create" @click="openCreate">新建场景</Button>
        <span class="text-xs text-gray-500">数字疗法场景库 · 审核人≠创建人 · 上架后仅可新建版本</span>
      </div>
    </template>
    <template #status="{ row }">
      <BaseStatusTag :text="row.statusLabel || row.status" :tone="STATUS_TONE[row.status ?? ''] ?? 'blue'" />
    </template>
    <template #acc="{ row }">
      <BaseStatusTag :text="row.accessibilityReady ? '四项齐全' : '待完善'" :tone="row.accessibilityReady ? 'green' : 'amber'" />
    </template>
    <template #action="{ row }">
      <div class="flex flex-wrap gap-1">
        <Button v-if="row.canEdit !== false && ['0', '1', '3'].includes(row.status)" type="link" size="small" :data-testid="`dtx-scene-edit-${row.sceneCode}`" @click="openEdit(row)">编辑</Button>
        <Button v-if="['0', '3'].includes(row.status) && row.canSubmit !== false" type="link" size="small" :data-testid="`dtx-scene-submit-${row.sceneCode}`" @click="doSubmit(row)">提交</Button>
        <Button v-if="row.status === '1'" type="link" size="small" :data-testid="`dtx-scene-approve-${row.sceneCode}`" @click="doApprove(row)">审核</Button>
        <Button v-if="row.status === '2'" type="link" size="small" :data-testid="`dtx-scene-offline-${row.sceneCode}`" @click="openOffline(row)">下架</Button>
        <Button v-if="['1', '2', '3'].includes(row.status)" type="link" size="small" :data-testid="`dtx-scene-newver-${row.sceneCode}`" @click="doNewVersion(row)">新版本</Button>
        <Button v-if="['2', '3'].includes(row.status)" type="link" size="small" :data-testid="`dtx-scene-preview-${row.sceneCode}`" @click="preview(row)">预览</Button>
      </div>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    :ok-text="modalMode === 'create' ? '保存草稿' : '保存草稿'"
    :title="modalMode === 'create' ? '新建数字疗法场景' : '编辑场景'"
    width="760px"
    @ok="submitForm"
  >
    <div class="grid grid-cols-2 gap-3" data-testid="dtx-scene-form">
      <div>
        <div class="mb-1 text-xs text-gray-500">场景编码</div>
        <Input v-model:value="form.sceneCode" :disabled="modalMode === 'edit'" data-testid="dtx-scene-code" placeholder="如 DTX-VR-004" />
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">场景名称</div>
        <Input v-model:value="form.name" data-testid="dtx-scene-name" placeholder="场景名称" />
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">版本号</div>
        <Input v-model:value="form.versionNo" :disabled="modalMode === 'edit'" data-testid="dtx-scene-version" placeholder="v1" />
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">场景类型</div>
        <Select v-model:value="form.sceneType" :options="TYPE_OPTIONS" class="w-full" />
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">载体</div>
        <Select v-model:value="form.carrier" :options="CARRIER_OPTIONS" class="w-full" />
      </div>
      <div>
        <div class="mb-1 text-xs text-gray-500">适用年龄 / 建议时长（分钟）</div>
        <div class="flex gap-2">
          <Input v-model:value="form.ageRange" placeholder="3-10" />
          <InputNumber v-model:value="form.durationMin" :min="5" :max="30" />
        </div>
      </div>
      <div class="col-span-2">
        <div class="mb-1 text-xs text-gray-500">完成条件</div>
        <Input v-model:value="form.completionRule" data-testid="dtx-scene-rule" placeholder="完成规则说明" />
      </div>
      <div class="col-span-2">
        <div class="mb-1 text-xs text-gray-500">无障碍四项（必须齐全，且无倒计时）</div>
        <div class="flex gap-5 rounded border border-gray-200 p-2">
          <Checkbox v-model:checked="form.voicePrompt">语音提示</Checkbox>
          <Checkbox v-model:checked="form.iconPrompt">图标提示</Checkbox>
          <Checkbox v-model:checked="form.noCountdown">无倒计时</Checkbox>
          <Checkbox v-model:checked="form.pauseAllowed">可暂停</Checkbox>
        </div>
      </div>
      <div class="col-span-2">
        <div class="mb-1 text-xs text-gray-500">场景脚本与对话模板 JSON（nodes + dialogs）</div>
        <Textarea v-model:value="form.scriptText" :rows="8" data-testid="dtx-scene-script" />
      </div>
    </div>
  </Modal>

  <Modal v-model:open="offlineOpen" title="下架场景" ok-text="确认下架" @ok="doOffline">
    <div class="mb-1 text-xs text-gray-500">下架原因（可选）</div>
    <Textarea v-model:value="offlineReason" :rows="3" data-testid="dtx-scene-offline-reason" placeholder="请填写下架原因" />
  </Modal>
</template>
