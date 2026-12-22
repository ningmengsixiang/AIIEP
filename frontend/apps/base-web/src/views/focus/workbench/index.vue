<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusWorkbenchCard,
  FocusWorkbenchItem,
  FocusWorkbenchSummary,
} from '#/api/focus/dashboard';

import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

import { useAccessStore, useUserStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import { Alert, Button, Empty, Spin } from 'ant-design-vue';

import { getFocusWorkbenchSummaryApi } from '#/api/focus/dashboard';

defineOptions({ name: 'FocusWorkbench' });

const ROLE_LABELS: Record<string, string> = {
  admin: '机构管理员',
  focus_doctor: '医师',
  focus_teacher: '教师',
  focus_therapist: '康复治疗师',
};
const VALID_TONES = new Set<BaseTone>(['blue', 'green', 'orange', 'red']);
const MAX_CARD_ITEMS = 8;
const REMINDER_GROUP = '到期提醒';
const EMPTY_KPI = {
  activePlanCount: 0,
  childCount: 0,
  dueSoonTotal: 0,
  openAssessmentCount: 0,
  overdueTotal: 0,
  reminderTotal: 0,
  todoTotal: 0,
  weekSessionCount: 0,
  weekTrainingMinutes: 0,
};

interface QuickAction {
  desc: string;
  icon: string;
  perm: string;
  path: string;
  title: string;
  tone: BaseTone;
}

const QUICK_ACTIONS: QuickAction[] = [
  {
    desc: '查看在册儿童档案与负责关系',
    icon: '👧',
    perm: 'focus:child:list',
    path: '/focus/child/index',
    title: '儿童档案',
    tone: 'blue',
  },
  {
    desc: '发起评估、录入观察与复核',
    icon: '📋',
    perm: 'focus:assessment:list',
    path: '/focus/assessment/index',
    title: '评估管理',
    tone: 'purple' as BaseTone,
  },
  {
    desc: '编制 IEP / IRP 与阶段评量',
    icon: '🎯',
    perm: 'focus:plan:list',
    path: '/focus/plan/index',
    title: '计划管理',
    tone: 'green',
  },
  {
    desc: '查看训练场次、时长与完成率',
    icon: '🧩',
    perm: 'focus:session:list',
    path: '/focus/train/session',
    title: '训练记录',
    tone: 'orange',
  },
  {
    desc: '维护关卡、科目与训练工具',
    icon: '⚙️',
    perm: 'focus:config:level',
    path: '/focus/config/level',
    title: '训练配置',
    tone: 'blue',
  },
];

const router = useRouter();
const accessStore = useAccessStore();
const userStore = useUserStore();

const loading = ref(false);
const errorMsg = ref('');
const summary = ref<FocusWorkbenchSummary>({
  cards: [],
  kpi: { ...EMPTY_KPI },
  roles: [],
});

const kpi = computed(() => ({ ...EMPTY_KPI, ...(summary.value.kpi ?? {}) }));
const todoCards = computed(() =>
  [...summary.value.cards]
    .filter((card) => card.group !== REMINDER_GROUP)
    .sort((a, b) => (b.total ?? 0) - (a.total ?? 0)),
);
const activeReminders = computed(() =>
  summary.value.cards
    .filter((card) => card.group === REMINDER_GROUP && card.total > 0)
    .sort((a, b) => {
      const score = (card: FocusWorkbenchCard) => {
        const expired = (card.items ?? []).some(
          (item) => (item.daysLeft ?? 0) < 0,
        );
        return expired ? 0 : 1;
      };
      return score(a) - score(b);
    }),
);
const todoTotal = computed(() =>
  todoCards.value.reduce((sum, card) => sum + (card.total ?? 0), 0),
);
const reminderTotal = computed(() =>
  activeReminders.value.reduce((sum, card) => sum + (card.total ?? 0), 0),
);
const can = (perm: string) => {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes(perm);
};
const quickActions = computed(() =>
  QUICK_ACTIONS.filter((action) => can(action.perm)),
);
const greeting = computed(() => {
  const hour = new Date().getHours();
  if (hour < 6) return '夜深了';
  if (hour < 11) return '早上好';
  if (hour < 14) return '中午好';
  if (hour < 18) return '下午好';
  return '晚上好';
});
const userName = computed(() => {
  const info = userStore.userInfo as Record<string, string> | undefined;
  return (
    info?.realName || info?.nickName || info?.userName || '老师'
  );
});

function roleText(role: string) {
  return ROLE_LABELS[role] ?? role;
}
function toneOf(tone?: string): BaseTone {
  return VALID_TONES.has(tone as BaseTone) ? (tone as BaseTone) : 'blue';
}
function visibleItems(card: FocusWorkbenchCard) {
  return (card.items ?? []).slice(0, MAX_CARD_ITEMS);
}
function openLink(path?: string) {
  if (!path) {
    return;
  }
  void router.push(path);
}
function itemTone(item: FocusWorkbenchItem): BaseTone {
  if ((item.daysLeft ?? 0) < 0) return 'red';
  if ((item.daysLeft ?? 99) <= 7) return 'orange';
  return toneOf(item.tone);
}
function cardHasOverdue(card: FocusWorkbenchCard) {
  return (card.items ?? []).some((item) => (item.daysLeft ?? 0) < 0);
}

async function loadSummary() {
  loading.value = true;
  errorMsg.value = '';
  try {
    summary.value = await getFocusWorkbenchSummaryApi();
  } catch {
    errorMsg.value = '工作台数据加载失败，请稍后重试';
  } finally {
    loading.value = false;
  }
}

onMounted(loadSummary);
</script>

<template>
  <BasePage>
    <div class="wb-page">
      <div class="wb-hero">
        <div class="wb-hero__main">
          <div class="wb-hero__hello">
            {{ greeting }}，{{ userName }}
            <span class="wb-hero__wave" aria-hidden="true">👋</span>
          </div>
          <div class="wb-hero__title">康教工作台</div>
          <div class="wb-hero__desc">
            实时汇总在册儿童、执行中计划、待完成评估与到期风险，优先处理已过期和
            7 天内到期事项。
          </div>
          <div class="wb-hero__roles">
            <BaseStatusTag
              v-for="role in summary.roles"
              :key="role"
              :text="roleText(role)"
              tone="blue"
            />
            <BaseStatusTag
              v-if="summary.admin"
              text="机构管理员视角 · 全院数据"
              tone="purple"
            />
            <span v-if="summary.roles.length === 0" class="wb-hero__muted">
              未获取到角色标识
            </span>
          </div>
        </div>
        <div class="wb-hero__side">
          <div class="wb-hero__badge">
            <span class="wb-hero__badge-dot"></span>
            数据实时查询
          </div>
          <Button :loading="loading" @click="loadSummary">刷新数据</Button>
        </div>
      </div>

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadSummary">重试</Button>
        </template>
      </Alert>

      <Spin :spinning="loading">
        <div class="wb-kpi-grid">
          <button
            class="wb-kpi"
            type="button"
            @click="openLink('/focus/child/index')"
          >
            <span class="wb-kpi__icon wb-kpi__icon--blue">👧</span>
            <span class="wb-kpi__body">
              <span class="wb-kpi__label">在册儿童</span>
              <strong class="wb-kpi__value">{{ kpi.childCount }}</strong>
              <span class="wb-kpi__sub">在训 / 暂停儿童</span>
            </span>
          </button>
          <button
            class="wb-kpi"
            type="button"
            @click="openLink('/focus/plan/index')"
          >
            <span class="wb-kpi__icon wb-kpi__icon--green">🎯</span>
            <span class="wb-kpi__body">
              <span class="wb-kpi__label">执行中计划</span>
              <strong class="wb-kpi__value">{{ kpi.activePlanCount }}</strong>
              <span class="wb-kpi__sub">当前生效 / 执行中 IEP</span>
            </span>
          </button>
          <button
            class="wb-kpi"
            type="button"
            @click="openLink('/focus/assessment/index')"
          >
            <span class="wb-kpi__icon wb-kpi__icon--purple">📋</span>
            <span class="wb-kpi__body">
              <span class="wb-kpi__label">待完成评估</span>
              <strong class="wb-kpi__value">{{ kpi.openAssessmentCount }}</strong>
              <span class="wb-kpi__sub">待开始 / 进行中</span>
            </span>
          </button>
          <button
            class="wb-kpi"
            type="button"
            @click="openLink('/focus/train/session')"
          >
            <span class="wb-kpi__icon wb-kpi__icon--orange">🧩</span>
            <span class="wb-kpi__body">
              <span class="wb-kpi__label">本周训练</span>
              <strong class="wb-kpi__value">
                {{ kpi.weekSessionCount }}
                <small>场</small>
              </strong>
              <span class="wb-kpi__sub">
                累计 {{ kpi.weekTrainingMinutes }} 分钟
              </span>
            </span>
          </button>
        </div>

        <div class="wb-overview">
          <div class="wb-overview__item">
            <span class="wb-overview__label">待办事项</span>
            <strong class="wb-overview__value">{{ todoTotal }}</strong>
            <span class="wb-overview__hint">待复核 / 审议 / 签字 / 评量 / 审核</span>
          </div>
          <div class="wb-overview__item wb-overview__item--warn">
            <span class="wb-overview__label">到期提醒</span>
            <strong class="wb-overview__value">{{ reminderTotal }}</strong>
            <span class="wb-overview__hint">同意书 / 计划 / 协议 / 授权 / 救助</span>
          </div>
          <div
            class="wb-overview__item"
            :class="{ 'wb-overview__item--danger': kpi.overdueTotal > 0 }"
          >
            <span class="wb-overview__label">已过期</span>
            <strong class="wb-overview__value">{{ kpi.overdueTotal }}</strong>
            <span class="wb-overview__hint">需立即续签或复评</span>
          </div>
          <div class="wb-overview__item">
            <span class="wb-overview__label">7 天内到期</span>
            <strong class="wb-overview__value">{{ kpi.dueSoonTotal }}</strong>
            <span class="wb-overview__hint">建议提前联系家长</span>
          </div>
        </div>

        <Alert
          v-if="kpi.overdueTotal > 0"
          class="wb-overdue-alert"
          :message="`当前有 ${kpi.overdueTotal} 项已过期事项，请优先处理同意书、计划复评或协议续签。`"
          show-icon
          type="error"
        />

        <div v-if="quickActions.length > 0" class="wb-section">
          <div class="wb-section__head">
            <h3 class="wb-section__title">快捷入口</h3>
            <span class="wb-section__hint">按当前角色权限展示常用操作</span>
          </div>
          <div class="wb-quick-grid">
            <button
              v-for="action in quickActions"
              :key="action.path"
              class="wb-quick"
              type="button"
              @click="openLink(action.path)"
            >
              <span class="wb-quick__icon">{{ action.icon }}</span>
              <span class="wb-quick__main">
                <span class="wb-quick__title">{{ action.title }}</span>
                <span class="wb-quick__desc">{{ action.desc }}</span>
              </span>
              <span class="wb-quick__arrow" aria-hidden="true">→</span>
            </button>
          </div>
        </div>

        <div class="wb-section">
          <div class="wb-section__head">
            <div>
              <h3 class="wb-section__title">待办事项</h3>
              <span class="wb-section__hint">
                待复核 / 待审议 / 待签字 / 待评量 / 待审核，按角色权限展示
              </span>
            </div>
            <BaseStatusTag :text="`共 ${todoTotal} 项待办`" tone="blue" />
          </div>

          <div v-if="todoCards.length > 0" class="wb-grid">
            <section
              v-for="card in todoCards"
              :key="card.key"
              class="wb-card"
              :class="[
                `wb-card--${card.key}`,
                { 'wb-card--zero': card.total === 0 },
              ]"
            >
              <header class="wb-card__head">
                <div class="wb-card__heading">
                  <span class="wb-card__group">{{ card.group }}</span>
                  <h4 class="wb-card__title">{{ card.title }}</h4>
                </div>
                <span
                  class="wb-card__count"
                  :class="{ 'is-zero': card.total === 0 }"
                >
                  {{ card.total }}
                </span>
              </header>
              <p class="wb-card__hint">{{ card.hint }}</p>

              <ul v-if="card.items.length > 0" class="wb-list">
                <li
                  v-for="item in visibleItems(card)"
                  :key="`${card.key}-${item.id}`"
                >
                  <button
                    class="wb-item"
                    type="button"
                    @click="openLink(item.linkPath)"
                  >
                    <span class="wb-item__main">
                      <span class="wb-item__title">{{ item.title }}</span>
                      <span class="wb-item__sub">{{ item.subtitle }}</span>
                    </span>
                    <span class="wb-item__side">
                      <BaseStatusTag
                        v-if="item.statusText"
                        :text="item.statusText"
                        :tone="itemTone(item)"
                      />
                      <span v-if="item.dueDate" class="wb-item__date">
                        {{ item.dueDate }}
                      </span>
                    </span>
                  </button>
                </li>
              </ul>
              <div v-else class="wb-empty">
                {{ card.emptyText || '暂无待办' }}
              </div>

              <footer class="wb-card__foot">
                <span class="wb-card__foot-text">
                  共 {{ card.total }} 条
                  <template v-if="card.total > visibleItems(card).length">
                    ，展示前 {{ visibleItems(card).length }} 条
                  </template>
                </span>
                <Button
                  v-if="card.viewAllPath"
                  size="small"
                  type="link"
                  @click="openLink(card.viewAllPath)"
                >
                  查看全部
                </Button>
              </footer>
            </section>
          </div>
          <Empty
            v-else
            :image="Empty.PRESENTED_IMAGE_SIMPLE"
            description="当前角色暂无待办卡片"
          />
        </div>

        <div class="wb-section wb-section--remind">
          <div class="wb-section__head">
            <div>
              <h3 class="wb-section__title">到期提醒</h3>
              <span class="wb-section__hint">
                同意书 30 天 / 计划 14 天（待复评）/ 定点协议 30 天 /
                跨机构授权即将到期 / 救助周期
              </span>
            </div>
            <div class="wb-remind-summary">
              <BaseStatusTag
                v-if="kpi.overdueTotal > 0"
                :text="`已过期 ${kpi.overdueTotal}`"
                tone="red"
              />
              <BaseStatusTag
                v-if="kpi.dueSoonTotal > 0"
                :text="`7 天内 ${kpi.dueSoonTotal}`"
                tone="orange"
              />
            </div>
          </div>

          <div v-if="activeReminders.length > 0" class="wb-remind-grid">
            <section
              v-for="card in activeReminders"
              :key="card.key"
              class="wb-remind"
              :class="
                cardHasOverdue(card)
                  ? 'wb-remind--red'
                  : `wb-remind--${toneOf(card.tone)}`
              "
            >
              <header class="wb-card__head">
                <div class="wb-card__heading">
                  <span class="wb-card__group">到期提醒</span>
                  <h4 class="wb-card__title">{{ card.title }}</h4>
                </div>
                <BaseStatusTag
                  :text="card.statusText || `${card.total} 项`"
                  :tone="cardHasOverdue(card) ? 'red' : toneOf(card.tone)"
                />
              </header>
              <p class="wb-card__hint">{{ card.hint }}</p>

              <ul class="wb-list">
                <li
                  v-for="item in visibleItems(card)"
                  :key="`${card.key}-${item.id}`"
                >
                  <button
                    class="wb-item"
                    type="button"
                    @click="openLink(item.linkPath)"
                  >
                    <span class="wb-item__main">
                      <span class="wb-item__title">{{ item.title }}</span>
                      <span class="wb-item__sub">{{ item.subtitle }}</span>
                    </span>
                    <span class="wb-item__side">
                      <BaseStatusTag
                        :text="item.statusText || '到期提醒'"
                        :tone="itemTone(item)"
                      />
                      <span v-if="item.dueDate" class="wb-item__date">
                        {{ item.dueDate }}
                      </span>
                    </span>
                  </button>
                </li>
              </ul>

              <footer class="wb-card__foot">
                <span class="wb-card__foot-text">
                  共 {{ card.total }} 条
                  <template v-if="card.total > visibleItems(card).length">
                    ，展示前 {{ visibleItems(card).length }} 条
                  </template>
                </span>
                <Button
                  v-if="card.viewAllPath"
                  size="small"
                  type="link"
                  @click="openLink(card.viewAllPath)"
                >
                  查看全部
                </Button>
              </footer>
            </section>
          </div>
          <div v-else class="wb-empty wb-empty--block">
            当前无到期提醒：同意书、计划复评、定点协议与跨机构授权均在有效期内。
          </div>
        </div>
      </Spin>
    </div>
  </BasePage>
</template>

<style scoped>
.wb-page {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-5);
}

.wb-hero {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-4);
  align-items: flex-start;
  justify-content: space-between;
  padding: var(--base-space-5);
  background: linear-gradient(120deg, var(--base-primary-50), #f7f4ff);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-xl);
}

.wb-hero__main {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.wb-hero__hello {
  font-size: 13px;
  font-weight: 500;
  color: var(--base-primary-700);
}

.wb-hero__wave {
  display: inline-block;
  margin-left: 2px;
}

.wb-hero__title {
  font-size: 22px;
  font-weight: 700;
  color: var(--base-ink);
}

.wb-hero__desc {
  max-width: 680px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--base-muted);
}

.wb-hero__roles {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  margin-top: 4px;
}

.wb-hero__muted {
  font-size: 12px;
  color: var(--base-muted);
}

.wb-hero__side {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-3);
  align-items: center;
}

.wb-hero__badge {
  display: inline-flex;
  gap: 6px;
  align-items: center;
  padding: 6px 12px;
  font-size: 12px;
  color: var(--base-primary-700);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: 999px;
}

.wb-hero__badge-dot {
  width: 7px;
  height: 7px;
  background: #22c55e;
  border-radius: 50%;
  box-shadow: 0 0 0 3px rgb(34 197 94 / 15%);
}

.wb-kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: var(--base-space-4);
  margin-bottom: var(--base-space-4);
}

.wb-kpi {
  display: flex;
  gap: var(--base-space-3);
  align-items: center;
  padding: var(--base-space-4);
  text-align: left;
  cursor: pointer;
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
  transition:
    transform 0.2s ease,
    box-shadow 0.2s ease,
    border-color 0.2s ease;
}

.wb-kpi:hover {
  border-color: var(--base-primary-200);
  box-shadow: var(--base-shadow-md);
  transform: translateY(-2px);
}

.wb-kpi__icon {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 46px;
  height: 46px;
  font-size: 22px;
  border-radius: 14px;
}

.wb-kpi__icon--blue {
  background: #eef4ff;
}

.wb-kpi__icon--green {
  background: #ecfdf3;
}

.wb-kpi__icon--purple {
  background: #f4efff;
}

.wb-kpi__icon--orange {
  background: #fff6e8;
}

.wb-kpi__body {
  display: flex;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.wb-kpi__label {
  font-size: 12px;
  color: var(--base-muted);
}

.wb-kpi__value {
  font-size: 24px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--base-ink);
}

.wb-kpi__value small {
  margin-left: 3px;
  font-size: 12px;
  font-weight: 500;
  color: var(--base-muted);
}

.wb-kpi__sub {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 11px;
  color: var(--base-muted);
  white-space: nowrap;
}

.wb-overview {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 0;
  margin-bottom: var(--base-space-4);
  overflow: hidden;
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.wb-overview__item {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: var(--base-space-3) var(--base-space-4);
  border-right: 1px solid var(--base-line);
}

.wb-overview__item:last-child {
  border-right: none;
}

.wb-overview__label {
  font-size: 12px;
  color: var(--base-muted);
}

.wb-overview__value {
  font-size: 22px;
  font-weight: 700;
  color: var(--base-primary-600);
}

.wb-overview__item--warn .wb-overview__value {
  color: var(--base-warning);
}

.wb-overview__item--danger {
  background: var(--base-error-bg);
}

.wb-overview__item--danger .wb-overview__value {
  color: var(--base-error);
}

.wb-overview__hint {
  font-size: 11px;
  color: var(--base-muted);
}

.wb-overdue-alert {
  margin-bottom: var(--base-space-4);
}

.wb-section {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
  margin-top: var(--base-space-4);
}

.wb-section__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
  justify-content: space-between;
}

.wb-section__title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.wb-section__hint {
  display: block;
  margin-top: 2px;
  font-size: 12px;
  color: var(--base-muted);
}

.wb-quick-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(220px, 1fr));
  gap: var(--base-space-3);
}

.wb-quick {
  display: flex;
  gap: var(--base-space-3);
  align-items: center;
  padding: var(--base-space-3) var(--base-space-4);
  text-align: left;
  cursor: pointer;
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  transition:
    border-color 0.2s ease,
    box-shadow 0.2s ease,
    transform 0.2s ease;
}

.wb-quick:hover {
  border-color: var(--base-primary-200);
  box-shadow: var(--base-shadow-sm);
  transform: translateY(-1px);
}

.wb-quick__icon {
  display: inline-flex;
  flex-shrink: 0;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  font-size: 19px;
  background: var(--base-primary-50);
  border-radius: 11px;
}

.wb-quick__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 1px;
  min-width: 0;
}

.wb-quick__title {
  font-size: 13px;
  font-weight: 600;
  color: var(--base-ink);
}

.wb-quick__desc {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 11px;
  color: var(--base-muted);
  white-space: nowrap;
}

.wb-quick__arrow {
  font-size: 14px;
  color: var(--base-muted);
}

.wb-grid,
.wb-remind-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--base-space-4);
}

.wb-card,
.wb-remind {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-3);
  padding: var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
  box-shadow: var(--base-shadow-sm);
}

.wb-card--zero {
  background: var(--base-neutral-50);
  box-shadow: none;
}

.wb-remind {
  border-left: 3px solid var(--base-primary-500);
}

.wb-remind--orange {
  background: var(--base-warning-bg);
  border-left-color: var(--base-warning);
}

.wb-remind--red {
  background: var(--base-error-bg);
  border-left-color: var(--base-error);
}

.wb-remind-summary {
  display: flex;
  gap: var(--base-space-2);
  align-items: center;
}

.wb-card__head {
  display: flex;
  gap: var(--base-space-2);
  align-items: flex-start;
  justify-content: space-between;
}

.wb-card__heading {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.wb-card__group {
  font-size: 11px;
  font-weight: 500;
  color: var(--base-muted);
}

.wb-card__title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: var(--base-ink);
}

.wb-card__count {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 28px;
  height: 24px;
  padding: 0 8px;
  font-size: 13px;
  font-weight: 600;
  color: var(--base-primary-700);
  background: var(--base-primary-50);
  border-radius: 999px;
}

.wb-card__count.is-zero {
  color: var(--base-muted);
  background: var(--base-neutral-100);
}

.wb-card__hint {
  margin: 0;
  font-size: 12px;
  color: var(--base-muted);
}

.wb-list {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: var(--base-space-2);
  padding: 0;
  margin: 0;
  list-style: none;
}

.wb-item {
  display: flex;
  gap: var(--base-space-2);
  align-items: flex-start;
  justify-content: space-between;
  width: 100%;
  padding: var(--base-space-2);
  text-align: left;
  cursor: pointer;
  background: transparent;
  border: 1px solid transparent;
  border-radius: var(--base-radius-md);
  transition:
    background-color 0.2s ease,
    border-color 0.2s ease;
}

.wb-item:hover {
  background: var(--base-neutral-50);
  border-color: var(--base-line);
}

.wb-item__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  gap: 2px;
  min-width: 0;
}

.wb-item__title {
  overflow: hidden;
  text-overflow: ellipsis;
  font-size: 13px;
  font-weight: 600;
  color: var(--base-ink);
  white-space: nowrap;
}

.wb-item__sub {
  font-size: 12px;
  line-height: 1.5;
  color: var(--base-muted);
  overflow-wrap: anywhere;
}

.wb-item__side {
  display: flex;
  flex-shrink: 0;
  flex-direction: column;
  gap: 4px;
  align-items: flex-end;
}

.wb-item__date {
  font-size: 11px;
  color: var(--base-muted);
}

.wb-empty {
  flex: 1;
  padding: var(--base-space-4) 0;
  font-size: 13px;
  color: var(--base-muted);
  text-align: center;
}

.wb-empty--block {
  padding: var(--base-space-5);
  background: var(--base-neutral-50);
  border: 1px dashed var(--base-line);
  border-radius: var(--base-radius-lg);
}

.wb-card__foot {
  display: flex;
  align-items: center;
  justify-content: space-between;
  min-height: 28px;
  padding-top: var(--base-space-2);
  border-top: 1px solid var(--base-line);
}

.wb-card__foot-text {
  font-size: 12px;
  color: var(--base-muted);
}

@media (max-width: 1100px) {
  .wb-kpi-grid,
  .wb-overview {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }

  .wb-overview__item:nth-child(2) {
    border-right: none;
  }
}

@media (max-width: 640px) {
  .wb-kpi-grid,
  .wb-overview {
    grid-template-columns: 1fr;
  }

  .wb-overview__item {
    border-right: none;
    border-bottom: 1px solid var(--base-line);
  }

  .wb-overview__item:last-child {
    border-bottom: none;
  }
}
</style>
