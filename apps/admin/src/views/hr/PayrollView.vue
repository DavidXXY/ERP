<template>
  <div class="page-stack">
    <a-card>
      <template #title>薪酬核算</template>
      <template #extra>
        <a-space>
          <a-button type="primary" @click="openRun">计提工资</a-button>
          <a-button :loading="loading" @click="loadData">
            <template #icon><ReloadOutlined /></template>刷新</a-button
          >
        </a-space>
      </template>
      <a-table
        :columns="columns"
        :data-source="runs"
        :loading="loading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: PayrollRun) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-tag :color="record.status === 'PAID' ? 'green' : 'blue'">
              {{ record.status === "PAID" ? "已发放" : "已计提" }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'actions'">
            <a-button
              v-if="record.status !== 'PAID'"
              size="small"
              type="primary"
              :loading="actingPeriod === record.period"
              @click="pay(record)"
              >发放</a-button
            >
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="runOpen"
      title="计提工资"
      :confirm-loading="submitting"
      @ok="submitRun"
    >
      <a-form layout="vertical">
        <a-form-item label="工资期间（YYYY-MM）" required>
          <a-input v-model:value="period" placeholder="2026-12" />
        </a-form-item>
        <a-alert
          type="info"
          show-icon
          message="按员工薪资项汇总应发，自动计算社保与七级累进个税；计提后生成 6602/2211/2212/22210102 凭证。"
        />
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { message } from "ant-design-vue";
import ReloadOutlined from "@ant-design/icons-vue/ReloadOutlined";
import {
  listPayrollRuns,
  runPayroll,
  payPayroll,
  type PayrollRun,
} from "@/api/extensions";
import { errorText } from "@/utils/error";

const loading = ref(false);
const submitting = ref(false);
const actingPeriod = ref("");
const runs = ref<PayrollRun[]>([]);
const runOpen = ref(false);
const period = ref(new Date().toISOString().slice(0, 7));

const columns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "期间", dataIndex: "period", width: 110 },
  { title: "应发合计", dataIndex: "totalGross", width: 120 },
  { title: "社保合计", dataIndex: "totalSocial", width: 120 },
  { title: "个税合计", dataIndex: "totalTax", width: 120 },
  { title: "实发合计", dataIndex: "totalNet", width: 120 },
  { title: "状态", key: "status", width: 100 },
  { title: "操作", key: "actions", width: 90 },
];

onMounted(loadData);
async function loadData() {
  loading.value = true;
  try {
    runs.value = await listPayrollRuns();
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

function openRun() {
  period.value = new Date().toISOString().slice(0, 7);
  runOpen.value = true;
}

async function submitRun() {
  if (!/^\d{4}-\d{2}$/.test(period.value))
    return message.warning("期间格式应为 YYYY-MM");
  submitting.value = true;
  try {
    await runPayroll(period.value);
    message.success("工资已计提并生成凭证");
    runOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "计提失败"));
  } finally {
    submitting.value = false;
  }
}

async function pay(run: PayrollRun) {
  actingPeriod.value = run.period;
  try {
    await payPayroll(run.period);
    message.success("工资已发放并过账");
    await loadData();
  } catch (e) {
    message.error(errorText(e, "发放失败"));
  } finally {
    actingPeriod.value = "";
  }
}
</script>
