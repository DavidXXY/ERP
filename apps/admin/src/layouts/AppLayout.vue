<template>
  <a-layout class="app-layout">
    <a-layout-sider
      v-model:collapsed="app.sidebarCollapsed"
      class="app-sider"
      collapsible
      breakpoint="lg"
      :collapsed-width="72"
      :width="252"
    >
      <div class="brand">
        <div class="brand-mark">企</div>
        <div v-if="!app.sidebarCollapsed">
          <strong>企业管理系统</strong>
          <span>一体化经营平台</span>
        </div>
      </div>
      <a-menu
        mode="inline"
        theme="dark"
        :selected-keys="[activeKey]"
        :open-keys="openKeys"
        @open-change="onOpenChange"
        @click="onMenuClick"
      >
        <a-menu-item v-if="auth.can('dashboard:view')" key="/dashboard">
          <template #icon><DashboardOutlined /></template>
          <span>经营驾驶舱</span>
        </a-menu-item>

        <a-menu-item v-if="canAccessRiskCenter" key="/risk-center">
          <template #icon><WarningOutlined /></template>
          <span>统一风险中心</span>
        </a-menu-item>

        <a-menu-item v-if="auth.can('governance:view')" key="/governance">
          <template #icon><AuditOutlined /></template>
          <span>经营治理中心</span>
        </a-menu-item>

        <a-menu-item v-if="canAccessCollaboration" key="/collaboration">
          <template #icon><ApartmentOutlined /></template>
          <span>跨部门协同中心</span>
        </a-menu-item>

        <a-menu-item
          v-if="auth.can('office:approval:view')"
          key="/office/unified-approvals"
        >
          <template #icon><AuditOutlined /></template>
          <span>统一待办</span>
        </a-menu-item>

        <a-menu-item v-if="auth.can('dashboard:view')" key="/ai/assistant">
          <template #icon><RobotOutlined /></template>
          <span>AI 助手</span>
        </a-menu-item>

        <a-sub-menu v-if="canAccessCrm" key="crm">
          <template #icon><TeamOutlined /></template>
          <template #title>CRM</template>
          <a-menu-item
            v-if="auth.can('crm:dashboard:view')"
            key="/crm/dashboard"
            >CRM仪表盘</a-menu-item
          >
          <a-menu-item v-if="auth.can('crm:customer:view')" key="/crm/customers"
            >客户池</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('crm:opportunity:view')"
            key="/crm/opportunities"
            >线索商机</a-menu-item
          >
          <a-menu-item v-if="auth.can('crm:quote:view')" key="/crm/quotes"
            >报价方案</a-menu-item
          >
          <a-menu-item v-if="auth.can('crm:contract:view')" key="/crm/contracts"
            >客户合同</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('crm:followup:view')"
            key="/crm/follow-ups"
            >跟进回访</a-menu-item
          >
          <a-menu-item v-if="auth.can('crm:renewal:view')" key="/crm/renewals"
            >续约管理</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('crm:receivable:view')"
            key="/crm/receivables"
            >合同应收</a-menu-item
          >
          <a-menu-item v-if="auth.can('crm:credit:manage')" key="/crm/credit"
            >客户信用</a-menu-item
          >
        </a-sub-menu>

        <a-sub-menu v-if="auth.can('procurement:view')" key="procurement">
          <template #icon><ShoppingCartOutlined /></template>
          <template #title>供应链采购</template>
          <a-menu-item key="/procurement/workbench">采购工作台</a-menu-item>
          <a-menu-item key="/procurement/materials">物料库</a-menu-item>
          <a-menu-item key="/procurement/requests">采购申请</a-menu-item>
          <a-menu-item key="/procurement/purchase-pool">待采购清单</a-menu-item>
          <a-menu-item key="/procurement/inquiries">询价管理</a-menu-item>
          <a-menu-item key="/procurement/framework-agreements"
            >框架协议</a-menu-item
          >
          <a-menu-item key="/procurement/central-plans">集采计划</a-menu-item>
          <a-menu-item key="/procurement/orders">采购订单</a-menu-item>
          <a-menu-item key="/procurement/receipts">到货入库</a-menu-item>
          <a-menu-item
            v-if="auth.can('procurement:payable:view')"
            key="/procurement/invoices"
            >采购发票</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('procurement:payable:view')"
            key="/procurement/payables"
            >采购应付</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('procurement:payable:view')"
            key="/procurement/accruals"
            >采购暂估</a-menu-item
          >
          <a-menu-item key="/procurement/suppliers">供应商</a-menu-item>
          <a-menu-item key="/procurement/analytics">采购分析</a-menu-item>
          <a-menu-item key="/procurement/p2p">P2P流程</a-menu-item>
        </a-sub-menu>
        <a-sub-menu v-if="auth.can('project:view')" key="projects">
          <template #icon><ProjectOutlined /></template>
          <template #title>项目管理</template>
          <a-menu-item key="/projects/list">项目列表</a-menu-item>
          <a-menu-item key="/projects/presales-support">售前支持</a-menu-item>
          <a-menu-item key="/projects/budget">预算执行</a-menu-item>
          <a-menu-item key="/projects/costs">成本明细</a-menu-item>
          <a-menu-item key="/projects/stages">阶段履历</a-menu-item>
        </a-sub-menu>
        <a-sub-menu v-if="auth.can('inventory:view')" key="inventory">
          <template #icon><InboxOutlined /></template>
          <template #title>库存管理</template>
          <a-menu-item key="/inventory/parts">库存台账</a-menu-item>
          <a-menu-item key="/inventory/warehouses">仓库与库位</a-menu-item>
          <a-menu-item key="/inventory/issues">领料管理</a-menu-item>
          <a-menu-item key="/inventory/movements">库存移动</a-menu-item>
          <a-menu-item key="/inventory/analytics">库存分析</a-menu-item>
          <a-menu-item
            v-if="auth.can('inventory:stocktake:manage')"
            key="/inventory/stocktakes"
            >库存盘点</a-menu-item
          >
          <a-menu-item v-if="auth.can('sales:order:manage')" key="/sales/orders"
            >销售管理</a-menu-item
          >
        </a-sub-menu>
        <a-sub-menu v-if="canAccessMaintenance" key="maintenance">
          <template #icon><ToolOutlined /></template>
          <template #title>售后维保</template>
          <a-menu-item key="/maintenance">维保工单</a-menu-item>
          <a-menu-item key="/maintenance?tab=equipment">设备台账</a-menu-item>
          <a-menu-item key="/maintenance?tab=plans">维护计划</a-menu-item>
          <a-menu-item key="/maintenance?tab=workforce">现场排班</a-menu-item>
          <a-menu-item key="/maintenance?tab=certificates"
            >现场资质</a-menu-item
          >
        </a-sub-menu>
        <a-sub-menu v-if="canAccessHumanResources" key="hr">
          <template #icon><CalendarOutlined /></template>
          <template #title>人事管理</template>
          <a-menu-item key="/hr">员工中心</a-menu-item>
          <a-menu-item
            v-if="auth.can('qualification:employee:view')"
            key="/hr/lifecycle"
            >入转调离</a-menu-item
          >
          <a-menu-item v-if="auth.can('workforce:view')" key="/hr/leaves"
            >请假管理</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('qualification:employee:view')"
            key="/hr/analytics"
            >人力分析</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('qualification:employee:manage')"
            key="/hr/leave-balances"
            >请假额度</a-menu-item
          >
          <a-menu-item v-if="auth.can('payroll:view')" key="/hr/payroll"
            >薪酬核算</a-menu-item
          >
        </a-sub-menu>
        <a-sub-menu v-if="canAccessQualification" key="qualification">
          <template #icon><SafetyCertificateOutlined /></template>
          <template #title>资质管理</template>
          <a-menu-item
            v-if="auth.can('qualification:view')"
            key="/qualification/dashboard"
            >资质总览</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('qualification:company:view')"
            key="/qualification/companies"
            >公司资质</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('qualification:tender:view')"
            key="/qualification/tender"
            >投标查询</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('qualification:warning:view')"
            key="/qualification/warnings"
            >预警中心</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('qualification:view')"
            key="/qualification/ai"
            >AI 资质抽取</a-menu-item
          >
        </a-sub-menu>
        <a-sub-menu v-if="canAccessOffice" key="office">
          <template #icon><FileDoneOutlined /></template>
          <template #title>OA协同</template>
          <a-menu-item
            v-if="auth.can('office:expense:view')"
            key="/office/expenses"
            >费用报销</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('office:travel:view')"
            key="/office/travels"
            >出差申请</a-menu-item
          >
          <a-menu-item v-if="auth.can('office:seal:view')" key="/office/seals"
            >用印申请</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('office:outsource:view')"
            key="/office/outsourcing"
            >外包服务</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('office:document:view')"
            key="/office/documents"
            >电子档案</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('office:notification:view')"
            key="/office/notifications"
            >消息中心</a-menu-item
          >
          <a-menu-item v-if="auth.can('office:audit:view')" key="/office/audits"
            >操作审计</a-menu-item
          >
        </a-sub-menu>
        <a-sub-menu v-if="canAccessFinance" key="finance">
          <template #icon><WalletOutlined /></template>
          <template #title>财务资金</template>
          <a-menu-item v-if="auth.can('finance:view')" key="/finance/overview"
            >资金概览</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:view')"
            key="/finance/contribution"
            >经营贡献</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:receivable:view')"
            key="/finance/receivables"
            >应收管理</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:payable:view')"
            key="/finance/payables"
            >应付管理</a-menu-item
          >
          <a-menu-item
            v-if="canAccessPaymentApplications"
            key="/finance/payment-applications"
            >付款申请</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:ledger:view')"
            key="/finance/ledger"
            >总账报表</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:tax:view')"
            key="/finance/tax-ledger"
            >税务台账</a-menu-item
          >
          <a-menu-item
            v-if="
              auth.can('finance:operations:view') ||
              auth.can('finance:operations:manage')
            "
            key="/finance/operations"
            >财务运营</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:operations:view')"
            key="/finance/budgets"
            >预算控制</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:advance:manage')"
            key="/finance/advance"
            >预收预付</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('finance:revenue:recognize')"
            key="/finance/revenue-recognition"
            >收入确认</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('fixedasset:view')"
            key="/finance/fixed-assets"
            >固定资产</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('ledger:entity:manage')"
            key="/finance/intercompany"
            >账套法人</a-menu-item
          >
        </a-sub-menu>

        <a-sub-menu
          v-if="
            auth.can('system:health:view') ||
            auth.can('system:user:view') ||
            auth.can('system:organization:view') ||
            auth.can('system:role:view') ||
            auth.can('system:permission:view') ||
            auth.can('system:ai:manage') ||
            auth.can('system:deleted-records:manage') ||
            auth.can('risk:update')
          "
          key="system"
        >
          <template #icon><SettingOutlined /></template>
          <template #title>系统设置</template>
          <a-menu-item
            v-if="auth.can('system:health:view')"
            key="/system/health"
            >系统运行情况</a-menu-item
          >
          <a-menu-item v-if="auth.can('system:user:view')" key="/system/users"
            >账号管理</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('system:organization:view')"
            key="/system/organizations"
            >组织架构</a-menu-item
          >
          <a-menu-item v-if="auth.can('system:role:view')" key="/system/roles"
            >角色管理</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('system:permission:view')"
            key="/system/permissions"
            >权限管理</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('system:role:view')"
            key="/system/approval-configs"
            >审批人员配置</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('system:role:view') || auth.can('risk:update')"
            key="/system/process-rules"
            >流程规则配置</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('system:ai:manage')"
            key="/system/ai-settings"
            >AI 模型配置</a-menu-item
          >
          <a-menu-item
            v-if="auth.can('system:deleted-records:manage')"
            key="/system/deleted-records"
            >删除回收站</a-menu-item
          >
        </a-sub-menu>
        <a-sub-menu key="self">
          <template #icon><UserOutlined /></template>
          <template #title>员工自助</template>
          <a-menu-item key="/self">我的工作台</a-menu-item>
          <a-menu-item key="/self/profile">我的档案</a-menu-item>
          <a-menu-item key="/self/leaves">我的请假</a-menu-item>
          <a-menu-item key="/self/balances">我的额度</a-menu-item>
          <a-menu-item key="/self/reports">我的汇报</a-menu-item>
          <a-menu-item key="/self/reports/inbox">下属汇报</a-menu-item>
        </a-sub-menu>
      </a-menu>
      <div
        class="sidebar-version"
        @click="auth.can('system:health:view') && router.push('/system/health')"
      >
        v{{ sysVersion }}
      </div>
    </a-layout-sider>

    <a-layout>
      <a-layout-header class="app-header">
        <div class="app-header-title">
          <a-typography-title :level="3">{{
            route.meta.title
          }}</a-typography-title>
          <span class="app-header-subtitle">统一业务与经营管理</span>
        </div>
        <GlobalSearch />
        <a-space class="app-header-actions">
          <a-dropdown :trigger="['click']" placement="bottomRight">
            <a-button type="text" aria-label="切换主题" title="切换主题">
              <template #icon><BgColorsOutlined /></template>
            </a-button>
            <template #overlay>
              <a-menu
                class="theme-menu"
                :selected-keys="[currentTheme.id]"
                @click="handleThemeChange"
              >
                <a-menu-item
                  v-for="theme in themePacks"
                  :key="theme.id"
                  class="theme-menu-item"
                >
                  <span
                    class="theme-swatch"
                    :style="{ background: theme.primary }"
                  />
                  <span class="theme-name">{{ theme.name }}</span>
                  <span class="theme-note">{{ theme.note }}</span>
                  <CheckOutlined
                    v-if="theme.id === currentTheme.id"
                    class="theme-check"
                  />
                </a-menu-item>
              </a-menu>
            </template>
          </a-dropdown>
          <a-tooltip v-if="canAccessNotifications" title="消息中心">
            <a-badge :count="unreadCount" :overflow-count="99">
              <a-button
                type="text"
                aria-label="消息中心"
                @click="router.push('/office/notifications')"
              >
                <template #icon><BellOutlined /></template>
              </a-button>
            </a-badge>
          </a-tooltip>
          <a-tooltip v-if="canAccessRiskCenter" title="统一风险中心">
            <a-button
              type="text"
              aria-label="统一风险中心"
              @click="router.push('/risk-center')"
            >
              <template #icon><WarningOutlined /></template>
            </a-button>
          </a-tooltip>
          <a-dropdown :trigger="['click']">
            <a-button type="text">
              {{ auth.user?.displayName || "当前用户" }}
            </a-button>
            <template #overlay>
              <a-menu>
                <a-menu-item key="profile" @click="router.push('/profile')">
                  <template #icon><UserOutlined /></template>个人设置
                </a-menu-item>
                <a-menu-item key="roles" disabled>
                  {{ (auth.user?.roleCodes ?? []).join(" / ") || "未加载角色" }}
                </a-menu-item>
                <a-menu-divider />
                <a-menu-item key="logout" @click="handleLogout"
                  >退出登录</a-menu-item
                >
              </a-menu>
            </template>
          </a-dropdown>
          <a-tooltip title="收起或展开导航">
            <a-button
              type="text"
              aria-label="收起或展开导航"
              @click="app.toggleSidebar"
            >
              <template #icon><MenuFoldOutlined /></template>
            </a-button>
          </a-tooltip>
        </a-space>
      </a-layout-header>

      <a-layout-content class="app-content">
        <RouterView />
      </a-layout-content>
    </a-layout>
  </a-layout>
</template>

<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from "vue";
import { useRoute, useRouter } from "vue-router";
import DashboardOutlined from "@ant-design/icons-vue/DashboardOutlined";
import CalendarOutlined from "@ant-design/icons-vue/CalendarOutlined";
import ApartmentOutlined from "@ant-design/icons-vue/ApartmentOutlined";
import AuditOutlined from "@ant-design/icons-vue/AuditOutlined";
import BellOutlined from "@ant-design/icons-vue/BellOutlined";
import BgColorsOutlined from "@ant-design/icons-vue/BgColorsOutlined";
import CheckOutlined from "@ant-design/icons-vue/CheckOutlined";
import FileDoneOutlined from "@ant-design/icons-vue/FileDoneOutlined";
import InboxOutlined from "@ant-design/icons-vue/InboxOutlined";
import MenuFoldOutlined from "@ant-design/icons-vue/MenuFoldOutlined";
import ProjectOutlined from "@ant-design/icons-vue/ProjectOutlined";
import RobotOutlined from "@ant-design/icons-vue/RobotOutlined";
import SafetyCertificateOutlined from "@ant-design/icons-vue/SafetyCertificateOutlined";
import SettingOutlined from "@ant-design/icons-vue/SettingOutlined";
import ShoppingCartOutlined from "@ant-design/icons-vue/ShoppingCartOutlined";
import TeamOutlined from "@ant-design/icons-vue/TeamOutlined";
import ToolOutlined from "@ant-design/icons-vue/ToolOutlined";
import WalletOutlined from "@ant-design/icons-vue/WalletOutlined";
import WarningOutlined from "@ant-design/icons-vue/WarningOutlined";
import UserOutlined from "@ant-design/icons-vue/UserOutlined";
import GlobalSearch from "./GlobalSearch.vue";
import { getUnreadNotificationCount } from "@/api/office";
import { useAppStore } from "@/stores/app";
import { request } from "@/api/http";
import { useAuthStore } from "@/stores/auth";
import { applyTheme, currentTheme, themePacks } from "@/theme";
import { message } from "ant-design-vue";

const app = useAppStore();
const auth = useAuthStore();

function handleThemeChange(info: { key: string | number }) {
  const id = String(info.key);
  applyTheme(id);
  const theme = themePacks.find((item) => item.id === id);
  if (theme) message.success(`已切换为「${theme.name}」`);
}
const unreadCount = ref(0);
let notificationCountInitialized = false;
let notificationTimer: ReturnType<typeof setInterval> | undefined;

async function refreshUnreadCount() {
  if (!canAccessNotifications.value) {
    unreadCount.value = 0;
    return;
  }
  try {
    const nextCount = await getUnreadNotificationCount();
    if (
      notificationCountInitialized &&
      nextCount > unreadCount.value &&
      localStorage.getItem("ops_erp_browser_notifications") === "enabled" &&
      "Notification" in window &&
      Notification.permission === "granted"
    ) {
      new Notification("企业管理系统", {
        body: `您有 ${nextCount} 条未读消息`,
      });
    }
    unreadCount.value = nextCount;
    notificationCountInitialized = true;
  } catch {}
}

function handleNotificationCountChanged(event: Event) {
  const count = (event as CustomEvent<number>).detail;
  if (Number.isInteger(count) && count >= 0) unreadCount.value = count;
  else void refreshUnreadCount();
}

onMounted(async () => {
  if (!canAccessNotifications.value) return;
  await refreshUnreadCount();
  window.addEventListener(
    "notification-count-changed",
    handleNotificationCountChanged,
  );
  notificationTimer = setInterval(refreshUnreadCount, 30000);
});

onBeforeUnmount(() => {
  window.removeEventListener(
    "notification-count-changed",
    handleNotificationCountChanged,
  );
  if (notificationTimer) clearInterval(notificationTimer);
});
const route = useRoute();
const router = useRouter();
const openKeys = ref<string[]>(
  route.path.startsWith("/self")
    ? ["self"]
    : route.path.startsWith("/finance")
      ? ["finance"]
      : route.path.startsWith("/office")
        ? ["office"]
        : route.path.startsWith("/qualification")
          ? ["qualification"]
          : route.path.startsWith("/system")
            ? ["system"]
            : route.path.startsWith("/crm")
              ? ["crm"]
              : route.path.startsWith("/procurement")
                ? ["procurement"]
                : route.path.startsWith("/inventory")
                  ? ["inventory"]
                  : route.path.startsWith("/maintenance")
                    ? ["maintenance"]
                    : route.path.startsWith("/projects")
                      ? ["projects"]
                      : [],
);

const activeKey = computed(() => route.path);
const canAccessNotifications = computed(() =>
  auth.can("office:notification:view"),
);
const canAccessCrm = computed(() =>
  [
    "crm:customer:view",
    "crm:opportunity:view",
    "crm:quote:view",
    "crm:contract:view",
    "crm:followup:view",
    "crm:renewal:view",
    "crm:receivable:view",
    "crm:profile:view",
  ].some((permission) => auth.can(permission)),
);
const canAccessPaymentApplications = computed(() =>
  [
    "finance:payable:view",
    "finance:payment:approve",
    "finance:payment:execute",
  ].some((permission) => auth.can(permission)),
);
const canAccessFinance = computed(() =>
  [
    "finance:view",
    "finance:receivable:view",
    "finance:payable:view",
    "finance:payment:approve",
    "finance:payment:execute",
    "finance:ledger:view",
    "finance:operations:view",
    "finance:operations:manage",
  ].some((permission) => auth.can(permission)),
);
const canAccessRiskCenter = computed(() =>
  [
    "dashboard:view",
    "risk:view",
    "office:approval:view",
    "office:notification:view",
    "office:expense:view",
    "office:outsource:view",
    "office:travel:view",
    "office:seal:view",
    "inventory:view",
    "procurement:view",
    "project:view",
    "finance:receivable:view",
    "finance:payable:view",
    "qualification:warning:view",
    "crm:renewal:view",
  ].some((permission) => auth.can(permission)),
);
const canAccessCollaboration = computed(() =>
  [
    "dashboard:view",
    "risk:view",
    "office:approval:view",
    "office:notification:view",
    "crm:opportunity:view",
    "crm:quote:view",
    "crm:contract:view",
    "crm:receivable:view",
    "procurement:view",
    "inventory:view",
    "project:view",
    "finance:view",
    "finance:receivable:view",
    "finance:payable:view",
  ].some((permission) => auth.can(permission)),
);
const canAccessHumanResources = computed(() =>
  [
    "qualification:employee:view",
    "qualification:certificate:view",
    "workforce:view",
  ].some((permission) => auth.can(permission)),
);
// 售后维保模块已关闭（如需重新启用，恢复下方权限判断即可）
const canAccessMaintenance = computed(() => false);
const canAccessQualification = computed(() =>
  [
    "qualification:view",
    "qualification:company:view",
    "qualification:tender:view",
    "qualification:warning:view",
  ].some((permission) => auth.can(permission)),
);
const canAccessOffice = computed(() =>
  [
    "office:view",
    "office:expense:view",
    "office:outsource:view",
    "office:travel:view",
    "office:seal:view",
    "office:document:view",
    "office:notification:view",
    "office:audit:view",
  ].some((permission) => auth.can(permission)),
);

function onOpenChange(keys: string[]) {
  openKeys.value = keys;
}

const sysVersion = ref(__APP_VERSION__);
onMounted(async () => {
  try {
    const versionData = await request<{ version: string }>({
      method: "GET",
      url: "/system/version",
    });
    sysVersion.value = versionData.version;
  } catch {}
});
function onMenuClick(event: { key: string }) {
  router.push(event.key);
}

function handleLogout() {
  auth.logout();
  router.replace("/login");
}
</script>

<style>
.sidebar-version {
  padding: 8px 24px;
  color: #8c8c8c;
  font-size: 11px;
  cursor: pointer;
  text-align: center;
  border-top: 1px solid #f0f0f0;
  margin-top: auto;
}
.sidebar-version:hover {
  color: #1890ff;
}
</style>
