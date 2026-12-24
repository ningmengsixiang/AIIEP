<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute } from 'vue-router';
import { showToast } from 'vant';
import { teacherApi } from '../api';
import {
  dateTimeLocalToApi, escapeHtml, parseJson, printSheet, shortDate,
  toDateTimeLocal,
} from '../utils';

const route = useRoute();
const PURPOSES = ['融合教育巡回', '课堂观察', '策略落地', '家校沟通', '居家指导'];

const loading = ref(true);
const err = ref('');
const msg = ref('');
const msgTone = ref<'ok' | 'err' | ''>('');
const students = ref<any[]>([]);
const records = ref<any[]>([]);
const profile = ref<any>(readProfile());
const statusFilter = ref<'all' | 'open' | 'followed'>('all');
const visitLocal = ref(toDateTimeLocal());
const saving = ref(false);
const form = reactive({ childId: 0, purposeTag: '融合教育巡回', problem: '', suggestion: '', nextPlan: '' });

const followupShow = ref(false);
const followupSaving = ref(false);
const followupMsg = ref('');
const activeRecord = ref<any>(null);
const followup = reactive({ problem: '', suggestion: '', nextPlan: '' });

function readProfile() {
  try { return JSON.parse(localStorage.getItem('focus-teacher-profile') || 'null'); } catch { return null; }
}
function appendList(r: any): any[] {
  return parseJson<any[]>(r.appendJson, []);
}
const stats = computed(() => ({
  total: records.value.length,
  open: records.value.filter((r) => String(r.status) !== '1').length,
  followed: records.value.filter((r) => String(r.status) === '1').length,
  children: new Set(records.value.filter((r) => Number(r.childId) > 0).map((r) => String(r.childId))).size,
}));
const filterTabs = computed(() => [
  { key: 'all' as const, label: '全部', count: stats.value.total },
  { key: 'open' as const, label: '待跟进', count: stats.value.open },
  { key: 'followed' as const, label: '已跟进', count: stats.value.followed },
]);
const filteredRecords = computed(() => {
  if (statusFilter.value === 'open') return records.value.filter((r) => String(r.status) !== '1');
  if (statusFilter.value === 'followed') return records.value.filter((r) => String(r.status) === '1');
  return records.value;
});

async function load() {
  loading.value = true;
  err.value = '';
  try {
    const [list, st, me] = await Promise.all([
      teacherApi('/itinerant/list'),
      teacherApi('/students').catch(() => []),
      teacherApi('/me').catch(() => null),
    ]);
    records.value = list || [];
    students.value = st || [];
    if (me) { profile.value = { ...(profile.value || {}), ...me }; localStorage.setItem('focus-teacher-profile', JSON.stringify(profile.value)); }
  } catch (e: any) {
    err.value = e.message || '加载失败';
  } finally {
    loading.value = false;
  }
}

function pickStudent(id: number) { form.childId = Number(form.childId) === id ? 0 : id; }
function pickPurpose(p: string) { form.purposeTag = p; }

async function save() {
  msg.value = '';
  if (!form.problem.trim()) { msgTone.value = 'err'; msg.value = '请填写巡回发现的问题'; return; }
  if (!form.suggestion.trim()) { msgTone.value = 'err'; msg.value = '请填写支持建议'; return; }
  saving.value = true;
  try {
    const created = await teacherApi('/itinerant/save', 'POST', {
      childId: Number(form.childId) || 0,
      visitAt: dateTimeLocalToApi(visitLocal.value),
      purposeTag: form.purposeTag.trim() || '融合教育巡回',
      problem: form.problem.trim(),
      suggestion: form.suggestion.trim(),
      nextPlan: form.nextPlan.trim(),
    });
    msgTone.value = 'ok';
    msg.value = `巡回指导记录已保存：${created.recordNo || '已生成编号'}`;
    showToast('巡回指导记录已保存');
    form.problem = '';
    form.suggestion = '';
    form.nextPlan = '';
    visitLocal.value = toDateTimeLocal();
    await load();
  } catch (e: any) {
    msgTone.value = 'err';
    msg.value = e.message || '保存失败';
  } finally {
    saving.value = false;
  }
}

function openFollowup(r: any) {
  activeRecord.value = r;
  followup.problem = '';
  followup.suggestion = '';
  followup.nextPlan = '';
  followupMsg.value = '';
  followupShow.value = true;
}
async function saveFollowup() {
  if (!activeRecord.value) return;
  if (!followup.problem.trim() || !followup.suggestion.trim()) { followupMsg.value = '追加跟进需填写问题与建议'; return; }
  followupSaving.value = true;
  followupMsg.value = '';
  try {
    await teacherApi('/itinerant/save', 'POST', {
      id: activeRecord.value.id,
      problem: followup.problem.trim(),
      suggestion: followup.suggestion.trim(),
      nextPlan: followup.nextPlan.trim(),
      status: '1',
    });
    followupShow.value = false;
    showToast('已追加跟进记录');
    msgTone.value = 'ok';
    msg.value = `已为 ${activeRecord.value.recordNo} 追加跟进，并标记为已跟进`;
    await load();
  } catch (e: any) {
    followupMsg.value = e.message || '追加失败';
  } finally {
    followupSaving.value = false;
  }
}

function printRecord(r: any) {
  const apps = appendList(r);
  const statusText = String(r.status) === '1' ? '已跟进' : '待跟进';
  const body = `
    <h1>巡回指导记录单</h1>
    <div class="meta">记录编号 ${escapeHtml(r.recordNo)} · ${escapeHtml(r.visitAt || '')} · ${escapeHtml(r.purposeTag || '融合教育巡回')} · ${statusText}</div>
    <h2>基本信息</h2>
    <p>学生：${escapeHtml(r.childName || '未指定学生')}${r.childNo ? `（${escapeHtml(r.childNo)}）` : ''}</p>
    <p>巡回教师：${escapeHtml(r.teacherName || profile.value?.nickName || '教师')} · 学校租户：${escapeHtml(r.schoolTenantId || profile.value?.tenantId || '—')}</p>
    <h2>巡回发现的问题</h2><div class="box">${escapeHtml(r.problem || '—')}</div>
    <h2>支持建议</h2><div class="box">${escapeHtml(r.suggestion || '—')}</div>
    <h2>后续计划</h2><div class="box">${escapeHtml(r.nextPlan || '暂未填写')}</div>
    ${apps.length ? `<h2>追加跟进（${apps.length}）</h2>${apps.map((a: any) => `<div class="box"><b>${escapeHtml(a.time || '')} · ${escapeHtml(a.operator || '教师')}</b><br/>问题：${escapeHtml(a.problem || '')}<br/>建议：${escapeHtml(a.suggestion || '')}${a.nextPlan ? `<br/>下一步：${escapeHtml(a.nextPlan)}` : ''}</div>`).join('')}` : ''}
    <div class="foot">本记录单用于融合教育巡回指导留痕与家园校沟通，仅作教育支持参考，不构成医学诊断。</div>`;
  printSheet(`巡回指导记录单-${r.recordNo || ''}`, body);
  msgTone.value = 'ok';
  msg.value = `已打开记录单打印预览：${r.recordNo}`;
}

onMounted(async () => {
  await load();
  const q = Number(route.query.childId || 0);
  if (q) form.childId = q;
});
</script>

<template>
  <div class="page" data-testid="itinerant-page">
    <header class="hero">
      <div class="hero-kicker">巡回支持 · 家校协同</div>
      <h1>巡回指导</h1>
      <p>问题—建议—后续计划 · 追加跟进不覆盖原记录</p>
      <div class="hero-stats">
        <div class="hero-stat"><b>{{ stats.total }}</b><span>巡回记录</span></div>
        <div class="hero-stat"><b>{{ stats.open }}</b><span>待跟进</span></div>
        <div class="hero-stat"><b>{{ stats.followed }}</b><span>已跟进</span></div>
        <div class="hero-stat"><b>{{ stats.children }}</b><span>涉及学生</span></div>
      </div>
    </header>

    <div class="page-body">
      <div v-if="err" class="card error-card">
        <div class="error-title">加载失败</div>
        <div class="muted">{{ err }}</div>
        <van-button size="small" type="primary" round style="margin-top: 12px" @click="load">重新加载</van-button>
      </div>

      <section class="card">
        <div class="section-head">
          <div>
            <div class="title">新增巡回记录</div>
            <div class="muted small">记录巡回发现的问题、支持建议与后续计划</div>
          </div>
          <span class="pill">留痕</span>
        </div>

        <div class="field-label">服务学生（可选）</div>
        <div class="choice-row">
          <button type="button" class="choice-chip" :class="{ active: Number(form.childId) === 0 }" @click="form.childId = 0">不指定学生</button>
          <button
            v-for="s in students"
            :key="s.childId"
            type="button"
            class="choice-chip"
            :class="{ active: Number(form.childId) === Number(s.childId) }"
            :data-testid="'itinerant-student-' + s.childId"
            @click="pickStudent(Number(s.childId))"
          >{{ s.childName }}</button>
        </div>

        <div class="field-label">巡回目的</div>
        <div class="choice-row">
          <button
            v-for="p in PURPOSES"
            :key="p"
            type="button"
            class="choice-chip"
            :class="{ active: form.purposeTag === p }"
            @click="pickPurpose(p)"
          >{{ p }}</button>
        </div>
        <van-field v-model="form.purposeTag" label="目的" placeholder="如 融合教育巡回" data-testid="itinerant-purpose" />

        <div class="native-field">
          <label for="itinerant-visit">访问时间</label>
          <input id="itinerant-visit" v-model="visitLocal" type="datetime-local" class="native-input" data-testid="itinerant-visit" />
        </div>

        <van-field
          v-model="form.problem"
          type="textarea"
          rows="2"
          maxlength="300"
          show-word-limit
          label="问题"
          label-align="top"
          placeholder="巡回中发现的主要问题与课堂事实"
          data-testid="itinerant-problem"
        />
        <van-field
          v-model="form.suggestion"
          type="textarea"
          rows="2"
          maxlength="300"
          show-word-limit
          label="建议"
          label-align="top"
          placeholder="面向教师 / 家长的可执行支持建议"
          data-testid="itinerant-suggestion"
        />
        <van-field
          v-model="form.nextPlan"
          type="textarea"
          rows="2"
          maxlength="200"
          show-word-limit
          label="后续计划"
          label-align="top"
          placeholder="下一步跟进安排（可选）"
          data-testid="itinerant-next"
        />
        <div v-if="msg" class="form-msg" :class="msgTone === 'err' ? 'form-msg--err' : 'form-msg--ok'" data-testid="itinerant-msg">{{ msg }}</div>
        <van-button block type="primary" round :loading="saving" style="margin-top: 12px" data-testid="itinerant-save" @click="save">保存巡回记录</van-button>
      </section>

      <section class="section-card">
        <div class="section-head">
          <div>
            <div class="title">我的巡回记录（{{ stats.total }}）</div>
            <div class="muted small">按访问时间倒序 · 支持追加跟进与打印记录单</div>
          </div>
        </div>
        <div class="mini-tabs">
          <button
            v-for="tab in filterTabs"
            :key="tab.key"
            type="button"
            class="mini-tab"
            :class="{ active: statusFilter === tab.key }"
            :data-testid="'itinerant-filter-' + tab.key"
            @click="statusFilter = tab.key"
          >{{ tab.label }} {{ tab.count }}</button>
        </div>

        <div v-if="loading" class="loading-wrap"><van-loading size="22" vertical>正在加载巡回记录…</van-loading></div>
        <div v-else-if="!filteredRecords.length" class="empty-inline" data-testid="itinerant-empty">暂无巡回记录</div>
        <div v-for="r in filteredRecords" :key="r.id" class="itinerary-card" data-testid="itinerant-item">
          <div class="row">
            <div class="row row--start">
              <b>{{ r.recordNo }}</b>
              <span class="tag" :class="String(r.status) === '1' ? 'tag--ok' : 'tag--warn'">{{ String(r.status) === '1' ? '已跟进' : '待跟进' }}</span>
            </div>
            <span class="muted small">{{ shortDate(r.visitAt) }}</span>
          </div>
          <div class="meta-line">
            <span class="soft-tag">{{ r.purposeTag || '融合教育巡回' }}</span>
            <span class="soft-tag">{{ r.childName || '未指定学生' }}</span>
            <span v-if="r.schoolTenantId" class="soft-tag">学校租户 {{ r.schoolTenantId }}</span>
          </div>
          <div class="itinerary-block"><span>问题</span><p>{{ r.problem }}</p></div>
          <div class="itinerary-block"><span>建议</span><p>{{ r.suggestion }}</p></div>
          <div class="itinerary-block"><span>{{ appendList(r).length ? '最新后续计划' : '后续计划' }}</span><p>{{ r.nextPlan || '暂未填写' }}</p></div>

          <div v-if="appendList(r).length" class="followup-list">
            <div class="followup-title">追加跟进（{{ appendList(r).length }}）</div>
            <div v-for="(a, idx) in appendList(r)" :key="idx" class="followup-item">
              <div class="muted small">{{ a.time }} · {{ a.operator || '教师' }}</div>
              <p><b>问题：</b>{{ a.problem }}</p>
              <p><b>建议：</b>{{ a.suggestion }}</p>
              <p v-if="a.nextPlan"><b>下一步：</b>{{ a.nextPlan }}</p>
            </div>
          </div>

          <div class="itinerary-actions">
            <van-button size="mini" plain round :data-testid="'itinerant-followup-' + r.id" @click="openFollowup(r)">追加跟进</van-button>
            <van-button size="mini" plain round :data-testid="'itinerant-print-' + r.id" @click="printRecord(r)">打印记录单</van-button>
          </div>
        </div>
      </section>
    </div>

    <van-popup v-model:show="followupShow" position="bottom" round :style="{ maxHeight: '86vh' }" safe-area-inset-bottom>
      <div class="sheet">
        <div class="sheet-head">
          <div>
            <div class="title">追加跟进</div>
            <div class="muted small">原记录保留，仅追加本次跟进 · {{ activeRecord?.recordNo }}</div>
          </div>
          <button type="button" class="sheet-close" aria-label="关闭" @click="followupShow = false"><van-icon name="cross" /></button>
        </div>
        <van-field
          v-model="followup.problem"
          type="textarea"
          rows="2"
          maxlength="300"
          show-word-limit
          label="跟进情况"
          label-align="top"
          placeholder="本次跟进发现的问题或变化"
          data-testid="followup-problem"
        />
        <van-field
          v-model="followup.suggestion"
          type="textarea"
          rows="2"
          maxlength="300"
          show-word-limit
          label="调整建议"
          label-align="top"
          placeholder="针对性的支持调整建议"
          data-testid="followup-suggestion"
        />
        <van-field
          v-model="followup.nextPlan"
          type="textarea"
          rows="2"
          maxlength="200"
          show-word-limit
          label="下一步计划"
          label-align="top"
          placeholder="后续跟进安排（可选）"
          data-testid="followup-next"
        />
        <div v-if="followupMsg" class="form-msg form-msg--err">{{ followupMsg }}</div>
        <div class="btn-row" style="margin-top: 12px">
          <van-button plain round @click="followupShow = false">取消</van-button>
          <van-button type="primary" round :loading="followupSaving" data-testid="itinerant-followup-save" @click="saveFollowup">保存跟进</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>