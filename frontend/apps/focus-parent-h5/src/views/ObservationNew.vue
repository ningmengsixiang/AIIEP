<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showToast } from 'vant';
import type { ParentFamilyObservation } from '#/api/parent';
import {
  getParentFamilyObservationsApi,
  parentMediaUrl,
  submitParentFamilyObservationApi,
  uploadParentMediaApi,
} from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();
const TAG_OPTIONS = [
  { value: '1', label: '注意力' },
  { value: '2', label: '情绪' },
  { value: '3', label: '配合度' },
  { value: '4', label: '主动沟通' },
  { value: '5', label: '运动表现' },
  { value: '6', label: '其他' },
];
const STATUS_TONE: Record<string, string> = {
  '1': 'tag-orange',
  '2': 'tag-green',
  '3': 'tag-red',
};

const selectedChildId = ref<number | null>(null);
const showChildSheet = ref(false);
const scene = ref('1');
const behaviorTags = ref<string[]>([]);
const freqOrDuration = ref('');
const contextDesc = ref('');
const photoFileIds = ref<string[]>([]);
const photoPreviews = ref<{ id: string; url: string }[]>([]);
const uploading = ref(false);
const submitting = ref(false);
const loadingList = ref(false);
const records = ref<ParentFamilyObservation[]>([]);
const fileInput = ref<HTMLInputElement>();

const childActions = computed(() =>
  store.children.map((c) => ({
    name: `${c.nameMask}${c.childNo ? ` · ${c.childNo}` : ''}`,
    subname: c.isPrimary ? '主绑定儿童' : c.institutionName || '',
    childId: c.childId,
  })),
);
const selectedChild = computed(
  () => store.children.find((c) => c.childId === selectedChildId.value) || null,
);

function openChildSheet() {
  if (store.children.length <= 1) return;
  showChildSheet.value = true;
}
function onSelectChild(action: { childId?: number }) {
  if (action?.childId) {
    selectedChildId.value = action.childId;
    store.setActiveChild(action.childId);
    void loadRecords();
  }
}

function toggleTag(value: string) {
  const idx = behaviorTags.value.indexOf(value);
  if (idx >= 0) {
    behaviorTags.value.splice(idx, 1);
  } else {
    behaviorTags.value.push(value);
  }
}

async function loadRecords() {
  if (!selectedChildId.value) {
    records.value = [];
    return;
  }
  loadingList.value = true;
  try {
    records.value = (await getParentFamilyObservationsApi(String(selectedChildId.value))) ?? [];
  } catch {
    records.value = [];
  } finally {
    loadingList.value = false;
  }
}

function triggerPick() {
  if (photoFileIds.value.length >= 6 || uploading.value) {
    showToast('最多上传 6 张照片');
    return;
  }
  fileInput.value?.click();
}

async function onPickFiles(event: Event) {
  const input = event.target as HTMLInputElement;
  const files = Array.from(input.files ?? []);
  input.value = '';
  if (!files.length) return;
  const remain = 6 - photoFileIds.value.length;
  const picked = files.slice(0, remain);
  if (files.length > remain) {
    showToast('照片最多 6 张，已保留前 6 张');
  }
  uploading.value = true;
  try {
    for (const file of picked) {
      if (!file.type.startsWith('image/')) {
        showToast('仅支持上传照片');
        continue;
      }
      const res = await uploadParentMediaApi(file, 'image');
      photoFileIds.value.push(res.fileId);
      photoPreviews.value.push({ id: res.fileId, url: URL.createObjectURL(file) });
    }
    if (photoFileIds.value.length) {
      showToast('照片上传成功');
    }
  } catch (error: any) {
    showToast(error?.message || '照片上传失败');
  } finally {
    uploading.value = false;
  }
}

function removePhoto(id: string) {
  photoFileIds.value = photoFileIds.value.filter((x) => x !== id);
  const item = photoPreviews.value.find((p) => p.id === id);
  if (item) {
    URL.revokeObjectURL(item.url);
  }
  photoPreviews.value = photoPreviews.value.filter((p) => p.id !== id);
}

function resetForm() {
  scene.value = '1';
  behaviorTags.value = [];
  freqOrDuration.value = '';
  contextDesc.value = '';
  photoPreviews.value.forEach((p) => URL.revokeObjectURL(p.url));
  photoPreviews.value = [];
  photoFileIds.value = [];
}

async function submit() {
  if (!selectedChildId.value) {
    showToast('请先绑定儿童');
    return;
  }
  if (!['1', '2'].includes(scene.value)) {
    showToast('请选择场景');
    return;
  }
  if (!behaviorTags.value.length) {
    showToast('请至少选择 1 个行为标签');
    return;
  }
  if (!freqOrDuration.value.trim()) {
    showToast('请填写频次或时长');
    return;
  }
  if (!contextDesc.value.trim()) {
    showToast('请填写孩子的具体表现');
    return;
  }
  if (uploading.value) {
    showToast('照片仍在上传，请稍候');
    return;
  }
  submitting.value = true;
  try {
    await submitParentFamilyObservationApi({
      childId: selectedChildId.value,
      scene: scene.value,
      behaviorTags: [...behaviorTags.value],
      freqOrDuration: freqOrDuration.value.trim(),
      contextDesc: contextDesc.value.trim(),
      photoFileIds: [...photoFileIds.value],
    });
    showToast('家庭观察已提交');
    resetForm();
    await loadRecords();
  } catch (error: any) {
    showToast(error?.message || '提交失败，请稍后重试');
  } finally {
    submitting.value = false;
  }
}

onMounted(async () => {
  await store.ensureSession().catch(() => {});
  selectedChildId.value = store.activeChild?.childId ?? store.children[0]?.childId ?? null;
  await loadRecords();
});
</script>

<template>
  <div class="page">
    <van-nav-bar title="家庭观察记录" fixed left-arrow placeholder @click-left="router.back()" />

    <div class="page-pad obs-page">
      <div class="obs-hero">
        <div class="obs-hero-title">记录孩子在家的真实表现</div>
        <div class="obs-hero-sub">治疗师可查看并复核；观察记录仅作照护参考，不用于诊断评分</div>
      </div>

      <div v-if="!selectedChildId" class="empty-box" style="margin-top: 40px">
        <van-icon name="friends-o" style="font-size: 42px; color: #898493" />
        <div style="margin-top: 8px">暂未绑定儿童，无法提交观察记录</div>
        <van-button class="obs-back-home-btn" plain round size="small" style="margin-top: 14px" @click="router.replace('/me')">
          去绑定儿童
        </van-button>
      </div>

      <template v-else>
        <div class="card obs-form-card">
          <div class="obs-field-label">儿童</div>
          <div class="obs-child-select" @click="openChildSheet">
            <span>{{ selectedChild?.nameMask || '请选择儿童' }}</span>
            <span v-if="selectedChild?.childNo" class="obs-child-no">{{ selectedChild.childNo }}</span>
            <van-icon v-if="store.children.length > 1" name="arrow" />
          </div>

          <div class="obs-field-label">观察场景 <em>*</em></div>
          <van-radio-group v-model="scene" class="obs-scene-radio" direction="horizontal">
            <van-radio name="1">家庭</van-radio>
            <van-radio name="2">外出</van-radio>
          </van-radio-group>

          <div class="obs-field-label">行为标签（可多选） <em>*</em></div>
          <div class="obs-tag-grid">
            <span
              v-for="tag in TAG_OPTIONS"
              :key="tag.value"
              class="obs-tag-chip"
              :class="{ active: behaviorTags.includes(tag.value) }"
              :data-tag="tag.value"
              @click="toggleTag(tag.value)"
            >{{ tag.label }}</span>
          </div>

          <div class="obs-field-label">频次 / 时长 <em>*</em></div>
          <van-field
            v-model="freqOrDuration"
            class="obs-freq-input"
            maxlength="100"
            placeholder="例如：每天 1 次 / 每次 10 分钟"
          />

          <div class="obs-field-label">具体表现 <em>*</em></div>
          <van-field
            v-model="contextDesc"
            class="obs-desc-input"
            maxlength="1000"
            placeholder="描述当时发生了什么、孩子怎么反应、持续多久等"
            rows="4"
            show-word-limit
            type="textarea"
          />

          <div class="obs-field-label">现场照片（最多 6 张，选填）</div>
          <input
            ref="fileInput"
            accept="image/*"
            class="obs-file-input"
            multiple
            type="file"
            @change="onPickFiles"
          />
          <div class="obs-photo-grid">
            <div v-for="(p, idx) in photoPreviews" :key="p.id" class="obs-photo-item">
              <img :alt="`观察照片${idx + 1}`" :src="p.url" />
              <button class="obs-photo-remove" type="button" @click="removePhoto(p.id)">×</button>
            </div>
            <button
              v-if="photoPreviews.length < 6"
              class="obs-photo-add"
              type="button"
              @click="triggerPick"
            >
              <van-icon name="photograph" />
              <span>{{ uploading ? '上传中…' : '添加照片' }}</span>
            </button>
          </div>

          <div class="obs-consent-tip">
            提交后，已绑定儿童的家长与治疗师可查看该记录，并同步为只读观察摘要，不进入评估计分。
          </div>

          <van-button
            block
            class="obs-submit-btn"
            :loading="submitting"
            round
            type="primary"
            @click="submit"
          >
            提交家庭观察
          </van-button>
        </div>

        <div class="section-title">
          <span>我的家庭观察</span>
          <small>{{ records.length }} 条</small>
        </div>
        <div v-if="loadingList && !records.length" class="empty-box">
          <van-loading size="20" color="#6725E8">加载中…</van-loading>
        </div>
        <div v-else-if="!records.length" class="empty-box" style="padding: 24px 0">
          <div class="tiny">还没有提交过家庭观察</div>
        </div>
        <div v-else class="obs-record-list">
          <div
            v-for="r in records"
            :key="r.id"
            class="card obs-record-card"
            :data-obs-id="r.id"
          >
            <div class="obs-record-head">
              <span class="tag tag-blue">{{ r.sceneLabel }}</span>
              <span class="tag" :class="STATUS_TONE[r.status] || 'tag-gray'">{{ r.statusLabel }}</span>
              <span class="obs-record-time">{{ (r.createTime || '').slice(0, 16) }}</span>
            </div>
            <div class="obs-record-tags">{{ (r.behaviorLabels || []).join('、') }} · {{ r.freqOrDuration }}</div>
            <div class="obs-record-desc">{{ r.contextDesc }}</div>
            <div v-if="r.photoFileIds?.length" class="obs-record-photos">
              <a v-for="fid in r.photoFileIds" :key="fid" :href="parentMediaUrl(fid)" target="_blank">
                <img :alt="'家庭观察照片'" :src="parentMediaUrl(fid)" />
              </a>
            </div>
            <div v-if="r.reviewComment" class="obs-record-review">
              <b>治疗师复核意见：</b>{{ r.reviewComment }}
            </div>
          </div>
        </div>
      </template>
    </div>

    <van-action-sheet
      v-model:show="showChildSheet"
      :actions="childActions"
      cancel-text="取消"
      close-on-click-action
      title="选择儿童"
      @select="onSelectChild"
    />
  </div>
</template>

<style scoped>
.obs-page {
  padding-top: 12px;
}

.obs-hero {
  padding: 14px 16px;
  color: #FFFFFF;
  background: linear-gradient(135deg, #6725E8, #8B4BF2);
  border-radius: 14px;
}

.obs-hero-title {
  font-size: 18px;
  font-weight: 700;
}

.obs-hero-sub {
  margin-top: 4px;
  font-size: 12px;
  line-height: 1.6;
  opacity: 0.92;
}

.obs-form-card {
  padding: 14px;
  margin-top: 12px;
}

.obs-field-label {
  margin: 10px 0 6px;
  font-size: 13px;
  font-weight: 600;
  color: #46546B;
}

.obs-field-label em {
  font-style: normal;
  color: #D97757;
}

.obs-child-select {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 10px 12px;
  font-size: 14px;
  color: #211D29;
  background: #F8F7FA;
  border-radius: 8px;
}

.obs-child-no {
  flex: 1;
  font-size: 12px;
  color: #898493;
}

.obs-scene-radio {
  padding: 2px 0 4px;
}

.obs-tag-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.obs-tag-chip {
  padding: 6px 12px;
  font-size: 13px;
  color: #46546B;
  background: #EDE7F5;
  border-radius: 16px;
}

.obs-tag-chip.active {
  font-weight: 600;
  color: #FFFFFF;
  background: #6725E8;
}

.obs-freq-input,
.obs-desc-input {
  padding: 8px 10px;
  background: #F8F7FA;
  border-radius: 8px;
}

.obs-file-input {
  display: none;
}

.obs-photo-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.obs-photo-item {
  position: relative;
  width: 74px;
  height: 74px;
}

.obs-photo-item img {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 8px;
}

.obs-photo-remove {
  position: absolute;
  top: -6px;
  right: -6px;
  width: 20px;
  height: 20px;
  padding: 0;
  font-size: 14px;
  line-height: 18px;
  color: #FFFFFF;
  background: #D97757;
  border: none;
  border-radius: 50%;
}

.obs-photo-add {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: center;
  justify-content: center;
  width: 74px;
  height: 74px;
  font-size: 11px;
  color: #898493;
  background: #F8F7FA;
  border: 1px dashed #EDE7F5;
  border-radius: 8px;
}

.obs-consent-tip {
  padding: 8px 10px;
  margin: 12px 0;
  font-size: 11px;
  line-height: 1.6;
  color: #6E5C00;
  background: #FFF4C2;
  border-radius: 6px;
}

.obs-record-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.obs-record-card {
  padding: 12px 14px;
}

.obs-record-head {
  display: flex;
  gap: 6px;
  align-items: center;
}

.obs-record-time {
  margin-left: auto;
  font-size: 11px;
  color: #898493;
}

.obs-record-tags {
  margin-top: 6px;
  font-size: 13px;
  font-weight: 600;
  color: #46546B;
}

.obs-record-desc {
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.7;
  color: #5C708E;
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.obs-record-photos {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}

.obs-record-photos img {
  width: 64px;
  height: 64px;
  object-fit: cover;
  border-radius: 6px;
}

.obs-record-review {
  padding: 8px 10px;
  margin-top: 8px;
  font-size: 12px;
  line-height: 1.6;
  color: #46546B;
  overflow-wrap: anywhere;
  background: #E8F9EF;
  border-radius: 6px;
}
</style>
