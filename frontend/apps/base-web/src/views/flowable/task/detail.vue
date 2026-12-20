<script lang="ts" setup>
import type { BaseSemantic } from '@base/ui-kit';

import type {
  FlowDiagram,
  FlowTaskDetail,
  FlowTimelineRow,
} from '#/api/flowable';

import { computed, onMounted, ref, watch } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  Empty,
  message,
  Modal,
  Spin,
  TabPane,
  Tabs,
} from 'ant-design-vue';

import {
  getInstanceDiagramApi,
  getInstanceTimelineApi,
  getTaskDetailApi,
} from '#/api/flowable';
import { refreshFlowMenuBadges } from '#/store/flow-badge';

import AttachmentPanel from '../components/AttachmentPanel.vue';
import FlowActionBar from '../components/FlowActionBar.vue';
import ProcessDiagram from '../components/ProcessDiagram.vue';
import ProcessTimeline from '../components/ProcessTimeline.vue';
import { useFlowUserNames } from '../userNames';
import { processMeta, resolveBusinessTabs } from './businessTabs';

/**
 * 流程任务统一详情页:待办 / 已办 / 已发 / 实例列表 / 业务单据共用
 * - ?taskId=活动任务:按节点配置展示办理按钮与业务页签
 * - ?taskId=历史任务 / ?instanceId:只读查看流程进度
 * - ?process=&businessKey=(草稿等无流程实例的单据):仅渲染业务页签,可内联编辑提交
 */
defineOptions({ name: 'FlowTaskDetailPage' });

const route = useRoute();
const router = useRouter();
const { nameOf } = useFlowUserNames();

const loading = ref(false);
const loadError = ref('');
const detail = ref<FlowTaskDetail | null>(null);
const diagram = ref<FlowDiagram | null>(null);
const timeline = ref<FlowTimelineRow[]>([]);
const diagramFullscreenOpen = ref(false);
/** 受控页签:动作成功后切到审批记录,普通刷新保持当前页签 */
const activeTab = ref('');

const taskId = computed(() => (route.query.taskId as string) || undefined);
const instanceId = computed(
  () => (route.query.instanceId as string) || undefined,
);
const processKey = computed(() => (route.query.process as string) || '');
const businessKey = computed(() => (route.query.businessKey as string) || '');

/** 业务单页模式:无流程实例(如草稿),只按流程注册表渲染业务页签 */
const businessOnly = computed(
  () =>
    !taskId.value &&
    !instanceId.value &&
    !!processKey.value &&
    !!businessKey.value,
);

const businessTabs = computed(() => {
  if (businessOnly.value) {
    return resolveBusinessTabs(processKey.value, []);
  }
  if (!detail.value) return [];
  return resolveBusinessTabs(
    detail.value.processDefinitionKey,
    detail.value.nodeTabs,
  );
});

const tabKeys = computed(() => [
  ...businessTabs.value.map((tab) => tab.key),
  ...(detail.value ? ['flow', 'records', 'attachments'] : []),
]);

/** 发起人修改环节(当前活动任务在发起人节点且本人可办理):流程按钮全部隐藏,只留业务侧保存/提交 */
const submitNodeMode = computed(() => {
  if (!detail.value?.active || !detail.value.operable) return false;
  const nodeKey = detail.value.task.taskDefinitionKey ?? '';
  return (
    processMeta(detail.value.processDefinitionKey)?.submitNodeKeys.includes(
      nodeKey,
    ) ?? false
  );
});

const headerName = computed(
  () =>
    detail.value?.instance.processDefinitionName ||
    processMeta(processKey.value)?.displayName ||
    '—',
);
const headerBusinessKey = computed(
  () => detail.value?.instance.businessKey || businessKey.value,
);

/** 允许上传附件的活动任务:可办理人、发起人或管理员(与后端校验一致) */
const uploadTaskId = computed(() => {
  if (!detail.value?.activeTaskId) return undefined;
  if (detail.value.operable || detail.value.initiator) {
    return detail.value.activeTaskId;
  }
  return undefined;
});

const statusText = computed(() => {
  if (businessOnly.value) return '草稿';
  if (!detail.value) return '';
  if (detail.value.instance.endTime) {
    return detail.value.instance.deleteReason ? '已终止' : '已结束';
  }
  // 运行中显示实例当前所在节点(并行分支多节点以"、"连接)
  return (
    detail.value.currentNodeNames ||
    (detail.value.active ? detail.value.task.name : '') ||
    '审批中'
  );
});

const statusSemantic = computed<BaseSemantic>(() => {
  if (businessOnly.value) return 'neutral';
  return detail.value?.instance.endTime ? 'neutral' : 'attention';
});

/**
 * @param silent 静默刷新:动作/页签保存后不闪整页 Spin,也不清空已有内容
 */
async function load(silent = false) {
  if (businessOnly.value) {
    detail.value = null;
    diagram.value = null;
    timeline.value = [];
    loadError.value = '';
    if (!tabKeys.value.includes(activeTab.value)) {
      activeTab.value = businessTabs.value[0]?.key ?? '';
    }
    return;
  }
  if (!taskId.value && !instanceId.value) {
    message.warning('缺少任务或实例标识,请从列表进入');
    router.replace('/');
    return;
  }
  if (!silent) loading.value = true;
  loadError.value = '';
  try {
    const detailData = await getTaskDetailApi({
      instanceId: instanceId.value,
      taskId: taskId.value,
    });
    detail.value = detailData;
    if (!tabKeys.value.includes(activeTab.value)) {
      activeTab.value = businessTabs.value[0]?.key ?? 'records';
    }
    // 流程图与时间线互不拖累:任一失败只影响自身区块
    const [diagramResult, timelineResult] = await Promise.allSettled([
      getInstanceDiagramApi(detailData.instance.id),
      getInstanceTimelineApi(detailData.instance.id),
    ]);
    diagram.value =
      diagramResult.status === 'fulfilled' ? diagramResult.value : null;
    timeline.value =
      timelineResult.status === 'fulfilled' ? timelineResult.value : [];
  } catch {
    if (silent) {
      message.error('刷新流程详情失败,请稍后重试');
    } else {
      loadError.value = '流程详情加载失败,请重试';
    }
  } finally {
    if (!silent) loading.value = false;
  }
}

/** 办理/驳回/转办等动作成功:切到审批记录页签看留痕,并静默刷新 */
function onActed() {
  activeTab.value = 'records';
  void load(true);
  void refreshFlowMenuBadges();
}

/** 办理被必填业务页签拦截:切到对应页签供填写 */
function onNeedTab(key: string) {
  if (tabKeys.value.includes(key)) {
    activeTab.value = key;
  }
}

/** 业务页签保存 / 附件变更:保持当前页签静默刷新 */
function onChanged() {
  void load(true);
}

/** 草稿提交成功:切到实例模式(同路由 query 变化由 watch 触发重载) */
function onSubmitted(newInstanceId: string) {
  router.replace({
    path: '/myflow/task-detail',
    query: { instanceId: newInstanceId },
  });
}

watch([taskId, instanceId, processKey, businessKey], () => {
  void load();
});

onMounted(() => load());

function back() {
  if (window.history.length > 1) {
    router.back();
  } else {
    router.push('/');
  }
}
</script>

<template>
  <BasePage>
    <div class="base-action-bar flow-task-detail__action-bar">
      <Button @click="back">返回列表</Button>
      <FlowActionBar
        v-if="detail"
        :detail="detail"
        :submit-node-mode="submitNodeMode"
        @acted="onActed"
        @need-tab="onNeedTab"
      />
    </div>

    <div v-if="detail || businessOnly" class="flow-task-detail__header">
      <div class="flow-task-detail__headline">
        <span class="flow-task-detail__flow-name">
          {{ headerName }}
        </span>
        <span v-if="headerBusinessKey" class="flow-task-detail__business-key">
          {{ headerBusinessKey }}
        </span>
        <span v-if="businessOnly" class="flow-task-detail__status">
          <BaseStatusTag :semantic="statusSemantic" :text="statusText" />
        </span>
      </div>
      <div v-if="detail" class="flow-task-detail__meta-row">
        <span class="flow-task-detail__meta-item">
          <span class="flow-task-detail__meta-label">发起人</span>
          {{ nameOf(detail.instance.startUserId) || '—' }}
        </span>
        <span class="flow-task-detail__meta-divider"></span>
        <span class="flow-task-detail__meta-item">
          <span class="flow-task-detail__meta-label">发起时间</span>
          {{ detail.instance.startTime || '—' }}
        </span>
        <template v-if="detail.active">
          <span class="flow-task-detail__meta-divider"></span>
          <span class="flow-task-detail__meta-item">
            <span class="flow-task-detail__meta-label">当前办理人</span>
            {{ nameOf(detail.task.assignee) || '候选待办' }}
          </span>
        </template>
        <template v-if="detail.instance.endTime">
          <span class="flow-task-detail__meta-divider"></span>
          <span class="flow-task-detail__meta-item">
            <span class="flow-task-detail__meta-label">结束时间</span>
            {{ detail.instance.endTime }}
          </span>
        </template>
        <template v-if="detail.instance.deleteReason">
          <span class="flow-task-detail__meta-divider"></span>
          <span class="flow-task-detail__meta-item">
            <span class="flow-task-detail__meta-label">结束原因</span>
            {{ detail.instance.deleteReason }}
          </span>
        </template>
        <span class="flow-task-detail__meta-divider"></span>
        <span class="flow-task-detail__status">
          <BaseStatusTag :semantic="statusSemantic" :text="statusText" />
        </span>
      </div>
    </div>

    <Spin :spinning="loading">
      <Empty v-if="loadError" :description="loadError">
        <Button type="primary" @click="load()">重试</Button>
      </Empty>
      <Empty
        v-else-if="businessOnly && businessTabs.length === 0"
        description="未找到该流程的业务页签"
      />
      <template v-else-if="detail || businessOnly">
        <Tabs v-model:active-key="activeTab">
          <TabPane v-for="tab in businessTabs" :key="tab.key" :tab="tab.title">
            <component
              :is="tab.component"
              :business-key="headerBusinessKey"
              :editable="
                tab.editable && !!detail && detail.active && detail.operable
              "
              :is-active="activeTab === tab.key"
              @changed="onChanged"
              @submitted="onSubmitted"
            />
          </TabPane>

          <TabPane v-if="detail" key="flow" tab="审批流程">
            <div v-if="diagram" class="mb-2 flex justify-end">
              <Button size="small" @click="diagramFullscreenOpen = true">
                全屏查看
              </Button>
            </div>
            <ProcessDiagram
              v-if="diagram"
              :active="diagram.active"
              :finished="diagram.finished"
              :xml="diagram.xml"
              style="height: 440px"
            />
            <Empty v-else description="暂无流程图" />
          </TabPane>

          <TabPane v-if="detail" key="records" tab="审批记录">
            <ProcessTimeline :rows="timeline" />
          </TabPane>

          <TabPane v-if="detail" key="attachments" tab="审批附件">
            <AttachmentPanel
              :instance-id="detail.instance.id"
              :task-id="uploadTaskId"
              @changed="onChanged"
            />
          </TabPane>
        </Tabs>

        <Modal
          v-model:open="diagramFullscreenOpen"
          :footer="null"
          title="审批流程"
          width="90%"
          wrap-class-name="base-modal-raw"
        >
          <ProcessDiagram
            v-if="diagram"
            :active="diagram.active"
            :finished="diagram.finished"
            :xml="diagram.xml"
            style="height: 72vh"
          />
        </Modal>
      </template>
    </Spin>
  </BasePage>
</template>

<style scoped>
.flow-task-detail__action-bar {
  padding-bottom: var(--base-space-2);
  margin-bottom: var(--base-space-2);
  border-bottom: 1px solid var(--base-line);
}

.flow-task-detail__header {
  padding-bottom: var(--base-space-2);
  margin-bottom: var(--base-space-2);
  text-align: center;
  border-bottom: 1px solid var(--base-line);
}

.flow-task-detail__headline {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
  justify-content: center;
}

.flow-task-detail__flow-name {
  font-size: 24px;
  font-weight: 600;
  color: var(--base-primary);
  letter-spacing: 1px;
}

.flow-task-detail__business-key {
  font-size: var(--base-font-size-base);
  font-weight: 600;
  color: var(--base-ink-2);
}

.flow-task-detail__meta-row {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-1) var(--base-space-3);
  align-items: center;
  justify-content: center;
  margin-top: var(--base-space-1);
  font-size: var(--base-font-size-sm);
  color: var(--base-ink-2);
}

.flow-task-detail__meta-label {
  margin-right: var(--base-space-1);
  color: var(--base-muted);
}

.flow-task-detail__meta-divider {
  width: 1px;
  height: 12px;
  background: var(--base-line);
}

.flow-task-detail__status {
  display: inline-flex;
}

.flow-task-detail__status :deep(.base-status-tag) {
  padding: 0 var(--base-space-2);
  font-size: 12px;
  line-height: 18px;
}

.flow-task-detail__status :deep(.base-status-tag__dot) {
  width: 5px;
  height: 5px;
}
</style>
