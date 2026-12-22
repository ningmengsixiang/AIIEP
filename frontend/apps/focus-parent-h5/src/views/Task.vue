<template>
  <div class="page">
    <van-nav-bar title="家庭训练任务" left-arrow fixed placeholder @click-left="goBack" />

    <div class="page-pad task-page">
      <div class="task-hero">
        <div class="task-hero-top">
          <div>
            <div class="task-hero-title">{{ activeChild?.nameMask || '我的孩子' }} 的任务</div>
            <div class="task-hero-sub">由治疗师 / 医师基于 IEP 短期目标下发 · 不扣分不排名</div>
          </div>
          <div class="task-hero-icon"><van-icon name="todo-list-o" /></div>
        </div>
        <div class="task-stat-row">
          <div class="task-stat">
            <b>{{ counts.pending }}</b>
            <span>待打卡</span>
          </div>
          <div class="task-stat">
            <b>{{ counts.done }}</b>
            <span>已打卡</span>
          </div>
          <div class="task-stat">
            <b>{{ counts.today }}</b>
            <span>今日任务</span>
          </div>
          <div class="task-stat">
            <b>{{ counts.all }}</b>
            <span>全部</span>
          </div>
        </div>
      </div>

      <van-tabs v-model:active="activeTab" color="#1f8a70" title-active-color="#1f8a70" @change="onTabChange">
        <van-tab :title="`今日 ${counts.today}`" name="today" />
        <van-tab :title="`待打卡 ${counts.pending}`" name="pending" />
        <van-tab :title="`已完成 ${counts.done}`" name="done" />
        <van-tab :title="`全部 ${counts.all}`" name="all" />
      </van-tabs>

      <div v-if="loading && list.length === 0" class="empty-box">
        <van-loading size="22" color="#1f8a70">加载中…</van-loading>
      </div>

      <div v-else-if="list.length === 0" class="empty-box task-empty">
        <van-icon name="todo-list-o" style="font-size: 44px; color: #b9c8c2" />
        <div style="margin-top: 8px">{{ emptyText }}</div>
        <div class="tiny" style="margin-top: 6px">治疗师下发家庭任务后会在这里显示</div>
      </div>

      <div v-else class="task-list">
        <div
          v-for="t in list"
          :key="t.id"
          class="task-card"
          :data-task-id="t.id"
          :data-task-status="t.status"
          @click="goDetail(t)"
        >
          <div class="task-card-head">
            <span class="task-no">{{ t.taskNo }}</span>
            <div class="task-tags">
              <span v-if="t.lateFlag" class="tag tag-orange">补卡</span>
              <span class="tag" :class="statusTagClass(t.status)">{{ t.statusLabel }}</span>
            </div>
          </div>
          <div class="task-card-title">{{ t.title }}</div>
          <div v-if="t.goalDesc" class="task-goal"><van-icon name="aim" /> {{ t.goalDesc }}</div>
          <div class="task-meta-grid">
            <span><van-icon name="calendar-o" /> 截止 {{ t.dueDate || '—' }}</span>
            <span v-if="t.frequency"><van-icon name="repeat" /> {{ t.frequency }}</span>
            <span v-if="t.suggestDurationMin"><van-icon name="clock-o" /> 建议 {{ t.suggestDurationMin }} 分钟</span>
            <span><van-icon name="user-o" /> {{ t.childNameMask || activeChild?.nameMask || '—' }}</span>
          </div>
          <div v-if="t.hasCheckin" class="task-done-line">
            <van-icon name="passed" color="#1f8a70" />
            已打卡：{{ t.completionLabel || '完成' }} · {{ shortTime(t.checkinAt) }}
          </div>
          <div v-else-if="t.lateWindow" class="task-late-line">
            <van-icon name="warning-o" />
            已超期，截止后 48 小时内可补卡（最晚 {{ shortTime(t.lateDeadline) }}）
          </div>
          <div class="task-card-foot">
            <span v-if="t.status === '3'" class="tiny">任务已过期，48 小时内仍可补卡</span>
            <span v-else-if="t.status === '4'" class="tiny">任务已关闭，不再打卡</span>
            <span v-else-if="t.status === '1'" class="tiny">等待治疗师点评</span>
            <span v-else-if="t.status === '2'" class="tiny">治疗师已点评，可查看或追加留言</span>
            <span v-else class="tiny">{{ t.checkinRequire || '点击查看任务详情' }}</span>
            <van-button
              v-if="t.canCheckin"
              size="small"
              round
              type="primary"
              color="#1f8a70"
              @click.stop="goDetail(t)"
            >
              去打卡
            </van-button>
            <van-icon v-else name="arrow" color="#96a39e" />
          </div>
        </div>
      </div>

      <div class="task-tip-card">
        <div class="tiny" style="line-height: 1.8; color: #3b6b5d">
          <b>温馨提示：</b>家庭任务用于居家巩固练习，未完成不扣分、不展示排名。如孩子当天状态不佳，可先完成部分并如实填写，治疗师会给出调整建议。
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showFailToast } from 'vant';

import { getParentTasksApi, type ParentHomeTask, type ParentTaskCounts } from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();

const activeChild = computed(() => store.activeChild);
const activeTab = ref<'today' | 'pending' | 'done' | 'all'>('today');
const loading = ref(false);
const list = ref<ParentHomeTask[]>([]);
const counts = ref<ParentTaskCounts>({ today: 0, pending: 0, done: 0, all: 0 });

const emptyText = computed(() => {
  if (activeTab.value === 'today') return '今日暂无家庭任务';
  if (activeTab.value === 'pending') return '暂无待打卡任务';
  if (activeTab.value === 'done') return '暂无已完成任务';
  return '暂无家庭任务';
});

onMounted(() => load());

async function load() {
  loading.value = true;
  try {
    if (store.children.length === 0) {
      await store.fetchChildren();
    }
    const res = await getParentTasksApi({
      tab: activeTab.value,
      childId: activeChild.value ? String(activeChild.value.childId) : undefined,
    });
    list.value = res.list || [];
    counts.value = res.counts || { today: 0, pending: 0, done: 0, all: 0 };
  } catch (e: any) {
    showFailToast(e.message || '加载任务失败');
  } finally {
    loading.value = false;
  }
}

function onTabChange() {
  void load();
}

function goBack() {
  router.push('/home');
}

function goDetail(t: ParentHomeTask) {
  router.push(`/task/${t.id}`);
}

function statusTagClass(status: string) {
  if (status === '0') return 'tag-orange';
  if (status === '1') return 'tag-blue';
  if (status === '2') return 'tag-green';
  if (status === '3') return 'tag-red';
  return 'tag-gray';
}

function shortTime(v?: string) {
  if (!v) return '—';
  return v.length > 16 ? v.slice(5, 16) : v;
}
</script>
