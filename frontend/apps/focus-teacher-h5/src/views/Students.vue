<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import { teacherApi, clearToken } from '../api';
const router = useRouter();
const list = ref<any[]>([]); const loading = ref(true); const err = ref('');
onMounted(async () => {
  try { list.value = await teacherApi('/students'); } catch (e: any) { err.value = e.message; if (e.code === 40310) { clearToken(); router.replace('/login'); } } finally { loading.value = false; }
});
</script>
<template>
  <div>
    <div class="hero"><h1>我的负责学生</h1><p>仅展示本校负责学生范围（DS25 InclusiveScope）· 数据按学校租户隔离</p></div>
    <div v-if="err" class="card" style="color:#e5484d">{{ err }}</div>
    <van-loading v-if="loading" style="margin:24px auto;text-align:center" />
    <div v-if="!loading && !list.length" class="card muted" data-testid="teacher-students-empty">暂无负责学生，请联系资源教室管理员在「教师快评 · 负责学生配置」中分配。</div>
    <div v-for="s in list" :key="s.id" class="card" data-testid="teacher-student-card">
      <div class="row"><b>{{ s.childName || ('儿童#' + s.childId) }}</b><span class="pill">{{ s.className || '未分班' }}</span></div>
      <div class="muted" style="margin:4px 0 10px">编号 {{ s.childNo || '-' }} · 学校租户 {{ s.schoolTenantId }}</div>
      <van-button size="small" type="primary" round @click="router.push({ path: '/quick', query: { childId: s.childId, childName: s.childName } })">开始课堂快评</van-button>
    </div>
  </div>
</template>
