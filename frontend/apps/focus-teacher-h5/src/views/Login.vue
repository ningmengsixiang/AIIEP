<script setup lang="ts">
import { ref } from 'vue';
import { useRouter } from 'vue-router';
import { teacherApi, setToken } from '../api';
const router = useRouter();
const tenantId = ref(new URLSearchParams(location.search).get('tenant') || '100002');
const username = ref(''); const password = ref(''); const loading = ref(false); const err = ref('');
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
