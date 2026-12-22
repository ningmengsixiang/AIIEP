<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { FocusHomeTask, FocusSupervision } from '#/api/focus/homeTask';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Card,
  DatePicker,
  Descriptions,
  DescriptionsItem,
  Empty,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Space,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  cancelSupervisionApi,
  closeFocusHomeTaskApi,
  commentFocusHomeTaskApi,
  confirmSupervisionApi,
  finishSupervisionApi,
  getFocusHomeTaskDetailApi,
  homeTaskMediaUrl,
  updateFocusHomeTaskApi,
} from '#/api/focus/homeTask';

defineOptions({ name: 'FocusHomeTaskDetail' });

const STATUS_TONES: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'green',
  '3': 'red',
  '4': 'brown',
};
const SUP_TONES: Record<string, BaseTone> = {
  '0': 'amber',
  '1': 'blue',
  '2': 'green',
  '3': 'brown',
};
const WAY_OPTIONS = [
  { label: '电话', value: '1' },
  { label: '到店', value: '2' },
  { label: '线上会议', value: '3' },
];
const WAY_LABELS: Record<string, string> = Object.fromEntries(
  WAY_OPTIONS.map((item) => [item.value, item.label]),
);

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canEdit = computed(() => hasPerm('focus:homeTask:edit'));
const canClose = computed(() => hasPerm('focus:homeTask:close'));
const canComment = computed(() => hasPerm('focus:homeTask:comment'));
const canSupervision = computed(() => hasPerm('focus:homeTask:supervision'));

const taskId = computed(() => String(route.params.id ?? ''));
const loading = ref(false);
const detail = ref<FocusHomeTask | undefined>(undefined);

function fmtTime(value?: string) {
  if (!value) return '-';
  return String(value).replace('T', ' ').slice(0, 16);
}

async function loadDetail() {
  loading.value = true;
  try {
    detail.value = await getFocusHomeTaskDetailApi(taskId.value);
  } catch (error: any) {
    message.error(error?.message || '加载任务详情失败');
  } finally {
    loading.value = false;
  }
}

/* ===== 编辑任务 ===== */
const editOpen = ref(false);
const editSubmitting = ref(false);
const editForm = reactive({
  title: '',
  description: '',
  frequency: '',
  suggestDurationMin: 15 as number | undefined,
  dueDate: undefined as string | undefined,
  checkinRequire: '',
});

function openEdit() {
  if (!detail.value) return;
  editForm.title = detail.value.title ?? '';
  editForm.description = detail.value.description ?? '';
  editForm.frequency = detail.value.frequency ?? '';
  editForm.suggestDurationMin = detail.value.suggestDurationMin ?? 15;
  editForm.dueDate = detail.value.dueDate
    ? String(detail.value.dueDate).slice(0, 10)
    : undefined;
  editForm.checkinRequire = detail.value.checkinRequire ?? '';
  editOpen.value = true;
}

async function submitEdit() {
  if (!detail.value) return;
  if (!editForm.title.trim()) {
    message.warning('请填写任务标题');
    return;
  }
  if (!editForm.frequency?.trim()) {
    message.warning('请填写建议频次');
    return;
  }
  if (!editForm.suggestDurationMin) {
    message.warning('请填写建议时长');
    return;
  }
  if (!editForm.dueDate) {
    message.warning('请选择截止日期');
    return;
  }
  editSubmitting.value = true;
  try {
    await updateFocusHomeTaskApi(detail.value.id, {
      title: editForm.title.trim(),
      description: editForm.description.trim() || undefined,
      frequency: editForm.frequency.trim(),
      suggestDurationMin: editForm.suggestDurationMin,
      dueDate: editForm.dueDate,
      checkinRequire: editForm.checkinRequire.trim() || undefined,
      mediaIds: detail.value.mediaIds ?? [],
    });
    message.success('任务已更新');
    editOpen.value = false;
    await loadDetail();
  } catch (error: any) {
    message.error(error?.message || '更新失败');
  } finally {
    editSubmitting.value = false;
  }
}

/* ===== 关闭任务 ===== */
const closeOpen = ref(false);
const closeSubmitting = ref(false);
const closeReason = ref('');

function openClose() {
  closeReason.value = '';
  closeOpen.value = true;
}

async function submitClose() {
  if (!detail.value) return;
  if (!closeReason.value.trim()) {
    message.warning('请填写关闭原因');
    return;
  }
  closeSubmitting.value = true;
  try {
    await closeFocusHomeTaskApi(detail.value.id, {
      reason: closeReason.value.trim(),
    });
    message.success('任务已关闭');
    closeOpen.value = false;
    await loadDetail();
  } catch (error: any) {
    message.error(error?.message || '关闭失败');
  } finally {
    closeSubmitting.value = false;
  }
}

/* ===== 治疗师点评 ===== */
const commentOpen = ref(false);
const commentSubmitting = ref(false);
const commentForm = reactive({
  checkinId: undefined as string | undefined,
  content: '',
  voiceFileId: '',
});

function openComment() {
  if (!detail.value) return;
  commentForm.checkinId = detail.value.checkins?.[0]?.id
    ? String(detail.value.checkins[0]!.id)
    : undefined;
  commentForm.content = '';
  commentForm.voiceFileId = '';
  commentOpen.value = true;
}

async function submitComment() {
  if (!detail.value) return;
  if (!commentForm.content.trim() && !commentForm.voiceFileId.trim()) {
    message.warning('请填写点评内容或语音文件 ID');
    return;
  }
  commentSubmitting.value = true;
  try {
    await commentFocusHomeTaskApi(detail.value.id, {
      checkinId: commentForm.checkinId,
      content: commentForm.content.trim() || undefined,
      voiceFileId: commentForm.voiceFileId.trim() || undefined,
    });
    message.success('点评已提交');
    commentOpen.value = false;
    await loadDetail();
  } catch (error: any) {
    message.error(error?.message || '点评失败');
  } finally {
    commentSubmitting.value = false;
  }
}

/* ===== 督导预约 ===== */
const supOpen = ref(false);
const supSubmitting = ref(false);
const supMode = ref<'cancel' | 'confirm' | 'finish'>('confirm');
const supTarget = ref<FocusSupervision | undefined>(undefined);
const supForm = reactive({
  confirmTime: undefined as string | undefined,
  way: '1',
  reason: '',
  note: '',
});

function openSup(mode: 'cancel' | 'confirm' | 'finish', row: FocusSupervision) {
  supMode.value = mode;
  supTarget.value = row;
  supForm.confirmTime = undefined;
  supForm.way = row.way || '1';
  supForm.reason = '';
  supForm.note = '';
  supOpen.value = true;
}

async function submitSup() {
  if (!detail.value || !supTarget.value) return;
  const apptId = supTarget.value.id;
  if (supMode.value === 'confirm') {
    if (!supForm.confirmTime) {
      message.warning('请选择确认时间');
      return;
    }
    if (!supForm.way) {
      message.warning('请选择督导方式');
      return;
    }
  } else if (supMode.value === 'cancel') {
    if (!supForm.reason.trim()) {
      message.warning('请填写取消原因');
      return;
    }
  }
  supSubmitting.value = true;
  try {
    if (supMode.value === 'confirm') {
      await confirmSupervisionApi(detail.value.id, {
        appointmentId: apptId,
        confirmTime: supForm.confirmTime!,
        way: supForm.way,
      });
      message.success('督导预约已确认');
    } else if (supMode.value === 'finish') {
      await finishSupervisionApi(detail.value.id, {
        appointmentId: apptId,
        note: supForm.note.trim() || undefined,
      });
      message.success('督导已完成记录');
    } else {
      await cancelSupervisionApi(detail.value.id, {
        appointmentId: apptId,
        reason: supForm.reason.trim(),
      });
      message.success('督导预约已取消');
    }
    supOpen.value = false;
    await loadDetail();
  } catch (error: any) {
    message.error(error?.message || '操作失败');
  } finally {
    supSubmitting.value = false;
  }
}

onMounted(() => {
  void loadDetail();
});
</script>

<template>
  <BasePage>
    <div class="mb-3 flex flex-wrap items-center justify-between gap-2">
      <Space wrap>
        <Button @click="router.push('/family/task')">返回列表</Button>
        <span class="text-base font-medium">
          {{ detail?.taskNo ?? '家庭任务详情' }}
        </span>
        <BaseStatusTag
          v-if="detail"
          :text="detail.statusLabel || detail.status || '-'"
          :tone="STATUS_TONES[detail.status ?? ''] ?? 'blue'"
        />
        <BaseStatusTag
          v-if="detail?.lateFlag"
          text="补卡"
          tone="orange"
        />
        <BaseStatusTag
          v-if="detail?.consentHomeTask === false"
          text="无有效家庭任务同意"
          tone="red"
        />
      </Space>
      <Space v-if="detail">
        <Button
          v-if="canEdit && detail.canEdit"
          class="btn-edit-task"
          @click="openEdit"
        >
          编辑任务
        </Button>
        <Button
          v-if="canComment && detail.canComment"
          class="btn-comment-task"
          type="primary"
          @click="openComment"
        >
          治疗师点评
        </Button>
        <Button
          v-if="canClose && detail.canClose"
          class="btn-close-task"
          danger
          @click="openClose"
        >
          关闭任务
        </Button>
      </Space>
    </div>

    <Spin :spinning="loading">
      <template v-if="detail">
        <Alert
          v-if="detail.consentHomeTask === false"
          class="mb-3"
          message="家长尚未同意家庭任务数据采集，请提醒家长在授权中心完成同意后再打卡。"
          show-icon
          type="warning"
        />

        <Card class="mb-3" title="任务信息">
          <Descriptions :column="3" bordered size="small">
            <DescriptionsItem label="任务编号">
              {{ detail.taskNo || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="儿童">
              {{ detail.childName || '-' }}
              <span v-if="detail.childNo" class="ht-muted">
                · {{ detail.childNo }}
              </span>
            </DescriptionsItem>
            <DescriptionsItem label="下发人">
              {{ detail.issuerName || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="任务标题" :span="2">
              {{ detail.title || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="下发来源">
              {{ detail.sourceLabel || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="关联 IEP 计划">
              {{ detail.planNo || detail.iepPlanId || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="关联短期目标" :span="2">
              {{ detail.goalNo ? `${detail.goalNo} · ` : ''
              }}{{ detail.goalDesc || detail.goalId || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="建议频次">
              {{ detail.frequency || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="建议时长">
              {{ detail.suggestDurationMin ?? '-' }} 分钟
            </DescriptionsItem>
            <DescriptionsItem label="截止日期">
              {{ detail.dueDate || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="任务说明" :span="3">
              {{ detail.description || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="打卡要求" :span="3">
              {{ detail.checkinRequire || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="补卡截止">
              {{ detail.lateWindow ? fmtTime(detail.lateDeadline) : '已超过 48 小时补卡窗口' }}
            </DescriptionsItem>
            <DescriptionsItem label="批量编号">
              {{ detail.batchId || '-' }}
            </DescriptionsItem>
            <DescriptionsItem label="数据来源">
              {{ detail.dataSourceLabel || '家庭' }}
            </DescriptionsItem>
          </Descriptions>
        </Card>

        <Card
          v-if="(detail.imageIds?.length || 0) + (detail.videoIds?.length || 0) > 0"
          class="mb-3"
          title="示范内容"
        >
          <div class="ht-media-grid">
            <a
              v-for="fileId in detail.imageIds ?? []"
              :key="fileId"
              :href="homeTaskMediaUrl(fileId)"
              target="_blank"
            >
              <img
                :src="homeTaskMediaUrl(fileId)"
                alt="示范图片"
                class="ht-media-thumb"
              />
            </a>
            <video
              v-for="fileId in detail.videoIds ?? []"
              :key="fileId"
              :src="homeTaskMediaUrl(fileId)"
              class="ht-media-video"
              controls
            />
          </div>
        </Card>

        <Card class="mb-3" title="打卡记录">
          <Empty
            v-if="!detail.checkins?.length"
            description="家长尚未打卡"
          />
          <div
            v-for="checkin in detail.checkins ?? []"
            :key="String(checkin.id)"
            class="ht-checkin-item"
          >
            <Space wrap class="mb-1">
              <BaseStatusTag
                :text="checkin.completionLabel || '已打卡'"
                :tone="checkin.completion === '1' ? 'green' : checkin.completion === '2' ? 'blue' : 'amber'"
              />
              <BaseStatusTag
                v-if="checkin.lateFlag || checkin.isLate"
                text="补卡"
                tone="orange"
              />
              <span class="ht-muted">{{ fmtTime(checkin.checkinAt) }}</span>
            </Space>
            <div class="ht-checkin-text">
              {{ checkin.contentText || '（未填写文字说明）' }}
            </div>
            <div
              v-if="(checkin.imageIds?.length || 0) + (checkin.videoIds?.length || 0) > 0"
              class="ht-media-grid"
            >
              <a
                v-for="fileId in checkin.imageIds ?? []"
                :key="fileId"
                :href="homeTaskMediaUrl(fileId)"
                target="_blank"
              >
                <img
                  :src="homeTaskMediaUrl(fileId)"
                  alt="打卡图片"
                  class="ht-media-thumb"
                />
              </a>
              <video
                v-for="fileId in checkin.videoIds ?? []"
                :key="fileId"
                :src="homeTaskMediaUrl(fileId)"
                class="ht-media-video"
                controls
              />
            </div>
            <div v-if="checkin.auditRemark" class="ht-muted mt-1">
              {{ checkin.auditRemark }}
            </div>
          </div>
        </Card>

        <Card class="mb-3" title="治疗师点评与家长留言">
          <Empty
            v-if="!detail.comments?.length"
            description="暂无点评或留言"
          />
          <div
            v-for="comment in detail.comments ?? []"
            :key="String(comment.id)"
            class="ht-comment-item"
          >
            <Space wrap class="mb-1">
              <BaseStatusTag
                :text="comment.authorType === 'parent' ? '家长' : '治疗师'"
                :tone="comment.authorType === 'parent' ? 'orange' : 'green'"
              />
              <span class="ht-comment-author">
                {{ comment.authorName || '-' }}
              </span>
              <span class="ht-muted">{{ fmtTime(comment.createTime) }}</span>
            </Space>
            <div>{{ comment.content || '（语音点评）' }}</div>
            <div v-if="comment.voiceFileId" class="ht-muted mt-1">
              语音文件：{{ comment.voiceFileId }}
            </div>
          </div>
        </Card>

        <Card title="督导预约（异步，不做实时视频问诊）">
          <Empty
            v-if="!detail.appointments?.length"
            description="家长尚未发起督导预约"
          />
          <div
            v-for="appt in detail.appointments ?? []"
            :key="String(appt.id)"
            class="ht-sup-item"
          >
            <div class="mb-1 flex flex-wrap items-center justify-between gap-2">
              <Space wrap>
                <BaseStatusTag
                  :text="appt.statusLabel || appt.status || '-'"
                  :tone="SUP_TONES[appt.status ?? ''] ?? 'blue'"
                />
                <span class="ht-muted">申请时间：{{ fmtTime(appt.createTime) }}</span>
                <span v-if="appt.childNameMask" class="ht-muted">
                  儿童：{{ appt.childNameMask }}
                </span>
              </Space>
              <Space v-if="canSupervision">
                <Button
                  v-if="appt.status === '0'"
                  class="btn-sup-confirm"
                  size="small"
                  type="primary"
                  @click="openSup('confirm', appt)"
                >
                  确认预约
                </Button>
                <Button
                  v-if="appt.status === '1'"
                  class="btn-sup-finish"
                  size="small"
                  type="primary"
                  @click="openSup('finish', appt)"
                >
                  完成记录
                </Button>
                <Button
                  v-if="appt.status === '0' || appt.status === '1'"
                  class="btn-sup-cancel"
                  danger
                  size="small"
                  @click="openSup('cancel', appt)"
                >
                  取消
                </Button>
              </Space>
            </div>
            <div>
              <span class="ht-label">期望时段：</span>
              <span>{{ (appt.preferSlots ?? []).join('；') || '-' }}</span>
            </div>
            <div>
              <span class="ht-label">问题描述：</span>
              <span>{{ appt.questionDesc || '-' }}</span>
            </div>
            <div v-if="appt.status === '1' || appt.status === '2'" class="ht-confirm-box">
              <div>
                确认时间：{{ fmtTime(appt.confirmTime) }} · 方式：{{
                  appt.wayLabel || WAY_LABELS[appt.way ?? ''] || '-'
                }}
                <span v-if="appt.therapistName">
                  · 治疗师：{{ appt.therapistName }}
                </span>
              </div>
              <div v-if="appt.note">完成记录：{{ appt.note }}</div>
            </div>
            <div v-if="appt.cancelReason" class="ht-muted">
              取消原因：{{ appt.cancelReason }}
            </div>
          </div>
        </Card>
      </template>
      <Card v-else-if="!loading">
        <Empty description="未找到该家庭任务" />
      </Card>
    </Spin>

    <Modal
      v-model:open="editOpen"
      :confirm-loading="editSubmitting"
      ok-text="保存修改"
      title="编辑家庭任务（仅待打卡可修改）"
      width="640px"
      @ok="submitEdit"
    >
      <Form layout="vertical">
        <FormItem label="任务标题" required>
          <Input v-model:value="editForm.title" :maxlength="100" show-count />
        </FormItem>
        <FormItem label="任务说明">
          <Textarea
            v-model:value="editForm.description"
            :maxlength="1000"
            :rows="3"
            show-count
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="建议频次" required>
            <Input v-model:value="editForm.frequency" />
          </FormItem>
          <FormItem class="base-col-span-2" label="建议时长（分钟）" required>
            <InputNumber
              v-model:value="editForm.suggestDurationMin"
              :max="600"
              :min="1"
              class="w-full"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="截止日期" required>
            <DatePicker
              v-model:value="editForm.dueDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
        </div>
        <FormItem label="打卡要求">
          <Textarea
            v-model:value="editForm.checkinRequire"
            :maxlength="500"
            :rows="2"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <Modal
      v-model:open="closeOpen"
      :confirm-loading="closeSubmitting"
      ok-text="确认关闭"
      :ok-button-props="{ danger: true }"
      title="关闭家庭任务"
      @ok="submitClose"
    >
      <Alert
        class="mb-3"
        message="关闭后家长端不再展示为待打卡任务，任务状态变为「已关闭」。"
        show-icon
        type="warning"
      />
      <div class="mb-1">关闭原因（必填）</div>
      <Textarea
        v-model:value="closeReason"
        :maxlength="200"
        :rows="3"
        placeholder="请填写关闭原因，如：目标已调整"
        show-count
      />
    </Modal>

    <Modal
      v-model:open="commentOpen"
      :confirm-loading="commentSubmitting"
      ok-text="提交点评"
      title="治疗师点评"
      @ok="submitComment"
    >
      <Alert
        class="mb-3"
        message="点评提交后任务状态变为「已点评」，家长可追加留言；已点评后打卡内容不可修改。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <FormItem label="点评内容（文字 / 语音至少一项）">
          <Textarea
            v-model:value="commentForm.content"
            :maxlength="1000"
            :rows="4"
            placeholder="请针对本次打卡给出具体反馈与下一步建议"
            show-count
          />
        </FormItem>
        <FormItem label="语音文件 ID（可选，接口预留）">
          <Input
            v-model:value="commentForm.voiceFileId"
            placeholder="如有语音点评文件可填写其文件 ID"
          />
        </FormItem>
      </Form>
    </Modal>

    <Modal
      v-model:open="supOpen"
      :confirm-loading="supSubmitting"
      :ok-text="supMode === 'confirm' ? '确认预约' : supMode === 'finish' ? '完成记录' : '确认取消'"
      :title="supMode === 'confirm' ? '确认督导预约' : supMode === 'finish' ? '记录督导完成' : '取消督导预约'"
      @ok="submitSup"
    >
      <Form layout="vertical">
        <template v-if="supMode === 'confirm'">
          <FormItem label="确认时间" required>
            <DatePicker
              v-model:value="supForm.confirmTime"
              class="w-full"
              format="YYYY-MM-DD HH:mm"
              show-time
              value-format="YYYY-MM-DD HH:mm"
            />
          </FormItem>
          <FormItem label="督导方式" required>
            <Select v-model:value="supForm.way" :options="WAY_OPTIONS" />
          </FormItem>
        </template>
        <template v-else-if="supMode === 'finish'">
          <FormItem label="完成记录（可选）">
            <Textarea
              v-model:value="supForm.note"
              :maxlength="500"
              :rows="3"
              placeholder="记录本次督导沟通要点与后续建议"
              show-count
            />
          </FormItem>
        </template>
        <template v-else>
          <FormItem label="取消原因" required>
            <Textarea
              v-model:value="supForm.reason"
              :maxlength="200"
              :rows="3"
              placeholder="请填写取消原因"
              show-count
            />
          </FormItem>
        </template>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.ht-muted {
  color: #64748b;
  font-size: 12px;
}
.ht-media-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  align-items: flex-start;
}
.ht-media-thumb {
  width: 96px;
  height: 96px;
  object-fit: cover;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
}
.ht-media-video {
  width: 180px;
  max-height: 140px;
  border: 1px solid #e2e8f0;
  border-radius: 6px;
}
.ht-checkin-item,
.ht-comment-item,
.ht-sup-item {
  padding: 10px 0;
  border-bottom: 1px dashed #e2e8f0;
}
.ht-checkin-item:last-child,
.ht-comment-item:last-child,
.ht-sup-item:last-child {
  border-bottom: none;
}
.ht-checkin-text {
  margin: 4px 0;
  white-space: pre-wrap;
}
.ht-comment-author {
  font-weight: 500;
}
.ht-label {
  color: #64748b;
}
.ht-confirm-box {
  padding: 6px 10px;
  margin-top: 6px;
  font-size: 13px;
  background: #f5f8ff;
  border-radius: 6px;
}
</style>