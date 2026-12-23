<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusAssistList' });
const router = useRouter();
const list = ref<any[]>([]); const devices = ref<any[]>([]); const kw = ref(''); const status = ref(''); const examType = ref('');
const form = ref({ childId: '', assessmentId: '', examType: '1', deviceId: '', examDate: new Date().toISOString().slice(0, 10) });
const typeText: Record<string, string> = { '1': '眼动', '2': '脑电', '3': '行为' };
const statusText: Record<string, string> = { '0': '待采集', '1': '待解读', '2': '已确认', '3': '已作废', '4': '待补充' };
async function load() { try { list.value = await getData('/focus/assist/exam/list', { keyword: kw.value, status: status.value, examType: examType.value }); } catch (e: any) { message.error(e.message); } }
async function create() { if (!form.value.childId) { message.warning('请填写儿童 ID'); return; } try { const r = await postData('/focus/assist/exam/create', form.value); message.success('已登记辅助检查单 ' + r.examNo); await load(); } catch (e: any) { message.error(e.message); } }
onMounted(async () => { load(); try { devices.value = await getData('/focus/device/list'); } catch {} });
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">辅助检查列表</div><div class="fv-sub">眼动 / 脑电 / 行为 · 状态机：待采集 → 待解读 → 已确认 / 已作废 · 质控未处置不可提交</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.childId" class="fv-input" placeholder="儿童 ID" data-testid="assist-child" /><input v-model="form.assessmentId" class="fv-input" placeholder="评估 ID（可选）" data-testid="assist-assessment" /><select v-model="form.examType" class="fv-select" data-testid="assist-type"><option value="1">眼动</option><option value="2">脑电</option><option value="3">行为</option></select><select v-model="form.deviceId" class="fv-select" data-testid="assist-device"><option value="">选择设备</option><option v-for="d in devices" :key="d.id" :value="String(d.id)">{{ d.name }}（{{ d.deviceNo }}）</option></select><input v-model="form.examDate" type="date" class="fv-input" /><button class="fv-btn primary" data-testid="assist-create" @click="create">登记辅助检查</button></div></div>
    <div class="fv-card"><div class="fv-row" style="margin-bottom:10px"><input v-model="kw" class="fv-input" placeholder="编号/儿童" data-testid="assist-keyword" /><select v-model="examType" class="fv-select" data-testid="assist-filter-type"><option value="">全部类型</option><option value="1">眼动</option><option value="2">脑电</option><option value="3">行为</option></select><select v-model="status" class="fv-select" data-testid="assist-filter-status"><option value="">全部状态</option><option v-for="(v,k) in statusText" :key="k" :value="k">{{ v }}</option></select><button class="fv-btn" data-testid="assist-search" @click="load">查询</button></div>
      <table class="fv-table" data-testid="assist-table"><thead><tr><th>AE 编号</th><th>儿童</th><th>类型</th><th>设备</th><th>检查日期</th><th>状态</th><th>质控</th><th>医师复核</th><th>操作</th></tr></thead><tbody>
        <tr v-for="r in list" :key="r.id" data-testid="assist-row"><td>{{ r.examNo }}</td><td>{{ r.childName }}</td><td>{{ typeText[r.examType] || r.examType }}</td><td>{{ r.deviceName || '-' }}</td><td>{{ r.examDate }}</td><td><span class="fv-tag" :class="r.status === '2' ? 'green' : r.status === '3' ? 'red' : 'amber'">{{ statusText[r.status] || r.status }}</span></td><td><span v-if="r.qualityFlag === '1'" class="fv-tag" :class="r.qualityResolvedFlag === '1' ? 'gray' : 'red'">{{ r.qualityResolvedFlag === '1' ? '已处置' : '需重采/复核' }}</span><span v-else class="fv-tag green">通过</span></td><td>{{ r.reviewConclusion || '-' }}</td><td><button class="fv-btn primary" data-testid="assist-detail-btn" @click="router.push('/assist/exam-detail/' + r.id)">详情/复核</button></td></tr>
        <tr v-if="!list.length"><td colspan="9" class="fv-empty">暂无辅助检查单</td></tr></tbody></table></div>
  </div>
</template>
