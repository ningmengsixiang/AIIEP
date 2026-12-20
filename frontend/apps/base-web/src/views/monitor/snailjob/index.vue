<script lang="ts" setup>
import { BasePage, BaseServiceFrame } from '@base/ui-kit';

defineOptions({ name: 'MonitorSnailJob' });

const url =
  import.meta.env.VITE_SNAILJOB_URL || 'http://localhost:8800/snail-job';
</script>

<template>
  <BasePage>
    <BaseServiceFrame
      description="任务调度中心基于 SnailJob Server,独立部署于 ruoyi-extend/ruoyi-snailjob-server(端口 8800,上下文 /snail-job)。请先启动该服务,再重新检测。"
      hint="SnailJob 控制台默认账号:admin / admin"
      service-name="任务调度中心"
      :url="url"
    />
  </BasePage>
</template>
