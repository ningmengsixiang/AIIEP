<script lang="ts" setup>
import type { CaptchaResult } from '#/api/core-auth';

import { onMounted, reactive, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { getCaptchaApi } from '#/api/core-auth';
import { ApiError } from '#/api/request';
import BigButton from '#/components/BigButton.vue';
import { useAuthStore } from '#/stores/auth';
import { getLastTenant, setLastTenant } from '#/utils/storage';

defineOptions({ name: 'LoginView' });

const route = useRoute();
const router = useRouter();
const auth = useAuthStore();

const form = reactive({
  captchaCode: '',
  password: '',
  tenantId: getLastTenant(),
  username: '',
});
const captcha = reactive<CaptchaResult>({
  captchaEnabled: false,
  img: '',
  uuid: '',
});
const notice = ref('');
const message = ref('');
const submitting = ref(false);
const demoLoadingKey = ref('');
const demoError = ref('');

interface DemoAccount {
  key: string;
  role: string;
  tenantId: string;
  username: string;
  password: string;
  desc: string;
}

const demoAccounts: DemoAccount[] = [
  {
    key: 'teacher-a',
    role: '康复教师 A',
    tenantId: '813599',
    username: 'zhishan_teacher_a',
    password: 'Zs@123456',
    desc: '陈小满、林朵朵 · 13 个任务',
  },
  {
    key: 'teacher-b',
    role: '康复教师 B',
    tenantId: '813599',
    username: 'zhishan_teacher_b',
    password: 'Zs@123456',
    desc: '周宇航 · 7 个任务',
  },
];

async function loadCaptcha(): Promise<void> {
  try {
    const data = await getCaptchaApi();
    captcha.captchaEnabled = data.captchaEnabled;
    captcha.img = data.img;
    captcha.uuid = data.uuid;
  } catch {
    captcha.captchaEnabled = false;
    captcha.img = '';
    captcha.uuid = '';
  }
}

function friendlyError(error: unknown): string {
  if (error instanceof ApiError) {
    if (error.isNetwork) return '网络有点慢，请检查网络后再试一次';
    if (error.code === 401 || error.code === 500) {
      return '账号或密码没有对上，请再检查一下哦';
    }
    return error.message;
  }
  if (error instanceof Error) return error.message;
  return '登录没有成功，请再试一次';
}

async function enterAfterLogin(tenantId: string): Promise<void> {
  setLastTenant(tenantId);
  const redirect =
    typeof route.query.redirect === 'string' &&
    route.query.redirect.startsWith('/') &&
    !route.query.redirect.startsWith('//')
      ? route.query.redirect
      : '/';
  await router.replace(redirect);
}

async function handleDemoLogin(account: DemoAccount): Promise<void> {
  if (submitting.value) return;
  message.value = '';
  demoError.value = '';
  if (captcha.captchaEnabled) {
    demoError.value = '当前环境已开启图形验证码，请先在上方输入验证码后登录';
    return;
  }
  demoLoadingKey.value = account.key;
  submitting.value = true;
  try {
    await auth.login({
      password: account.password,
      tenantId: account.tenantId,
      username: account.username,
    });
    await enterAfterLogin(account.tenantId);
  } catch (error) {
    demoError.value = friendlyError(error);
  } finally {
    demoLoadingKey.value = '';
    submitting.value = false;
  }
}

async function handleSubmit(): Promise<void> {
  message.value = '';
  const tenantId = form.tenantId.trim();
  const username = form.username.trim();
  if (!tenantId || !username || !form.password) {
    message.value = '请把机构号、账号和密码都填上哦';
    return;
  }
  if (captcha.captchaEnabled && !form.captchaCode.trim()) {
    message.value = '请先填一下右边的验证码';
    return;
  }
  submitting.value = true;
  try {
    await auth.login({
      code: form.captchaCode.trim() || undefined,
      password: form.password,
      tenantId,
      username,
      uuid: captcha.uuid || undefined,
    });
    await enterAfterLogin(tenantId);
  } catch (error) {
    message.value = friendlyError(error);
    form.captchaCode = '';
    await loadCaptcha();
  } finally {
    submitting.value = false;
  }
}

onMounted(() => {
  if (route.query.reason === 'idle') {
    notice.value = '离开久了，已经自动退出，请重新登录。';
  } else if (route.query.reason === 'expired') {
    notice.value = '登录状态过期了，请重新登录。';
  }
  void loadCaptcha();
});
</script>

<template>
  <main class="login-page child-page">
    <section class="login-card glass-panel">
      <div class="login-brand">
        <div class="login-brand__mark">
          <img alt="AiIEP 智能成长教育" src="/aiiep-logo.png?v=rounded" />
        </div>
        <p class="login-brand__eyebrow">AiIEP · 儿童端</p>
        <h1 class="login-brand__title">云端同行</h1>
        <p class="login-brand__lead">
          老师陪你一起，慢慢完成今天的评估小任务。
        </p>
        <div class="login-brand__chips">
          <span class="child-pill">一步一步来</span>
          <span class="child-pill child-pill--lavender">没有倒计时</span>
          <span class="child-pill child-pill--mint">老师陪着你</span>
        </div>
        <p class="login-brand__foot">
          本系统提供能力表现参考与训练建议，不构成医学诊断。
        </p>
      </div>

      <form class="login-form" @submit.prevent="handleSubmit">
        <div>
          <h2 class="login-form__title">老师登录</h2>
          <p class="login-form__sub">输入机构和账号，开始今天的陪伴</p>
        </div>

        <div class="login-demo" aria-label="测试账号一键进入" data-testid="child-test-account">
          <div class="login-demo__head">
            <span class="login-demo__title">测试账号 · 一键进入</span>
            <span class="login-demo__hint">智善儿童康复医院 · 租户 813599</span>
          </div>
          <div class="login-demo__grid">
            <button
              v-for="account in demoAccounts"
              :key="account.key"
              :class="{ 'is-loading': demoLoadingKey === account.key }"
              :disabled="submitting"
              class="login-demo__card"
              type="button"
              @click="handleDemoLogin(account)"
            >
              <span class="login-demo__badge">老师端</span>
              <span class="login-demo__role">{{ account.role }}</span>
              <span class="login-demo__cred">{{ account.tenantId }} · {{ account.username }} · {{ account.password }}</span>
              <span class="login-demo__desc">{{ account.desc }}</span>
              <span class="login-demo__arrow">
                {{ demoLoadingKey === account.key ? '正在进入…' : '一键进入 →' }}
              </span>
            </button>
          </div>
          <p v-if="demoError" class="login-demo__error" role="alert">
            {{ demoError }}
          </p>
        </div>

        <p v-if="notice" class="login-form__notice" role="status">
          {{ notice }}
        </p>

        <label class="login-field">
          <span class="login-field__label">机构号</span>
          <input
            v-model="form.tenantId"
            autocomplete="organization"
            class="login-field__input"
            inputmode="numeric"
            placeholder="例如 919652"
            type="text"
          />
        </label>

        <label class="login-field">
          <span class="login-field__label">账号</span>
          <input
            v-model="form.username"
            autocomplete="username"
            class="login-field__input"
            placeholder="请输入老师账号"
            type="text"
          />
        </label>

        <label class="login-field">
          <span class="login-field__label">密码</span>
          <input
            v-model="form.password"
            autocomplete="current-password"
            class="login-field__input"
            placeholder="请输入密码"
            type="password"
          />
        </label>

        <div v-if="captcha.captchaEnabled" class="login-captcha-row">
          <label class="login-field login-captcha-row__field">
            <span class="login-field__label">验证码</span>
            <input
              v-model="form.captchaCode"
              autocomplete="off"
              class="login-field__input"
              placeholder="右侧数字"
              type="text"
            />
          </label>
          <button
            aria-label="点击刷新验证码"
            class="login-captcha"
            type="button"
            @click="loadCaptcha"
          >
            <img
              v-if="captcha.img"
              :src="captcha.img"
              alt="图形验证码"
              class="login-captcha__img"
            />
            <span v-else class="login-captcha__fallback">点这里换一张</span>
          </button>
        </div>

        <p v-if="message" class="login-form__message" role="alert">
          {{ message }}
        </p>

        <BigButton
          :disabled="submitting"
          class="login-form__submit"
          type="submit"
        >
          {{ submitting ? '正在登录…' : '进入云端同行' }}
        </BigButton>
      </form>
    </section>
  </main>
</template>

<style scoped>
.login-page {
  display: flex;
  align-items: center;
  justify-content: center;
  width: min(1060px, 100%);
}

.login-card {
  box-sizing: border-box;
  display: grid;
  grid-template-columns: minmax(0, 1fr) minmax(320px, 0.92fr);
  gap: var(--space-8);
  width: 100%;
  padding: var(--space-10);
}

.login-brand {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  align-items: flex-start;
  justify-content: center;
}

.login-brand__mark {
  width: 112px;
  height: 112px;
  padding: 6px;
  overflow: hidden;
  background: #fff;
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-2xl);
  box-shadow: var(--shadow-soft);
}

.login-brand__mark img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
  border-radius: calc(var(--radius-2xl) - 6px);
}

.login-brand__eyebrow {
  margin: var(--space-2) 0 0;
  font-size: 15px;
  font-weight: 700;
  color: var(--aiep-purple-700);
  letter-spacing: 0.14em;
}

.login-brand__title {
  margin: 0;
  font-size: 48px;
  line-height: 1.1;
  color: var(--ink-700);
  letter-spacing: 0.04em;
}

.login-brand__lead {
  max-width: 380px;
  margin: 0;
  font-size: 20px;
  line-height: 1.6;
  color: var(--ink-500);
}

.login-brand__chips {
  display: flex;
  flex-wrap: wrap;
  gap: var(--space-2);
  margin-top: var(--space-2);
}

.login-brand__foot {
  margin: var(--space-4) 0 0;
  font-size: 13px;
  line-height: 1.6;
  color: var(--ink-500);
}

.login-form {
  display: flex;
  flex-direction: column;
  gap: var(--space-4);
  padding: var(--space-8);
  background: var(--cloud);
  border-radius: var(--radius-2xl);
  box-shadow: var(--shadow-1);
}

.login-form__title {
  margin: 0 0 var(--space-1);
  font-size: 28px;
  color: var(--ink-700);
}

.login-form__sub {
  margin: 0;
  font-size: 16px;
  color: var(--ink-500);
}

.login-form__notice {
  padding: var(--space-3) var(--space-4);
  margin: 0;
  font-size: 15px;
  line-height: 1.5;
  color: var(--state-info);
  background: var(--state-info-bg);
  border-radius: var(--radius-md);
}

.login-field {
  display: flex;
  flex-direction: column;
  gap: var(--space-2);
}

.login-field__label {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink-500);
}

.login-field__input {
  box-sizing: border-box;
  width: 100%;
  height: var(--tap-child-lg);
  padding: 0 var(--space-5);
  font-size: 20px;
  color: var(--ink-700);
  background: var(--sky-mist);
  border: 2px solid transparent;
  border-radius: var(--radius-lg);
  transition:
    border-color var(--dur-fast) var(--ease-soft),
    background var(--dur-fast) var(--ease-soft);
}

.login-field__input::placeholder {
  color: var(--ink-200);
}

.login-field__input:focus {
  outline: none;
  background: var(--bg-white);
  border-color: var(--aiep-purple-400);
}

.login-captcha-row {
  display: flex;
  gap: var(--space-4);
  align-items: flex-end;
}

.login-captcha-row__field {
  flex: 1;
  min-width: 0;
}

.login-captcha {
  box-sizing: border-box;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 140px;
  height: var(--tap-child-lg);
  padding: 0 var(--space-2);
  overflow: hidden;
  background: var(--sky-mist);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-lg);
}

.login-captcha__img {
  display: block;
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.login-captcha__fallback {
  font-size: 14px;
  color: var(--ink-500);
}

.login-form__message {
  padding: var(--space-3) var(--space-4);
  margin: 0;
  font-size: 15px;
  line-height: 1.5;
  color: var(--state-coral);
  background: var(--state-coral-bg);
  border-radius: var(--radius-md);
}

.login-form__submit {
  width: 100%;
  margin-top: var(--space-2);
}

@media (max-width: 860px) {
  .login-card {
    grid-template-columns: 1fr;
    gap: var(--space-6);
    padding: var(--space-6);
  }

  .login-brand {
    align-items: center;
    text-align: center;
  }

  .login-brand__chips {
    justify-content: center;
  }

  .login-brand__title {
    font-size: 40px;
  }

  .login-brand__lead {
    font-size: 18px;
  }
}

.login-demo {
  padding: var(--space-3) var(--space-4);
  background: linear-gradient(145deg, #fbf8ff 0%, #f3edff 100%);
  border: 1px solid #e6dcff;
  border-radius: var(--radius-lg);
}

.login-demo__head {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: var(--space-2);
}

.login-demo__title {
  font-size: 14px;
  font-weight: 700;
  color: var(--aiep-purple-700);
}

.login-demo__hint {
  font-size: 11px;
  color: var(--ink-500);
}

.login-demo__grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: var(--space-2);
}

.login-demo__card {
  display: flex;
  flex-direction: column;
  gap: 2px;
  align-items: flex-start;
  padding: 9px 11px;
  text-align: left;
  cursor: pointer;
  background: #fff;
  border: 1px solid #e7def8;
  border-radius: 12px;
  box-shadow: 0 2px 8px rgb(76 29 149 / 5%);
  transition:
    border-color 0.18s ease,
    transform 0.18s ease,
    box-shadow 0.18s ease;
}

.login-demo__card:hover:not(:disabled) {
  border-color: var(--aiep-purple-400);
  box-shadow: 0 6px 16px rgb(109 40 217 / 12%);
  transform: translateY(-1px);
}

.login-demo__card:disabled {
  cursor: wait;
  opacity: 0.72;
}

.login-demo__badge {
  padding: 1px 7px;
  font-size: 10px;
  font-weight: 700;
  color: #5b21b6;
  background: #ede9fe;
  border-radius: 999px;
}

.login-demo__role {
  font-size: 14px;
  font-weight: 700;
  color: var(--ink-700);
}

.login-demo__cred {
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

.login-demo__desc {
  font-size: 11px;
  line-height: 1.35;
  color: var(--ink-500);
}

.login-demo__arrow {
  margin-top: 2px;
  font-size: 11px;
  font-weight: 600;
  color: var(--aiep-purple-700);
}

.login-demo__error {
  margin: var(--space-2) 0 0;
  font-size: 12px;
  color: var(--state-coral);
}
</style>
