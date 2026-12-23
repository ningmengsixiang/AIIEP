<template>
  <div class="page">
    <van-nav-bar title="任务详情" left-arrow fixed placeholder @click-left="goBack" />

    <div v-if="loading && !task" class="empty-box" style="padding-top: 80px">
      <van-loading size="22" color="#6725E8">加载中…</van-loading>
    </div>

    <div v-else-if="!task" class="empty-box" style="padding-top: 80px">
      <van-icon name="warning-o" style="font-size: 44px; color: #898493" />
      <div style="margin-top: 8px">任务不存在或无权查看</div>
      <van-button size="small" round style="margin-top: 14px" @click="router.push('/task')">返回任务列表</van-button>
    </div>

    <div v-else class="page-pad task-detail" data-testid="task-detail">
      <div class="detail-head-card">
        <div class="task-card-head">
          <span class="task-no">{{ task.taskNo }}</span>
          <div class="task-tags">
            <span v-if="task.lateFlag" class="tag tag-orange">补卡</span>
            <span class="tag" :class="statusTagClass(task.status)">{{ task.statusLabel }}</span>
          </div>
        </div>
        <div class="detail-title">{{ task.title }}</div>
        <div v-if="task.goalDesc" class="detail-goal">
          <van-icon name="aim" /> 对应短期目标：{{ task.goalDesc }}
        </div>
        <div class="detail-info-grid">
          <div class="detail-info-item">
            <span>儿童</span>
            <b>{{ task.childNameMask || '—' }}</b>
          </div>
          <div class="detail-info-item">
            <span>截止日期</span>
            <b>{{ task.dueDate || '—' }}</b>
          </div>
          <div class="detail-info-item">
            <span>建议频次</span>
            <b>{{ task.frequency || '—' }}</b>
          </div>
          <div class="detail-info-item">
            <span>建议时长</span>
            <b>{{ task.suggestDurationMin ? `${task.suggestDurationMin} 分钟` : '—' }}</b>
          </div>
          <div class="detail-info-item">
            <span>下发人</span>
            <b>{{ task.issuerName || '治疗师' }}</b>
          </div>
          <div class="detail-info-item">
            <span>来源</span>
            <b>{{ task.sourceLabel || '治疗师/医师' }}</b>
          </div>
        </div>
        <div v-if="task.description" class="detail-desc">{{ task.description }}</div>
        <div v-if="task.checkinRequire" class="detail-require">
          <div class="detail-require-title"><van-icon name="edit" /> 打卡要求</div>
          <div>{{ task.checkinRequire }}</div>
        </div>
      </div>

      <div v-if="task.mediaIds && task.mediaIds.length > 0" class="card">
        <div class="detail-section-title">示范内容</div>
        <div class="media-grid">
          <div v-for="id in task.imageIds" :key="id" class="media-thumb" @click="previewImage(id)">
            <img :src="parentMediaUrl(id)" alt="示范图片" />
          </div>
        </div>
        <div v-for="id in task.videoIds" :key="id" class="media-video">
          <video :src="parentMediaUrl(id)" controls playsinline preload="metadata" />
        </div>
      </div>

      <div v-if="!task.consentHomeTask" class="consent-warning">
        <van-icon name="warning-o" />
        <div>
          监护人尚未同意「家庭任务与打卡」范围，暂不能提交打卡。请在授权中心查看同意记录或联系机构更新知情同意。
        </div>
      </div>

      <div v-if="task.lateWindow && task.canCheckin" class="late-warning">
        <van-icon name="clock-o" />
        <div>
          本任务已超过截止时间，处于 <b>48 小时补卡窗口</b> 内（最晚 {{ task.lateDeadline || '—' }}）。现在提交将标记为「补卡」，提交后回到待点评。
        </div>
      </div>

      <!-- 打卡表单 -->
      <div v-if="task.canCheckin" class="card checkin-form" data-testid="checkin-form">
        <div class="detail-section-title">居家打卡</div>
        <div class="form-label">完成度 <i>*</i></div>
        <van-radio-group v-model="form.completion" direction="horizontal" class="completion-group">
          <van-radio name="1" icon-size="18px">完成</van-radio>
          <van-radio name="2" icon-size="18px">部分完成</van-radio>
          <van-radio name="3" icon-size="18px">未完成</van-radio>
        </van-radio-group>

        <div class="form-label">打卡文字</div>
        <van-field
          v-model="form.contentText"
          class="checkin-text"
          type="textarea"
          rows="3"
          maxlength="500"
          show-word-limit
          autosize
          placeholder="记录孩子今天的完成情况、专注表现或遇到的困难（选填，与照片/视频至少填一项）"
        />

        <div class="form-label">照片（最多 6 张，选填）</div>
        <div class="upload-grid">
          <div v-for="(img, idx) in imageFiles" :key="img.fileId" class="upload-thumb">
            <img :src="img.preview" alt="打卡照片" />
            <span class="upload-del" @click="removeImage(idx)"><van-icon name="cross" /></span>
          </div>
          <div v-if="imageFiles.length + (videoFile ? 1 : 0) < 6" class="upload-add" @click="pickImages">
            <van-icon name="photograph" />
            <span>添加照片</span>
          </div>
        </div>
        <input ref="imageInput" type="file" accept="image/*" multiple hidden @change="onImagesPicked" />

        <div class="form-label">短视频（选填，最多 1 个，≤30 秒）</div>
        <div v-if="!videoFile" class="upload-video-btn" @click="pickVideo">
          <van-icon name="video-o" />
          <span>选择短视频（不超过 30 秒）</span>
        </div>
        <div v-else class="video-preview-box">
          <video :src="videoFile.preview" controls playsinline preload="metadata" />
          <div class="video-preview-meta">
            <span>{{ videoFile.name }} · {{ videoFile.durationSec }} 秒</span>
            <van-button size="mini" plain type="danger" @click="removeVideo">移除</van-button>
          </div>
        </div>
        <input ref="videoInput" type="file" accept="video/*" hidden @change="onVideoPicked" />

        <div v-if="imageFiles.length > 0 || videoFile" class="purpose-notice">
          <div class="purpose-title"><van-icon name="shield-o" /> 照片 / 短视频用途单独告知</div>
          <div class="purpose-text">
            您上传的照片 / 短视频<b>仅用于本次家庭训练打卡记录与治疗师点评</b>，不会用于其他用途或公开展示。
            上传前系统会压缩照片；短视频请控制在 30 秒以内。您可以随时联系机构撤回授权。
          </div>
          <van-checkbox v-model="form.purposeAck" class="purpose-check" icon-size="18px">
            我已阅读并同意上述照片 / 视频用途说明
          </van-checkbox>
        </div>

        <van-button
          block
          round
          type="primary"
          color="#6725E8"
          class="submit-checkin-btn"
          :loading="submitting"
          @click="submitCheckin"
        >
          {{ task.lateWindow ? '提交补卡' : '提交打卡' }}
        </van-button>
        <div class="tiny" style="margin-top: 8px; text-align: center">
          提交后任务进入「待点评」，已点评后打卡不可修改，可追加留言。
        </div>
      </div>

      <div v-else-if="task.hasCheckin" class="card checkin-status-card">
        <div class="checkin-status-icon"><van-icon name="passed" /></div>
        <div>
          <div style="font-weight: 600">
            {{ task.status === '2' ? '治疗师已完成点评' : '已提交打卡，等待治疗师点评' }}
          </div>
          <div class="tiny" style="margin-top: 3px">
            {{ task.completionLabel || '完成' }} · {{ formatTime(task.checkinAt) }}
            <template v-if="task.lateFlag"> · 补卡</template>
          </div>
          <div class="tiny" style="margin-top: 3px">
            {{ task.status === '2' ? '打卡内容不可修改，可在下方追加留言。' : '治疗师点评后会显示在下方，请耐心等待。' }}
          </div>
        </div>
      </div>

      <!-- 打卡记录 -->
      <div v-if="task.checkins && task.checkins.length > 0" class="card">
        <div class="detail-section-title">打卡记录</div>
        <div v-for="c in task.checkins" :key="c.id" class="checkin-record" :data-checkin-id="c.id">
          <div class="checkin-record-head">
            <span class="tag" :class="c.completion === '1' ? 'tag-green' : c.completion === '2' ? 'tag-blue' : 'tag-gray'">
              {{ c.completionLabel }}
            </span>
            <span v-if="c.lateFlag === '1'" class="tag tag-orange">补卡</span>
            <span class="checkin-time">{{ formatTime(c.checkinAt) }}</span>
          </div>
          <div v-if="c.contentText" class="checkin-text-body">{{ c.contentText }}</div>
          <div v-if="c.imageIds && c.imageIds.length > 0" class="media-grid">
            <div v-for="id in c.imageIds" :key="id" class="media-thumb" @click="previewImage(id)">
              <img :src="parentMediaUrl(id)" alt="打卡照片" />
            </div>
          </div>
          <div v-for="id in c.videoIds || []" :key="id" class="media-video">
            <video :src="parentMediaUrl(id)" controls playsinline preload="metadata" />
            <div v-if="c.mediaDurationSec" class="tiny" style="margin-top: 4px">视频时长 {{ c.mediaDurationSec }} 秒</div>
          </div>
        </div>
      </div>

      <!-- 治疗师点评 -->
      <div class="card" data-testid="comments-card">
        <div class="detail-section-title">治疗师点评</div>
        <div v-if="!task.comments || task.comments.length === 0" class="tiny">暂无点评，治疗师会在查看打卡后给出居家指导建议。</div>
        <div v-for="c in task.comments || []" :key="c.id" class="comment-item" :class="{ parent: c.authorType === 'parent' }">
          <div class="comment-head">
            <span class="comment-avatar" :class="c.authorType === 'parent' ? 'parent' : 'therapist'">
              {{ c.authorType === 'parent' ? '家' : '师' }}
            </span>
            <span class="comment-author">{{ c.authorName }}</span>
            <span class="tag" :class="c.authorType === 'parent' ? 'tag-orange' : 'tag-green'">
              {{ c.authorType === 'parent' ? '家长留言' : '治疗师点评' }}
            </span>
            <span class="comment-time">{{ formatTime(c.createTime) }}</span>
          </div>
          <div v-if="c.content" class="comment-body">{{ c.content }}</div>
          <div v-if="c.voiceFileId" class="comment-voice"><van-icon name="volume-o" /> 含语音留言</div>
        </div>
      </div>

      <div v-if="task.status === '2'" class="card message-form">
        <div class="detail-section-title">追加留言</div>
        <van-field
          v-model="messageText"
          class="message-input"
          type="textarea"
          rows="2"
          maxlength="500"
          show-word-limit
          autosize
          placeholder="已点评后打卡内容不可修改，可补充说明孩子练习后的表现或提问"
        />
        <van-button
          block
          round
          plain
          type="primary"
          color="#6725E8"
          :loading="sendingMessage"
          style="margin-top: 10px"
          @click="submitMessage"
        >
          发送留言
        </van-button>
      </div>

      <!-- 督导预约 -->
      <div class="card supervision-card">
        <div class="detail-section-title" style="display: flex; align-items: center; justify-content: space-between">
          <span>远程督导预约</span>
          <van-button size="small" round plain type="primary" color="#6725E8" @click="goSupervision">发起预约</van-button>
        </div>
        <div class="tiny" style="line-height: 1.7">
          仅提供异步留言与预约，不做实时视频问诊；治疗师确认时间与方式（电话 / 到店 / 线上会议）后会在本页显示。
        </div>
        <div v-if="!task.consentSupervision" class="consent-inline-warning">
          <van-icon name="warning-o" /> 监护人尚未同意「远程督导」范围，暂不能发起督导预约。
        </div>
        <div v-if="task.appointments && task.appointments.length > 0" class="appointment-mini-list">
          <div v-for="a in task.appointments.slice(0, 3)" :key="a.id" class="appointment-mini">
            <div class="appointment-mini-head">
              <span class="tag" :class="supTagClass(a.status)">{{ a.statusLabel }}</span>
              <span class="tiny">{{ formatTime(a.createTime) }}</span>
            </div>
            <div v-if="a.confirmTime" class="tiny" style="margin-top: 4px; color: #12703C">
              已确认：{{ a.confirmTime }} · {{ a.wayLabel }}{{ a.therapistName ? ` · ${a.therapistName}` : '' }}
            </div>
            <div v-if="a.cancelReason" class="tiny" style="margin-top: 4px">取消原因：{{ a.cancelReason }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showImagePreview, showSuccessToast, showToast } from 'vant';

import {
  appendTaskMessageApi,
  getParentTaskDetailApi,
  parentMediaUrl,
  submitTaskCheckinApi,
  uploadParentMediaApi,
  type ParentHomeTask,
} from '#/api/parent';

const route = useRoute();
const router = useRouter();
const taskId = String(route.params.id || '');

const loading = ref(false);
const task = ref<ParentHomeTask | null>(null);
const submitting = ref(false);
const sendingMessage = ref(false);
const messageText = ref('');

const form = reactive({
  completion: '1',
  contentText: '',
  purposeAck: false,
});
const imageFiles = ref<{ fileId: string; preview: string }[]>([]);
const videoFile = ref<{ fileId: string; preview: string; name: string; durationSec: number } | null>(null);
const imageInput = ref<HTMLInputElement | null>(null);
const videoInput = ref<HTMLInputElement | null>(null);

onMounted(() => load());

async function load() {
  loading.value = true;
  try {
    task.value = await getParentTaskDetailApi(taskId);
  } catch (e: any) {
    task.value = null;
    showFailToast(e.message || '加载任务失败');
  } finally {
    loading.value = false;
  }
}

function goBack() {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push('/task');
  }
}

function goSupervision() {
  router.push({ path: '/supervision', query: { taskId } });
}

async function submitCheckin() {
  if (!task.value) return;
  if (!form.completion) {
    showFailToast('请选择完成度');
    return;
  }
  const mediaIds = [...imageFiles.value.map((i) => i.fileId), ...(videoFile.value ? [videoFile.value.fileId] : [])];
  if (!form.contentText.trim() && mediaIds.length === 0) {
    showFailToast('请填写打卡文字或上传照片 / 短视频');
    return;
  }
  if (mediaIds.length > 0 && !form.purposeAck) {
    showFailToast('请先阅读并勾选同意照片 / 视频用途说明');
    return;
  }
  submitting.value = true;
  try {
    const updated = await submitTaskCheckinApi(taskId, {
      completion: form.completion,
      contentText: form.contentText.trim() || undefined,
      mediaIds,
      mediaDurationSec: videoFile.value ? videoFile.value.durationSec : undefined,
      purposeAck: mediaIds.length > 0 ? form.purposeAck : undefined,
    });
    task.value = updated;
    form.contentText = '';
    form.purposeAck = false;
    imageFiles.value = [];
    videoFile.value = null;
    showSuccessToast('打卡已提交，等待治疗师点评');
    window.scrollTo({ top: 0, behavior: 'smooth' });
  } catch (e: any) {
    showFailToast(e.message || '提交打卡失败');
  } finally {
    submitting.value = false;
  }
}

async function submitMessage() {
  if (!messageText.value.trim()) {
    showFailToast('请输入留言内容');
    return;
  }
  sendingMessage.value = true;
  try {
    task.value = await appendTaskMessageApi(taskId, { content: messageText.value.trim() });
    messageText.value = '';
    showSuccessToast('留言已发送');
  } catch (e: any) {
    showFailToast(e.message || '发送留言失败');
  } finally {
    sendingMessage.value = false;
  }
}

function pickImages() {
  imageInput.value?.click();
}

async function onImagesPicked(ev: Event) {
  const input = ev.target as HTMLInputElement;
  const files = Array.from(input.files || []);
  input.value = '';
  if (files.length === 0) return;
  const remain = 6 - imageFiles.value.length - (videoFile.value ? 1 : 0);
  if (remain <= 0) {
    showFailToast('照片和视频合计最多上传 6 个');
    return;
  }
  for (const raw of files.slice(0, remain)) {
    try {
      const compressed = await compressImage(raw);
      if (compressed.size > 10 * 1024 * 1024) {
        showFailToast(`${raw.name} 超过 10MB，已跳过`);
        continue;
      }
      const res = await uploadParentMediaApi(compressed, 'image');
      imageFiles.value.push({ fileId: res.fileId, preview: URL.createObjectURL(compressed) });
    } catch (e: any) {
      showFailToast(e.message || '照片上传失败');
    }
  }
}

function removeImage(idx: number) {
  imageFiles.value.splice(idx, 1);
}

function pickVideo() {
  videoInput.value?.click();
}

async function onVideoPicked(ev: Event) {
  const input = ev.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file) return;
  if (file.size > 10 * 1024 * 1024) {
    showFailToast('单个视频不能超过 10MB');
    return;
  }
  try {
    const duration = await readVideoDuration(file);
    const sec = Math.max(1, Math.round(duration));
    if (sec > 30) {
      showFailToast(`视频时长 ${sec} 秒，超过 30 秒限制，请裁剪后重新选择`);
      return;
    }
    const res = await uploadParentMediaApi(file, 'video');
    videoFile.value = { fileId: res.fileId, preview: URL.createObjectURL(file), name: file.name, durationSec: sec };
    showToast(`视频已上传（${sec} 秒）`);
  } catch (e: any) {
    showFailToast(e.message || '视频处理失败，请重新选择 ≤30 秒的视频');
  }
}

function removeVideo() {
  videoFile.value = null;
}

function readVideoDuration(file: File): Promise<number> {
  return new Promise((resolve, reject) => {
    const url = URL.createObjectURL(file);
    const video = document.createElement('video');
    video.preload = 'metadata';
    video.onloadedmetadata = () => {
      const d = video.duration;
      URL.revokeObjectURL(url);
      if (!Number.isFinite(d) || d <= 0) {
        reject(new Error('无法读取视频时长，请重新选择 ≤30 秒的视频'));
      } else {
        resolve(d);
      }
    };
    video.onerror = () => {
      URL.revokeObjectURL(url);
      reject(new Error('无法读取视频时长，请选择标准 mp4 / mov 短视频'));
    };
    video.src = url;
  });
}

async function compressImage(file: File): Promise<File> {
  if (!file.type.startsWith('image/')) return file;
  try {
    const bitmap = await createImageBitmap(file);
    const maxSide = 1280;
    const scale = Math.min(1, maxSide / Math.max(bitmap.width, bitmap.height));
    const w = Math.max(1, Math.round(bitmap.width * scale));
    const h = Math.max(1, Math.round(bitmap.height * scale));
    const canvas = document.createElement('canvas');
    canvas.width = w;
    canvas.height = h;
    const ctx = canvas.getContext('2d');
    if (!ctx) return file;
    ctx.drawImage(bitmap, 0, 0, w, h);
    const blob = await new Promise<Blob | null>((resolve) => canvas.toBlob(resolve, 'image/jpeg', 0.82));
    if (!blob || blob.size >= file.size) return file;
    const baseName = file.name.replace(/\.[^.]+$/, '') || 'photo';
    return new File([blob], `${baseName}.jpg`, { type: 'image/jpeg' });
  } catch {
    return file;
  }
}

function previewImage(id: string) {
  showImagePreview([parentMediaUrl(id)]);
}

function statusTagClass(status: string) {
  if (status === '0') return 'tag-orange';
  if (status === '1') return 'tag-blue';
  if (status === '2') return 'tag-green';
  if (status === '3') return 'tag-red';
  return 'tag-gray';
}

function supTagClass(status: string) {
  if (status === '0') return 'tag-orange';
  if (status === '1') return 'tag-blue';
  if (status === '2') return 'tag-green';
  return 'tag-gray';
}

function formatTime(v?: string) {
  if (!v) return '—';
  return v.length > 16 ? v.slice(0, 16) : v;
}
</script>
