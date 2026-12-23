<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { delData, getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusInclusiveRoom' });
const week = ref(new Date().toISOString().slice(0, 10)); const list = ref<any[]>([]);
const form = ref({ childId: '', planDate: new Date().toISOString().slice(0, 10), startTime: '09:00', endTime: '09:40', roomId: '资源教室', remark: '专注力小组训练' });
async function load() { try { list.value = await getData('/focus/inclusive/room/list', { weekStart: week.value }); } catch (e: any) { message.error(e.message); } }
function monday() { const d = new Date(); const day = (d.getDay() + 6) % 7; d.setDate(d.getDate() - day); week.value = d.toISOString().slice(0, 10); load(); }
async function save() { if (!form.value.childId) { message.warning('请填写儿童 ID'); return; } try { const r = await postData('/focus/inclusive/room/save', form.value); message.success('已排课：' + r.planDate + ' ' + r.startTime + '-' + r.endTime + '（仅课表，不绑定临床目标）'); await load(); } catch (e: any) { message.error(e.message); } }
async function remove(id: number) { await delData(`/focus/inclusive/room/${id}`); message.success('已删除'); await load(); }
onMounted(() => { monday(); });
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">资源教室排课</div><div class="fv-sub">复用 focus_schedule（resource_type=2 / is_pullout=1）· 周视图 · 课堂任务不绑定临床目标</div></div><div class="fv-row"><button class="fv-btn" @click="monday">本周</button><input v-model="week" type="date" class="fv-input" data-testid="room-week" @change="load" /><button class="fv-btn" data-testid="room-search" @click="load">查询</button></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.childId" class="fv-input" placeholder="儿童 ID" data-testid="room-child" /><input v-model="form.planDate" type="date" class="fv-input" data-testid="room-date" /><input v-model="form.startTime" type="time" class="fv-input" data-testid="room-start" /><input v-model="form.endTime" type="time" class="fv-input" data-testid="room-end" /><input v-model="form.roomId" class="fv-input" placeholder="教室/资源教室" data-testid="room-room" /><input v-model="form.remark" class="fv-input" placeholder="备注" /><button class="fv-btn primary" data-testid="room-save" @click="save">新增排课</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="room-table"><thead><tr><th>日期</th><th>时间</th><th>儿童</th><th>地点/资源教室</th><th>类型</th><th>备注</th><th>操作</th></tr></thead><tbody>
      <tr v-for="r in list" :key="r.id" data-testid="room-row"><td>{{ r.planDate }}</td><td>{{ r.startTime }}-{{ r.endTime }}</td><td>{{ r.childName }}</td><td>{{ r.place }} / {{ r.roomId }}</td><td><span class="fv-tag">抽离课 resource_type=2</span></td><td>{{ r.remark }}</td><td><button class="fv-btn danger" @click="remove(r.id)">删除</button></td></tr>
      <tr v-if="!list.length"><td colspan="7" class="fv-empty">本周暂无资源教室排课</td></tr></tbody></table></div>
  </div>
</template>
