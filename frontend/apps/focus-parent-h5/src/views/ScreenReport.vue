<template>
  <div class="page screen-report-page" data-testid="screen-report-page">
    <van-nav-bar title="筛查报告" fixed left-arrow placeholder @click-left="router.back()" />

    <div class="page-pad" style="padding-top: 12px">
      <div v-if="loading" class="empty-box">
        <van-loading size="22" color="#6725E8">加载筛查报告…</van-loading>
      </div>

      <div v-else-if="loadError" class="empty-box" data-testid="screen-report-error">
        <van-icon name="warning-o" style="font-size: 40px; color: #FF9F18" />
        <div style="margin-top: 8px">{{ loadError }}</div>
        <van-button size="small" type="primary" plain style="margin-top: 12px" @click="router.replace('/screen/consent')">
          返回筛查首页
        </van-button>
      </div>

      <template v-else-if="detail">
        <div class="sr-head card">
          <div class="sr-head-top">
            <div>
              <div class="sr-no">{{ detail.screenNo }}</div>
              <div class="tiny">{{ detail.childNameMask }} · 创建于 {{ formatDate(detail.createdAt) }}</div>
            </div>
            <span class="tag" :class="statusClass(detail.status)">{{ detail.statusLabel }}</span>
          </div>
          <div class="sr-statement" data-testid="screen-statement">
            <div class="sr-statement-title"><van-icon name="warning-o" /> 重要声明</div>
            {{ detail.statement }}
          </div>
        </div>

        <!-- 待拍摄 -->
        <div v-if="detail.status === '0'" class="card sr-state" data-testid="screen-pending">
          <van-icon name="video-o" style="font-size: 42px; color: #6725E8" />
          <div class="sr-state-title">待拍摄上传</div>
          <div class="tiny">该筛查记录尚未上传视频，请前往拍摄页完成 2–4 分钟亲子互动视频拍摄并提交分析。</div>
          <van-button type="primary" round style="margin-top: 14px" @click="router.push(`/screen/capture/${detail.id}`)">
            去拍摄
          </van-button>
        </div>

        <!-- 分析中 -->
        <div v-else-if="detail.status === '1'" class="card sr-state" data-testid="screen-analyzing">
          <van-loading size="30" color="#6725E8" />
          <div class="sr-state-title">分析中，请稍候…</div>
          <div class="tiny">系统正在分析视频并生成三档提示，通常数秒至数十秒完成，本页面会自动刷新。</div>
          <van-button plain type="primary" size="small" round style="margin-top: 14px" data-testid="screen-refresh-btn" @click="reload">
            刷新状态
          </van-button>
        </div>

        <!-- 分析失败 -->
        <div v-else-if="detail.status === '3'" class="card sr-state" data-testid="screen-failed">
          <van-icon name="warning-o" style="font-size: 42px; color: #D97757" />
          <div class="sr-state-title" style="color: #9C3B24">分析失败</div>
          <div class="tiny">{{ detail.failReason || '视频分析失败，请重试' }}</div>
          <div class="tiny" style="margin-top: 4px">已重试 {{ detail.retryCount || 0 }} 次（最多 3 次）</div>
          <van-button
            type="primary"
            round
            :disabled="!detail.canRetry"
            :loading="retrying"
            data-testid="screen-retry-btn"
            style="margin-top: 14px"
            @click="doRetry"
          >
            {{ detail.canRetry ? '重新分析' : '无法重试（视频已删除或已达上限）' }}
          </van-button>
        </div>

        <!-- 已作废 -->
        <div v-else-if="detail.status === '4'" class="card sr-state" data-testid="screen-invalid">
          <van-icon name="delete-o" style="font-size: 42px; color: #898493" />
          <div class="sr-state-title">记录已作废</div>
          <div class="tiny">该筛查记录已作废或已按撤回同意销毁，不展示筛查结果与视频片段。</div>
        </div>

        <!-- 已完成三档报告 -->
        <template v-else-if="detail.status === '2'">
          <div class="sr-level-card" :class="`level-${detail.resultLevel}`" data-testid="screen-result-card">
            <div class="sr-level-top">
              <div>
                <div class="sr-level-label">筛查提示</div>
                <div class="sr-level-value" data-testid="screen-result-level">{{ detail.resultLabel }}</div>
              </div>
              <div class="sr-avg">
                <div class="sr-avg-num">{{ detail.avgScore ?? '—' }}</div>
                <div class="sr-avg-label">综合平均分</div>
              </div>
            </div>
            <div class="sr-level-desc">{{ levelDesc(detail.resultLevel) }}</div>
          </div>

          <div class="card sr-block">
            <div class="sr-block-title"><van-icon name="bar-chart-o" /> 维度观察</div>
            <div class="sr-dims">
              <div v-for="d in detail.dimScores" :key="d.code" class="sr-dim">
                <div class="sr-dim-head">
                  <span>{{ d.name }}</span>
                  <strong>{{ d.score }}</strong>
                </div>
                <div class="sr-dim-track">
                  <div class="sr-dim-bar" :style="{ width: `${Math.max(0, Math.min(100, d.score))}%` }" />
                </div>
              </div>
            </div>
            <div class="tiny" style="margin-top: 10px; line-height: 1.7">
              维度分数仅用于本次筛查的早期风险提示，不代表诊断结论或能力评定。
            </div>
          </div>

          <div class="card sr-block">
            <div class="sr-block-title"><van-icon name="bulb-o" /> 下一步建议</div>
            <div class="sr-next" data-testid="screen-next-steps">{{ detail.nextSteps || '保持规律作息与日常亲子互动，如有疑虑请咨询专业人员。' }}</div>
          </div>

          <div class="card sr-block">
            <div class="sr-block-title"><van-icon name="video-o" /> 视频片段</div>
            <template v-if="detail.clipsAvailable && detail.clips && detail.clips.length > 0">
              <div class="sr-clips" data-testid="screen-clips">
                <div v-for="(c, idx) in detail.clips" :key="idx" class="sr-clip">
                  <div class="sr-clip-time"><van-icon name="play-circle-o" /> {{ formatClipTime(c.startSec) }}</div>
                  <div style="flex: 1">
                    <div class="sr-clip-label">{{ c.label || `片段 ${idx + 1}` }}</div>
                    <div v-if="c.note" class="tiny">{{ c.note }}</div>
                  </div>
                </div>
              </div>
              <div class="tiny" style="margin-top: 8px">
                片段仅在视频保留期内展示（本次设置保留 {{ detail.videoRetentionDays || 0 }} 天），到期自动删除；视频不保存人脸识别特征。
              </div>
            </template>
            <div v-else class="sr-clips-empty" data-testid="screen-clips-empty">
              <van-icon name="shield-o" />
              <div>
                {{ detail.videoDeleted ? `视频已删除（${detail.videoDeleteReasonLabel || '已删除'}），不展示视频片段` : '本次无可展示的视频片段' }}
              </div>
            </div>
          </div>

          <div v-if="!detail.videoDeleted && detail.canDeleteVideo" class="card sr-block" data-testid="screen-video-block">
            <div class="sr-block-title"><van-icon name="lock-closed-o" /> 视频保留与删除</div>
            <div class="tiny" style="line-height: 1.8">
              本次视频设置为保留 <b>{{ detail.videoRetentionDays || 0 }} 天</b>
              <template v-if="detail.videoExpireAt">（到期时间 {{ formatDate(detail.videoExpireAt) }}）</template>
              ；您可随时主动删除视频，删除后将不再展示片段。
            </div>
            <div class="sr-video-actions">
              <van-button size="small" plain type="primary" data-testid="screen-view-video-btn" @click="viewVideo">
                查看保留视频
              </van-button>
              <van-button size="small" plain type="danger" data-testid="screen-delete-video-btn" @click="deletePopup = true">
                删除视频
              </van-button>
            </div>
            <div v-if="videoUrl" class="sr-video-box" data-testid="screen-video-player">
              <video :src="videoUrl" controls playsinline style="width: 100%; max-height: 260px; background: #000000; border-radius: 10px"></video>
              <div class="tiny" style="margin-top: 4px">签名访问地址 5 分钟内有效；本次查看已记录访问审计。</div>
            </div>
          </div>

          <!-- 转介 -->
          <div class="card sr-block" data-testid="screen-referral-section">
            <div class="sr-block-title"><van-icon name="exchange" /> 转介与共享授权</div>
            <div class="tiny" style=" margin-bottom: 10px;line-height: 1.8">
              如需进一步专业评估，可选择意向机构发起转介。机构确认接收后生成共享授权，仅在您同意的范围与期限内共享信息，您可随时在授权中心撤回。
            </div>

            <div v-if="referralOrgs.length === 0" class="tiny" style="color: #898493">暂无可转介的机构</div>
            <template v-else>
              <div class="sr-form-row">
                <label>意向机构</label>
                <select v-model="referralForm.toTenantId" data-testid="screen-referral-org">
                  <option value="" disabled>请选择机构</option>
                  <option v-for="o in referralOrgs" :key="o.tenantId" :value="o.tenantId">
                    {{ o.orgName }}（{{ o.orgTypeLabel }}）
                  </option>
                </select>
              </div>
              <div class="sr-form-row">
                <label>共享范围</label>
                <select v-model.number="referralForm.shareScope" data-testid="screen-referral-scope">
                  <option :value="1">仅报告摘要</option>
                  <option :value="2">报告全文</option>
                  <option :value="3">评估信息</option>
                  <option :value="4">训练计划</option>
                </select>
              </div>
              <div class="sr-form-row">
                <label>共享期限（天）</label>
                <input v-model.number="referralForm.shareDays" type="number" min="1" max="90" data-testid="screen-referral-days" />
              </div>
              <div class="sr-form-row">
                <label>转介说明</label>
                <input v-model="referralForm.purpose" type="text" maxlength="100" placeholder="选填，如：希望进一步评估" data-testid="screen-referral-purpose" />
              </div>
              <van-button
                type="primary"
                block
                round
                :loading="creatingReferral"
                data-testid="screen-referral-create"
                style="margin-top: 12px"
                @click="createReferral"
              >
                发起转介
              </van-button>
            </template>

            <div v-if="referrals.length > 0" class="sr-ref-list" data-testid="screen-referral-list">
              <div class="sr-ref-list-title">已发起转介</div>
              <div
                v-for="ref in referrals"
                :key="ref.id"
                class="sr-ref-card"
                :data-testid="`screen-referral-${ref.id}`"
              >
                <div class="sr-ref-head">
                  <div>
                    <div class="sr-ref-org">{{ ref.orgName || '意向机构' }}</div>
                    <div class="tiny">{{ ref.referralNo }} · {{ formatDate(ref.createdAt) }}</div>
                  </div>
                  <span class="tag" :class="refStatusClass(ref.status)">{{ ref.statusLabel }}</span>
                </div>
                <div class="sr-ref-meta">
                  {{ ref.shareScopeLabel }} · 共享期限 {{ ref.shareDays }} 天
                  <template v-if="ref.purpose"> · {{ ref.purpose }}</template>
                </div>
                <div v-if="ref.rejectReason" class="tiny" style=" margin-top: 4px;color: #9C3B24">关闭原因：{{ ref.rejectReason }}</div>
                <div v-if="ref.status === '1'" class="sr-ref-actions">
                  <van-button
                    size="small"
                    type="primary"
                    :loading="actingRefId === String(ref.id)"
                    :data-testid="`screen-referral-confirm-${ref.id}`"
                    @click="confirmReferral(ref)"
                  >
                    确认转介
                  </van-button>
                  <van-button
                    size="small"
                    plain
                    type="danger"
                    :data-testid="`screen-referral-reject-${ref.id}`"
                    @click="openReject(ref)"
                  >
                    暂不需要
                  </van-button>
                </div>
                <div v-else-if="ref.status === '2'" class="tiny" style="margin-top: 8px; color: #12703C">
                  <van-icon name="passed" /> 已确认转介，已生成共享授权并通知机构接收
                </div>
              </div>
            </div>
          </div>

          <div class="card sr-compliance">
            <div class="tiny" style="line-height: 1.8; color: #5C708E">
              <b>合规说明：</b>{{ detail.compliance || '本报告为固定三档非诊断性提示，不含疾病诊断名称、药物或治疗方案建议。' }}
            </div>
          </div>
        </template>
      </template>
    </div>

    <!-- 删除视频确认 -->
    <van-popup v-model:show="deletePopup" round position="bottom">
      <div class="sr-pop">
        <div class="sr-pop-title">确认删除本次视频？</div>
        <div class="tiny" style=" margin-bottom: 14px;line-height: 1.8">
          删除后视频物理文件将被清除，筛查报告仍保留，但不再展示视频片段，且该记录无法重试分析。此操作不可恢复。
        </div>
        <div class="sr-pop-btns">
          <van-button plain round @click="deletePopup = false">取消</van-button>
          <van-button type="danger" round :loading="deletingVideo" data-testid="screen-delete-confirm" @click="doDeleteVideo">
            确认删除
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 拒绝转介原因 -->
    <van-popup v-model:show="rejectPopup" round position="bottom">
      <div class="sr-pop">
        <div class="sr-pop-title">暂不需要转介</div>
        <div class="tiny" style="margin-bottom: 10px">
          将关闭对 {{ rejectTarget?.orgName || '该机构' }} 的转介申请，不会生成共享授权。
        </div>
        <textarea
          v-model="rejectReason"
          rows="3"
          maxlength="200"
          placeholder="请填写原因（选填，如：暂不考虑）"
          class="sr-textarea"
          data-testid="screen-reject-reason"
        />
        <div class="sr-pop-btns" style="margin-top: 12px">
          <van-button plain round @click="rejectPopup = false">取消</van-button>
          <van-button type="danger" round :loading="rejecting" data-testid="screen-reject-confirm" @click="doReject">
            确认关闭
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import {
  confirmScreenReferralApi,
  createScreenReferralApi,
  deleteScreenVideoApi,
  getScreenRecordDetailApi,
  getScreenReferralOrgsApi,
  getScreenReferralsApi,
  getScreenVideoUrlApi,
  rejectScreenReferralApi,
  retryScreenRecordApi,
  type ParentScreenDetail,
  type ParentScreenReferral,
  type ParentScreenReferralOrg,
} from '#/api/parent';

const route = useRoute();
const router = useRouter();

const recordId = ref(String(route.params.id || route.params.recordId || ''));
const loading = ref(true);
const loadError = ref('');
const detail = ref<ParentScreenDetail | null>(null);
const retrying = ref(false);
const deletePopup = ref(false);
const deletingVideo = ref(false);
const videoUrl = ref('');

const referralOrgs = ref<ParentScreenReferralOrg[]>([]);
const referrals = ref<ParentScreenReferral[]>([]);
const creatingReferral = ref(false);
const actingRefId = ref('');
const rejectPopup = ref(false);
const rejectTarget = ref<ParentScreenReferral | null>(null);
const rejectReason = ref('');
const rejecting = ref(false);

const referralForm = reactive({
  toTenantId: '',
  shareScope: 1,
  shareDays: 30,
  purpose: '',
});

let pollTimer: ReturnType<typeof setTimeout> | null = null;

onMounted(async () => {
  if (!recordId.value) {
    loadError.value = '缺少筛查记录编号';
    loading.value = false;
    return;
  }
  await reload();
});

onBeforeUnmount(() => {
  stopPoll();
});

watch(
  () => route.params.id,
  async (id) => {
    const next = String(id || route.params.recordId || '');
    if (!next || next === recordId.value) return;
    recordId.value = next;
    stopPoll();
    videoUrl.value = '';
    detail.value = null;
    deletePopup.value = false;
    rejectPopup.value = false;
    referralOrgs.value = [];
    referrals.value = [];
    referralForm.toTenantId = '';
    await reload();
  },
);

function stopPoll() {
  if (pollTimer) {
    clearTimeout(pollTimer);
    pollTimer = null;
  }
}

async function reload(silent = false) {
  if (!silent) loading.value = true;
  loadError.value = '';
  try {
    const d = await getScreenRecordDetailApi(recordId.value);
    detail.value = d;
    if (d.status === '1') {
      schedulePoll();
    } else {
      stopPoll();
    }
    if (d.status === '2') {
      await loadReferralData();
    }
  } catch (e: any) {
    if (!silent) loadError.value = e?.message || '加载筛查报告失败';
  } finally {
    if (!silent) loading.value = false;
  }
}

function schedulePoll() {
  stopPoll();
  pollTimer = setTimeout(async () => {
    if (detail.value?.status !== '1') return;
    await reload(true);
  }, 2000);
}

async function loadReferralData() {
  try {
    const [orgs, refs] = await Promise.all([
      getScreenReferralOrgsApi(recordId.value),
      getScreenReferralsApi(recordId.value),
    ]);
    referralOrgs.value = orgs || [];
    referrals.value = refs || [];
    if (!referralForm.toTenantId && referralOrgs.value.length > 0) {
      referralForm.toTenantId = referralOrgs.value[0]?.tenantId || '';
    }
  } catch {
    // 转介数据加载失败不阻断报告查看
  }
}

async function doRetry() {
  if (!detail.value?.canRetry) return;
  retrying.value = true;
  try {
    const res = await retryScreenRecordApi(recordId.value);
    detail.value = res;
    showSuccessToast(res.status === '2' ? '重新分析完成' : '已重新提交分析');
    if (res.status === '1') schedulePoll();
    if (res.status === '2') await loadReferralData();
  } catch (e: any) {
    showFailToast(e?.message || '重试失败');
    await reload(true);
  } finally {
    retrying.value = false;
  }
}

async function viewVideo() {
  try {
    const res = await getScreenVideoUrlApi(recordId.value);
    videoUrl.value = resolveMediaUrl(res.url);
  } catch (e: any) {
    showFailToast(e?.message || '获取视频地址失败');
  }
}

async function doDeleteVideo() {
  deletingVideo.value = true;
  try {
    const res = await deleteScreenVideoApi(recordId.value);
    detail.value = res;
    deletePopup.value = false;
    videoUrl.value = '';
    showSuccessToast('视频已删除');
  } catch (e: any) {
    showFailToast(e?.message || '删除视频失败');
  } finally {
    deletingVideo.value = false;
  }
}

async function createReferral() {
  if (!referralForm.toTenantId) {
    showFailToast('请选择意向机构');
    return;
  }
  const days = Number(referralForm.shareDays);
  if (!Number.isInteger(days) || days < 1 || days > 90) {
    showFailToast('共享期限应为 1–90 天');
    return;
  }
  creatingReferral.value = true;
  try {
    await createScreenReferralApi(recordId.value, {
      toTenantId: referralForm.toTenantId,
      shareScope: Number(referralForm.shareScope),
      shareDays: days,
      purpose: referralForm.purpose.trim() || undefined,
    });
    showSuccessToast('已发起转介，请确认共享授权');
    referralForm.purpose = '';
    await loadReferralData();
  } catch (e: any) {
    showFailToast(e?.message || '发起转介失败');
  } finally {
    creatingReferral.value = false;
  }
}

async function confirmReferral(ref: ParentScreenReferral) {
  actingRefId.value = String(ref.id);
  try {
    const res = await confirmScreenReferralApi(ref.id);
    showSuccessToast(res.grantNo ? `已确认转介，共享授权 ${res.grantNo}` : '已确认转介');
    await loadReferralData();
  } catch (e: any) {
    showFailToast(e?.message || '确认转介失败');
  } finally {
    actingRefId.value = '';
  }
}

function openReject(ref: ParentScreenReferral) {
  rejectTarget.value = ref;
  rejectReason.value = '';
  rejectPopup.value = true;
}

async function doReject() {
  if (!rejectTarget.value) return;
  rejecting.value = true;
  try {
    await rejectScreenReferralApi(rejectTarget.value.id, { reason: rejectReason.value.trim() || undefined });
    rejectPopup.value = false;
    showSuccessToast('已关闭该转介申请');
    await loadReferralData();
  } catch (e: any) {
    showFailToast(e?.message || '关闭转介失败');
  } finally {
    rejecting.value = false;
  }
}

function levelDesc(level?: string) {
  if (level === '3') {
    return '当前提示为「专业评估」：建议尽快前往具备儿童发育评估资质的正规医疗机构进一步评估；本提示不构成诊断。';
  }
  if (level === '2') {
    return '当前提示为「进一步了解」：建议关注孩子日常表现，可在 2–4 周后再次筛查，或咨询专业人员进一步了解。';
  }
  return '当前提示为「建议关注」：目前未见明显风险提示，建议保持规律作息与亲子互动，并持续日常观察。';
}

function statusClass(status: string) {
  if (status === '2') return 'tag-green';
  if (status === '3') return 'tag-red';
  if (status === '4') return 'tag-gray';
  return 'tag-orange';
}

function refStatusClass(status: string) {
  if (status === '1') return 'tag-orange';
  if (status === '2') return 'tag-blue';
  if (status === '6') return 'tag-gray';
  return 'tag-green';
}

function formatDate(v?: string) {
  if (!v) return '—';
  return String(v).replace('T', ' ').slice(0, 16);
}

function formatClipTime(sec: number) {
  const s = Math.max(0, Number(sec) || 0);
  const m = Math.floor(s / 60);
  const r = s % 60;
  return `${String(m).padStart(2, '0')}:${String(r).padStart(2, '0')}`;
}

function resolveMediaUrl(url: string) {
  if (!url) return '';
  if (url.startsWith('/api/')) {
    return `${import.meta.env.VITE_GLOB_API_URL || '/prod-api'}${url.slice(4)}`;
  }
  return url;
}
</script>

<style scoped>
.sr-head {
  padding: 14px;
}

.sr-head-top {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.sr-no {
  font-size: 17px;
  font-weight: 800;
}

.sr-statement {
  padding: 10px 12px;
  margin-top: 10px;
  font-size: 12px;
  line-height: 1.75;
  color: #6E5C00;
  background: #FFF4C2;
  border: 1px solid #FFD8CC;
  border-radius: 10px;
}

.sr-statement-title {
  display: flex;
  gap: 4px;
  align-items: center;
  margin-bottom: 3px;
  font-weight: 700;
}

.sr-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 28px 18px;
  margin-top: 12px;
  text-align: center;
}

.sr-state-title {
  margin-top: 10px;
  font-size: 17px;
  font-weight: 700;
}

.sr-level-card {
  padding: 16px;
  margin-top: 12px;
  color: #FFFFFF;
  border-radius: 18px;
  box-shadow: 0 8px 18px rgb(31 138 112 / 16%);
}

.sr-level-card.level-1 {
  background: linear-gradient(135deg, #6725E8, #8B4BF2);
}

.sr-level-card.level-2 {
  background: linear-gradient(135deg, #6E5C00, #FF9F18);
}

.sr-level-card.level-3 {
  background: linear-gradient(135deg, #D97757, #D97757);
}

.sr-level-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.sr-level-label {
  font-size: 12px;
  opacity: 0.9;
}

.sr-level-value {
  margin-top: 2px;
  font-size: 28px;
  font-weight: 800;
  letter-spacing: 1px;
}

.sr-avg {
  padding: 8px 12px;
  text-align: center;
  background: rgb(255 255 255 / 18%);
  border-radius: 12px;
}

.sr-avg-num {
  font-size: 24px;
  font-weight: 800;
  line-height: 1.2;
}

.sr-avg-label {
  font-size: 11px;
  opacity: 0.9;
}

.sr-level-desc {
  padding-top: 10px;
  margin-top: 12px;
  font-size: 13px;
  line-height: 1.75;
  border-top: 1px solid rgb(255 255 255 / 25%);
}

.sr-block {
  margin-top: 12px;
}

.sr-block-title {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-bottom: 12px;
  font-size: 16px;
  font-weight: 700;
}

.sr-dims {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.sr-dim-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 5px;
  font-size: 14px;
}

.sr-dim-head strong {
  color: #6725E8;
}

.sr-dim-track {
  height: 9px;
  overflow: hidden;
  background: #EDE7F5;
  border-radius: 999px;
}

.sr-dim-bar {
  height: 100%;
  background: linear-gradient(90deg, #6725E8, #8B4BF2);
  border-radius: 999px;
}

.sr-next {
  font-size: 14px;
  line-height: 1.85;
  color: #46546B;
  white-space: pre-wrap;
}

.sr-clips {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sr-clip {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  padding: 10px;
  background: #F8F7FA;
  border-radius: 10px;
}

.sr-clip-time {
  flex-shrink: 0;
  font-size: 13px;
  font-weight: 700;
  color: #6725E8;
}

.sr-clip-label {
  font-size: 14px;
  font-weight: 600;
}

.sr-clips-empty {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 12px;
  font-size: 13px;
  color: #5C708E;
  background: #F8F7FA;
  border-radius: 10px;
}

.sr-video-actions {
  display: flex;
  gap: 10px;
  margin-top: 10px;
}

.sr-video-box {
  margin-top: 10px;
}

.sr-form-row {
  display: flex;
  gap: 10px;
  align-items: center;
  justify-content: space-between;
  padding: 7px 0;
  border-bottom: 1px dashed #EDE7F5;
}

.sr-form-row label {
  flex-shrink: 0;
  font-size: 14px;
  color: #46546B;
}

.sr-form-row select,
.sr-form-row input {
  flex: 1;
  max-width: 230px;
  height: 36px;
  padding: 0 8px;
  font-size: 13px;
  color: #211D29;
  background: #FFFFFF;
  border: 1px solid #EDE7F5;
  border-radius: 8px;
}

.sr-ref-list {
  margin-top: 16px;
  border-top: 1px solid #EDE7F5;
}

.sr-ref-list-title {
  margin: 12px 0 8px;
  font-size: 14px;
  font-weight: 700;
  color: #46546B;
}

.sr-ref-card {
  padding: 12px;
  margin-bottom: 10px;
  background: #F8F7FA;
  border: 1px solid #EDE7F5;
  border-radius: 12px;
}

.sr-ref-head {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.sr-ref-org {
  font-size: 14px;
  font-weight: 700;
}

.sr-ref-meta {
  margin-top: 6px;
  font-size: 12px;
  line-height: 1.7;
  color: #5C708E;
}

.sr-ref-actions {
  display: flex;
  gap: 8px;
  margin-top: 10px;
}

.sr-compliance {
  margin-top: 12px;
  background: #E8F9EF;
  border-style: dashed;
}

.sr-pop {
  padding: 18px 18px calc(18px + env(safe-area-inset-bottom));
}

.sr-pop-title {
  margin-bottom: 8px;
  font-size: 18px;
  font-weight: 700;
}

.sr-pop-btns {
  display: flex;
  gap: 10px;
}

.sr-pop-btns > * {
  flex: 1;
}

.sr-textarea {
  width: 100%;
  padding: 10px;
  font-size: 14px;
  line-height: 1.6;
  resize: none;
  border: 1px solid #EDE7F5;
  border-radius: 10px;
}
</style>
