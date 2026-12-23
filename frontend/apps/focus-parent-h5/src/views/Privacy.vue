<template>
  <div class="page">
    <van-nav-bar title="隐私与账号" left-arrow fixed placeholder @click-left="router.back()" />

    <div class="page-pad" style="padding-top: 14px">
      <van-notice-bar
        v-if="first && !profile?.privacyAgreed"
        color="#12703C"
        background="#E8F9EF"
        left-icon="info-o"
        :scrollable="false"
        wrapable
      >
        首次登录请阅读并同意《隐私政策》与《个人信息收集清单》，完成后才能继续使用家长端。
      </van-notice-bar>

      <div class="card" style="margin-top: 12px">
        <div class="section-title" style="margin-top: 0">
          <span>隐私政策与个人信息收集清单</span>
          <span class="tag tag-green">{{ profile?.privacyPolicyVersion || 'v2.0-2026-12' }}</span>
        </div>
        <PrivacyContent :version="profile?.privacyPolicyVersion || 'v2.0-2026-12'" />
        <div v-if="profile?.privacyAgreed" class="tiny" style="margin-top: 12px">
          <van-icon name="passed" color="#6725E8" />
          您已于 {{ formatTime(profile?.privacyAgreedAt) }} 同意本政策
        </div>
      </div>

      <div v-if="!profile?.privacyAgreed" class="agree-bar">
        <van-checkbox v-model="agreed" icon-size="18px" checked-color="#6725E8" style="margin-bottom: 10px">
          我已阅读并同意上述隐私政策与个人信息收集清单
        </van-checkbox>
        <van-button type="primary" block :loading="agreeing" @click="onAgree">同意并继续</van-button>
      </div>

      <template v-else>
        <div class="section-title">账号与数据</div>
        <div class="card">
          <div class="tiny" style="line-height: 1.8">
            <p style="margin: 0 0 6px">
              <b>账号手机号：</b>{{ profile?.phoneMask }}
            </p>
            <p style="margin: 0 0 6px">
              <b>当前身份：</b>{{ profile?.primaryGuardian ? '主监护人' : '普通监护人' }}
            </p>
            <p style="margin: 0">
              <b>已绑定儿童：</b>{{ store.children.length }} 名
            </p>
          </div>
          <van-divider />
          <div class="tiny" style="line-height: 1.8">
            如需解绑儿童、设置主监护人，请前往「绑定儿童」；如需查看或撤回机构共享授权，请前往「授权中心」。
          </div>
          <div class="btn-row" style="margin-top: 12px">
            <van-button size="small" plain type="primary" @click="router.push('/bind')">绑定与儿童管理</van-button>
            <van-button size="small" plain type="primary" @click="router.push('/me/grants')">授权中心</van-button>
          </div>
        </div>

        <div class="section-title">注销账号</div>
        <div class="card">
          <p class="tiny" style="margin: 0 0 10px; line-height: 1.8">
            注销申请仅可由主监护人发起。提交后账号将立即停止登录与消息推送，全部有效绑定将被解除；
            历史打卡、观察与授权审计记录按法规要求保留。注销操作不可恢复。
          </p>
          <van-button block plain type="danger" @click="openClose">申请注销账号</van-button>
        </div>
      </template>
    </div>

    <van-popup v-model:show="showClose" round position="bottom">
      <div style="padding: 18px 18px calc(18px + env(safe-area-inset-bottom))">
        <div style=" margin-bottom: 12px;font-size: 18px; font-weight: 700">确认注销家长账号？</div>
        <div class="tiny" style=" margin-bottom: 12px;line-height: 1.8">
          <p style="margin: 0 0 6px">· 您将无法再登录家长端，且无法恢复本账号；</p>
          <p style="margin: 0 0 6px">· 您与 {{ store.children.length }} 名儿童的有效绑定将全部解除；</p>
          <p style="margin: 0">· 其他监护人不受影响；如存在其他监护人，将顺位成为主监护人。</p>
        </div>
        <van-field
          v-model="closeReason"
          label="注销原因（选填）"
          label-width="110"
          placeholder="例如：不再使用"
          maxlength="200"
          style=" margin-bottom: 12px;border: 1px solid #EDE7F5; border-radius: 12px"
        />
        <van-checkbox v-model="confirmClose" icon-size="18px" checked-color="#D97757" style="margin-bottom: 14px">
          我已阅读并知晓注销后不可恢复，确认注销
        </van-checkbox>
        <div class="btn-row">
          <van-button plain @click="showClose = false">取消</van-button>
          <van-button type="danger" :disabled="!confirmClose" :loading="closing" @click="onCloseAccount">
            确认注销
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showSuccessToast } from 'vant';

import { agreePrivacyApi, closeAccountApi } from '#/api/parent';
import PrivacyContent from '#/components/PrivacyContent.vue';
import { useParentStore } from '#/stores/parent';

const route = useRoute();
const router = useRouter();
const store = useParentStore();

const agreed = ref(false);
const agreeing = ref(false);
const showClose = ref(false);
const confirmClose = ref(false);
const closeReason = ref('');
const closing = ref(false);

const profile = computed(() => store.profile);
const first = computed(() => route.query.first === '1');

function formatTime(value?: string) {
  if (!value) return '';
  return value.replace('T', ' ').slice(0, 19);
}

async function onAgree() {
  if (!agreed.value) {
    showFailToast('请先勾选同意隐私政策');
    return;
  }
  agreeing.value = true;
  try {
    await agreePrivacyApi();
    await store.fetchProfile();
    await store.fetchChildren();
    store.sessionLoaded = true;
    showSuccessToast('已完成隐私确认');
    if (store.children.length === 0) {
      await router.replace('/bind');
    } else {
      await router.replace('/home');
    }
  } catch (e: any) {
    showFailToast(e.message || '操作失败，请重试');
  } finally {
    agreeing.value = false;
  }
}

function openClose() {
  if (!profile.value?.primaryGuardian) {
    showFailToast('仅主监护人可申请注销账号');
    return;
  }
  confirmClose.value = false;
  closeReason.value = '';
  showClose.value = true;
}

async function onCloseAccount() {
  if (!confirmClose.value) {
    showFailToast('请先勾选确认');
    return;
  }
  closing.value = true;
  try {
    await closeAccountApi({ confirm: true, reason: closeReason.value.trim() || undefined });
    store.clear();
    showClose.value = false;
    showSuccessToast('账号已注销');
    await router.replace('/login');
  } catch (e: any) {
    showFailToast(e.message || '注销失败，请稍后再试');
  } finally {
    closing.value = false;
  }
}
</script>