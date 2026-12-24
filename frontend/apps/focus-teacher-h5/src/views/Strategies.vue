<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showToast } from 'vant';
import { clearToken, getToken, teacherApi } from '../api';
import {
  escapeHtml, parseJson, printSheet, shortDate, strategySourceLabel, templateCategoryLabel,
} from '../utils';

const router = useRouter();
const loading = ref(true);
const err = ref('');
const msg = ref('');
const profile = ref<any>(readProfile());
const strategies = ref<any[]>([]);
const templates = ref<any[]>([]);
const kits = ref<any[]>([]);
const students = ref<any[]>([]);
const filterTab = ref<'all' | 'cards' | 'templates' | 'kits'>('all');
const childFilter = ref('');
const expandedKitId = ref('');

const STEP_LABELS: Record<string, string> = {
  visualSupport: '视觉支持',
  taskBreakdown: '任务分解',
  reinforcement: '强化方式',
  seatEnv: '座位与环境',
  exitCriteria: '退出标准',
  quickEvalSuggest: '快评建议',
};

function readProfile() {
  try { return JSON.parse(localStorage.getItem('focus-teacher-profile') || 'null'); } catch { return null; }
}

const uniqueTemplates = computed(() => {
  const seen = new Set<string>();
  const out: any[] = [];
  for (const tpl of templates.value) {
    const key = `${tpl.title}|${tpl.stepsJson}|${tpl.materialsJson}`;
    if (seen.has(key)) continue;
    seen.add(key);
    const stepObj = parseJson<Record<string, string>>(tpl.stepsJson, {});
    const steps = Object.entries(stepObj)
      .filter(([, v]) => v !== null && v !== undefined && String(v).trim() !== '')
      .map(([k, v]) => ({ label: STEP_LABELS[k] || k, value: String(v) }));
    const materials = parseJson<any[]>(tpl.materialsJson, []);
    out.push({ ...tpl, steps, materials: Array.isArray(materials) ? materials : [] });
  }
  return out;
});

const uniqueKits = computed(() => {
  const seen = new Set<string>();
  const out: any[] = [];
  for (const k of kits.value) {
    const key = `${k.title}|${k.itemsJson}|${k.sceneDesc}`;
    if (seen.has(key)) continue;
    seen.add(key);
    const items = parseJson<any[]>(k.itemsJson, []);
    out.push({ ...k, items: Array.isArray(items) ? items : [] });
  }
  return out;
});

const filteredStrategies = computed(() => childFilter.value
  ? strategies.value.filter((c) => String(c.childId) === childFilter.value)
  : strategies.value);

const filterTabs = computed(() => [
  { key: 'all' as const, label: '全部', count: strategies.value.length + uniqueTemplates.value.length + uniqueKits.value.length },
  { key: 'cards' as const, label: '策略卡', count: strategies.value.length },
  { key: 'templates' as const, label: '模板库', count: uniqueTemplates.value.length },
  { key: 'kits' as const, label: '工具包', count: uniqueKits.value.length },
]);

async function load() {
  loading.value = true;
  err.value = '';
  try {
    const [me, s, c, t, k] = await Promise.all([
      teacherApi('/me').catch(() => null),
      teacherApi('/students').catch(() => []),
      teacherApi('/strategies'),
      teacherApi('/templates'),
      teacherApi('/kits'),
    ]);
    if (me) { profile.value = { ...(profile.value || {}), ...me }; localStorage.setItem('focus-teacher-profile', JSON.stringify(profile.value)); }
    students.value = s || [];
    strategies.value = c || [];
    templates.value = t || [];
    kits.value = k || [];
  } catch (e: any) {
    err.value = e.message || '加载失败';
  } finally {
    loading.value = false;
  }
}

async function useCard(c: any) {
  try {
    const r = await teacherApi(`/strategies/${c.id}/use`, 'POST');
    c.usedCount = r.usedCount ?? (Number(c.usedCount || 0) + 1);
    c.lastUsedAt = r.lastUsedAt || c.lastUsedAt;
    msg.value = `已使用策略卡：${r.cardNo || c.cardNo}，累计使用 ${c.usedCount || 1} 次`;
    showToast('已记录策略使用');
  } catch (e: any) {
    msg.value = e.message || '使用策略失败';
  }
}

async function downloadKit(k: any) {
  msg.value = '';
  try {
    const res = await fetch(`/api/teacher/kits/${k.id}/download`, { headers: { 'X-Teacher-Token': getToken() } });
    if (res.status === 401 || res.status === 403) {
      clearToken();
      void router.replace('/login');
      throw new Error('登录已失效，请重新登录');
    }
    if (!res.ok) throw new Error('下载失败(' + res.status + ')');
    const blob = await res.blob();
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `toolkit-${k.kitNo || k.id}.pdf`;
    a.click();
    setTimeout(() => URL.revokeObjectURL(url), 1000);
    msg.value = `已下载工具包 PDF：${k.title}（已记录下载）`;
    showToast('工具包已下载');
  } catch (e: any) {
    msg.value = e.message || '下载失败';
  }
}

function printKit(k: any) {
  const items = Array.isArray(k.items) ? k.items : [];
  const body = `
    <h1>${escapeHtml(k.title || '课堂支持工具包')}</h1>
    <div class="meta">工具包编号 ${escapeHtml(k.kitNo || '—')} · ${escapeHtml(k.category || '课堂支持')} · 适用场景：${escapeHtml(k.sceneDesc || '课堂支持')}</div>
    <h2>工具包内容</h2>
    <ul>${items.map((i: any) => `<li>${escapeHtml(i)}</li>`).join('') || '<li>按课堂支持需要取用</li>'}</ul>
    <div class="box">使用提示：在课堂中按需取用工具包物料，配合已确认策略卡使用；记录学生独立使用与需要提示的次数，用于后续课堂快评复评。</div>
    <div class="foot">本工具包仅作课堂支持与环境适配参考，不构成医学诊断或治疗建议。</div>`;
  printSheet(k.title || '课堂支持工具包', body);
  msg.value = `已打开工具包打印预览：${k.title}`;
}

onMounted(load);
</script>

<template>
  <div class="page" data-testid="strategies-page">
    <header class="hero">
      <div class="hero-kicker">课堂适配 · 策略落地</div>
      <h1>策略与工具包</h1>
      <p>仅展示已确认策略卡 · 未确认策略卡教师不可见</p>
      <div class="hero-stats">
        <div class="hero-stat"><b>{{ strategies.length }}</b><span>已确认策略</span></div>
        <div class="hero-stat"><b>{{ uniqueTemplates.length }}</b><span>策略模板</span></div>
        <div class="hero-stat"><b>{{ uniqueKits.length }}</b><span>工具包</span></div>
      </div>
    </header>

    <div class="page-body">
      <div v-if="err" class="card error-card">
        <div class="error-title">加载失败</div>
        <div class="muted">{{ err }}</div>
        <van-button size="small" type="primary" round style="margin-top: 12px" @click="load">重新加载</van-button>
      </div>
      <div v-if="loading" class="loading-wrap"><van-loading size="24" vertical>正在加载策略与工具包…</van-loading></div>

      <template v-if="!loading && !err">
        <div class="seg-tabs seg-tabs--4" role="tablist">
          <button
            v-for="tab in filterTabs"
            :key="tab.key"
            type="button"
            class="seg-tab"
            :class="{ active: filterTab === tab.key }"
            role="tab"
            :aria-selected="filterTab === tab.key"
            :data-testid="'strategy-tab-' + tab.key"
            @click="filterTab = tab.key"
          >{{ tab.label }}<span>{{ tab.count }}</span></button>
        </div>

        <div v-if="msg" class="notice-card notice-card--ok" data-testid="strategy-use-msg">{{ msg }}</div>

        <template v-if="filterTab === 'all' || filterTab === 'cards'">
          <section class="section-card" data-testid="strategies-section">
            <div class="section-head">
              <div>
                <div class="title">已确认策略卡（{{ filteredStrategies.length }}）</div>
                <div class="muted small">IEP 目标确认后生效，可查看完整六项课堂适配内容</div>
              </div>
              <span class="pill">{{ strategies.length }} 张可用</span>
            </div>
            <div v-if="students.length > 1" class="filter-chips">
              <button type="button" class="choice-chip" :class="{ active: childFilter === '' }" @click="childFilter = ''">全部学生</button>
              <button v-for="s in students" :key="s.childId" type="button" class="choice-chip" :class="{ active: childFilter === String(s.childId) }" @click="childFilter = String(s.childId)">{{ s.childName }}</button>
            </div>
            <div v-if="!filteredStrategies.length" class="empty-inline" data-testid="strategies-empty">暂无已确认策略卡</div>
            <div v-for="c in filteredStrategies" :key="c.id" class="strategy-card" data-testid="strategy-card">
              <div class="row row--start">
                <div class="grow">
                  <div class="row row--start">
                    <b>{{ c.childName }} · {{ c.cardNo }}</b>
                    <span class="pill">v{{ c.versionNo || 1 }}</span>
                    <span v-if="String(c.aiFlag) === '1' || String(c.source) === '3'" class="tag tag--ai">AI 生成</span>
                  </div>
                  <div class="muted small">{{ strategySourceLabel(c.source) }} · {{ shortDate(c.confirmedAt) }} 确认{{ c.childNo ? ` · ${c.childNo}` : '' }}</div>
                </div>
              </div>
              <div class="strategy-grid">
                <div class="strategy-item"><span>视觉支持</span><p>{{ c.visualSupport || '—' }}</p></div>
                <div class="strategy-item"><span>任务分解</span><p>{{ c.taskBreakdown || '—' }}</p></div>
                <div class="strategy-item"><span>座位与环境</span><p>{{ c.seatEnv || '—' }}</p></div>
                <div class="strategy-item"><span>强化方式</span><p>{{ c.reinforcement || '—' }}</p></div>
                <div class="strategy-item"><span>退出标准</span><p>{{ c.exitCriteria || '—' }}</p></div>
                <div class="strategy-item"><span>快评建议</span><p>{{ c.quickEvalSuggest || '—' }}</p></div>
              </div>
              <div class="strategy-foot">
                <span class="muted small">已使用 {{ c.usedCount || 0 }} 次{{ c.lastUsedAt ? ` · 最近 ${shortDate(c.lastUsedAt)}` : '' }}</span>
                <span class="strategy-foot-actions">
                  <button type="button" class="text-btn" @click="router.push('/student/' + c.childId)">学生档案</button>
                  <van-button size="mini" type="primary" round :data-testid="'strategy-use-' + c.id" @click="useCard(c)">使用本策略</van-button>
                </span>
              </div>
            </div>
          </section>
        </template>

        <template v-if="filterTab === 'all' || filterTab === 'templates'">
          <section class="section-card" data-testid="templates-section">
            <div class="section-head">
              <div>
                <div class="title">支持策略模板（{{ uniqueTemplates.length }}）</div>
                <div class="muted small">视觉支持、任务分解、社交故事、代币强化、感统调节、沟通支持</div>
              </div>
            </div>
            <div v-for="t in uniqueTemplates" :key="t.id" class="template-card" data-testid="template-card">
              <div class="row row--start">
                <b>{{ t.title }}</b>
                <span class="tag tag--cat">{{ templateCategoryLabel(t.category) }}</span>
                <span v-if="String(t.isSystem) === '1'" class="tag tag--muted">系统模板</span>
              </div>
              <div v-if="t.sceneDesc" class="muted small" style="margin-top: 4px">适用：{{ t.sceneDesc }}</div>
              <div v-if="t.steps.length" class="template-steps">
                <div v-for="(s, idx) in t.steps" :key="idx" class="template-step">
                  <span>{{ s.label }}</span>
                  <p>{{ s.value }}</p>
                </div>
              </div>
              <div v-if="t.materials.length" class="material-row">
                <span class="muted small">所需材料</span>
                <span v-for="(m, i) in t.materials" :key="i" class="soft-tag">{{ m }}</span>
              </div>
              <div v-if="t.caution" class="caution-box"><b>注意事项</b>{{ t.caution }}</div>
            </div>
          </section>
        </template>

        <template v-if="filterTab === 'all' || filterTab === 'kits'">
          <section class="section-card" data-testid="kits-section">
            <div class="section-head">
              <div>
                <div class="title">课堂支持工具包（{{ uniqueKits.length }}）</div>
                <div class="muted small">支持在线预览、打印与导出 PDF，下载会记录审计</div>
              </div>
            </div>
            <div v-for="k in uniqueKits" :key="k.id" class="kit-card" data-testid="kit-card">
              <div class="row row--start">
                <b>{{ k.title }}</b>
                <span class="tag tag--cat">{{ k.category || '课堂支持' }}</span>
              </div>
              <div class="muted small" style="margin-top: 4px">{{ k.kitNo }} · {{ k.sceneDesc || '课堂支持工具包' }}</div>
              <div class="kit-items">
                <span v-for="(item, idx) in k.items" :key="idx" class="soft-tag">{{ item }}</span>
              </div>
              <div v-if="expandedKitId === String(k.id)" class="kit-preview">
                <b>工具包内容预览</b>
                <ul>
                  <li v-for="(item, idx) in k.items" :key="idx">{{ item }}</li>
                  <li v-if="!k.items.length">按课堂支持需要取用</li>
                </ul>
                <p class="muted small">使用提示：配合已确认策略卡在课堂中取用，记录学生独立使用与需要提示的次数，用于后续课堂快评复评。</p>
              </div>
              <div class="kit-actions">
                <van-button size="mini" plain round @click="expandedKitId = expandedKitId === String(k.id) ? '' : String(k.id)">
                  {{ expandedKitId === String(k.id) ? '收起预览' : '在线预览' }}
                </van-button>
                <van-button size="mini" plain round @click="printKit(k)">打印</van-button>
                <van-button size="mini" type="primary" plain round :data-testid="'kit-download-' + k.id" @click="downloadKit(k)">下载 PDF</van-button>
              </div>
            </div>
          </section>
        </template>

        <p class="scope-note">策略卡仅作课堂适配参考 · 教师不评价医疗诊断 · 所有使用与下载均留痕</p>
      </template>
    </div>
  </div>
</template>