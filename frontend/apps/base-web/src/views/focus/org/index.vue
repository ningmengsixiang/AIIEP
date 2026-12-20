<script lang="ts" setup>
import type { BaseTone } from '@base/ui-kit';

import type { FocusOrgProfile } from '#/api/focus/org';
import type { DictDataItem } from '#/api/system/dict';

import { computed, onMounted, reactive, ref } from 'vue';

import { useAccessStore } from '@vben/stores';

import { BasePage, BaseStatusTag } from '@base/ui-kit';
import {
  Alert,
  Button,
  DatePicker,
  Form,
  FormItem,
  Input,
  message,
  Spin,
  Textarea,
} from 'ant-design-vue';

import {
  getAgreementRemindDaysApi,
  getOrgProfileApi,
  updateOrgProfileApi,
} from '#/api/focus/org';
import { getDictsApi, toOptions } from '#/api/system/dict';

defineOptions({ name: 'FocusOrgProfile' });

interface OrgProfileForm {
  address: string;
  agreementEnd?: string;
  agreementNo: string;
  agreementStart?: string;
  contactName: string;
  contactPhone: string;
  intro: string;
  legalPerson: string;
  levelCode?: string;
  licenseNo: string;
  orgName: string;
  orgType?: string;
}

interface AgreementStatus {
  alertType: 'error' | 'info' | 'success' | 'warning';
  hint: string;
  text: string;
  tone: BaseTone;
}

const accessStore = useAccessStore();
const canEdit = computed(() => {
  const codes = accessStore.accessCodes ?? [];
  return codes.includes('*:*:*') || codes.includes('focus:org:edit');
});

const loading = ref(false);
const saving = ref(false);
const remindDays = ref(30);
const orgTypeOptions = ref<{ label: string; value: string }[]>([]);
const levelOptions = ref<{ label: string; value: string }[]>([]);

const form = reactive<OrgProfileForm>({
  address: '',
  agreementEnd: undefined,
  agreementNo: '',
  agreementStart: undefined,
  contactName: '',
  contactPhone: '',
  intro: '',
  legalPerson: '',
  levelCode: undefined,
  licenseNo: '',
  orgName: '',
  orgType: undefined,
});

function fillForm(data?: FocusOrgProfile) {
  form.address = data?.address ?? '';
  form.agreementEnd = data?.agreementEnd || undefined;
  form.agreementNo = data?.agreementNo ?? '';
  form.agreementStart = data?.agreementStart || undefined;
  form.contactName = data?.contactName ?? '';
  form.contactPhone = data?.contactPhone ?? '';
  form.intro = data?.intro ?? '';
  form.legalPerson = data?.legalPerson ?? '';
  form.levelCode = data?.levelCode || undefined;
  form.licenseNo = data?.licenseNo ?? '';
  form.orgName = data?.orgName ?? '';
  form.orgType = data?.orgType || undefined;
}

/** 定点协议状态（AC-25：到期前 remindDays 天内提醒，超过到期日显示「已过期」） */
const agreementStatus = computed<AgreementStatus>(() => {
  const end = form.agreementEnd;
  const endTime = end ? new Date(`${end}T00:00:00`).getTime() : Number.NaN;
  if (!end || Number.isNaN(endTime)) {
    return {
      alertType: 'info',
      hint: '未填写定点协议有效期，不参与到期提醒。',
      text: '未设置',
      tone: 'blue',
    };
  }
  const today = new Date();
  today.setHours(0, 0, 0, 0);
  const days = Math.round((endTime - today.getTime()) / 86_400_000);
  if (days < 0) {
    return {
      alertType: 'error',
      hint: `定点协议已于 ${end} 过期（已过期 ${-days} 天），请尽快办理续签。`,
      text: '已过期',
      tone: 'red',
    };
  }
  if (days <= remindDays.value) {
    return {
      alertType: 'warning',
      hint: `定点协议将在 ${remindDays.value} 天内到期（${end}，剩余 ${days} 天），请及时续签。`,
      text: `即将到期（剩余 ${days} 天）`,
      tone: 'orange',
    };
  }
  return {
    alertType: 'success',
    hint: `定点协议有效期至 ${end}（剩余 ${days} 天）。`,
    text: '有效',
    tone: 'green',
  };
});

async function loadProfile() {
  loading.value = true;
  try {
    const [profile, orgTypes, levels, days] = await Promise.all([
      getOrgProfileApi(),
      getDictsApi('focus_org_type').catch((): DictDataItem[] => []),
      getDictsApi('focus_org_level').catch((): DictDataItem[] => []),
      getAgreementRemindDaysApi(),
    ]);
    orgTypeOptions.value = toOptions(orgTypes);
    levelOptions.value = toOptions(levels);
    remindDays.value = days;
    fillForm(profile);
  } catch {
    message.error('机构资料加载失败');
  } finally {
    loading.value = false;
  }
}

async function save() {
  if (!canEdit.value) {
    return;
  }
  if (!form.orgName.trim()) {
    message.warning('请填写机构名称');
    return;
  }
  if (!form.orgType) {
    message.warning('请选择机构类型');
    return;
  }
  if (
    form.agreementStart &&
    form.agreementEnd &&
    form.agreementEnd < form.agreementStart
  ) {
    message.warning('协议结束日期不能早于开始日期');
    return;
  }
  saving.value = true;
  try {
    await updateOrgProfileApi({
      address: form.address.trim(),
      agreementEnd: form.agreementEnd || undefined,
      agreementNo: form.agreementNo.trim(),
      agreementStart: form.agreementStart || undefined,
      contactName: form.contactName.trim(),
      contactPhone: form.contactPhone.trim(),
      intro: form.intro.trim(),
      legalPerson: form.legalPerson.trim(),
      levelCode: form.levelCode || undefined,
      licenseNo: form.licenseNo.trim(),
      orgName: form.orgName.trim(),
      orgType: form.orgType,
    });
    message.success('机构资料已保存');
    await loadProfile();
  } finally {
    saving.value = false;
  }
}

onMounted(loadProfile);
</script>

<template>
  <BasePage>
    <div class="base-action-bar">
      <Button v-if="canEdit" :loading="saving" type="primary" @click="save">
        保存
      </Button>
      <Button :loading="loading" @click="loadProfile">重新加载</Button>
      <span class="base-action-bar__tip">
        机构资料与定点信息（F1.1）
        <template v-if="!canEdit">· 当前账号只读</template>
      </span>
    </div>

    <Spin :spinning="loading">
      <Alert
        class="mb-4"
        :description="agreementStatus.hint"
        :type="agreementStatus.alertType"
        show-icon
      >
        <template #message>
          <span class="font-medium">定点协议状态</span>
          <BaseStatusTag
            class="ml-2"
            :text="agreementStatus.text"
            :tone="agreementStatus.tone"
          />
        </template>
      </Alert>

      <Form layout="vertical">
        <div class="base-form-grid-4">
          <FormItem label="机构名称" required>
            <Input
              v-model:value="form.orgName"
              :disabled="!canEdit"
              :maxlength="100"
              placeholder="请输入机构名称"
            />
          </FormItem>
          <FormItem label="机构类型" required>
            <Select
              v-model:value="form.orgType"
              :disabled="!canEdit"
              :options="orgTypeOptions"
              placeholder="请选择机构类型"
            />
          </FormItem>
          <FormItem label="定点等级">
            <Select
              v-model:value="form.levelCode"
              allow-clear
              :disabled="!canEdit"
              :options="levelOptions"
              placeholder="请选择定点等级"
            />
          </FormItem>
          <FormItem label="负责人">
            <Input
              v-model:value="form.legalPerson"
              :disabled="!canEdit"
              :maxlength="50"
              placeholder="请输入负责人"
            />
          </FormItem>
          <FormItem label="联系人">
            <Input
              v-model:value="form.contactName"
              :disabled="!canEdit"
              :maxlength="50"
              placeholder="请输入联系人"
            />
          </FormItem>
          <FormItem label="联系电话">
            <Input
              v-model:value="form.contactPhone"
              :disabled="!canEdit"
              :maxlength="30"
              placeholder="请输入联系电话"
            />
          </FormItem>
          <FormItem label="执业/办学许可证号">
            <Input
              v-model:value="form.licenseNo"
              :disabled="!canEdit"
              :maxlength="50"
              placeholder="请输入许可证号"
            />
          </FormItem>
          <FormItem label="定点协议编号">
            <Input
              v-model:value="form.agreementNo"
              :disabled="!canEdit"
              :maxlength="50"
              placeholder="请输入定点协议编号"
            />
          </FormItem>
          <FormItem label="协议开始日期">
            <DatePicker
              v-model:value="form.agreementStart"
              class="w-full"
              :disabled="!canEdit"
              placeholder="请选择开始日期"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="协议结束日期">
            <DatePicker
              v-model:value="form.agreementEnd"
              class="w-full"
              :disabled="!canEdit"
              placeholder="请选择结束日期"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem class="base-col-span-2" label="地址">
            <Input
              v-model:value="form.address"
              :disabled="!canEdit"
              :maxlength="200"
              placeholder="请输入地址"
            />
          </FormItem>
          <FormItem class="base-col-span-full" label="简介">
            <Textarea
              v-model:value="form.intro"
              :disabled="!canEdit"
              :maxlength="500"
              :rows="3"
              placeholder="请输入机构简介"
            />
          </FormItem>
        </div>
      </Form>
    </Spin>
  </BasePage>
</template>
