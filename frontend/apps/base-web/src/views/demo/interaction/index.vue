<script lang="ts" setup>
import { reactive, ref } from 'vue';

import { BasePage, BaseStatusTag, toneAt } from '@base/ui-kit';
import {
  Button,
  Card,
  Drawer,
  Empty,
  Form,
  FormItem,
  Input,
  message,
  Modal,
  Result,
  Select,
  Space,
} from 'ant-design-vue';

defineOptions({ name: 'DemoInteraction' });

/* ===== 弹窗三档 ===== */
const smOpen = ref(false);
const mdOpen = ref(false);
const lgOpen = ref(false);

/* ===== 抽屉 ===== */
const drawerOpen = ref(false);
const drawerPlacement = ref<'left' | 'right'>('right');

function openDrawer(placement: 'left' | 'right') {
  drawerPlacement.value = placement;
  drawerOpen.value = true;
}

/* ===== 消息反馈 ===== */
function showMessage(type: 'error' | 'info' | 'success' | 'warning') {
  message[type](`这是一条 ${type} 消息示例`);
}

function showLoading() {
  const hide = message.loading('处理中...', 0);
  setTimeout(() => hide(), 1500);
}

function showConfirm() {
  Modal.confirm({
    content: '确认后将执行一次示例操作,是否继续?',
    okText: '确认',
    cancelText: '取消',
    title: '操作确认',
    onOk: () => message.success('已执行示例操作'),
  });
}

function showInfoModal() {
  Modal.info({
    content: '这是信息提示弹窗,用于打断式说明。',
    okText: '知道了',
    title: '信息提示',
  });
}

function showWarningModal() {
  Modal.warning({
    content: '库存不足,请调整后再提交。',
    okText: '知道了',
    title: '风险提醒',
  });
}

/* ===== 状态标签 ===== */
const semantics = [
  { semantic: 'positive', text: '正常' },
  { semantic: 'info', text: '信息' },
  { semantic: 'attention', text: '注意' },
  { semantic: 'risk', text: '风险' },
  { semantic: 'neutral', text: '中性' },
  { semantic: 'special', text: '特殊' },
] as const;
const toneCount = 9;

/* ===== 表单校验 ===== */
const formRef = ref<any>();
const validateForm = reactive({
  name: '',
  type: undefined as string | undefined,
});
const typeOptions = [
  { label: '类型A', value: 'a' },
  { label: '类型B', value: 'b' },
];
const rules = {
  name: [{ message: '请输入名称', required: true, trigger: 'blur' as const }],
  type: [{ message: '请选择类型', required: true, trigger: 'change' as const }],
};

async function submitValidate() {
  try {
    await formRef.value?.validate();
    message.success(`校验通过,表单值为${JSON.stringify(validateForm)}`);
  } catch {
    message.error('校验未通过,请检查必填项');
  }
}

function resetValidate() {
  formRef.value?.resetFields();
}
</script>

<template>
  <BasePage>
    <div class="grid grid-cols-1 gap-4 xl:grid-cols-2">
      <Card title="弹窗分档(sm / md / lg)">
        <p class="mb-3 text-sm opacity-70">
          sm:≤6 字段单列;md:7–14 字段双列;lg:15
          个以上字段三列。此处仅演示宽度与容器。
        </p>
        <Space wrap>
          <Button @click="smOpen = true">打开 sm 弹窗</Button>
          <Button @click="mdOpen = true">打开 md 弹窗</Button>
          <Button type="primary" @click="lgOpen = true">打开 lg 弹窗</Button>
        </Space>
      </Card>

      <Card title="抽屉(Drawer)">
        <p class="mb-3 text-sm opacity-70">
          从左右两侧滑出,适合详情、筛选、设置等不打断上下文的场景。
        </p>
        <Space wrap>
          <Button @click="openDrawer('right')">右侧抽屉</Button>
          <Button @click="openDrawer('left')">左侧抽屉</Button>
        </Space>
      </Card>

      <Card title="消息与确认">
        <p class="mb-3 text-sm opacity-70">
          message 轻提示不打断操作;Modal.confirm 用于二次确认。
        </p>
        <Space wrap>
          <Button @click="showMessage('success')">成功消息</Button>
          <Button @click="showMessage('info')">信息消息</Button>
          <Button @click="showMessage('warning')">警告消息</Button>
          <Button danger @click="showMessage('error')">错误消息</Button>
          <Button @click="showLoading">加载消息</Button>
          <Button type="primary" @click="showConfirm">确认弹窗</Button>
          <Button @click="showInfoModal">信息弹窗</Button>
          <Button @click="showWarningModal">警告弹窗</Button>
        </Space>
      </Card>

      <Card title="状态标签(六语义 + 分类色)">
        <div class="mb-3 flex flex-wrap gap-2">
          <BaseStatusTag
            v-for="item in semantics"
            :key="item.semantic"
            :semantic="item.semantic"
            :text="item.text"
          />
        </div>
        <div class="flex flex-wrap gap-2">
          <BaseStatusTag
            v-for="index in toneCount"
            :key="index"
            :text="`分类色 ${index}`"
            :tone="toneAt(index - 1)"
          />
        </div>
      </Card>

      <Card title="空状态与结果页">
        <div class="grid grid-cols-1 gap-4 md:grid-cols-2">
          <Empty description="暂无数据" />
          <Result
            status="success"
            sub-title="示例:操作已完成,可继续下一步。"
            title="提交成功"
          />
        </div>
      </Card>

      <Card title="表单校验示例">
        <Form
          ref="formRef"
          :model="validateForm"
          :rules="rules"
          layout="vertical"
          @finish="submitValidate"
        >
          <div class="base-form-grid-2">
            <FormItem label="名称" name="name">
              <Input
                v-model:value="validateForm.name"
                placeholder="必填,失焦或提交时校验"
              />
            </FormItem>
            <FormItem label="类型" name="type">
              <Select
                v-model:value="validateForm.type"
                allow-clear
                :options="typeOptions"
                placeholder="必选"
              />
            </FormItem>
          </div>
          <Space>
            <Button type="primary" @click="submitValidate">提交校验</Button>
            <Button @click="resetValidate">重置</Button>
          </Space>
        </Form>
      </Card>
    </div>

    <Modal
      v-model:open="smOpen"
      title="sm 弹窗(宽 640)"
      wrap-class-name="base-modal-sm"
      @ok="smOpen = false"
    >
      <p>适合字段不超过 6 个的轻量表单或确认信息。</p>
    </Modal>

    <Modal
      v-model:open="mdOpen"
      title="md 弹窗(宽 1040)"
      wrap-class-name="base-modal-md"
      @ok="mdOpen = false"
    >
      <div class="base-form-grid-2">
        <FormItem label="字段一"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段二"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段三"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段四"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段五"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段六"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段七"><Input placeholder="双列布局" /></FormItem>
        <FormItem label="字段八"><Input placeholder="双列布局" /></FormItem>
      </div>
    </Modal>

    <Modal
      v-model:open="lgOpen"
      ok-text="知道了"
      title="lg 弹窗(宽 clamp(1280px, 90vw, 1680px))"
      wrap-class-name="base-modal-lg"
      @ok="lgOpen = false"
    >
      <div class="base-form-grid-3">
        <FormItem v-for="index in 15" :key="index" :label="`字段 ${index}`">
          <Input :placeholder="`三列布局 · 字段 ${index}`" />
        </FormItem>
      </div>
    </Modal>

    <Drawer
      v-model:open="drawerOpen"
      :placement="drawerPlacement"
      title="抽屉示例"
      width="420"
    >
      <p class="mb-3">抽屉内可放置详情、设置或辅助表单。</p>
      <Form layout="vertical">
        <FormItem label="备注">
          <Input placeholder="抽屉中的输入示例" />
        </FormItem>
      </Form>
    </Drawer>
  </BasePage>
</template>
