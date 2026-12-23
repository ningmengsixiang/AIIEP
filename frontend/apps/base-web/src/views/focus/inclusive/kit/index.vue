<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { requestClient } from '#/api/request';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusInclusiveKit' });
const list = ref<any[]>([]); const form = ref({ title: '', category: '课堂支持', sceneDesc: '', items: [] as any[] });
async function load() { try { list.value = await getData('/focus/inclusive/kit/list'); } catch (e: any) { message.error(e.message); } }
async function save() { if (!form.value.title) { message.warning('请填写工具包标题'); return; } await postData('/focus/inclusive/kit/save', form.value); message.success('工具包已保存'); form.value.title = ''; await load(); }
async function exportPdf(id: number, title: string) {
  try {
    const resp: any = await requestClient.get(`/focus/inclusive/kit/${id}/export`, { responseType: 'blob', responseReturn: 'raw' });
    const blob = resp?.data ?? resp;
    const url = URL.createObjectURL(new Blob([blob], { type: 'application/pdf' }));
    const a = document.createElement('a'); a.href = url; a.download = `toolkit-${id}.pdf`; a.click(); URL.revokeObjectURL(url);
    message.success('已导出带水印 PDF：' + title);
  } catch (e: any) { message.error(e.message || '导出失败'); }
}
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">课堂支持工具包</div><div class="fv-sub">模板管理 · PDF 导出带机构/操作人/时间水印并写审计</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.title" class="fv-input" placeholder="工具包标题" data-testid="kit-title" /><input v-model="form.category" class="fv-input" placeholder="分类" data-testid="kit-category" /><input v-model="form.sceneDesc" class="fv-input" placeholder="适用场景" data-testid="kit-scene" /><button class="fv-btn primary" data-testid="kit-save" @click="save">新建工具包</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="kit-table"><thead><tr><th>编号</th><th>标题</th><th>分类</th><th>适用场景</th><th>操作</th></tr></thead><tbody>
      <tr v-for="k in list" :key="k.id" data-testid="kit-row"><td>{{ k.kitNo }}</td><td>{{ k.title }}</td><td>{{ k.category }}</td><td>{{ k.sceneDesc }}</td><td><button class="fv-btn primary" data-testid="kit-export" @click="exportPdf(k.id, k.title)">导出 PDF</button></td></tr>
      <tr v-if="!list.length"><td colspan="5" class="fv-empty">暂无工具包</td></tr></tbody></table></div>
  </div>
</template>
