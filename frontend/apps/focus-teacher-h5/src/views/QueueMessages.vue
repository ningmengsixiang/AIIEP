<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { teacherApi } from '../api';
import { queueAll, queueRemove, type QueuedObservation } from '../offlineQueue';
const pending = ref<QueuedObservation[]>([]); const messages = ref<any[]>([]); const history = ref<any[]>([]); const msg = ref(''); const syncing = ref(false);
async function refresh() { pending.value = await queueAll(); try { messages.value = await teacherApi('/messages'); history.value = await teacherApi('/quick/list'); } catch {} }
async function sync() {
  syncing.value = true; let ok = 0;
  for (const item of pending.value) {
    try {
      const { childName, queuedAt, ...payload } = item;
      await teacherApi('/quick', 'POST', payload);
      await queueRemove(item.syncKey); ok++;
    } catch (e: any) { msg.value = '同步失败：' + e.message; }
  }
  if (ok) msg.value = `已同步 ${ok} 条离线快评（syncKey 幂等，不重复写入）`;
  await refresh(); syncing.value = false;
}
onMounted(refresh);
</script>
<template>
  <div>
    <div class="hero"><h1>离线队列与消息</h1><p>IndexedDB 离线暂存 · 联网一键同步 · 幂等不重</p></div>
    <div class="card">
      <div class="row"><div class="title">待同步离线快评（{{ pending.length }}）</div><van-button size="small" type="primary" round :loading="syncing" data-testid="queue-sync-btn" @click="sync">立即同步</van-button></div>
      <div v-if="msg" class="muted" style="color:var(--state-ok);margin:6px 0" data-testid="queue-sync-msg">{{ msg }}</div>
      <div v-if="!pending.length" class="muted" data-testid="queue-empty">离线队列为空</div>
      <div v-for="q in pending" :key="q.syncKey" data-testid="queue-item" style="padding:8px 0;border-top:1px solid var(--line-purple)">
        <b>{{ q.childName || ('儿童#' + q.childId) }}</b> · {{ q.scene }}
        <div class="muted">syncKey {{ q.syncKey }}</div>
      </div>
    </div>
    <div class="card">
      <div class="title">消息（{{ messages.length }}）</div>
      <div v-if="!messages.length" class="muted">暂无消息</div>
      <div v-for="m in messages" :key="m.id" style="padding:8px 0;border-top:1px solid var(--line-purple)" data-testid="teacher-message">
        <b>{{ m.title }}</b><div class="muted">{{ m.content }}</div>
      </div>
    </div>
    <div class="card">
      <div class="title">我提交的快评（{{ history.length }}）</div>
      <div v-for="h in history.slice(0, 20)" :key="h.id" style="padding:8px 0;border-top:1px solid var(--line-purple)">
        <div class="row"><b>{{ h.obsNo }}</b><span class="pill">{{ h.childName }}</span></div>
        <div class="muted">{{ h.scene }} · 专注 {{ h.scoreAttention }}/情绪 {{ h.scoreEmotion }}/同伴 {{ h.scorePeer }}/任务 {{ h.scoreTask }}/规则 {{ h.scoreRule }}</div>
      </div>
    </div>
  </div>
</template>
