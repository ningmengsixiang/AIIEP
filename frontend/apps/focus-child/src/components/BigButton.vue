<script lang="ts" setup>
defineOptions({ name: 'BigButton' });

withDefaults(
  defineProps<{
    disabled?: boolean;
    tone?: 'ghost' | 'primary' | 'soft';
    type?: 'button' | 'submit';
  }>(),
  { disabled: false, tone: 'primary', type: 'button' },
);
</script>

<template>
  <button
    class="child-button"
    :class="[
      {
        'child-button--ghost': tone === 'ghost',
        'child-button--soft': tone === 'soft',
      },
    ]"
    :disabled="disabled"
    :type="type"
  >
    <slot></slot>
  </button>
</template>
