<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';
import type { FocusDtxRxDetail, FocusDtxSession } from '#/api/focus/dtxRx';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { BaseStatusTag } from '@base/ui-kit';
import { Button, Checkbox, Input, InputNumber, message, Modal, Select, Spin, Textarea } from 'ant-design-vue';

import { getFocusChildListApi } from '#/api/focus/child';
import {
  completeFocusDtxRxApi,
  createFocusDtxRxApi,
  createFocusDtxPairCodeApi,
  getFocusDtxRxDetailApi,
  getFocusDtxSessionListApi,
  startFocusDtxRxApi,
  stopFocusDtxRxApi,
  updateFocusDtxRxApi,
} from '#/api/focus/dtxRx';
import { getFocusDtxSceneListApi } from '#/api/focus/dtxScene';
import { getFocusPlanDetailApi, getFocusPlanListApi } from '#/api/focus/plan';

defineOptions({ name: 'FocusDtxRxDetail' });

const route = useRoute();
const router = useRouter();
const routeId = computed(() => String(route.params.id ?? ''));
const isNew = computed(() => !routeId.value || routeId.value === 'new' || !/^\d+$/.test(routeId.value));

const STATUS_LABEL: Record<string, string> = { '0': '草稿', '1': '执行中', '2': '已完成', '3': '已停用' };
const STATUS_TONE: Record<string, BaseTone> = { '0': 'amber', '1': 'blue', '2': 'green', '3': 'red' };
const DEVICE_LABEL: Record<string, string> = { '1': '桌面', '2': 'PICO WebXR', '3': '平板' };

const loading = ref(false);
const saving = ref(false);
const detail = ref<FocusDtxRxDetail | null>(null);
const children = ref<any[]>([]);
const plans = ref<any[]>([]);
const goals = ref<any[]>([]);
const scenes = ref<any[]>([]);
const sessions = ref<FocusDtxSession[]>([]);
const stopOpen = ref(false);
const stopReason = ref('');
const pairOpen = ref(false);
const pairInfo = ref<any>(null);

const form = reactive({
  childId: undefined as any,
  iepPlanId: undefined as any,
  goalIds: [] as any[],
  sceneIds: [] as any[],
  frequencyPerWeek: 3,
  durationLimitMin: 15,
  cycleStart: '',
  cycleEnd: '',
});

const editable = computed(() => isNew.value || detail.value?.status === '0');
const planLabel = computed(() => {
  const p = plans.value.find((x) => String(x.id) === String(form.iepPlanId));
  return p ? `${p.planNo || ''} · v${p.versionNo ?? '-'} · ${p.statusLabel || p.status || ''}` : '请选择已生效的 IEP 计划';
});

function today(offsetDays = 0) {
  const d = new Date(Date.now() + offsetDays * 86400000);
  return d.toISOString().slice(0, 10);
}

function goList() {
  router.push('/dtx/rx');
}

async function loadChildren() {
  try {
    const res = await getFocusChildListApi({ currentPage: 1, pageSize: 200 }, {});
    children.value = res.items ?? [];
  } catch {
    children.value = [];
  }
}

async function loadPlans() {
  if (!form.childId) {
    plans.value = [];
    goals.value = [];
    return;
  }
  const res = await getFocusPlanListApi({ currentPage: 1, pageSize: 50 }, { childId: form.childId });
  plans.value = (res.items ?? []).filter((p: any) => ['3', '4'].includes(String(p.status)));
  if (form.iepPlanId && !plans.value.some((p: any) => String(p.id) === String(form.iepPlanId))) {
    form.iepPlanId = undefined;
    goals.value = [];
  }
}

async function loadPlanGoals() {
  goals.value = [];
  if (!form.iepPlanId) return;
  const d: any = await getFocusPlanDetailApi(form.iepPlanId);
  goals.value = (d?.goals ?? []).filter((g: any) => String(g.goalType) === '2' && !['6'].includes(String(g.status)));
  form.goalIds = form.goalIds.filter((id) => goals.value.some((g: any) => String(g.id) === String(id)));
}

async function loadScenes() {
  const res = await getFocusDtxSceneListApi({ currentPage: 1, pageSize: 200 }, { status: '2' });
  scenes.value = res.items ?? [];
}

async function loadSessions() {
  if (isNew.value) return;
  const res = await getFocusDtxSessionListApi({ currentPage: 1, pageSize: 100 }, { rxId: routeId.value });
  sessions.value = res.items ?? [];
}

async function loadDetail() {
  if (isNew.value) return;
  loading.value = true;
  try {
    const d = await getFocusDtxRxDetailApi(routeId.value);
    detail.value = d;
    form.childId = d.childId;
    form.iepPlanId = d.iepPlanId;
    form.goalIds = (d.goals ?? []).map((g: any) => String(g.id));
    form.sceneIds = (d.scenes ?? []).map((s: any) => String(s.sceneId));
    form.frequencyPerWeek = d.frequencyPerWeek ?? 3;
    form.durationLimitMin = d.durationLimitMin ?? 15;
    form.cycleStart = d.cycleStart ?? '';
    form.cycleEnd = d.cycleEnd ?? '';
    await loadPlans();
    if (d.iepPlanId) await loadPlanGoals();
    await loadSessions();
  } catch (e: any) {
    message.error(e?.message || '加载处方失败');
  } finally {
    loading.value = false;
  }
}

async function onChildChange() {
  form.iepPlanId = undefined;
  form.goalIds = [];
  await loadPlans();
}

async function onPlanChange() {
  form.goalIds = [];
  await loadPlanGoals();
}

function toggle(list: any[], id: any, checked: boolean) {
  const s = String(id);
  if (checked) {
    if (!list.some((x) => String(x) === s)) list.push(id);
  } else {
    const i = list.findIndex((x) => String(x) === s);
    if (i >= 0) list.splice(i, 1);
  }
}

function buildPayload() {
  if (!form.childId) throw new Error('请选择儿童');
  if (!form.iepPlanId) throw new Error('请选择已生效的 IEP 计划');
  if (!form.goalIds.length) throw new Error('请至少勾选一个短期目标');
  if (!form.sceneIds.length) throw new Error('请至少勾选一个上架场景');
  if (!form.frequencyPerWeek || form.frequencyPerWeek < 1 || form.frequencyPerWeek > 14) throw new Error('频次应在 1-14 次/周');
  if (!form.durationLimitMin || form.durationLimitMin < 1 || form.durationLimitMin > 30) throw new Error('单次上限不能超过 30 分钟');
  if (!form.cycleStart || !form.cycleEnd) throw new Error('请填写训练周期');
  if (form.cycleStart > form.cycleEnd) throw new Error('周期结束日期不能早于开始日期');
  return {
    childId: form.childId,
    iepPlanId: form.iepPlanId,
    goalIds: form.goalIds,
    frequencyPerWeek: form.frequencyPerWeek,
    durationLimitMin: form.durationLimitMin,
    cycleStart: form.cycleStart,
    cycleEnd: form.cycleEnd,
    scenes: form.sceneIds.map((sid: any, idx: number) => ({
      sceneId: sid,
      targetGoalId: form.goalIds[Math.min(idx, form.goalIds.length - 1)],
      sortOrder: idx + 1,
      paramsJson: { difficulty: 'adaptive', sensitivity: 'v1' },
    })),
  };
}

async function saveDraft() {
  let payload: any;
  try {
    payload = buildPayload();
  } catch (e: any) {
    message.warning(e.message);
    return null;
  }
  saving.value = true;
  try {
    const saved = isNew.value
      ? await createFocusDtxRxApi(payload)
      : await updateFocusDtxRxApi(routeId.value, payload);
    message.success(isNew.value ? '处方草稿已保存' : '处方草稿已更新');
    if (isNew.value && saved?.id) {
      await router.replace(`/dtx/rx-detail/${saved.id}`);
      await loadDetailAfterRoute();
    } else {
      await loadDetail();
    }
    return saved;
  } catch (e: any) {
    message.error(e?.message || '保存失败');
    return null;
  } finally {
    saving.value = false;
  }
}

async function loadDetailAfterRoute() {
  // 等待路由参数生效
  await new Promise((r) => setTimeout(r, 80));
  await loadDetail();
}

async function doStart() {
  if (!detail.value?.id) return;
  try {
    await startFocusDtxRxApi(detail.value.id);
    message.success('处方已开始执行');
    await loadDetail();
  } catch (e: any) {
    message.error(e?.message || '开始失败');
  }
}

function openStop() {
  stopReason.value = '';
  stopOpen.value = true;
}

async function doStop() {
  if (!detail.value?.id) return;
  if (!stopReason.value.trim()) {
    message.warning('请填写停用原因');
    return;
  }
  try {
    await stopFocusDtxRxApi(detail.value.id, stopReason.value.trim());
    stopOpen.value = false;
    message.success('处方已停用');
    await loadDetail();
  } catch (e: any) {
    message.error(e?.message || '停用失败');
  }
}

async function doComplete() {
  if (!detail.value?.id) return;
  try {
    await completeFocusDtxRxApi(detail.value.id);
    message.success('处方已完成');
    await loadDetail();
  } catch (e: any) {
    message.error(e?.message || '完成失败');
  }
}

async function openPairCode() {
  if (!detail.value?.id) return;
  try {
    pairInfo.value = await createFocusDtxPairCodeApi(detail.value.id);
    pairOpen.value = true;
  } catch (e: any) {
    message.error(e?.message || '生成配对码失败');
  }
}

async function copyPair() {
  if (!pairInfo.value?.pairCode) return;
  try {
    await navigator.clipboard.writeText(pairInfo.value.pairCode);
    message.success('配对码已复制');
  } catch {
    message.info(`配对码：${pairInfo.value.pairCode}`);
  }
}

onMounted(async () => {
  if (!isNew.value) {
    form.cycleStart = today();
    form.cycleEnd = today(28);
  } else {
    form.cycleStart = today();
    form.cycleEnd = today(28);
  }
  await Promise.all([loadChildren(), loadScenes()]);
  await loadDetail();
});
</script>

<template>
  <Spin :spinning="loading">
    <div class="min-h-full bg-gray-50 p-4" data-testid="dtx-rx-detail-page">
      <div class="mb-3 flex items-center justify-between rounded bg-white p-4">
        <div>
          <div class="flex items-center gap-2">
            <Button size="small" data-testid="dtx-rx-back" @click="goList">返回列表</Button>
            <span class="text-base font-semibold" data-testid="dtx-rx-title">
              {{ isNew ? '新建数字疗法处方' : `处方 ${detail?.rxNo || ''}` }}
            </span>
            <BaseStatusTag
              v-if="detail?.status"
              data-testid="dtx-rx-status"
              :text="detail.statusLabel || STATUS_LABEL[detail.status] || '-'"
              :tone="STATUS_TONE[detail.status] || 'blue'"
            />
          </div>
          <div class="mt-1 text-xs text-gray-500">IEP 生效短期目标 · 场景多选 · 频次 / 单次上限≤30分钟 · 周期</div>
        </div>
        <div class="flex gap-2">
          <template v-if="editable">
            <Button type="primary" :loading="saving" data-testid="dtx-rx-save" @click="saveDraft">保存草稿</Button>
            <Button v-if="detail?.status === '0'" data-testid="dtx-rx-start" @click="doStart">开始执行</Button>
          </template>
          <template v-if="!isNew && detail?.status === '1'">
            <Button type="primary" data-testid="dtx-rx-pair" @click="openPairCode">生成配对码</Button>
            <Button data-testid="dtx-rx-complete" @click="doComplete">完成处方</Button>
            <Button danger data-testid="dtx-rx-stop" @click="openStop">停用</Button>
          </template>
          <span v-if="detail?.status === '2'" class="text-xs text-green-600">已完成</span>
          <span v-if="detail?.status === '3'" class="text-xs text-red-500">已停用：{{ detail.stopReason || '-' }}</span>
        </div>
      </div>

      <div class="grid grid-cols-3 gap-4">
        <div class="col-span-2 rounded bg-white p-4">
          <div class="mb-3 font-medium">开方信息</div>
          <div class="grid grid-cols-2 gap-3">
            <div>
              <div class="mb-1 text-xs text-gray-500">儿童</div>
              <Select
                v-model:value="form.childId"
                class="w-full"
                :disabled="!editable"
                :options="children.map((c) => ({ label: `${c.name}（${c.childNo || c.id}）`, value: c.id }))"
                placeholder="请选择儿童"
                data-testid="dtx-rx-child"
                show-search
                option-filter-prop="label"
                @change="onChildChange"
              />
            </div>
            <div>
              <div class="mb-1 text-xs text-gray-500">已生效 IEP 计划</div>
              <Select
                v-model:value="form.iepPlanId"
                class="w-full"
                :disabled="!editable || !form.childId"
                :options="plans.map((p) => ({ label: `${p.planNo || p.id} · v${p.versionNo ?? '-'} · ${p.periodStartDate || p.cycleStart || ''}`, value: p.id }))"
                placeholder="请选择已生效计划"
                data-testid="dtx-rx-plan"
                @change="onPlanChange"
              />
              <div class="mt-1 text-xs text-gray-400">{{ planLabel }}</div>
            </div>
            <div class="col-span-2">
              <div class="mb-1 text-xs text-gray-500">短期目标（多选，必须来自所选 IEP 计划）</div>
              <div class="min-h-10 rounded border border-gray-200 p-2" data-testid="dtx-rx-goals">
                <span v-if="!goals.length" class="text-xs text-gray-400">{{ form.iepPlanId ? '该计划暂无可选短期目标' : '请先选择 IEP 计划' }}</span>
                <div v-for="g in goals" :key="g.id" class="mb-1">
                  <Checkbox
                    :checked="form.goalIds.some((x) => String(x) === String(g.id))"
                    :disabled="!editable"
                    :data-testid="`dtx-rx-goal-${g.id}`"
                    @change="(e: any) => toggle(form.goalIds, g.id, e.target.checked)"
                  >
                    {{ g.goalNo || '' }} {{ g.goalDesc }}
                  </Checkbox>
                </div>
              </div>
            </div>
            <div>
              <div class="mb-1 text-xs text-gray-500">频次（次/周）</div>
              <InputNumber v-model:value="form.frequencyPerWeek" :min="1" :max="14" :disabled="!editable" class="w-full" data-testid="dtx-rx-frequency" />
            </div>
            <div>
              <div class="mb-1 text-xs text-gray-500">单次上限（分钟，≤30）</div>
              <InputNumber v-model:value="form.durationLimitMin" :min="1" :max="30" :disabled="!editable" class="w-full" data-testid="dtx-rx-duration" />
            </div>
            <div>
              <div class="mb-1 text-xs text-gray-500">周期开始</div>
              <Input v-model:value="form.cycleStart" type="date" :disabled="!editable" data-testid="dtx-rx-cycle-start" />
            </div>
            <div>
              <div class="mb-1 text-xs text-gray-500">周期结束</div>
              <Input v-model:value="form.cycleEnd" type="date" :disabled="!editable" data-testid="dtx-rx-cycle-end" />
            </div>
            <div class="col-span-2">
              <div class="mb-1 text-xs text-gray-500">上架场景（多选）</div>
              <div class="grid grid-cols-2 gap-2 rounded border border-gray-200 p-2" data-testid="dtx-rx-scenes">
                <span v-if="!scenes.length" class="text-xs text-gray-400">暂无已上架场景</span>
                <div v-for="s in scenes" :key="s.id" class="flex items-start gap-1">
                  <Checkbox
                    :checked="form.sceneIds.some((x) => String(x) === String(s.id))"
                    :disabled="!editable"
                    :data-testid="`dtx-rx-scene-${s.id}`"
                    @change="(e: any) => toggle(form.sceneIds, s.id, e.target.checked)"
                  >
                    <span>{{ s.name }}</span>
                    <span class="ml-1 text-xs text-gray-400">{{ s.sceneCode }} · v{{ s.versionNo }} · {{ s.durationMin }}分钟</span>
                  </Checkbox>
                </div>
              </div>
            </div>
          </div>
          <div v-if="!editable" class="mt-3 rounded bg-gray-50 p-2 text-xs text-gray-500">
            当前状态不可编辑；仅草稿可修改开方内容。
          </div>
        </div>

        <div class="rounded bg-white p-4">
          <div class="mb-3 font-medium">处方摘要</div>
          <div class="space-y-2 text-sm">
            <div><span class="text-gray-500">儿童：</span>{{ detail?.childName || children.find((c) => String(c.id) === String(form.childId))?.name || '-' }}</div>
            <div><span class="text-gray-500">开方人：</span>{{ detail?.prescriberName || '当前登录医师' }}</div>
            <div><span class="text-gray-500">IEP 版本：</span>{{ detail?.iepVersion ? `v${detail.iepVersion}` : '-' }}</div>
            <div><span class="text-gray-500">频次：</span>{{ form.frequencyPerWeek }} 次/周</div>
            <div><span class="text-gray-500">单次上限：</span>{{ form.durationLimitMin }} 分钟</div>
            <div><span class="text-gray-500">周期：</span>{{ form.cycleStart }} ~ {{ form.cycleEnd }}</div>
            <div><span class="text-gray-500">已选目标：</span>{{ form.goalIds.length }} 个</div>
            <div><span class="text-gray-500">已选场景：</span>{{ form.sceneIds.length }} 个</div>
          </div>
          <div v-if="detail?.status === '1'" class="mt-4 rounded bg-blue-50 p-3 text-xs text-blue-700">
            处方执行中：点击“生成配对码”让儿童端在 10 分钟内输入 6 位配对码，即可进入 2 小时会话。
          </div>
        </div>
      </div>

      <div v-if="!isNew" class="mt-4 rounded bg-white p-4">
        <div class="mb-3 font-medium">训练场次记录（{{ sessions.length }}）</div>
        <table class="w-full text-sm" data-testid="dtx-rx-sessions">
          <thead class="bg-gray-50 text-left text-xs text-gray-500">
            <tr>
              <th class="p-2">场次ID</th>
              <th class="p-2">场景</th>
              <th class="p-2">开始时间</th>
              <th class="p-2">结束时间</th>
              <th class="p-2">时长/上限</th>
              <th class="p-2">完成度</th>
              <th class="p-2">轮次</th>
              <th class="p-2">结束原因</th>
              <th class="p-2">设备</th>
            </tr>
          </thead>
          <tbody>
            <tr v-for="s in sessions" :key="s.id" class="border-t border-gray-100">
              <td class="p-2 text-xs">{{ s.sessionId }}</td>
              <td class="p-2">{{ s.sceneName }}</td>
              <td class="p-2 text-xs">{{ s.startedAt }}</td>
              <td class="p-2 text-xs">{{ s.endedAt || '-' }}</td>
              <td class="p-2">{{ s.durationSec }}s / {{ s.durationLimitSnapshot }}s
                <BaseStatusTag v-if="s.truncated" text="已截断" tone="amber" />
              </td>
              <td class="p-2">{{ s.completionRate }}%</td>
              <td class="p-2">{{ s.interactionRounds }}</td>
              <td class="p-2">{{ s.endReasonLabel || '-' }}</td>
              <td class="p-2">{{ DEVICE_LABEL[s.deviceMode || ''] || s.deviceMode }}</td>
            </tr>
            <tr v-if="!sessions.length">
              <td colspan="9" class="p-4 text-center text-xs text-gray-400">暂无场次记录</td>
            </tr>
          </tbody>
        </table>
      </div>
    </div>

    <Modal v-model:open="stopOpen" title="停用处方" ok-text="确认停用" @ok="doStop">
      <div class="mb-1 text-xs text-gray-500">停用原因（必填）</div>
      <Textarea v-model:value="stopReason" :rows="3" data-testid="dtx-rx-stop-reason" placeholder="请填写停用原因" />
    </Modal>

    <Modal v-model:open="pairOpen" title="儿童端配对码" :footer="null" :width="420">
      <div class="py-2 text-center" data-testid="dtx-rx-pair-modal">
        <div class="text-xs text-gray-500">请让儿童端在 10 分钟内输入该 6 位配对码</div>
        <div class="my-3 text-4xl font-bold tracking-widest text-blue-600" data-testid="dtx-rx-pair-code">{{ pairInfo?.pairCode }}</div>
        <div class="text-xs text-gray-500">{{ pairInfo?.expireSeconds }} 秒内有效 · 仅可使用一次</div>
        <div class="mt-3">
          <Button type="primary" @click="copyPair">复制配对码</Button>
        </div>
      </div>
    </Modal>
  </Spin>
</template>
