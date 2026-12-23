<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { teacherApi } from '../api';
const list = ref<any[]>([]); const form = ref({ childId: '', problem: '', suggestion: '', nextPlan: '', purposeTag: '融合教育巡回' }); const msg = ref('');
async function load() { try { list.value = await teacherApi('/itinerant/list'); } catch {} }
async function save() {
  if (!form.value.problem || !form.value.suggestion) { msg.value = '问题与建议必填'; return; }
  try { await teacherApi('/itinerant/save', 'POST', { ...form.value, childId: form.value.childId || 0 }); msg.value = '巡回指导记录已保存'; await load(); } catch (e: any) { msg.value = e.message; }
}
onMounted(load);
</script>
<template>
  <div>
    <div class="hero"><h1>巡回指导</h1><p>问题—建议—跟进 · 追加跟进不覆盖原记录 · 留痕</p></div>
    <div class="card">
      <div class="title">新增巡回记录</div>
      <van-field v-model="form.purposeTag" label="目的" data-testid="itinerant-purpose" />
      <van-field v-model="form.problem" label="问题" placeholder="课堂/家庭主要问题" data-testid="itinerant-problem" />
      <van-field v-model="form.suggestion" label="建议" placeholder="给教师/家长的具体建议" data-testid="itinerant-suggestion" />
      <van-field v-model="form.nextPlan" label="后续计划" placeholder="下次跟进重点" data-testid="itinerant-next" />
      <div v-if="msg" class="muted" style="margin:6px 0" data-testid="itinerant-msg">{{ msg }}</div>
      <van-button type="primary" block round data-testid="itinerant-save" @click="save">保存巡回记录</van-button>
    </div>
    <div class="card">
      <div class="title">我的巡回记录（{{ list.length }}）</div>
      <div v-if="!list.length" class="muted" data-testid="itinerant-empty">暂无巡回记录</div>
      <div v-for="r in list" :key="r.id" style="padding:8px 0;border-top:1px solid var(--line-purple)" data-testid="itinerant-item">
        <b>{{ r.recordNo }}</b> · {{ r.purposeTag }}
        <div class="muted">问题：{{ r.problem }}；建议：{{ r.suggestion }}；下一步：{{ r.nextPlan }}</div>
      </div>
    </div>
  </div>
</template>
