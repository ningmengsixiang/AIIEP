<script setup lang="ts">
import { onMounted, ref } from 'vue';
import { useRouter } from 'vue-router';
import type { ParentGuidance } from '#/api/parent';
import { getParentLibraryApi } from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();
const dimensions = ['专注', '情绪', '社交', '语言', '生活自理'];
const scenes = ['家庭', '外出'];

const keyword = ref('');
const dimension = ref('');
const scene = ref('');
const ageInput = ref('');
const loading = ref(false);
const list = ref<ParentGuidance[]>([]);
const total = ref(0);
const loaded = ref(false);

async function load() {
  loading.value = true;
  try {
    const age = ageInput.value.trim() ? Number(ageInput.value) : undefined;
    const res = await getParentLibraryApi({
      keyword: keyword.value.trim() || undefined,
      dimension: dimension.value || undefined,
      scene: scene.value || undefined,
      age: age && !Number.isNaN(age) ? age : undefined,
      pageNum: 1,
      pageSize: 50,
    });
    list.value = res.list ?? [];
    total.value = res.total ?? 0;
  } catch {
    list.value = [];
    total.value = 0;
  } finally {
    loading.value = false;
    loaded.value = true;
  }
}

function pickDimension(d: string) {
  dimension.value = dimension.value === d ? '' : d;
  void load();
}
function pickScene(s: string) {
  scene.value = scene.value === s ? '' : s;
  void load();
}
function goDetail(item: ParentGuidance) {
  router.push(`/library/${item.id}`);
}

onMounted(async () => {
  await store.ensureSession().catch(() => {});
  void load();
});
</script>

<template>
  <div class="page">
    <van-nav-bar title="居家指导库" fixed left-arrow placeholder @click-left="router.back()" />

    <div class="page-pad lib-page">
      <div class="lib-hero">
        <div class="lib-hero-title">居家干预指导</div>
        <div class="lib-hero-sub">按维度与场景筛选 · 仅展示审核上架内容 · 家长可阅读收藏</div>
      </div>

      <div class="lib-search-row">
        <van-search
          v-model="keyword"
          class="lib-search"
          placeholder="搜索标题或做法"
          shape="round"
          @search="load"
          @clear="load"
        />
        <input
          v-model="ageInput"
          class="lib-age-input"
          inputmode="numeric"
          maxlength="2"
          placeholder="年龄"
          @change="load"
        />
      </div>

      <div class="lib-filter-label">维度</div>
      <div class="lib-chips">
        <span
          class="lib-chip"
          :class="{ active: !dimension }"
          @click="pickDimension('')"
        >全部</span>
        <span
          v-for="d in dimensions"
          :key="d"
          class="lib-chip"
          :class="{ active: dimension === d }"
          :data-dim="d"
          @click="pickDimension(d)"
        >{{ d }}</span>
      </div>

      <div class="lib-filter-label">场景</div>
      <div class="lib-chips">
        <span class="lib-chip" :class="{ active: !scene }" @click="pickScene('')">全部</span>
        <span
          v-for="s in scenes"
          :key="s"
          class="lib-chip"
          :class="{ active: scene === s }"
          :data-scene="s"
          @click="pickScene(s)"
        >{{ s }}</span>
      </div>

      <div class="lib-count">共 {{ total }} 条已上架内容</div>

      <div v-if="loading && !loaded" class="empty-box">
        <van-loading size="22" color="#6725E8">加载中…</van-loading>
      </div>
      <div v-else-if="list.length === 0" class="empty-box lib-empty">
        <van-icon name="bookmark-o" style="font-size: 42px; color: #898493" />
        <div style="margin-top: 8px">暂无符合条件的指导内容</div>
        <div class="tiny" style="margin-top: 4px">可尝试切换筛选条件或清空关键字</div>
      </div>
      <div v-else class="lib-list">
        <div
          v-for="item in list"
          :key="item.id"
          class="card lib-card"
          :data-guidance-id="item.id"
          @click="goDetail(item)"
        >
          <div class="lib-card-top">
            <span class="tag tag-green">{{ item.dimensionLabel }}</span>
            <span class="tag tag-blue">{{ item.contentTypeLabel }}</span>
            <span v-if="item.aiFlag === '1' || item.isAiGenerated === '1'" class="tag tag-purple">AI 生成</span>
          </div>
          <div class="lib-card-title">{{ item.title }}</div>
          <div class="lib-card-body">{{ item.body }}</div>
          <div class="lib-card-meta">
            <span>{{ item.ageRange }}</span>
            <span v-if="item.sceneTags?.length">{{ item.sceneTags.join(' / ') }}</span>
            <span><van-icon name="eye-o" /> {{ item.viewCount ?? 0 }}</span>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.lib-page {
  padding-top: 10px;
}

.lib-hero {
  padding: 14px 16px;
  color: #FFFFFF;
  background: linear-gradient(135deg, #6725E8, #8B4BF2);
  border-radius: 14px;
}

.lib-hero-title {
  font-size: 18px;
  font-weight: 700;
}

.lib-hero-sub {
  margin-top: 4px;
  font-size: 12px;
  opacity: 0.9;
}

.lib-search-row {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-top: 8px;
}

.lib-search {
  flex: 1;
  padding: 0;
  background: transparent;
}

.lib-search :deep(.van-search__content) {
  background: #FFFFFF;
}

.lib-age-input {
  width: 58px;
  height: 36px;
  padding: 0 8px;
  font-size: 13px;
  text-align: center;
  outline: none;
  background: #FFFFFF;
  border: 1px solid #EDE7F5;
  border-radius: 18px;
}

.lib-filter-label {
  margin: 8px 0 4px;
  font-size: 12px;
  color: #898493;
}

.lib-chips {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.lib-chip {
  padding: 5px 12px;
  font-size: 13px;
  color: #46546B;
  background: #EDE7F5;
  border-radius: 16px;
}

.lib-chip.active {
  font-weight: 600;
  color: #FFFFFF;
  background: #6725E8;
}

.lib-count {
  margin: 12px 0 6px;
  font-size: 12px;
  color: #898493;
}

.lib-list {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.lib-card {
  padding: 12px 14px;
}

.lib-card-top {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.lib-card-title {
  margin-top: 6px;
  font-size: 16px;
  font-weight: 700;
  color: #211D29;
  overflow-wrap: anywhere;
}

.lib-card-body {
  display: -webkit-box;
  margin-top: 6px;
  overflow: hidden;
  -webkit-line-clamp: 2;
  font-size: 13px;
  line-height: 1.6;
  color: #5C708E;
  overflow-wrap: anywhere;
  -webkit-box-orient: vertical;
}

.lib-card-meta {
  display: flex;
  gap: 12px;
  margin-top: 8px;
  font-size: 12px;
  color: #898493;
}

.lib-empty {
  margin-top: 30px;
}

.tag-purple {
  color: #6725E8;
  background: #EFE7FF;
}
</style>
