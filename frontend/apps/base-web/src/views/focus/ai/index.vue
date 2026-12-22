<script lang="ts" setup>
import type {
  FocusAiConfig,
  FocusAiPlanSuggest,
  FocusAiQa,
  FocusAiReportSuggest,
} from '#/api/focus/ai';
import type { FocusChild } from '#/api/focus/child';
import type { FocusReport } from '#/api/focus/report';

import { computed, onMounted, ref, watch } from 'vue';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Empty,
  message,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  adoptFocusAiLogApi,
  askFocusAiQaApi,
  getFocusAiConfigApi,
  getFocusAiPlanSuggestApi,
  getFocusAiReportSuggestApi,
} from '#/api/focus/ai';
import { getFocusChildListApi } from '#/api/focus/child';
import { getFocusReportListApi } from '#/api/focus/report';

defineOptions({ name: 'FocusAiAssist' });

type Mode = 'plan' | 'qa' | 'report';

const MODES: { hint: string; key: Mode; label: string }[] = [
  {
    key: 'plan',
    label: '计划目标建议',
    hint: '基于最近评估生成 IEP 目标建议（仅建议）',
  },
  {
    key: 'report',
    label: '报告解读建议',
    hint: '基于已签发报告快照生成解读建议（仅建议）',
  },
  { key: 'qa', label: '政策问答', hint: '基于内置政策知识库回答，带出处引用' },
];

const loadingConfig = ref(true);
const config = ref<FocusAiConfig>({ enabled: false });
const children = ref<FocusChild[]>([]);
const reports = ref<FocusReport[]>([]);
const mode = ref<Mode>('plan');
const adoptedIds = ref<Set<string>>(new Set());

const childId = ref<string | undefined>();
const reportId = ref<string | undefined>();
const question = ref('');

const childOptions = computed(() =>
  children.value.map((c) => ({
    label: `${c.name ?? '未命名'}${c.childNo ? ` · ${c.childNo}` : ''}`,
    value: String(c.id),
  })),
);
const childReports = computed(() =>
  reports.value.filter(
    (r) => !childId.value || String(r.childId) === childId.value,
  ),
);
const reportOptions = computed(() =>
  childReports.value.map((r) => ({
    label: `${r.reportNo || '-'} · ${r.childName || ''} · ${r.reportType || ''}`,
    value: String(r.id),
  })),
);

const planLoading = ref(false);
const planResult = ref<FocusAiPlanSuggest>();
const reportLoading = ref(false);
const reportResult = ref<FocusAiReportSuggest>();
const qaLoading = ref(false);
const qaResult = ref<FocusAiQa>();

watch(childId, () => {
  reportId.value = undefined;
  reportResult.value = undefined;
  planResult.value = undefined;
});

async function loadBase() {
  loadingConfig.value = true;
  try {
    const [cfg, childRes, reportRes] = await Promise.all([
      getFocusAiConfigApi().catch(() => ({ enabled: false })),
      getFocusChildListApi({ currentPage: 1, pageSize: 300 }, {}).catch(() => ({
        items: [],
        total: 0,
      })),
      getFocusReportListApi(
        { currentPage: 1, pageSize: 200 },
        { status: '2' },
      ).catch(() => ({ items: [], total: 0 })),
    ]);
    config.value = cfg;
    children.value = childRes.items ?? [];
    reports.value = reportRes.items ?? [];
  } finally {
    loadingConfig.value = false;
  }
}

async function generatePlan() {
  if (!childId.value) {
    message.warning('请先选择儿童');
    return;
  }
  planLoading.value = true;
  try {
    planResult.value = await getFocusAiPlanSuggestApi({
      childId: Number(childId.value),
    });
    message.success('计划建议已生成，已写入 AI 使用记录');
  } finally {
    planLoading.value = false;
  }
}

async function generateReport() {
  if (!childId.value && !reportId.value) {
    message.warning('请选择儿童或已签发报告');
    return;
  }
  reportLoading.value = true;
  try {
    reportResult.value = await getFocusAiReportSuggestApi({
      childId: childId.value ? Number(childId.value) : undefined,
      reportId: reportId.value ? Number(reportId.value) : undefined,
    });
    message.success('报告解读建议已生成，已写入 AI 使用记录');
  } finally {
    reportLoading.value = false;
  }
}

async function askQa() {
  const q = question.value.trim();
  if (q.length < 2) {
    message.warning('请输入政策问题');
    return;
  }
  qaLoading.value = true;
  try {
    qaResult.value = await askFocusAiQaApi(q);
  } finally {
    qaLoading.value = false;
  }
}

async function adopt(logId?: number | string) {
  if (!logId) {
    return;
  }
  await adoptFocusAiLogApi(logId);
  const next = new Set(adoptedIds.value);
  next.add(String(logId));
  adoptedIds.value = next;
  message.success('已标记采纳（仅留痕，不会自动写入正式目标或报告）');
}

function isAdopted(logId?: number | string) {
  return !!logId && adoptedIds.value.has(String(logId));
}

onMounted(loadBase);
</script>

<template>
  <BasePage>
    <template #extra>
      <BaseStatusTag
        :text="config.enabled ? 'AI 辅助已开启' : 'AI 辅助未开启'"
        :tone="config.enabled ? 'green' : 'orange'"
      />
    </template>

    <Spin :spinning="loadingConfig">
      <div class="ai-page">
        <div class="ai-hero">
          <div>
            <div class="ai-hero__title">AI 辅助（P1）</div>
            <div class="ai-hero__sub">
              本地规则模型 {{ config.modelVersion || '-' }} · 知识库
              {{ config.kbVersion || '-' }} ·
              <BaseStatusTag text="AI 生成" tone="purple" />
              所有输出仅作建议，必须由专业人员确认后手动采用
            </div>
          </div>
          <BaseStatusTag
            :text="config.enabled ? '总开关：已开启' : '总开关：已关闭'"
            :tone="config.enabled ? 'green' : 'red'"
          />
        </div>

        <Alert
          v-if="!config.enabled"
          message="AI 辅助总开关未开启"
          description="当前租户参数 focus.ai.enabled=false，计划建议 / 报告解读 / 政策问答均不可调用；请联系机构管理员在系统参数中开启后再使用。"
          show-icon
          type="warning"
        />
        <Alert
          v-else
          :message="`合规提示：${config.notice || 'AI 输出仅作辅助参考，不构成诊断或治疗建议'}`"
          :description="
            config.qaNotice || '政策问答基于内置知识库，不编造无出处内容'
          "
          show-icon
          type="info"
        />

        <div class="ai-modes">
          <button
            v-for="item in MODES"
            :key="item.key"
            class="ai-mode"
            :class="[{ 'ai-mode--active': mode === item.key }]"
            type="button"
            @click="mode = item.key"
          >
            <span class="ai-mode__label">{{ item.label }}</span>
            <span class="ai-mode__hint">{{ item.hint }}</span>
          </button>
        </div>

        <!-- 计划建议 -->
        <div v-if="mode === 'plan'" class="ai-panel">
          <div class="ai-panel__title">生成 IEP 计划目标建议</div>
          <div class="ai-form-row">
            <Select
              v-model:value="childId"
              :options="childOptions"
              class="ai-select"
              option-filter-prop="label"
              placeholder="选择儿童"
              show-search
            />
            <Button
              :disabled="!config.enabled"
              :loading="planLoading"
              type="primary"
              @click="generatePlan"
            >
              生成计划建议
            </Button>
          </div>
          <Empty
            v-if="!planResult"
            description="选择儿童后生成目标建议；仅展示建议，不会写入正式 IEP 目标"
          />
          <div v-else class="ai-result">
            <div class="ai-result__meta">
              <BaseStatusTag text="AI 生成" tone="purple" />
              <span>{{ planResult.sceneLabel }}</span>
              <span>模型：{{ planResult.modelVersion }}</span>
              <span>记录 #{{ planResult.logId }}</span>
              <span>输入摘要：{{ planResult.inputDigest }}</span>
              <Button
                :disabled="isAdopted(planResult.logId)"
                size="small"
                @click="adopt(planResult.logId)"
              >
                {{ isAdopted(planResult.logId) ? '已采纳' : '标记采纳' }}
              </Button>
            </div>
            <Alert
              :message="
                planResult.notice || 'AI 建议仅作参考，需人工确认后录入正式目标'
              "
              show-icon
              type="warning"
            />
            <div class="ai-child-line">
              {{ planResult.childName || '-' }} · 评估
              {{ planResult.assessmentNo || '-' }}（{{
                planResult.assessmentDate || '-'
              }}）·
              {{ planResult.assessmentSummary || '-' }}
            </div>
            <Empty
              v-if="(planResult.suggestions ?? []).length === 0"
              description="暂无可生成的建议（需儿童存在已完成评估与目标库配置）"
            />
            <div v-else class="ai-cards">
              <div
                v-for="(s, idx) in planResult.suggestions"
                :key="idx"
                class="ai-card"
              >
                <div class="ai-card__head">
                  <span class="ai-card__index">{{ idx + 1 }}</span>
                  <BaseStatusTag
                    :text="s.dimensionName || s.dimensionCode || '能力维度'"
                    tone="blue"
                  />
                  <BaseStatusTag text="AI 建议" tone="purple" />
                </div>
                <div class="ai-card__desc">{{ s.goalDesc }}</div>
                <div class="ai-card__row">
                  <span>基线提示：{{ s.baselineHint || '-' }}</span>
                  <span>目标提示：{{ s.targetHint || '-' }}</span>
                </div>
                <div class="ai-card__row">
                  <span>测量方式：{{ s.measureMethod || '-' }}</span>
                  <span>频率：{{ s.measureFreq || '-' }}</span>
                </div>
                <div class="ai-card__reason">{{ s.rationale }}</div>
              </div>
            </div>
            <div class="ai-disclaimer">{{ planResult.disclaimer }}</div>
          </div>
        </div>

        <!-- 报告解读 -->
        <div v-if="mode === 'report'" class="ai-panel">
          <div class="ai-panel__title">生成已签发报告解读建议</div>
          <div class="ai-form-row">
            <Select
              v-model:value="childId"
              :options="childOptions"
              class="ai-select"
              option-filter-prop="label"
              placeholder="选择儿童"
              show-search
            />
            <Select
              v-model:value="reportId"
              :options="reportOptions"
              class="ai-select"
              allow-clear
              option-filter-prop="label"
              placeholder="选择已签发报告（可选）"
              show-search
            />
            <Button
              :disabled="!config.enabled"
              :loading="reportLoading"
              type="primary"
              @click="generateReport"
            >
              生成解读建议
            </Button>
          </div>
          <Empty
            v-if="!reportResult"
            description="选择儿童或已签发报告后生成解读建议"
          />
          <div v-else class="ai-result">
            <div class="ai-result__meta">
              <BaseStatusTag text="AI 生成" tone="purple" />
              <span>{{ reportResult.sceneLabel }}</span>
              <span>模型：{{ reportResult.modelVersion }}</span>
              <span>记录 #{{ reportResult.logId }}</span>
              <span>报告：{{ reportResult.reportNo || '-' }}</span>
              <Button
                :disabled="isAdopted(reportResult.logId)"
                size="small"
                @click="adopt(reportResult.logId)"
              >
                {{ isAdopted(reportResult.logId) ? '已采纳' : '标记采纳' }}
              </Button>
            </div>
            <Alert
              :message="
                reportResult.notice ||
                'AI 解读仅作参考，正式报告结论需专业人员确认'
              "
              show-icon
              type="warning"
            />
            <div class="ai-block">
              <div class="ai-block__title">解读</div>
              <div class="ai-block__text">
                {{ reportResult.interpretation || '-' }}
              </div>
            </div>
            <div class="ai-block">
              <div class="ai-block__title">建议</div>
              <ul class="ai-list">
                <li v-for="(s, i) in reportResult.suggestions ?? []" :key="i">
                  {{ s }}
                </li>
              </ul>
            </div>
            <div class="ai-block">
              <div class="ai-block__title">注意事项</div>
              <ul class="ai-list">
                <li v-for="(s, i) in reportResult.cautions ?? []" :key="i">
                  {{ s }}
                </li>
              </ul>
            </div>
            <div class="ai-disclaimer">{{ reportResult.disclaimer }}</div>
          </div>
        </div>

        <!-- 政策问答 -->
        <div v-if="mode === 'qa'" class="ai-panel">
          <div class="ai-panel__title">康复救助政策问答</div>
          <div class="ai-qa-row">
            <Textarea
              v-model:value="question"
              :rows="2"
              placeholder="例如：0-6岁孤独症儿童康复救助政策依据是什么？"
            />
            <Button
              :disabled="!config.enabled"
              :loading="qaLoading"
              type="primary"
              @click="askQa"
            >
              提问
            </Button>
          </div>
          <Empty
            v-if="!qaResult"
            description="输入问题后提问；无知识库依据时会明确提示不编造"
          />
          <div v-else class="ai-result">
            <div class="ai-result__meta">
              <BaseStatusTag text="AI 生成" tone="purple" />
              <BaseStatusTag
                :text="
                  qaResult.grounded ? '有知识库依据' : '无匹配依据（不编造）'
                "
                :tone="qaResult.grounded ? 'green' : 'orange'"
              />
              <span>模型：{{ qaResult.modelVersion }}</span>
              <span>记录 #{{ qaResult.logId }}</span>
            </div>
            <div class="ai-block">
              <div class="ai-block__title">问题</div>
              <div class="ai-block__text">{{ qaResult.question }}</div>
            </div>
            <div class="ai-block">
              <div class="ai-block__title">回答</div>
              <div class="ai-block__text">{{ qaResult.answer }}</div>
            </div>
            <div v-if="(qaResult.citations ?? []).length > 0" class="ai-block">
              <div class="ai-block__title">出处引用</div>
              <div
                v-for="(c, i) in qaResult.citations"
                :key="i"
                class="ai-citation"
              >
                <div class="ai-citation__title">
                  [{{ i + 1 }}] {{ c.title }} · {{ c.clause }}
                </div>
                <div class="ai-citation__excerpt">{{ c.excerpt }}</div>
              </div>
            </div>
            <div class="ai-disclaimer">{{ qaResult.notice }}</div>
          </div>
        </div>
      </div>
    </Spin>
  </BasePage>
</template>

<style scoped>
.ai-page {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.ai-hero {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  padding: 16px 20px;
  background: #f9f0ff;
  border: 1px solid #efdbff;
  border-radius: 12px;
}

.ai-hero__title {
  font-size: 18px;
  font-weight: 600;
}

.ai-hero__sub {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
  margin-top: 4px;
  font-size: 13px;
  color: #667085;
}

.ai-modes {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 10px;
}

.ai-mode {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e5e7eb;
  border-radius: 10px;
  transition: all 0.2s;
}

.ai-mode--active {
  background: #f0f5ff;
  border-color: #1677ff;
  box-shadow: 0 0 0 2px rgb(22 119 255 / 10%);
}

.ai-mode__label {
  font-size: 14px;
  font-weight: 600;
}

.ai-mode__hint {
  font-size: 12px;
  color: #8c8c8c;
}

.ai-panel {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
  background: #fff;
  border: 1px solid #eceff5;
  border-radius: 10px;
}

.ai-panel__title {
  font-size: 15px;
  font-weight: 600;
}

.ai-form-row {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  align-items: center;
}

.ai-qa-row {
  display: flex;
  gap: 10px;
  align-items: flex-start;
}

.ai-select {
  width: 280px;
}

.ai-result {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.ai-result__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: #667085;
}

.ai-child-line {
  font-size: 13px;
  color: #344054;
}

.ai-cards {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.ai-card {
  padding: 12px 14px;
  background: #fafafa;
  border: 1px solid #eceff5;
  border-radius: 8px;
}

.ai-card__head {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 6px;
}

.ai-card__index {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 20px;
  height: 20px;
  font-size: 12px;
  color: #fff;
  background: #722ed1;
  border-radius: 50%;
}

.ai-card__desc {
  font-size: 14px;
  font-weight: 500;
}

.ai-card__row {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
  margin-top: 4px;
  font-size: 12px;
  color: #667085;
}

.ai-card__reason {
  margin-top: 6px;
  font-size: 12px;
  color: #475467;
}

.ai-block__title {
  margin-bottom: 4px;
  font-size: 13px;
  font-weight: 600;
}

.ai-block__text {
  font-size: 14px;
  line-height: 1.7;
  color: #344054;
  white-space: pre-wrap;
}

.ai-list {
  padding-left: 18px;
  margin: 0;
  font-size: 13px;
  line-height: 1.8;
  color: #344054;
}

.ai-citation {
  padding: 8px 10px;
  margin-bottom: 6px;
  background: #f6ffed;
  border: 1px solid #b7eb8f;
  border-radius: 6px;
}

.ai-citation__title {
  font-size: 13px;
  font-weight: 500;
}

.ai-citation__excerpt {
  margin-top: 2px;
  font-size: 12px;
  color: #667085;
}

.ai-disclaimer {
  font-size: 12px;
  color: #98a2b3;
}
</style>
