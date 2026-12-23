<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { delData, getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusCollab' });
const teams = ref<any[]>([]); const cur = ref<any>(null);
const createForm = ref({ childId: '', name: '五维协同团队' }); const memberForm = ref({ roleDim: 'TEACHER', memberIdRef: '', tenantId: '' });
const taskForm = ref({ title: '', assigneeMemberId: '', dueDate: '', description: '' }); const meetForm = ref({ meetingAt: '', form: '线上', minutes: '', nextFollow: '' });
async function load() { try { teams.value = await getData('/focus/collab/team/list'); } catch (e: any) { message.error(e.message); } }
async function open(id: number) { try { cur.value = await getData(`/focus/collab/team/${id}`); } catch (e: any) { message.error(e.message); } }
async function create() { if (!createForm.value.childId) { message.warning('请填写儿童 ID'); return; } try { const t = await postData('/focus/collab/team/create', createForm.value); message.success('协同团队已创建（同童同期仅 1 个进行中）'); await load(); await open(t.id); } catch (e: any) { message.error(e.message); } }
async function addMember() { try { await postData(`/focus/collab/team/${cur.value.id}/member`, memberForm.value); message.success('成员已加入'); await open(cur.value.id); } catch (e: any) { message.error(e.message); } }
async function removeMember(mid: number) { await delData(`/focus/collab/team/${cur.value.id}/member/${mid}`); message.success('已移除成员（留痕）'); await open(cur.value.id); }
async function addTask() { try { await postData(`/focus/collab/team/${cur.value.id}/task`, taskForm.value); await open(cur.value.id); } catch (e: any) { message.error(e.message); } }
async function taskStatus(id: number, status: string) { await postData(`/focus/collab/task/${id}/status/${status}`); await open(cur.value.id); }
async function addMeeting() { await postData(`/focus/collab/team/${cur.value.id}/meeting`, meetForm.value); message.success('会议纪要已保存（不可修改）'); await open(cur.value.id); }
async function dissolve() { await postData(`/focus/collab/team/${cur.value.id}/dissolve`, { reason: '服务周期结束' }); message.success('已解散（留痕）'); await load(); await open(cur.value.id); }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">五维协同工作台</div><div class="fv-sub">成员可见 · 同童同期 1 个进行中 · 跨租户成员需共享授权 · 移除成员/解散留痕</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="createForm.childId" class="fv-input" placeholder="儿童 ID" data-testid="collab-child" /><input v-model="createForm.name" class="fv-input" placeholder="团队名称" data-testid="collab-name" /><button class="fv-btn primary" data-testid="collab-create" @click="create">创建协同团队</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="collab-table"><thead><tr><th>团队</th><th>儿童</th><th>成员数</th><th>状态</th><th>操作</th></tr></thead><tbody>
      <tr v-for="t in teams" :key="t.id" data-testid="collab-row"><td>{{ t.name }}</td><td>{{ t.childName }}</td><td>{{ t.memberCount }}</td><td><span class="fv-tag" :class="t.status === '1' ? 'green' : 'gray'">{{ t.status === '1' ? '进行中' : '已解散' }}</span></td><td><button class="fv-btn primary" data-testid="collab-open" @click="open(t.id)">进入工作台</button></td></tr>
      <tr v-if="!teams.length"><td colspan="5" class="fv-empty">暂无协同团队</td></tr></tbody></table></div>
    <div v-if="cur" class="fv-card" data-testid="collab-detail">
      <div class="fv-head"><div class="fv-title" style="font-size:15px">{{ cur.name }} · 成员可见工作台</div><div class="fv-row"><button v-if="cur.status === '1'" class="fv-btn danger" data-testid="collab-dissolve" @click="dissolve">解散团队</button><button class="fv-btn" data-testid="collab-close" @click="cur = null">收起</button></div></div>
      <h4>成员（{{ cur.members?.length || 0 }}）</h4>
      <table class="fv-table"><thead><tr><th>维度</th><th>成员引用</th><th>类型</th><th>租户</th><th>操作</th></tr></thead><tbody><tr v-for="m in cur.members" :key="m.id" data-testid="collab-member-row"><td>{{ m.roleDim }}</td><td>{{ m.memberIdRef }}</td><td>{{ m.memberType }}</td><td>{{ m.tenantId }}</td><td><button v-if="cur.status === '1' && !m.leaveAt" class="fv-btn danger" @click="removeMember(m.id)">移除</button></td></tr></tbody></table>
      <div v-if="cur.status === '1'" class="fv-row" style="margin:8px 0"><input v-model="memberForm.roleDim" class="fv-input" placeholder="维度 TEACHER/PARENT/DOCTOR" data-testid="member-role" /><input v-model="memberForm.memberIdRef" class="fv-input" placeholder="成员 ID / 手机号" data-testid="member-ref" /><input v-model="memberForm.tenantId" class="fv-input" placeholder="成员租户（跨租户需授权）" data-testid="member-tenant" /><button class="fv-btn" data-testid="member-add" @click="addMember">加成员</button></div>
      <h4>协同任务</h4>
      <div v-if="cur.status === '1'" class="fv-row" style="margin-bottom:6px"><input v-model="taskForm.title" class="fv-input" placeholder="任务标题" data-testid="task-title" /><input v-model="taskForm.assigneeMemberId" class="fv-input" placeholder="负责人成员 ID" data-testid="task-assignee" /><input v-model="taskForm.description" class="fv-input" placeholder="说明" data-testid="task-desc" /><button class="fv-btn" data-testid="task-add" @click="addTask">新增任务</button></div>
      <table class="fv-table"><thead><tr><th>任务</th><th>负责人成员</th><th>状态</th><th>操作</th></tr></thead><tbody><tr v-for="t in cur.tasks" :key="t.id" data-testid="collab-task-row"><td>{{ t.title }}<div class="fv-sub">{{ t.description }}</div></td><td>{{ t.assigneeMemberId || '-' }}</td><td><span class="fv-tag" :class="t.status === '1' ? 'green' : t.status === '2' ? 'gray' : 'amber'">{{ t.status === '1' ? '已完成' : t.status === '2' ? '已取消' : '待处理' }}</span></td><td><button v-if="t.status === '0'" class="fv-btn ok" data-testid="task-done" @click="taskStatus(t.id, '1')">完成</button> <button v-if="t.status === '0'" class="fv-btn" @click="taskStatus(t.id, '2')">取消</button></td></tr><tr v-if="!(cur.tasks || []).length"><td colspan="4" class="fv-empty">暂无任务</td></tr></tbody></table>
      <h4>协同会议</h4>
      <div v-if="cur.status === '1'" class="fv-row" style="margin-bottom:6px"><input v-model="meetForm.meetingAt" type="datetime-local" class="fv-input" data-testid="meet-time" /><input v-model="meetForm.minutes" class="fv-input" placeholder="会议纪要" style="flex:1" data-testid="meet-minutes" /><input v-model="meetForm.nextFollow" class="fv-input" placeholder="下一步跟进" data-testid="meet-next" /><button class="fv-btn" data-testid="meet-add" @click="addMeeting">记录会议</button></div>
      <table class="fv-table"><thead><tr><th>时间</th><th>形式</th><th>纪要</th><th>下一步</th></tr></thead><tbody><tr v-for="m in cur.meetings" :key="m.id" data-testid="collab-meeting-row"><td>{{ m.meetingAt }}</td><td>{{ m.form }}</td><td>{{ m.minutes }}</td><td>{{ m.nextFollow }}</td></tr><tr v-if="!(cur.meetings || []).length"><td colspan="4" class="fv-empty">暂无会议</td></tr></tbody></table>
    </div>
  </div>
</template>
