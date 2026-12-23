<template>
  <div class="page">
    <van-nav-bar title="消息中心" left-arrow fixed placeholder @click-left="router.back()">
      <template #right>
        <span v-if="hasUnread" style="font-size: 13px; color: #1f8a70" @click="readAll">全部已读</span>
      </template>
    </van-nav-bar>

    <div class="page-pad" style="padding-top: 10px">
      <van-tabs v-model:active="tab" color="#1f8a70" title-active-color="#1f8a70" @change="load">
        <van-tab title="全部消息" name="all" />
        <van-tab :title="`未读${unreadTotal > 0 ? ` (${unreadTotal})` : ''}`" name="unread" />
      </van-tabs>

      <div v-if="meta" class="msg-pref card card-tight" data-testid="msg-pref">
        <div class="msg-pref-head">
          <span class="msg-pref-title">通知偏好</span>
          <span class="tag" :class="meta.enabled && meta.inappEnabled ? 'tag-green' : 'tag-gray'">
            {{ meta.enabled && meta.inappEnabled ? '站内提醒已开启' : '站内提醒已关闭' }}
          </span>
        </div>
        <div class="tiny">
          频率：{{ frequencyLabel(meta.frequency) }} · 静默时段：{{ meta.quietStart }}–{{ meta.quietEnd }}
          <template v-if="meta.templateEnabled"> · 模板提醒已开启</template>
        </div>
        <div v-if="meta.quietNow" class="msg-quiet" data-testid="msg-quiet-tip">
          当前处于静默时段，站内消息正常展示，不触发模板提醒。
        </div>
        <div v-if="!meta.enabled || !meta.inappEnabled" class="msg-off" data-testid="msg-off-tip">
          站内提醒已关闭，任务 / 点评 / 报告提醒不会派生。
          <span class="link" @click="router.push('/me')">去「我的」开启</span>
        </div>
      </div>

      <div v-if="loading && list.length === 0" class="empty-box">
        <van-loading size="22" color="#1f8a70">加载中…</van-loading>
      </div>

      <div v-else-if="list.length === 0" class="empty-box">
        <van-icon name="bell-o" style="font-size: 44px; color: #b9c8c2" />
        <div style="margin-top: 8px">{{ tab === 'unread' ? '暂无未读消息' : '暂无消息' }}</div>
        <div class="tiny" style="margin-top: 6px">绑定、授权与访问动态会第一时间通知您</div>
      </div>

      <div v-else>
        <div
          v-for="m in list"
          :key="m.id"
          class="msg-card"
          :class="{ unread: !m.read }"
          :data-msg-id="m.id"
          @click="onRead(m)"
        >
          <div class="msg-head">
            <span class="tag" :class="typeClass(m.type)">{{ m.typeLabel }}</span>
            <span class="msg-title">{{ m.title }}</span>
            <span v-if="!m.read" class="unread-dot" />
          </div>
          <div class="msg-content">{{ m.content }}</div>
          <div class="msg-foot">
            <span class="msg-foot-left">
              <span>{{ formatTime(m.time) }}</span>
              <span v-if="m.quietSuppressed" class="tag tag-gray" data-testid="msg-quiet-tag">静默中</span>
            </span>
            <span v-if="m.link" class="link" @click.stop="goLink(m.link)">查看详情 <van-icon name="arrow" /></span>
            <span v-else-if="m.read" class="tiny">已读</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import {
  getMessagesApi,
  getMessagesMetaApi,
  readMessageApi,
  type ParentMessage,
  type ParentNotifyMeta,
} from '#/api/parent';

const router = useRouter();
const tab = ref<'all' | 'unread'>('all');
const list = ref<ParentMessage[]>([]);
const loading = ref(false);
const meta = ref<ParentNotifyMeta | null>(null);

const unreadTotal = computed(() => list.value.filter((m) => !m.read).length);
const hasUnread = computed(() => unreadTotal.value > 0);

onMounted(() => {
  void loadMeta();
  void load();
});

async function loadMeta() {
  try {
    meta.value = await getMessagesMetaApi();
  } catch {
    meta.value = null;
  }
}

async function load() {
  loading.value = true;
  try {
    list.value = await getMessagesApi(tab.value === 'unread');
  } catch (e: any) {
    showFailToast(e.message || '加载消息失败');
  } finally {
    loading.value = false;
  }
}

function typeClass(type: string) {
  if (type === 'grant' || type === 'report' || type === 'supervision') return 'tag-blue';
  if (type === 'access' || type === 'consent' || type === 'comment') return 'tag-orange';
  if (type === 'system') return 'tag-gray';
  return 'tag-green';
}

function frequencyLabel(freq?: string) {
  if (freq === 'immediate') return '实时';
  if (freq === 'weekly') return '每周汇总';
  return '每日汇总';
}

function formatTime(value?: string) {
  if (!value) return '';
  return value.replace('T', ' ').slice(0, 16);
}

async function onRead(m: ParentMessage) {
  if (m.read) return;
  try {
    await readMessageApi(m.id);
    m.read = true;
    if (tab.value === 'unread') {
      list.value = list.value.filter((x) => x.id !== m.id);
    }
  } catch (e: any) {
    showFailToast(e.message || '标记已读失败');
  }
}

async function readAll() {
  const unread = list.value.filter((m) => !m.read);
  if (unread.length === 0) return;
  try {
    for (const m of unread) {
      await readMessageApi(m.id);
      m.read = true;
    }
    if (tab.value === 'unread') {
      list.value = [];
    }
    showSuccessToast('已全部标记为已读');
  } catch (e: any) {
    showFailToast(e.message || '操作失败');
  }
}

function goLink(link: string) {
  void router.push(link);
}
</script>
<style scoped>
.msg-pref {
  margin-top: 10px;
  margin-bottom: 12px;
}

.msg-pref-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.msg-pref-title {
  font-size: 14px;
  font-weight: 700;
  color: #20342e;
}

.msg-quiet,
.msg-off {
  padding: 8px 10px;
  margin-top: 8px;
  font-size: 13px;
  line-height: 1.6;
  border-radius: 8px;
}

.msg-quiet {
  color: #4c6580;
  background: #edf4fb;
}

.msg-off {
  color: #8a5a14;
  background: #fff4e3;
}

.msg-foot-left {
  display: inline-flex;
  gap: 6px;
  align-items: center;
}
</style>
