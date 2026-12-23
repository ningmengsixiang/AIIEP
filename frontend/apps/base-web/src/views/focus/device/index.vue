<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusDeviceList' });
const list = ref<any[]>([]); const kw = ref(''); const status = ref('');
const form = ref({ name: '', deviceNo: '', deviceType: 'EYE', model: 'PICO 4 Ultra / 眼动模组', calibrateDate: new Date().toISOString().slice(0, 10), status: '1', remark: '2.0 样例设备' });
const stText: Record<string, string> = { '1': '启用', '0': '停用', '2': '维护' };
async function load() { try { list.value = await getData('/focus/device/list', { keyword: kw.value, status: status.value }); } catch (e: any) { message.error(e.message); } }
async function save() { if (!form.value.name) { message.warning('请填写设备名称'); return; } await postData('/focus/device/save', form.value); message.success('设备已保存'); form.value.name = ''; await load(); }
async function change(id: number, status: string) { await postData(`/focus/device/${id}/status/${status}`); message.success('设备状态已更新为' + stText[status]); await load(); }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">设备台账</div><div class="fv-sub">启用 / 停用 / 维护 · 2.1 真实设备接入说明：眼动采集设备与脑电报告上传均登记设备编号</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.name" class="fv-input" placeholder="设备名称" data-testid="device-name" /><input v-model="form.deviceNo" class="fv-input" placeholder="设备编号（留空自动生成）" data-testid="device-no" /><select v-model="form.deviceType" class="fv-select" data-testid="device-type"><option value="EYE">眼动仪</option><option value="EEG">脑电设备</option><option value="VR">VR 一体机</option></select><input v-model="form.model" class="fv-input" placeholder="型号" data-testid="device-model" /><button class="fv-btn primary" data-testid="device-save" @click="save">登记设备</button></div></div>
    <div class="fv-card"><div class="fv-row" style="margin-bottom:10px"><input v-model="kw" class="fv-input" placeholder="名称/编号" data-testid="device-keyword" /><select v-model="status" class="fv-select" data-testid="device-filter"><option value="">全部状态</option><option value="1">启用</option><option value="0">停用</option><option value="2">维护</option></select><button class="fv-btn" @click="load">查询</button></div>
      <table class="fv-table" data-testid="device-table"><thead><tr><th>编号</th><th>名称</th><th>类型</th><th>型号</th><th>校准日期</th><th>状态</th><th>操作</th></tr></thead><tbody>
        <tr v-for="d in list" :key="d.id" data-testid="device-row"><td>{{ d.deviceNo }}</td><td>{{ d.name }}</td><td>{{ d.deviceType }}</td><td>{{ d.model }}</td><td>{{ d.calibrateDate || '-' }}</td><td><span class="fv-tag" :class="d.status === '1' ? 'green' : d.status === '2' ? 'amber' : 'gray'">{{ stText[d.status] }}</span></td><td><button class="fv-btn ok" data-testid="device-enable" @click="change(d.id, '1')">启用</button> <button class="fv-btn danger" data-testid="device-disable" @click="change(d.id, '0')">停用</button> <button class="fv-btn" data-testid="device-maintain" @click="change(d.id, '2')">维护</button></td></tr>
        <tr v-if="!list.length"><td colspan="7" class="fv-empty">暂无设备</td></tr></tbody></table></div>
  </div>
</template>
