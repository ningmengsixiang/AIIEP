<script lang="ts" setup>
import type {
  FocusThresholdForm,
  FocusThresholdVersion,
} from '#/api/focus/config';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Empty,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  addFocusThresholdApi,
  calibrateFocusThresholdApi,
  getFocusThresholdListApi,
} from '#/api/focus/config';

defineOptions({ name: 'FocusConfigThreshold' });

interface ThresholdFormState {
  rulesJson: string;
  status: string;
  versionCode: string;
  versionName: string;
}

const STATUS_OPTIONS = [
  { label: '正常', value: '0' },
  { label: '停用', value: '1' },
];
const VERSION_CODE_PATTERN = /^[A-Za-z0-9._-]+$/;
const RULES_PLACEHOLDER =
  '{"bands":[],"weights":{},"thresholds":{},"calibrated":false}';
const DEFAULT_RULES =
  '{\n  "bands": [\n    { "name": "需支持", "max": 40 },\n    { "name": "发展中", "max": 70 },\n    { "name": "较稳定", "max": 100 }\n  ],\n  "weights": {},\n  "thresholds": {},\n  "calibrated": false\n}';

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:config:threshold:add'));
const canCalibrate = computed(() =>
  hasPerm('focus:config:threshold:calibrate'),
);

const loading = ref(false);
const errorMsg = ref('');
const thresholds = ref<FocusThresholdVersion[]>([]);

const calibratedCount = computed(
  () => thresholds.value.filter((item) => item.calibrated === '1').length,
);
const pendingCount = computed(
  () => thresholds.value.filter((item) => item.calibrated !== '1').length,
);

async function loadThresholds() {
  loading.value = true;
  errorMsg.value = '';
  try {
    thresholds.value = await getFocusThresholdListApi();
  } catch {
    errorMsg.value = '阈值版本加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

function prettyJson(text?: string) {
  if (!text) {
    return '—';
  }
  try {
    return JSON.stringify(JSON.parse(text), null, 2);
  } catch {
    return text;
  }
}

/* ===== 新建阈值版本 ===== */
const createOpen = ref(false);
const createSubmitting = ref(false);
const formState = reactive<ThresholdFormState>({
  rulesJson: DEFAULT_RULES,
  status: '0',
  versionCode: '',
  versionName: '',
});

function openCreate() {
  if (!canAdd.value) {
    return;
  }
  formState.versionCode = '';
  formState.versionName = '';
  formState.status = '0';
  formState.rulesJson = DEFAULT_RULES;
  createOpen.value = true;
}

async function submitCreate() {
  const code = formState.versionCode.trim();
  const name = formState.versionName.trim();
  const rulesText = formState.rulesJson.trim();
  if (!code) {
    message.warning('请填写版本编码');
    return;
  }
  if (!VERSION_CODE_PATTERN.test(code)) {
    message.warning('版本编码仅支持字母、数字、点、连字符与下划线');
    return;
  }
  if (!rulesText) {
    message.warning('请填写阈值规则 JSON');
    return;
  }
  let parsed: unknown;
  try {
    parsed = JSON.parse(rulesText);
  } catch {
    message.warning('阈值规则须为合法 JSON 对象');
    return;
  }
  if (parsed === null || typeof parsed !== 'object' || Array.isArray(parsed)) {
    message.warning('阈值规则须为 JSON 对象（不能是数组或标量）');
    return;
  }
  const payload: FocusThresholdForm = {
    rulesJson: rulesText,
    status: formState.status,
    versionCode: code,
    versionName: name || undefined,
  };
  createSubmitting.value = true;
  try {
    await addFocusThresholdApi(payload);
    message.success('阈值版本已创建，当前为待专业校准');
    createOpen.value = false;
    await loadThresholds();
  } finally {
    createSubmitting.value = false;
  }
}

/* ===== 标记校准 ===== */
function calibrate(row: FocusThresholdVersion) {
  if (!canCalibrate.value || row.calibrated === '1') {
    return;
  }
  Modal.confirm({
    content:
      '确认该阈值版本已由专业人员校准？标记后规则用于评估计分与分级，并写入校准审计记录（不可在页面撤销）。',
    okText: '确认校准',
    cancelText: '取消',
    onOk: async () => {
      await calibrateFocusThresholdApi(row.id);
      message.success(`阈值版本 ${row.versionCode} 已标记为已校准`);
      await loadThresholds();
    },
    title: '标记阈值版本已校准',
  });
}

onMounted(loadThresholds);
</script>

<template>
  <BasePage>
    <div class="thr-page">
      <div class="thr-hero">
        <div class="thr-hero__main">
          <div class="thr-hero__title">阈值版本与校准</div>
          <div class="thr-hero__desc">
            维护评估计分的权重、分档与阈值 JSON 版本（F3.9 /
            F12.2）；新建版本默认「待专业校准」，校准前不产生分级结论。
          </div>
          <div class="thr-hero__stats">
            <BaseStatusTag
              :text="`共 ${thresholds.length} 个版本`"
              tone="blue"
            />
            <BaseStatusTag :text="`待专业校准 ${pendingCount}`" tone="orange" />
            <BaseStatusTag :text="`已校准 ${calibratedCount}`" tone="green" />
          </div>
        </div>
        <div class="thr-hero__side">
          <Button :loading="loading" @click="loadThresholds">刷新</Button>
          <Button v-if="canAdd" type="primary" @click="openCreate">
            新建阈值版本
          </Button>
        </div>
      </div>

      <Alert
        message="新建阈值版本一律为「未校准（calibrated=0）」；标记已校准会同步 rules_json.calibrated=true 并记录 config / calibrate 审计。请由专业人员完成校准后再使用该版本分级。"
        show-icon
        type="warning"
      />

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadThresholds">重试</Button>
        </template>
      </Alert>

      <Spin :spinning="loading">
        <div v-if="thresholds.length > 0" class="thr-list">
          <section v-for="item in thresholds" :key="item.id" class="thr-card">
            <header class="thr-card__head">
              <div class="thr-card__main">
                <div class="thr-card__meta">
                  <span class="thr-code">{{ item.versionCode }}</span>
                  <h3 class="thr-title">
                    {{ item.versionName || '未命名阈值版本' }}
                  </h3>
                  <BaseStatusTag
                    :text="item.calibrated === '1' ? '已校准' : '待专业校准'"
                    :tone="item.calibrated === '1' ? 'green' : 'orange'"
                  />
                  <BaseStatusTag
                    :text="item.status === '1' ? '停用' : '正常'"
                    :tone="item.status === '1' ? 'orange' : 'green'"
                  />
                </div>
                <span class="thr-time">
                  创建时间：{{ item.createTime || '—' }}
                </span>
              </div>
              <div class="thr-actions">
                <Button
                  v-if="item.calibrated !== '1' && canCalibrate"
                  size="small"
                  type="primary"
                  @click="calibrate(item)"
                >
                  标记已校准
                </Button>
                <span v-else-if="item.calibrated === '1'" class="thr-hint">
                  已由专业人员校准
                </span>
                <span v-else class="thr-hint">无校准权限</span>
              </div>
            </header>
            <pre class="base-code-block">{{ prettyJson(item.rulesJson) }}</pre>
          </section>
        </div>
        <div v-else class="thr-empty">
          <Empty
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            description="暂无阈值版本，点击「新建阈值版本」创建"
          />
        </div>
      </Spin>
    </div>

    <!-- 新建阈值版本 -->
    <Modal
      v-model:open="createOpen"
      :confirm-loading="createSubmitting"
      ok-text="创建未校准版本"
      title="新建阈值版本"
      width="680px"
      @ok="submitCreate"
    >
      <Alert
        class="mb-3"
        message="新建版本固定为「待专业校准」，不能直接设为已校准；创建后请在列表中使用「标记已校准」。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="版本编码" required>
            <Input
              v-model:value="formState.versionCode"
              :maxlength="20"
              placeholder="如 v2 或 2026.1"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="版本名称">
            <Input
              v-model:value="formState.versionName"
              :maxlength="100"
              placeholder="可选，如 2026 校准版"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="状态">
            <Select
              v-model:value="formState.status"
              :options="STATUS_OPTIONS"
            />
          </FormItem>
        </div>
        <FormItem label="阈值规则（JSON 对象）" required>
          <Textarea
            v-model:value="formState.rulesJson"
            :maxlength="10000"
            :placeholder="RULES_PLACEHOLDER"
            :rows="12"
            show-count
          />
        </FormItem>
        <div class="thr-form-hint">
          建议包含
          bands（分档）、weights（维度权重）、thresholds（判定阈值）；calibrated
          由系统维护为 false，标记校准后自动更新为 true。
        </div>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.thr-page {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-5);
}

.thr-hero {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--base-space-5);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-xl);
}

.thr-hero__main {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.thr-hero__title {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.thr-hero__desc {
  font-size: 13px;
  color: var(--base-muted);
}

.thr-hero__stats {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.thr-hero__side {
  display: flex;
  gap: var(--base-space-3);
  align-items: center;
}

.thr-list {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.thr-card {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.thr-card__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: flex-start;
  justify-content: space-between;
}

.thr-card__main {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
  min-width: 0;
}

.thr-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.thr-code {
  padding: 2px 8px;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 12px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: var(--base-radius-sm);
}

.thr-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.thr-time {
  font-size: 12px;
  color: var(--base-muted);
}

.thr-actions {
  display: flex;
  gap: var(--base-space-2);
  align-items: center;
}

.thr-hint {
  font-size: 12px;
  color: var(--base-muted);
}

.thr-empty {
  padding: var(--base-space-5);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.thr-form-hint {
  font-size: 12px;
  line-height: 1.6;
  color: var(--base-muted);
}
</style>
