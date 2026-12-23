<script lang="ts" setup>
import { onMounted, ref } from 'vue';
import { message } from 'ant-design-vue';
import { delData, getData, postData } from '#/api/focus/baV2';
defineOptions({ name: 'FocusPlatformScreenModel' });
const list = ref<any[]>([]);
const form = ref({ versionNo: '', name: '', ageRangeMin: 6, ageRangeMax: 12, low: 0.2, mid: 0.4, high: 0.7, modelDesc: '' });
const stText: Record<string, string> = { '0': '草稿', '1': '已上线', '2': '已下线' };
async function load() { try { list.value = await getData('/focus/screen-model/list'); } catch (e: any) { message.error(e.message); } }
async function save() { try { await postData('/focus/screen-model/save', { versionNo: form.value.versionNo, name: form.value.name, ageRangeMin: form.value.ageRangeMin, ageRangeMax: form.value.ageRangeMax, threshold: { low: form.value.low, mid: form.value.mid, high: form.value.high }, modelDesc: form.value.modelDesc }); message.success('草稿版本已保存'); await load(); } catch (e: any) { message.error(e.message); } }
async function act(id: number, action: string, label: string) { try { await postData(`/focus/screen-model/${id}/${action}`); message.success(label); await load(); } catch (e: any) { message.error(e.message); } }
async function remove(id: number) { try { await delData(`/focus/screen-model/${id}`); message.success('已删除草稿'); await load(); } catch (e: any) { message.error(e.message); } }
onMounted(load);
</script>
<template>
  <div class="fv-page"><div class="fv-head"><div><div class="fv-title">筛查模型版本</div><div class="fv-sub">草稿 → 上线 → 下线 → 回滚 · 阈值三档单调递增（low&lt;mid&lt;high）· 被业务引用不可改/删（40934）· 当前版本切换写审计</div></div></div>
    <div class="fv-card"><div class="fv-row"><input v-model="form.versionNo" class="fv-input" placeholder="版本号 如 v2.1" data-testid="model-version" /><input v-model="form.name" class="fv-input" placeholder="名称" data-testid="model-name" /><label>低<input v-model.number="form.low" type="number" step="0.01" class="fv-input" style="width:80px" data-testid="model-low" /></label><label>中<input v-model.number="form.mid" type="number" step="0.01" class="fv-input" style="width:80px" data-testid="model-mid" /></label><label>高<input v-model.number="form.high" type="number" step="0.01" class="fv-input" style="width:80px" data-testid="model-high" /></label><button class="fv-btn primary" data-testid="model-save" @click="save">保存草稿</button></div></div>
    <div class="fv-card"><table class="fv-table" data-testid="model-table"><thead><tr><th>版本</th><th>名称</th><th>年龄段</th><th>阈值三档</th><th>状态</th><th>当前</th><th>操作</th></tr></thead><tbody>
      <tr v-for="v in list" :key="v.id" data-testid="model-row"><td>{{ v.versionNo }}</td><td>{{ v.name }}</td><td>{{ v.ageRangeMin }}-{{ v.ageRangeMax }} 岁</td><td>{{ v.thresholdJson }}</td><td><span class="fv-tag" :class="v.status === '1' ? 'green' : v.status === '2' ? 'gray' : 'amber'">{{ stText[v.status] }}</span></td><td><span v-if="v.isCurrent === '1'" class="fv-tag green">当前版本</span></td>
        <td><button v-if="v.status === '0'" class="fv-btn ok" data-testid="model-publish" @click="act(v.id, 'publish', '已上线并切换为当前版本')">上线</button><button v-if="v.status === '1'" class="fv-btn danger" data-testid="model-offline" @click="act(v.id, 'offline', '已下线')">下线</button><button v-if="v.status !== '0'" class="fv-btn" data-testid="model-rollback" @click="act(v.id, 'rollback', '已回滚为当前版本')">回滚为当前</button><button v-if="v.status === '0'" class="fv-btn danger" data-testid="model-delete" @click="remove(v.id)">删除</button></td></tr>
      <tr v-if="!list.length"><td colspan="7" class="fv-empty">暂无模型版本</td></tr></tbody></table></div>
  </div>
</template>
