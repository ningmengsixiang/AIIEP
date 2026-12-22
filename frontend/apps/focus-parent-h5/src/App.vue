<template>
  <div class="app-shell">
    <router-view v-slot="{ Component }">
      <transition name="fade" mode="out-in">
        <component :is="Component" />
      </transition>
    </router-view>
    <van-tabbar
      v-if="showTabbar"
      :model-value="activeTab"
      fixed
      placeholder
      safe-area-inset-bottom
      active-color="#1f8a70"
      inactive-color="#8a9691"
      @change="onTabChange"
    >
      <van-tabbar-item name="home" icon="home-o">首页</van-tabbar-item>
      <van-tabbar-item name="task" icon="todo-list-o">任务</van-tabbar-item>
      <van-tabbar-item name="library" icon="bookmark-o">指导</van-tabbar-item>
      <van-tabbar-item name="me" icon="user-o">我的</van-tabbar-item>
    </van-tabbar>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';

const route = useRoute();
const router = useRouter();

const showTabbar = computed(() => Boolean(route.meta.tab));
const activeTab = computed(() => (route.meta.tab as string) || 'home');

function onTabChange(name: string | number) {
  const target = String(name);
  if (target === 'home') {
    void router.push('/home');
  } else if (target === 'task') {
    void router.push('/task');
  } else if (target === 'library') {
    void router.push('/library');
  } else if (target === 'me') {
    void router.push('/me');
  }
}
</script>