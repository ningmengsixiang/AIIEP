<template>
  <div class="page">
    <van-nav-bar
      title="绑定儿童"
      :left-arrow="store.children.length > 0"
      fixed
      placeholder
      :right-text="store.children.length > 0 ? '进入首页' : '退出登录'"
      @click-left="router.back()"
      @click-right="onRightClick"
    />

    <div class="hero" style="padding-top: 18px">
      <div class="hero-brand">
        <span class="hero-brand-dot" />
        云端同行 · 家长端
      </div>
      <div class="hero-title">绑定我的孩子</div>
      <div class="hero-sub">仅展示本人已绑定儿童的数据，其他儿童信息不可见</div>
    </div>

    <div class="page-pad" style="margin-top: 14px">
      <div class="card">
        <div class="section-title" style="margin-top: 0">
          <span>添加儿童</span>
          <span class="tag tag-green">绑定码一次性有效</span>
        </div>

        <van-tabs v-model:active="sourceIndex" shrink color="#1f8a70" title-active-color="#1f8a70">
          <van-tab title="邀请码" name="1" />
          <van-tab title="扫码" name="2" />
          <van-tab title="治疗师派发码" name="3" />
        </van-tabs>

        <p class="bind-help" style="margin-top: 12px">
          {{ sourceHelp }}
        </p>
        <div class="code-input">
          <van-field
            v-model="code"
            maxlength="16"
            placeholder="请输入 8 位绑定码"
            clearable
            center
            :border="false"
            @keyup.enter="onBind"
          >
            <template #left-icon>
              <van-icon name="coupon-o" style="margin-right: 4px; color: #1f8a70" />
            </template>
          </van-field>
        </div>
        <van-button
          type="primary"
          block
          style="margin-top: 12px"
          :loading="binding"
          :disabled="!code.trim()"
          @click="onBind"
        >
          绑定儿童
        </van-button>
        <p class="bind-help">
          绑定码由儿童所属机构的治疗师 / 医师生成，有效期默认 7 天且仅可使用一次；过期或已使用的绑定码将提示失效。
        </p>
      </div>

      <div class="section-title">
        <span>已绑定儿童</span>
        <small>{{ store.children.length }} 名</small>
      </div>

      <div v-if="store.children.length === 0" class="card empty-box">
        <van-icon name="friends-o" />
        <div>还没有绑定儿童</div>
        <div class="tiny" style="margin-top: 6px">请输入治疗师提供的绑定码完成绑定</div>
      </div>

      <div v-for="child in store.children" :key="child.bindingId" class="card bind-card" :data-child-id="child.childId">
        <div class="child-card-head">
          <div>
            <div class="child-card-name">
              {{ child.nameMask }}
              <span class="tag" :class="child.isPrimary ? 'tag-green' : 'tag-gray'" style="margin-left: 6px">
                {{ child.isPrimaryLabel }}
              </span>
            </div>
            <div class="child-card-meta">
              <div>
                档案号 {{ child.childNo }}
                <template v-if="child.age !== undefined && child.age !== null"> · {{ child.age }} 岁</template>
                <template v-if="child.genderLabel"> · {{ child.genderLabel }}</template>
              </div>
              <div>所属机构：{{ child.institutionName || '—' }}</div>
              <div>绑定方式：{{ child.bindSourceLabel }} · {{ formatTime(child.bindAt) }}</div>
              <div v-if="child.childStatus !== '1'" class="tiny" style="color: #b4650e">
                儿童档案状态：{{ child.childStatusLabel }}
              </div>
            </div>
          </div>
          <span class="tag" :class="child.isPrimary ? 'tag-blue' : 'tag-orange'">
            {{ child.isPrimary ? '主监护人' : '普通监护人' }}
          </span>
        </div>

        <div class="scope-tags" style="margin-top: 10px">
          <span v-for="label in child.permissionLabels" :key="label" class="tag tag-gray">{{ label }}</span>
        </div>

        <div class="child-card-actions">
          <van-button
            v-if="!child.isPrimary"
            size="small"
            type="primary"
            plain
            :loading="primaryLoadingId === child.bindingId"
            @click="onSetPrimary(child)"
          >
            设为主监护人
          </van-button>
          <van-button
            size="small"
            plain
            type="danger"
            :loading="unbindLoading"
            @click="openUnbind(child)"
          >
            解绑儿童
          </van-button>
        </div>
      </div>

      <div v-if="store.children.length > 0" class="btn-row" style="margin-top: 16px">
        <van-button type="primary" block @click="router.push('/home')">进入首页</van-button>
      </div>
    </div>

    <van-popup v-model:show="showUnbind" round position="bottom">
      <div style="padding: 18px 18px calc(18px + env(safe-area-inset-bottom))">
        <div style=" margin-bottom: 8px;font-size: 18px; font-weight: 700">确认解绑该儿童？</div>
        <p class="tiny" style="margin: 0 0 12px; line-height: 1.8">
          解绑后您将无法继续查看 {{ unbindTarget?.nameMask }}（{{ unbindTarget?.childNo }}）的家长端数据，历史记录由机构保留；
          如您是主监护人且存在其他监护人，对方将顺位成为主监护人。
        </p>
        <van-field
          v-model="unbindReason"
          label="解绑原因（选填）"
          label-width="110"
          placeholder="例如：不再由我照护"
          maxlength="200"
          style=" margin-bottom: 12px;border: 1px solid #e6ece9; border-radius: 12px"
        />
        <van-checkbox v-model="unbindConfirm" icon-size="18px" checked-color="#e05a4f" style="margin-bottom: 14px">
          我已确认解绑，并知晓解绑后不可查看该儿童数据
        </van-checkbox>
        <div class="btn-row">
          <van-button plain @click="showUnbind = false">取消</van-button>
          <van-button
            type="danger"
            :disabled="!unbindConfirm"
            :loading="unbindLoading"
            @click="onUnbind"
          >
            确认解绑
          </van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';
import { showConfirmDialog, showFailToast, showSuccessToast } from 'vant';

import {
  bindChildApi,
  setPrimaryApi,
  unbindChildApi,
  type ParentChild,
} from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const route = useRoute();
const router = useRouter();
const store = useParentStore();

const sourceIndex = ref<'1' | '2' | '3'>('1');
const code = ref('');
const binding = ref(false);
const primaryLoadingId = ref<number | null>(null);
const showUnbind = ref(false);
const unbindTarget = ref<ParentChild | null>(null);
const unbindReason = ref('');
const unbindConfirm = ref(false);
const unbindLoading = ref(false);

const sourceHelp = computed(() => {
  if (sourceIndex.value === '2') {
    return '请使用手机相机扫描治疗师出示的二维码，或粘贴二维码中的绑定码后点击绑定。';
  }
  if (sourceIndex.value === '3') {
    return '请输入治疗师 / 医师在机构端为您派发的绑定码（一次性有效）。';
  }
  return '请输入机构提供的家长邀请码（默认 7 天内有效，仅可使用一次）。';
});

onMounted(async () => {
  const queryCode = String(route.query.code || '');
  const querySource = String(route.query.source || '');
  if (queryCode) {
    code.value = queryCode.toUpperCase();
  }
  if (querySource === '2' || querySource === '3') {
    sourceIndex.value = querySource;
  }
  try {
    await store.fetchChildren();
  } catch (e: any) {
    showFailToast(e.message || '加载绑定列表失败');
  }
});

function formatTime(value?: string) {
  if (!value) return '—';
  return value.replace('T', ' ').slice(0, 16);
}

async function onBind() {
  const value = code.value.trim().toUpperCase();
  if (!value) {
    showFailToast('请输入绑定码');
    return;
  }
  binding.value = true;
  try {
    const child = await bindChildApi({ code: value, source: sourceIndex.value });
    await store.fetchChildren();
    store.setActiveChild(child.childId);
    code.value = '';
    showSuccessToast('绑定成功');
  } catch (e: any) {
    showFailToast(e.message || '绑定失败，请检查绑定码是否有效');
  } finally {
    binding.value = false;
  }
}

async function onSetPrimary(child: ParentChild) {
  try {
    await showConfirmDialog({
      title: '设为主监护人',
      message: `确认将 ${child.nameMask} 的主监护人变更为您吗？原主监护人将自动降为普通监护人。`,
      confirmButtonText: '确认设置',
      confirmButtonColor: '#1f8a70',
    });
  } catch {
    return;
  }
  primaryLoadingId.value = child.bindingId;
  try {
    await setPrimaryApi(child.bindingId);
    await store.fetchChildren();
    await store.fetchProfile();
    showSuccessToast('已设为主监护人');
  } catch (e: any) {
    showFailToast(e.message || '设置失败');
  } finally {
    primaryLoadingId.value = null;
  }
}

function openUnbind(child: ParentChild) {
  unbindTarget.value = child;
  unbindReason.value = '';
  unbindConfirm.value = false;
  showUnbind.value = true;
}

async function onUnbind() {
  if (!unbindTarget.value || !unbindConfirm.value) {
    showFailToast('请先勾选确认解绑');
    return;
  }
  unbindLoading.value = true;
  try {
    await unbindChildApi(unbindTarget.value.bindingId, {
      confirm: true,
      reason: unbindReason.value.trim() || undefined,
    });
    showUnbind.value = false;
    showSuccessToast('已解绑');
    await store.fetchChildren();
    await store.fetchProfile();
    if (store.children.length === 0) {
      // 保持停留在绑定页，便于继续绑定
      store.sessionLoaded = true;
    }
  } catch (e: any) {
    showFailToast(e.message || '解绑失败');
  } finally {
    unbindLoading.value = false;
  }
}

async function onRightClick() {
  if (store.children.length > 0) {
    await router.push('/home');
    return;
  }
  try {
    await showConfirmDialog({
      title: '退出登录',
      message: '退出后将清空本地登录状态，确认退出吗？',
      confirmButtonText: '退出',
      confirmButtonColor: '#e05a4f',
    });
  } catch {
    return;
  }
  await store.logout();
  await router.replace('/login');
}
</script>