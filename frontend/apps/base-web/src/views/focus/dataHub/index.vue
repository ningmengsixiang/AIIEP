<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusDataHub' });
const list = ref<any[]>([]); const queryCode = ref('screen_count'); const queryChild = ref(''); const result = ref<any>(null);
const form = ref({ metricCode: 'screen_count', name: '筛查人数', definitionText: '统计周期内完成早期筛查的儿童人数，按机构去重', formula: { type: 'count', source: 'focus_screen_record', distinct: 'child_id' }, unit: '人', format: 'number', sourceHint: 'focus_screen_record', owner: '数据管理员' });
const stText: Record<string, string> = { '0': '草稿', '1': '已发布', '2': '已停用' };
async function load() { try { list.value = await getData('/focus/datahub/metric/list'); } catch (e: any) { message.error(e.message); } }
async function save() { try { const r = await postData('/focus/datahub/metric/save', form.value); message.success('已保存草稿 v' + r.versionNo); await load(); } catch (e: any) { message.error(e.message); } }
async function pub(id: number) { try { await postData(`/focus/datahub/metric/${id}/publish`); message.success('已发布（同编码旧版本自动停用，单一口径）'); await load(); } catch (e: any) { message.error(e.message); } }
async function stop(id: number) { await postData(`/focus/datahub/metric/${id}/stop`); message.success('已停用'); await load(); }
async function query() { try { result.value = await getData('/focus/datahub/metric/query', { metricCode: queryCode.value, childId: queryChild.value || undefined }); } catch (e: any) { message.error(e.message); } }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">数据中台 / 指标口径</div><div class="fv-sub">单一口径（同编码同刻仅 1 发布版）· 草稿/发布/停用留痕 · 仅已发布口径可查，禁止裸 SQL</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.metricCode" class="fv-input" placeholder="指标编码" data-testid="metric-code" /><input v-model="form.name" class="fv-input" placeholder="名称" data-testid="metric-name" /><input v-model="form.definitionText" class="fv-input" style="flex:1" placeholder="业务口径定义" data-testid="metric-def" /><input v-model="form.formula.source" class="fv-input" placeholder="来源表" data-testid="metric-source" /><button class="fv-btn primary" data-testid="metric-save" @click="save">保存草稿</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="metric-table"><thead><tr><th>编码</th><th>名称</th><th>版本</th><th>口径定义</th><th>公式/来源</th><th>状态</th><th>操作</th></tr></thead><tbody>
      <tr v-for="m in list" :key="m.id" data-testid="metric-row"><td>{{ m.metricCode }}</td><td>{{ m.name }}</td><td>v{{ m.versionNo }}</td><td>{{ m.definitionText }}</td><td>{{ m.formulaJson }}</td><td><span class="fv-tag" :class="m.status === '1' ? 'green' : m.status === '2' ? 'gray' : 'amber'">{{ stText[m.status] }}</span></td><td><button v-if="m.status === '0'" class="fv-btn ok" data-testid="metric-publish" @click="pub(m.id)">发布</button><button v-if="m.status === '1'" class="fv-btn danger" data-testid="metric-stop" @click="stop(m.id)">停用</button></td></tr>
      <tr v-if="!list.length"><td colspan="7" class="fv-empty">暂无指标口径</td></tr></tbody></table></div>
    <div class="fv-card"><div class="fv-title" style="font-size:15px">口径试算</div><div class="fv-row"><input v-model="queryCode" class="fv-input" placeholder="指标编码" data-testid="query-code" /><input v-model="queryChild" class="fv-input" placeholder="儿童 ID（可选）" data-testid="query-child" /><button class="fv-btn primary" data-testid="query-run" @click="query">按已发布口径查询</button></div>
      <div v-if="result" data-testid="query-result" style="margin-top:8px"><span class="fv-tag green">{{ result.name }} v{{ result.versionNo }}</span> <b style="margin-left:8px">{{ result.value }} {{ result.unit }}</b><div class="fv-sub">{{ result.definitionText }}</div></div></div>
  </div>
</template>
