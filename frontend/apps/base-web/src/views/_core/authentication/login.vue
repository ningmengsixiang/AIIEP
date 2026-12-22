<script lang="ts" setup>
import type { VbenFormSchema } from '@vben/common-ui';

import { computed, markRaw, onMounted } from 'vue';

import { AuthenticationLogin, z } from '@vben/common-ui';
import { $t } from '@vben/locales';

import { useAuthStore } from '#/store';

import CaptchaInput from './captcha-input.vue';
import { captchaState, refreshCaptcha } from './captcha-state';

defineOptions({ name: 'Login' });

const authStore = useAuthStore();

onMounted(refreshCaptcha);

const formSchema = computed((): VbenFormSchema[] => {
  const schema: VbenFormSchema[] = [
    {
      component: 'VbenInput',
      componentProps: {
        placeholder: '请输入租户号',
      },
      defaultValue: '000000',
      fieldName: 'tenantId',
      label: '租户号',
      rules: z.string().min(1, { message: '请输入租户号' }),
    },
    {
      component: 'VbenInput',
      componentProps: {
        placeholder: $t('authentication.usernameTip'),
      },
      defaultValue: 'admin',
      fieldName: 'username',
      label: $t('authentication.username'),
      rules: z.string().min(1, { message: $t('authentication.usernameTip') }),
    },
    {
      component: 'VbenInputPassword',
      componentProps: {
        placeholder: $t('authentication.password'),
      },
      fieldName: 'password',
      label: $t('authentication.password'),
      rules: z.string().min(1, { message: $t('authentication.passwordTip') }),
    },
  ];
  // 后端开启验证码时才渲染验证码字段
  if (captchaState.enabled) {
    schema.push({
      component: markRaw(CaptchaInput),
      fieldName: 'code',
      label: '验证码',
      rules: z.string().min(1, { message: '请输入验证码' }),
    });
  }
  return schema;
});

/** 提交时带上验证码 uuid(RuoYi 登录必需) */
async function handleSubmit(values: Record<string, any>) {
  try {
    await authStore.authLogin({
      ...values,
      uuid: captchaState.uuid,
    });
  } finally {
    // 登录失败(验证码/密码错误)后验证码已被后端作废,无论如何都刷新一张
    refreshCaptcha();
  }
}
</script>

<template>
  <div class="login-panel">
    <AuthenticationLogin
      :form-schema="formSchema"
      :loading="authStore.loginLoading"
      :show-code-login="false"
      :show-forget-password="false"
      :show-qrcode-login="false"
      :show-register="false"
      :show-third-party-login="false"
      @submit="handleSubmit"
    >
      <template #title>
        <div class="login-heading">
          <span class="login-heading__tag">AiIEP 智能成长教育 · 管理平台</span>
          <h1 class="login-heading__title">欢迎登录</h1>
          <p class="login-heading__desc">请使用机构账号进入康教工作台</p>
        </div>
      </template>
    </AuthenticationLogin>

    <p class="login-security">账号登录受安全审计保护，请妥善保管密码</p>
  </div>
</template>

<style scoped>
.login-panel {
  width: 100%;
}

.login-heading {
  margin-bottom: 26px;
}

.login-heading__tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  font-size: 11px;
  font-weight: 600;
  color: var(--base-primary-700);
  letter-spacing: 0.12em;
  background: var(--base-primary-50);
  border: 1px solid var(--base-primary-100);
  border-radius: 999px;
}

.login-heading__title {
  margin: 14px 0 0;
  font-size: 28px;
  font-weight: 700;
  line-height: 1.25;
  color: var(--base-ink);
  letter-spacing: 0.02em;
}

.login-heading__desc {
  margin: 8px 0 0;
  font-size: 13px;
  color: var(--base-muted);
}

.login-security {
  display: flex;
  gap: 8px;
  align-items: center;
  justify-content: center;
  margin: 22px 0 0;
  font-size: 12px;
  color: var(--base-muted);
}

.login-security::before {
  width: 6px;
  height: 6px;
  content: '';
  background: var(--base-success);
  border-radius: 50%;
  box-shadow: 0 0 0 3px rgb(82 168 119 / 14%);
}
</style>
