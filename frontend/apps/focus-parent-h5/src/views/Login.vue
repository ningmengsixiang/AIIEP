<template>
  <div class="page login-wrap">
    <div class="login-brand">
      <div class="login-logo">
        <van-icon name="smile-o" />
      </div>
      <h1>云端同行 · 家长端</h1>
      <p>陪伴孩子每一步成长<br />查看任务、记录观察、管理与机构的授权共享</p>
    </div>

    <div class="login-card">
      <h2>手机号验证码登录</h2>
      <div class="test-account-tip" data-testid="parent-test-account">
        <div><b>测试账号：</b>手机号 <b>13900003102</b>（主监护人 · 已绑定 3 名儿童）</div>
        <div class="tiny" style="margin-top: 4px">点击「获取验证码」后页面会显示本地测试验证码，再点「填入」即可。</div>
        <van-button size="mini" type="primary" plain style="margin-top: 6px" data-testid="parent-test-fill" @click="fillTestAccount">填入测试手机号</van-button>
      </div>
      <van-field
        v-model="phone"
        type="tel"
        maxlength="11"
        label="手机号"
        label-width="64"
        placeholder="请输入 11 位手机号"
        clearable
        :border="false"
      >
        <template #left-icon>
          <van-icon name="phone-o" style="margin-right: 4px" />
        </template>
      </van-field>
      <van-field
        v-model="code"
        type="digit"
        maxlength="6"
        label="验证码"
        label-width="64"
        placeholder="请输入 6 位验证码"
        :border="false"
        class="code-row"
      >
        <template #button>
          <van-button
            class="code-btn"
            size="small"
            type="primary"
            plain
            :disabled="countdown > 0 || sending"
            :loading="sending"
            @click="onSendCode"
          >
            {{ countdown > 0 ? `${countdown}s 后重发` : '获取验证码' }}
          </van-button>
        </template>
      </van-field>

      <div v-if="devCode" class="dev-code-tip">
        本地测试验证码：<b>{{ devCode }}</b>
        <span style="margin-left: 8px; color: #16725d; text-decoration: underline" @click="code = devCode">填入</span>
      </div>

      <div class="privacy-check">
        <van-checkbox v-model="agreed" icon-size="18px" checked-color="#1f8a70">
          <span @click.stop="showPolicy = true">
            我已阅读并同意
            <span class="link">《隐私政策》</span>
            与
            <span class="link">《个人信息收集清单》</span>
          </span>
        </van-checkbox>
        <div style=" padding-left: 26px;margin-top: 6px">
          <van-checkbox v-model="remember" icon-size="16px" checked-color="#1f8a70">
            <span class="tiny">记住登录状态（公共设备请勿勾选）</span>
          </van-checkbox>
        </div>
      </div>

      <van-button type="primary" block :loading="loading" @click="onLogin">登录 / 注册</van-button>
      <p class="tiny" style="margin: 12px 2px 0; line-height: 1.6">
        未注册手机号验证通过后将自动创建家长账号。家长端账号与机构账号独立，不互通。
      </p>
    </div>

    <van-popup v-model:show="showPolicy" round position="bottom" :style="{ height: '78%' }">
      <div style=" height: 100%;padding: 16px 18px 24px; overflow-y: auto">
        <div style="display: flex; align-items: center; justify-content: space-between; margin-bottom: 8px">
          <b style="font-size: 18px">隐私政策与个人信息收集清单</b>
          <van-icon name="cross" size="20" @click="showPolicy = false" />
        </div>
        <PrivacyContent />
        <van-button type="primary" block style="margin-top: 16px" @click="agreeFromPopup">同意并关闭</van-button>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showFailToast, showSuccessToast, showToast } from 'vant';

import { sendCodeApi } from '#/api/parent';
import PrivacyContent from '#/components/PrivacyContent.vue';
import { useParentStore } from '#/stores/parent';

const route = useRoute();
const router = useRouter();
const store = useParentStore();

const TEST_PHONE = '13900003102';
const phone = ref(TEST_PHONE);
const code = ref('');
const agreed = ref(false);
const remember = ref(false);
const sending = ref(false);
const loading = ref(false);
const countdown = ref(0);
const devCode = ref('');
const showPolicy = ref(false);
let timer: ReturnType<typeof setInterval> | null = null;

function fillTestAccount() {
  phone.value = TEST_PHONE;
  code.value = '';
}

onMounted(() => {
  const p = String(route.query.phone || '');
  if (/^1\d{10}$/.test(p)) {
    phone.value = p;
  }
  if (route.query.reason === 'expired') {
    showToast('登录已过期，请重新登录');
  }
});

onBeforeUnmount(() => {
  if (timer) {
    clearInterval(timer);
  }
});

function startCountdown(seconds: number) {
  countdown.value = seconds;
  if (timer) {
    clearInterval(timer);
  }
  timer = setInterval(() => {
    countdown.value -= 1;
    if (countdown.value <= 0 && timer) {
      clearInterval(timer);
      timer = null;
    }
  }, 1000);
}

async function onSendCode() {
  if (!/^1\d{10}$/.test(phone.value)) {
    showFailToast('请输入正确的 11 位手机号');
    return;
  }
  sending.value = true;
  try {
    const res = await sendCodeApi(phone.value);
    devCode.value = res.devCode || '';
    if (devCode.value) code.value = devCode.value;
    startCountdown(res.resendAfter || 60);
    showSuccessToast('验证码已发送，5 分钟内有效');
  } catch (e: any) {
    showFailToast(e.message || '发送失败，请稍后再试');
  } finally {
    sending.value = false;
  }
}

async function onLogin() {
  if (!/^1\d{10}$/.test(phone.value)) {
    showFailToast('请输入正确的 11 位手机号');
    return;
  }
  if (!/^\d{6}$/.test(code.value)) {
    showFailToast('请输入 6 位数字验证码');
    return;
  }
  if (!agreed.value) {
    showFailToast('请先阅读并同意隐私政策');
    return;
  }
  loading.value = true;
  try {
    await store.login(phone.value, code.value, true, remember.value);
    await store.fetchChildren();
    store.sessionLoaded = true;
    showSuccessToast('登录成功');
    if (!store.profile?.privacyAgreed) {
      await router.replace({ path: '/me/privacy', query: { first: '1' } });
    } else if (store.children.length === 0) {
      await router.replace('/bind');
    } else {
      const redirect = String(route.query.redirect || '');
      await router.replace(redirect && redirect !== '/login' ? redirect : '/home');
    }
  } catch (e: any) {
    showFailToast(e.message || '登录失败，请检查验证码');
  } finally {
    loading.value = false;
  }
}

function agreeFromPopup() {
  agreed.value = true;
  showPolicy.value = false;
}
</script>