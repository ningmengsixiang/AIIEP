<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusPlatformOpenApi' });
const doc = ref<any>(null); const tpl = ref<any>(null); const format = ref('md');
async function load() { try { doc.value = await getData('/focus/platform/open-api/doc', { format: format.value }); } catch (e: any) { message.error(e.message); } }
async function loadTpl(type: string) { try { tpl.value = await getData(`/focus/platform/open-api/templates/${type}`); } catch (e: any) { message.error(e.message); } }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">开放接口配置（2.0 草案 / P2）</div><div class="fv-sub">接口清单 · 字段映射 · 模板下载 · 正式上线前以平台发布版本为准</div></div><div class="fv-row"><select v-model="format" class="fv-select" data-testid="openapi-format"><option value="md">Markdown</option><option value="json">JSON</option></select><button class="fv-btn primary" data-testid="openapi-load" @click="load">加载文档</button><button class="fv-btn" data-testid="openapi-tpl-child" @click="loadTpl('child')">儿童模板</button><button class="fv-btn" data-testid="openapi-tpl-assessment" @click="loadTpl('assessment')">评估模板</button><button class="fv-btn" data-testid="openapi-tpl-dtx" @click="loadTpl('dtx')">数字疗法模板</button></div></div>
    <div v-if="doc" class="fv-card"><div class="fv-row"><span class="fv-tag amber">{{ doc.status }}</span><span class="fv-tag">{{ doc.version }}</span></div>
      <table class="fv-table" style="margin-top:8px"><thead><tr><th>分组</th><th>方法</th><th>路径</th><th>说明</th></tr></thead><tbody><tr v-for="e in doc.endpoints" :key="e.path"><td>{{ e.group }}</td><td>{{ e.method }}</td><td>{{ e.path }}</td><td>{{ e.desc }}</td></tr></tbody></table>
      <h4>字段映射</h4><table class="fv-table"><thead><tr><th>字段</th><th>必填</th><th>说明</th></tr></thead><tbody><tr v-for="f in doc.fieldMapping" :key="f.field"><td>{{ f.field }}</td><td>{{ f.required ? '是' : '否' }}</td><td>{{ f.desc }}</td></tr></tbody></table>
      <pre v-if="doc.markdown" class="fv-pre" data-testid="openapi-markdown">{{ doc.markdown }}</pre></div>
    <div v-if="tpl" class="fv-card" data-testid="openapi-tpl-result"><b>{{ tpl.filename }}</b><pre class="fv-pre" style="margin-top:8px">{{ tpl.content }}</pre></div>
  </div>
</template>
