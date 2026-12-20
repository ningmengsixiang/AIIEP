<script lang="ts" setup>
import { BasePage, BaseServiceFrame } from '@base/ui-kit';

defineOptions({ name: 'MonitorAdmin' });

const url =
  import.meta.env.VITE_MONITOR_ADMIN_URL || 'http://localhost:9090/admin';
</script>

<template>
  <BasePage>
    <BaseServiceFrame
      description="Admin 监控基于 Spring Boot Admin,独立部署于 ruoyi-extend/ruoyi-monitor-admin(端口 9090)。请先启动该服务,再重新检测。"
      hint="监控登录账号:ruoyi / 123456(见后端 pom.xml monitor 配置)"
      service-name="Admin 监控"
      :url="url"
    />
  </BasePage>
</template>
