<template>
  <div class="page">
    <van-nav-bar title="授权中心" left-arrow fixed placeholder @click-left="router.back()" />

    <div class="page-pad" style="padding-top: 12px">
      <van-notice-bar
        color="#12703C"
        background="#E8F9EF"
        left-icon="shield-o"
        :scrollable="false"
        wrapable
      >
        仅展示您已绑定儿童的机构间数据共享授权；撤回、续期与签字仅主监护人可操作，所有访问均留痕可查。
      </van-notice-bar>

      <van-tabs v-model:active="tab" color="#6725E8" title-active-color="#6725E8" style="margin-top: 8px">
        <van-tab title="全部" name="all" />
        <van-tab :title="`有效 (${counts.effective})`" name="1" />
        <van-tab :title="`已过期 (${counts.expired})`" name="3" />
        <van-tab :title="`已撤回 (${counts.revoked})`" name="2" />
      </van-tabs>

      <div v-if="loading && list.length === 0" class="empty-box">
        <van-loading size="22" color="#6725E8">加载中…</van-loading>
      </div>
      <div v-else-if="filtered.length === 0" class="empty-box">
        <van-icon name="shield-o" style="font-size: 44px; color: #898493" />
        <div style="margin-top: 8px">{{ list.length === 0 ? '暂无授权记录' : '该状态下暂无授权' }}</div>
        <div class="tiny" style="margin-top: 6px">机构向其他机构共享儿童数据时，需经主监护人授权</div>
      </div>

      <div
        v-for="g in filtered"
        :key="g.id"
        class="grant-card"
        :data-grant-id="g.id"
        :data-grant-no="g.grantNo"
        :data-grant-status="g.status"
      >
        <div class="grant-head">
          <div>
            <div class="grant-title">
              {{ g.childNameMask }} · {{ g.grantNo }}
              <span class="tag" :class="statusClass(g.status)" style="margin-left: 4px">{{ g.statusLabel }}</span>
            </div>
            <div class="tiny" style="margin-top: 4px">
              {{ g.fromTenantName }} → {{ g.toTenantName }}
            </div>
          </div>
          <span class="tag" :class="g.isPrimary ? 'tag-green' : 'tag-gray'">
            {{ g.isPrimary ? '主监护人' : '普通监护人' }}
          </span>
        </div>

        <div class="grant-row">
          <span class="grant-label">授权范围</span>
          <div class="scope-tags">
            <span v-for="label in g.scopeLabels" :key="label" class="tag tag-blue">{{ label }}</span>
          </div>
        </div>

        <div class="grant-row">
          <span class="grant-label">共享期限</span>
          <div class="tiny" style="line-height: 1.7">
            {{ formatDate(g.startTime) }} 至 {{ formatDate(g.expireAt) }}
            <span v-if="g.status === '1'">· 剩余 {{ g.remainingDays }} 天</span>
            <span v-if="g.shareDays">· 原始 {{ g.shareDays }} 天</span>
          </div>
        </div>

        <div class="grant-row">
          <span class="grant-label">接收确认</span>
          <div class="tiny">
            <span v-if="g.receiverConfirmed" style="color: #12703C">
              <van-icon name="passed" /> 接收机构已确认 {{ formatDate(g.receiverConfirmedAt) }}
            </span>
            <span v-else style="color: #6E5C00">待接收机构确认</span>
          </div>
        </div>

        <div class="grant-row">
          <span class="grant-label">续期记录</span>
          <div class="tiny">已续期 {{ g.renewCount || 0 }} 次{{ g.lastRenewAt ? ` · 最近 ${formatDate(g.lastRenewAt)}` : '' }}</div>
        </div>

        <div class="grant-row">
          <span class="grant-label">访问情况</span>
          <div class="tiny" style="flex: 1">
            累计访问 {{ g.accessCount || 0 }} 次
            <div v-if="g.recentAccesses && g.recentAccesses.length > 0" class="access-list">
              <div v-for="a in g.recentAccesses" :key="a.id" class="access-item">
                <span>{{ a.operatorMask }} 查看 {{ a.scopeLabel }}</span>
                <span style="color: #898493">{{ formatDate(a.accessTime) }}</span>
              </div>
            </div>
            <div v-else style=" margin-top: 4px;color: #898493">接收机构尚未访问</div>
          </div>
        </div>

        <div v-if="g.status === '2' && g.revokeReason" class="grant-row">
          <span class="grant-label">撤回原因</span>
          <div class="tiny">{{ g.revokeReason }}</div>
        </div>

        <div v-if="g.status === '1'" class="grant-actions">
          <template v-if="g.canOperate">
            <van-button size="small" type="primary" plain :disabled="g.renewMaxed" @click="openRenew(g)">
              {{ g.renewMaxed ? '已达 30 天上限' : '续期' }}
            </van-button>
            <van-button size="small" type="danger" plain @click="openRevoke(g)">撤回授权</van-button>
          </template>
          <div v-else class="tiny" style="color: #6E5C00">
            <van-icon name="info-o" /> 仅主监护人可执行撤回或续期
          </div>
        </div>
      </div>
    </div>

    <!-- 撤回授权 -->
    <van-popup v-model:show="showRevoke" round position="bottom">
      <div style="padding: 18px 18px calc(18px + env(safe-area-inset-bottom))">
        <div style=" margin-bottom: 8px;font-size: 18px; font-weight: 700">确认撤回授权？</div>
        <p class="tiny" style="margin: 0 0 12px; line-height: 1.8">
          撤回后，{{ revokeTarget?.toTenantName }} 将立即无法继续查看 {{ revokeTarget?.childNameMask }} 的
          {{ revokeTarget?.scopeLabels?.join('、') }}，相关评估引用同步失效，且不可恢复。
        </p>
        <van-field
          v-model="revokeReason"
          label="撤回原因（选填）"
          label-width="110"
          placeholder="例如：暂不需要共享"
          maxlength="200"
          style=" margin-bottom: 12px;border: 1px solid #EDE7F5; border-radius: 12px"
        />
        <van-checkbox v-model="revokeConfirm" icon-size="18px" checked-color="#D97757" style="margin-bottom: 14px">
          我已确认撤回授权，并知晓接收方将立即无法查看
        </van-checkbox>
        <div class="btn-row">
          <van-button plain @click="showRevoke = false">取消</van-button>
          <van-button type="danger" :disabled="!revokeConfirm" :loading="revoking" @click="doRevoke">
            确认撤回
          </van-button>
        </div>
      </div>
    </van-popup>

    <!-- 续期 -->
    <van-popup v-model:show="showRenew" round position="bottom">
      <div style="padding: 18px 18px calc(18px + env(safe-area-inset-bottom))">
        <div style=" margin-bottom: 8px;font-size: 18px; font-weight: 700">授权续期</div>
        <p class="tiny" style="margin: 0 0 12px; line-height: 1.8">
          授权总时长（含续期）最长 30 天。当前最多可续期
          <b>{{ renewTarget?.maxRenewDays || 0 }}</b> 天，当前到期日为 {{ formatDate(renewTarget?.expireAt) }}。
        </p>
        <van-field
          v-model.number="renewDays"
          type="digit"
          label="续期天数"
          label-width="90"
          :placeholder="`1 - ${renewTarget?.maxRenewDays || 1}`"
          maxlength="2"
          style=" margin-bottom: 12px;border: 1px solid #EDE7F5; border-radius: 12px"
        />
        <van-checkbox v-model="renewConfirm" icon-size="18px" checked-color="#6725E8" style="margin-bottom: 14px">
          我已确认续期，续期后授权到期时间将顺延
        </van-checkbox>
        <div class="btn-row">
          <van-button plain @click="showRenew = false">取消</van-button>
          <van-button
            type="primary"
            :disabled="!renewConfirm || !renewValid"
            :loading="renewing"
            @click="doRenew"
          >
            确认续期
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import { getGrantsApi, renewGrantApi, revokeGrantApi, type ParentGrant } from '#/api/parent';

const router = useRouter();

const list = ref<ParentGrant[]>([]);
const loading = ref(false);
const tab = ref('all');

const showRevoke = ref(false);
const revokeTarget = ref<ParentGrant | null>(null);
const revokeReason = ref('');
const revokeConfirm = ref(false);
const revoking = ref(false);

const showRenew = ref(false);
const renewTarget = ref<ParentGrant | null>(null);
const renewDays = ref<number>(1);
const renewConfirm = ref(false);
const renewing = ref(false);

const counts = computed(() => {
  const c = { effective: 0, expired: 0, revoked: 0 };
  for (const g of list.value) {
    if (g.status === '1') c.effective += 1;
    else if (g.status === '3') c.expired += 1;
    else if (g.status === '2') c.revoked += 1;
  }
  return c;
});

const filtered = computed(() => {
  if (tab.value === 'all') return list.value;
  return list.value.filter((g) => g.status === tab.value);
});

const renewValid = computed(() => {
  const max = renewTarget.value?.maxRenewDays || 0;
  const days = Number(renewDays.value);
  return Number.isInteger(days) && days >= 1 && days <= max;
});

onMounted(() => load());

async function load() {
  loading.value = true;
  try {
    list.value = await getGrantsApi();
  } catch (e: any) {
    showFailToast(e.message || '加载授权失败');
  } finally {
    loading.value = false;
  }
}

function statusClass(status: string) {
  if (status === '1') return 'tag-green';
  if (status === '2') return 'tag-gray';
  return 'tag-orange';
}

function formatDate(value?: string) {
  if (!value) return '—';
  return value.replace('T', ' ').slice(0, 16);
}

function openRevoke(g: ParentGrant) {
  revokeTarget.value = g;
  revokeReason.value = '';
  revokeConfirm.value = false;
  showRevoke.value = true;
}

async function doRevoke() {
  if (!revokeTarget.value || !revokeConfirm.value) {
    showFailToast('请先勾选确认');
    return;
  }
  revoking.value = true;
  try {
    await revokeGrantApi(revokeTarget.value.id, {
      confirm: true,
      reason: revokeReason.value.trim() || undefined,
    });
    showRevoke.value = false;
    showSuccessToast('授权已撤回');
    await load();
  } catch (e: any) {
    showFailToast(e.message || '撤回失败');
  } finally {
    revoking.value = false;
  }
}

function openRenew(g: ParentGrant) {
  if (g.renewMaxed || (g.maxRenewDays || 0) <= 0) {
    showFailToast('该授权已达 30 天上限，无法继续续期');
    return;
  }
  renewTarget.value = g;
  renewDays.value = Math.min(7, g.maxRenewDays);
  renewConfirm.value = false;
  showRenew.value = true;
}

async function doRenew() {
  if (!renewTarget.value || !renewConfirm.value) {
    showFailToast('请先勾选确认');
    return;
  }
  const days = Number(renewDays.value);
  if (!Number.isInteger(days) || days < 1 || days > (renewTarget.value.maxRenewDays || 0)) {
    showFailToast(`续期天数应在 1 - ${renewTarget.value.maxRenewDays} 天之间`);
    return;
  }
  renewing.value = true;
  try {
    await renewGrantApi(renewTarget.value.id, { confirm: true, additionalDays: days });
    showRenew.value = false;
    showSuccessToast(`已续期 ${days} 天`);
    await load();
  } catch (e: any) {
    showFailToast(e.message || '续期失败');
  } finally {
    renewing.value = false;
  }
}
</script>