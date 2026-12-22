<script lang="ts" setup>
import type { FocusChildOptions } from '#/api/focus/child';
import type {
  FocusSchedule,
  FocusScheduleForm,
  FocusScheduleWeek,
  FocusTrainingPlanItem,
} from '#/api/focus/training';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  DatePicker,
  Empty,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Radio,
  Select,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  getFocusChildListApi,
  getFocusChildOptionsApi,
} from '#/api/focus/child';
import {
  addFocusScheduleApi,
  getFocusScheduleWeekApi,
  getFocusTrainingPlanListApi,
  recordFocusScheduleAttendanceApi,
  updateFocusScheduleApi,
} from '#/api/focus/training';

defineOptions({ name: 'FocusScheduleWeek' });

const ATTENDANCE_OPTIONS = [
  { label: '未考勤', value: '0' },
  { label: '到场', value: '1' },
  { label: '迟到', value: '2' },
  { label: '请假', value: '3' },
  { label: '缺勤', value: '4' },
];
const ATTENDANCE_LABELS: Record<string, string> = {
  '0': '未考勤',
  '1': '到场',
  '2': '迟到',
  '3': '请假',
  '4': '缺勤',
};
const ATTENDANCE_TONES: Record<
  string,
  'blue' | 'green' | 'orange' | 'purple' | 'red'
> = {
  '0': 'blue',
  '1': 'green',
  '2': 'orange',
  '3': 'purple',
  '4': 'red',
};
const WEEKDAY_NAMES = ['周一', '周二', '周三', '周四', '周五', '周六', '周日'];

const accessStore = useAccessStore();
function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}
const canAdd = computed(() => hasPerm('focus:schedule:add'));
const canEdit = computed(() => hasPerm('focus:schedule:edit'));
const canAttendance = computed(() => hasPerm('focus:schedule:attendance'));

/* ===== 本地日期工具（避免 UTC 偏移） ===== */
function parseDate(value: string) {
  const [y, m, d] = value.split('-').map(Number);
  return new Date(y ?? 1970, (m ?? 1) - 1, d ?? 1);
}

function formatDate(date: Date) {
  const y = date.getFullYear();
  const m = `${date.getMonth() + 1}`.padStart(2, '0');
  const d = `${date.getDate()}`.padStart(2, '0');
  return `${y}-${m}-${d}`;
}

function addDays(value: string, days: number) {
  const date = parseDate(value);
  date.setDate(date.getDate() + days);
  return formatDate(date);
}

function mondayOf(value: string) {
  const date = parseDate(value);
  const day = date.getDay();
  const offset = day === 0 ? -6 : 1 - day;
  date.setDate(date.getDate() + offset);
  return formatDate(date);
}

function todayStr() {
  return formatDate(new Date());
}

const weekStart = ref(mondayOf(todayStr()));
const weekData = ref<FocusScheduleWeek>({
  checkedCount: 0,
  items: [],
  presentCount: 0,
  total: 0,
});
const loading = ref(false);
const errorMsg = ref('');

const childOptions = ref<{ label: string; value: string }[]>([]);
const deptOptions = ref<{ label: string; value: string }[]>([]);
const userOptions = ref<{ label: string; value: string }[]>([]);
const planItems = ref<FocusTrainingPlanItem[]>([]);

const deptFilter = ref<string | undefined>(undefined);
const implementerFilter = ref<string | undefined>(undefined);

const days = computed(() => {
  const start = weekData.value.weekStart || weekStart.value;
  return WEEKDAY_NAMES.map((name, index) => {
    const date = addDays(start, index);
    return {
      date,
      isToday: date === todayStr(),
      label: name,
      shortDate: date.slice(5),
      items: (weekData.value.items ?? []).filter((it) => it.planDate === date),
    };
  });
});

const planItemOptions = computed(() =>
  planItems.value.map((item) => ({
    label: `${item.planItemNo || '计划项'} · ${item.childName || ''} · ${item.goalDesc || item.activityDesc || ''}`,
    value: String(item.id),
  })),
);

async function loadWeek() {
  loading.value = true;
  errorMsg.value = '';
  try {
    const res = await getFocusScheduleWeekApi({
      deptId: deptFilter.value || undefined,
      implementerId: implementerFilter.value || undefined,
      start: weekStart.value,
    });
    weekData.value = res;
    if (res.weekStart) {
      weekStart.value = res.weekStart;
    }
  } catch {
    errorMsg.value = '排课周视图加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

async function loadBaseOptions() {
  const [childRes, optionRes] = await Promise.all([
    getFocusChildListApi({ currentPage: 1, pageSize: 200 }, {}).catch(() => ({
      items: [],
      total: 0,
    })),
    getFocusChildOptionsApi().catch(
      (): FocusChildOptions => ({ depts: [], users: [] }),
    ),
  ]);
  childOptions.value = childRes.items.map((child) => ({
    label: `${child.name ?? '未命名'}${child.childNo ? ` · ${child.childNo}` : ''}`,
    value: String(child.id),
  }));
  deptOptions.value = (optionRes.depts ?? []).map((d) => ({
    label: d.deptName,
    value: String(d.deptId),
  }));
  userOptions.value = (optionRes.users ?? []).map((u) => ({
    label: `${u.nickName || u.userName || '用户'}${u.userName ? `（${u.userName}）` : ''}`,
    value: String(u.userId),
  }));
}

async function loadPlanItems() {
  try {
    const res = await getFocusTrainingPlanListApi(
      { currentPage: 1, pageSize: 200 },
      { status: '1', changeFlag: '0' },
    );
    planItems.value = res.items ?? [];
  } catch {
    planItems.value = [];
  }
}

function goWeek(delta: number) {
  weekStart.value = addDays(weekStart.value, delta * 7);
  loadWeek();
}

function goToday() {
  weekStart.value = mondayOf(todayStr());
  loadWeek();
}

function resetFilters() {
  deptFilter.value = undefined;
  implementerFilter.value = undefined;
  loadWeek();
}

/* ===== 排课新增 / 编辑 ===== */
const modalOpen = ref(false);
const submitting = ref(false);
const modalMode = ref<'add' | 'edit'>('add');
const editingRow = ref<FocusSchedule | undefined>(undefined);
const form = reactive<{
  childId?: string;
  endTime: string;
  implementerId?: string;
  place: string;
  planDate?: string;
  planItemId?: string;
  remark: string;
  startTime: string;
}>({
  childId: undefined,
  endTime: '',
  implementerId: undefined,
  place: '',
  planDate: undefined,
  planItemId: undefined,
  remark: '',
  startTime: '',
});

const linkLocked = computed(
  () => modalMode.value === 'edit' && Boolean(editingRow.value?.sessionId),
);

function openAdd(date?: string) {
  if (!canAdd.value) {
    return;
  }
  modalMode.value = 'add';
  editingRow.value = undefined;
  form.childId = undefined;
  form.planItemId = undefined;
  form.planDate = date || addDays(weekStart.value, 0);
  form.startTime = '09:00';
  form.endTime = '09:30';
  form.implementerId = undefined;
  form.place = '';
  form.remark = '';
  loadPlanItems();
  modalOpen.value = true;
}

function openEdit(row: FocusSchedule) {
  if (!canEdit.value) {
    return;
  }
  modalMode.value = 'edit';
  editingRow.value = row;
  form.planItemId =
    row.planItemId === null || row.planItemId === undefined
      ? undefined
      : String(row.planItemId);
  form.childId =
    row.childId === null || row.childId === undefined
      ? undefined
      : String(row.childId);
  form.planDate = row.planDate;
  form.startTime = row.startTime ?? '09:00';
  form.endTime = row.endTime ?? '09:30';
  form.implementerId =
    row.implementerId === null || row.implementerId === undefined
      ? undefined
      : String(row.implementerId);
  form.place = row.place ?? '';
  form.remark = row.remark ?? '';
  loadPlanItems();
  modalOpen.value = true;
}

function onPlanItemChange() {
  if (!form.planItemId) {
    return;
  }
  const item = planItems.value.find((it) => String(it.id) === form.planItemId);
  if (!item) {
    return;
  }
  form.childId =
    item.childId === null || item.childId === undefined
      ? undefined
      : String(item.childId);
  form.implementerId =
    item.implementerId === null || item.implementerId === undefined
      ? undefined
      : String(item.implementerId);
  form.place = item.place ?? '';
  if (form.planDate) {
    if (item.startDate && form.planDate < item.startDate) {
      form.planDate = item.startDate;
    }
    if (item.endDate && form.planDate > item.endDate) {
      form.planDate = item.endDate;
    }
  }
}

const TIME_RE = /^([01]?\d|2[0-3]):[0-5]\d$/;

function normalizeTime(value: string) {
  const [h, m] = value.trim().split(':');
  return `${(h ?? '0').padStart(2, '0')}:${m}`;
}

function validateForm(): string | undefined {
  if (modalMode.value === 'add' && !form.planItemId && !form.childId) {
    return '请选择儿童，或选择训练计划项自动带出儿童';
  }
  if (!form.planDate) {
    return '请选择排课日期';
  }
  if (
    !TIME_RE.test(form.startTime.trim()) ||
    !TIME_RE.test(form.endTime.trim())
  ) {
    return '开始 / 结束时间格式须为 HH:mm（如 09:00）';
  }
  if (normalizeTime(form.startTime) >= normalizeTime(form.endTime)) {
    return '结束时间必须晚于开始时间';
  }
  if (form.place.length > 50) {
    return '训练场所不超过 50 个字符';
  }
  if (form.remark.length > 500) {
    return '备注不超过 500 个字符';
  }
  return undefined;
}

async function submitForm() {
  const invalid = validateForm();
  if (invalid) {
    message.warning(invalid);
    return;
  }
  const payload: FocusScheduleForm = {
    childId: form.childId || undefined,
    endTime: normalizeTime(form.endTime),
    implementerId: form.implementerId || undefined,
    place: form.place.trim() || undefined,
    planDate: form.planDate ?? '',
    planItemId: form.planItemId || undefined,
    remark: form.remark.trim() || undefined,
    startTime: normalizeTime(form.startTime),
  };
  if (modalMode.value === 'edit' && editingRow.value) {
    payload.id = editingRow.value.id;
  }
  submitting.value = true;
  try {
    if (modalMode.value === 'edit') {
      await updateFocusScheduleApi(payload);
      message.success('排课已修改');
    } else {
      await addFocusScheduleApi(payload);
      message.success('排课已新增');
    }
    modalOpen.value = false;
    await loadWeek();
  } finally {
    submitting.value = false;
  }
}

/* ===== 考勤登记 ===== */
const attendanceOpen = ref(false);
const attendanceSubmitting = ref(false);
const attendanceTarget = ref<FocusSchedule | undefined>(undefined);
const attendanceForm = reactive({
  attendance: '1',
  sessionId: '',
});

function openAttendance(row: FocusSchedule) {
  if (!canAttendance.value) {
    return;
  }
  attendanceTarget.value = row;
  attendanceForm.attendance = row.attendance || '0';
  attendanceForm.sessionId = row.sessionId ?? '';
  attendanceOpen.value = true;
}

async function submitAttendance() {
  if (!attendanceTarget.value) {
    return;
  }
  if (attendanceForm.sessionId.trim().length > 64) {
    message.warning('训练场次号不超过 64 个字符');
    return;
  }
  attendanceSubmitting.value = true;
  try {
    await recordFocusScheduleAttendanceApi(attendanceTarget.value.id, {
      attendance: attendanceForm.attendance,
      sessionId: attendanceForm.sessionId.trim() || undefined,
    });
    message.success('考勤已记录');
    attendanceOpen.value = false;
    await loadWeek();
  } finally {
    attendanceSubmitting.value = false;
  }
}

onMounted(async () => {
  await Promise.all([loadBaseOptions(), loadWeek()]);
});
</script>

<template>
  <BasePage>
    <div class="sch-page">
      <div class="sch-hero">
        <div class="sch-hero__main">
          <div class="sch-hero__title">排课与考勤</div>
          <div class="sch-hero__desc">
            按周查看儿童训练排课（F5.2），支持关联训练计划项自动带出儿童 /
            实施人 / 场所，登记考勤并可关联训练场次；教师仅可见自己负责的儿童。
          </div>
          <div class="sch-hero__stats">
            <BaseStatusTag
              :text="`${weekData.weekStart || weekStart} ~ ${weekData.weekEnd || addDays(weekStart, 6)}`"
              tone="blue"
            />
            <BaseStatusTag
              :text="`共 ${weekData.total ?? 0} 节`"
              tone="purple"
            />
            <BaseStatusTag
              :text="`已考勤 ${weekData.checkedCount ?? 0} 节`"
              tone="green"
            />
            <BaseStatusTag
              :text="`到场 ${weekData.presentCount ?? 0} 节`"
              tone="teal"
            />
          </div>
        </div>
        <div class="sch-hero__side">
          <Button :loading="loading" @click="loadWeek">刷新</Button>
        </div>
      </div>

      <div class="sch-toolbar">
        <div class="sch-toolbar__left">
          <Button @click="goWeek(-1)">上一周</Button>
          <Button @click="goToday">本周</Button>
          <Button @click="goWeek(1)">下一周</Button>
          <Select
            v-model:value="deptFilter"
            allow-clear
            class="sch-filter"
            :options="deptOptions"
            option-filter-prop="label"
            placeholder="全部部门"
            show-search
            @change="loadWeek"
          />
          <Select
            v-model:value="implementerFilter"
            allow-clear
            class="sch-filter"
            :options="userOptions"
            option-filter-prop="label"
            placeholder="全部实施人"
            show-search
            @change="loadWeek"
          />
          <Button @click="resetFilters">重置</Button>
        </div>
        <Button v-if="canAdd" type="primary" @click="openAdd()">
          新增排课
        </Button>
      </div>

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadWeek">重试</Button>
        </template>
      </Alert>

      <Spin :spinning="loading">
        <div class="sch-week">
          <div
            v-for="day in days"
            :key="day.date"
            class="sch-day"
            :class="{ 'sch-day--today': day.isToday }"
          >
            <div class="sch-day__head">
              <div>
                <span class="sch-day__name">{{ day.label }}</span>
                <span class="sch-day__date">{{ day.shortDate }}</span>
              </div>
              <Button
                v-if="canAdd"
                size="small"
                type="link"
                @click="openAdd(day.date)"
              >
                + 排课
              </Button>
            </div>
            <div v-if="day.items.length === 0" class="sch-day__empty">
              暂无排课
            </div>
            <div v-for="row in day.items" :key="row.id" class="sch-card">
              <div class="sch-card__top">
                <span class="sch-card__time">
                  {{ row.startTime }}–{{ row.endTime }}
                </span>
                <BaseStatusTag
                  :text="ATTENDANCE_LABELS[row.attendance ?? '0'] || '未考勤'"
                  :tone="ATTENDANCE_TONES[row.attendance ?? '0'] ?? 'blue'"
                />
              </div>
              <div class="sch-card__child">
                {{ row.childName || '未命名儿童' }}
              </div>
              <div v-if="row.childNo" class="sch-card__muted">
                {{ row.childNo }}
              </div>
              <div class="sch-card__line">
                {{
                  row.goalDesc ||
                  row.activityDesc ||
                  row.planItemNo ||
                  '常规训练'
                }}
              </div>
              <div
                v-if="row.levelName || row.planItemNo"
                class="sch-card__meta"
              >
                <span v-if="row.planItemNo">{{ row.planItemNo }}</span>
                <span v-if="row.levelName">{{ row.levelName }}</span>
              </div>
              <div class="sch-card__meta">
                <span>{{ row.implementerName || '未指定实施人' }}</span>
                <span>{{ row.place || '未指定场所' }}</span>
              </div>
              <div v-if="row.sessionId" class="sch-card__meta">
                <span>场次：{{ row.sessionId }}</span>
              </div>
              <div v-if="row.remark" class="sch-card__remark">
                {{ row.remark }}
              </div>
              <div class="sch-card__actions">
                <Button
                  v-if="canEdit"
                  size="small"
                  type="link"
                  @click="openEdit(row)"
                >
                  编辑
                </Button>
                <Button
                  v-if="canAttendance"
                  size="small"
                  type="link"
                  @click="openAttendance(row)"
                >
                  考勤
                </Button>
              </div>
            </div>
          </div>
        </div>
        <div
          v-if="(weekData.items ?? []).length === 0 && !loading"
          class="sch-empty"
        >
          <Empty
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            description="本周暂无排课，可点击「新增排课」创建"
          />
        </div>
      </Spin>
    </div>

    <!-- 排课新增 / 编辑 -->
    <Modal
      v-model:open="modalOpen"
      :confirm-loading="submitting"
      :ok-text="modalMode === 'edit' ? '保存修改' : '确认新增'"
      :title="modalMode === 'edit' ? '编辑排课' : '新增排课'"
      width="720px"
      @ok="submitForm"
    >
      <Alert
        class="mb-3"
        message="选择训练计划项后将自动带出儿童、实施人与场所，排课日期须落在该计划项训练周期内；已关联训练场次的排课不可更换儿童或计划项。"
        show-icon
        type="info"
      />
      <Form layout="vertical">
        <FormItem label="关联训练计划项（可选）">
          <Select
            v-model:value="form.planItemId"
            :disabled="linkLocked"
            allow-clear
            :options="planItemOptions"
            option-filter-prop="label"
            placeholder="不关联则手动选择儿童"
            show-search
            @change="onPlanItemChange"
          />
        </FormItem>
        <div class="base-form-grid-4">
          <FormItem class="base-col-span-2" label="儿童" required>
            <Select
              v-model:value="form.childId"
              :disabled="linkLocked || Boolean(form.planItemId)"
              :options="childOptions"
              option-filter-prop="label"
              placeholder="请选择儿童"
              show-search
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="排课日期" required>
            <DatePicker
              v-model:value="form.planDate"
              class="w-full"
              placeholder="选择日期"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
        </div>
        <div class="base-form-grid-4">
          <FormItem label="开始时间" required>
            <Input
              v-model:value="form.startTime"
              :maxlength="5"
              placeholder="HH:mm"
            />
          </FormItem>
          <FormItem label="结束时间" required>
            <Input
              v-model:value="form.endTime"
              :maxlength="5"
              placeholder="HH:mm"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="实施人">
            <Select
              v-model:value="form.implementerId"
              allow-clear
              :options="userOptions"
              option-filter-prop="label"
              placeholder="可选"
              show-search
            />
          </FormItem>
        </div>
        <FormItem label="训练场所">
          <Input
            v-model:value="form.place"
            :maxlength="50"
            placeholder="如 感统训练室"
          />
        </FormItem>
        <FormItem label="备注">
          <Textarea
            v-model:value="form.remark"
            :maxlength="500"
            :rows="2"
            placeholder="可选"
            show-count
          />
        </FormItem>
      </Form>
    </Modal>

    <!-- 考勤登记 -->
    <Modal
      v-model:open="attendanceOpen"
      :confirm-loading="attendanceSubmitting"
      ok-text="保存考勤"
      title="考勤登记"
      width="560px"
      @ok="submitAttendance"
    >
      <div v-if="attendanceTarget" class="sch-att-summary">
        <div>
          <span class="sch-card__muted">儿童</span>
          <div>{{ attendanceTarget.childName || '—' }}</div>
        </div>
        <div>
          <span class="sch-card__muted">时间</span>
          <div>
            {{ attendanceTarget.planDate }} {{ attendanceTarget.startTime }}–{{
              attendanceTarget.endTime
            }}
          </div>
        </div>
      </div>
      <Form layout="vertical">
        <FormItem label="考勤状态" required>
          <Radio.Group v-model:value="attendanceForm.attendance">
            <Radio
              v-for="opt in ATTENDANCE_OPTIONS"
              :key="opt.value"
              :value="opt.value"
            >
              {{ opt.label }}
            </Radio>
          </Radio.Group>
        </FormItem>
        <FormItem label="关联训练场次号（可选）">
          <Input
            v-model:value="attendanceForm.sessionId"
            :maxlength="64"
            placeholder="填写已生成的训练场次 sessionId，须属于该儿童"
          />
        </FormItem>
      </Form>
    </Modal>
  </BasePage>
</template>

<style scoped>
.sch-page {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-5);
}

.sch-hero {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-4);
  align-items: center;
  justify-content: space-between;
  padding: var(--base-space-5);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-xl);
}

.sch-hero__main {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.sch-hero__title {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.sch-hero__desc {
  font-size: 13px;
  color: var(--base-muted);
}

.sch-hero__stats {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.sch-hero__side {
  display: flex;
  gap: var(--base-space-3);
  align-items: center;
}

.sch-toolbar {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: center;
  justify-content: space-between;
}

.sch-toolbar__left {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
}

.sch-filter {
  width: 190px;
}

.sch-week {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: var(--base-space-2);
  padding-bottom: 4px;
}

.sch-day {
  display: flex;
  flex-direction: column;
  gap: 6px;
  min-height: 180px;
  min-width: 0;
  padding: 8px;
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.sch-day--today {
  border-color: var(--base-primary-400);
  box-shadow: 0 0 0 2px var(--base-primary-50);
}

.sch-day__head {
  display: flex;
  gap: 2px;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 4px;
  border-bottom: 1px dashed var(--base-line);
}

.sch-day__head .ant-btn {
  height: 20px;
  padding: 0 2px;
  font-size: 11px;
}

.sch-day__name {
  font-size: 12px;
  font-weight: 600;
  color: var(--base-ink);
}

.sch-day__date {
  margin-left: 3px;
  font-size: 11px;
  color: var(--base-muted);
}

.sch-day__empty {
  padding: 12px 0;
  font-size: 11px;
  color: var(--base-muted);
  text-align: center;
}

.sch-card {
  display: flex;
  flex-direction: column;
  gap: 3px;
  min-width: 0;
  padding: 6px 8px;
  background: var(--base-neutral-50);
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-md);
}

.sch-card__top {
  display: flex;
  gap: 2px;
  align-items: center;
  justify-content: space-between;
}

.sch-card .base-status-tag {
  gap: 3px;
  padding: 1px 5px;
  font-size: 11px;
  line-height: 16px;
}

.sch-card .base-status-tag__dot {
  width: 4px;
  height: 4px;
}

.sch-card__time {
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 11px;
  white-space: nowrap;
  font-weight: 600;
  color: var(--base-primary-700);
}

.sch-card__child {
  font-size: 12px;
  line-height: 1.35;
  font-weight: 600;
  color: var(--base-ink);
}

.sch-card__line {
  display: -webkit-box;
  overflow: hidden;
  font-size: 11px;
  line-height: 1.45;
  color: var(--base-ink);
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
}

.sch-card__meta {
  display: flex;
  flex-wrap: wrap;
  gap: 2px 6px;
  font-size: 10px;
  color: var(--base-muted);
}

.sch-card__meta span {
  max-width: 100%;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.sch-card__muted {
  font-size: 11px;
  color: var(--base-muted);
}

.sch-card__remark {
  display: -webkit-box;
  overflow: hidden;
  font-size: 10px;
  color: var(--base-muted);
  overflow-wrap: anywhere;
  -webkit-line-clamp: 1;
  -webkit-box-orient: vertical;
}

.sch-card__actions {
  display: flex;
  gap: 2px;
  justify-content: flex-end;
}

.sch-card__actions .ant-btn {
  height: 22px;
  padding: 0 2px;
  font-size: 11px;
}

.sch-empty {
  padding: var(--base-space-5);
  margin-top: var(--base-space-3);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.sch-att-summary {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 12px;
  padding: 10px 12px;
  margin-bottom: 12px;
  font-size: 13px;
  background: var(--base-neutral-50);
  border-radius: var(--base-radius-sm);
}
</style>
