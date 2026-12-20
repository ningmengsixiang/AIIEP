<script lang="ts" setup>
import { onBeforeUnmount, onMounted, ref } from 'vue';
import { useRoute, useRouter } from 'vue-router';

import { Button, Divider, message, Modal, Spin, Tooltip } from 'ant-design-vue';
import {
  BpmnPropertiesPanelModule,
  BpmnPropertiesProviderModule,
} from 'bpmn-js-properties-panel';
import BpmnModeler from 'bpmn-js/lib/Modeler';

import {
  deployModelApi,
  getModelDetailApi,
  saveModelApi,
} from '#/api/flowable';

import flowableModdle from './flowable-moddle.json';
import { flowablePropertiesModule } from './flowable-provider';
import { translateModule } from './translate';

import 'bpmn-js/dist/assets/diagram-js.css';
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn.css';
import '@bpmn-io/properties-panel/assets/properties-panel.css';

defineOptions({ name: 'FlowDesigner' });

const route = useRoute();
const router = useRouter();

const modelId = route.query.id as string;
/** 新窗口独立模式(隐藏系统布局,铺满整个视口) */
const isStandalone = route.query.standalone === '1';
const modelName = ref((route.query.name as string) || '流程设计');
const loading = ref(false);
const saving = ref(false);
const deploying = ref(false);
const dirty = ref(false);
const canUndo = ref(false);
const canRedo = ref(false);
const isFullscreen = ref(false);
const zoomPercent = ref(100);
const rootRef = ref<HTMLElement>();
const canvasRef = ref<HTMLElement>();
const panelRef = ref<HTMLElement>();
const fileInputRef = ref<HTMLInputElement>();

let modeler: BpmnModeler | null = null;

function getService<T = any>(name: string): null | T {
  return modeler ? (modeler.get(name) as T) : null;
}

onMounted(async () => {
  if (!modelId) {
    message.error('缺少模型 ID');
    return;
  }
  loading.value = true;
  try {
    const detail = await getModelDetailApi(modelId);
    modelName.value = detail.name || modelName.value;
    modeler = new BpmnModeler({
      additionalModules: [
        BpmnPropertiesPanelModule,
        BpmnPropertiesProviderModule,
        flowablePropertiesModule,
        translateModule,
      ],
      container: canvasRef.value,
      moddleExtensions: { flowable: flowableModdle },
      propertiesPanel: { parent: panelRef.value },
    });
    const eventBus = getService<any>('eventBus');
    const commandStack = getService<any>('commandStack');
    eventBus?.on('commandStack.changed', () => {
      dirty.value = true;
      canUndo.value = commandStack?.canUndo() ?? false;
      canRedo.value = commandStack?.canRedo() ?? false;
    });
    eventBus?.on('canvas.viewbox.changed', ({ viewbox }: any) => {
      zoomPercent.value = Math.round(viewbox.scale * 100);
    });
    await importXml(detail.xml);
    dirty.value = false;
  } catch (error: any) {
    message.error(`流程图加载失败:${error?.message ?? error}`);
  } finally {
    loading.value = false;
  }
  document.addEventListener('fullscreenchange', onFullscreenChange);
  window.addEventListener('beforeunload', onBeforeUnload);
  window.addEventListener('keydown', onKeydown);
});

onBeforeUnmount(() => {
  document.removeEventListener('fullscreenchange', onFullscreenChange);
  window.removeEventListener('beforeunload', onBeforeUnload);
  window.removeEventListener('keydown', onKeydown);
  modeler?.destroy();
  modeler = null;
});

async function importXml(xml: string) {
  if (!modeler) return;
  await modeler.importXML(xml);
  getService<any>('canvas')?.zoom('fit-viewport');
}

function undo() {
  getService<any>('commandStack')?.undo();
}

function redo() {
  getService<any>('commandStack')?.redo();
}

function zoomIn() {
  const canvas = getService<any>('canvas');
  if (canvas) canvas.zoom(canvas.zoom() * 1.2);
}

function zoomOut() {
  const canvas = getService<any>('canvas');
  if (canvas) canvas.zoom(canvas.zoom() / 1.2);
}

function fitViewport() {
  getService<any>('canvas')?.zoom('fit-viewport');
}

function toggleFullscreen() {
  if (document.fullscreenElement) {
    document.exitFullscreen?.();
  } else {
    rootRef.value?.requestFullscreen?.();
  }
}

function onFullscreenChange() {
  isFullscreen.value = !!document.fullscreenElement;
  // 视口变化后让 bpmn 画布重新计算尺寸
  setTimeout(() => getService<any>('canvas')?.resized(), 50);
}

function openExternal() {
  const { href } = router.resolve({
    path: '/flow/designer',
    query: { id: modelId, name: modelName.value, standalone: '1' },
  });
  window.open(href, '_blank');
}

async function save() {
  if (!modeler) return;
  saving.value = true;
  try {
    const { xml } = await modeler.saveXML({ format: true });
    await saveModelApi({ id: modelId, xml: xml ?? '' });
    dirty.value = false;
    message.success('已保存');
  } catch (error: any) {
    message.error(`保存失败:${error?.message ?? error}`);
  } finally {
    saving.value = false;
  }
}

function deploy() {
  const instance = modeler;
  if (!instance) return;
  Modal.confirm({
    content: '将先保存当前画布,再部署该模型生成新版本流程定义,确认继续?',
    okText: '保存并部署',
    onOk: async () => {
      deploying.value = true;
      try {
        const { xml } = await instance.saveXML({ format: true });
        await saveModelApi({ id: modelId, xml: xml ?? '' });
        dirty.value = false;
        await deployModelApi(modelId);
        message.success('已保存并部署');
      } catch (error: any) {
        message.error(`部署失败:${error?.message ?? error}`);
        throw error;
      } finally {
        deploying.value = false;
      }
    },
    title: '部署流程模型',
  });
}

function triggerImport() {
  fileInputRef.value?.click();
}

function onFileChange(event: Event) {
  const input = event.target as HTMLInputElement;
  const file = input.files?.[0];
  input.value = '';
  if (!file || !modeler) return;
  Modal.confirm({
    content: `将用「${file.name}」替换当前画布内容,未保存的修改会丢失,确认导入?`,
    okText: '导入',
    onOk: async () => {
      try {
        const xml = await file.text();
        await importXml(xml);
        dirty.value = true;
        message.success('导入成功,保存后生效');
      } catch (error: any) {
        message.error(`导入失败:${error?.message ?? error}`);
        throw error;
      }
    },
    title: '导入 BPMN 文件',
  });
}

async function exportXml() {
  if (!modeler) return;
  const { xml } = await modeler.saveXML({ format: true });
  download(
    `${modelName.value || 'process'}.bpmn`,
    xml ?? '',
    'application/xml',
  );
}

async function exportSvg() {
  if (!modeler) return;
  const { svg } = await modeler.saveSVG();
  download(`${modelName.value || 'process'}.svg`, svg ?? '', 'image/svg+xml');
}

function download(fileName: string, content: string, mimeType: string) {
  const url = URL.createObjectURL(new Blob([content], { type: mimeType }));
  const link = document.createElement('a');
  link.download = fileName;
  link.href = url;
  link.click();
  URL.revokeObjectURL(url);
}

function back() {
  const doBack = () => {
    if (isStandalone) {
      window.close();
      // 非脚本打开的窗口无法 close,回退到模型列表
      setTimeout(() => router.push('/flow/model'), 200);
    } else {
      router.push('/flow/model');
    }
  };
  if (!dirty.value) {
    doBack();
    return;
  }
  Modal.confirm({
    content: '有未保存的修改,返回后将丢失,确认返回?',
    okButtonProps: { danger: true },
    okText: '返回',
    onOk: doBack,
    title: '返回模型列表',
  });
}

function onBeforeUnload(event: BeforeUnloadEvent) {
  if (!dirty.value) return;
  event.preventDefault();
  event.returnValue = '';
}

function onKeydown(event: KeyboardEvent) {
  if ((event.metaKey || event.ctrlKey) && event.key.toLowerCase() === 's') {
    event.preventDefault();
    save();
  }
}
</script>

<template>
  <div
    ref="rootRef"
    class="flow-designer"
    :class="{ 'flow-designer--standalone': isStandalone }"
  >
    <div class="flow-designer__bar">
      <div class="flow-designer__actions">
        <Button :loading="saving" type="primary" @click="save">保存</Button>
        <Button :loading="deploying" @click="deploy">部署</Button>
        <Button @click="back">返回</Button>
        <Divider type="vertical" />
        <Tooltip :title="isFullscreen ? '退出全屏' : '全屏'">
          <Button
            class="flow-designer__icon-btn"
            size="small"
            @click="toggleFullscreen"
          >
            <svg
              v-if="!isFullscreen"
              fill="none"
              height="14"
              stroke="currentColor"
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="2"
              viewBox="0 0 24 24"
              width="14"
            >
              <path d="M8 3H5a2 2 0 0 0-2 2v3" />
              <path d="M21 8V5a2 2 0 0 0-2-2h-3" />
              <path d="M3 16v3a2 2 0 0 0 2 2h3" />
              <path d="M16 21h3a2 2 0 0 0 2-2v-3" />
            </svg>
            <svg
              v-else
              fill="none"
              height="14"
              stroke="currentColor"
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="2"
              viewBox="0 0 24 24"
              width="14"
            >
              <path d="M8 3v3a2 2 0 0 1-2 2H3" />
              <path d="M21 8h-3a2 2 0 0 1-2-2V3" />
              <path d="M3 16h3a2 2 0 0 1 2 2v3" />
              <path d="M16 21v-3a2 2 0 0 1 2-2h3" />
            </svg>
          </Button>
        </Tooltip>
        <Tooltip v-if="!isStandalone" title="在新窗口打开">
          <Button
            class="flow-designer__icon-btn"
            size="small"
            @click="openExternal"
          >
            <svg
              fill="none"
              height="14"
              stroke="currentColor"
              stroke-linecap="round"
              stroke-linejoin="round"
              stroke-width="2"
              viewBox="0 0 24 24"
              width="14"
            >
              <path d="M15 3h6v6" />
              <path d="M10 14 21 3" />
              <path
                d="M18 13v6a2 2 0 0 1-2 2H5a2 2 0 0 1-2-2V8a2 2 0 0 1 2-2h6"
              />
            </svg>
          </Button>
        </Tooltip>
        <Divider type="vertical" />
        <Button :disabled="!canUndo" size="small" @click="undo">撤销</Button>
        <Button :disabled="!canRedo" size="small" @click="redo">重做</Button>
        <Divider type="vertical" />
        <Button size="small" @click="zoomOut">缩小</Button>
        <span class="flow-designer__zoom">{{ zoomPercent }}%</span>
        <Button size="small" @click="zoomIn">放大</Button>
        <Button size="small" @click="fitViewport">适应画布</Button>
        <Divider type="vertical" />
        <Button size="small" @click="triggerImport">导入 XML</Button>
        <Button size="small" @click="exportXml">导出 XML</Button>
        <Button size="small" @click="exportSvg">导出 SVG</Button>
        <input
          ref="fileInputRef"
          accept=".bpmn,.xml"
          style="display: none"
          type="file"
          @change="onFileChange"
        />
      </div>
      <div class="flow-designer__hint">
        <span>{{ modelName }}</span>
        <span v-if="dirty" class="flow-designer__dirty">未保存</span>
      </div>
    </div>
    <div class="flow-designer__main">
      <div class="flow-designer__body">
        <div ref="canvasRef" class="flow-designer__canvas"></div>
        <div v-if="loading" class="flow-designer__loading">
          <Spin />
        </div>
      </div>
      <aside ref="panelRef" class="flow-designer__panel"></aside>
    </div>
  </div>
</template>

<style scoped>
.flow-designer {
  display: flex;
  flex-direction: column;

  /* 与主题 index.css 中 main 的 max-height 对齐:整页不滚动,画布占满剩余空间 */
  height: calc(
    100vh - var(--vben-header-height) - 42px - var(--base-layout-gap)
  );
  overflow: hidden;
  background: var(--base-neutral-50);
}

/* 新窗口独立模式:盖住系统布局,铺满整个视口 */
.flow-designer--standalone {
  position: fixed;
  inset: 0;
  z-index: 400;
  height: 100vh;
  background: #fff;
}

/* 浏览器全屏模式 */
.flow-designer:fullscreen {
  width: 100vw;
  height: 100vh;
}

.flow-designer__bar {
  display: flex;
  flex-shrink: 0;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  padding: 10px 16px;
  background: #fff;
  border-bottom: 1px solid var(--base-line);
}

.flow-designer__actions {
  display: flex;
  gap: 8px;
  align-items: center;
}

.flow-designer__icon-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.flow-designer__zoom {
  min-width: 44px;
  font-size: 12px;
  color: var(--base-muted);
  text-align: center;
}

.flow-designer__hint {
  display: flex;
  gap: 8px;
  align-items: center;
  font-size: 12px;
  color: var(--base-muted);
}

.flow-designer__dirty {
  padding: 0 6px;
  color: var(--base-warning);
  border: 1px solid currentcolor;
  border-radius: 4px;
}

.flow-designer__main {
  display: flex;
  flex: 1;
  min-height: 0;
}

.flow-designer__body {
  position: relative;
  flex: 1;
  min-width: 0;
  min-height: 0;
}

.flow-designer__canvas {
  width: 100%;
  height: 100%;
}

.flow-designer__loading {
  position: absolute;
  inset: 0;
  display: grid;
  place-items: center;
  background: color-mix(in srgb, var(--base-neutral-50) 70%, transparent);
}

/* 右侧属性面板 */
.flow-designer__panel {
  flex-shrink: 0;
  width: 360px;
  overflow-y: auto;
  background: var(--base-neutral-50);
  border-left: 1px solid var(--base-line);
}

/* bpmn 画布内部元素不受高度约束 */
.flow-designer__canvas :deep(.bjs-container) {
  height: 100%;
}

/* 属性面板细节:标题与输入框间距收紧 */
.flow-designer__panel :deep(.bio-properties-panel) {
  font-size: 12px;
}

/* 上游空列表组「添加」按钮 hover 时 margin-right 从 69px 跳到 19px 并展开文字,
   按钮横移导致悬停来回闪烁、点击落空;固定为常显文字标签,几何尺寸不再随 hover 变化 */
.flow-designer__panel
  :deep(
    .bio-properties-panel-group-header.empty .bio-properties-panel-add-entry
  ) {
  margin-right: 19px;
}

.flow-designer__panel
  :deep(
    .bio-properties-panel-group-header.empty
      .bio-properties-panel-add-entry-label
  ) {
  display: block;
}

.flow-designer__panel :deep(.bio-properties-panel-group-header) {
  font-weight: 600;
  color: var(--base-neutral-700);
}
</style>
