<template>
  <div class="page page-with-tab">
    <div class="hero">
      <div class="hero-row">
        <div>
          <div class="hero-brand">
            <span class="hero-brand-dot" />
            云端同行 · 家长端
          </div>
          <div class="hero-title">{{ greeting }}，{{ displayName }}</div>
          <div class="hero-sub">{{ todayText }}</div>
        </div>
        <div class="child-switch" @click="openChildSheet">
          <van-icon name="exchange" />
          <span>切换儿童</span>
        </div>
      </div>

      <div v-if="activeChild" class="child-hero-card">
        <div>
          <div class="child-hero-name">
            {{ activeChild.nameMask }}
            <span class="tag" :class="activeChild.isPrimary ? 'tag-green' : 'tag-orange'" style="margin-left: 6px">
              {{ activeChild.isPrimaryLabel }}
            </span>
          </div>
          <div class="child-hero-meta">
            {{ activeChild.childNo }}
            <template v-if="activeChild.age !== undefined && activeChild.age !== null"> · {{ activeChild.age }} 岁</template>
            · {{ activeChild.institutionName || '—' }}
          </div>
        </div>
        <div class="avatar-circle">{{ activeChild.nameMask.slice(0, 1) }}</div>
      </div>
    </div>

    <div class="page-pad" style="margin-top: 14px">
      <div class="quick-grid">
        <div class="quick-item" @click="router.push('/task')">
          <div class="quick-icon green"><van-icon name="todo-list-o" /></div>
          <span>今日任务</span>
        </div>
        <div class="quick-item" @click="router.push('/messages')">
          <div class="quick-icon orange">
            <van-icon name="bell" />
            <van-badge v-if="unread > 0" :content="unread > 99 ? '99+' : unread" style="position: absolute; transform: translate(14px, -10px)" />
          </div>
          <span>消息 {{ unread > 0 ? `(${unread})` : '' }}</span>
        </div>
        <div class="quick-item" @click="router.push('/me/grants')">
          <div class="quick-icon blue"><van-icon name="shield-o" /></div>
          <span>授权中心</span>
        </div>
        <div class="quick-item" data-testid="home-screen-entry" @click="router.push('/screen/consent')">
          <div class="quick-icon purple"><van-icon name="video-o" /></div>
          <span>早期筛查</span>
        </div>
      </div>

      <div class="section-title">
        <span>今日待办</span>
        <small @click="router.push('/task')">查看全部 <van-icon name="arrow" /></small>
      </div>
      <div class="todo-card" data-testid="home-task-card">
        <div>
          <div class="todo-title">
            家庭训练任务
            <span v-if="pendingTasks.length > 0" class="tag tag-orange" style="margin-left: 6px">待打卡 {{ pendingTasks.length }}</span>
          </div>
          <div v-if="pendingTasks.length > 0" class="tiny">
            最近任务：{{ pendingTasks[0]?.title }}（截止 {{ pendingTasks[0]?.dueDate || '—' }}）
          </div>
          <div v-else class="tiny">今日暂无待打卡任务，治疗师下发后将在这里提醒您</div>
        </div>
        <van-button size="small" type="primary" plain @click="router.push('/task')">查看</van-button>
      </div>
      <div class="todo-card">
        <div>
          <div class="todo-title">远程督导预约</div>
          <div class="tiny">填写期望时段与问题，治疗师确认时间与方式后可查看</div>
        </div>
        <van-button size="small" type="primary" plain @click="router.push('/supervision')">去预约</van-button>
      </div>
      <div class="todo-card orange">
        <div>
          <div class="todo-title">居家观察记录</div>
          <div class="tiny">记录孩子在家中的表现，帮助治疗师更了解孩子</div>
        </div>
        <van-button size="small" plain type="warning" @click="router.push('/observation/new')">去记录</van-button>
      </div>

      <div class="section-title">
        <span>报告与计划</span>
        <small>脱敏只读</small>
      </div>
      <div class="card card-tight" style="display: flex; gap: 10px">
        <van-button plain type="primary" icon="chart-trending-o" style="flex: 1" @click="router.push('/report')">
          成长报告
        </van-button>
        <van-button plain type="primary" icon="guide-o" style="flex: 1" @click="router.push('/plan')">
          训练计划
        </van-button>
      </div>

      <div class="section-title">
        <span>居家指导推荐</span>
        <small @click="router.push('/library')">进入指导库 <van-icon name="arrow" /></small>
      </div>
      <div class="card" @click="router.push('/library')">
        <div style="display: flex; gap: 12px; align-items: center">
          <div class="quick-icon green" style="width: 48px; height: 48px; font-size: 24px">
            <van-icon name="bookmark-o" />
          </div>
          <div style="flex: 1">
            <div style="font-weight: 600">专注力家庭小游戏</div>
            <div class="tiny" style="margin-top: 3px">每天 10 分钟，在游戏中练习等待与专注</div>
          </div>
          <van-icon name="arrow" color="#898493" />
        </div>
      </div>

      <div class="card" style="background: #E8F9EF; border-style: dashed">
        <div class="tiny" style="line-height: 1.8; color: #5C708E">
          <b>温馨提示：</b>家长端仅展示本人已绑定儿童的信息，不提供医学诊断或用药建议。如孩子出现紧急情况，请及时就医。
        </div>
      </div>
    </div>

    <van-action-sheet
      v-model:show="showChildSheet"
      title="选择儿童"
      :actions="childActions"
      cancel-text="取消"
      close-on-click-action
      @select="onSelectChild"
    />
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showFailToast } from 'vant';

import { getMessagesApi, getParentTasksApi, type ParentHomeTask } from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();

const showChildSheet = ref(false);
const unread = ref(0);
const pendingTasks = ref<ParentHomeTask[]>([]);

const activeChild = computed(() => store.activeChild);
const displayName = computed(() => {
  const name = store.profile?.name || '';
  return name || store.profile?.relationLabel || '家长';
});

const greeting = computed(() => {
  const h = new Date().getHours();
  if (h < 6) return '夜深了';
  if (h < 11) return '早上好';
  if (h < 14) return '中午好';
  if (h < 18) return '下午好';
  return '晚上好';
});

const todayText = computed(() => {
  const d = new Date();
  const week = ['日', '一', '二', '三', '四', '五', '六'][d.getDay()];
  return `${d.getMonth() + 1} 月 ${d.getDate()} 日 · 星期${week}`;
});

const childActions = computed(() =>
  store.children.map((c) => ({
    name: `${c.nameMask}${c.childId === activeChild.value?.childId ? '（当前）' : ''}`,
    subname: `${c.childNo} · ${c.isPrimaryLabel} · ${c.institutionName || ''}`,
    childId: c.childId,
  })),
);

onMounted(async () => {
  try {
    await store.fetchChildren();
    const messages = await getMessagesApi(true);
    unread.value = messages.length;
  } catch {
    // 首页静默处理，不打断
  }
  await loadPendingTasks();
});

async function loadPendingTasks() {
  try {
    const res = await getParentTasksApi({
      tab: 'pending',
      childId: activeChild.value ? String(activeChild.value.childId) : undefined,
    });
    pendingTasks.value = res.list || [];
  } catch {
    pendingTasks.value = [];
  }
}

function openChildSheet() {
  if (store.children.length <= 1) {
    showFailToast('当前仅绑定 1 名儿童');
    return;
  }
  showChildSheet.value = true;
}

function onSelectChild(action: { childId?: number | string }) {
  if (action.childId) {
    store.setActiveChild(action.childId as unknown as number);
    showFailToast('已切换儿童');
    void loadPendingTasks();
  }
}
</script>