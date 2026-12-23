<template>
  <div class="page report-page">
    <van-nav-bar title="成长报告" fixed left-arrow placeholder @click-left="router.back()" />

    <div class="page-pad" style="padding-top: 10px">
      <div class="rp-hero">
        <div class="rp-hero-title">成长报告</div>
        <div class="rp-hero-sub">家长版摘要 · 仅展示已签发报告 · 数据脱敏展示</div>
      </div>

      <div v-if="store.children.length > 1" class="rp-children">
        <span
          v-for="c in store.children"
          :key="c.childId"
          class="rp-child-chip"
          :class="{ active: store.activeChildId === c.childId }"
          :data-testid="`report-child-${c.childId}`"
          @click="switchChild(c.childId)"
        >{{ c.nameMask }}</span>
      </div>

      <div v-if="loading" class="empty-box">
        <van-loading size="22" color="#6725E8">加载报告中…</van-loading>
      </div>

      <div v-else-if="list.length === 0" class="empty-box" data-testid="report-empty">
        <van-icon name="chart-trending-o" />
        <div>暂无可查看的报告</div>
        <div class="tiny" style="margin-top: 6px">机构签发阶段报告后会在这里展示，您可查看摘要并在线签字</div>
      </div>

      <template v-else>
        <div class="section-title">
          <span>报告列表 <small>{{ list.length }} 份</small></span>
          <small v-if="detail">{{ detail.reportNo }}</small>
        </div>
        <div class="rp-list" data-testid="report-list">
          <div
            v-for="item in list"
            :key="item.id"
            class="rp-list-card card card-tight"
            :class="{ active: String(detail?.id) === String(item.id) }"
            :data-testid="`report-card-${item.id}`"
            @click="selectReport(item.id)"
          >
            <div class="rp-list-main">
              <div class="rp-list-no">{{ item.reportNo }}</div>
              <div class="tiny">{{ item.reportTypeLabel }} · {{ item.periodStart || '—' }} 至 {{ item.periodEnd || '—' }}</div>
            </div>
            <span class="tag" :class="item.parentSigned ? 'tag-green' : 'tag-orange'">
              {{ item.parentSigned ? '已签字' : '待签字' }}
            </span>
          </div>
        </div>

        <div v-if="detailLoading" class="empty-box">
          <van-loading size="22" color="#6725E8">加载报告详情…</van-loading>
        </div>

        <div v-else-if="detail" class="card rp-detail" data-testid="report-detail">
          <div class="rp-detail-head">
            <div>
              <div class="rp-detail-title">{{ detail.reportTypeLabel }}</div>
              <div class="tiny">{{ detail.reportNo }} · {{ detail.childNameMask }}（{{ detail.childNo }}）</div>
            </div>
            <span class="tag" :class="detail.parentSigned ? 'tag-green' : 'tag-orange'">
              {{ detail.parentSigned ? '已签字确认' : '待家长签字' }}
            </span>
          </div>
          <div class="rp-period">
            <span>评估周期</span>
            <strong>{{ detail.periodStart || '—' }} ~ {{ detail.periodEnd || '—' }}</strong>
          </div>

          <template v-if="summaryText">
            <div class="rp-block-title">本期摘要</div>
            <div class="rp-summary">{{ summaryText }}</div>
          </template>

          <template v-if="assessments.length > 0">
            <div class="rp-block-title">评估结果</div>
            <div class="rp-grid">
              <div v-for="(it, idx) in assessments" :key="idx" class="rp-metric">
                <div class="rp-metric-label">{{ itemTitle(it) }}</div>
                <div class="rp-metric-value">{{ itemValue(it) }}</div>
              </div>
            </div>
          </template>

          <template v-if="dimensions.length > 0">
            <div class="rp-block-title">能力维度</div>
            <div class="rp-dim-list">
              <div v-for="(it, idx) in dimensions" :key="idx" class="rp-dim-item">
                <span class="rp-dim-name">{{ itemTitle(it) }}</span>
                <span class="rp-dim-val">{{ itemValue(it) }}</span>
              </div>
            </div>
          </template>

          <template v-if="goals.length > 0">
            <div class="rp-block-title">目标要点</div>
            <div class="rp-goal-list">
              <div v-for="(g, idx) in goals" :key="idx" class="rp-goal-item">
                <van-icon name="passed" color="#6725E8" />
                <span>{{ goalText(g) }}</span>
              </div>
            </div>
          </template>

          <template v-if="familySummary">
            <div class="rp-block-title">家庭训练周摘要</div>
            <div class="rp-family">
              <div class="rp-family-week">{{ familySummary.weekStart }} ~ {{ familySummary.weekEnd }}</div>
              <div class="rp-family-stats">
                <div class="rp-family-stat">
                  <strong>{{ familySummary.taskCount ?? 0 }}</strong>
                  <span>家庭任务</span>
                </div>
                <div class="rp-family-stat">
                  <strong>{{ familySummary.checkinCount ?? 0 }}</strong>
                  <span>打卡次数</span>
                </div>
                <div class="rp-family-stat">
                  <strong>{{ familySummary.completionRate ?? 0 }}%</strong>
                  <span>完成率</span>
                </div>
              </div>
              <div class="tiny rp-family-text">{{ familySummary.summaryText }}</div>
            </div>
          </template>

          <template v-if="suggestionsText">
            <div class="rp-block-title">家庭照护建议</div>
            <div class="rp-suggest">{{ suggestionsText }}</div>
          </template>

          <div class="rp-compliance" data-testid="report-compliance">
            <van-icon name="info-o" />
            <span>{{ detail.compliance }}</span>
          </div>

          <template v-if="detail.parentSigned">
            <div class="rp-signed" data-testid="report-signed-box">
              <div class="rp-signed-head">
                <van-icon name="passed" color="#6725E8" />
                <span>已签字确认</span>
              </div>
              <div class="tiny">
                签字人：{{ detail.parentSign?.guardianName || '监护人' }} · 方式：{{ signMethodLabel(detail.parentSign?.method) }}
              </div>
              <div class="tiny">签字时间：{{ detail.parentSign?.signedAt || detail.signedAt || '—' }}</div>
            </div>
          </template>
          <template v-else>
            <ParentSignPanel
              v-if="isPrimary"
              :loading="signing"
              title="家长签字确认"
              submit-text="确认报告签字"
              @submit="onSign"
            />
            <div v-else class="rp-readonly" data-testid="report-readonly">
              当前账号为该儿童的非主监护人，仅可查看报告摘要；如需签字确认，请由主监护人操作。
            </div>
          </template>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import {
  getParentReportDetailApi,
  getParentReportsApi,
  signParentReportApi,
  type ParentReport,
  type ParentSignPayload,
} from '#/api/parent';
import ParentSignPanel from '#/components/ParentSignPanel.vue';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();
const loading = ref(false);
const detailLoading = ref(false);
const signing = ref(false);
const list = ref<ParentReport[]>([]);
const detail = ref<ParentReport | null>(null);

const isPrimary = computed(() => !!store.activeChild?.isPrimary);
const snap = computed<Record<string, any>>(() => detail.value?.snapshot || {});
const summaryText = computed(() => (typeof snap.value.summary === 'string' ? snap.value.summary : ''));
const assessments = computed(() => (Array.isArray(snap.value.assessments) ? snap.value.assessments : []));
const dimensions = computed(() => (Array.isArray(snap.value.dimensions) ? snap.value.dimensions : []));
const goals = computed(() => (Array.isArray(snap.value.goals) ? snap.value.goals : []));
const familySummary = computed<Record<string, any> | null>(() =>
  snap.value.familySummary && typeof snap.value.familySummary === 'object' ? snap.value.familySummary : null,
);
const suggestionsText = computed(() => {
  const s = snap.value.suggestions ?? detail.value?.suggestions;
  if (Array.isArray(s)) return s.join('；');
  return typeof s === 'string' ? s : '';
});

function itemTitle(it: any) {
  if (typeof it === 'string') return it;
  return it?.name || it?.title || it?.dimensionName || it?.label || '评估项';
}
function itemValue(it: any) {
  if (typeof it === 'string') return '';
  const v = it?.score ?? it?.value ?? it?.level ?? it?.result ?? it?.desc ?? '';
  return v === '' ? '—' : String(v);
}
function goalText(g: any) {
  if (typeof g === 'string') return g;
  return g?.desc || g?.goalDesc || g?.title || g?.name || JSON.stringify(g);
}
function signMethodLabel(method?: string) {
  return method === 'handwriting' ? '手写签名' : '勾选确认';
}

async function loadList() {
  loading.value = true;
  try {
    list.value = (await getParentReportsApi(store.activeChild?.childId)) || [];
    const first = list.value[0];
    if (first) {
      await selectReport(first.id);
    } else {
      detail.value = null;
    }
  } catch (e: any) {
    list.value = [];
    detail.value = null;
    showFailToast(e?.message || '加载报告失败');
  } finally {
    loading.value = false;
  }
}

async function selectReport(id: number | string) {
  detailLoading.value = true;
  try {
    detail.value = await getParentReportDetailApi(id);
  } catch (e: any) {
    detail.value = null;
    showFailToast(e?.message || '加载报告详情失败');
  } finally {
    detailLoading.value = false;
  }
}

async function onSign(payload: ParentSignPayload) {
  if (!detail.value) return;
  signing.value = true;
  try {
    const res = await signParentReportApi(detail.value.id, payload);
    detail.value = res;
    const idx = list.value.findIndex((x) => String(x.id) === String(res.id));
    if (idx >= 0) list.value[idx] = res;
    showSuccessToast('报告签字成功');
  } catch (e: any) {
    showFailToast(e?.message || '签字失败，请稍后重试');
  } finally {
    signing.value = false;
  }
}

function switchChild(childId: number) {
  if (store.activeChildId === childId) return;
  store.setActiveChild(childId);
  detail.value = null;
  void loadList();
}

onMounted(async () => {
  await store.ensureSession().catch(() => {});
  await loadList();
});
</script>

<style scoped>
.report-page {
  background: var(--parent-bg);
}

.rp-hero {
  padding: 16px;
  color: #FFFFFF;
  background: linear-gradient(135deg, #6725E8 0%, #8B4BF2 100%);
  border-radius: 16px;
}

.rp-hero-title {
  font-size: 19px;
  font-weight: 700;
}

.rp-hero-sub {
  margin-top: 4px;
  font-size: 13px;
  opacity: 0.9;
}

.rp-children {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  overflow-x: auto;
}

.rp-child-chip {
  flex: none;
  padding: 5px 12px;
  font-size: 13px;
  color: #5C708E;
  cursor: pointer;
  background: #FFFFFF;
  border: 1px solid #EDE7F5;
  border-radius: 999px;
}

.rp-child-chip.active {
  font-weight: 700;
  color: #FFFFFF;
  background: #6725E8;
  border-color: #6725E8;
}

.rp-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rp-list-card {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0;
  cursor: pointer;
  border: 1px solid transparent;
}

.rp-list-card.active {
  background: #E8F9EF;
  border-color: #6725E8;
}

.rp-list-main {
  min-width: 0;
}

.rp-list-no {
  font-size: 15px;
  font-weight: 700;
  color: #211D29;
  overflow-wrap: anywhere;
}

.rp-detail {
  margin-top: 12px;
}

.rp-detail-head {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.rp-detail-title {
  font-size: 18px;
  font-weight: 700;
  color: #211D29;
}

.rp-period {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 12px;
  margin-top: 10px;
  font-size: 13px;
  color: #5C708E;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-period strong {
  color: #211D29;
}

.rp-block-title {
  padding-left: 8px;
  margin: 16px 0 8px;
  font-size: 15px;
  font-weight: 700;
  color: #211D29;
  border-left: 3px solid #6725E8;
}

.rp-summary,
.rp-suggest {
  padding: 11px 12px;
  font-size: 14px;
  line-height: 1.75;
  color: #46546B;
  overflow-wrap: anywhere;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.rp-metric {
  padding: 10px 12px;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-metric-label {
  font-size: 12px;
  color: #898493;
  overflow-wrap: anywhere;
}

.rp-metric-value {
  margin-top: 4px;
  font-size: 17px;
  font-weight: 700;
  color: #6725E8;
  overflow-wrap: anywhere;
}

.rp-dim-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.rp-dim-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 12px;
  font-size: 14px;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-dim-name {
  color: #46546B;
  overflow-wrap: anywhere;
}

.rp-dim-val {
  font-weight: 700;
  color: #6725E8;
}

.rp-goal-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.rp-goal-item {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  padding: 10px 12px;
  font-size: 14px;
  line-height: 1.6;
  color: #46546B;
  overflow-wrap: anywhere;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-family {
  padding: 12px;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-family-week {
  font-size: 12px;
  color: #898493;
}

.rp-family-stats {
  display: flex;
  gap: 8px;
  margin: 10px 0;
}

.rp-family-stat {
  flex: 1;
  padding: 8px 4px;
  text-align: center;
  background: #FFFFFF;
  border-radius: 10px;
}

.rp-family-stat strong {
  display: block;
  font-size: 18px;
  color: #6725E8;
}

.rp-family-stat span {
  font-size: 12px;
  color: #898493;
}

.rp-family-text {
  line-height: 1.7;
}

.rp-compliance {
  display: flex;
  gap: 6px;
  padding: 10px 12px;
  margin-top: 16px;
  font-size: 12px;
  line-height: 1.7;
  color: #898493;
  background: #F8F7FA;
  border-radius: 10px;
}

.rp-signed {
  padding: 12px;
  margin-top: 12px;
  background: #E8F9EF;
  border: 1px solid #E1D4FF;
  border-radius: 12px;
}

.rp-signed-head {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-bottom: 6px;
  font-size: 15px;
  font-weight: 700;
  color: #6725E8;
}

.rp-readonly {
  padding: 12px;
  margin-top: 12px;
  font-size: 13px;
  line-height: 1.7;
  color: #898493;
  background: #F8F7FA;
  border-radius: 12px;
}
</style>
