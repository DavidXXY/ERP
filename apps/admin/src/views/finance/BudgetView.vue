<template>
  <div class="page-stack">
    <a-card>
      <template #title>预算控制</template>
      <template #extra>
        <a-space>
          <a-select
            v-model:value="fiscalYear"
            :options="yearOptions"
            style="width: 120px"
            @change="loadData"
          />
          <a-button
            v-if="auth.can('finance:operations:manage')"
            type="primary"
            @click="openCreate"
            >新增预算</a-button
          >
          <a-button :loading="loading" @click="loadData">
            <template #icon><ReloadOutlined /></template>刷新</a-button
          >
        </a-space>
      </template>
      <a-alert
        type="info"
        show-icon
        message="审批通过的费用报销会按科目与项目占用预算；未配置预算的科目不做拦截。"
        style="margin-bottom: 12px"
      />
      <a-table
        :columns="columns"
        :data-source="budgets"
        :loading="loading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: FinanceBudget) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'scope'">
            {{
              record.scopeType === "COMPANY"
                ? "公司"
                : projectName(record.scopeId)
            }}
          </template>
          <template v-else-if="column.key === 'usage'">
            <a-progress
              :percent="usagePercent(record)"
              :status="usagePercent(record) >= 100 ? 'exception' : 'normal'"
              size="small"
            />
          </template>
          <template v-else-if="column.key === 'available'">
            <span :class="{ 'text-danger': record.availableAmount < 0 }">
              {{ Number(record.availableAmount).toFixed(2) }}
            </span>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="editOpen"
      title="新增预算"
      :confirm-loading="submitting"
      @ok="submit"
    >
      <a-form layout="vertical">
        <a-form-item label="预算范围" required>
          <a-radio-group v-model:value="form.scopeType">
            <a-radio value="COMPANY">公司</a-radio>
            <a-radio value="PROJECT">项目</a-radio>
          </a-radio-group>
        </a-form-item>
        <a-form-item v-if="form.scopeType === 'PROJECT'" label="项目" required>
          <a-select
            v-model:value="form.scopeId"
            show-search
            option-filter-prop="label"
            :options="projectOptions"
          />
        </a-form-item>
        <a-form-item label="科目编码" required>
          <a-input
            v-model:value="form.accountCode"
            placeholder="如 6602 管理费用"
          />
        </a-form-item>
        <a-form-item label="预算金额（元）" required>
          <a-input-number
            v-model:value="form.amount"
            :min="0"
            style="width: 100%"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import ReloadOutlined from "@ant-design/icons-vue/ReloadOutlined";
import {
  listFinanceBudgets,
  saveFinanceBudget,
  type FinanceBudget,
} from "@/api/finance";
import { listProjects, type Project } from "@/api/project";
import { useAuthStore } from "@/stores/auth";
import { errorText } from "@/utils/error";

const auth = useAuthStore();
const loading = ref(false);
const submitting = ref(false);
const fiscalYear = ref(new Date().getFullYear());
const budgets = ref<FinanceBudget[]>([]);
const projects = ref<Project[]>([]);
const editOpen = ref(false);

const form = reactive({
  scopeType: "COMPANY" as "COMPANY" | "PROJECT",
  scopeId: undefined as string | undefined,
  accountCode: "",
  amount: 0,
});

const yearOptions = computed(() => {
  const current = new Date().getFullYear();
  return [current - 1, current, current + 1].map((y) => ({
    value: y,
    label: `${y} 年`,
  }));
});

const projectOptions = computed(() =>
  projects.value.map((p) => ({
    value: p.id,
    label: `${p.code || ""} ${p.name}`.trim(),
  })),
);

const columns = [
  { title: "年度", dataIndex: "fiscalYear", width: 80 },
  { title: "范围", key: "scope", width: 160 },
  { title: "科目", dataIndex: "accountCode", width: 130 },
  { title: "预算", dataIndex: "amount", width: 120 },
  { title: "已占用", dataIndex: "usedAmount", width: 120 },
  { title: "执行率", key: "usage", width: 160 },
  { title: "可用", key: "available", width: 120 },
];

function projectName(id?: string) {
  return projects.value.find((p) => p.id === id)?.name || "全部项目";
}

function usagePercent(record: FinanceBudget) {
  if (!record.amount) return 0;
  return Math.min(
    100,
    Math.round((Number(record.usedAmount) / Number(record.amount)) * 100),
  );
}

onMounted(async () => {
  await loadData();
  try {
    const page = await listProjects({ page: 1, size: 200 });
    projects.value = page.content || [];
  } catch (e) {
    message.error(errorText(e, "项目加载失败"));
  }
});

async function loadData() {
  loading.value = true;
  try {
    budgets.value = await listFinanceBudgets(fiscalYear.value);
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  form.scopeType = "COMPANY";
  form.scopeId = undefined;
  form.accountCode = "";
  form.amount = 0;
  editOpen.value = true;
}

async function submit() {
  if (!form.accountCode.trim() || !form.amount) {
    return message.warning("请填写科目与预算金额（元）");
  }
  if (form.scopeType === "PROJECT" && !form.scopeId) {
    return message.warning("请选择项目");
  }
  submitting.value = true;
  try {
    await saveFinanceBudget({
      fiscalYear: fiscalYear.value,
      scopeType: form.scopeType,
      scopeId: form.scopeType === "PROJECT" ? form.scopeId : undefined,
      accountCode: form.accountCode.trim(),
      amount: form.amount,
    });
    message.success("预算已保存");
    editOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "保存失败"));
  } finally {
    submitting.value = false;
  }
}
</script>
