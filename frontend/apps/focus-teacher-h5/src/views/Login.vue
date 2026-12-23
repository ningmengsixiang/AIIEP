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
  <div>
    <div class="hero"><h1>教师快评 · 融合教育</h1><p>课堂观察 1 分钟记录 · 离线可用 · 只读回传学校租户</p></div>
    <div class="card">
      <div class="title">学校教师登录</div>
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
      <div v-if="err" class="muted" style="color:#e5484d;margin:8px 0" data-testid="teacher-login-error">{{ err }}</div>
      <van-button type="primary" block round :loading="loading" data-testid="teacher-login-btn" @click="login">登录</van-button>
      <p class="muted" style="margin-top:10px">教师账号必须属于所选学校租户（跨租户返回 40310）。</p>
    </div>
  </div>
</template>

<style scoped>
.test-account { margin: 0 0 12px; padding: 10px 12px; background: #eef5ff; border: 1px solid #cfe0ff; border-radius: 10px; }
.test-account__title { font-size: 12px; font-weight: 700; color: #1d4ed8; margin-bottom: 4px; }
.test-account__line { font-size: 12px; color: #1e3a8a; line-height: 1.6; overflow-wrap: anywhere; }
.test-account__hint { margin-top: 3px; font-size: 11px; color: #64748b; }
.test-account__btn { margin-top: 6px; }
</style>
