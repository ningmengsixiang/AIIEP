<script lang="ts" setup>
import { computed, onMounted, ref } from 'vue';
import { useRoute } from 'vue-router';
import { message } from 'ant-design-vue';
import { requestClient } from '#/api/request';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusAssistDetail' });
const route = useRoute(); const id = String(route.params.id || '');
const detail = ref<any>(null); const err = ref(''); const eye = ref({ calibrationPoints: 5, calibrationAttempts: 1, calibrationSuccess: true, sampleSeconds: 60, fixationDurationMs: 320, fixationCount: 12, firstFixationTimeMs: 850, scanPathSummary: '注视轨迹平稳' });
const qualityNote = ref('已重新采集并确认质控');
const eeg = ref({ reportDate: '', device: '', conclusion: '' }); const file = ref<File | null>(null);
const annotator = ref('A'); const segText = ref('[\n {"startSec":0,"endSec":5,"tag":"专注","note":"持续注视"},\n {"startSec":5,"endSec":10,"tag":"分心","note":"看向窗外"}\n]');
const opinion = ref('结合眼动与课堂表现，建议进一步综合评估'); const conclusion = ref('认可'); const signature = ref('王医生');
const behavior = computed(() => { try { return JSON.parse(detail.value?.behaviorSummaryJson || '{}') || {}; } catch { return {}; } });
const signOpen = ref(false);
const assessId = ref(''); const selectable = ref<any>(null); const bindIds = ref(''); const aiDraft = ref('');
async function load() { err.value = ''; try { detail.value = await getData(`/focus/assist/exam/${id}`); assessId.value = String(detail.value.assessmentId || ''); } catch (e: any) { detail.value = null; err.value = e.message || '加载失败'; message.error(err.value); } }
async function run(fn: () => Promise<any>, ok: string) { try { const r = await fn(); message.success(ok); if (r && r.id) detail.value = r; else await load(); } catch (e: any) { message.error(e.message); } }
function capture() { run(() => postData(`/focus/assist/exam/${id}/eye-capture`, eye.value), '眼动指标已采集（仅汇总指标，不落原采样）').then(load); }
function captureFail() { run(() => postData(`/focus/assist/exam/${id}/eye-capture`, { ...eye.value, calibrationSuccess: false, sampleSeconds: 32 }), '已记录质控异常：需重采').then(load); }
function resolveQ() { run(() => postData(`/focus/assist/exam/${id}/quality-resolve`, { note: qualityNote.value }), '质控已处置').then(load); }
function onFile(e: Event) { file.value = (e.target as HTMLInputElement).files?.[0] || null; }
async function downloadEeg() {
  try {
    const resp: any = await requestClient.get(`/focus/assist/exam/${id}/eeg-file`, { responseType: 'blob', responseReturn: 'raw' });
    const blob = resp?.data ?? resp;
    const url = URL.createObjectURL(blob instanceof Blob ? blob : new Blob([blob]));
    const a = document.createElement('a'); a.href = url; a.download = `eeg-${detail.value?.examNo || id}.pdf`; a.click(); URL.revokeObjectURL(url);
  } catch (e: any) { message.error(e.message || '下载失败'); }
}
async function upload() {
  if (!file.value) { message.warning('请选择脑电报告文件'); return; }
  try {
    const fd = new FormData(); fd.append('file', file.value);
    if (eeg.value.reportDate) fd.append('reportDate', eeg.value.reportDate);
    if (eeg.value.device) fd.append('device', eeg.value.device);
    if (eeg.value.conclusion) fd.append('conclusion', eeg.value.conclusion);
    await requestClient.post(`/focus/assist/exam/${id}/eeg-report`, fd);
    message.success('脑电报告已私有上传'); await load();
  } catch (e: any) { message.error(e.message || '上传失败'); }
}
function saveEegInfo() { run(() => postData(`/focus/assist/exam/${id}/eeg-info`, eeg.value), '脑电结构化信息已补录').then(load); }
function saveAnn() {
  let segments; try { segments = JSON.parse(segText.value); } catch { message.error('标注片段 JSON 格式错误'); return; }
  run(() => postData(`/focus/assist/exam/${id}/annotations`, { annotator: annotator.value, segments }), `标注员 ${annotator.value} 片段已保存`).then(load);
}
function draft() { run(async () => { const r = await postData(`/focus/assist/exam/${id}/ai-draft`); aiDraft.value = r.aiDraftJson || ''; return r; }, 'AI 草稿已生成（只读）').then(load); }
function submit() { run(() => postData(`/focus/assist/exam/${id}/submit`), '已提交解读').then(load); }
async function confirm() {
  try {
    await postData(`/focus/assist/exam/${id}/confirm`, { doctorOpinion: opinion.value, reviewConclusion: conclusion.value, signature: signature.value });
    message.success('医师已确认并电子签名'); signOpen.value = false; await load();
  } catch (e: any) { message.error(e.message || '确认失败'); }
}
function invalidate() { run(() => postData(`/focus/assist/exam/${id}/invalidate`, { reason: 'UI 作废测试' }), '已作废').then(load); }
async function loadSelectable() { try { selectable.value = await getData(`/focus/assist/assessment/${assessId.value}/selectable`); } catch (e: any) { message.error(e.message); } }
async function bind() { try { const ids = bindIds.value.split(',').map(s => s.trim()).filter(Boolean); const r = await postData(`/focus/assist/assessment/${assessId.value}/summary`, { examIds: ids }); message.success('摘要选段已写入报告，9 维度得分未变化=' + r.dimScoresUnchanged); } catch (e: any) { message.error(e.message); } }
onMounted(load);
</script>
<template>
  <div class="fv-page" v-if="detail"><div class="fv-head"><div><div class="fv-title">辅助检查详情 · {{ detail.examNo }}</div><div class="fv-sub">{{ detail.childName }} · 类型 {{ detail.examType }} · 状态 {{ detail.status }} · 质控 {{ detail.qualityFlag === '1' ? (detail.qualityNote || '异常') : '通过' }}</div></div><button class="fv-btn" @click="$router.back()">返回列表</button></div>
    <div class="fv-grid2">
      <div class="fv-card"><div class="fv-title" style="font-size:15px">眼动采集（T46）</div><p class="fv-sub">5 点云朵校准 · 60 秒采样 · 原采样不落库</p>
        <div class="fv-row"><label>校准点<input v-model.number="eye.calibrationPoints" class="fv-input" style="width:70px" /></label><label>尝试<input v-model.number="eye.calibrationAttempts" class="fv-input" style="width:70px" /></label><label>秒数<input v-model.number="eye.sampleSeconds" class="fv-input" style="width:70px" /></label></div>
        <div class="fv-row" style="margin-top:8px"><button class="fv-btn primary" data-testid="eye-capture" @click="capture">提交眼动汇总指标</button><button class="fv-btn danger" data-testid="eye-capture-fail" @click="captureFail">模拟校准失败/采样不足</button></div>
        <pre class="fv-pre" style="margin-top:8px">{{ detail.eyeMetricsJson || '暂无眼动指标' }}</pre>
        <div class="fv-row" v-if="detail.qualityFlag === '1'"><input v-model="qualityNote" class="fv-input" placeholder="质控处置说明" data-testid="quality-note" /><button class="fv-btn ok" data-testid="quality-resolve" @click="resolveQ">标记质控已处置</button></div>
      </div>
      <div class="fv-card"><div class="fv-title" style="font-size:15px">脑电报告私有上传（T47）</div><p class="fv-sub">支持 PDF/JPG/PNG，≤10MB；字段缺失时“待补录”</p>
        <div class="fv-row"><input type="file" data-testid="eeg-file" @change="onFile" /><button class="fv-btn primary" data-testid="eeg-upload" @click="upload">上传报告</button><button v-if="detail.reportFileId" class="fv-btn" data-testid="eeg-download" @click="downloadEeg">下载私有报告</button></div>
        <div class="fv-row" style="margin-top:8px"><input v-model="eeg.reportDate" placeholder="报告日期" class="fv-input" data-testid="eeg-date" /><input v-model="eeg.device" placeholder="设备型号" class="fv-input" data-testid="eeg-device" /><input v-model="eeg.conclusion" placeholder="结论" class="fv-input" data-testid="eeg-conclusion" /><button class="fv-btn" data-testid="eeg-info-save" @click="saveEegInfo">保存补录信息</button></div>
        <pre class="fv-pre" style="margin-top:8px">{{ detail.eegJson || '暂无脑电报告' }}</pre>
      </div>
      <div class="fv-card"><div class="fv-title" style="font-size:15px">行为标注与 Cohen κ（T47）</div><p class="fv-sub">A/B 双人标注 · κ&lt;0.60 需复核</p>
        <div class="fv-row"><select v-model="annotator" class="fv-select" data-testid="ann-annotator"><option value="A">标注员 A</option><option value="B">标注员 B</option></select><button class="fv-btn primary" data-testid="ann-save" @click="saveAnn">保存标注片段</button></div>
        <textarea v-model="segText" class="fv-textarea" rows="6" style="width:100%;margin-top:8px" data-testid="ann-json"></textarea>
        <p data-testid="ann-kappa">κ：{{ detail.kappa ?? '未计算' }} · 标注片段数：{{ (detail.annotations || []).length }} · 是否需复核：{{ behavior.needReview ? '是' : '否' }}</p>
        <div v-if="(behavior.differences || []).length" data-testid="ann-diff-table" style="margin-top:6px;max-height:160px;overflow:auto">
          <div class="fv-sub">A / B 标注差异（{{ behavior.differences.length }} 秒）</div>
          <table class="fv-table"><thead><tr><th>秒</th><th>标注员 A</th><th>标注员 B</th></tr></thead><tbody><tr v-for="d in behavior.differences" :key="d.sec"><td>{{ d.sec }}</td><td>{{ d.a || '未标注' }}</td><td>{{ d.b || '未标注' }}</td></tr></tbody></table>
        </div>
        <pre class="fv-pre">{{ detail.behaviorSummaryJson || detail.behaviorSummary || '等待双人标注' }}</pre>
      </div>
      <div class="fv-card"><div class="fv-title" style="font-size:15px">AI 草稿 / 医师复核（T48）</div>
        <div class="fv-row"><button class="fv-btn" data-testid="ai-draft" @click="draft">生成 AI 草稿（只读）</button><button class="fv-btn primary" data-testid="assist-submit" @click="submit">提交解读</button><button class="fv-btn danger" data-testid="assist-invalidate" @click="invalidate">作废</button></div>
        <pre class="fv-pre" style="margin:8px 0">{{ detail.aiDraftJson || aiDraft || '暂无 AI 草稿' }}</pre>
        <div class="fv-row" style="margin-top:8px"><button class="fv-btn ok" data-testid="doctor-open-sign" @click="signOpen = true">医师确认签名</button></div>
        <p class="fv-sub" style="margin-top:6px">当前意见：{{ detail.doctorOpinion || '-' }} · 结论：{{ detail.reviewConclusionText || detail.reviewConclusion || '-' }} · 确认时间：{{ detail.confirmedAt || '-' }}</p>
        <div v-show="signOpen" class="fv-modal-mask" data-testid="doctor-sign-modal" style="position:fixed;inset:0;background:rgba(15,23,42,.45);z-index:1000;display:flex;align-items:center;justify-content:center">
          <div class="fv-card" style="width:520px;max-width:92vw;box-shadow:0 12px 40px rgba(0,0,0,.22)">
            <div class="fv-title" style="font-size:15px">医师确认签名（电子签名）</div>
            <p class="fv-sub">确认后将作废同评估同类型旧单，并写入操作审计。</p>
            <div style="display:flex;flex-direction:column;gap:8px;margin-top:10px">
              <input v-model="opinion" class="fv-input" placeholder="医师意见" data-testid="doctor-opinion" />
              <input v-model="conclusion" class="fv-input" placeholder="复核结论（认可/部分认可/不认可）" data-testid="doctor-conclusion" />
              <input v-model="signature" class="fv-input" placeholder="电子签名" data-testid="doctor-sign" />
            </div>
            <div class="fv-row" style="justify-content:flex-end;margin-top:12px"><button class="fv-btn" data-testid="doctor-sign-cancel" @click="signOpen = false">取消</button><button class="fv-btn ok" data-testid="doctor-confirm" @click="confirm">确认并签名</button></div>
          </div>
        </div>
      </div>
    </div>
    <div class="fv-card"><div class="fv-title" style="font-size:15px">报告摘要选段（T48）</div>
      <div class="fv-row"><input v-model="assessId" class="fv-input" placeholder="评估 ID" data-testid="summary-assess-id" /><button class="fv-btn" data-testid="summary-load" @click="loadSelectable">查看可选辅助检查</button><input v-model="bindIds" class="fv-input" placeholder="已确认检查 ID，逗号分隔" data-testid="summary-ids" /><button class="fv-btn primary" data-testid="summary-bind" @click="bind">写入报告摘要（不改 9 维得分）</button></div>
      <div v-if="selectable" style="margin-top:8px"><div v-for="e in selectable.exams" :key="e.id" class="fv-row"><span class="fv-tag" :class="e.selectable ? 'green' : 'red'">{{ e.selectable ? '可选' : '不可选' }}</span><span>{{ e.examNo }} · {{ e.reviewConclusion || '-' }}</span><span class="fv-sub">{{ e.disabledReason || '' }}</span></div><p class="fv-sub">可选数量：{{ selectable.selectableCount }}</p></div>
    </div>
  </div>
  <div v-else-if="err" class="fv-page"><div class="fv-empty" data-testid="assist-detail-error">加载失败：{{ err }} <button class="fv-btn" style="margin-left:8px" @click="load">重试</button></div></div>
  <div v-else class="fv-page"><div class="fv-empty">加载辅助检查详情中…</div></div>
</template>
