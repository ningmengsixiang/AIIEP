<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type {
  FocusMeeting,
  FocusMeetingArchiveForm,
  FocusMeetingAttendee,
  FocusMeetingSaveForm,
} from '#/api/focus/meeting';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';

import { useAccessStore } from '@vben/stores';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  Checkbox,
  DatePicker,
  Descriptions,
  DescriptionsItem,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';
import dayjs from 'dayjs';

import {
  archiveFocusMeetingApi,
  createFocusMeetingApi,
  getFocusMeetingDetailApi,
  getFocusMeetingListApi,
  updateFocusMeetingApi,
} from '#/api/focus/meeting';
import { getFocusPlanListApi } from '#/api/focus/plan';

defineOptions({ name: 'FocusMeetingList' });

const MEETING_STATUS_FALLBACK: Record<string, string> = {
  '1': '待归档',
  '2': '已归档',
};
const MEETING_STATUS_TONE: Record<string, BaseTone> = {
  '1': 'blue',
  '2': 'green',
};
const PLAN_STATUS_FALLBACK: Record<string, string> = {
  '0': '草稿',
  '1': '待审议',
  '2': '待签字',
  '3': '已生效',
  '4': '执行中',
  '5': '待复评',
  '6': '已结案',
  '7': '已修订',
};
const GUARDIAN_OPTIONS = [
  { label: '否', value: '0' },
  { label: '是', value: '1' },
];
const STATUS_OPTIONS = [
  { label: '待归档', value: '1' },
  { label: '已归档', value: '2' },
];

interface MeetingAttendeeDraft {
  attended: boolean;
  name: string;
  role: string;
}

interface PlanOption {
  label: string;
  value: number | string;
}

const route = useRoute();
const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:meeting:add'));
const canEdit = computed(() => hasPerm('focus:meeting:edit'));
const canArchive = computed(() => hasPerm('focus:meeting:archive'));

function queryText(key: string) {
  const value = route.query[key];
  return typeof value === 'string' && value.length > 0 ? value : undefined;
}
function statusText(value?: string) {
  return MEETING_STATUS_FALLBACK[value ?? ''] || value || '-';
}
function planStatusText(value?: string) {
  return PLAN_STATUS_FALLBACK[value ?? ''] || value || '-';
}
function checkedInCount(row: FocusMeeting) {
  return (row.attendees ?? []).filter((a) => a.attended).length;
}
function attendeeLine(attendee: FocusMeetingAttendee) {
  const role = attendee.role ? `（${attendee.role}）` : '';
  return `${attendee.name || '-'}${role}`;
}

const refreshKey = ref(0);
const routePlanId = queryText('planId');

const formOptions = computed<VbenFormProps>(() => ({
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入会议编号' },
      defaultValue: queryText('meetingNo'),
      fieldName: 'meetingNo',
      label: '会议编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入儿童姓名' },
      defaultValue: queryText('childName'),
      fieldName: 'childName',
      label: '儿童姓名',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: STATUS_OPTIONS,
        placeholder: '全部',
      },
      fieldName: 'status',
      label: '会议状态',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: GUARDIAN_OPTIONS,
        placeholder: '全部',
      },
      fieldName: 'guardianAttended',
      label: '监护人参加',
    },
  ],
  submitOnEnter: true,
}));

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'meetingNo',
      slots: { default: 'meetingNo' },
      title: '会议编号',
      width: 150,
    },
    { field: 'childName', title: '儿童姓名', width: 110 },
    { field: 'planNo', title: '计划编号', width: 150 },
    {
      field: 'planVersion',
      slots: { default: 'planVersion' },
      title: '计划版本',
      width: 90,
    },
    { field: 'meetingTime', title: '会议时间', width: 170 },
    { field: 'place', title: '地点', width: 140 },
    { field: 'hostName', title: '主持人', width: 110 },
    {
      field: 'attendees',
      slots: { default: 'attendees' },
      title: '参会与签到',
      width: 140,
    },
    {
      field: 'guardianAttended',
      slots: { default: 'guardianAttended' },
      title: '监护人参加',
      width: 100,
    },
    {
      field: 'decision',
      minWidth: 180,
      showOverflow: true,
      title: '会议决议',
    },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 190,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) => {
        const values = { ...formValues };
        if (!values.planId && routePlanId) values.planId = routePlanId;
        return await getFocusMeetingListApi(page, values);
      },
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

/* ===== 计划下拉 ===== */
const planOptions = ref<PlanOption[]>([]);
const planLoading = ref(false);

async function loadPlanOptions() {
  planLoading.value = true;
  try {
    const res = await getFocusPlanListApi(
      { currentPage: 1, pageSize: 100 },
      { isCurrent: '1' },
    );
    planOptions.value = res.items
      .filter((plan) => plan.status !== '7')
      .map((plan) => ({
        label: `${plan.planNo ?? plan.id} · ${plan.childName ?? plan.childId ?? '-'} · v${plan.versionNo ?? 1} · ${planStatusText(plan.status)}`,
        value: plan.id,
      }));
  } catch {
    planOptions.value = [];
  } finally {
    planLoading.value = false;
  }
}

function ensurePlanOption(row: {
  childName?: string;
  planId?: number | string;
  planNo?: string;
  planVersion?: number;
}) {
  if (!row.planId) return;
  const exists = planOptions.value.some(
    (option) => String(option.value) === String(row.planId),
  );
  if (!exists) {
    planOptions.value.unshift({
      label: `${row.planNo ?? row.planId} · ${row.childName ?? '-'} · v${row.planVersion ?? 1}`,
      value: row.planId,
    });
  }
}

/* ===== 新建 / 编辑 ===== */
const meetingOpen = ref(false);
const meetingSaving = ref(false);
const meetingForm = reactive<{
  attachmentIds: string;
  attendees: MeetingAttendeeDraft[];
  decision: string;
  guardianAttended: string;
  id?: number | string;
  meetingTime?: string;
  minutes: string;
  place: string;
  planId?: number | string;
}>({
  attachmentIds: '',
  attendees: [],
  decision: '',
  guardianAttended: '0',
  id: undefined,
  meetingTime: undefined,
  minutes: '',
  place: '',
  planId: undefined,
});

function blankAttendee(): MeetingAttendeeDraft {
  return { attended: false, name: '', role: '' };
}
function resetMeetingForm() {
  meetingForm.id = undefined;
  meetingForm.planId = queryText('planId');
  meetingForm.meetingTime = dayjs().format('YYYY-MM-DD HH:mm:ss');
  meetingForm.place = '';
  meetingForm.guardianAttended = '0';
  meetingForm.attendees = [blankAttendee(), blankAttendee()];
  meetingForm.minutes = '';
  meetingForm.decision = '';
  meetingForm.attachmentIds = '';
}
function addAttendee() {
  meetingForm.attendees.push(blankAttendee());
}
function removeAttendee(index: number) {
  if (meetingForm.attendees.length <= 1) {
    message.warning('至少保留 1 位参会人');
    return;
  }
  meetingForm.attendees.splice(index, 1);
}

async function openCreate() {
  resetMeetingForm();
  meetingOpen.value = true;
  await loadPlanOptions();
  if (meetingForm.planId) {
    ensurePlanOption({ planId: meetingForm.planId });
  }
}

async function openEdit(row: FocusMeeting) {
  resetMeetingForm();
  meetingForm.id = row.id;
  meetingForm.planId = row.planId;
  meetingForm.meetingTime = row.meetingTime;
  meetingForm.place = row.place ?? '';
  meetingForm.guardianAttended = row.guardianAttended ?? '0';
  meetingForm.attendees = (row.attendees ?? []).map((item) => ({
    attended: Boolean(item.attended),
    name: item.name ?? '',
    role: item.role ?? '',
  }));
  while (meetingForm.attendees.length < 2) {
    meetingForm.attendees.push(blankAttendee());
  }
  meetingForm.minutes = row.minutes ?? '';
  meetingForm.decision = row.decision ?? '';
  meetingForm.attachmentIds = row.attachmentIds ?? '';
  meetingOpen.value = true;
  await loadPlanOptions();
  ensurePlanOption(row);
}

async function submitMeeting() {
  if (!meetingForm.planId) {
    message.warning('请选择绑定计划');
    return;
  }
  if (!meetingForm.meetingTime) {
    message.warning('请选择会议时间');
    return;
  }
  const attendees: FocusMeetingAttendee[] = meetingForm.attendees
    .map((item) => ({
      attended: Boolean(item.attended),
      name: item.name.trim(),
      role: item.role.trim() || undefined,
    }))
    .filter((item) => item.name.length > 0);
  if (attendees.length < 2) {
    message.warning('请至少填写 2 位参会人姓名');
    return;
  }
  const payload: FocusMeetingSaveForm = {
    attachmentIds: meetingForm.attachmentIds.trim() || undefined,
    attendees,
    decision: meetingForm.decision.trim() || undefined,
    guardianAttended: meetingForm.guardianAttended || '0',
    id: meetingForm.id,
    meetingTime: meetingForm.meetingTime,
    minutes: meetingForm.minutes.trim() || undefined,
    place: meetingForm.place.trim() || undefined,
    planId: meetingForm.planId,
  };
  meetingSaving.value = true;
  try {
    if (meetingForm.id) {
      await updateFocusMeetingApi(payload);
      message.success('会议已更新');
    } else {
      await createFocusMeetingApi(payload);
      message.success('会议已创建');
    }
    meetingOpen.value = false;
    refreshKey.value += 1;
  } finally {
    meetingSaving.value = false;
  }
}

/* ===== 归档 ===== */
const archiveOpen = ref(false);
const archiveSaving = ref(false);
const archiveTarget = ref<FocusMeeting | null>(null);
const archiveForm = reactive<FocusMeetingArchiveForm>({
  decision: '',
  minutes: '',
});

function openArchive(row: FocusMeeting) {
  archiveTarget.value = row;
  archiveForm.minutes = row.minutes ?? '';
  archiveForm.decision = row.decision ?? '';
  archiveOpen.value = true;
}

async function submitArchive() {
  if (!archiveTarget.value) return;
  if (!archiveForm.minutes.trim()) {
    message.warning('请填写会议纪要');
    return;
  }
  if (!archiveForm.decision.trim()) {
    message.warning('请填写会议决议');
    return;
  }
  archiveSaving.value = true;
  try {
    await archiveFocusMeetingApi(archiveTarget.value.id, {
      decision: archiveForm.decision.trim(),
      minutes: archiveForm.minutes.trim(),
    });
    message.success('会议已归档，归档后不可再修改');
    archiveOpen.value = false;
    refreshKey.value += 1;
  } finally {
    archiveSaving.value = false;
  }
}

/* ===== 详情 ===== */
const viewOpen = ref(false);
const viewLoading = ref(false);
const viewMeeting = ref<FocusMeeting | null>(null);

async function openView(row: FocusMeeting) {
  viewMeeting.value = row;
  viewOpen.value = true;
  viewLoading.value = true;
  try {
    viewMeeting.value = await getFocusMeetingDetailApi(row.id);
  } catch {
    // 保留列表行数据展示
  } finally {
    viewLoading.value = false;
  }
}

function toggleViewChecked(attendee: FocusMeetingAttendee) {
  if (!viewMeeting.value) return;
  const target = (viewMeeting.value.attendees ?? []).find(
    (item) => item.name === attendee.name && item.role === attendee.role,
  );
  if (target) target.attended = !target.attended;
}

onMounted(async () => {
  if (queryText('action') === 'create' && canAdd.value) {
    await openCreate();
  }
});
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button v-if="canAdd" type="primary" @click="openCreate">
        新建团队会议
      </Button>
    </template>

    <template #meetingNo="{ row }">
      <Button size="small" type="link" @click="openView(row)">
        {{ row.meetingNo || row.id }}
      </Button>
    </template>
    <template #planVersion="{ row }">v{{ row.planVersion ?? 1 }}</template>
    <template #attendees="{ row }">
      {{ (row.attendees ?? []).length }} 人 / 签到 {{ checkedInCount(row) }}
    </template>
    <template #guardianAttended="{ row }">
      <span>{{ row.guardianAttended === '1' ? '是' : '否' }}</span>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :text="statusText(row.status)"
        :tone="MEETING_STATUS_TONE[row.status] ?? 'blue'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openView(row)"> 详情 </Button>
      <Button
        v-if="canEdit && row.status === '1'"
        size="small"
        type="link"
        @click="openEdit(row)"
      >
        编辑
      </Button>
      <Button
        v-if="canArchive && row.status === '1'"
        size="small"
        type="link"
        @click="openArchive(row)"
      >
        归档
      </Button>
    </template>
  </BaseSearchTablePage>

  <!-- 新建 / 编辑会议 -->
  <Modal
    v-model:open="meetingOpen"
    :confirm-loading="meetingSaving"
    :title="meetingForm.id ? '编辑团队会议' : '新建团队会议'"
    width="820px"
    @ok="submitMeeting"
  >
    <Alert
      class="mb-3"
      message="会议绑定当前计划版本；参会人由组织者手工勾选签到；归档后会议纪要与决议不可再修改。"
      show-icon
      type="info"
    />
    <Form layout="vertical">
      <div class="base-form-grid-4">
        <FormItem class="base-col-span-2" label="绑定计划" required>
          <Select
            v-model:value="meetingForm.planId"
            :disabled="Boolean(meetingForm.id)"
            :loading="planLoading"
            :options="planOptions"
            option-filter-prop="label"
            placeholder="请选择当前生效计划版本"
            show-search
          />
        </FormItem>
        <FormItem label="会议时间" required>
          <DatePicker
            v-model:value="meetingForm.meetingTime"
            class="w-full"
            show-time
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
        <FormItem label="会议地点">
          <Input
            v-model:value="meetingForm.place"
            :maxlength="200"
            placeholder="如：康复科室会议室"
          />
        </FormItem>
        <FormItem label="监护人是否参加" required>
          <Select
            v-model:value="meetingForm.guardianAttended"
            :options="GUARDIAN_OPTIONS"
          />
        </FormItem>
        <FormItem class="base-col-span-2" label="附件 ID">
          <Input
            v-model:value="meetingForm.attachmentIds"
            :maxlength="500"
            placeholder="可选，多个附件 ID 以英文逗号分隔"
          />
        </FormItem>
      </div>

      <FormItem
        label="参会人（至少 2 位，姓名必填；签到可在此手工勾选）"
        required
      >
        <div class="attendee-list">
          <div
            v-for="(attendee, index) in meetingForm.attendees"
            :key="index"
            class="attendee-row"
          >
            <span class="attendee-index">{{ index + 1 }}</span>
            <Input v-model:value="attendee.name" placeholder="姓名（必填）" />
            <Input
              v-model:value="attendee.role"
              placeholder="角色，如：康复治疗师"
            />
            <Checkbox v-model:checked="attendee.attended">已签到</Checkbox>
            <Button
              danger
              size="small"
              type="link"
              @click="removeAttendee(index)"
            >
              移除
            </Button>
          </div>
          <Button size="small" type="dashed" @click="addAttendee">
            + 添加参会人
          </Button>
        </div>
      </FormItem>

      <FormItem label="会议纪要（可先留空，归档时必填）">
        <Textarea
          v-model:value="meetingForm.minutes"
          :maxlength="2000"
          placeholder="会议讨论过程与各方意见"
          :rows="3"
        />
      </FormItem>
      <FormItem label="会议决议（归档时必填）">
        <Textarea
          v-model:value="meetingForm.decision"
          :maxlength="1000"
          placeholder="形成的决议与下一步分工"
          :rows="2"
        />
      </FormItem>
    </Form>
  </Modal>

  <!-- 归档 -->
  <Modal
    v-model:open="archiveOpen"
    :confirm-loading="archiveSaving"
    ok-text="确认归档"
    title="归档团队会议"
    width="600px"
    @ok="submitArchive"
  >
    <Alert
      class="mb-3"
      message="归档后会议纪要与决议不可再修改；请确认内容完整。"
      show-icon
      type="warning"
    />
    <p v-if="archiveTarget" class="archive-target">
      {{ archiveTarget.meetingNo }} · {{ archiveTarget.meetingTime }} ·
      {{ archiveTarget.childName || '-' }}
    </p>
    <Form layout="vertical">
      <FormItem label="会议纪要" required>
        <Textarea
          v-model:value="archiveForm.minutes"
          :maxlength="2000"
          placeholder="请填写完整会议纪要"
          :rows="4"
        />
      </FormItem>
      <FormItem label="会议决议" required>
        <Textarea
          v-model:value="archiveForm.decision"
          :maxlength="1000"
          placeholder="请填写会议决议"
          :rows="3"
        />
      </FormItem>
    </Form>
  </Modal>

  <!-- 详情 -->
  <Modal
    v-model:open="viewOpen"
    :footer="null"
    title="团队会议详情"
    width="760px"
  >
    <div v-if="viewMeeting" class="meeting-detail">
      <Descriptions :column="2" bordered size="small">
        <DescriptionsItem label="会议编号">
          {{ viewMeeting.meetingNo || viewMeeting.id }}
        </DescriptionsItem>
        <DescriptionsItem label="状态">
          <BaseStatusTag
            :text="statusText(viewMeeting.status)"
            :tone="MEETING_STATUS_TONE[viewMeeting.status ?? ''] ?? 'blue'"
          />
        </DescriptionsItem>
        <DescriptionsItem label="绑定计划">
          {{ viewMeeting.planNo || viewMeeting.planId }} · v{{
            viewMeeting.planVersion ?? 1
          }}
        </DescriptionsItem>
        <DescriptionsItem label="儿童">
          {{ viewMeeting.childName || '-' }}
          <span v-if="viewMeeting.childNo" class="muted">
            （{{ viewMeeting.childNo }}）
          </span>
        </DescriptionsItem>
        <DescriptionsItem label="会议时间">
          {{ viewMeeting.meetingTime || '-' }}
        </DescriptionsItem>
        <DescriptionsItem label="会议地点">
          {{ viewMeeting.place || '-' }}
        </DescriptionsItem>
        <DescriptionsItem label="主持人">
          {{ viewMeeting.hostName || '-' }}
        </DescriptionsItem>
        <DescriptionsItem label="监护人参加">
          {{ viewMeeting.guardianAttended === '1' ? '是' : '否' }}
        </DescriptionsItem>
        <DescriptionsItem label="附件 ID" :span="2">
          {{ viewMeeting.attachmentIds || '-' }}
        </DescriptionsItem>
      </Descriptions>

      <div class="detail-block">
        <div class="detail-block__title">
          参会人（{{ (viewMeeting.attendees ?? []).length }} 人，已签到
          {{ checkedInCount(viewMeeting) }} 人，点击可手工切换签到）
        </div>
        <div v-if="(viewMeeting.attendees ?? []).length === 0" class="muted">
          暂无参会人记录
        </div>
        <div v-else class="attendee-tags">
          <button
            v-for="(attendee, index) in viewMeeting.attendees"
            :key="`${attendee.name}-${index}`"
            class="attendee-chip"
            :class="{ 'attendee-chip--checked': attendee.attended }"
            type="button"
            @click="toggleViewChecked(attendee)"
          >
            {{ attendeeLine(attendee) }}
            {{ attendee.attended ? ' · 已签到' : ' · 未签到' }}
          </button>
        </div>
      </div>

      <div class="detail-block">
        <div class="detail-block__title">会议纪要</div>
        <p class="detail-text">{{ viewMeeting.minutes || '暂无纪要' }}</p>
      </div>
      <div class="detail-block">
        <div class="detail-block__title">会议决议</div>
        <p class="detail-text">{{ viewMeeting.decision || '暂无决议' }}</p>
      </div>
      <p v-if="viewLoading" class="muted">正在加载最新详情...</p>
    </div>
  </Modal>
</template>

<style scoped>
.attendee-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.attendee-row {
  display: grid;
  grid-template-columns: 24px minmax(0, 1fr) minmax(0, 1fr) auto auto;
  gap: 8px;
  align-items: center;
}

.attendee-index {
  color: var(--base-muted);
  text-align: center;
}

.archive-target {
  margin-bottom: 12px;
  color: var(--base-muted);
}

.muted {
  color: var(--base-muted);
}

.meeting-detail {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.detail-block {
  padding: 10px 12px;
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.detail-block__title {
  margin-bottom: 6px;
  font-weight: 600;
  color: var(--base-ink);
}

.detail-text {
  margin: 0;
  color: var(--base-ink);
  white-space: pre-wrap;
}

.attendee-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.attendee-chip {
  padding: 3px 10px;
  color: var(--base-muted);
  cursor: pointer;
  background: transparent;
  border: 1px solid var(--base-line);
  border-radius: 999px;
}

.attendee-chip--checked {
  color: #15803d;
  background: #f0fdf4;
  border-color: #86efac;
}
</style>
