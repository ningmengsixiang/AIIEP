<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusInclusiveItinerant' });
const list = ref<any[]>([]); const kw = ref(''); const appendRow = ref<any>(null);
const form = ref({ childId: '', purposeTag: '融合教育巡回', problem: '', suggestion: '', nextPlan: '' });
const follow = ref({ problem: '', suggestion: '', nextPlan: '', status: '1' });
async function load() { try { list.value = await getData('/focus/inclusive/itinerant/list', { keyword: kw.value }); } catch (e: any) { message.error(e.message); } }
async function save() { if (!form.value.problem || !form.value.suggestion) { message.warning('问题与建议必填'); return; } await postData('/focus/inclusive/itinerant/save', form.value); message.success('巡回指导记录已保存'); form.value.problem = ''; form.value.suggestion = ''; await load(); }
async function append() { await postData('/focus/inclusive/itinerant/save', { id: appendRow.value.id, ...follow.value }); message.success('已追加跟进（原记录保留）'); appendRow.value = null; await load(); }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">巡回指导记录</div><div class="fv-sub">问题/建议/跟进计划 · 追加跟进不覆盖原记录并留痕</div></div><div class="fv-row"><input v-model="kw" class="fv-input" placeholder="编号/儿童" data-testid="itinerant-keyword" /><button class="fv-btn" @click="load">查询</button></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.childId" class="fv-input" placeholder="儿童 ID" data-testid="iti-child" /><input v-model="form.purposeTag" class="fv-input" placeholder="目的" data-testid="iti-purpose" /><input v-model="form.problem" class="fv-input" placeholder="问题" data-testid="iti-problem" /><input v-model="form.suggestion" class="fv-input" placeholder="建议" data-testid="iti-suggestion" /><input v-model="form.nextPlan" class="fv-input" placeholder="下一步" data-testid="iti-next" /><button class="fv-btn primary" data-testid="iti-save" @click="save">新增记录</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="iti-table"><thead><tr><th>编号</th><th>儿童</th><th>目的</th><th>问题</th><th>建议</th><th>下一步</th><th>状态</th><th>操作</th></tr></thead><tbody>
      <tr v-for="r in list" :key="r.id" data-testid="iti-row"><td>{{ r.recordNo }}</td><td>{{ r.childName || '-' }}</td><td>{{ r.purposeTag }}</td><td>{{ r.problem }}</td><td>{{ r.suggestion }}</td><td>{{ r.nextPlan }}</td><td><span class="fv-tag">{{ r.status === '0' ? '待跟进' : '已跟进' }}</span></td><td><button class="fv-btn" data-testid="iti-append-btn" @click="appendRow = r">追加跟进</button></td></tr>
      <tr v-if="!list.length"><td colspan="8" class="fv-empty">暂无巡回记录</td></tr></tbody></table></div>
    <div v-if="appendRow" class="fv-modal-mask" data-testid="iti-append-modal"><div class="fv-modal"><h3>追加跟进 · {{ appendRow.recordNo }}</h3><p class="fv-sub">原问题与建议保持不变，仅追加跟进记录（append_json）。</p>
      <div class="fv-row" style="margin:8px 0"><input v-model="follow.problem" class="fv-input" placeholder="本次新发现问题" data-testid="iti-append-problem" /><input v-model="follow.suggestion" class="fv-input" placeholder="本次建议" data-testid="iti-append-suggestion" /></div>
      <div class="fv-row"><input v-model="follow.nextPlan" class="fv-input" placeholder="下一步计划" data-testid="iti-append-next" /><button class="fv-btn primary" data-testid="iti-append-save" @click="append">保存追加</button><button class="fv-btn" @click="appendRow = null">取消</button></div></div></div>
  </div>
</template>
