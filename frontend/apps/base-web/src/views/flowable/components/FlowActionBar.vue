<script lang="ts" setup>
import type { FormInstance } from 'ant-design-vue';

import type { FlowTaskDetail } from '#/api/flowable';
import type { UserPickerUser } from '#/api/system';

import { computed, reactive, ref } from 'vue';

import { useAccessStore, useUserStore } from '@vben/stores';

import {
  Button,
  Dropdown,
  Form,
  FormItem,
  Input,
  Menu,
  MenuItem,
  message,
  Modal,
  Select,
  Tag,
  Textarea,
} from 'ant-design-vue';

import {
  addSignTaskApi,
  assignTaskApi,
  completeTaskApi,
  delegateTaskApi,
  deleteInstanceApi,
  getRejectNodesApi,
  rejectTaskApi,
  remindInstanceApi,
  removeSignTaskApi,
  sendCcApi,
  transferTaskApi,
  withdrawInstanceApi,
} from '#/api/flowable';
import { getPurchaseByNoApi } from '#/api/purchase';
import UserPickerModal from '#/components/UserPickerModal.vue';

import { useFlowUserNames } from '../userNames';

/**
 * 流程任务操作区:按钮由节点配置(flowable:taskButtons)与操作权限共同控制
 * - 任务动作:办理(同意)/ 驳回 / 转办 / 委派 / 加签 / 指派(管理员)
 * - 实例动作(按实例状态与身份判定,与 taskId/instanceId 进入方式无关):
 *   撤回(发起人/管理员,本轮尚无审批人办结)、催办(发起人/管理员)、
 *   抄送(发起人/当前办理人/管理员)、终止(管理员)
 */
const props = defineProps<{
  detail: FlowTaskDetail;
  /** 发起人修改环节:隐藏全部流程按钮,只保留业务侧保存/提交 */
  submitNodeMode?: boolean;
}>();
/** acted:办理/驳回/转办/减签/抄送/实例动作成功(详情页切审批记录页签并刷新) */
/** needTab:办理被必填业务页签拦截时,请求详情页切换到指定页签 */
const emit = defineEmits<{ acted: []; needTab: [key: string] }>();

const accessStore = useAccessStore();
const userStore = useUserStore();
const { nameOf } = useFlowUserNames();

const currentUserId = computed(() => String(userStore.userInfo?.userId ?? ''));

const isAdmin = computed(
  () =>
    userStore.userInfo?.roles?.some(
      (role) => role === 'admin' || role === 'superadmin',
    ) ?? false,
);

function hasPermission(code: string) {
  return (
    accessStore.accessCodes.includes('*:*:*') ||
    accessStore.accessCodes.includes(code)
  );
}

function nodeAction(action: string) {
  return (
    props.detail.active &&
    props.detail.operable &&
    props.detail.allowedActions.includes(action)
  );
}

const canApprove = computed(
  () => nodeAction('approve') && hasPermission('flow:task:todo'),
);
const canReject = computed(
  () => nodeAction('reject') && hasPermission('flow:task:reject'),
);
const canCc = computed(
  () => props.detail.canCc && hasPermission('flow:task:cc'),
);
const canTransfer = computed(
  () => nodeAction('transfer') && hasPermission('flow:task:transfer'),
);
const canDelegate = computed(
  () => nodeAction('delegate') && hasPermission('flow:task:delegate'),
);
const canAddSign = computed(
  () => nodeAction('addSign') && hasPermission('flow:task:addsign'),
);
const canRemoveSign = computed(
  () =>
    nodeAction('removeSign') &&
    hasPermission('flow:task:removesign') &&
    props.detail.multiInstance,
);
const canAssign = computed(
  () =>
    props.detail.active &&
    props.detail.operable &&
    isAdmin.value &&
    hasPermission('flow:task:assign'),
);
const hasUserActions = computed(
  () =>
    canTransfer.value ||
    canDelegate.value ||
    canAddSign.value ||
    canRemoveSign.value ||
    canAssign.value,
);
const canWithdraw = computed(
  () => props.detail.canWithdraw && hasPermission('flow:task:withdraw'),
);
const canRemind = computed(
  () => props.detail.canRemind && hasPermission('flow:task:remind'),
);
const canTerminate = computed(
  () =>
    !props.detail.instance.endTime &&
    isAdmin.value &&
    hasPermission('flow:instance:remove'),
);

/* ===== 办理 ===== */
const completeOpen = ref(false);
const saving = ref(false);
const completeForm = reactive({ comment: '' });

/** 快捷审批意见:点击填入意见框 */
const approvePhrases = ['同意', '符合要求,同意办理', '同意,请按流程推进'];

/** 预算校验页签可写(财务备案/财务会签):办理前必须已保存预算核减意见 */
const editableBudgetTab = computed(() =>
  props.detail.nodeTabs.some(
    (tab) => tab.key === 'budget' && Boolean(tab.editable),
  ),
);

async function openComplete() {
  if (editableBudgetTab.value) {
    const requestNo = props.detail.instance.businessKey;
    const purchase = requestNo
      ? await getPurchaseByNoApi(requestNo).catch(() => null)
      : null;
    if (!purchase?.budgetOpinion) {
      message.warning(
        '请先在「预算校验」页签填写预算核减意见并保存,再办理任务',
      );
      emit('needTab', 'budget');
      return;
    }
  }
  Object.assign(completeForm, { comment: '' });
  completeOpen.value = true;
}

async function submitComplete() {
  if (saving.value) return;
  saving.value = true;
  try {
    await completeTaskApi(props.detail.task.id, {
      comment: completeForm.comment.trim() || undefined,
    });
    message.success('办理完成');
    completeOpen.value = false;
    emit('acted');
  } finally {
    saving.value = false;
  }
}

/* ===== 驳回 ===== */
const rejectOpen = ref(false);
const rejectFormRef = ref<FormInstance>();
const rejectNodes = ref<{ activityId: string; name: string }[]>([]);
const rejectForm = reactive<{ comment: string; targetActivityId?: string }>({
  comment: '',
});

const rejectStrategyTips: Record<string, string> = {
  initiator: '当前节点配置为只允许驳回到发起人节点。',
  previous: '当前节点配置为只允许驳回到上一节点。',
};
const rejectPhrases = [
  '材料不完整,请补充后重新提交',
  '不符合采购规定',
  '预算不足,暂缓采购',
];
const rejectFixed = computed(
  () =>
    Boolean(props.detail.rejectStrategy) &&
    props.detail.rejectStrategy !== 'any',
);

async function openReject() {
  Object.assign(rejectForm, { comment: '', targetActivityId: undefined });
  rejectNodes.value = await getRejectNodesApi(props.detail.task.id);
  if (rejectNodes.value.length === 0) {
    message.warning('当前任务没有可驳回的历史节点');
    return;
  }
  if (rejectNodes.value.length === 1) {
    rejectForm.targetActivityId = rejectNodes.value[0]?.activityId;
  }
  rejectOpen.value = true;
}

async function submitReject() {
  if (saving.value) return;
  try {
    await rejectFormRef.value?.validate();
  } catch {
    return;
  }
  const targetActivityId = rejectForm.targetActivityId;
  if (!targetActivityId) return;
  saving.value = true;
  try {
    await rejectTaskApi(props.detail.task.id, {
      comment: rejectForm.comment.trim() || undefined,
      targetActivityId,
    });
    message.success('已驳回');
    rejectOpen.value = false;
    emit('acted');
  } finally {
    saving.value = false;
  }
}

/* ===== 转办 / 委派 / 加签 / 指派 ===== */
type UserActionMode =
  | 'addsign-after'
  | 'addsign-before'
  | 'assign'
  | 'delegate'
  | 'transfer';

const userActionOpen = ref(false);
const userActionFormRef = ref<FormInstance>();
const userActionForm = reactive<{
  comment: string;
  mode: UserActionMode;
  userId: string;
}>({ comment: '', mode: 'transfer', userId: '' });

const userActionTitles: Record<UserActionMode, string> = {
  transfer: '转办任务',
  delegate: '委派任务',
  assign: '指派任务',
  'addsign-before': '前加签',
  'addsign-after': '后加签',
};

const userActionTips: Record<UserActionMode, string> = {
  transfer: '转办后由对方全权办理,任务不再回到本人。',
  delegate: '委派后由对方处理,处理完成后自动退回本人确认。',
  assign: '指派由管理员直接把任务分配给指定人,无需对方领取。',
  'addsign-before': '前加签:加签人先处理,处理完成后退回本人确认。',
  'addsign-after': '后加签:本人同意后,任务转交加签人终审。',
};

function openUserAction(mode: UserActionMode) {
  Object.assign(userActionForm, { comment: '', mode, userId: '' });
  pickedUserLabel.value = '';
  userActionOpen.value = true;
}

const userPickerRef = ref<InstanceType<typeof UserPickerModal>>();
const pickedUserLabel = ref('');

function onPickUser(users: UserPickerUser[]) {
  const user = users[0];
  if (!user) return;
  // 流程办理人以用户ID标识
  userActionForm.userId = String(user.userId ?? '');
  pickedUserLabel.value = `${user.nickName || user.userName}（${user.userName ?? user.userId}）`;
}

async function submitUserAction() {
  if (saving.value) return;
  try {
    await userActionFormRef.value?.validate();
  } catch {
    return;
  }
  const { comment, mode, userId } = userActionForm;
  const taskId = props.detail.task.id;
  saving.value = true;
  try {
    switch (mode) {
      case 'assign': {
        await assignTaskApi(taskId, {
          comment: comment.trim() || undefined,
          userId,
        });
        break;
      }
      case 'delegate': {
        await delegateTaskApi(taskId, {
          comment: comment.trim() || undefined,
          userId,
        });
        break;
      }
      case 'transfer': {
        await transferTaskApi(taskId, {
          comment: comment.trim() || undefined,
          userId,
        });
        break;
      }
      default: {
        await addSignTaskApi(taskId, {
          comment: comment.trim() || undefined,
          position: mode === 'addsign-before' ? 'before' : 'after',
          userId,
        });
      }
    }
    message.success('操作成功');
    userActionOpen.value = false;
    emit('acted');
  } finally {
    saving.value = false;
  }
}

/* ===== 减签(会签节点) ===== */
const removeSignOpen = ref(false);
const removeSignFormRef = ref<FormInstance>();
const removeSignForm = reactive<{ comment: string; userId?: string }>({
  comment: '',
});

const removeSignOptions = computed(() =>
  props.detail.signers
    .filter((signer) => signer.userId && signer.userId !== currentUserId.value)
    .map((signer) => {
      const userId = signer.userId ?? '';
      return {
        label: `${nameOf(userId)}（${userId}）`,
        value: userId,
      };
    }),
);

function openRemoveSign() {
  Object.assign(removeSignForm, { comment: '', userId: undefined });
  removeSignOpen.value = true;
}

async function submitRemoveSign() {
  if (saving.value) return;
  try {
    await removeSignFormRef.value?.validate();
  } catch {
    return;
  }
  const userId = removeSignForm.userId;
  if (!userId) return;
  saving.value = true;
  try {
    await removeSignTaskApi(props.detail.task.id, {
      comment: removeSignForm.comment.trim() || undefined,
      userId,
    });
    message.success('已减签');
    removeSignOpen.value = false;
    emit('acted');
  } finally {
    saving.value = false;
  }
}

/* ===== 抄送 ===== */
const ccOpen = ref(false);
const ccForm = reactive<{ content: string }>({ content: '' });
const ccUsers = ref<UserPickerUser[]>([]);
const ccPickerRef = ref<InstanceType<typeof UserPickerModal>>();

function openCc() {
  Object.assign(ccForm, { content: '' });
  ccUsers.value = [];
  ccOpen.value = true;
}

function onPickCcUsers(users: UserPickerUser[]) {
  const merged = [...ccUsers.value];
  for (const user of users) {
    const userId = String(user.userId ?? '');
    if (
      userId &&
      userId !== currentUserId.value &&
      !merged.some((item) => String(item.userId ?? '') === userId)
    ) {
      merged.push(user);
    }
  }
  ccUsers.value = merged;
}

function removeCcUser(userId?: number | string) {
  ccUsers.value = ccUsers.value.filter(
    (user) => String(user.userId ?? '') !== String(userId ?? ''),
  );
}

async function submitCc() {
  if (saving.value) return;
  const receivers = ccUsers.value
    .map((user) => String(user.userId ?? ''))
    .filter(Boolean);
  if (receivers.length === 0) {
    message.warning('请选择抄送接收人');
    return;
  }
  saving.value = true;
  try {
    await sendCcApi(props.detail.activeTaskId || props.detail.task.id, {
      content: ccForm.content.trim() || undefined,
      receivers,
    });
    message.success('已抄送');
    ccOpen.value = false;
    emit('acted');
  } finally {
    saving.value = false;
  }
}

/* ===== 实例动作 ===== */
const instanceId = computed(() => props.detail.instance.id);

function confirmWithdraw() {
  Modal.confirm({
    content: '撤回后流程回到发起人节点,可在业务单据修改后重新提交。',
    okText: '撤回',
    onOk: async () => {
      await withdrawInstanceApi(instanceId.value, '发起人撤回');
      message.success('已撤回');
      emit('acted');
    },
    title: '撤回流程',
  });
}

function confirmRemind() {
  Modal.confirm({
    content: '向当前办理人发送催办提醒?',
    okText: '催办',
    onOk: async () => {
      await remindInstanceApi(instanceId.value, '请尽快处理当前审批任务');
      message.success('已催办');
      emit('acted');
    },
    title: '催办',
  });
}

function confirmTerminate() {
  Modal.confirm({
    content: `确认终止该流程实例(${props.detail.instance.processDefinitionName})?`,
    okText: '终止',
    okType: 'danger',
    onOk: async () => {
      await deleteInstanceApi(instanceId.value);
      message.success('已终止');
      emit('acted');
    },
    title: '终止流程实例',
  });
}
</script>

<template>
  <template v-if="!submitNodeMode">
    <Button v-if="canApprove" type="primary" @click="openComplete">办理</Button>
    <Button v-if="canReject" @click="openReject">驳回</Button>
    <Button v-if="canCc" @click="openCc">抄送</Button>
    <Dropdown v-if="hasUserActions" :trigger="['click']">
      <Button>更多</Button>
      <template #overlay>
        <Menu>
          <MenuItem v-if="canTransfer" @click="openUserAction('transfer')">
            转办
          </MenuItem>
          <MenuItem v-if="canDelegate" @click="openUserAction('delegate')">
            委派
          </MenuItem>
          <MenuItem v-if="canAddSign" @click="openUserAction('addsign-before')">
            前加签
          </MenuItem>
          <MenuItem v-if="canAddSign" @click="openUserAction('addsign-after')">
            后加签
          </MenuItem>
          <MenuItem v-if="canRemoveSign" @click="openRemoveSign">
            减签
          </MenuItem>
          <MenuItem v-if="canAssign" @click="openUserAction('assign')">
            指派(管理员)
          </MenuItem>
        </Menu>
      </template>
    </Dropdown>
    <Button v-if="canWithdraw" @click="confirmWithdraw">撤回</Button>
    <Button v-if="canRemind" @click="confirmRemind">催办</Button>
    <Button v-if="canTerminate" danger @click="confirmTerminate">终止</Button>
  </template>

  <!-- 办理 -->
  <Modal
    v-model:open="completeOpen"
    :confirm-loading="saving"
    ok-text="办理完成"
    :title="`办理任务 · ${detail.task.name ?? ''}`"
    wrap-class-name="base-modal-sm"
    @ok="submitComplete"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="办理意见">
          <Textarea
            v-model:value="completeForm.comment"
            :rows="3"
            placeholder="选填,写入审批记录(Ctrl+Enter 提交)"
            @keydown.ctrl.enter.prevent="submitComplete"
          />
          <div class="mt-2 flex flex-wrap gap-1">
            <Tag
              v-for="phrase in approvePhrases"
              :key="phrase"
              class="cursor-pointer"
              @click="completeForm.comment = phrase"
            >
              {{ phrase }}
            </Tag>
          </div>
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 驳回 -->
  <Modal
    v-model:open="rejectOpen"
    :confirm-loading="saving"
    ok-text="驳回"
    :ok-button-props="{ danger: true }"
    :title="`驳回任务 · ${detail.task.name ?? ''}`"
    wrap-class-name="base-modal-sm"
    @ok="submitReject"
  >
    <Form ref="rejectFormRef" :model="rejectForm" layout="vertical">
      <div class="base-form-grid-1">
        <FormItem v-if="rejectFixed" label="驳回去向">
          <p class="text-[var(--base-neutral-500)]">
            {{ rejectStrategyTips[detail.rejectStrategy] }}
          </p>
        </FormItem>
        <FormItem
          label="驳回目标节点"
          name="targetActivityId"
          :rules="[
            {
              required: true,
              message: '请选择驳回目标节点',
              trigger: 'change',
            },
          ]"
        >
          <Select
            v-model:value="rejectForm.targetActivityId"
            :disabled="rejectFixed"
            :options="
              rejectNodes.map((node) => ({
                label: node.name,
                value: node.activityId,
              }))
            "
            placeholder="选择要退回的节点"
          />
        </FormItem>
        <FormItem label="驳回意见">
          <Textarea
            v-model:value="rejectForm.comment"
            :rows="3"
            placeholder="选填,写入审批记录(Ctrl+Enter 提交)"
            @keydown.ctrl.enter.prevent="submitReject"
          />
          <div class="mt-2 flex flex-wrap gap-1">
            <Tag
              v-for="phrase in rejectPhrases"
              :key="phrase"
              class="cursor-pointer"
              @click="rejectForm.comment = phrase"
            >
              {{ phrase }}
            </Tag>
          </div>
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 转办 / 委派 / 加签 / 指派 -->
  <Modal
    v-model:open="userActionOpen"
    :confirm-loading="saving"
    ok-text="确认"
    :title="userActionTitles[userActionForm.mode]"
    wrap-class-name="base-modal-sm"
    @ok="submitUserAction"
  >
    <p class="mb-3 text-[var(--base-neutral-500)]">
      {{ userActionTips[userActionForm.mode] }}
    </p>
    <Form ref="userActionFormRef" :model="userActionForm" layout="vertical">
      <div class="base-form-grid-1">
        <FormItem
          label="目标用户"
          name="userId"
          :rules="[{ required: true, message: '请选择目标用户' }]"
        >
          <div class="flex items-center gap-2">
            <Input
              :value="pickedUserLabel"
              placeholder="点击「选择」挑选人员"
              readonly
            />
            <Button class="shrink-0" @click="userPickerRef?.show()">
              选择
            </Button>
          </div>
        </FormItem>
        <FormItem label="说明">
          <Textarea
            v-model:value="userActionForm.comment"
            :rows="2"
            placeholder="选填,写入审批记录"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 减签 -->
  <Modal
    v-model:open="removeSignOpen"
    :confirm-loading="saving"
    ok-text="确认减签"
    :ok-button-props="{ danger: true }"
    :title="`减签 · ${detail.task.name ?? ''}`"
    wrap-class-name="base-modal-sm"
    @ok="submitRemoveSign"
  >
    <p class="mb-3 text-[var(--base-neutral-500)]">
      减签将移除所选会签人的待办,该会签人不再参与本节点会签。
    </p>
    <Form ref="removeSignFormRef" :model="removeSignForm" layout="vertical">
      <div class="base-form-grid-1">
        <FormItem
          label="移除会签人"
          name="userId"
          :rules="[{ required: true, message: '请选择要移除的会签人' }]"
        >
          <Select
            v-model:value="removeSignForm.userId"
            :options="removeSignOptions"
            placeholder="选择要移除的会签人"
          />
        </FormItem>
        <FormItem label="说明">
          <Textarea
            v-model:value="removeSignForm.comment"
            :rows="2"
            placeholder="选填,写入审批记录"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <!-- 抄送 -->
  <Modal
    v-model:open="ccOpen"
    :confirm-loading="saving"
    ok-text="发送抄送"
    title="抄送流程"
    wrap-class-name="base-modal-sm"
    @ok="submitCc"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="接收人" required>
          <div class="flex flex-wrap items-center gap-1">
            <Tag
              v-for="user in ccUsers"
              :key="user.userId"
              closable
              @close="removeCcUser(user.userId)"
            >
              {{ user.nickName || user.userName }}
            </Tag>
            <Button size="small" @click="ccPickerRef?.show()">选择人员</Button>
          </div>
        </FormItem>
        <FormItem label="抄送说明">
          <Textarea
            v-model:value="ccForm.content"
            :rows="2"
            placeholder="选填,接收人可在「抄送我的」中查看"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <UserPickerModal ref="userPickerRef" @confirm="onPickUser" />
  <UserPickerModal
    ref="ccPickerRef"
    multiple
    title="选择抄送接收人"
    @confirm="onPickCcUsers"
  />
</template>
