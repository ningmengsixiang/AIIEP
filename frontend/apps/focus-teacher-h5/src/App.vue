<script setup lang="ts">
import { useRoute, useRouter } from 'vue-router';
const route = useRoute(); const router = useRouter();
const tabs = [ { path: '/students', label: '我的学生', icon: 'friends-o' }, { path: '/quick', label: '课堂快评', icon: 'edit' }, { path: '/strategies', label: '策略工具包', icon: 'gift-o' }, { path: '/queue', label: '离线/消息', icon: 'envelope-o' }, { path: '/itinerant', label: '巡回指导', icon: 'location-o' } ];
</script>
<template>
  <div class="phone">
    <router-view />
    <div v-if="route.path !== '/login'" class="tabbar" data-testid="teacher-tabbar">
      <div v-for="t in tabs" :key="t.path" class="tab" :class="{ active: route.path === t.path }" :data-testid="'tab-' + t.path.slice(1)" @click="router.push(t.path)">
        <span class="ico"><van-icon :name="t.icon" /></span><span>{{ t.label }}</span>
      </div>
    </div>
  </div>
</template>
