<script lang="ts" setup>
import type { VbenFormSchema } from '@vben/common-ui';

import { computed, markRaw, onMounted, ref } from 'vue';

import { AuthenticationLogin, z } from '@vben/common-ui';
import { $t } from '@vben/locales';

import { useAuthStore } from '#/store';

import CaptchaInput from './captcha-input.vue';
import { captchaState, refreshCaptcha } from './captcha-state';

defineOptions({ name: 'Login' });

const authStore = useAuthStore();

const demoError = ref('');
const demoLoadingKey = ref('');

interface DemoAccount {
  key: string;
  endLabel: string;
  roleLabel: string;
  desc: string;
  tenantId: string;
  username: string;
  password: string;
  tone: 'gold' | 'lavender' | 'mint' | 'sky';
}

const demoAccounts: DemoAccount[] = [
  {
    key: 'platform',
    endLabel: '平台端',
    roleLabel: '平台管理员',
    desc: '平台运营 / 租户与套餐管理',
    tenantId: '000000',
    username: 'admin',
    password: 'admin123',
    tone: 'gold',
  },
  {
    key: 'org',
    endLabel: '运营端',
    roleLabel: '运营管理员',
    desc: '2.0 全域业务 · 融合教育 / 区域看板',
    tenantId: '919652',
    username: 'xingyu',
    password: 'Xy@123456',
    tone: 'lavender',
  },
  {
    key: 'reviewer',
    endLabel: '复核端',
    roleLabel: '复核管理员',
    desc: '辅助检查复核 · 医师签名与摘要',
    tenantId: '919652',
    username: 'focus_reviewer',
    password: 'Xy@123456',
    tone: 'mint',
  },
  {
    key: 'org-813599',
    endLabel: '机构端',
    roleLabel: '院长账号',
    desc: '济宁智善儿童康复医院 · 全院数据',
    tenantId: '813599',
    username: 'zhishan',
    password: 'Zs@123456',
    tone: 'sky',
  },
];

async function handleDemoLogin(account: DemoAccount) {
  if (authStore.loginLoading) return;
  demoError.value = '';
  if (captchaState.enabled) {
    demoError.value = '当前环境已开启图形验证码，请先在上方表单填写验证码后登录';
    return;
  }
  demoLoadingKey.value = account.key;
  try {
    await authStore.authLogin({
      password: account.password,
      tenantId: account.tenantId,
      username: account.username,
      uuid: captchaState.uuid,
    });
  } catch {
    demoError.value = '一键登录没有成功，请稍后重试或使用上方账号密码登录';
    refreshCaptcha();
  } finally {
    demoLoadingKey.value = '';
  }
}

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

    <section class="demo-entry" aria-label="演示账号一键进入">
      <div class="demo-entry__head">
        <span class="demo-entry__title">测试账号 · 一键进入</span>
        <span class="demo-entry__sub">账号已列在卡片上，点击直接登录</span>
      </div>
      <div class="demo-entry__grid">
        <button
          v-for="account in demoAccounts"
          :key="account.key"
          :class="[`demo-card--${account.tone}`, { 'is-loading': demoLoadingKey === account.key }]"
          :disabled="authStore.loginLoading"
          class="demo-card"
          type="button"
          @click="handleDemoLogin(account)"
        >
          <span class="demo-card__top">
            <span class="demo-card__end">{{ account.endLabel }}</span>
            <span class="demo-card__arrow">{{ demoLoadingKey === account.key ? '登录中…' : '进入 →' }}</span>
          </span>
          <span class="demo-card__role">{{ account.roleLabel }}</span>
          <span class="demo-card__cred">{{ account.tenantId }} · {{ account.username }} · {{ account.password }}</span>
          <span class="demo-card__desc">{{ account.desc }}</span>
        </button>
      </div>
      <p v-if="demoError" class="demo-entry__error" role="alert">{{ demoError }}</p>
      <p class="demo-entry__foot">平台租户 000000 · 运营租户 919652 · 机构租户 813599</p>
    </section>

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


<style scoped>
.demo-entry {
  padding: 14px 16px 12px;
  margin-top: 16px;
  background: linear-gradient(145deg, #faf7ff 0%, #f4f0ff 100%);
  border: 1px solid #e7ddff;
  border-radius: 16px;
}

.demo-entry__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 10px;
}

.demo-entry__title {
  font-size: 13px;
  font-weight: 700;
  color: #3b2372;
  letter-spacing: 0.02em;
}

.demo-entry__sub {
  font-size: 11px;
  color: #8a7aa8;
}

.demo-entry__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 8px;
}

.demo-card {
  display: flex;
  flex-direction: column;
  gap: 3px;
  align-items: flex-start;
  padding: 9px 11px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e8e1f5;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgb(76 29 149 / 4%);
  transition:
    border-color 0.18s ease,
    box-shadow 0.18s ease,
    transform 0.18s ease;
}

.demo-card:hover:not(:disabled) {
  border-color: #8b5cf6;
  box-shadow: 0 6px 16px rgb(109 40 217 / 12%);
  transform: translateY(-1px);
}

.demo-card:disabled {
  cursor: wait;
  opacity: 0.72;
}

.demo-card__top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
}

.demo-card__end {
  padding: 1px 7px;
  font-size: 10px;
  font-weight: 700;
  border-radius: 999px;
}

.demo-card--gold .demo-card__end {
  color: #8a5b00;
  background: #fff3cf;
}

.demo-card--lavender .demo-card__end {
  color: #5b21b6;
  background: #ede9fe;
}

.demo-card--mint .demo-card__end {
  color: #0f766e;
  background: #d7f7ed;
}

.demo-card--sky .demo-card__end {
  color: #0369a1;
  background: #dcf2ff;
}

.demo-card__arrow {
  font-size: 10px;
  color: #8b5cf6;
}

.demo-card__role {
  margin-top: 2px;
  font-size: 13px;
  font-weight: 700;
  color: #241540;
}

.demo-card__cred {
  max-width: 100%;
  padding: 2px 6px;
  margin-top: 2px;
  overflow-wrap: anywhere;
  font-family: ui-monospace, SFMono-Regular, Menlo, Consolas, monospace;
  font-size: 10px;
  color: #5b3fa0;
  background: #f4f0ff;
  border-radius: 6px;
}

.demo-card__desc {
  font-size: 10px;
  line-height: 1.35;
  color: #7c6d96;
}

.demo-entry__error {
  margin: 8px 0 0;
  font-size: 11px;
  color: #cf3d3d;
}

.demo-entry__foot {
  margin: 9px 0 0;
  font-size: 10px;
  color: #9a8db3;
  text-align: center;
}
</style>
