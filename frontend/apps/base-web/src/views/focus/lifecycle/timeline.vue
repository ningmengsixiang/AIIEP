<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusGuardianGrantViewData,
  FocusTimelineAuditData,
  FocusTimelineData,
  FocusTimelineEvent,
} from '#/api/focus/lifecycle';

import { computed, onMounted, ref, watch } from 'vue';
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
  Drawer,
  Empty,
  message,
  Spin,
  Tag,
} from 'ant-design-vue';

import {
  getFocusGuardianGrantsApi,
  getFocusTimelineApi,
  getFocusTimelineAuditApi,
} from '#/api/focus/lifecycle';

defineOptions({ name: 'FocusLifecycleTimeline' });

const TYPE_COLOR: Record<string, string> = {
  screen: 'blue',
  assessment: 'purple',
  assist: 'cyan',
  iep: 'geekblue',
  training: 'green',
  family: 'orange',
  classroom: 'teal',
  referral: 'magenta',
  report: 'gold',
};

const GENDER_LABELS: Record<string, string> = {
  '0': '未知',
  '1': '男',
  '2': '女',
};

const GRANT_STATUS_TONE: Record<string, BaseTone> = {
  '1': 'green',
  '2': 'red',
  '3': 'amber',
};

const route = useRoute();
const router = useRouter();
const accessStore = useAccessStore();

function hasPerm(code: string) {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(code);
}

const childId = computed(() => String(route.params.childId ?? ''));
const loading = ref(false);
const errorText = ref('');
const data = ref<FocusTimelineData | null>(null);
const selectedTypes = ref<string[]>([]);
const range = ref<[string, string] | undefined>();

const events = computed(() => data.value?.events ?? []);
const typeMetas = computed(() => data.value?.types ?? []);
const crossSummary = computed(() => data.value?.crossOrgSummary);
const sharedOrgs = computed(
  () => (crossSummary.value?.orgs ?? []).filter((o) => o.shared),
);

const detailOpen = ref(false);
const selectedEvent = ref<FocusTimelineEvent | null>(null);

const grantOpen = ref(false);
const grantLoading = ref(false);
const grantView = ref<FocusGuardianGrantViewData | null>(null);

const auditOpen = ref(false);
const auditLoading = ref(false);
const auditView = ref<FocusTimelineAuditData | null>(null);

function fmtTime(v?: string) {
  if (!v) return '—';
  return String(v).replace('T', ' ').slice(0, 16);
}

function typeLabel(type?: string) {
  return data.value?.types?.find((t) => t.type === type)?.label ?? type ?? '-';
}

function typeCount(type: string) {
  return data.value?.typeCounts?.[type] ?? 0;
}

function isTypeActive(type: string) {
  return selectedTypes.value.includes(type);
}

function statusTone(ev: FocusTimelineEvent): BaseTone {
  if (ev.placeholder) return 'amber';
  const s = ev.statusLabel ?? '';
  if (/(完成|确认|生效|有效|签发|接案|服务中|执行中|点评|审核|已发布|已点)/.test(s)) {
    return 'green';
  }
  if (/(作废|失败|撤销|撤回|关闭|过期|失效|退回)/.test(s)) {
    return 'red';
  }
  if (/(待|中|草稿|分析)/.test(s)) return 'blue';
  return 'blue';
}

function viewTag(ev: FocusTimelineEvent) {
  if (ev.placeholder) return '跨机构未共享';
  if (ev.crossOrg) return '跨机构共享';
  return '本机构';
}

function viewTagColor(ev: FocusTimelineEvent) {
  if (ev.placeholder) return 'warning';
  if (ev.crossOrg) return 'cyan';
  return 'default';
}

async function loadTimeline() {
  if (!childId.value) return;
  loading.value = true;
  errorText.value = '';
  try {
    data.value = await getFocusTimelineApi(childId.value, {
      types: selectedTypes.value.join(','),
      beginTime: range.value?.[0],
      endTime: range.value?.[1],
    });
  } catch (e: any) {
    data.value = null;
    errorText.value = e?.message || '时间轴加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

function onToggleType(type: string) {
  if (selectedTypes.value.includes(type)) {
    selectedTypes.value = selectedTypes.value.filter((t) => t !== type);
  } else {
    selectedTypes.value = [...selectedTypes.value, type];
  }
  loadTimeline();
}

function onSelectAll() {
  selectedTypes.value = [];
  loadTimeline();
}

function onRangeChange() {
  loadTimeline();
}

function resetFilters() {
  selectedTypes.value = [];
  range.value = undefined;
  loadTimeline();
}

function openEventDetail(ev: FocusTimelineEvent) {
  selectedEvent.value = ev;
  detailOpen.value = true;
}

function onEventClick(ev: FocusTimelineEvent) {
  if (ev.placeholder || ev.crossOrg || ev.readOnly || !ev.targetPath) {
    openEventDetail(ev);
    return;
  }
  router.push(ev.targetPath);
}

function goChildDetail() {
  router.push({ path: '/focus/child/detail', query: { id: childId.value } });
}

async function openGrants() {
  grantOpen.value = true;
  grantLoading.value = true;
  grantView.value = null;
  try {
    grantView.value = await getFocusGuardianGrantsApi(childId.value);
  } catch (e: any) {
    message.error(e?.message || '家长授权中心加载失败');
  } finally {
    grantLoading.value = false;
  }
}

async function openAudit() {
  auditOpen.value = true;
  auditLoading.value = true;
  auditView.value = null;
  try {
    auditView.value = await getFocusTimelineAuditApi(childId.value, 40);
  } catch (e: any) {
    message.error(e?.message || '审计摘要加载失败');
  } finally {
    auditLoading.value = false;
  }
}

function goAuditPage() {
  router.push({
    path: '/focus/audit',
    query: { childId: childId.value },
  });
}

onMounted(loadTimeline);
watch(
  () => route.params.childId,
  () => {
    selectedTypes.value = [];
    range.value = undefined;
    loadTimeline();
  },
);
</script>

<template>
  <BasePage>
    <div class="tl-header">
      <div class="tl-header__left">
        <Button @click="goChildDetail">返回儿童档案</Button>
        <div>
          <div class="tl-title">儿童 360 时间轴</div>
          <div class="tl-subtitle">
            汇聚筛查、评估、辅助检查、IEP、训练 / 数疗、家庭、课堂 / 学校、转介 / 共享、报告九类事件
          </div>
        </div>
      </div>
      <div class="tl-header__actions">
        <Button @click="openGrants">家长授权中心</Button>
        <Button @click="openAudit">审计记录</Button>
        <Button :loading="loading" type="primary" @click="loadTimeline">
          刷新
        </Button>
      </div>
    </div>

    <Alert
      v-if="errorText"
      class="mb-3"
      :message="errorText"
      show-icon
      type="error"
    />

    <Spin :spinning="loading">
      <!-- 顶部儿童概要（脱敏） -->
      <Card class="tl-card tl-summary" :bordered="false">
        <div v-if="data" class="tl-summary__grid">
          <div class="tl-summary__profile">
            <div class="tl-avatar">{{ data.childNameMask?.slice(0, 1) || '儿' }}</div>
            <div>
              <div class="tl-name">
                {{ data.childNameMask || '—' }}
                <BaseStatusTag
                  :text="data.statusLabel || data.status || '—'"
                  :tone="data.status === '1' ? 'green' : 'blue'"
                />
                <BaseStatusTag
                  :text="data.consentStatusLabel || data.consentStatus || '—'"
                  :tone="data.consentStatus === '1' ? 'green' : data.consentStatus === '3' ? 'red' : 'amber'"
                />
              </div>
              <div class="tl-meta">
                <span>档案号：{{ data.childNo || '—' }}</span>
                <span>性别：{{ GENDER_LABELS[data.gender ?? ''] ?? '未知' }}</span>
                <span>年龄：{{ data.age ?? '—' }} 岁</span>
                <span>出生日期：{{ data.birthDate || '—' }}</span>
              </div>
              <div class="tl-meta">
                <span>
                  主索引：
                  <template v-if="data.indexLinked">
                    {{ data.globalNo }}
                  </template>
                  <template v-else>未挂接</template>
                </span>
                <span>事件总数：{{ data.total ?? 0 }}</span>
                <span>本机构：{{ data.ownCount ?? 0 }}</span>
                <span v-if="(data.crossOrgCount ?? 0) > 0">
                  跨机构共享：{{ data.crossOrgCount }}
                </span>
                <span v-if="(data.placeholderCount ?? 0) > 0">
                  未共享占位：{{ data.placeholderCount }}
                </span>
              </div>
            </div>
          </div>
          <div class="tl-summary__stats">
            <div class="tl-stat">
              <div class="tl-stat__num">{{ data.crossOrgSummary?.linkedOrgCount ?? 0 }}</div>
              <div class="tl-stat__label">挂接机构</div>
            </div>
            <div class="tl-stat">
              <div class="tl-stat__num tl-stat__num--green">
                {{ data.crossOrgSummary?.sharedOrgCount ?? 0 }}
              </div>
              <div class="tl-stat__label">已共享</div>
            </div>
            <div class="tl-stat">
              <div class="tl-stat__num tl-stat__num--amber">
                {{ data.crossOrgSummary?.unsharedOrgCount ?? 0 }}
              </div>
              <div class="tl-stat__label">未共享</div>
            </div>
          </div>
        </div>
        <div v-else-if="!errorText" class="tl-summary__placeholder">
          正在加载儿童概要…
        </div>
      </Card>

      <!-- 跨机构挂接提示 -->
      <Alert
        v-if="(crossSummary?.linkedOrgCount ?? 0) > 0"
        class="mb-3"
        show-icon
        type="info"
      >
        <template #message>
          该儿童已挂接 {{ crossSummary?.linkedOrgCount }} 家跨机构档案：已共享
          {{ crossSummary?.sharedOrgCount }} 家，未共享
          {{ crossSummary?.unsharedOrgCount }} 家
        </template>
        <template #description>
          <div v-if="sharedOrgs.length" class="tl-org-list">
            <div v-for="(org, idx) in sharedOrgs" :key="idx" class="tl-org-row">
              <Tag color="cyan">已共享</Tag>
              <span class="tl-org-name">{{ org.tenantName }}</span>
              <span v-if="org.grantNo" class="tl-org-meta">授权 {{ org.grantNo }}</span>
              <span v-if="org.expireAt" class="tl-org-meta">
                到期 {{ fmtTime(org.expireAt) }}
              </span>
              <span v-if="org.scopeLabels?.length" class="tl-org-meta">
                范围：{{ org.scopeLabels.join('、') }}
              </span>
              <span v-if="(org.eventCount ?? 0) > 0" class="tl-org-meta">
                本次可见 {{ org.eventCount }} 条
              </span>
            </div>
          </div>
          <div class="tl-org-note">
            未共享机构不展示机构名称、医生与得分，仅显示「存在跨机构记录（未共享）」占位；已共享机构按授权范围只读展示。
            <a @click="openGrants">查看家长授权中心</a>
          </div>
        </template>
      </Alert>

      <!-- 筛选区 -->
      <Card class="tl-card tl-filter" :bordered="false">
        <div class="tl-filter__row">
          <span class="tl-filter__label">事件类型</span>
          <div class="tl-chips">
            <button
              class="tl-chip"
              :class="{ 'tl-chip--active': selectedTypes.length === 0 }"
              type="button"
              @click="onSelectAll"
            >
              全部
              <span class="tl-chip__count">{{ data?.total ?? 0 }}</span>
            </button>
            <button
              v-for="meta in typeMetas"
              :key="meta.type"
              class="tl-chip"
              :class="{ 'tl-chip--active': isTypeActive(meta.type) }"
              type="button"
              @click="onToggleType(meta.type)"
            >
              {{ meta.label }}
              <span class="tl-chip__count">{{ typeCount(meta.type) }}</span>
            </button>
          </div>
        </div>
        <div class="tl-filter__row tl-filter__row--second">
          <span class="tl-filter__label">时间范围</span>
          <DatePicker.RangePicker
            v-model:value="range"
            allow-clear
            value-format="YYYY-MM-DD"
            @change="onRangeChange"
          />
          <Button v-if="selectedTypes.length || range" type="link" @click="resetFilters">
            重置筛选
          </Button>
          <span class="tl-filter__hint">
            按时间倒序；同页最多展示 9 类事件（训练含数疗、课堂含学校、转介含共享）
          </span>
        </div>
      </Card>

      <!-- 时间轴列表 -->
      <Card class="tl-card tl-timeline" :bordered="false">
        <div class="tl-timeline__head">
          <span class="tl-timeline__title">事件时间轴</span>
          <span class="tl-timeline__count">
            共 {{ data?.total ?? 0 }} 条
            <template v-if="data?.truncated">（仅展示最近 300 条）</template>
          </span>
        </div>

        <Empty
          v-if="!loading && !errorText && events.length === 0"
          description="暂无符合条件的时间轴事件"
        />

        <div v-if="events.length" class="tl-items">
          <div
            v-for="ev in events"
            :key="ev.eventId"
            class="tl-item"
          >
            <div class="tl-rail">
              <span class="tl-dot" :class="`tl-dot--${ev.type}`"></span>
              <span class="tl-rail__line"></span>
            </div>
            <div class="tl-body">
              <div
                class="tl-event"
                :class="{
                  'tl-event--placeholder': ev.placeholder,
                  'tl-event--cross': ev.crossOrg && !ev.placeholder,
                }"
                @click="onEventClick(ev)"
              >
                <div class="tl-event__head">
                  <div class="tl-event__tags">
                    <Tag :color="TYPE_COLOR[ev.type] || 'default'">
                      {{ ev.typeLabel || typeLabel(ev.type) }}
                    </Tag>
                    <Tag v-if="ev.subTypeLabel">{{ ev.subTypeLabel }}</Tag>
                    <Tag :color="viewTagColor(ev)">{{ viewTag(ev) }}</Tag>
                    <BaseStatusTag
                      :text="ev.statusLabel || '-'"
                      :tone="statusTone(ev)"
                    />
                  </div>
                  <span class="tl-event__time">{{ fmtTime(ev.occurredAt) }}</span>
                </div>

                <div class="tl-event__title">{{ ev.title }}</div>
                <div class="tl-event__summary">{{ ev.summary }}</div>

                <div class="tl-event__foot">
                  <span class="tl-event__org">
                    <template v-if="ev.placeholder">
                      明细已脱敏，未泄露机构、人员与得分
                    </template>
                    <template v-else-if="ev.institutionName">
                      {{ ev.crossOrg ? '来源机构：' : '所属机构：' }}{{ ev.institutionName }}
                    </template>
                    <template v-else>—</template>
                  </span>
                  <div class="tl-event__ops">
                    <Button size="small" @click.stop="openEventDetail(ev)">
                      只读摘要
                    </Button>
                    <Button
                      v-if="ev.targetPath && !ev.crossOrg && !ev.placeholder"
                      size="small"
                      type="link"
                      @click.stop="onEventClick(ev)"
                    >
                      前往原详情
                    </Button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>
      </Card>
    </Spin>

    <!-- 事件只读摘要 -->
    <Drawer
      v-model:open="detailOpen"
      :title="selectedEvent?.title || '只读摘要'"
      width="640"
    >
      <template v-if="selectedEvent">
        <Alert
          v-if="selectedEvent.placeholder"
          class="mb-3"
          message="跨机构记录未共享"
          description="该跨机构挂接档案尚未获得家长共享授权，系统仅展示占位，不展示机构名称、医生姓名与得分明细。"
          show-icon
          type="warning"
        />
        <Alert
          v-else-if="selectedEvent.crossOrg"
          class="mb-3"
          message="跨机构共享数据（只读）"
          :description="`已通过家长共享授权读取，来源机构：${selectedEvent.institutionName || '—'}；本次访问已写入访问日志。`"
          show-icon
          type="info"
        />
        <Alert
          v-else-if="selectedEvent.readOnly"
          class="mb-3"
          message="只读摘要"
          description="该事件所属模块的详情页尚未上线，当前提供只读摘要查看，不改写原始记录。"
          show-icon
          type="info"
        />

        <Descriptions bordered :column="2" size="small">
          <DescriptionsItem label="事件类型">
            <Tag :color="TYPE_COLOR[selectedEvent.type] || 'default'">
              {{ selectedEvent.typeLabel || typeLabel(selectedEvent.type) }}
            </Tag>
            <Tag v-if="selectedEvent.subTypeLabel">{{ selectedEvent.subTypeLabel }}</Tag>
          </DescriptionsItem>
          <DescriptionsItem label="状态">
            <BaseStatusTag
              :text="selectedEvent.statusLabel || '-'"
              :tone="statusTone(selectedEvent)"
            />
          </DescriptionsItem>
          <DescriptionsItem label="发生时间">
            {{ fmtTime(selectedEvent.occurredAt) }}
          </DescriptionsItem>
          <DescriptionsItem label="数据归属">
            <Tag :color="viewTagColor(selectedEvent)">{{ viewTag(selectedEvent) }}</Tag>
          </DescriptionsItem>
          <DescriptionsItem label="所属机构">
            {{ selectedEvent.institutionName || (selectedEvent.placeholder ? '未授权，已脱敏' : '—') }}
          </DescriptionsItem>
          <DescriptionsItem label="事件编号">
            {{ selectedEvent.eventId }}
          </DescriptionsItem>
          <DescriptionsItem label="摘要" :span="2">
            {{ selectedEvent.summary || '—' }}
          </DescriptionsItem>
          <DescriptionsItem label="说明" :span="2">
            <span v-if="selectedEvent.placeholder">
              需由家长在家长授权中心完成共享授权后，方可查看该机构的跨机构记录明细。
            </span>
            <span v-else-if="selectedEvent.readOnly">
              只读摘要不提供修改、删除入口；如需完整操作请前往对应业务模块。
            </span>
            <span v-else>
              点击下方「前往原详情」可查看原始业务记录；本页仅做聚合展示。
            </span>
          </DescriptionsItem>
        </Descriptions>

        <div class="tl-drawer-actions">
          <Button @click="detailOpen = false">关闭</Button>
          <Button
            v-if="selectedEvent.targetPath && !selectedEvent.placeholder"
            type="primary"
            @click="router.push(selectedEvent.targetPath!)"
          >
            前往原详情
          </Button>
        </div>
      </template>
    </Drawer>

    <!-- 家长授权中心（管理侧只读） -->
    <Drawer
      v-model:open="grantOpen"
      title="家长授权中心（管理侧只读）"
      width="820"
    >
      <Alert
        class="mb-3"
        message="机构侧只读视图"
        description="用于查看本儿童的共享授权范围、期限、剩余天数、最近访问摘要与撤回 / 续期留痕；机构端不提供撤回或续期操作，相关操作由家长在家长端完成。"
        show-icon
        type="info"
      />
      <Spin :spinning="grantLoading">
        <template v-if="grantView">
          <div class="tl-grant-stats">
            <div class="tl-grant-stat">
              <div class="tl-stat__num">{{ grantView.total ?? 0 }}</div>
              <div class="tl-stat__label">全部授权</div>
            </div>
            <div class="tl-grant-stat">
              <div class="tl-stat__num tl-stat__num--green">{{ grantView.activeCount ?? 0 }}</div>
              <div class="tl-stat__label">有效</div>
            </div>
            <div class="tl-grant-stat">
              <div class="tl-stat__num tl-stat__num--red">{{ grantView.revokedCount ?? 0 }}</div>
              <div class="tl-stat__label">已撤销</div>
            </div>
            <div class="tl-grant-stat">
              <div class="tl-stat__num tl-stat__num--amber">{{ grantView.expiredCount ?? 0 }}</div>
              <div class="tl-stat__label">已过期</div>
            </div>
          </div>

          <div class="tl-section-title">共享授权（{{ grantView.grants?.length ?? 0 }}）</div>
          <Empty
            v-if="!grantView.grants?.length"
            description="该儿童暂无共享授权记录"
          />
          <div
            v-for="g in grantView.grants"
            :key="String(g.id)"
            class="tl-grant-card"
          >
            <div class="tl-grant-card__head">
              <div class="tl-grant-card__no">
                {{ g.grantNo }}
                <Tag :color="g.direction === 'out' ? 'blue' : 'purple'">
                  {{ g.directionLabel || (g.direction === 'out' ? '本机构对外授权' : '本机构接收共享') }}
                </Tag>
              </div>
              <BaseStatusTag
                :text="g.statusLabel || g.status || '-'"
                :tone="GRANT_STATUS_TONE[g.status ?? ''] ?? 'blue'"
              />
            </div>
            <div class="tl-grant-card__grid">
              <div><span class="tl-label">授权机构</span>{{ g.fromTenantName || '—' }}</div>
              <div><span class="tl-label">接收机构</span>{{ g.toTenantName || '—' }}</div>
              <div>
                <span class="tl-label">共享范围</span>
                <Tag v-for="(label, idx) in g.scopeLabels || []" :key="idx" color="blue">
                  {{ label }}
                </Tag>
                <span v-if="!g.scopeLabels?.length">—</span>
              </div>
              <div>
                <span class="tl-label">剩余天数</span>
                <span :class="(g.remainingDays ?? 0) > 0 ? 'tl-remain' : 'tl-remain tl-remain--zero'">
                  {{ g.remainingDays ?? 0 }} 天
                </span>
              </div>
              <div><span class="tl-label">开始时间</span>{{ fmtTime(g.startTime) }}</div>
              <div><span class="tl-label">到期时间</span>{{ fmtTime(g.expireAt) }}</div>
              <div><span class="tl-label">接收确认</span>
                {{ g.receiverConfirmed ? `已确认 ${fmtTime(g.receiverConfirmedAt)}` : '待接收方确认' }}
              </div>
              <div><span class="tl-label">续期次数</span>{{ g.renewCount ?? 0 }} 次</div>
              <div class="tl-grant-card__full">
                <span class="tl-label">授权用途</span>{{ g.purpose || '—' }}
              </div>
              <div v-if="g.revokeReason" class="tl-grant-card__full">
                <span class="tl-label">撤回原因</span>{{ g.revokeReason }}
              </div>
            </div>

            <div class="tl-grant-access">
              <div class="tl-grant-access__title">
                最近访问摘要
                <span class="tl-grant-access__count">累计 {{ g.accessCount ?? 0 }} 次</span>
              </div>
              <div v-if="!g.recentAccesses?.length" class="tl-muted">暂无访问记录</div>
              <div v-else class="tl-access-list">
                <div
                  v-for="(a, idx) in g.recentAccesses"
                  :key="idx"
                  class="tl-access-row"
                >
                  <span class="tl-access-time">{{ fmtTime(a.accessTime) }}</span>
                  <span>{{ a.accessorMask || '—' }}</span>
                  <Tag>{{ a.scopeLabel || a.scopeKey || '共享数据' }}</Tag>
                  <span class="tl-access-org">{{ a.toTenantName || '—' }}</span>
                  <span class="tl-access-desc">{{ a.accessDesc || '—' }}</span>
                </div>
              </div>
            </div>
          </div>

          <div class="tl-section-title">授权与撤回 / 续期留痕</div>
          <Empty
            v-if="!grantView.trails?.length"
            description="暂无授权留痕"
          />
          <div v-else class="tl-trails">
            <div v-for="(t, idx) in grantView.trails" :key="idx" class="tl-trail">
              <div class="tl-trail__dot"></div>
              <div class="tl-trail__body">
                <div class="tl-trail__head">
                  <span class="tl-trail__action">{{ t.actionLabel || t.action }}</span>
                  <span class="tl-trail__meta">
                    {{ t.actorMask || '—' }} · {{ fmtTime(t.time) }} · {{ t.grantNo || '—' }}
                  </span>
                </div>
                <div class="tl-trail__detail">{{ t.detail || '—' }}</div>
              </div>
            </div>
          </div>
        </template>
      </Spin>
    </Drawer>

    <!-- 审计摘要 -->
    <Drawer v-model:open="auditOpen" title="审计记录" width="720">
      <Spin :spinning="auditLoading">
        <template v-if="auditView">
          <div class="tl-audit-summary">
            <span>共 {{ auditView.total ?? 0 }} 条</span>
            <Tag color="blue">操作审计 {{ auditView.auditCount ?? 0 }}</Tag>
            <Tag color="cyan">共享访问日志 {{ auditView.accessCount ?? 0 }}</Tag>
            <Button
              v-if="hasPerm('focus:audit:list')"
              class="ml-auto"
              size="small"
              type="link"
              @click="goAuditPage"
            >
              前往审计日志页
            </Button>
          </div>
          <Empty
            v-if="!auditView.items?.length"
            description="暂无关联审计记录"
          />
          <div v-else class="tl-audit-list">
            <div v-for="item in auditView.items" :key="item.id" class="tl-audit-item">
              <div class="tl-audit-item__head">
                <div>
                  <Tag :color="item.source === 'access' ? 'cyan' : 'blue'">
                    {{ item.source === 'access' ? '共享访问日志' : '操作审计' }}
                  </Tag>
                  <span class="tl-audit-item__action">{{ item.actionLabel || item.action || '操作' }}</span>
                </div>
                <span class="tl-audit-item__time">{{ fmtTime(item.opTime) }}</span>
              </div>
              <div class="tl-audit-item__summary">{{ item.summary || '—' }}</div>
              <div class="tl-audit-item__meta">
                操作人（脱敏）：{{ item.operatorMask || '—' }}
                <template v-if="item.objName"> · 对象：{{ item.objName }}</template>
                <template v-if="item.module"> · 模块：{{ item.module }}</template>
              </div>
            </div>
          </div>
        </template>
      </Spin>
    </Drawer>
  </BasePage>
</template>

<style scoped>
.tl-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  margin-bottom: 12px;
  gap: 12px;
}

.tl-header__left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.tl-title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2329;
}

.tl-subtitle {
  margin-top: 2px;
  font-size: 12px;
  color: #8a9099;
}

.tl-header__actions {
  display: flex;
  gap: 8px;
}

.tl-card {
  margin-bottom: 12px;
  border-radius: 10px;
}

.tl-summary__grid {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.tl-summary__profile {
  display: flex;
  align-items: center;
  gap: 14px;
}

.tl-avatar {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52px;
  height: 52px;
  font-size: 20px;
  font-weight: 600;
  color: #3056d3;
  background: #eef2ff;
  border-radius: 50%;
}

.tl-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: 16px;
  font-weight: 600;
  color: #1f2329;
}

.tl-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 14px;
  margin-top: 4px;
  font-size: 12px;
  color: #646a73;
}

.tl-summary__stats {
  display: flex;
  gap: 22px;
  padding: 8px 16px;
  border-left: 1px solid #f0f0f0;
}

.tl-stat {
  min-width: 64px;
  text-align: center;
}

.tl-stat__num {
  font-size: 22px;
  font-weight: 600;
  line-height: 1.3;
  color: #1f2329;
}

.tl-stat__num--green {
  color: #2f7d4f;
}

.tl-stat__num--amber {
  color: #a16207;
}

.tl-stat__num--red {
  color: #c2410c;
}

.tl-stat__label {
  margin-top: 2px;
  font-size: 12px;
  color: #8a9099;
}

.tl-summary__placeholder {
  padding: 12px 0;
  color: #8a9099;
}

.tl-org-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.tl-org-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.tl-org-name {
  font-weight: 500;
}

.tl-org-meta {
  font-size: 12px;
  color: #646a73;
}

.tl-org-note {
  margin-top: 6px;
  font-size: 12px;
  color: #646a73;
}

.tl-filter__row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.tl-filter__row--second {
  margin-top: 12px;
}

.tl-filter__label {
  flex-shrink: 0;
  width: 64px;
  font-size: 13px;
  color: #646a73;
}

.tl-filter__hint {
  margin-left: auto;
  font-size: 12px;
  color: #8a9099;
}

.tl-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.tl-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 12px;
  font-size: 13px;
  color: #3d4450;
  cursor: pointer;
  background: #f5f6f7;
  border: 1px solid transparent;
  border-radius: 16px;
  transition: all 0.2s;
}

.tl-chip:hover {
  background: #eef2ff;
}

.tl-chip--active {
  color: #3056d3;
  background: #eef2ff;
  border-color: #3056d3;
}

.tl-chip__count {
  font-size: 12px;
  opacity: 0.75;
}

.tl-timeline__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.tl-timeline__title {
  font-size: 15px;
  font-weight: 600;
  color: #1f2329;
}

.tl-timeline__count {
  font-size: 12px;
  color: #8a9099;
}

.tl-items {
  display: flex;
  flex-direction: column;
}

.tl-item {
  display: flex;
  gap: 12px;
}

.tl-rail {
  position: relative;
  display: flex;
  flex-shrink: 0;
  flex-direction: column;
  align-items: center;
  width: 18px;
  padding-top: 18px;
}

.tl-dot {
  z-index: 1;
  width: 10px;
  height: 10px;
  background: #3056d3;
  border: 2px solid #fff;
  border-radius: 50%;
  box-shadow: 0 0 0 2px #dbe4ff;
}

.tl-dot--screen {
  background: #3056d3;
  box-shadow: 0 0 0 2px #dbe4ff;
}

.tl-dot--assessment {
  background: #6d28d9;
  box-shadow: 0 0 0 2px #ede9fe;
}

.tl-dot--assist {
  background: #0e7490;
  box-shadow: 0 0 0 2px #cffafe;
}

.tl-dot--iep {
  background: #3b4fc8;
  box-shadow: 0 0 0 2px #e0e7ff;
}

.tl-dot--training {
  background: #2f7d4f;
  box-shadow: 0 0 0 2px #dcfce7;
}

.tl-dot--family {
  background: #c2410c;
  box-shadow: 0 0 0 2px #ffedd5;
}

.tl-dot--classroom {
  background: #0f766e;
  box-shadow: 0 0 0 2px #ccfbf1;
}

.tl-dot--referral {
  background: #ae0fed;
  box-shadow: 0 0 0 2px #fae8ff;
}

.tl-dot--report {
  background: #a16207;
  box-shadow: 0 0 0 2px #fef3c7;
}

.tl-rail__line {
  flex: 1;
  width: 2px;
  margin: 4px 0;
  background: #eceef2;
}

.tl-item:last-child .tl-rail__line {
  display: none;
}

.tl-body {
  flex: 1;
  min-width: 0;
  padding-bottom: 12px;
}

.tl-event {
  padding: 12px 14px;
  cursor: pointer;
  background: #fff;
  border: 1px solid #eef0f3;
  border-radius: 10px;
  transition: all 0.2s;
}

.tl-event:hover {
  border-color: #c7d2fe;
  box-shadow: 0 4px 14px rgb(48 86 211 / 8%);
}

.tl-event--placeholder {
  cursor: default;
  background: #fffbf0;
  border-style: dashed;
  border-color: #f5d38a;
}

.tl-event--placeholder:hover {
  border-color: #f5d38a;
  box-shadow: none;
}

.tl-event--cross {
  background: #f7fdfd;
  border-color: #cdeeee;
}

.tl-event__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.tl-event__tags {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 4px;
}

.tl-event__time {
  flex-shrink: 0;
  font-size: 12px;
  color: #8a9099;
}

.tl-event__title {
  margin-top: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
  word-break: break-all;
}

.tl-event__summary {
  margin-top: 4px;
  font-size: 13px;
  color: #646a73;
  word-break: break-all;
}

.tl-event__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  margin-top: 8px;
}

.tl-event__org {
  font-size: 12px;
  color: #8a9099;
}

.tl-event__ops {
  display: flex;
  flex-shrink: 0;
  gap: 4px;
}

.tl-drawer-actions {
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  margin-top: 16px;
}

.tl-grant-stats {
  display: flex;
  gap: 10px;
  margin-bottom: 14px;
}

.tl-grant-stat {
  flex: 1;
  padding: 10px;
  text-align: center;
  background: #f7f8fa;
  border-radius: 8px;
}

.tl-section-title {
  margin: 16px 0 8px;
  font-size: 14px;
  font-weight: 600;
  color: #1f2329;
}

.tl-grant-card {
  padding: 12px 14px;
  margin-bottom: 10px;
  background: #fff;
  border: 1px solid #eceef2;
  border-radius: 10px;
}

.tl-grant-card__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.tl-grant-card__no {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  color: #1f2329;
}

.tl-grant-card__grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 6px 16px;
  font-size: 13px;
  color: #3d4450;
}

.tl-grant-card__full {
  grid-column: span 2;
}

.tl-label {
  display: inline-block;
  min-width: 64px;
  margin-right: 6px;
  color: #8a9099;
}

.tl-remain {
  font-weight: 600;
  color: #2f7d4f;
}

.tl-remain--zero {
  color: #8a9099;
}

.tl-grant-access {
  padding: 8px 10px;
  margin-top: 10px;
  background: #fafbfc;
  border-radius: 8px;
}

.tl-grant-access__title {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
  font-size: 13px;
  font-weight: 500;
  color: #1f2329;
}

.tl-grant-access__count {
  font-size: 12px;
  font-weight: 400;
  color: #8a9099;
}

.tl-muted {
  font-size: 12px;
  color: #8a9099;
}

.tl-access-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.tl-access-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #3d4450;
}

.tl-access-time {
  color: #646a73;
}

.tl-access-org {
  color: #646a73;
}

.tl-access-desc {
  color: #8a9099;
}

.tl-trails {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tl-trail {
  display: flex;
  gap: 8px;
}

.tl-trail__dot {
  flex-shrink: 0;
  width: 8px;
  height: 8px;
  margin-top: 6px;
  background: #3056d3;
  border-radius: 50%;
}

.tl-trail__body {
  flex: 1;
  padding-bottom: 8px;
  border-bottom: 1px dashed #eceef2;
}

.tl-trail__head {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  justify-content: space-between;
  gap: 6px;
}

.tl-trail__action {
  font-size: 13px;
  font-weight: 500;
  color: #1f2329;
}

.tl-trail__meta {
  font-size: 12px;
  color: #8a9099;
}

.tl-trail__detail {
  margin-top: 2px;
  font-size: 12px;
  color: #646a73;
}

.tl-audit-summary {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
  font-size: 13px;
  color: #3d4450;
}

.ml-auto {
  margin-left: auto;
}

.tl-audit-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.tl-audit-item {
  padding: 10px 12px;
  background: #fafbfc;
  border: 1px solid #eef0f3;
  border-radius: 8px;
}

.tl-audit-item__head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.tl-audit-item__action {
  font-size: 13px;
  font-weight: 500;
  color: #1f2329;
}

.tl-audit-item__time {
  font-size: 12px;
  color: #8a9099;
}

.tl-audit-item__summary {
  margin-top: 4px;
  font-size: 13px;
  color: #3d4450;
  word-break: break-all;
}

.tl-audit-item__meta {
  margin-top: 4px;
  font-size: 12px;
  color: #8a9099;
}
</style>