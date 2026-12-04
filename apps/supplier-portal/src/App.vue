<template>
  <a-config-provider :locale="zhCN" :theme="theme">
    <RouterView />
  </a-config-provider>
</template>

<script setup lang="ts">
import zhCN from "ant-design-vue/es/locale/zh_CN";

/**
 * 与主系统共用视觉基线：墨青 + 黄铜、冷调灰底、细线框。
 * 供应商端只保留更宽松的阅读节奏，不另起一套色。
 */
const theme = {
  token: {
    colorPrimary: "#17685c",
    colorInfo: "#17685c",
    colorLink: "#17685c",
    colorSuccess: "#2e7d55",
    colorWarning: "#b27a1f",
    colorError: "#b04437",
    colorText: "#172523",
    colorTextSecondary: "#5f706c",
    colorTextTertiary: "#8a9692",
    colorBgLayout: "#edf0ee",
    colorBgContainer: "#ffffff",
    colorBorder: "#d6ddda",
    colorBorderSecondary: "#e5eae7",
    borderRadius: 4,
    borderRadiusLG: 6,
    controlHeight: 36,
    fontFamily:
      '"IBM Plex Sans", "Source Han Sans SC", "Noto Sans SC", "PingFang SC", "Microsoft YaHei", system-ui, sans-serif',
    fontSize: 14,
    lineHeight: 1.6,
  },
};
</script>
