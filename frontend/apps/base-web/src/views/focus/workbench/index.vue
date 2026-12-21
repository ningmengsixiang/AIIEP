<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type {
  FocusWorkbenchCard,
  FocusWorkbenchSummary,
} from '#/api/focus/dashboard';

import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';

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

const router = useRouter();
const loading = ref(false);
const errorMsg = ref('');
const summary = ref<FocusWorkbenchSummary>({ cards: [], roles: [] });

const todoCards = computed(() =>
  summary.value.cards.filter((card) => card.group !== REMINDER_GROUP),
);
const activeReminders = computed(() =>
  summary.value.cards.filter(
    (card) => card.group === REMINDER_GROUP && card.total > 0,
  ),
);
const todoTotal = computed(() =>
  todoCards.value.reduce((sum, card) => sum + (card.total ?? 0), 0),
);
const reminderTotal = computed(() =>
  activeReminders.value.reduce((sum, card) => sum + (card.total ?? 0), 0),
);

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
          <div class="wb-hero__title">康教工作台</div>
          <div class="wb-hero__desc">
            按当前登录角色聚合待办与到期提醒（F1.7），实时查询；卡片可直达对应页面。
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
              text="机构管理员视角"
              tone="purple"
            />
            <span v-if="summary.roles.length === 0" class="wb-hero__muted">
              未获取到角色标识
            </span>
          </div>
        </div>
        <div class="wb-hero__side">
          <div class="wb-stat">
            <span class="wb-stat__label">待办事项</span>
            <strong class="wb-stat__value">{{ todoTotal }}</strong>
          </div>
          <div class="wb-stat wb-stat--warn">
            <span class="wb-stat__label">到期提醒</span>
            <strong class="wb-stat__value">{{ reminderTotal }}</strong>
          </div>
          <Button :loading="loading" @click="loadSummary">刷新</Button>
        </div>
      </div>

      <Alert v-if="errorMsg" :message="errorMsg" show-icon type="error">
        <template #action>
          <Button size="small" @click="loadSummary">重试</Button>
        </template>
      </Alert>

      <Spin :spinning="loading">
        <div class="wb-section">
          <div class="wb-section__head">
            <h3 class="wb-section__title">待办事项</h3>
            <span class="wb-section__hint">
              待复核 / 待审议 / 待签字 / 待评量 / 待审核，按角色权限展示
            </span>
          </div>

          <div v-if="todoCards.length > 0" class="wb-grid">
            <section
              v-for="card in todoCards"
              :key="card.key"
              class="wb-card"
              :class="`wb-card--${card.key}`"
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
                        :tone="toneOf(item.tone)"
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
            <h3 class="wb-section__title">到期提醒</h3>
            <span class="wb-section__hint">
              同意书 30 天 / 计划 14 天（待复评）/ 定点协议 30 天 /
              跨机构授权即将到期
            </span>
          </div>

          <div v-if="activeReminders.length > 0" class="wb-remind-grid">
            <section
              v-for="card in activeReminders"
              :key="card.key"
              class="wb-remind"
              :class="`wb-remind--${toneOf(card.tone)}`"
            >
              <header class="wb-card__head">
                <div class="wb-card__heading">
                  <span class="wb-card__group">到期提醒</span>
                  <h4 class="wb-card__title">{{ card.title }}</h4>
                </div>
                <BaseStatusTag
                  v-if="card.statusText"
                  :text="card.statusText"
                  :tone="toneOf(card.tone)"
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
                        :tone="toneOf(item.tone)"
                      />
                      <span v-if="item.dueDate" class="wb-item__date">
                        {{ item.dueDate }}
                      </span>
                    </span>
                  </button>
                </li>
              </ul>

              <footer class="wb-card__foot">
                <span class="wb-card__foot-text">共 {{ card.total }} 条</span>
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
  align-items: center;
  justify-content: space-between;
  padding: var(--base-space-5);
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: var(--base-radius-xl);
}

.wb-hero__main {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-2);
}

.wb-hero__title {
  font-size: 20px;
  font-weight: 600;
  color: var(--base-ink);
}

.wb-hero__desc {
  font-size: 13px;
  color: var(--base-muted);
}

.wb-hero__roles {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: center;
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

.wb-stat {
  display: flex;
  gap: var(--base-space-2);
  align-items: baseline;
  padding: var(--base-space-2) var(--base-space-4);
  background: hsl(var(--card));
  border: 1px solid var(--base-line);
  border-radius: var(--base-radius-lg);
}

.wb-stat--warn {
  border-color: var(--base-warning);
}

.wb-stat__label {
  font-size: 12px;
  color: var(--base-muted);
}

.wb-stat__value {
  font-size: 20px;
  color: var(--base-primary-600);
}

.wb-stat--warn .wb-stat__value {
  color: var(--base-warning);
}

.wb-section {
  display: flex;
  flex-direction: column;
  gap: var(--base-space-4);
}

.wb-section--remind {
  margin-top: var(--base-space-2);
}

.wb-section__head {
  display: flex;
  flex-wrap: wrap;
  gap: var(--base-space-2);
  align-items: baseline;
  justify-content: space-between;
}

.wb-section__title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--base-ink);
}

.wb-section__hint {
  font-size: 12px;
  color: var(--base-muted);
}

.wb-grid,
.wb-remind-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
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
</style>
