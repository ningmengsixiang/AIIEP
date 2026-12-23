<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusDtxEditor' });
const list = ref<any[]>([]); const tpls = ref<any[]>([]); const preview = ref<any>(null);
const form = ref({ sceneCode: 'DTX-VR-004', name: '合作搭积木', templateId: 'DTX-VR-004', sceneType: 'SOCIAL', carrier: 'VR/2D', difficulty: { level: 1 }, accessibility: { noCountdown: true, noRanking: true, noPenalty: true }, nodes: [{ intent: 'greet', text: '你好，我们一起搭积木吧！', emotion: 'happy' }, { intent: 'pick', text: '轮到你拿积木了。', emotion: 'happy' }, { intent: 'done', text: '合作完成，真棒！', emotion: 'happy' }], completionRule: '完成 3 轮互动' });
const stText: Record<string, string> = { '0': '草稿', '1': '待审核', '2': '已发布', '3': '已下线' };
async function load() { try { [list.value, tpls.value] = await Promise.all([getData('/focus/dtx/scene/editor/list'), getData('/focus/dtx/scene/editor/templates').then((r: any) => r.templates || [])]); } catch (e: any) { message.error(e.message); } }
async function saveDraft() { try { const r = await postData('/focus/dtx/scene/editor/draft', form.value); message.success('草稿已保存 ' + r.sceneCode + ' ' + r.versionNo + '（不影响在用版本）'); await load(); } catch (e: any) { message.error(e.message); } }
async function showPreview(id: number) { try { preview.value = await getData(`/focus/dtx/scene/editor/${id}/preview`); } catch (e: any) { message.error(e.message); } }
async function submit(id: number) { try { await postData(`/focus/dtx/scene/editor/${id}/submit`); message.success('已提交审核'); await load(); } catch (e: any) { message.error(e.message); } }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">情景编辑器</div><div class="fv-sub">模板/节点/难度/完成规则/声音/无障碍 · 草稿编辑不影响在用版本 · 状态含草稿/待审核/已发布/已下线</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.sceneCode" class="fv-input" placeholder="编码 DTX-VR-004" data-testid="editor-code" /><input v-model="form.name" class="fv-input" placeholder="情景名称" data-testid="editor-name" /><select v-model="form.carrier" class="fv-select" data-testid="editor-carrier"><option value="VR/2D">VR/2D</option><option value="2D">2D</option></select><select v-model="form.difficulty.level" class="fv-select" data-testid="editor-level"><option :value="1">难度 1</option><option :value="2">难度 2</option><option :value="3">难度 3</option></select><button class="fv-btn primary" data-testid="editor-save" @click="saveDraft">保存新草稿版本</button></div>
      <p class="fv-sub" style="margin:8px 0 0">模板：{{ tpls.map(t => t.name).join(' / ') }} · 无障碍默认：无倒计时、无排行、无惩罚</p></div>
    <div class="fv-card"><table class="fv-table" data-testid="editor-table"><thead><tr><th>编码</th><th>名称</th><th>版本</th><th>载体</th><th>状态</th><th>操作</th></tr></thead><tbody>
      <tr v-for="s in list" :key="s.id" data-testid="editor-row"><td>{{ s.sceneCode }}</td><td>{{ s.name }}</td><td>{{ s.versionNo }}</td><td>{{ s.carrier }}</td><td><span class="fv-tag" :class="s.status === '2' ? 'green' : s.status === '0' ? 'amber' : 'gray'">{{ stText[s.status] || s.status }}</span></td><td><button class="fv-btn" data-testid="editor-preview" @click="showPreview(s.id)">2D 预览</button><button v-if="s.status === '0'" class="fv-btn ok" data-testid="editor-submit" @click="submit(s.id)">提交审核</button></td></tr>
      <tr v-if="!list.length"><td colspan="6" class="fv-empty">暂无情景</td></tr></tbody></table></div>
    <div v-if="preview" class="fv-card" data-testid="editor-preview-box"><b>{{ preview.name }} · {{ preview.versionNo }} · {{ preview.previewMode }}</b><div class="fv-sub">无倒计时={{ preview.noCountdown }} · 无排行={{ preview.noRanking }} · 无惩罚={{ preview.noPenalty }}</div><pre class="fv-pre" style="margin-top:8px">{{ preview.scriptJson }}</pre><button class="fv-btn" @click="preview = null">关闭预览</button></div>
  </div>
</template>
