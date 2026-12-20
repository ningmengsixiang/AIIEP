<script lang="ts" setup>
import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { SysTenant, SysTenantPackage } from '#/api/tenant';

import { onMounted, reactive, ref } from 'vue';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  DatePicker,
  Form,
  FormItem,
  Input,
  InputNumber,
  InputPassword,
  message,
  Modal,
  Select,
  Textarea,
} from 'ant-design-vue';

import {
  addTenantApi,
  changeTenantStatusApi,
  deleteTenantApi,
  getTenantListApi,
  getTenantPackageSelectListApi,
  syncTenantConfigApi,
  syncTenantDictApi,
  syncTenantPackageApi,
  updateTenantApi,
} from '#/api/tenant';
import { downloadFile } from '#/utils/download';

defineOptions({ name: 'SystemTenant' });

const refreshKey = ref(0);
const pageRef = ref<InstanceType<typeof BaseSearchTablePage>>();

const packages = ref<SysTenantPackage[]>([]);
onMounted(async () => {
  packages.value = await getTenantPackageSelectListApi();
});

const formOptions: VbenFormProps = {
  collapsed: true,
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入租户号' },
      fieldName: 'tenantId',
      label: '租户号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入企业名称' },
      fieldName: 'companyName',
      label: '企业名称',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入联系人' },
      fieldName: 'contactUserName',
      label: '联系人',
    },
    {
      component: 'Select',
      componentProps: {
        allowClear: true,
        options: [
          { label: '正常', value: '0' },
          { label: '停用', value: '1' },
        ],
        placeholder: '请选择状态',
      },
      fieldName: 'status',
      label: '状态',
    },
  ],
  showCollapseButton: true,
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { title: '序号', type: 'seq', width: 60 },
    { field: 'tenantId', title: '租户号', width: 120 },
    { field: 'companyName', title: '企业名称', minWidth: 180 },
    { field: 'contactUserName', title: '联系人', width: 110 },
    { field: 'contactPhone', title: '联系电话', width: 130 },
    { field: 'packageName', title: '租户套餐', width: 140 },
    { field: 'accountCount', title: '账号额度', width: 90 },
    { field: 'expireTime', title: '过期时间', width: 170 },
    {
      field: 'status',
      slots: { default: 'status' },
      title: '状态',
      width: 90,
    },
    { field: 'createTime', title: '创建时间', width: 170 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 250,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getTenantListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

const modalOpen = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);
const tenantForm = reactive({
  accountCount: -1,
  address: '',
  companyName: '',
  contactPhone: '',
  contactUserName: '',
  domain: '',
  expireTime: undefined as string | undefined,
  intro: '',
  licenseNumber: '',
  packageId: undefined as number | undefined,
  password: '',
  remark: '',
  status: '0',
  tenantId: '',
  username: '',
});

function resetForm() {
  Object.assign(tenantForm, {
    accountCount: -1,
    address: '',
    companyName: '',
    contactPhone: '',
    contactUserName: '',
    domain: '',
    expireTime: undefined,
    intro: '',
    licenseNumber: '',
    packageId: undefined,
    password: '',
    remark: '',
    status: '0',
    tenantId: '',
    username: '',
  });
}

function openCreate() {
  editingId.value = null;
  resetForm();
  modalOpen.value = true;
}

function openEdit(row: SysTenant) {
  editingId.value = row.id;
  Object.assign(tenantForm, {
    accountCount: row.accountCount ?? -1,
    address: row.address ?? '',
    companyName: row.companyName ?? '',
    contactPhone: row.contactPhone ?? '',
    contactUserName: row.contactUserName ?? '',
    domain: row.domain ?? '',
    expireTime: row.expireTime || undefined,
    intro: row.intro ?? '',
    licenseNumber: row.licenseNumber ?? '',
    packageId: row.packageId,
    password: '',
    remark: row.remark ?? '',
    status: row.status ?? '0',
    tenantId: row.tenantId,
    username: '',
  });
  modalOpen.value = true;
}

async function submitTenant() {
  if (
    !tenantForm.tenantId.trim() ||
    !tenantForm.companyName.trim() ||
    !tenantForm.contactUserName.trim() ||
    !tenantForm.contactPhone.trim() ||
    !tenantForm.packageId
  ) {
    message.warning('请填写租户号、企业名称、联系人、联系电话并选择套餐');
    return;
  }
  if (
    !editingId.value &&
    (!tenantForm.username.trim() || !tenantForm.password)
  ) {
    message.warning('请填写租户管理员账号与密码');
    return;
  }
  saving.value = true;
  try {
    const payload: Record<string, any> = {
      accountCount: tenantForm.accountCount ?? -1,
      address: tenantForm.address.trim(),
      companyName: tenantForm.companyName.trim(),
      contactPhone: tenantForm.contactPhone.trim(),
      contactUserName: tenantForm.contactUserName.trim(),
      domain: tenantForm.domain.trim(),
      expireTime: tenantForm.expireTime || undefined,
      intro: tenantForm.intro.trim(),
      licenseNumber: tenantForm.licenseNumber.trim(),
      packageId: tenantForm.packageId,
      remark: tenantForm.remark.trim(),
      status: tenantForm.status,
      tenantId: tenantForm.tenantId.trim(),
    };
    if (editingId.value) {
      await updateTenantApi({ id: editingId.value, ...payload });
      message.success('租户已更新');
    } else {
      await addTenantApi({
        ...payload,
        username: tenantForm.username.trim(),
        password: tenantForm.password,
      });
      message.success('租户已新增,可用新租户号与管理员账号登录');
    }
    modalOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}

function confirmDelete(row: SysTenant) {
  Modal.confirm({
    content: `确认删除租户「${row.companyName}」(${row.tenantId})?`,
    okType: 'danger',
    title: '删除租户',
    onOk: async () => {
      await deleteTenantApi(row.id);
      message.success('租户已删除');
      refreshKey.value++;
    },
  });
}

function confirmChangeStatus(row: SysTenant) {
  const next = row.status === '0' ? '1' : '0';
  Modal.confirm({
    content: `确认${next === '0' ? '启用' : '停用'}租户「${row.companyName}»?`,
    title: '变更状态',
    onOk: async () => {
      await changeTenantStatusApi(row.id, next);
      message.success('状态已变更');
      refreshKey.value++;
    },
  });
}

const syncOpen = ref(false);
const syncing = ref(false);
const syncRow = ref<null | SysTenant>(null);
const syncPackageId = ref<number | undefined>();

function openSync(row: SysTenant) {
  syncRow.value = row;
  syncPackageId.value = row.packageId;
  syncOpen.value = true;
}

async function submitSync() {
  if (!syncRow.value || !syncPackageId.value) {
    message.warning('请选择租户套餐');
    return;
  }
  syncing.value = true;
  try {
    await syncTenantPackageApi(syncRow.value.tenantId, syncPackageId.value);
    message.success('租户套餐已同步');
    syncOpen.value = false;
    refreshKey.value++;
  } finally {
    syncing.value = false;
  }
}

function confirmSyncDict() {
  Modal.confirm({
    content: '将当前租户的字典数据同步到所有租户,确认执行?',
    title: '同步租户字典',
    onOk: async () => {
      await syncTenantDictApi();
      message.success('租户字典已同步');
    },
  });
}

function confirmSyncConfig() {
  Modal.confirm({
    content: '将当前租户的参数配置同步到所有租户,确认执行?',
    title: '同步租户参数',
    onOk: async () => {
      await syncTenantConfigApi();
      message.success('租户参数已同步');
    },
  });
}

async function exportTenants() {
  const values = (await pageRef.value?.searchFormApi.getValues()) ?? {};
  await downloadFile('/system/tenant/export', `tenant_${Date.now()}.xlsx`, {
    method: 'POST',
    params: values,
  });
}
</script>

<template>
  <BaseSearchTablePage
    ref="pageRef"
    :key="refreshKey"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openCreate">新增租户</Button>
      <Button @click="exportTenants">导出</Button>
      <Button @click="confirmSyncDict">同步字典</Button>
      <Button @click="confirmSyncConfig">同步参数</Button>
    </template>
    <template #status="{ row }">
      <BaseStatusTag
        :semantic="row.status === '0' ? 'positive' : 'risk'"
        :text="row.status === '0' ? '正常' : '停用'"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button size="small" type="link" @click="openSync(row)">同步套餐</Button>
      <Button size="small" type="link" @click="confirmChangeStatus(row)">
        {{ row.status === '0' ? '停用' : '启用' }}
      </Button>
      <Button danger size="small" type="link" @click="confirmDelete(row)">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="modalOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editingId ? `编辑租户 · ${tenantForm.companyName}` : '新增租户'"
    wrap-class-name="base-modal-lg"
    @ok="submitTenant"
  >
    <Form layout="vertical">
      <div class="base-form-grid-3">
        <FormItem label="租户号" required>
          <Input
            v-model:value="tenantForm.tenantId"
            :disabled="!!editingId"
            :maxlength="20"
            placeholder="请输入租户号(登录时使用)"
          />
        </FormItem>
        <FormItem label="企业名称" required>
          <Input
            v-model:value="tenantForm.companyName"
            :maxlength="100"
            placeholder="请输入企业名称"
          />
        </FormItem>
        <FormItem label="租户套餐" required>
          <Select
            v-model:value="tenantForm.packageId"
            :options="
              packages.map((p) => ({
                label: p.packageName,
                value: p.packageId,
              }))
            "
            placeholder="请选择租户套餐"
          />
        </FormItem>
        <FormItem label="联系人" required>
          <Input
            v-model:value="tenantForm.contactUserName"
            :maxlength="30"
            placeholder="请输入联系人"
          />
        </FormItem>
        <FormItem label="联系电话" required>
          <Input
            v-model:value="tenantForm.contactPhone"
            :maxlength="20"
            placeholder="请输入联系电话"
          />
        </FormItem>
        <FormItem label="过期时间">
          <DatePicker
            v-model:value="tenantForm.expireTime"
            placeholder="请选择过期时间"
            show-time
            value-format="YYYY-MM-DD HH:mm:ss"
          />
        </FormItem>
        <template v-if="!editingId">
          <FormItem label="管理员账号" required>
            <Input
              v-model:value="tenantForm.username"
              :maxlength="30"
              placeholder="请输入租户管理员账号"
            />
          </FormItem>
          <FormItem label="管理员密码" required>
            <InputPassword
              v-model:value="tenantForm.password"
              :maxlength="50"
              placeholder="请输入租户管理员密码"
            />
          </FormItem>
        </template>
        <FormItem label="账号数量上限">
          <InputNumber
            v-model:value="tenantForm.accountCount"
            :min="-1"
            :precision="0"
            placeholder="-1 表示不限"
          />
        </FormItem>
        <FormItem label="统一社会信用代码">
          <Input
            v-model:value="tenantForm.licenseNumber"
            :maxlength="50"
            placeholder="请输入统一社会信用代码"
          />
        </FormItem>
        <FormItem label="绑定域名">
          <Input
            v-model:value="tenantForm.domain"
            :maxlength="100"
            placeholder="请输入绑定域名"
          />
        </FormItem>
        <FormItem label="企业地址">
          <Input
            v-model:value="tenantForm.address"
            :maxlength="200"
            placeholder="请输入企业地址"
          />
        </FormItem>
        <FormItem label="状态">
          <Select
            v-model:value="tenantForm.status"
            :options="[
              { label: '正常', value: '0' },
              { label: '停用', value: '1' },
            ]"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="企业简介">
          <Textarea
            v-model:value="tenantForm.intro"
            :maxlength="500"
            :rows="2"
            placeholder="请输入企业简介"
          />
        </FormItem>
        <FormItem class="base-col-span-full" label="备注">
          <Textarea
            v-model:value="tenantForm.remark"
            :maxlength="500"
            :rows="2"
            placeholder="请输入备注"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>

  <Modal
    v-model:open="syncOpen"
    :confirm-loading="syncing"
    ok-text="同步"
    :title="`同步套餐 · ${syncRow?.companyName ?? ''}`"
    wrap-class-name="base-modal-sm"
    @ok="submitSync"
  >
    <Form layout="vertical">
      <div class="base-form-grid-1">
        <FormItem label="租户套餐" required>
          <Select
            v-model:value="syncPackageId"
            :options="
              packages.map((p) => ({
                label: p.packageName,
                value: p.packageId,
              }))
            "
            placeholder="请选择要同步的套餐"
          />
        </FormItem>
      </div>
    </Form>
  </Modal>
</template>
