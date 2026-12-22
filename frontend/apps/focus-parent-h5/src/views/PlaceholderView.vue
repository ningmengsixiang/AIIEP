<template>
  <div class="page">
    <van-nav-bar :title="title" left-arrow fixed placeholder @click-left="goBack" />
    <div class="placeholder">
      <div class="placeholder-icon">
        <van-icon :name="iconName" />
      </div>
      <span class="tag tag-green">{{ phase }}</span>
      <h2 style="margin-top: 12px">{{ title }}</h2>
      <p>{{ description }}</p>
      <div class="btn-row" style="width: 100%; max-width: 320px">
        <van-button plain type="primary" @click="goBack">返回上一页</van-button>
        <van-button type="primary" @click="goHome">回到首页</van-button>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue';
import { useRoute, useRouter } from 'vue-router';

const route = useRoute();
const router = useRouter();

const title = computed(() => String(route.meta.title || '功能建设中'));
const description = computed(
  () =>
    String(route.meta.description || '该功能正在建设中，将在后续版本开放。') +
    (route.params.id ? `（编号：${String(route.params.id)}）` : ''),
);
const phase = computed(() => String(route.meta.phase || '即将开放'));
const iconName = computed(() => String(route.meta.icon || 'clock-o'));

function goBack() {
  if (window.history.length > 1) {
    router.back();
  } else {
    void router.replace('/home');
  }
}

function goHome() {
  void router.replace('/home');
}
</script>