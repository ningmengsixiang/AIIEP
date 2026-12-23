<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusInclusiveStrategy' });
const list = ref<any[]>([]); const form = ref({ title: '', category: '课堂支持', sceneDesc: '', steps: { taskBreakdown: '', reinforcement: '', visualSupport: '' } });
async function load() { try { list.value = await getData('/focus/inclusive/strategy/list'); } catch (e: any) { message.error(e.message); } }
async function save() { if (!form.value.title) { message.warning('请填写模板标题'); return; } await postData('/focus/inclusive/strategy/save', form.value); message.success('模板已保存为草稿'); form.value.title = ''; await load(); }
async function change(id: number, status: string) { try { await postData(`/focus/inclusive/strategy/${id}/status/${status}`); message.success(status === '0' ? '已上架' : '已下架'); await load(); } catch (e: any) { message.error(e.message); } }
async function copy(id: number) { await postData(`/focus/inclusive/strategy/${id}/copy`); message.success('已复制到本机构'); await load(); }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">支持策略模板库</div><div class="fv-sub">系统模板可复制后调整 · 上架/下架留痕 · 草稿与发布分离</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.title" class="fv-input" placeholder="模板标题" data-testid="tpl-title" /><input v-model="form.category" class="fv-input" placeholder="分类" data-testid="tpl-category" /><input v-model="form.sceneDesc" class="fv-input" placeholder="适用场景" data-testid="tpl-scene" /><button class="fv-btn primary" data-testid="tpl-save" @click="save">新建模板</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="tpl-table"><thead><tr><th>编号</th><th>标题</th><th>分类</th><th>适用场景</th><th>来源</th><th>状态</th><th>操作</th></tr></thead><tbody>
      <tr v-for="t in list" :key="t.id" data-testid="tpl-row"><td>{{ t.tplNo }}</td><td>{{ t.title }}</td><td>{{ t.category }}</td><td>{{ t.sceneDesc }}</td><td><span class="fv-tag" :class="t.isSystem === '1' ? 'amber' : ''">{{ t.isSystem === '1' ? '系统模板' : '本机构' }}</span></td><td><span class="fv-tag" :class="t.status === '0' ? 'green' : 'gray'">{{ t.status === '0' ? '已上架' : '已下架' }}</span></td>
      <td><button v-if="t.status === '0'" class="fv-btn" data-testid="tpl-off" @click="change(t.id, '1')">下架</button><button v-else class="fv-btn ok" data-testid="tpl-on" @click="change(t.id, '0')">上架</button> <button class="fv-btn" data-testid="tpl-copy" @click="copy(t.id)">复制到本机构</button></td></tr>
      <tr v-if="!list.length"><td colspan="7" class="fv-empty">暂无模板</td></tr></tbody></table></div>
  </div>
</template>
