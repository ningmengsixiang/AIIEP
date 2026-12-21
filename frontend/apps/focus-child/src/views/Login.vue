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
    setLastTenant(tenantId);
    const redirect =
      typeof route.query.redirect === 'string' &&
      route.query.redirect.startsWith('/') &&
      !route.query.redirect.startsWith('//')
        ? route.query.redirect
        : '/';
    await router.replace(redirect);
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
        <div class="login-brand__mark" aria-hidden="true">
          <span class="login-brand__cloud"></span>
          <span class="login-brand__star"></span>
        </div>
        <p class="login-brand__eyebrow">AI-IEP · 儿童端</p>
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
  position: relative;
  width: 112px;
  height: 112px;
  background: var(--grad-cool);
  border: 1px solid var(--glass-border);
  border-radius: var(--radius-2xl);
  box-shadow: var(--shadow-soft);
}

.login-brand__cloud {
  position: absolute;
  top: 44px;
  left: 23px;
  width: 68px;
  height: 28px;
  background: var(--cloud);
  border-radius: var(--radius-pill);
  box-shadow: var(--shadow-1);
}

.login-brand__cloud::before,
.login-brand__cloud::after {
  position: absolute;
  display: block;
  content: '';
  background: var(--cloud);
  border-radius: 50%;
}

.login-brand__cloud::before {
  top: -18px;
  left: 11px;
  width: 34px;
  height: 34px;
}

.login-brand__cloud::after {
  top: -12px;
  right: 7px;
  width: 26px;
  height: 26px;
}

.login-brand__star {
  position: absolute;
  top: 20px;
  right: 20px;
  width: 12px;
  height: 12px;
  background: var(--sun);
  border-radius: 50%;
  box-shadow: var(--gaze-glow);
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
</style>
