<template>
  <div class="page">
    <van-nav-bar title="远程督导预约" left-arrow fixed placeholder @click-left="goBack" />

    <div class="page-pad sup-page" data-testid="supervision-page">
      <div class="sup-hero">
        <div class="sup-hero-title"><van-icon name="service-o" /> 异步留言与督导预约</div>
        <div class="sup-hero-sub">
          填写期望时段和想咨询的问题，治疗师确认时间与方式（电话 / 到店 / 线上会议）后会通知您。
          <b>仅提供异步预约，不做实时视频问诊</b>；如孩子出现紧急情况，请及时就医。
        </div>
      </div>

      <div class="card sup-form-card">
        <div class="detail-section-title">发起督导预约</div>
        <div class="form-label">关联家庭任务 <i>*</i></div>
        <div v-if="tasks.length === 0" class="tiny" style="padding: 8px 0">
          当前儿童暂无可关联的家庭任务，治疗师下发任务后可在这里发起督导预约。
        </div>
        <div v-else class="sup-task-list">
          <van-radio-group v-model="selectedTaskId">
            <div
              v-for="t in tasks"
              :key="t.id"
              class="sup-task-item"
              :class="{ active: selectedTaskId === String(t.id) }"
            >
              <van-radio :name="String(t.id)" icon-size="18px" />
              <div class="sup-task-main" @click="selectedTaskId = String(t.id)">
                <div class="sup-task-title">{{ t.title }}</div>
                <div class="tiny">{{ t.taskNo }} · 截止 {{ t.dueDate || '—' }} · {{ t.statusLabel }}</div>
              </div>
            </div>
          </van-radio-group>
        </div>

        <template v-if="selectedTask && selectedTask.consentSupervision === false">
          <div class="consent-inline-warning">
            <van-icon name="warning-o" />
            监护人尚未同意「远程督导」范围，暂不能发起督导预约；请联系机构更新知情同意。
          </div>
        </template>

        <div class="form-label">期望时段 <i>*</i>（至少填 1 个，最多 3 个）</div>
        <van-field
          v-model="slots[0]"
          class="sup-slot-0"
          label="时段 1"
          label-width="58px"
          placeholder="如 2026-12-24 10:00-11:00"
          maxlength="100"
        />
        <van-field
          v-model="slots[1]"
          class="sup-slot-1"
          label="时段 2"
          label-width="58px"
          placeholder="选填，如 2026-12-25 15:00-16:00"
          maxlength="100"
        />
        <van-field
          v-model="slots[2]"
          class="sup-slot-2"
          label="时段 3"
          label-width="58px"
          placeholder="选填"
          maxlength="100"
        />

        <div class="form-label">想咨询的问题 <i>*</i></div>
        <van-field
          v-model="questionDesc"
          class="sup-question"
          type="textarea"
          rows="3"
          maxlength="1000"
          show-word-limit
          autosize
          placeholder="请描述孩子近期在家的表现、遇到的困难或希望治疗师指导的方向"
        />

        <van-button
          block
          round
          type="primary"
          color="#6725E8"
          class="sup-submit-btn"
          style="margin-top: 14px"
          :loading="submitting"
          :disabled="tasks.length === 0"
          @click="submitApply"
        >
          提交督导预约
        </van-button>
      </div>

      <div class="section-title">
        <span>我的预约</span>
        <small>{{ list.length }} 条</small>
      </div>

      <div v-if="loading && list.length === 0" class="empty-box">
        <van-loading size="22" color="#6725E8">加载中…</van-loading>
      </div>
      <div v-else-if="list.length === 0" class="empty-box sup-empty">
        <van-icon name="service-o" style="font-size: 42px; color: #898493" />
        <div style="margin-top: 8px">暂无督导预约</div>
        <div class="tiny" style="margin-top: 6px">提交后治疗师会尽快确认时间与方式</div>
      </div>
      <div v-else class="sup-list">
        <div v-for="a in list" :key="a.id" class="card sup-card" :data-appointment-id="a.id" :data-status="a.status">
          <div class="sup-card-head">
            <span class="tag" :class="statusTagClass(a.status)">{{ a.statusLabel }}</span>
            <span class="tiny">{{ formatTime(a.createTime) }}</span>
          </div>
          <div class="sup-card-child"><van-icon name="user-o" /> {{ a.childNameMask || '我的孩子' }}</div>
          <div class="sup-detail-row">
            <span class="sup-label">期望时段</span>
            <div class="sup-value">
              <div v-for="(s, i) in a.preferSlots" :key="i">{{ s }}</div>
            </div>
          </div>
          <div class="sup-detail-row">
            <span class="sup-label">咨询问题</span>
            <div class="sup-value">{{ a.questionDesc }}</div>
          </div>
          <div v-if="a.status === '1' || a.status === '2'" class="sup-confirmed-box">
            <div class="sup-confirmed-title"><van-icon name="passed" /> 治疗师已确认</div>
            <div>时间：{{ a.confirmTime || '—' }}</div>
            <div>方式：{{ a.wayLabel || '—' }}（仅电话 / 到店 / 线上会议，非实时视频问诊）</div>
            <div v-if="a.therapistName">治疗师：{{ a.therapistName }}</div>
            <div v-if="a.status === '2'" class="tiny" style="margin-top: 4px">本次督导已完成</div>
          </div>
          <div v-if="a.status === '3'" class="sup-canceled-box">
            取消原因：{{ a.cancelReason || '—' }}
          </div>
          <div v-if="a.status === '0' || a.status === '1'" class="sup-card-foot">
            <van-button size="small" round plain type="danger" @click="openCancel(a)">取消预约</van-button>
          </div>
        </div>
      </div>

      <div class="task-tip-card">
        <div class="tiny" style="line-height: 1.8; color: #5C708E">
          <b>温馨提示：</b>督导预约仅用于居家干预指导与沟通，不提供医学诊断或处方；如孩子出现自伤、攻击或严重情绪危机，请立即联系专业医疗机构。
        </div>
      </div>
    </div>

    <van-dialog
      v-model:show="cancelShow"
      title="取消督导预约"
      show-cancel-button
      :before-close="onCancelBeforeClose"
    >
      <div style="padding: 14px 16px 4px">
        <div class="tiny" style="margin-bottom: 8px">取消需填写原因，取消后如仍需督导可重新发起预约。</div>
        <van-field
          v-model="cancelReason"
          class="cancel-reason-input"
          type="textarea"
          rows="2"
          maxlength="200"
          show-word-limit
          placeholder="请填写取消原因"
        />
      </div>
    </van-dialog>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import {
  applySupervisionApi,
  cancelSupervisionApi,
  getParentTasksApi,
  getSupervisionsApi,
  type ParentHomeTask,
  type ParentSupervision,
} from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const route = useRoute();
const router = useRouter();
const store = useParentStore();

const loading = ref(false);
const submitting = ref(false);
const tasks = ref<ParentHomeTask[]>([]);
const selectedTaskId = ref('');
const slots = reactive<string[]>(['', '', '']);
const questionDesc = ref('');
const list = ref<ParentSupervision[]>([]);

const cancelShow = ref(false);
const cancelReason = ref('');
const cancelTarget = ref<ParentSupervision | null>(null);

const activeChild = computed(() => store.activeChild);
const selectedTask = computed(() => tasks.value.find((t) => String(t.id) === selectedTaskId.value));

onMounted(async () => {
  try {
    if (store.children.length === 0) {
      await store.fetchChildren();
    }
  } catch {
    // ignore
  }
  await Promise.all([loadTasks(), loadSupervisions()]);
});

async function loadTasks() {
  try {
    const res = await getParentTasksApi({
      tab: 'all',
      childId: activeChild.value ? String(activeChild.value.childId) : undefined,
    });
    tasks.value = res.list || [];
    const queryTaskId = route.query.taskId ? String(route.query.taskId) : '';
    if (queryTaskId && tasks.value.some((t) => String(t.id) === queryTaskId)) {
      selectedTaskId.value = queryTaskId;
    } else if (!selectedTaskId.value && tasks.value.length > 0) {
      selectedTaskId.value = String(tasks.value[0]?.id || '');
    }
  } catch (e: any) {
    showFailToast(e.message || '加载任务失败');
  }
}

async function loadSupervisions() {
  loading.value = true;
  try {
    list.value = await getSupervisionsApi(
      activeChild.value ? String(activeChild.value.childId) : undefined,
    );
  } catch (e: any) {
    showFailToast(e.message || '加载督导预约失败');
  } finally {
    loading.value = false;
  }
}

async function submitApply() {
  if (!selectedTaskId.value) {
    showFailToast('请选择关联的家庭任务');
    return;
  }
  const preferSlots = slots.map((s) => s.trim()).filter(Boolean);
  if (preferSlots.length === 0) {
    showFailToast('请至少填写 1 个期望时段');
    return;
  }
  if (!questionDesc.value.trim()) {
    showFailToast('请填写想咨询的问题');
    return;
  }
  submitting.value = true;
  try {
    await applySupervisionApi(selectedTaskId.value, {
      preferSlots,
      questionDesc: questionDesc.value.trim(),
    });
    slots[0] = '';
    slots[1] = '';
    slots[2] = '';
    questionDesc.value = '';
    showSuccessToast('督导预约已提交，等待治疗师确认');
    await loadSupervisions();
  } catch (e: any) {
    showFailToast(e.message || '提交督导预约失败');
  } finally {
    submitting.value = false;
  }
}

function openCancel(a: ParentSupervision) {
  cancelTarget.value = a;
  cancelReason.value = '';
  cancelShow.value = true;
}

async function onCancelBeforeClose(action: string) {
  if (action !== 'confirm') return true;
  if (!cancelReason.value.trim()) {
    showFailToast('请填写取消原因');
    return false;
  }
  if (!cancelTarget.value) return true;
  try {
    await cancelSupervisionApi(String(cancelTarget.value.id), { reason: cancelReason.value.trim() });
    showSuccessToast('预约已取消');
    await loadSupervisions();
    return true;
  } catch (e: any) {
    showFailToast(e.message || '取消预约失败');
    return false;
  }
}

function goBack() {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push('/home');
  }
}

function statusTagClass(status: string) {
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
