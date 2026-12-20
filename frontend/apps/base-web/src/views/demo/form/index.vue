<script lang="ts" setup>
import type { BaseSemantic } from '@base/ui-kit';

import type { VbenFormProps } from '#/adapter/form';
import type { VxeTableGridOptions } from '#/adapter/vxe-table';
import type { TestContract } from '#/api/demo';

import { computed, onMounted, reactive, ref } from 'vue';
import { useRouter } from 'vue-router';

import { BaseSearchTablePage, BaseStatusTag } from '@base/ui-kit';
import {
  Button,
  DatePicker,
  Form,
  FormItem,
  Input,
  InputNumber,
  message,
  Modal,
  Select,
  Spin,
  Textarea,
  TreeSelect,
} from 'ant-design-vue';

import {
  addTestContractApi,
  deleteTestContractApi,
  getTestContractDetailApi,
  getTestContractListApi,
  updateTestContractApi,
} from '#/api/demo';
import { getDeptListApi, getUserOptionselectApi } from '#/api/system';
import { listToTree } from '#/utils/tree';

defineOptions({ name: 'DemoForm' });

const router = useRouter();
const tablePageRef = ref<InstanceType<typeof BaseSearchTablePage>>();
const refreshKey = ref(0);
const deptTree = ref<any[]>([]);
const userOptions = ref<{ label: string; value: number }[]>([]);

const contractTypeOptions = [
  { label: '销售合同', value: 'sales' },
  { label: '采购合同', value: 'purchase' },
  { label: '服务合同', value: 'service' },
  { label: '租赁合同', value: 'lease' },
  { label: '技术合同', value: 'tech' },
];
const contractStatusOptions = [
  { label: '草稿', value: '0' },
  { label: '审批中', value: '1' },
  { label: '已生效', value: '2' },
  { label: '已终止', value: '3' },
  { label: '已归档', value: '4' },
];
const riskLevelOptions = [
  { label: '低风险', value: '0' },
  { label: '中风险', value: '1' },
  { label: '高风险', value: '2' },
];
const performStatusOptions = [
  { label: '未开始', value: '0' },
  { label: '履约中', value: '1' },
  { label: '已完成', value: '2' },
  { label: '已终止', value: '3' },
];
const contractSourceOptions = [
  { label: '招投标', value: 'bid' },
  { label: '商务谈判', value: 'negotiation' },
  { label: '续签', value: 'renew' },
  { label: '框架协议', value: 'framework' },
];
const paymentMethodOptions = [
  { label: '银行转账', value: 'transfer' },
  { label: '承兑汇票', value: 'acceptance' },
  { label: '分期付款', value: 'installment' },
];
const paymentCycleOptions = [
  { label: '一次性', value: 'once' },
  { label: '按月', value: 'monthly' },
  { label: '按季', value: 'quarterly' },
  { label: '按年', value: 'yearly' },
];
const invoiceTypeOptions = [
  { label: '增值税专票', value: 'special' },
  { label: '增值税普票', value: 'normal' },
  { label: '电子发票', value: 'electronic' },
];
const acceptMethodOptions = [
  { label: '分阶段验收', value: 'phase' },
  { label: '到货验收', value: 'delivery' },
  { label: '服务验收', value: 'service' },
];
const renewFlagOptions = [
  { label: '否', value: '0' },
  { label: '是', value: '1' },
];

const contractStatusSemantic: Record<string, BaseSemantic> = {
  '0': 'neutral',
  '1': 'attention',
  '2': 'positive',
  '3': 'risk',
  '4': 'special',
};
const riskSemantic: Record<string, BaseSemantic> = {
  '0': 'positive',
  '1': 'attention',
  '2': 'risk',
};
const performSemantic: Record<string, BaseSemantic> = {
  '0': 'neutral',
  '1': 'info',
  '2': 'positive',
  '3': 'risk',
};

function labelOf(options: { label: string; value: string }[], value?: string) {
  return options.find((o) => o.value === value)?.label ?? value ?? '-';
}

function money(value?: number) {
  if (value === null || value === undefined) return '-';
  return `¥ ${Number(value).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
  })}`;
}

onMounted(async () => {
  const [depts, users] = await Promise.all([
    getDeptListApi(),
    getUserOptionselectApi(),
  ]);
  deptTree.value = listToTree(depts, 'deptId', 'parentId');
  userOptions.value = users.map((u) => ({
    label: `${u.nickName}(${u.userName})`,
    value: u.userId,
  }));
});

const formOptions: VbenFormProps = {
  schema: [
    {
      component: 'Input',
      componentProps: { placeholder: '请输入合同编号' },
      fieldName: 'contractNo',
      label: '合同编号',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入合同名称' },
      fieldName: 'contractName',
      label: '合同名称',
    },
    {
      component: 'Select',
      componentProps: {
        options: contractTypeOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'contractType',
      label: '合同类型',
    },
    {
      component: 'Select',
      componentProps: {
        options: contractStatusOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'contractStatus',
      label: '合同状态',
    },
    {
      component: 'Select',
      componentProps: {
        options: riskLevelOptions,
        placeholder: '全部',
        allowClear: true,
      },
      fieldName: 'riskLevel',
      label: '风险等级',
    },
    {
      component: 'Input',
      componentProps: { placeholder: '请输入对方单位' },
      fieldName: 'partnerName',
      label: '对方单位',
    },
    {
      component: 'RangePicker',
      componentProps: { valueFormat: 'YYYY-MM-DD' },
      fieldName: 'signDateRange',
      label: '签订日期',
    },
  ],
  submitOnEnter: true,
};

const gridOptions: VxeTableGridOptions = {
  columns: [
    { type: 'checkbox', width: 50 },
    { title: '序号', type: 'seq', width: 60 },
    {
      field: 'contractName',
      title: '合同名称',
      minWidth: 240,
      slots: { default: 'contractName' },
    },
    { field: 'contractNo', title: '合同编号', width: 120 },
    {
      field: 'contractType',
      title: '类型',
      width: 100,
      slots: { default: 'contractType' },
    },
    {
      field: 'contractStatus',
      title: '状态',
      width: 100,
      slots: { default: 'contractStatus' },
    },
    { field: 'partnerName', title: '对方单位', minWidth: 200 },
    {
      field: 'amount',
      title: '合同金额',
      width: 140,
      align: 'right',
      slots: { default: 'amount' },
    },
    { field: 'signDate', title: '签订日期', width: 110 },
    {
      field: 'performStatus',
      title: '履约',
      width: 100,
      slots: { default: 'performStatus' },
    },
    {
      field: 'riskLevel',
      title: '风险',
      width: 90,
      slots: { default: 'riskLevel' },
    },
    { field: 'createByName', title: '创建人', width: 100 },
    {
      fixed: 'right',
      slots: { default: 'action' },
      title: '操作',
      width: 130,
    },
  ],
  height: 'auto',
  keepSource: true,
  pagerConfig: {},
  proxyConfig: {
    ajax: {
      query: async ({ page }, formValues) =>
        await getTestContractListApi(page, formValues ?? {}),
    },
  },
  toolbarConfig: { custom: true, refresh: true, zoom: true },
};

function selectedRows(): TestContract[] {
  return (tablePageRef.value?.gridApi?.grid?.getCheckboxRecords() ??
    []) as TestContract[];
}

function confirmDelete(rows: TestContract[]) {
  if (rows.length === 0) {
    message.warning('请先勾选要删除的记录');
    return;
  }
  Modal.confirm({
    content: `确认删除选中的 ${rows.length} 份合同?`,
    okType: 'danger',
    title: '删除合同',
    onOk: async () => {
      await deleteTestContractApi(rows.map((r) => r.id));
      message.success('合同已删除');
      refreshKey.value++;
    },
  });
}

function goDetail(row: TestContract) {
  router.push({ path: '/demo/form-detail', query: { id: row.id } });
}

/* ===== 新增/编辑弹窗(lg 档,32 字段 3 列) ===== */
const editOpen = ref(false);
const editLoading = ref(false);
const saving = ref(false);
const editingId = ref<null | number>(null);

function emptyForm() {
  return {
    acceptMethod: undefined as string | undefined,
    amount: undefined as number | undefined,
    archiveDate: undefined as string | undefined,
    archiveNo: '',
    attachmentDesc: '',
    contactPhone: '',
    contractName: '',
    contractNo: '',
    contractSource: undefined as string | undefined,
    contractStatus: '0',
    contractType: undefined as string | undefined,
    effectiveDate: undefined as string | undefined,
    expireDate: undefined as string | undefined,
    firstPaymentRatio: undefined as number | undefined,
    invoiceType: undefined as string | undefined,
    partnerContact: '',
    partnerName: '',
    partnerPhone: '',
    paymentCycle: undefined as string | undefined,
    paymentMethod: undefined as string | undefined,
    performStatus: '0',
    performUserId: undefined as number | undefined,
    projectName: '',
    remark: '',
    renewFlag: '0',
    renewRemindDate: undefined as string | undefined,
    riskLevel: '0',
    signDate: undefined as string | undefined,
    signDeptId: undefined as number | undefined,
    signerUserId: undefined as number | undefined,
    taxRate: undefined as number | undefined,
    warrantyRatio: undefined as number | undefined,
  };
}

const form = reactive(emptyForm());

const editTitle = computed(() => (editingId.value ? '编辑合同' : '新增合同'));

const taxPreview = computed(() => {
  const amount = form.amount ?? 0;
  const rate = form.taxRate ?? 0;
  return amount * (1 + rate / 100);
});

function openAdd() {
  editingId.value = null;
  Object.assign(form, emptyForm(), {
    contractNo: `HT2026-${String(Date.now()).slice(-3)}`,
    signDate: new Date().toISOString().slice(0, 10),
  });
  editOpen.value = true;
}

async function openEdit(row: TestContract) {
  editingId.value = row.id;
  editOpen.value = true;
  editLoading.value = true;
  try {
    const detail = await getTestContractDetailApi(row.id);
    Object.assign(form, emptyForm(), {
      acceptMethod: detail?.acceptMethod,
      amount: detail?.amount,
      archiveDate: detail?.archiveDate,
      archiveNo: detail?.archiveNo ?? '',
      attachmentDesc: detail?.attachmentDesc ?? '',
      contactPhone: detail?.contactPhone ?? '',
      contractName: detail?.contractName ?? '',
      contractNo: detail?.contractNo ?? '',
      contractSource: detail?.contractSource,
      contractStatus: detail?.contractStatus ?? '0',
      contractType: detail?.contractType,
      effectiveDate: detail?.effectiveDate,
      expireDate: detail?.expireDate,
      firstPaymentRatio: detail?.firstPaymentRatio,
      invoiceType: detail?.invoiceType,
      partnerContact: detail?.partnerContact ?? '',
      partnerName: detail?.partnerName ?? '',
      partnerPhone: detail?.partnerPhone ?? '',
      paymentCycle: detail?.paymentCycle,
      paymentMethod: detail?.paymentMethod,
      performStatus: detail?.performStatus ?? '0',
      performUserId: detail?.performUserId,
      projectName: detail?.projectName ?? '',
      remark: detail?.remark ?? '',
      renewFlag: detail?.renewFlag ?? '0',
      renewRemindDate: detail?.renewRemindDate,
      riskLevel: detail?.riskLevel ?? '0',
      signDate: detail?.signDate,
      signDeptId: detail?.signDeptId,
      signerUserId: detail?.signerUserId,
      taxRate: detail?.taxRate,
      warrantyRatio: detail?.warrantyRatio,
    });
  } finally {
    editLoading.value = false;
  }
}

async function submitEdit() {
  if (!form.contractNo.trim() || !form.contractName.trim()) {
    message.warning('请填写合同编号与合同名称');
    return;
  }
  if (!form.signDeptId || !form.signerUserId) {
    message.warning('请选择签约部门与签约人');
    return;
  }
  saving.value = true;
  try {
    const payload = {
      ...form,
      contractName: form.contractName.trim(),
      contractNo: form.contractNo.trim(),
      amount: form.amount ?? 0,
      taxRate: form.taxRate ?? 0,
      firstPaymentRatio: form.firstPaymentRatio ?? 0,
      warrantyRatio: form.warrantyRatio ?? 0,
    };
    if (editingId.value) {
      await updateTestContractApi({ ...payload, id: editingId.value });
      message.success('合同已更新');
    } else {
      await addTestContractApi(payload);
      message.success('合同已新增');
    }
    editOpen.value = false;
    refreshKey.value++;
  } finally {
    saving.value = false;
  }
}
</script>

<template>
  <BaseSearchTablePage
    :key="refreshKey"
    ref="tablePageRef"
    :form-options="formOptions"
    :grid-options="gridOptions"
  >
    <template #actions>
      <Button type="primary" @click="openAdd">新增合同</Button>
      <Button danger @click="confirmDelete(selectedRows())">批量删除</Button>
    </template>

    <template #contractName="{ row }">
      <Button size="small" type="link" @click="goDetail(row)">
        {{ row.contractName }}
      </Button>
    </template>
    <template #contractType="{ row }">
      <BaseStatusTag :text="labelOf(contractTypeOptions, row.contractType)" />
    </template>
    <template #contractStatus="{ row }">
      <BaseStatusTag
        :semantic="contractStatusSemantic[row.contractStatus] ?? 'neutral'"
        :text="labelOf(contractStatusOptions, row.contractStatus)"
      />
    </template>
    <template #amount="{ row }">{{ money(row.amount) }}</template>
    <template #performStatus="{ row }">
      <BaseStatusTag
        :semantic="performSemantic[row.performStatus] ?? 'neutral'"
        :text="labelOf(performStatusOptions, row.performStatus)"
      />
    </template>
    <template #riskLevel="{ row }">
      <BaseStatusTag
        :semantic="riskSemantic[row.riskLevel] ?? 'neutral'"
        :text="labelOf(riskLevelOptions, row.riskLevel)"
      />
    </template>
    <template #action="{ row }">
      <Button size="small" type="link" @click="openEdit(row)">编辑</Button>
      <Button danger size="small" type="link" @click="confirmDelete([row])">
        删除
      </Button>
    </template>
  </BaseSearchTablePage>

  <Modal
    v-model:open="editOpen"
    :confirm-loading="saving"
    ok-text="保存"
    :title="editTitle"
    wrap-class-name="base-modal-lg"
    @ok="submitEdit"
  >
    <Spin :spinning="editLoading">
      <Form layout="vertical">
        <div class="mb-2 font-medium">基本信息</div>
        <div class="base-form-grid-3">
          <FormItem label="合同编号" required>
            <Input v-model:value="form.contractNo" :maxlength="32" />
          </FormItem>
          <FormItem class="base-col-span-full" label="合同名称" required>
            <Input v-model:value="form.contractName" :maxlength="128" />
          </FormItem>
          <FormItem label="合同类型">
            <Select
              v-model:value="form.contractType"
              allow-clear
              :options="contractTypeOptions"
              placeholder="请选择类型"
            />
          </FormItem>
          <FormItem label="合同状态">
            <Select
              v-model:value="form.contractStatus"
              :options="contractStatusOptions"
            />
          </FormItem>
          <FormItem label="合同来源">
            <Select
              v-model:value="form.contractSource"
              allow-clear
              :options="contractSourceOptions"
              placeholder="请选择来源"
            />
          </FormItem>
        </div>

        <div class="mb-2 mt-4 font-medium">签约信息</div>
        <div class="base-form-grid-3">
          <FormItem label="签订日期">
            <DatePicker
              v-model:value="form.signDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="生效日期">
            <DatePicker
              v-model:value="form.effectiveDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="到期日期">
            <DatePicker
              v-model:value="form.expireDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="签约部门" required>
            <TreeSelect
              v-model:value="form.signDeptId"
              allow-clear
              :field-names="{
                label: 'deptName',
                value: 'deptId',
                children: 'children',
              }"
              placeholder="请选择签约部门"
              show-search
              :tree-data="deptTree"
              tree-node-filter-prop="deptName"
            />
          </FormItem>
          <FormItem label="签约人" required>
            <Select
              v-model:value="form.signerUserId"
              allow-clear
              :options="userOptions"
              option-filter-prop="label"
              placeholder="请选择签约人"
              show-search
            />
          </FormItem>
          <FormItem label="联系电话">
            <Input v-model:value="form.contactPhone" :maxlength="20" />
          </FormItem>
          <FormItem class="base-col-span-full" label="对方单位">
            <Input v-model:value="form.partnerName" :maxlength="128" />
          </FormItem>
          <FormItem label="对方联系人">
            <Input v-model:value="form.partnerContact" :maxlength="64" />
          </FormItem>
          <FormItem label="对方电话">
            <Input v-model:value="form.partnerPhone" :maxlength="20" />
          </FormItem>
          <FormItem label="关联项目">
            <Input v-model:value="form.projectName" :maxlength="128" />
          </FormItem>
        </div>

        <div class="mb-2 mt-4 font-medium">金额条款</div>
        <div class="base-form-grid-3">
          <FormItem label="合同金额(元)">
            <InputNumber
              v-model:value="form.amount"
              :min="0"
              :precision="2"
              class="w-full"
            />
          </FormItem>
          <FormItem label="税率(%)">
            <InputNumber
              v-model:value="form.taxRate"
              :max="100"
              :min="0"
              :precision="2"
              class="w-full"
            />
          </FormItem>
          <FormItem label="含税金额(自动计算)">
            <Input :value="money(taxPreview)" disabled />
          </FormItem>
          <FormItem label="付款方式">
            <Select
              v-model:value="form.paymentMethod"
              allow-clear
              :options="paymentMethodOptions"
              placeholder="请选择"
            />
          </FormItem>
          <FormItem label="付款周期">
            <Select
              v-model:value="form.paymentCycle"
              allow-clear
              :options="paymentCycleOptions"
              placeholder="请选择"
            />
          </FormItem>
          <FormItem label="发票类型">
            <Select
              v-model:value="form.invoiceType"
              allow-clear
              :options="invoiceTypeOptions"
              placeholder="请选择"
            />
          </FormItem>
          <FormItem label="首付款比例(%)">
            <InputNumber
              v-model:value="form.firstPaymentRatio"
              :max="100"
              :min="0"
              :precision="2"
              class="w-full"
            />
          </FormItem>
          <FormItem label="质保金比例(%)">
            <InputNumber
              v-model:value="form.warrantyRatio"
              :max="100"
              :min="0"
              :precision="2"
              class="w-full"
            />
          </FormItem>
          <FormItem label="验收方式">
            <Select
              v-model:value="form.acceptMethod"
              allow-clear
              :options="acceptMethodOptions"
              placeholder="请选择"
            />
          </FormItem>
        </div>

        <div class="mb-2 mt-4 font-medium">履约与归档</div>
        <div class="base-form-grid-3">
          <FormItem label="履约状态">
            <Select
              v-model:value="form.performStatus"
              :options="performStatusOptions"
            />
          </FormItem>
          <FormItem label="履约负责人">
            <Select
              v-model:value="form.performUserId"
              allow-clear
              :options="userOptions"
              option-filter-prop="label"
              placeholder="请选择"
              show-search
            />
          </FormItem>
          <FormItem label="风险等级">
            <Select
              v-model:value="form.riskLevel"
              :options="riskLevelOptions"
            />
          </FormItem>
          <FormItem label="归档编号">
            <Input v-model:value="form.archiveNo" :maxlength="64" />
          </FormItem>
          <FormItem label="归档日期">
            <DatePicker
              v-model:value="form.archiveDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="是否续签">
            <Select
              v-model:value="form.renewFlag"
              :options="renewFlagOptions"
            />
          </FormItem>
          <FormItem label="续签提醒日期">
            <DatePicker
              v-model:value="form.renewRemindDate"
              class="w-full"
              value-format="YYYY-MM-DD"
            />
          </FormItem>
          <FormItem label="附件说明">
            <Input v-model:value="form.attachmentDesc" :maxlength="255" />
          </FormItem>
          <FormItem class="base-col-span-full" label="备注">
            <Textarea v-model:value="form.remark" :maxlength="500" :rows="2" />
          </FormItem>
        </div>
      </Form>
    </Spin>
  </Modal>
</template>
