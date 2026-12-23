<template>
  <div class="sign-panel" data-testid="sign-panel">
    <template v-if="disabled">
      <div class="sign-disabled" data-testid="sign-disabled">{{ disabledText || '当前账号为只读查看，仅主监护人可签字确认。' }}</div>
    </template>
    <template v-else>
      <div class="sign-title">{{ title || '家长签字确认' }}</div>
      <div class="sign-mode">
        <span
          class="sign-mode-item"
          :class="{ active: mode === 'checkbox' }"
          data-testid="sign-mode-checkbox"
          @click="mode = 'checkbox'"
        >勾选确认</span>
        <span
          class="sign-mode-item"
          :class="{ active: mode === 'handwriting' }"
          data-testid="sign-mode-handwriting"
          @click="mode = 'handwriting'"
        >手写签名</span>
      </div>

      <template v-if="mode === 'checkbox'">
        <van-checkbox v-model="agree" class="sign-agree" data-testid="sign-agree">
          我已阅读并确认以上{{ titleText }}内容，知悉本内容为家长版摘要，仅供家庭照护参考。
        </van-checkbox>
      </template>

      <template v-else>
        <div class="sign-canvas-wrap">
          <canvas
            ref="canvasRef"
            class="sign-canvas"
            data-testid="sign-canvas"
            height="140"
            @pointerdown="onDown"
            @pointermove="onMove"
            @pointerup="onUp"
            @pointercancel="onUp"
            @pointerleave="onUp"
          />
          <span v-if="!dirty" class="sign-canvas-hint">请在此处手写签名</span>
        </div>
        <div class="sign-canvas-actions">
          <span class="tiny">手写签名将保存为签名图片并随签字记录留痕</span>
          <span class="sign-clear" data-testid="sign-clear" @click="clearCanvas">清除重写</span>
        </div>
      </template>

      <van-button
        block
        round
        type="primary"
        class="sign-submit"
        data-testid="sign-submit"
        :loading="loading"
        :disabled="!canSubmit"
        @click="submit"
      >{{ submitText || '确认签字' }}</van-button>
      <div class="tiny sign-tip">签字将记录监护人身份与时间，提交后不可重复签字。</div>
    </template>
  </div>
</template>

<script setup lang="ts">
import { computed, nextTick, onMounted, ref, watch } from 'vue';
import { showFailToast } from 'vant';

import { uploadParentMediaApi, type ParentSignPayload } from '#/api/parent';

const props = withDefaults(
  defineProps<{
    loading?: boolean;
    disabled?: boolean;
    disabledText?: string;
    title?: string;
    submitText?: string;
  }>(),
  { loading: false, disabled: false, disabledText: '', title: '家长签字确认', submitText: '确认签字' },
);
const emit = defineEmits<{ submit: [payload: ParentSignPayload] }>();

const mode = ref<'checkbox' | 'handwriting'>('checkbox');
const agree = ref(false);
const dirty = ref(false);
const canvasRef = ref<HTMLCanvasElement | null>(null);
let ctx: CanvasRenderingContext2D | null = null;
let drawing = false;
const uploading = ref(false);

const titleText = computed(() => (props.title || '家长签字确认').replace('家长签字确认', '报告 / 计划'));
const canSubmit = computed(() => {
  if (props.loading || uploading.value) return false;
  return mode.value === 'checkbox' ? agree.value : dirty.value;
});

function setupCanvas() {
  const canvas = canvasRef.value;
  if (!canvas) return;
  const dpr = window.devicePixelRatio || 1;
  const cssWidth = canvas.parentElement?.clientWidth || 300;
  canvas.width = Math.max(1, Math.floor(cssWidth * dpr));
  canvas.height = Math.floor(140 * dpr);
  canvas.style.width = `${cssWidth}px`;
  canvas.style.height = '140px';
  ctx = canvas.getContext('2d');
  if (ctx) {
    ctx.scale(dpr, dpr);
    ctx.lineWidth = 2.4;
    ctx.lineCap = 'round';
    ctx.lineJoin = 'round';
    ctx.strokeStyle = '#211D29';
  }
  dirty.value = false;
}

watch(mode, async (m) => {
  if (m === 'handwriting') {
    await nextTick();
    setupCanvas();
  }
});

onMounted(() => {
  if (mode.value === 'handwriting') {
    void nextTick().then(setupCanvas);
  }
});

function pointOf(e: PointerEvent) {
  const rect = canvasRef.value!.getBoundingClientRect();
  return { x: e.clientX - rect.left, y: e.clientY - rect.top };
}

function onDown(e: PointerEvent) {
  if (!ctx || !canvasRef.value) return;
  e.preventDefault();
  drawing = true;
  dirty.value = true;
  try {
    canvasRef.value.setPointerCapture(e.pointerId);
  } catch {
    // ignore unsupported capture
  }
  const p = pointOf(e);
  ctx.beginPath();
  ctx.moveTo(p.x, p.y);
  ctx.lineTo(p.x + 0.01, p.y + 0.01);
  ctx.stroke();
}

function onMove(e: PointerEvent) {
  if (!drawing || !ctx) return;
  e.preventDefault();
  const p = pointOf(e);
  ctx.lineTo(p.x, p.y);
  ctx.stroke();
}

function onUp(e?: PointerEvent) {
  drawing = false;
  if (e && canvasRef.value) {
    try {
      canvasRef.value.releasePointerCapture(e.pointerId);
    } catch {
      // ignore
    }
  }
}

function clearCanvas() {
  const canvas = canvasRef.value;
  if (!canvas || !ctx) return;
  const dpr = window.devicePixelRatio || 1;
  ctx.clearRect(0, 0, canvas.width / dpr, canvas.height / dpr);
  dirty.value = false;
}

function dataUrlToBlob(dataUrl: string) {
  const parts = dataUrl.split(',');
  const mime = /:(.*?);/.exec(parts[0] ?? '')?.[1] || 'image/png';
  const binary = atob(parts[1] ?? '');
  const bytes = new Uint8Array(binary.length);
  for (let i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
  return new Blob([bytes], { type: mime });
}

async function submit() {
  if (!canSubmit.value) return;
  if (mode.value === 'checkbox') {
    emit('submit', { confirm: true, method: 'checkbox' });
    return;
  }
  const canvas = canvasRef.value;
  if (!canvas) return;
  uploading.value = true;
  try {
    const blob = dataUrlToBlob(canvas.toDataURL('image/png'));
    const file = new File([blob], `sign-${Date.now()}.png`, { type: 'image/png' });
    const up = await uploadParentMediaApi(file, 'image');
    emit('submit', { confirm: true, method: 'handwriting', signImageFileId: up.fileId });
  } catch (e: any) {
    showFailToast(e?.message || '签名图片上传失败，请重试');
  } finally {
    uploading.value = false;
  }
}
</script>

<style scoped>
.sign-panel {
  padding: 14px;
  margin-top: 12px;
  background: #F8F7FA;
  border: 1px solid #EDE7F5;
  border-radius: 14px;
}

.sign-title {
  margin-bottom: 10px;
  font-size: 15px;
  font-weight: 700;
  color: #211D29;
}

.sign-mode {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}

.sign-mode-item {
  flex: 1;
  padding: 9px 0;
  font-size: 14px;
  color: #5C708E;
  text-align: center;
  cursor: pointer;
  background: #FFFFFF;
  border: 1px solid #EDE7F5;
  border-radius: 10px;
}

.sign-mode-item.active {
  font-weight: 700;
  color: #6725E8;
  background: #EFE7FF;
  border-color: #6725E8;
}

.sign-agree {
  padding: 4px 0 12px;
  font-size: 14px;
  line-height: 1.6;
  color: #46546B;
}

.sign-canvas-wrap {
  position: relative;
  overflow: hidden;
  background: #FFFFFF;
  border: 1px dashed #EDE7F5;
  border-radius: 10px;
}

.sign-canvas {
  display: block;
  width: 100%;
  height: 140px;
  touch-action: none;
  cursor: crosshair;
}

.sign-canvas-hint {
  position: absolute;
  top: 50%;
  left: 50%;
  font-size: 14px;
  color: #EDE7F5;
  pointer-events: none;
  transform: translate(-50%, -50%);
}

.sign-canvas-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

.sign-clear {
  font-size: 13px;
  color: #6725E8;
  cursor: pointer;
}

.sign-submit {
  margin-top: 12px;
}

.sign-tip {
  margin-top: 8px;
  text-align: center;
}

.sign-disabled {
  padding: 10px 4px;
  font-size: 14px;
  line-height: 1.7;
  color: #898493;
  text-align: center;
}
</style>
