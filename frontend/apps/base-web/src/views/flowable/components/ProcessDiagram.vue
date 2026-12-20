<script lang="ts" setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue';

import NavigatedViewer from 'bpmn-js/lib/NavigatedViewer';

import 'bpmn-js/dist/assets/diagram-js.css';
import 'bpmn-js/dist/assets/bpmn-font/css/bpmn.css';

const props = defineProps<{
  active?: string[];
  finished?: string[];
  xml: string;
}>();

const container = ref<HTMLDivElement>();
let viewer: NavigatedViewer | null = null;

async function render() {
  if (!container.value || !props.xml) return;
  if (!viewer) {
    viewer = new NavigatedViewer({ container: container.value });
  }
  try {
    await viewer.importXML(props.xml);
    const canvas = viewer.get('canvas') as any;
    canvas.zoom('fit-viewport', 'auto');
    for (const id of props.finished ?? []) {
      canvas.addMarker(id, 'flow-node-finished');
    }
    for (const id of props.active ?? []) {
      canvas.addMarker(id, 'flow-node-active');
    }
  } catch {
    // 模型 XML 损坏等导入失败场景:显示兜底文案,不抛未处理异常
    if (container.value) {
      container.value.replaceChildren();
      const tip = document.createElement('div');
      tip.className = 'flow-diagram__error';
      tip.textContent = '流程图加载失败';
      container.value.append(tip);
    }
  }
}

onMounted(render);
watch(() => props.xml, render);

onBeforeUnmount(() => {
  viewer?.destroy();
  viewer = null;
});
</script>

<template>
  <div ref="container" class="flow-diagram"></div>
</template>

<style>
.flow-diagram {
  height: 100%;
  min-height: 320px;
  overflow: hidden;
  border: 1px solid var(--base-neutral-200);
  border-radius: 8px;
}

.flow-diagram .flow-diagram__error {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 100%;
  font-size: var(--base-font-size-sm);
  color: var(--base-muted);
}

.flow-diagram .flow-node-finished .djs-visual > :nth-child(1) {
  fill: var(--base-success-bg) !important;
  stroke: var(--base-success) !important;
}

.flow-diagram .flow-node-finished .djs-visual > :nth-child(n + 2) {
  stroke: var(--base-success) !important;
}

.flow-diagram .flow-node-active .djs-visual > :nth-child(1) {
  fill: var(--base-primary-100) !important;
  stroke: var(--base-primary) !important;
}

.flow-diagram .flow-node-active .djs-visual > :nth-child(n + 2) {
  stroke: var(--base-primary) !important;
}
</style>
