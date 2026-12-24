<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { teacherApi, setToken } from '../api';
const router = useRouter();
const TEST_TENANT = '919652';
const TEST_USERNAME = 'teacher01';
const TEST_PASSWORD = 'Xy@123456';
const tenantId = ref(new URLSearchParams(location.search).get('tenant') || TEST_TENANT);
const username = ref(TEST_USERNAME); const password = ref(TEST_PASSWORD); const loading = ref(false); const err = ref('');
function fillTestAccount() { tenantId.value = TEST_TENANT; username.value = TEST_USERNAME; password.value = TEST_PASSWORD; err.value = ''; }
async function login() {
  err.value = '';
  if (!tenantId.value || !username.value || !password.value) { err.value = '请填写学校租户、账号与密码'; return; }
  loading.value = true;
  try {
    const data = await teacherApi('/auth/login', 'POST', { tenantId: tenantId.value, username: username.value, password: password.value });
    setToken(data.token); localStorage.setItem('focus-teacher-profile', JSON.stringify(data)); router.replace('/students');
  } catch (e: any) { err.value = e.message || '登录失败'; } finally { loading.value = false; }
}
</script>
<template>
  <div class="page" data-testid="teacher-login-page">
    <div class="hero">
      <div class="hero-kicker">AI-IEP · 融合教育教师端</div>
      <h1>教师快评 · 融合教育</h1>
      <p>课堂观察 30 秒记录 · 离线可用 · 只读回传学校租户</p>
    </div>
    <div class="page-body">
      <div class="card">
        <div class="section-head">
          <div>
            <div class="title">学校教师登录</div>
            <div class="muted small">仅限本校融合教育教师 / 资源教师 / 巡回教师</div>
          </div>
          <span class="pill">教师端</span>
        </div>
        <div class="test-account" data-testid="teacher-test-account">
          <div class="test-account__title">测试账号</div>
          <div class="test-account__line">学校租户 <b>919652</b> · 账号 <b>teacher01</b> · 密码 <b>Xy@123456</b></div>
          <div class="test-account__hint">已默认填入，可直接点击登录；也可以点下方按钮重新填入。</div>
          <van-button size="small" type="primary" plain class="test-account__btn" data-testid="teacher-test-fill" @click="fillTestAccount">填入测试账号</van-button>
        </div>
        <van-cell-group inset style="margin:0">
          <van-field v-model="tenantId" label="学校租户" placeholder="6 位学校租户号" data-testid="teacher-tenant" />
          <van-field v-model="username" label="账号" placeholder="教师账号" data-testid="teacher-username" />
          <van-field v-model="password" type="password" label="密码" placeholder="密码" data-testid="teacher-password" />
        </van-cell-group>
        <div v-if="err" class="form-msg form-msg--err" style="margin-top:10px" data-testid="teacher-login-error">{{ err }}</div>
        <van-button type="primary" block round :loading="loading" style="margin-top:14px" data-testid="teacher-login-btn" @click="login">登录</van-button>
        <p class="form-hint">教师账号必须属于所选学校租户（跨租户返回 40310）。登录后仅可查看本校负责学生范围数据。</p>
      </div>
    </div>
  </div>
</template>

<style scoped>
.test-account { margin: 0 0 14px; padding: 12px 14px; background: var(--aiep-purple-100); border: 1px solid var(--aiep-purple-200); border-radius: var(--radius-md); }
.test-account__title { margin-bottom: 4px; font-size: 13px; font-weight: 800; color: var(--aiep-purple-700); }
.test-account__line { font-size: 12px; line-height: 1.65; color: var(--block-lavender-ink); overflow-wrap: anywhere; }
.test-account__hint { margin-top: 4px; font-size: 12px; color: var(--ink-500); }
.test-account__btn { margin-top: 8px; }
</style>
