<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { delData, getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusInclusiveObservation' });
const tab = ref<'obs' | 'students'>('obs');
const list = ref<any[]>([]); const students = ref<any[]>([]); const teachers = ref<any[]>([]);
const kw = ref(''); const status = ref('');
const detail = ref<any>(null); const reviewText = ref('');
const form = ref({ childId: '', teacherId: '', className: '融合资源教室 A 班' });
async function loadObs() { try { list.value = await getData('/focus/inclusive/observation/list', { keyword: kw.value, status: status.value }); } catch (e: any) { message.error(e.message); } }
async function loadStudents() { try { [students.value, teachers.value] = await Promise.all([getData('/focus/inclusive/student/list', { keyword: kw.value }), getData('/focus/inclusive/student/teachers')]); } catch (e: any) { message.error(e.message); } }
async function openDetail(id: number) { detail.value = await getData(`/focus/inclusive/observation/${id}`); }
async function review(id: number) { await postData(`/focus/inclusive/observation/${id}/review`, { reviewComment: reviewText.value }); message.success('已复核'); detail.value = null; await loadObs(); }
async function assign() { if (!form.value.childId) { message.warning('请填写儿童 ID'); return; } await postData('/focus/inclusive/student/assign', form.value); message.success('已分配负责学生'); await loadStudents(); }
async function remove(id: number) { await delData(`/focus/inclusive/student/${id}`); message.success('已移除'); await loadStudents(); }
async function load() { if (tab.value === 'obs') await loadObs(); else await loadStudents(); }
onMounted(load);
</script>
<template>
  <div class="fv-page">
    <div class="fv-head"><div><div class="fv-title">课堂快评与负责学生</div><div class="fv-sub">教师快评只读回传 · InclusiveScope（负责学生 / 班级 / 学校租户隔离）</div></div>
      <div class="fv-row"><button class="fv-btn" :class="{ primary: tab === 'obs' }" data-testid="obs-tab-obs" @click="tab = 'obs'; load()">课堂快评</button><button class="fv-btn" :class="{ primary: tab === 'students' }" data-testid="obs-tab-students" @click="tab = 'students'; load()">负责学生配置</button></div>
    </div>
    <div v-if="tab === 'obs'" class="fv-card">
      <div class="fv-row" style="margin-bottom:10px"><input v-model="kw" class="fv-input" placeholder="编号 / 儿童姓名" data-testid="obs-keyword" /><select v-model="status" class="fv-select" data-testid="obs-status"><option value="">全部状态</option><option value="2">已提交</option><option value="3">已复核</option></select><button class="fv-btn primary" data-testid="obs-search" @click="loadObs">查询</button></div>
      <table class="fv-table" data-testid="obs-table"><thead><tr><th>编号</th><th>儿童</th><th>场景/标签</th><th>五项评分（专注/情绪/同伴/任务/规则）</th><th>观察员</th><th>状态</th><th>操作</th></tr></thead>
        <tbody><tr v-for="r in list" :key="r.id" data-testid="obs-row"><td>{{ r.obsNo }}</td><td>{{ r.childName }}<div class="fv-sub">{{ r.childNo }}</div></td><td>{{ r.scene }}</td><td>{{ r.scoreAttention }} / {{ r.scoreEmotion }} / {{ r.scorePeer }} / {{ r.scoreTask }} / {{ r.scoreRule }}</td><td>{{ r.observerName }}</td><td><span class="fv-tag" :class="r.status === '3' ? 'green' : 'amber'">{{ r.status === '3' ? '已复核' : '已提交' }}</span></td><td><button class="fv-btn" data-testid="obs-detail-btn" @click="openDetail(r.id)">详情</button></td></tr>
        <tr v-if="!list.length"><td colspan="7" class="fv-empty">暂无课堂快评</td></tr></tbody></table>
    </div>
    <div v-else>
      <div class="fv-card"><div class="fv-row"><input v-model="form.childId" class="fv-input" placeholder="儿童 ID" data-testid="assign-child" /><select v-model="form.teacherId" class="fv-select" data-testid="assign-teacher"><option value="">选择教师</option><option v-for="t in teachers" :key="t.userId" :value="String(t.userId)">{{ t.nickName }}（{{ t.roleKey }}）</option></select><input v-model="form.className" class="fv-input" placeholder="班级" data-testid="assign-class" /><button class="fv-btn primary" data-testid="assign-btn" @click="assign">分配负责学生</button></div></div>
      <div class="fv-card"><table class="fv-table" data-testid="student-table"><thead><tr><th>儿童</th><th>班级</th><th>教师</th><th>学校租户</th><th>操作</th></tr></thead><tbody><tr v-for="s in students" :key="s.id" data-testid="student-row"><td>{{ s.childName }}<div class="fv-sub">{{ s.childNo }}</div></td><td>{{ s.className }}</td><td>{{ s.teacherName }}</td><td>{{ s.schoolTenantId }}</td><td><button class="fv-btn danger" @click="remove(s.id)">移除</button></td></tr><tr v-if="!students.length"><td colspan="5" class="fv-empty">尚未配置负责学生</td></tr></tbody></table></div>
    </div>
    <div v-if="detail" class="fv-modal-mask" data-testid="obs-detail-modal"><div class="fv-modal"><h3>课堂快评详情 · {{ detail.obsNo }}</h3>
      <p>儿童：{{ detail.childName }}（{{ detail.childNo }}） · 场景：{{ detail.scene }} · 观察员：{{ detail.observerName }}</p>
      <p>五项：专注 {{ detail.scoreAttention }} / 情绪 {{ detail.scoreEmotion }} / 同伴 {{ detail.scorePeer }} / 任务 {{ detail.scoreTask }} / 规则 {{ detail.scoreRule }}</p>
      <p>备注：{{ detail.note || '-' }}</p>
      <div class="fv-card" style="background:#f8fafc"><b>只读镜像观察记录（data_source=5）</b><pre style="white-space:pre-wrap;font-size:12px">{{ JSON.stringify(detail.mirror, null, 2) }}</pre></div>
      <div class="fv-row"><input v-model="reviewText" class="fv-input" style="flex:1" placeholder="复核意见" data-testid="obs-review-comment" /><button class="fv-btn primary" data-testid="obs-review-submit" @click="review(detail.id)">复核通过</button><button class="fv-btn" @click="detail = null">关闭</button></div>
    </div></div>
  </div>
</template>
