import { computed, reactive } from "vue";
import type { ThemeConfig } from "ant-design-vue/es/config-provider/context";

/**
 * 管理端视觉基线。
 *
 * 方向取自“工程图纸 / 经营账簿”：冷调矿物灰底、细线框、近乎方正的圆角、
 * 等宽数字。界面以扫描和操作为主，所以把装饰压到最低，把层级交给
 * 线宽、留白和字重。
 *
 * 同一套结构下提供多组配色。颜色同时写入 Ant Design 主题 token 与
 * CSS 变量（main.css / 登录页 / 侧栏），切换时无需刷新页面。
 */
export const fontFamily =
  '"IBM Plex Sans", "Source Han Sans SC", "Noto Sans SC", "PingFang SC", "Microsoft YaHei", system-ui, sans-serif';

export interface ThemePalette {
  id: string;
  name: string;
  note: string;
  primary: string;
  primaryDeep: string;
  primarySoft: string;
  primaryRgb: string;
  accent: string;
  accentSoft: string;
  accentRgb: string;
  ink: string;
  ink2: string;
  inkRgb: string;
  paper: string;
  surface: string;
  line: string;
  lineSoft: string;
  text: string;
  muted: string;
  muted2: string;
  tableHead: string;
  tableHover: string;
  panel: string;
  siderBg: string;
  siderTop: string;
  siderBottom: string;
  siderActive: string;
  siderHover: string;
  siderText: string;
  siderFg: string;
  siderAccent: string;
  success: string;
  warning: string;
  error: string;
}

export const themePacks: ThemePalette[] = [
  {
    id: "jade",
    name: "墨青",
    note: "工程账簿 · 默认",
    primary: "#17685c",
    primaryDeep: "#114f46",
    primarySoft: "#eaf2ef",
    primaryRgb: "23, 104, 92",
    accent: "#b9822e",
    accentSoft: "#f3e7cd",
    accentRgb: "185, 130, 46",
    ink: "#0f1f1d",
    ink2: "#173b34",
    inkRgb: "15, 31, 29",
    paper: "#edf0ee",
    surface: "#ffffff",
    line: "#d6ddda",
    lineSoft: "#e5eae7",
    text: "#172523",
    muted: "#5f706c",
    muted2: "#8a9692",
    tableHead: "#f3f5f3",
    tableHover: "#f6f9f7",
    panel: "#f6f8f6",
    siderBg: "#0f1f1d",
    siderTop: "#112522",
    siderBottom: "#0c1917",
    siderActive: "#173b34",
    siderHover: "#142b27",
    siderText: "#f4efe3",
    siderFg: "233, 240, 237",
    siderAccent: "#e5c98e",
    success: "#2e7d55",
    warning: "#b27a1f",
    error: "#b04437",
  },
  {
    id: "indigo",
    name: "黛蓝",
    note: "深海图纸 · 冷静",
    primary: "#2f5d8a",
    primaryDeep: "#234a70",
    primarySoft: "#e8eef5",
    primaryRgb: "47, 93, 138",
    accent: "#c08a3e",
    accentSoft: "#f2e6cf",
    accentRgb: "192, 138, 62",
    ink: "#111b26",
    ink2: "#1d3048",
    inkRgb: "17, 27, 38",
    paper: "#eef1f4",
    surface: "#ffffff",
    line: "#d5dce3",
    lineSoft: "#e3e9ee",
    text: "#18242f",
    muted: "#5c6b7a",
    muted2: "#8996a3",
    tableHead: "#f2f4f7",
    tableHover: "#f6f8fb",
    panel: "#f7f9fb",
    siderBg: "#101a26",
    siderTop: "#142233",
    siderBottom: "#0a131d",
    siderActive: "#1c3047",
    siderHover: "#16263a",
    siderText: "#eef3f8",
    siderFg: "238, 243, 248",
    siderAccent: "#d8b878",
    success: "#2f7d5b",
    warning: "#b27a1f",
    error: "#b04437",
  },
  {
    id: "ochre",
    name: "赭石",
    note: "暖调工料 · 沉稳",
    primary: "#9c4f2c",
    primaryDeep: "#7d3d20",
    primarySoft: "#f6ece6",
    primaryRgb: "156, 79, 44",
    accent: "#c08a3e",
    accentSoft: "#f3e6cf",
    accentRgb: "192, 138, 62",
    ink: "#221813",
    ink2: "#3a241b",
    inkRgb: "34, 24, 19",
    paper: "#f1eeea",
    surface: "#ffffff",
    line: "#ddd2c7",
    lineSoft: "#e8dfd6",
    text: "#261a14",
    muted: "#6d5c52",
    muted2: "#998a80",
    tableHead: "#f5f1ec",
    tableHover: "#faf6f2",
    panel: "#faf7f3",
    siderBg: "#1c1310",
    siderTop: "#2a1c15",
    siderBottom: "#140d0a",
    siderActive: "#3a241b",
    siderHover: "#2e1f17",
    siderText: "#f6efe6",
    siderFg: "246, 239, 230",
    siderAccent: "#dcbf8c",
    success: "#4f7a4a",
    warning: "#b27a1f",
    error: "#a63d32",
  },
  {
    id: "plum",
    name: "绛紫",
    note: "印鉴朱墨 · 克制",
    primary: "#6d3f5b",
    primaryDeep: "#552f46",
    primarySoft: "#f1e9ef",
    primaryRgb: "109, 63, 91",
    accent: "#b08a4f",
    accentSoft: "#f2e8d5",
    accentRgb: "176, 138, 79",
    ink: "#1e141b",
    ink2: "#3a2332",
    inkRgb: "30, 20, 27",
    paper: "#f0edf0",
    surface: "#ffffff",
    line: "#ddd4dc",
    lineSoft: "#e8e0e7",
    text: "#241823",
    muted: "#6b5866",
    muted2: "#968692",
    tableHead: "#f4f0f4",
    tableHover: "#f9f5f8",
    panel: "#f8f4f7",
    siderBg: "#1a1119",
    siderTop: "#281a26",
    siderBottom: "#120b11",
    siderActive: "#3a2332",
    siderHover: "#2d1c28",
    siderText: "#f5edf3",
    siderFg: "245, 237, 243",
    siderAccent: "#d9bb8f",
    success: "#4f7a55",
    warning: "#b27a1f",
    error: "#b04437",
  },
  {
    id: "graphite",
    name: "松烟",
    note: "素墨灰阶 · 安静",
    primary: "#3f5d57",
    primaryDeep: "#304842",
    primarySoft: "#e9efed",
    primaryRgb: "63, 93, 87",
    accent: "#9c7b45",
    accentSoft: "#f0e8d8",
    accentRgb: "156, 123, 69",
    ink: "#151a19",
    ink2: "#263330",
    inkRgb: "21, 26, 25",
    paper: "#eef0ef",
    surface: "#ffffff",
    line: "#d4d9d6",
    lineSoft: "#e2e7e4",
    text: "#1b2422",
    muted: "#5e6b67",
    muted2: "#8b9793",
    tableHead: "#f2f4f3",
    tableHover: "#f6f8f7",
    panel: "#f7f9f8",
    siderBg: "#121716",
    siderTop: "#1a2220",
    siderBottom: "#0d1110",
    siderActive: "#263330",
    siderHover: "#1d2725",
    siderText: "#eef2f0",
    siderFg: "238, 242, 240",
    siderAccent: "#cbb383",
    success: "#4f7a55",
    warning: "#a9762a",
    error: "#a8433a",
  },
];

const STORAGE_KEY = "ops_erp_theme";
const DEFAULT_THEME_ID = themePacks[0].id;
const paletteById = new Map(themePacks.map((item) => [item.id, item]));

const state = reactive({ id: DEFAULT_THEME_ID });

export const currentTheme = computed(
  () => paletteById.get(state.id) ?? themePacks[0],
);

function buildTheme(p: ThemePalette): ThemeConfig {
  return {
    token: {
      colorPrimary: p.primary,
      colorInfo: p.primary,
      colorLink: p.primary,
      colorSuccess: p.success,
      colorWarning: p.warning,
      colorError: p.error,
      colorText: p.text,
      colorTextSecondary: p.muted,
      colorTextTertiary: p.muted2,
      colorTextQuaternary: p.muted2,
      colorBgLayout: p.paper,
      colorBgContainer: p.surface,
      colorBgElevated: p.surface,
      colorBorder: p.line,
      colorBorderSecondary: p.lineSoft,
      colorFillAlter: p.surface,
      colorFillSecondary: p.primarySoft,
      colorFillTertiary: p.tableHead,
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
      boxShadow: `0 16px 40px rgba(${p.inkRgb}, 0.10)`,
      boxShadowSecondary: `0 8px 24px rgba(${p.inkRgb}, 0.08)`,
      boxShadowTertiary: `0 2px 6px rgba(${p.inkRgb}, 0.05)`,
    },
    components: {
      Layout: {
        headerBg: p.surface,
        headerHeight: 64,
        headerPadding: "0 24px",
        bodyBg: p.paper,
        siderBg: p.siderBg,
        triggerBg: p.siderBottom,
        triggerColor: `rgba(${p.siderFg}, 0.62)`,
      },
      Menu: {
        darkItemBg: p.siderBg,
        darkSubMenuItemBg: p.siderBottom,
        darkItemColor: `rgba(${p.siderFg}, 0.70)`,
        darkItemHoverColor: p.surface,
        darkItemSelectedColor: p.siderText,
        darkItemSelectedBg: p.siderActive,
        darkItemHoverBg: p.siderHover,
        darkGroupTitleColor: `rgba(${p.siderFg}, 0.42)`,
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
        actionsBg: p.panel,
        colorBorderSecondary: p.lineSoft,
      },
      Table: {
        headerBg: p.tableHead,
        headerColor: p.muted,
        headerSplitColor: "transparent",
        headerBorderRadius: 3,
        rowHoverBg: p.tableHover,
        cellPaddingBlock: 11,
        cellPaddingInline: 12,
        borderColor: p.lineSoft,
        footerBg: p.panel,
      },
      Button: {
        fontWeight: 500,
        primaryShadow: "none",
        defaultShadow: "none",
        dangerShadow: "none",
        paddingInline: 16,
      },
      Input: {
        activeShadow: `0 0 0 3px rgba(${p.primaryRgb}, 0.12)`,
        hoverBorderColor: p.primary,
        activeBorderColor: p.primary,
        paddingInline: 11,
      },
      Select: {
        optionSelectedBg: p.primarySoft,
        optionActiveBg: p.tableHover,
      },
      Tabs: {
        itemColor: p.muted,
        itemHoverColor: p.text,
        itemSelectedColor: p.text,
        inkBarColor: p.accent,
        horizontalItemPadding: "12px 0",
        titleFontSize: 14,
      },
      Modal: {
        titleFontSize: 17,
        borderRadiusLG: 8,
      },
      Tag: {
        defaultBg: p.tableHead,
        defaultColor: p.muted,
        borderRadiusSM: 3,
      },
      Descriptions: {
        labelBg: p.panel,
      },
      Alert: {
        borderRadiusLG: 4,
      },
      Segmented: {
        itemSelectedBg: p.surface,
      },
      Pagination: {
        itemActiveBg: p.primarySoft,
      },
    },
  } as ThemeConfig;
}

export const appTheme = computed(() => buildTheme(currentTheme.value));

export function applyTheme(id: string, persist = true) {
  const palette = paletteById.get(id) ?? themePacks[0];
  state.id = palette.id;
  const root = document.documentElement;
  root.dataset.theme = palette.id;
  const vars: Record<string, string> = {
    "--ink": palette.ink,
    "--ink-2": palette.ink2,
    "--ink-rgb": palette.inkRgb,
    "--paper": palette.paper,
    "--surface": palette.surface,
    "--line": palette.line,
    "--line-soft": palette.lineSoft,
    "--text": palette.text,
    "--muted": palette.muted,
    "--muted-2": palette.muted2,
    "--jade": palette.primary,
    "--jade-deep": palette.primaryDeep,
    "--primary-soft": palette.primarySoft,
    "--primary-rgb": palette.primaryRgb,
    "--brass": palette.accent,
    "--brass-soft": palette.accentSoft,
    "--accent-rgb": palette.accentRgb,
    "--danger": palette.error,
    "--success": palette.success,
    "--warning": palette.warning,
    "--table-head": palette.tableHead,
    "--table-hover": palette.tableHover,
    "--panel": palette.panel,
    "--sider-bg": palette.siderBg,
    "--sider-top": palette.siderTop,
    "--sider-bottom": palette.siderBottom,
    "--sider-active": palette.siderActive,
    "--sider-hover": palette.siderHover,
    "--sider-text": palette.siderText,
    "--sider-fg": palette.siderFg,
    "--sider-accent": palette.siderAccent,
  };
  for (const [key, value] of Object.entries(vars)) {
    root.style.setProperty(key, value);
  }
  if (persist) {
    try {
      localStorage.setItem(STORAGE_KEY, palette.id);
    } catch {
      // 隐私模式下忽略持久化失败，主题仍在当前会话生效。
    }
  }
}

export function initTheme() {
  let saved: string | null = null;
  try {
    saved = localStorage.getItem(STORAGE_KEY);
  } catch {
    saved = null;
  }
  applyTheme(saved ?? DEFAULT_THEME_ID, false);
}
