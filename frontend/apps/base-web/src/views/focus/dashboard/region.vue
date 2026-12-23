<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusRegionDashboard' });
const from = ref(''); const to = ref(''); const dash = ref<any>(null); const exp = ref<any>(null);
const labels: Record<string, string> = { screenCount: '筛查量', reportCount: '报告数', referralCount: '转介量', conversionRate: '转化率', avgResponseHours: '平均响应时长(h)', resourceCount: '启用资源数', collabCount: '协同团队数' };
async function load() { try { dash.value = await getData('/focus/region/dashboard', { from: from.value || undefined, to: to.value || undefined }); } catch (e: any) { message.error(e.message); } }
async function exportFile() { try { exp.value = await postData('/focus/region/export', { from: from.value || undefined, to: to.value || undefined }); message.success('已生成脱敏导出，15 分钟内有效'); } catch (e: any) { message.error(e.message); } }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">区域看板</div><div class="fv-sub">筛查量 / 转化 / 响应时长 / 关闭原因 / 资源 / 协同 · 小样本（&lt;10）显示“样本不足” · 导出脱敏 Excel 带水印 + 15 分钟链接</div></div><div class="fv-row"><input v-model="from" type="date" class="fv-input" data-testid="region-from" /><input v-model="to" type="date" class="fv-input" data-testid="region-to" /><button class="fv-btn primary" data-testid="region-refresh" @click="load">刷新</button><button class="fv-btn" data-testid="region-export" @click="exportFile">导出 Excel</button></div></div>
    <div v-if="dash" class="fv-card"><div class="fv-row" style="margin-bottom:8px"><span class="fv-tag" :class="dash.suppressed ? 'amber' : 'green'" data-testid="region-sample">{{ dash.suppressed ? '样本不足（样本量 ' + dash.sampleCount + ' < 10）' : '样本量 ' + dash.sampleCount }}</span><span class="fv-sub">{{ dash.from }} ~ {{ dash.to }} · 只读视角 {{ dash.platformReadonly ? '平台端 000000' : '机构端' }}</span></div>
      <div class="fv-grid2" style="grid-template-columns:repeat(4,minmax(0,1fr))" data-testid="region-kpis"><div v-for="(v,k) in dash.kpis" :key="k" class="fv-kpi"><b>{{ v }}</b><span>{{ labels[k] || k }}</span></div></div>
      <h4>关闭原因分布</h4><div v-if="!dash.closeReasons?.length" class="fv-empty">{{ dash.suppressed ? '样本不足，暂不展示' : '暂无关闭原因' }}</div><div v-for="c in dash.closeReasons" :key="c.reason" class="fv-row"><span class="fv-tag">{{ c.reason }}</span><span>{{ c.count }}</span></div>
    </div>
    <div v-if="exp" class="fv-card" data-testid="region-export-result"><b>导出成功（15 分钟有效）</b><div class="fv-sub">到期时间：{{ exp.expiresAt }}</div><div class="fv-sub">水印：{{ exp.watermark }}</div><a :href="'/api' + exp.link" data-testid="region-download-link">下载脱敏 Excel</a></div>
  </div>
</template>
