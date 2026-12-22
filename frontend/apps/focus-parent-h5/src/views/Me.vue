<template>
  <div class="page page-with-tab">
    <div class="hero" style="padding-bottom: 40px">
      <div class="hero-brand">
        <span class="hero-brand-dot" />
        云端同行 · 家长端
      </div>
      <div class="hero-title">我的</div>
      <div class="hero-sub">管理个人信息、提醒偏好与账号隐私</div>
    </div>

    <div class="page-pad">
      <div class="me-card">
        <div class="me-avatar">
          <van-icon name="user-o" />
        </div>
        <div style="flex: 1; min-width: 0">
          <div class="me-name">{{ profile?.name || '未填写姓名' }}</div>
          <div class="me-meta">
            {{ profile?.phoneMask }} · {{ profile?.relationLabel }}
            <span class="tag" :class="profile?.primaryGuardian ? 'tag-green' : 'tag-orange'" style="margin-left: 4px">
              {{ profile?.primaryGuardian ? '主监护人' : '普通监护人' }}
            </span>
          </div>
        </div>
        <van-button size="small" plain type="primary" @click="openEdit">编辑</van-button>
      </div>

      <div class="section-title">
        <span>我的儿童</span>
        <small @click="router.push('/bind')">管理绑定 <van-icon name="arrow" /></small>
      </div>
      <div v-if="store.children.length === 0" class="card card-tight tiny">
        尚未绑定儿童，<span style="color: #1f8a70" @click="router.push('/bind')">去绑定</span>
      </div>
      <div v-else class="card card-tight">
        <div v-for="(child, idx) in store.children" :key="child.bindingId" :style="idx > 0 ? 'margin-top: 12px; padding-top: 12px; border-top: 1px dashed #e6ece9' : ''">
          <div style="display: flex; gap: 8px; align-items: center; justify-content: space-between">
            <div>
              <div style="font-weight: 600">
                {{ child.nameMask }}
                <span class="tag" :class="child.isPrimary ? 'tag-green' : 'tag-gray'" style="margin-left: 6px">
                  {{ child.isPrimaryLabel }}
                </span>
              </div>
              <div class="tiny" style="margin-top: 3px">
                {{ child.childNo }} · {{ child.institutionName || '—' }}
              </div>
            </div>
            <van-icon name="arrow" color="#96a39e" @click="router.push('/bind')" />
          </div>
        </div>
      </div>

      <div class="section-title">服务与设置</div>
      <div class="menu-group">
        <van-cell title="消息中心" icon="bell-o" is-link :value="unread > 0 ? `${unread} 条未读` : ''" @click="router.push('/messages')" />
        <van-cell title="家长授权中心" icon="shield-o" is-link @click="router.push('/me/grants')" />
        <van-cell title="绑定儿童" icon="friends-o" is-link @click="router.push('/bind')" />
        <van-cell title="提醒偏好" icon="setting-o" is-link @click="openNotify" />
        <van-cell title="隐私与账号" icon="lock" is-link @click="router.push('/me/privacy')" />
      </div>

      <div class="menu-group">
        <van-cell title="居家指导库" icon="bookmark-o" is-link @click="router.push('/library')" />
        <van-cell title="远程督导" icon="service-o" is-link @click="router.push('/supervision')" />
        <van-cell title="成长报告与计划" icon="chart-trending-o" is-link @click="router.push('/report')" />
      </div>

      <div style="margin-top: 18px">
        <van-button block plain type="danger" @click="onLogout">退出登录</van-button>
      </div>
      <p class="tiny" style=" margin-top: 14px;text-align: center">
        云端同行家长端 {{ profile?.privacyPolicyVersion || 'v2.0' }} · 仅供家庭支持使用
      </p>
    </div>

    <!-- 编辑个人信息 -->
    <van-popup v-model:show="showEdit" round position="bottom">
      <div style="padding: 18px 18px calc(18px + env(safe-area-inset-bottom))">
        <div style=" margin-bottom: 12px;font-size: 18px; font-weight: 700">编辑个人信息</div>
        <van-field
          v-model="editName"
          label="姓名"
          placeholder="请输入姓名"
          maxlength="30"
          style=" margin-bottom: 12px;border: 1px solid #e6ece9; border-radius: 12px"
        />
        <div class="tiny" style="margin: 4px 2px 8px">与儿童关系</div>
        <van-radio-group v-model="editRelation" direction="horizontal">
          <van-radio name="1" checked-color="#1f8a70">父亲</van-radio>
          <van-radio name="2" checked-color="#1f8a70">母亲</van-radio>
          <van-radio name="3" checked-color="#1f8a70">祖辈</van-radio>
          <van-radio name="4" checked-color="#1f8a70">其他</van-radio>
        </van-radio-group>
        <div class="btn-row" style="margin-top: 16px">
          <van-button plain @click="showEdit = false">取消</van-button>
          <van-button type="primary" :loading="savingProfile" @click="saveProfile">保存</van-button>
        </div>
      </div>
    </van-popup>

    <!-- 提醒偏好 -->
    <van-popup v-model:show="showNotify" round position="bottom">
      <div style="padding: 18px 18px calc(18px + env(safe-area-inset-bottom))">
        <div style=" margin-bottom: 12px;font-size: 18px; font-weight: 700">提醒偏好</div>
        <van-cell title="开启提醒" center style=" padding-right: 0;padding-left: 0">
          <template #right-icon>
            <van-switch v-model="notify.enabled" size="24" active-color="#1f8a70" />
          </template>
        </van-cell>
        <div class="tiny" style="margin: 8px 0">提醒频率</div>
        <van-radio-group v-model="notify.frequency" direction="horizontal">
          <van-radio name="immediate" checked-color="#1f8a70">实时</van-radio>
          <van-radio name="daily" checked-color="#1f8a70">每日</van-radio>
          <van-radio name="weekly" checked-color="#1f8a70">每周</van-radio>
        </van-radio-group>
        <div class="btn-row" style="margin-top: 14px">
          <van-field
            v-model="notify.quietStart"
            label="静默开始"
            label-width="72"
            placeholder="21:00"
            style="border: 1px solid #e6ece9; border-radius: 12px"
          />
          <van-field
            v-model="notify.quietEnd"
            label="静默结束"
            label-width="72"
            placeholder="08:00"
            style="border: 1px solid #e6ece9; border-radius: 12px"
          />
        </div>
        <p class="tiny" style="margin: 8px 2px 0">静默时段内不发送模板消息（站内信不受限），时间格式为 HH:mm。</p>
        <van-cell title="站内消息" center style=" padding-right: 0;padding-left: 0; margin-top: 8px">
          <template #right-icon>
            <van-switch v-model="notify.inappEnabled" size="22" active-color="#1f8a70" />
          </template>
        </van-cell>
        <van-cell title="模板消息" center style=" padding-right: 0;padding-left: 0">
          <template #right-icon>
            <van-switch v-model="notify.templateEnabled" size="22" active-color="#1f8a70" />
          </template>
        </van-cell>
        <div class="btn-row" style="margin-top: 14px">
          <van-button plain @click="showNotify = false">取消</van-button>
          <van-button type="primary" :loading="savingNotify" @click="saveNotify">保存</van-button>
        </div>
      </div>
    </van-popup>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';
import { showConfirmDialog, showFailToast, showSuccessToast } from 'vant';

import { getMessagesApi, updateMeApi, updateNotifyPrefApi } from '#/api/parent';
import { useParentStore } from '#/stores/parent';

const router = useRouter();
const store = useParentStore();
const profile = computed(() => store.profile);

const unread = ref(0);
const showEdit = ref(false);
const editName = ref('');
const editRelation = ref('4');
const savingProfile = ref(false);
const showNotify = ref(false);
const savingNotify = ref(false);
const notify = reactive({
  enabled: true,
  frequency: 'daily',
  quietStart: '21:00',
  quietEnd: '08:00',
  inappEnabled: true,
  templateEnabled: true,
});

onMounted(async () => {
  try {
    await store.fetchProfile();
    const msgs = await getMessagesApi(true);
    unread.value = msgs.length;
  } catch {
    // ignore
  }
});

function openEdit() {
  editName.value = profile.value?.name || '';
  editRelation.value = profile.value?.relation || '4';
  showEdit.value = true;
}

async function saveProfile() {
  savingProfile.value = true;
  try {
    await updateMeApi({
      name: editName.value.trim() || undefined,
      relation: editRelation.value,
    });
    await store.fetchProfile();
    showEdit.value = false;
    showSuccessToast('已保存');
  } catch (e: any) {
    showFailToast(e.message || '保存失败');
  } finally {
    savingProfile.value = false;
  }
}

function openNotify() {
  const pref = profile.value?.notifyPref || {};
  notify.enabled = pref.enabled !== false;
  notify.frequency = pref.frequency || 'daily';
  notify.quietStart = pref.quietStart || '21:00';
  notify.quietEnd = pref.quietEnd || '08:00';
  notify.inappEnabled = pref.inappEnabled !== false;
  notify.templateEnabled = pref.templateEnabled !== false;
  showNotify.value = true;
}

async function saveNotify() {
  if (notify.enabled && (!/^([01]\d|2[0-3]):[0-5]\d$/.test(notify.quietStart) || !/^([01]\d|2[0-3]):[0-5]\d$/.test(notify.quietEnd))) {
    showFailToast('静默时段格式应为 HH:mm');
    return;
  }
  savingNotify.value = true;
  try {
    await updateNotifyPrefApi({
      enabled: notify.enabled,
      frequency: notify.frequency,
      quietStart: notify.quietStart,
      quietEnd: notify.quietEnd,
      inappEnabled: notify.inappEnabled,
      templateEnabled: notify.templateEnabled,
    });
    await store.fetchProfile();
    showNotify.value = false;
    showSuccessToast('提醒偏好已保存');
  } catch (e: any) {
    showFailToast(e.message || '保存失败');
  } finally {
    savingNotify.value = false;
  }
}

async function onLogout() {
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