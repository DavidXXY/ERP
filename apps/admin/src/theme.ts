import type { ThemeConfig } from "ant-design-vue/es/config-provider/context";

/**
 * 管理端视觉基线：墨青 + 黄铜。
 *
 * 方向取自“工程图纸 / 经营账簿”：冷调矿物灰底、细线框、近乎方正的圆角、
 * 等宽数字。界面以扫描和操作为主，所以把装饰压到最低，把层级交给
 * 线宽、留白和字重。
 */
export const fontFamily =
  '"IBM Plex Sans", "Source Han Sans SC", "Noto Sans SC", "PingFang SC", "Microsoft YaHei", system-ui, sans-serif';

export const appTheme = {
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
    colorTextQuaternary: "#a9b3af",
    colorBgLayout: "#edf0ee",
    colorBgContainer: "#ffffff",
    colorBgElevated: "#ffffff",
    colorBorder: "#d6ddda",
    colorBorderSecondary: "#e5eae7",
    colorFillAlter: "#f4f6f4",
    colorFillSecondary: "#eef2ef",
    colorFillTertiary: "#f1f4f2",
    borderRadius: 4,
    borderRadiusLG: 6,
    borderRadiusSM: 3,
    borderRadiusXS: 2,
    controlHeight: 36,
    controlHeightLG: 42,
    controlHeightSM: 28,
    fontFamily,
    fontSize: 14,
    lineHeight: 1.6,
    boxShadow: "0 16px 40px rgba(15, 31, 29, 0.10)",
    boxShadowSecondary: "0 8px 24px rgba(15, 31, 29, 0.08)",
    boxShadowTertiary: "0 2px 6px rgba(15, 31, 29, 0.05)",
  },
  components: {
    Layout: {
      headerBg: "#ffffff",
      headerHeight: 64,
      headerPadding: "0 24px",
      bodyBg: "#edf0ee",
      siderBg: "#0f1f1d",
      triggerBg: "#0c1917",
      triggerColor: "rgba(233, 240, 237, 0.62)",
    },
    Menu: {
      darkItemBg: "#0f1f1d",
      darkSubMenuItemBg: "#0b1816",
      darkItemColor: "rgba(233, 240, 237, 0.70)",
      darkItemHoverColor: "#ffffff",
      darkItemSelectedColor: "#f4efe3",
      darkItemSelectedBg: "#173b34",
      darkItemHoverBg: "#142b27",
      darkGroupTitleColor: "rgba(233, 240, 237, 0.42)",
      itemBorderRadius: 3,
      itemHeight: 37,
      itemMarginInline: 9,
      itemMarginBlock: 2,
      subMenuItemBg: "transparent",
      iconSize: 15,
    },
    Card: {
      paddingLG: 20,
      headerHeight: 52,
      headerFontSize: 15,
      headerBg: "transparent",
      actionsBg: "#fafbfa",
      colorBorderSecondary: "#e2e8e5",
    },
    Table: {
      headerBg: "#f3f5f3",
      headerColor: "#5f706c",
      headerSplitColor: "transparent",
      headerBorderRadius: 3,
      rowHoverBg: "#f6f9f7",
      cellPaddingBlock: 11,
      cellPaddingInline: 12,
      borderColor: "#e7ece9",
      footerBg: "#fafbfa",
    },
    Button: {
      fontWeight: 500,
      primaryShadow: "none",
      defaultShadow: "none",
      dangerShadow: "none",
      paddingInline: 16,
    },
    Input: {
      activeShadow: "0 0 0 3px rgba(23, 104, 92, 0.12)",
      hoverBorderColor: "#8aa9a3",
      activeBorderColor: "#17685c",
      paddingInline: 11,
    },
    Select: {
      optionSelectedBg: "#eaf2ef",
      optionActiveBg: "#f3f7f5",
    },
    Tabs: {
      itemColor: "#5f706c",
      itemHoverColor: "#172523",
      itemSelectedColor: "#172523",
      inkBarColor: "#b9822e",
      horizontalItemPadding: "12px 0",
      titleFontSize: 14,
    },
    Modal: {
      titleFontSize: 17,
      borderRadiusLG: 8,
    },
    Tag: {
      defaultBg: "#f1f4f2",
      defaultColor: "#4e5f5b",
      borderRadiusSM: 3,
    },
    Descriptions: {
      labelBg: "#f7f9f7",
    },
    Alert: {
      borderRadiusLG: 4,
    },
    Segmented: {
      itemSelectedBg: "#ffffff",
    },
    Pagination: {
      itemActiveBg: "#eaf2ef",
    },
  },
} as ThemeConfig;
