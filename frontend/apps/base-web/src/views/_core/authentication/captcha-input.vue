<script lang="ts" setup>
import { Input } from 'ant-design-vue';

import { captchaState, refreshCaptcha } from './captcha-state';

defineOptions({ name: 'CaptchaInput' });

const modelValue = defineModel<string>({ default: '' });
</script>

<template>
  <div class="flex w-full items-center gap-2">
    <Input
      v-model:value="modelValue"
      class="h-11 flex-1"
      placeholder="请输入验证码"
    />
    <img
      v-if="captchaState.img"
      :src="`data:image/jpeg;base64,${captchaState.img}`"
      alt="验证码"
      class="h-11 w-[96px] shrink-0 cursor-pointer rounded-xl border border-solid border-gray-200"
      title="点击刷新验证码"
      @click="refreshCaptcha"
    />
  </div>
</template>
