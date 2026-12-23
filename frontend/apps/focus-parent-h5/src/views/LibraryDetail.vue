<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showToast } from 'vant';
import type { ParentGuidance } from '#/api/parent';
import { getParentLibraryDetailApi, parentMediaUrl } from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const route = useRoute();
const router = useRouter();
const store = useParentStore();
const loading = ref(true);
const detail = ref<ParentGuidance | null>(null);
const failed = ref(false);
const favorited = ref(false);

const mediaItems = computed(() => {
  if (!detail.value) return [];
  return detail.value.mediaIds.map((id) => ({
    id,
    video: /\.(mp4|mov|m4v|webm|3gp)$/i.test(id),
    url: parentMediaUrl(id),
  }));
});
const paragraphs = computed(() =>
  (detail.value?.body || '')
    .split(/\n+/)
    .map((line) => line.trim())
    .filter(Boolean),
);

function copyText(text: string) {
  try {
    void navigator.clipboard?.writeText(text);
  } catch {
    // ignore
  }
}

async function share() {
  if (!detail.value) return;
  const url = `${window.location.origin}/parent/library/${detail.value.id}`;
  const data = { title: detail.value.title, text: detail.value.title, url };
  try {
    if (navigator.share) {
      await navigator.share(data);
      return;
    }
  } catch {
    // 用户取消系统分享时回退为复制链接
  }
  copyText(url);
  showToast('链接已复制，可分享给家人');
}

function toggleFavorite() {
  if (!detail.value) return;
  const key = 'focus_parent_library_favs';
  const ids: number[] = JSON.parse(localStorage.getItem(key) || '[]');
  const idx = ids.indexOf(detail.value.id);
  if (idx >= 0) {
    ids.splice(idx, 1);
    favorited.value = false;
    showToast('已取消收藏');
  } else {
    ids.push(detail.value.id);
    favorited.value = true;
    showToast('已收藏');
  }
  localStorage.setItem(key, JSON.stringify(ids));
}

onMounted(async () => {
  await store.ensureSession().catch(() => {});
  const id = String(route.params.id || '');
  try {
    detail.value = await getParentLibraryDetailApi(id);
    const ids: number[] = JSON.parse(localStorage.getItem('focus_parent_library_favs') || '[]');
    favorited.value = ids.includes(detail.value.id);
  } catch {
    failed.value = true;
  } finally {
    loading.value = false;
  }
});
</script>

<template>
  <div class="page">
    <van-nav-bar title="指导详情" fixed left-arrow placeholder @click-left="router.back()" />

    <div v-if="loading" class="empty-box">
      <van-loading size="22" color="#6725E8">加载中…</van-loading>
    </div>
    <div v-else-if="failed || !detail" class="empty-box lib-failed">
      <van-icon name="warning-o" style="font-size: 42px; color: #FF9F18" />
      <div style="margin-top: 8px">指导内容不存在或已下架</div>
      <van-button class="lib-back-btn" plain round size="small" style="margin-top: 14px" @click="router.replace('/library')">
        返回指导库
      </van-button>
    </div>
    <div v-else class="page-pad guide-detail">
      <div class="guide-head">
        <div class="guide-tags">
          <span class="tag tag-green">{{ detail.dimensionLabel }}</span>
          <span class="tag tag-blue">{{ detail.contentTypeLabel }}</span>
          <span v-if="detail.aiFlag === '1' || detail.isAiGenerated === '1'" class="tag guide-ai-tag">AI 生成</span>
        </div>
        <h1 class="guide-title">{{ detail.title }}</h1>
        <div class="guide-meta">
          <span>适用 {{ detail.ageRange }}</span>
          <span v-if="detail.sceneTags?.length">场景：{{ detail.sceneTags.join(' / ') }}</span>
          <span><van-icon name="eye-o" /> {{ detail.viewCount }}</span>
        </div>
      </div>

      <div v-if="mediaItems.length" class="guide-media">
        <div v-for="(m, idx) in mediaItems" :key="m.id" class="guide-media-item">
          <video v-if="m.video" :src="m.url" controls playsinline preload="metadata" />
          <img v-else :alt="`指导图片${idx + 1}`" :src="m.url" />
        </div>
      </div>

      <div class="card guide-body-card">
        <div class="guide-body-title">具体做法与注意事项</div>
        <p v-for="(p, idx) in paragraphs" :key="idx" class="guide-paragraph">{{ p }}</p>
      </div>

      <div class="card guide-note">
        本内容仅供家庭照护参考，不替代专业评估或诊疗；如孩子出现持续不适应及时咨询专业人员。
      </div>

      <div class="guide-actions">
        <van-button class="guide-fav-btn" :icon="favorited ? 'star' : 'star-o'" plain round type="primary" @click="toggleFavorite">
          {{ favorited ? '已收藏' : '收藏' }}
        </van-button>
        <van-button class="guide-share-btn" icon="share-o" round type="primary" @click="share">
          分享给家人
        </van-button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.guide-detail {
  padding-top: 12px;
}

.guide-head {
  padding: 14px 16px;
  background: linear-gradient(135deg, #6725E8, #8B4BF2);
  border-radius: 14px;
}

.guide-head .tag {
  background: rgb(255 255 255 / 88%);
}

.guide-ai-tag {
  color: #6725E8 !important;
}

.guide-title {
  margin: 8px 0 0;
  font-size: 20px;
  line-height: 1.4;
  color: #FFFFFF;
  overflow-wrap: anywhere;
}

.guide-meta {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  margin-top: 8px;
  font-size: 12px;
  color: rgb(255 255 255 / 90%);
}

.guide-media {
  display: flex;
  flex-direction: column;
  gap: 10px;
  margin-top: 12px;
}

.guide-media-item {
  overflow: hidden;
  background: #000000;
  border-radius: 12px;
}

.guide-media-item img,
.guide-media-item video {
  display: block;
  width: 100%;
  max-height: 360px;
  object-fit: contain;
}

.guide-body-card {
  padding: 14px;
  margin-top: 12px;
}

.guide-body-title {
  margin-bottom: 8px;
  font-size: 15px;
  font-weight: 700;
  color: #211D29;
}

.guide-paragraph {
  margin: 0 0 8px;
  font-size: 14px;
  line-height: 1.85;
  color: #46546B;
  overflow-wrap: anywhere;
  white-space: pre-wrap;
}

.guide-note {
  padding: 12px 14px;
  margin-top: 12px;
  font-size: 12px;
  line-height: 1.7;
  color: #6E5C00;
  background: #FFF4C2;
  border-style: dashed;
}

.guide-actions {
  display: flex;
  gap: 10px;
  margin-top: 14px;
}

.guide-actions > * {
  flex: 1;
}

.lib-failed {
  margin-top: 60px;
}
</style>
