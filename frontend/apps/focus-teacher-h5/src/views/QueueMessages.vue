<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue';
import { showConfirmDialog, showToast } from 'vant';
import { teacherApi } from '../api';
import { queueAll, queueClear, queueRemove, type QueuedObservation } from '../offlineQueue';
import { syncOfflineQueue } from '../sync';
import {
  DIMS, noticeTypeLabel, observationStatusLabel, observationStatusTone,
  sceneLabel, shortDate,
} from '../utils';

const READ_KEY = 'teacher_read_notice_ids';
const loading = ref(true);
const err = ref('');
const pending = ref<QueuedObservation[]>([]);
const messages = ref<any[]>([]);
const history = ref<any[]>([]);
const syncing = ref(false);
const syncMsg = ref('');
const syncTone = ref<'ok' | 'err' | ''>('');
const messageTab = ref<'all' | 'unread'>('all');
const historyTab = ref<'all' | 'submitted' | 'reviewed'>('all');
const expandedMsgId = ref('');
const readIds = ref<string[]>(readStorage());
const online = ref(typeof navigator === 'undefined' ? true : navigator.onLine);
function onOnline() { online.value = true; void load(); }
function onOffline() { online.value = false; }

function readStorage(): string[] {
  try { const v = JSON.parse(localStorage.getItem(READ_KEY) || '[]'); return Array.isArray(v) ? v.map(String) : []; } catch { return []; }
}
function saveReadStorage() {
  localStorage.setItem(READ_KEY, JSON.stringify(readIds.value));
  window.dispatchEvent(new Event('teacher-messages-read'));
}
const pendingCount = computed(() => pending.value.length);
const unreadCount = computed(() => messages.value.filter((m) => !readIds.value.includes(String(m.id))).length);
const sortedMessages = computed(() => [...messages.value].sort((a, b) => String(b.createTime || '').localeCompare(String(a.createTime || ''))));
const filteredMessages = computed(() => messageTab.value === 'unread'
  ? sortedMessages.value.filter((m) => !readIds.value.includes(String(m.id)))
  : sortedMessages.value);
const sortedHistory = computed(() => [...history.value].sort((a, b) => String(b.observedAt || '').localeCompare(String(a.observedAt || ''))));
const historyTabs = computed(() => [
  { key: 'all' as const, label: '全部', count: history.value.length },
  { key: 'submitted' as const, label: '已提交', count: history.value.filter((o) => String(o.status) !== '3').length },
  { key: 'reviewed' as const, label: '已复核', count: history.value.filter((o) => String(o.status) === '3').length },
]);
const filteredHistory = computed(() => {
  if (historyTab.value === 'reviewed') return sortedHistory.value.filter((o) => String(o.status) === '3');
  if (historyTab.value === 'submitted') return sortedHistory.value.filter((o) => String(o.status) !== '3');
  return sortedHistory.value;
});

async function load() {
  loading.value = true;
  err.value = '';
  try {
    pending.value = await queueAll();
    const [msgs, hist] = await Promise.all([
      teacherApi('/messages').catch((e) => {
        err.value = (typeof navigator !== 'undefined' && !navigator.onLine)
          ? '当前离线，消息与快评记录将在联网后刷新；离线队列仍可正常查看。'
          : (e.message || '消息加载失败');
        return [];
      }),
      teacherApi('/quick/list').catch(() => []),
    ]);
    messages.value = msgs || [];
    if (hist && hist.length) history.value = hist;
  } catch (e: any) {
    err.value = e.message || '加载失败';
  } finally {
    loading.value = false;
  }
}

async function doSync() {
  if (syncing.value) return;
  online.value = typeof navigator === 'undefined' ? true : navigator.onLine;
  if (!pending.value.length) { syncTone.value = 'ok'; syncMsg.value = '离线队列为空，无需同步'; return; }
  if (!online.value) { syncTone.value = 'err'; syncMsg.value = '当前网络不可用，请联网后再同步'; return; }
  syncing.value = true;
  syncMsg.value = '';
  try {
    const r = await syncOfflineQueue();
    syncTone.value = r.failed ? 'err' : 'ok';
    syncMsg.value = r.message || (r.failed ? '同步未完成' : '离线快评已同步');
    if (r.ok) {
      showToast(`已同步 ${r.ok} 条离线快评`);
      history.value = await teacherApi('/quick/list').catch(() => history.value);
    }
    pending.value = await queueAll();
  } catch (e: any) {
    syncTone.value = 'err';
    syncMsg.value = e.message || '同步失败';
  } finally {
    syncing.value = false;
  }
}

async function removeItem(item: QueuedObservation) {
  try {
    await showConfirmDialog({ title: '删除离线快评', message: '删除后该条快评不会上传，确定删除吗？', confirmButtonText: '删除', cancelButtonText: '保留' });
  } catch { return; }
  await queueRemove(item.syncKey);
  pending.value = await queueAll();
  syncTone.value = 'ok';
  syncMsg.value = '已删除本地离线快评';
}

async function clearAll() {
  if (!pending.value.length) return;
  try {
    await showConfirmDialog({ title: '清空离线队列', message: `将删除本机 ${pending.value.length} 条未同步快评，且不会上传，确定清空吗？`, confirmButtonText: '清空', cancelButtonText: '取消' });
  } catch { return; }
  await queueClear();
  pending.value = [];
  syncTone.value = 'ok';
  syncMsg.value = '离线队列已清空';
}

function toggleMessage(m: any) {
  const id = String(m.id);
  expandedMsgId.value = expandedMsgId.value === id ? '' : id;
  if (!readIds.value.includes(id)) {
    readIds.value = [...readIds.value, id];
    saveReadStorage();
  }
}
function markAllRead() {
  const ids = new Set(readIds.value);
  for (const m of messages.value) ids.add(String(m.id));
  readIds.value = [...ids];
  saveReadStorage();
  showToast('全部消息已标记为已读');
}

onMounted(() => {
  window.addEventListener('online', onOnline);
  window.addEventListener('offline', onOffline);
  void load();
});
onBeforeUnmount(() => {
  window.removeEventListener('online', onOnline);
  window.removeEventListener('offline', onOffline);
});
</script>

<template>
  <div class="page" data-testid="queue-page">
    <header class="hero">
      <div class="hero-kicker">协同与留痕</div>
      <h1>消息与离线</h1>
      <p>离线队列 · 学校通知 · 课堂快评记录</p>
      <div class="hero-stats">
        <div class="hero-stat"><b>{{ pendingCount }}</b><span>待同步</span></div>
        <div class="hero-stat"><b>{{ unreadCount }}</b><span>未读消息</span></div>
        <div class="hero-stat"><b>{{ history.length }}</b><span>快评记录</span></div>
      </div>
    </header>

    <div class="page-body">
      <div v-if="err" class="notice-card notice-card--err">{{ err }}</div>

      <section class="section-card">
        <div class="section-head">
          <div>
            <div class="title">离线快评队列（{{ pendingCount }}）</div>
            <div class="muted small">保存在本机 IndexedDB · syncKey 幂等 · 联网后手动同步</div>
          </div>
          <div class="row">
            <button v-if="pendingCount" type="button" class="text-btn text-btn--muted" @click="clearAll">清空</button>
            <van-button size="small" type="primary" round :loading="syncing" data-testid="queue-sync-btn" @click="doSync">立即同步</van-button>
          </div>
        </div>
        <div class="offline-hint" :class="{ 'offline-hint--off': !online }">
          {{ online ? '当前网络在线，可点击「立即同步」上传离线快评。' : '当前离线，新提交的快评会先进入本机离线队列。' }}
        </div>
        <div v-if="syncMsg" class="form-msg" :class="syncTone === 'err' ? 'form-msg--err' : 'form-msg--ok'" data-testid="queue-sync-msg">{{ syncMsg }}</div>
        <div v-if="!loading && !pendingCount" class="empty-inline" data-testid="queue-empty">离线队列为空</div>
        <div v-for="item in pending" :key="item.syncKey" class="queue-item" data-testid="queue-item">
          <div class="row">
            <b>{{ item.childName || ('学生#' + item.childId) }} · {{ sceneLabel(item.scene) }}</b>
            <span class="tag tag--warn">待同步</span>
          </div>
          <div class="muted small">{{ shortDate(item.observedAt) }} · {{ item.note || '无备注' }}</div>
          <div class="mini-score-row">
            <span v-for="d in DIMS" :key="d.key" class="mini-score">{{ d.short }} <b>{{ item[d.key] }}</b></span>
          </div>
          <div class="queue-item__foot">
            <span class="muted small">syncKey {{ item.syncKey }}</span>
            <button type="button" class="text-btn text-btn--danger" data-testid="queue-remove-btn" @click="removeItem(item)">删除</button>
          </div>
        </div>
      </section>

      <section class="section-card">
        <div class="section-head">
          <div>
            <div class="title">学校消息（{{ messages.length }}）</div>
            <div class="muted small">未读 {{ unreadCount }} 条 · 点击消息展开并标记已读</div>
          </div>
          <button v-if="unreadCount" type="button" class="text-btn" data-testid="messages-read-all" @click="markAllRead">全部已读</button>
        </div>
        <div class="mini-tabs">
          <button type="button" class="mini-tab" :class="{ active: messageTab === 'all' }" @click="messageTab = 'all'">全部 {{ messages.length }}</button>
          <button type="button" class="mini-tab" :class="{ active: messageTab === 'unread' }" @click="messageTab = 'unread'">未读 {{ unreadCount }}</button>
        </div>
        <div v-if="!filteredMessages.length" class="empty-inline">暂无{{ messageTab === 'unread' ? '未读' : '' }}消息</div>
        <button
          v-for="m in filteredMessages"
          :key="m.id"
          type="button"
          class="msg-card"
          :class="{ 'msg-card--unread': !readIds.includes(String(m.id)), 'msg-card--open': expandedMsgId === String(m.id) }"
          data-testid="teacher-message"
          @click="toggleMessage(m)"
        >
          <div class="row row--start">
            <span v-if="!readIds.includes(String(m.id))" class="unread-dot" />
            <span class="tag tag--muted">{{ noticeTypeLabel(m.type) }}</span>
            <b class="grow">{{ m.title }}</b>
            <span class="muted small">{{ shortDate(m.createTime) }}</span>
          </div>
          <div class="msg-content" :class="{ expanded: expandedMsgId === String(m.id) }">{{ m.content }}</div>
          <div class="msg-toggle">{{ expandedMsgId === String(m.id) ? '收起' : '展开全文' }}</div>
        </button>
      </section>

      <section class="section-card" data-testid="quick-history-section">
        <div class="section-head">
          <div>
            <div class="title">我提交的课堂快评（{{ history.length }}）</div>
            <div class="muted small">提交后不可修改 · 已复核记录展示复核意见</div>
          </div>
        </div>
        <div class="mini-tabs">
          <button
            v-for="tab in historyTabs"
            :key="tab.key"
            type="button"
            class="mini-tab"
            :class="{ active: historyTab === tab.key }"
            :data-testid="'history-tab-' + tab.key"
            @click="historyTab = tab.key"
          >{{ tab.label }} {{ tab.count }}</button>
        </div>
        <div v-if="!filteredHistory.length" class="empty-inline">暂无课堂快评记录</div>
        <div v-for="o in filteredHistory" :key="o.id" class="history-card" data-testid="quick-history-item">
          <div class="row">
            <div class="row row--start">
              <b>{{ o.childName || '学生' }}</b>
              <span class="tag" :class="'tag--' + observationStatusTone(o.status)">{{ observationStatusLabel(o.status) }}</span>
              <span v-if="String(o.mode) === '2'" class="tag tag--warn">离线补传</span>
            </div>
            <span class="muted small">{{ shortDate(o.observedAt) }}</span>
          </div>
          <div class="muted small">{{ o.obsNo }} · {{ sceneLabel(o.scene) }}{{ o.tags ? ` · ${o.tags}` : '' }}</div>
          <div class="mini-score-row">
            <span v-for="d in DIMS" :key="d.key" class="mini-score">{{ d.short }} <b>{{ o[d.key] }}</b></span>
          </div>
          <div v-if="o.note" class="obs-note">备注：{{ o.note }}</div>
          <div v-if="o.reviewComment" class="review-note"><b>复核意见</b>{{ o.reviewComment }}</div>
        </div>
      </section>
    </div>
  </div>
</template>