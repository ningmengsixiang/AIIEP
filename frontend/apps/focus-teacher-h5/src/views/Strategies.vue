<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { getToken, teacherApi } from '../api';
const strategies = ref<any[]>([]); const templates = ref<any[]>([]); const kits = ref<any[]>([]); const msg = ref(''); const loading = ref(true);
async function load() { loading.value = true; try { [strategies.value, templates.value, kits.value] = await Promise.all([teacherApi('/strategies'), teacherApi('/templates'), teacherApi('/kits')]); } finally { loading.value = false; } }
async function useCard(id: number) { const r = await teacherApi(`/strategies/${id}/use`, 'POST'); msg.value = '已使用策略卡：' + r.cardNo + '，累计使用 ' + (r.usedCount || 1) + ' 次'; }
async function downloadKit(k: any) {
  try {
    const res = await fetch(`/api/teacher/kits/${k.id}/download`, { headers: { 'X-Teacher-Token': getToken() } });
    if (!res.ok) throw new Error('下载失败(' + res.status + ')');
    const blob = await res.blob();
    const url = URL.createObjectURL(blob); const a = document.createElement('a'); a.href = url; a.download = `toolkit-${k.kitNo || k.id}.pdf`; a.click(); URL.revokeObjectURL(url);
    msg.value = '已下载工具包 PDF：' + k.title + '（已记录下载）';
  } catch (e: any) { msg.value = e.message || '下载失败'; }
}
onMounted(load);
</script>
<template>
  <div>
    <div class="hero"><h1>策略与工具包</h1><p>仅展示已确认策略卡；未确认策略卡教师不可见</p></div>
    <van-loading v-if="loading" style="margin:24px auto;text-align:center" />
    <div v-if="msg" class="card" style="color:var(--state-ok)" data-testid="strategy-use-msg">{{ msg }}</div>
    <div class="card">
      <div class="title">已确认策略卡（{{ strategies.length }}）</div>
      <div v-if="!strategies.length" class="muted" data-testid="strategies-empty">暂无已确认策略卡</div>
      <div v-for="c in strategies" :key="c.id" style="border-top:1px solid var(--line-purple);padding:10px 0" data-testid="strategy-card">
        <div class="row"><b>{{ c.childName }} · {{ c.cardNo }}</b><span class="pill">v{{ c.versionNo }}</span></div>
        <div class="muted" style="margin:4px 0">视觉支持：{{ c.visualSupport }}</div>
        <div class="muted">任务分解：{{ c.taskBreakdown }}</div>
        <van-button size="mini" type="primary" round style="margin-top:6px" @click="useCard(c.id)" :data-testid="'strategy-use-' + c.id">使用本策略</van-button>
      </div>
    </div>
    <div class="card">
      <div class="title">支持策略模板（{{ templates.length }}）</div>
      <div v-for="t in templates" :key="t.id" class="muted" style="margin:6px 0">• {{ t.title }}（{{ t.category }}）</div>
    </div>
    <div class="card">
      <div class="title">课堂支持工具包（{{ kits.length }}）</div>
      <div v-for="k in kits" :key="k.id" style="border-top:1px solid var(--line-purple);padding:8px 0">
        <div class="muted">• {{ k.title }}（{{ k.category }}）</div>
        <van-button size="mini" type="primary" plain round style="margin-top:4px" :data-testid="'kit-download-' + k.id" @click="downloadKit(k)">下载工具包 PDF</van-button>
      </div>
    </div>
  </div>
</template>
