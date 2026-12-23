<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusInclusiveAdapt' });
const list = ref<any[]>([]); const templates = ref<any[]>([]); const kw = ref('');
const form = ref({ childId: '', goalId: '', templateId: '' });
const statusText: Record<string, string> = { '0': '待确认', '1': '已确认', '2': '已停用' };
const sourceText: Record<string, string> = { '1': '目标生成', '2': '模板生成', '3': 'AI 草稿', '4': '手动' };
const cardFields: [string, string][] = [['visualSupport','视觉支持'],['taskBreakdown','任务分解'],['seatEnv','座位与环境'],['reinforcement','强化方式'],['exitCriteria','退出标准'],['quickEvalSuggest','快评建议']];
async function load() { try { list.value = await getData('/focus/inclusive/adapt/list', { keyword: kw.value }); } catch (e: any) { message.error(e.message); } }
async function loadTpl() { try { templates.value = await getData('/focus/inclusive/strategy/list'); } catch {} }
async function fromGoal() { try { await postData('/focus/inclusive/adapt/generate-from-goal', { childId: form.value.childId, goalId: form.value.goalId }); message.success('已从 IEP 目标生成策略卡草稿'); await load(); } catch (e: any) { message.error(e.message); } }
async function fromTpl() { try { await postData('/focus/inclusive/adapt/generate-from-template', { childId: form.value.childId, templateId: form.value.templateId }); message.success('已从模板生成策略卡草稿'); await load(); } catch (e: any) { message.error(e.message); } }
async function aiDraft() { try { await postData('/focus/inclusive/adapt/ai-draft', { childId: form.value.childId, goalId: form.value.goalId }); message.success('AI 草稿已生成（含 AI 标识，待确认）'); await load(); } catch (e: any) { message.error(e.message); } }
async function confirm(id: number) { try { await postData(`/focus/inclusive/adapt/${id}/confirm`); message.success('已确认，教师端可见'); await load(); } catch (e: any) { message.error(e.message); } }
async function stop(id: number) { await postData(`/focus/inclusive/adapt/${id}/stop`); message.success('已停用'); await load(); }
onMounted(() => { load(); loadTpl(); });
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">课堂适配策略卡</div><div class="fv-sub">六项支持内容 · 目标/模板/AI 草稿 · 确认前教师端不可见 · 同目标仅 1 张已确认</div></div><div class="fv-row"><input v-model="kw" class="fv-input" placeholder="编号/儿童" data-testid="adapt-keyword" /><button class="fv-btn" @click="load">查询</button></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.childId" class="fv-input" placeholder="儿童 ID" data-testid="adapt-child" /><input v-model="form.goalId" class="fv-input" placeholder="IEP 目标 ID" data-testid="adapt-goal" /><button class="fv-btn primary" data-testid="adapt-from-goal" @click="fromGoal">从目标生成</button><select v-model="form.templateId" class="fv-select" data-testid="adapt-template"><option value="">选择模板</option><option v-for="t in templates" :key="t.id" :value="String(t.id)">{{ t.title }}</option></select><button class="fv-btn" data-testid="adapt-from-template" @click="fromTpl">从模板生成</button><button class="fv-btn" data-testid="adapt-ai" @click="aiDraft">AI 草稿</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="adapt-table"><thead><tr><th>卡号/版本</th><th>儿童</th><th>来源</th><th>六项支持内容</th><th>状态</th><th>操作</th></tr></thead><tbody>
      <tr v-for="c in list" :key="c.id" data-testid="adapt-row"><td>{{ c.cardNo }}<div class="fv-sub">{{ c.versionNo }}</div></td><td>{{ c.childName }}<div class="fv-sub">{{ c.childNo }}</div></td><td><span class="fv-tag">{{ sourceText[c.source] || c.source }}</span> <span v-if="c.aiFlag === '1'" class="fv-tag amber" data-testid="ai-tag">AI 标识</span></td>
        <td style="max-width:420px"><div v-for="([k, l]) in cardFields" :key="k"><b>{{ l }}：</b>{{ c[k] }}<br /></div></td>
        <td><span class="fv-tag" :class="c.status === '1' ? 'green' : c.status === '2' ? 'gray' : 'amber'">{{ statusText[c.status] }}</span></td><td><button v-if="c.status === '0'" class="fv-btn ok" data-testid="adapt-confirm" @click="confirm(c.id)">确认</button><button v-if="c.status === '1'" class="fv-btn danger" data-testid="adapt-stop" @click="stop(c.id)">停用</button></td></tr>
      <tr v-if="!list.length"><td colspan="6" class="fv-empty">暂无策略卡</td></tr></tbody></table></div>
  </div>
</template>
