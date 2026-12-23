<template>
  <div class="page plan-page">
    <van-nav-bar title="训练计划" fixed left-arrow placeholder @click-left="router.back()" />

    <div class="page-pad" style="padding-top: 10px">
      <div class="pl-hero">
        <div class="pl-hero-title">IEP / IRP 训练计划</div>
        <div class="pl-hero-sub">计划要点脱敏查看 · 在线签字确认 · 仅主监护人可签字</div>
      </div>

      <div v-if="store.children.length > 1" class="pl-children">
        <span
          v-for="c in store.children"
          :key="c.childId"
          class="pl-child-chip"
          :class="{ active: store.activeChildId === c.childId }"
          :data-testid="`plan-child-${c.childId}`"
          @click="switchChild(c.childId)"
        >{{ c.nameMask }}</span>
      </div>

      <div v-if="loading" class="empty-box">
        <van-loading size="22" color="#6725E8">加载计划中…</van-loading>
      </div>

      <div v-else-if="list.length === 0" class="empty-box" data-testid="plan-empty">
        <van-icon name="guide-o" />
        <div>暂无可查看的训练计划</div>
        <div class="tiny" style="margin-top: 6px">机构发布 IEP / IRP 计划后会在这里展示，您可查看要点并在线签字</div>
      </div>

      <template v-else>
        <div class="section-title">
          <span>当前计划 <small>{{ list.length }} 份</small></span>
          <small v-if="detail">{{ detail.planNo }}</small>
        </div>
        <div class="pl-list" data-testid="plan-list">
          <div
            v-for="item in list"
            :key="item.id"
            class="pl-list-card card card-tight"
            :class="{ active: String(detail?.id) === String(item.id) }"
            :data-testid="`plan-card-${item.id}`"
            @click="selectPlan(item.id)"
          >
            <div class="pl-list-main">
              <div class="pl-list-no">{{ item.planTypeLabel }}</div>
              <div class="tiny">{{ item.planNo }} · 第 {{ item.versionNo ?? 1 }} 版 · {{ item.cycleStart || '—' }} 至 {{ item.cycleEnd || '—' }}</div>
            </div>
            <span class="tag" :class="item.parentSigned ? 'tag-green' : 'tag-orange'">
              {{ item.parentSigned ? '已签字' : '待签字' }}
            </span>
          </div>
        </div>

        <div v-if="detailLoading" class="empty-box">
          <van-loading size="22" color="#6725E8">加载计划详情…</van-loading>
        </div>

        <div v-else-if="detail" class="card pl-detail" data-testid="plan-detail">
          <div class="pl-detail-head">
            <div>
              <div class="pl-detail-title">{{ detail.planTypeLabel }}</div>
              <div class="tiny">{{ detail.planNo }} · {{ detail.childNameMask }}（{{ detail.childNo }}）</div>
            </div>
            <span class="tag" :class="detail.parentSigned ? 'tag-green' : 'tag-orange'">{{ detail.statusLabel }}</span>
          </div>

          <div class="pl-meta">
            <div class="pl-meta-row">
              <span>计划周期</span>
              <strong>{{ detail.cycleStart || '—' }} ~ {{ detail.cycleEnd || '—' }}</strong>
            </div>
            <div class="pl-meta-row">
              <span>计划版本</span>
              <strong>第 {{ detail.versionNo ?? 1 }} 版</strong>
            </div>
            <div v-if="detail.nextReviewDate" class="pl-meta-row">
              <span>下次复盘</span>
              <strong>{{ detail.nextReviewDate }}</strong>
            </div>
          </div>

          <template v-if="detail.summary">
            <div class="pl-block-title">计划摘要</div>
            <div class="pl-summary">{{ detail.summary }}</div>
          </template>

          <div class="pl-block-title">目标要点 <small class="tiny">{{ detail.goals.length }} 项</small></div>
          <div v-if="detail.goals.length === 0" class="tiny">暂无目标明细</div>
          <div v-else class="pl-goals" data-testid="plan-goals">
            <div v-for="(g, idx) in detail.goals" :key="g.id ?? idx" class="pl-goal">
              <div class="pl-goal-head">
                <span class="tag" :class="g.goalType === '1' ? 'tag-blue' : 'tag-green'">{{ g.goalTypeLabel }}</span>
                <span class="pl-goal-no">{{ g.goalNo || `目标 ${idx + 1}` }}</span>
                <span v-if="g.statusLabel" class="tag tag-gray">{{ g.statusLabel }}</span>
              </div>
              <div class="pl-goal-desc">{{ g.goalDesc }}</div>
              <div v-if="g.targetValue || g.baselineValue || g.measureMethod" class="pl-goal-meta">
                <span v-if="g.baselineValue">基线：{{ g.baselineValue }}</span>
                <span v-if="g.targetValue">目标：{{ g.targetValue }}</span>
                <span v-if="g.measureMethodLabel || g.measureMethod">测量：{{ g.measureMethodLabel || g.measureMethod }}</span>
                <span v-if="g.measureFreq">频次：{{ g.measureFreq }}</span>
              </div>
            </div>
          </div>

          <div v-if="detail.guardianSign || detail.orgSign" class="pl-sign-record">
            <div class="pl-block-title" style="margin-top: 0">签发记录</div>
            <div v-if="detail.guardianSign" class="tiny">
              监护人签字：{{ detail.guardianSign.guardianName || '监护人' }} · {{ detail.guardianSign.signedAt || '—' }}
            </div>
            <div v-if="detail.orgSign" class="tiny">
              机构签字：{{ detail.orgSign.signerName || detail.orgSign.name || '机构代表' }} · {{ detail.orgSign.signedAt || '—' }}
            </div>
          </div>

          <div class="pl-compliance" data-testid="plan-compliance">
            <van-icon name="info-o" />
            <span>{{ detail.compliance }}</span>
          </div>

          <template v-if="detail.parentSigned">
            <div class="pl-signed" data-testid="plan-signed-box">
              <div class="pl-signed-head">
                <van-icon name="passed" color="#6725E8" />
                <span>已签字确认</span>
              </div>
              <div class="tiny">
                签字人：{{ detail.parentSign?.guardianName || '监护人' }} · 方式：{{ signMethodLabel(detail.parentSign?.method) }}
              </div>
              <div class="tiny">签字时间：{{ detail.parentSign?.signedAt || '—' }}</div>
              <div v-if="detail.parentSign?.signImageFileId" class="tiny">签名图片已留存（{{ detail.parentSign.signImageFileId }}）</div>
            </div>
          </template>
          <template v-else>
            <ParentSignPanel
              v-if="isPrimary"
              :loading="signing"
              title="家长签字确认"
              submit-text="确认计划签字"
              @submit="onSign"
            />
            <div v-else class="pl-readonly" data-testid="plan-readonly">
              当前账号为该儿童的非主监护人，仅可查看计划要点；如需签字确认，请由主监护人操作。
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
  getParentPlanDetailApi,
  getParentPlansApi,
  signParentPlanApi,
  type ParentPlan,
  type ParentSignPayload,
} from '#/api/parent';
import ParentSignPanel from '#/components/ParentSignPanel.vue';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();
const loading = ref(false);
const detailLoading = ref(false);
const signing = ref(false);
const list = ref<ParentPlan[]>([]);
const detail = ref<ParentPlan | null>(null);

const isPrimary = computed(() => !!store.activeChild?.isPrimary);

function signMethodLabel(method?: string) {
  return method === 'handwriting' ? '手写签名' : '勾选确认';
}

async function loadList() {
  loading.value = true;
  try {
    list.value = (await getParentPlansApi(store.activeChild?.childId)) || [];
    const first = list.value[0];
    if (first) {
      await selectPlan(first.id);
    } else {
      detail.value = null;
    }
  } catch (e: any) {
    list.value = [];
    detail.value = null;
    showFailToast(e?.message || '加载训练计划失败');
  } finally {
    loading.value = false;
  }
}

async function selectPlan(id: number | string) {
  detailLoading.value = true;
  try {
    detail.value = await getParentPlanDetailApi(id);
  } catch (e: any) {
    detail.value = null;
    showFailToast(e?.message || '加载计划详情失败');
  } finally {
    detailLoading.value = false;
  }
}

async function onSign(payload: ParentSignPayload) {
  if (!detail.value) return;
  signing.value = true;
  try {
    const res = await signParentPlanApi(detail.value.id, payload);
    detail.value = res;
    const idx = list.value.findIndex((x) => String(x.id) === String(res.id));
    if (idx >= 0) list.value[idx] = res;
    showSuccessToast('计划签字成功');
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
.plan-page {
  background: var(--parent-bg);
}

.pl-hero {
  padding: 16px;
  color: #FFFFFF;
  background: linear-gradient(135deg, #176FA9 0%, #176FA9 100%);
  border-radius: 16px;
}

.pl-hero-title {
  font-size: 19px;
  font-weight: 700;
}

.pl-hero-sub {
  margin-top: 4px;
  font-size: 13px;
  opacity: 0.9;
}

.pl-children {
  display: flex;
  gap: 8px;
  margin-top: 10px;
  overflow-x: auto;
}

.pl-child-chip {
  flex: none;
  padding: 5px 12px;
  font-size: 13px;
  color: #5C708E;
  cursor: pointer;
  background: #FFFFFF;
  border: 1px solid #EDE7F5;
  border-radius: 999px;
}

.pl-child-chip.active {
  font-weight: 700;
  color: #FFFFFF;
  background: #176FA9;
  border-color: #176FA9;
}

.pl-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.pl-list-card {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 0;
  cursor: pointer;
  border: 1px solid transparent;
}

.pl-list-card.active {
  background: #DCEFFD;
  border-color: #176FA9;
}

.pl-list-main {
  min-width: 0;
}

.pl-list-no {
  font-size: 15px;
  font-weight: 700;
  color: #211D29;
  overflow-wrap: anywhere;
}

.pl-detail {
  margin-top: 12px;
}

.pl-detail-head {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.pl-detail-title {
  font-size: 18px;
  font-weight: 700;
  color: #211D29;
  overflow-wrap: anywhere;
}

.pl-meta {
  padding: 4px 12px;
  margin-top: 10px;
  background: #F8F7FA;
  border-radius: 10px;
}

.pl-meta-row {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: space-between;
  padding: 6px 0;
  font-size: 13px;
  color: #5C708E;
}

.pl-meta-row strong {
  color: #211D29;
  text-align: right;
}

.pl-block-title {
  display: flex;
  gap: 6px;
  align-items: center;
  padding-left: 8px;
  margin: 16px 0 8px;
  font-size: 15px;
  font-weight: 700;
  color: #211D29;
  border-left: 3px solid #176FA9;
}

.pl-summary {
  padding: 11px 12px;
  font-size: 14px;
  line-height: 1.75;
  color: #46546B;
  overflow-wrap: anywhere;
  background: #F8F7FA;
  border-radius: 10px;
}

.pl-goals {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.pl-goal {
  padding: 11px 12px;
  background: #F8F7FA;
  border-radius: 10px;
}

.pl-goal-head {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  align-items: center;
}

.pl-goal-no {
  font-size: 12px;
  color: #898493;
}

.pl-goal-desc {
  margin-top: 6px;
  font-size: 14px;
  line-height: 1.65;
  color: #211D29;
  overflow-wrap: anywhere;
}

.pl-goal-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  margin-top: 6px;
  font-size: 12px;
  color: #898493;
  overflow-wrap: anywhere;
}

.pl-sign-record {
  padding: 10px 12px;
  margin-top: 14px;
  background: #F8F7FA;
  border-radius: 10px;
}

.pl-compliance {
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

.pl-signed {
  padding: 12px;
  margin-top: 12px;
  background: #E8F9EF;
  border: 1px solid #E1D4FF;
  border-radius: 12px;
}

.pl-signed-head {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-bottom: 6px;
  font-size: 15px;
  font-weight: 700;
  color: #6725E8;
}

.pl-readonly {
  padding: 12px;
  margin-top: 12px;
  font-size: 13px;
  line-height: 1.7;
  color: #898493;
  background: #F8F7FA;
  border-radius: 12px;
}
</style>
