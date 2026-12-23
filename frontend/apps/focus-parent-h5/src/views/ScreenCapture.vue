<template>
  <div class="page screen-capture-page" data-testid="screen-capture-page">
    <van-nav-bar title="拍摄采集" fixed left-arrow placeholder @click-left="onBack" />

    <div class="page-pad" style="padding-top: 12px">
      <div v-if="loading" class="empty-box">
        <van-loading size="22" color="#6725E8">加载筛查记录…</van-loading>
      </div>

      <div v-else-if="loadError" class="empty-box" data-testid="screen-capture-error">
        <van-icon name="warning-o" style="font-size: 40px; color: #FF9F18" />
        <div style="margin-top: 8px">{{ loadError }}</div>
        <van-button size="small" type="primary" plain style="margin-top: 12px" @click="router.replace('/screen/consent')">
          返回筛查首页
        </van-button>
      </div>

      <template v-else-if="detail">
        <div class="cap-head card">
          <div class="cap-head-row">
            <div>
              <div class="cap-title">亲子互动拍摄</div>
              <div class="tiny">{{ detail.screenNo }} · {{ detail.childNameMask }}</div>
            </div>
            <span class="tag" :class="statusClass(detail.status)">{{ detail.statusLabel }}</span>
          </div>
          <div class="cap-statement" data-testid="screen-capture-statement">{{ detail.statement }}</div>
        </div>

        <template v-if="detail.status === '0'">
          <div class="card cap-guide">
            <div class="cap-sec-title"><van-icon name="photograph" /> 拍摄指引</div>
            <div class="cap-guide-grid">
              <div class="cap-guide-item">
                <div class="cap-guide-ico green"><van-icon name="clock-o" /></div>
                <div>
                  <div class="cap-guide-t">2–4 分钟</div>
                  <div class="tiny">建议约 3 分钟亲子互动</div>
                </div>
              </div>
              <div class="cap-guide-item">
                <div class="cap-guide-ico orange"><van-icon name="bulb-o" /></div>
                <div>
                  <div class="cap-guide-t">光线充足</div>
                  <div class="tiny">面向明亮处，避免逆光</div>
                </div>
              </div>
              <div class="cap-guide-item">
                <div class="cap-guide-ico blue"><van-icon name="smile-o" /></div>
                <div>
                  <div class="cap-guide-t">正面入镜</div>
                  <div class="tiny">儿童脸部清晰、无遮挡</div>
                </div>
              </div>
              <div class="cap-guide-item">
                <div class="cap-guide-ico purple"><van-icon name="phone-o" /></div>
                <div>
                  <div class="cap-guide-t">画面稳定</div>
                  <div class="tiny">手机固定，避免剧烈晃动</div>
                </div>
              </div>
            </div>
            <div class="cap-privacy-tip">
              <van-icon name="shield-o" /> 视频仅用于本次筛查分析，不保存人脸识别特征；默认分析完成即删除视频。
            </div>
          </div>

          <div class="card cap-upload">
            <div class="cap-sec-title"><van-icon name="video-o" /> 选择并上传视频</div>
            <input
              ref="fileInput"
              type="file"
              accept="video/*"
              class="cap-file-input"
              data-testid="screen-file-input"
              @change="onFileChange"
            />
            <div class="cap-file-row">
              <van-button plain type="primary" icon="plus" data-testid="screen-choose-file" @click="fileInput?.click()">
                选择视频文件
              </van-button>
              <div class="cap-file-meta">
                <template v-if="file">
                  <div class="cap-file-name">{{ file.name }}</div>
                  <div class="tiny">{{ formatSize(file.size) }} · 已就绪</div>
                </template>
                <span v-else class="tiny">支持 MP4 / MOV 等常见视频格式，单个视频不超过 500MB</span>
              </div>
            </div>

            <div class="cap-metrics">
              <div class="cap-metrics-head" @click="showMetrics = !showMetrics">
                <span>本机预检指标</span>
                <span class="tiny">{{ showMetrics ? '收起' : '展开（演示/调试）' }} <van-icon :name="showMetrics ? 'arrow-up' : 'arrow-down'" /></span>
              </div>
              <div v-if="showMetrics" class="cap-metrics-body">
                <div class="cap-metric-row">
                  <label>视频时长（秒）</label>
                  <input v-model.number="metrics.durationSec" type="number" min="1" max="600" data-testid="screen-metric-duration" />
                </div>
                <div class="cap-metric-row">
                  <label>光线评分（0–100）</label>
                  <input v-model.number="metrics.lightingScore" type="number" min="0" max="100" data-testid="screen-metric-lighting" />
                </div>
                <div class="cap-metric-row">
                  <label>清晰度评分（0–100）</label>
                  <input v-model.number="metrics.blurScore" type="number" min="0" max="100" data-testid="screen-metric-blur" />
                </div>
                <div class="cap-metric-row">
                  <label>检测到儿童人脸</label>
                  <input v-model="metrics.faceDetected" type="checkbox" data-testid="screen-metric-face" />
                </div>
                <div class="cap-metric-row">
                  <label>画面存在遮挡</label>
                  <input v-model="metrics.occluded" type="checkbox" data-testid="screen-metric-occluded" />
                </div>
              </div>
            </div>

            <div v-if="errorMsg" class="cap-error" data-testid="screen-precheck-error">
              <div class="cap-error-title"><van-icon name="warning-o" /> 预检或提交未通过</div>
              <div class="cap-error-msg">{{ errorMsg }}</div>
              <div class="tiny" style="margin-top: 4px">请根据提示调整后重新选择视频或修改预检指标再次提交。</div>
            </div>

            <div v-if="uploading" class="cap-progress" data-testid="screen-upload-progress">
              <van-progress :percentage="progress" stroke-width="8" color="#6725E8" />
              <div class="tiny" style="margin-top: 6px">{{ progressText }}</div>
            </div>

            <van-button
              type="primary"
              block
              round
              :loading="submitting"
              :disabled="!file || uploading"
              data-testid="screen-submit-btn"
              style="margin-top: 14px"
              @click="doSubmit"
            >
              {{ uploadedJobId ? '重新提交分析' : '上传视频并开始分析' }}
            </van-button>
            <div class="tiny" style="margin-top: 8px; text-align: center">
              提交即表示您确认视频为本人儿童的真实互动记录，并同意用于本次筛查分析
            </div>
          </div>

          <div v-if="detail.videoDeleted" class="card cap-deleted">
            <van-icon name="delete-o" /> 该记录视频已删除（{{ detail.videoDeleteReasonLabel || '已删除' }}），如需筛查请返回首页重新发起。
          </div>
        </template>

        <div v-else class="card cap-other" data-testid="screen-capture-other-status">
          <div class="cap-sec-title">当前记录状态：{{ detail.statusLabel }}</div>
          <div class="tiny" style="line-height: 1.8">
            <template v-if="detail.status === '1'">视频正在分析中，可前往报告页查看分析进度。</template>
            <template v-else-if="detail.status === '2'">本次筛查已完成，可查看三档报告与转介机构。</template>
            <template v-else-if="detail.status === '3'">本次分析失败：{{ detail.failReason || '分析失败，请重试' }}</template>
            <template v-else>该筛查记录已作废，不可继续拍摄或分析。</template>
          </div>
          <div class="cap-other-actions">
            <van-button
              v-if="detail.status === '1' || detail.status === '2' || detail.status === '3'"
              type="primary"
              round
              data-testid="screen-goto-report"
              @click="router.replace(`/screen/report/${detail.id}`)"
            >
              查看筛查报告
            </van-button>
            <van-button plain round @click="router.replace('/screen/consent')">返回筛查首页</van-button>
          </div>
        </div>
      </template>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import {
  createScreenVideoTokenApi,
  getScreenRecordDetailApi,
  submitScreenRecordApi,
  uploadScreenChunkApi,
  type ParentScreenDetail,
} from '#/api/parent';

const route = useRoute();
const router = useRouter();

const recordId = ref(String(route.params.recordId || route.params.id || ''));
const loading = ref(true);
const loadError = ref('');
const detail = ref<ParentScreenDetail | null>(null);
const fileInput = ref<HTMLInputElement | null>(null);
const file = ref<File | null>(null);
const uploadedJobId = ref('');
const submitting = ref(false);
const uploading = ref(false);
const progress = ref(0);
const progressText = ref('');
const errorMsg = ref('');
const showMetrics = ref(false);

const metrics = reactive({
  durationSec: 180,
  lightingScore: 85,
  blurScore: 82,
  faceDetected: true,
  occluded: false,
});

onMounted(async () => {
  if (!recordId.value) {
    loadError.value = '缺少筛查记录编号，请返回首页重新发起筛查';
    loading.value = false;
    return;
  }
  await loadDetail();
});

watch(
  () => route.params.recordId,
  async (id) => {
    const next = String(id || route.params.id || '');
    if (!next || next === recordId.value) return;
    recordId.value = next;
    file.value = null;
    uploadedJobId.value = '';
    errorMsg.value = '';
    await loadDetail();
  },
);

async function loadDetail() {
  loading.value = true;
  loadError.value = '';
  try {
    const d = await getScreenRecordDetailApi(recordId.value);
    detail.value = d;
    if (d.status === '2') {
      await router.replace(`/screen/report/${d.id}`);
    }
  } catch (e: any) {
    loadError.value = e?.message || '筛查记录不存在或无权访问';
  } finally {
    loading.value = false;
  }
}

function onFileChange(ev: Event) {
  const input = ev.target as HTMLInputElement;
  const f = input.files?.[0] || null;
  file.value = f;
  uploadedJobId.value = '';
  errorMsg.value = '';
  progress.value = 0;
}

function formatSize(size: number) {
  if (size < 1024 * 1024) return `${Math.max(1, Math.round(size / 1024))} KB`;
  return `${(size / 1024 / 1024).toFixed(2)} MB`;
}

async function doSubmit() {
  if (!detail.value) return;
  if (!file.value) {
    showFailToast('请先选择视频文件');
    return;
  }
  if (!metrics.durationSec || !metrics.faceDetected) {
    // 仍交给后端预检返回具体原因，但这里避免空值
  }
  errorMsg.value = '';
  submitting.value = true;
  try {
    if (!uploadedJobId.value) {
      uploading.value = true;
      progress.value = 2;
      progressText.value = '正在获取上传凭证…';
      const token = await createScreenVideoTokenApi(recordId.value);
      const partSize = token.partSize || 5 * 1024 * 1024;
      const totalChunks = Math.max(1, Math.ceil(file.value.size / partSize));
      for (let i = 0; i < totalChunks; i += 1) {
        progressText.value = `正在上传视频分片 ${i + 1}/${totalChunks}…`;
        const blob = file.value.slice(i * partSize, Math.min(file.value.size, (i + 1) * partSize));
        const fd = new FormData();
        fd.append('file', blob, file.value.name || 'screen.mp4');
        fd.append('chunkIndex', String(i));
        fd.append('totalChunks', String(totalChunks));
        fd.append('uploadToken', token.uploadToken);
        await uploadScreenChunkApi(token.jobId, fd);
        progress.value = Math.round(((i + 1) / totalChunks) * 70);
      }
      uploadedJobId.value = token.jobId;
      uploading.value = false;
      progress.value = 80;
      progressText.value = '视频上传完成，正在提交预检与分析…';
    } else {
      progress.value = 80;
      progressText.value = '正在重新提交预检与分析…';
    }
    const res = await submitScreenRecordApi(recordId.value, {
      durationSec: Number(metrics.durationSec),
      lightingScore: Number(metrics.lightingScore),
      faceDetected: Boolean(metrics.faceDetected),
      occluded: Boolean(metrics.occluded),
      blurScore: Number(metrics.blurScore),
    });
    progress.value = 100;
    progressText.value = '分析完成，正在打开报告…';
    detail.value = res;
    showSuccessToast('分析完成');
    await router.replace(`/screen/report/${res.id}`);
  } catch (e: any) {
    errorMsg.value = e?.message || '上传或提交失败，请稍后重试';
    // 预检失败（40911）时服务端记录仍待拍摄，保留已上传任务以便修改指标后再次提交
    if (e?.code === 40911) {
      progress.value = 0;
    } else if (e?.code === 40910 || e?.code === 404) {
      uploadedJobId.value = '';
    }
  } finally {
    uploading.value = false;
    submitting.value = false;
  }
}

function statusClass(status: string) {
  if (status === '2') return 'tag-green';
  if (status === '3') return 'tag-red';
  if (status === '4') return 'tag-gray';
  return 'tag-orange';
}

function onBack() {
  if (window.history.length > 1) {
    router.back();
  } else {
    void router.replace('/screen/consent');
  }
}
</script>

<style scoped>
.cap-head {
  padding: 14px;
}

.cap-head-row {
  display: flex;
  gap: 8px;
  align-items: flex-start;
  justify-content: space-between;
}

.cap-title {
  font-size: 19px;
  font-weight: 800;
}

.cap-statement {
  padding: 9px 11px;
  margin-top: 10px;
  font-size: 12px;
  line-height: 1.7;
  color: #6E5C00;
  background: #FFF4C2;
  border: 1px solid #FFD8CC;
  border-radius: 10px;
}

.cap-guide {
  margin-top: 12px;
}

.cap-sec-title {
  display: flex;
  gap: 6px;
  align-items: center;
  margin-bottom: 12px;
  font-size: 16px;
  font-weight: 700;
}

.cap-guide-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 10px;
}

.cap-guide-item {
  display: flex;
  gap: 8px;
  align-items: center;
  padding: 10px;
  background: #F8F7FA;
  border-radius: 12px;
}

.cap-guide-ico {
  display: flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 34px;
  height: 34px;
  font-size: 18px;
  border-radius: 10px;
}

.cap-guide-ico.green {
  color: #6725E8;
  background: #EFE7FF;
}

.cap-guide-ico.orange {
  color: #6E5C00;
  background: #FFF4C2;
}

.cap-guide-ico.blue {
  color: #176FA9;
  background: #DCEFFD;
}

.cap-guide-ico.purple {
  color: #6725E8;
  background: #EFE7FF;
}

.cap-guide-t {
  font-size: 14px;
  font-weight: 600;
}

.cap-privacy-tip {
  padding: 9px 10px;
  margin-top: 12px;
  font-size: 12px;
  line-height: 1.7;
  color: #12703C;
  background: #EFE7FF;
  border-radius: 10px;
}

.cap-upload {
  margin-top: 12px;
}

.cap-file-input {
  position: absolute;
  width: 1px;
  height: 1px;
  overflow: hidden;
  opacity: 0;
}

.cap-file-row {
  display: flex;
  gap: 10px;
  align-items: center;
}

.cap-file-meta {
  flex: 1;
  min-width: 0;
}

.cap-file-name {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 14px;
  font-weight: 600;
  white-space: nowrap;
}

.cap-metrics {
  margin-top: 14px;
  overflow: hidden;
  background: #F8F7FA;
  border: 1px solid #EDE7F5;
  border-radius: 12px;
}

.cap-metrics-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
}

.cap-metrics-body {
  padding: 2px 12px 10px;
}

.cap-metric-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 6px 0;
  font-size: 13px;
  border-top: 1px dashed #EDE7F5;
}

.cap-metric-row input[type='number'] {
  width: 92px;
  height: 32px;
  padding: 0 8px;
  text-align: right;
  border: 1px solid #EDE7F5;
  border-radius: 8px;
}

.cap-metric-row input[type='checkbox'] {
  width: 18px;
  height: 18px;
  accent-color: #6725E8;
}

.cap-error {
  padding: 10px 12px;
  margin-top: 12px;
  color: #9C3B24;
  background: #FFF0E8;
  border: 1px solid #FFD8CC;
  border-radius: 10px;
}

.cap-error-title {
  font-size: 14px;
  font-weight: 700;
}

.cap-error-msg {
  margin-top: 4px;
  font-size: 13px;
  line-height: 1.7;
}

.cap-progress {
  margin-top: 12px;
}

.cap-deleted {
  margin-top: 12px;
  font-size: 13px;
  color: #6E5C00;
  background: #FFF4C2;
}

.cap-other {
  margin-top: 12px;
}

.cap-other-actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
}
</style>
