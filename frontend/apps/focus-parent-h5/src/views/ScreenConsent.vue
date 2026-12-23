<template>
  <div class="page screen-consent-page" data-testid="screen-consent-page">
    <van-nav-bar title="早期筛查" fixed left-arrow placeholder @click-left="router.back()" />

    <div class="page-pad" style="padding-top: 12px">
      <div class="sc-hero">
        <div class="sc-hero-title">儿童早期发展筛查</div>
        <div class="sc-hero-sub">一段 2–4 分钟的亲子互动视频，帮助您了解孩子当前发展风险的早期提示</div>
        <div class="sc-hero-tag">非诊断 · 隐私保护 · 家长知情同意</div>
      </div>

      <div v-if="store.children.length > 1" class="sc-children">
        <span
          v-for="c in store.children"
          :key="c.childId"
          class="sc-child-chip"
          :class="{ active: String(activeChild?.childId) === String(c.childId) }"
          :data-testid="`screen-child-${c.childId}`"
          @click="switchChild(c.childId)"
        >
          {{ c.nameMask }}
        </span>
      </div>

      <div class="card sc-card">
        <div class="sc-section-title"><van-icon name="info-o" /> 筛查说明</div>
        <p class="sc-p">
          本筛查通过家长拍摄上传的亲子互动视频，由 AI 对儿童在<strong>专注参与、互动回应、适应与配合</strong>三个维度进行初步观察，
          并给出固定三档提示：<strong>建议关注 / 进一步了解 / 专业评估</strong>。
        </p>
        <div class="sc-warn" data-testid="screen-consent-statement">
          本筛查结果仅用于早期发展风险提示，不构成医学诊断，不能替代专业评估与医师诊断；如对儿童发展有疑虑，请及时前往正规医疗机构就诊。
        </div>
        <ul class="sc-list">
          <li><b>拍摄要求：</b>2–4 分钟（建议约 3 分钟），光线充足、儿童正面入镜、无遮挡、画面清晰。</li>
          <li><b>视频用途：</b>仅用于本次筛查分析，不保存人脸识别特征，不做身份识别或医学诊断。</li>
          <li><b>保存期限：</b>默认分析完成即删除视频；若机构设置短期保留（最长 7 天），仅在保留期内展示片段，到期自动删除。</li>
          <li><b>转介说明：</b>如需转介至其他机构，将另行请您确认共享范围与期限（1–90 天），确认后生成共享授权。</li>
          <li><b>单独同意：</b>签署筛查视频拍摄与 AI 分析单独同意后，方可进入拍摄；您可随时撤回同意。</li>
        </ul>
      </div>

      <div class="card sc-card" data-testid="screen-consent-status">
        <div class="sc-section-title"><van-icon name="shield-o" /> 筛查视频单独同意</div>
        <template v-if="activeConsent">
          <div class="sc-signed" data-testid="screen-consent-signed">
            <div class="sc-signed-row">
              <span class="tag tag-green">已单独同意</span>
              <span class="sc-consent-no">{{ activeConsent.consentNo }}</span>
            </div>
            <div class="tiny">签署时间：{{ activeConsent.signTime || '—' }}</div>
            <div class="tiny">有效期至：{{ activeConsent.expireDate || '—' }}</div>
            <div class="sc-scope-tags">
              <span v-for="l in activeConsent.scopeLabels" :key="l" class="tag tag-blue">{{ l }}</span>
            </div>
          </div>
          <van-button
            type="primary"
            block
            round
            :loading="submitting"
            data-testid="screen-consent-sign"
            style="margin-top: 14px"
            @click="startScreen"
          >
            开始本次筛查拍摄
          </van-button>
        </template>
        <template v-else>
          <div class="sc-pending-tip">当前尚未签署筛查视频单独同意，请阅读上述说明并勾选确认。</div>
          <van-checkbox
            v-model="checked"
            icon-size="18px"
            checked-color="#6725E8"
            class="sc-check"
            data-testid="screen-consent-check"
          >
            我已阅读并同意《儿童早期筛查视频拍摄与 AI 分析单独同意》，知晓筛查非医学诊断及视频保存规则
          </van-checkbox>
          <van-button
            type="primary"
            block
            round
            :disabled="!checked"
            :loading="submitting"
            data-testid="screen-consent-sign"
            style="margin-top: 14px"
            @click="startScreen"
          >
            同意并开始筛查拍摄
          </van-button>
        </template>
        <div class="tiny" style="margin-top: 8px; text-align: center">
          仅主监护人可签署；如已撤回筛查视频同意，可在此页面重新签署
        </div>
      </div>

      <div class="section-title" style="margin-top: 16px">
        <span>筛查记录 <small>{{ records.length }} 条</small></span>
        <small @click="loadAll">刷新</small>
      </div>
      <div v-if="loading" class="empty-box">
        <van-loading size="22" color="#6725E8">加载中…</van-loading>
      </div>
      <div v-else-if="records.length === 0" class="empty-box" data-testid="screen-records-empty">
        <van-icon name="video-o" style="font-size: 38px; color: #898493" />
        <div style="margin-top: 8px">尚无筛查记录</div>
        <div class="tiny" style="margin-top: 4px">完成同意并拍摄上传后，可在此查看三档结果与转介</div>
      </div>
      <div v-else class="sc-record-list" data-testid="screen-record-list">
        <div
          v-for="r in records"
          :key="r.id"
          class="card card-tight sc-record"
          :data-testid="`screen-record-${r.id}`"
          @click="openRecord(r)"
        >
          <div style="flex: 1">
            <div class="sc-record-no">{{ r.screenNo }}</div>
            <div class="tiny">{{ formatTime(r.createdAt) }}</div>
          </div>
          <span v-if="r.resultLabel" class="tag" :class="levelClass(r.resultLevel)">{{ r.resultLabel }}</span>
          <span class="tag" :class="statusClass(r.status)">{{ r.statusLabel }}</span>
          <van-icon name="arrow" color="#898493" />
        </div>
      </div>

      <div class="card sc-footer-tip">
        <div class="tiny" style="line-height: 1.8; color: #5C708E">
          <b>温馨提示：</b>筛查结果仅作为早期发展风险提示，不构成医学诊断。如孩子出现紧急情况，请及时就医。
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import {
  createScreenRecordApi,
  getConsentsApi,
  getScreenRecordsApi,
  signConsentApi,
  type ParentConsentRecord,
  type ParentScreenRecord,
} from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const route = useRoute();
const router = useRouter();
const store = useParentStore();

const checked = ref(false);
const submitting = ref(false);
const loading = ref(false);
const consents = ref<ParentConsentRecord[]>([]);
const records = ref<ParentScreenRecord[]>([]);

const activeChild = computed(() => {
  const rid = route.params.childId ? String(route.params.childId) : '';
  if (rid) {
    const found = store.children.find((c) => String(c.childId) === rid);
    if (found) return found;
  }
  return store.activeChild;
});

const childId = computed(() => (activeChild.value ? String(activeChild.value.childId) : ''));

const activeConsent = computed(() => {
  const today = new Date().toISOString().slice(0, 10);
  return (
    consents.value.find(
      (c) => c.status === '1' && (Number(c.scope) & 8) === 8 && (!c.expireDate || c.expireDate >= today),
    ) || null
  );
});

onMounted(async () => {
  try {
    await store.fetchChildren();
    if (route.params.childId) {
      store.setActiveChild(String(route.params.childId));
    }
  } catch {
    // 拦截器统一处理
  }
  await loadAll();
});

watch(
  () => route.params.childId,
  async () => {
    checked.value = false;
    await loadAll();
  },
);

async function loadAll() {
  if (!childId.value) return;
  loading.value = true;
  try {
    const [cs, rs] = await Promise.all([getConsentsApi(childId.value as any), getScreenRecordsApi(childId.value)]);
    consents.value = cs as unknown as ParentConsentRecord[];
    records.value = rs || [];
  } catch (e: any) {
    showFailToast(e?.message || '加载筛查信息失败');
  } finally {
    loading.value = false;
  }
}

async function switchChild(id: number | string) {
  store.setActiveChild(String(id));
  await router.replace(`/screen/consent/${String(id)}`);
}

async function startScreen() {
  if (!activeChild.value) {
    showFailToast('请先选择儿童');
    return;
  }
  if (!activeConsent.value && !checked.value) {
    showFailToast('请先勾选筛查视频单独同意');
    return;
  }
  submitting.value = true;
  try {
    if (!activeConsent.value) {
      await signConsentApi(childId.value, { scopeBit: 8 });
      showSuccessToast('已签署筛查视频单独同意');
    }
    const rec = await createScreenRecordApi({ childId: childId.value, birthDate: activeChild.value.birthDate });
    await router.push(`/screen/capture/${rec.id}`);
  } catch (e: any) {
    showFailToast(e?.message || '创建筛查记录失败');
  } finally {
    submitting.value = false;
  }
}

function openRecord(r: ParentScreenRecord) {
  if (r.status === '0') {
    void router.push(`/screen/capture/${r.id}`);
  } else {
    void router.push(`/screen/report/${r.id}`);
  }
}

function statusClass(status: string) {
  if (status === '2') return 'tag-green';
  if (status === '3') return 'tag-red';
  if (status === '4') return 'tag-gray';
  return 'tag-orange';
}

function levelClass(level?: string) {
  if (level === '3') return 'tag-red';
  if (level === '2') return 'tag-orange';
  return 'tag-green';
}

function formatTime(v?: string) {
  if (!v) return '—';
  return String(v).replace('T', ' ').slice(0, 16);
}
</script>

<style scoped>
.sc-hero {
  padding: 18px 16px;
  color: #FFFFFF;
  background: linear-gradient(135deg, #6725E8, #8B4BF2);
  border-radius: 18px;
  box-shadow: 0 8px 18px rgb(31 138 112 / 18%);
}

.sc-hero-title {
  font-size: 21px;
  font-weight: 800;
}

.sc-hero-sub {
  margin-top: 6px;
  font-size: 13px;
  line-height: 1.7;
  opacity: 0.92;
}

.sc-hero-tag {
  display: inline-block;
  padding: 3px 10px;
  margin-top: 10px;
  font-size: 12px;
  background: rgb(255 255 255 / 18%);
  border-radius: 999px;
}

.sc-children {
  display: flex;
  gap: 8px;
  margin: 12px 0;
  overflow-x: auto;
}

.sc-child-chip {
  padding: 6px 14px;
  font-size: 14px;
  color: #5C708E;
  white-space: nowrap;
  background: #FFFFFF;
  border: 1px solid #EDE7F5;
  border-radius: 999px;
}

.sc-child-chip.active {
  font-weight: 600;
  color: #6725E8;
  background: #EFE7FF;
  border-color: #E1D4FF;
}

.sc-card {
  margin-top: 12px;
}

.sc-section-title {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-bottom: 10px;
  font-size: 16px;
  font-weight: 700;
  color: #211D29;
}

.sc-p {
  margin: 0 0 10px;
  font-size: 14px;
  line-height: 1.8;
  color: #46546B;
}

.sc-warn {
  padding: 10px 12px;
  margin-bottom: 10px;
  font-size: 13px;
  line-height: 1.75;
  color: #6E5C00;
  background: #FFF4C2;
  border: 1px solid #FFD8CC;
  border-radius: 12px;
}

.sc-list {
  padding-left: 18px;
  margin: 0;
  font-size: 13px;
  line-height: 1.85;
  color: #46546B;
}

.sc-list li {
  margin-bottom: 4px;
}

.sc-signed {
  padding: 12px;
  background: #E8F9EF;
  border: 1px solid #E1D4FF;
  border-radius: 12px;
}

.sc-signed-row {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-bottom: 6px;
}

.sc-consent-no {
  font-size: 13px;
  font-weight: 600;
  color: #6725E8;
}

.sc-scope-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.sc-pending-tip {
  padding: 10px 12px;
  margin-bottom: 10px;
  font-size: 13px;
  color: #6E5C00;
  background: #FFF4C2;
  border-radius: 10px;
}

.sc-check {
  align-items: flex-start;
  font-size: 13px;
  line-height: 1.7;
}

.sc-record-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.sc-record {
  display: flex;
  gap: 8px;
  align-items: center;
}

.sc-record-no {
  font-size: 15px;
  font-weight: 600;
}

.sc-footer-tip {
  margin-top: 14px;
  background: #E8F9EF;
  border-style: dashed;
}
</style>
