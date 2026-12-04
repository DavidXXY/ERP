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
            <a-tag :color="statusColor(record.status)">{{
              statusText(record.status)
            }}</a-tag>
          </template>
          <template v-else-if="column.key === 'actions'">
            <a-space>
              <a-button
                v-if="record.status === 'CALCULATED'"
                size="small"
                :loading="actingPeriod === record.period"
                @click="openReview(record)"
                >复核</a-button
              >
              <a-button
                v-if="record.status === 'APPROVED'"
                size="small"
                type="primary"
                :loading="actingPeriod === record.period"
                @click="pay(record)"
                >发放</a-button
              >
            </a-space>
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

    <a-modal v-model:open="reviewOpen" title="薪酬复核">
      <template #footer>
        <a-space>
          <a-button @click="reviewOpen = false">取消</a-button>
          <a-button danger :loading="reviewing" @click="decide('REJECTED')"
            >驳回</a-button
          >
          <a-button
            type="primary"
            :loading="reviewing"
            @click="decide('APPROVED')"
            >通过</a-button
          >
        </a-space>
      </template>
      <a-alert
        type="info"
        show-icon
        message="复核人与计提人、发放人必须分离；通过后才能发放。"
        style="margin-bottom: 12px"
      />
      <a-textarea
        v-model:value="reviewComment"
        :rows="3"
        placeholder="复核意见"
      />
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
  reviewPayroll,
  type PayrollRun,
} from "@/api/extensions";
import { errorText } from "@/utils/error";

const loading = ref(false);
const submitting = ref(false);
const actingPeriod = ref("");
const runs = ref<PayrollRun[]>([]);
const runOpen = ref(false);
const period = ref(new Date().toISOString().slice(0, 7));
const reviewOpen = ref(false);
const reviewing = ref(false);
const reviewTarget = ref<PayrollRun>();
const reviewDecision = ref<"APPROVED" | "REJECTED">("APPROVED");
const reviewComment = ref("");

function statusText(status: string) {
  return (
    {
      CALCULATED: "待复核",
      APPROVED: "已复核",
      REJECTED: "已驳回",
      PAID: "已发放",
      CONFIRMED: "已确认",
    }[status] || status
  );
}

function statusColor(status: string) {
  return (
    {
      CALCULATED: "blue",
      APPROVED: "cyan",
      REJECTED: "red",
      PAID: "green",
    }[status] || "default"
  );
}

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

function openReview(run: PayrollRun) {
  reviewTarget.value = run;
  reviewDecision.value = "APPROVED";
  reviewComment.value = "";
  reviewOpen.value = true;
}

async function decide(decision: "APPROVED" | "REJECTED") {
  reviewDecision.value = decision;
  await submitReview();
}

async function submitReview() {
  if (!reviewTarget.value) return;
  reviewing.value = true;
  try {
    await reviewPayroll(reviewTarget.value.period, {
      decision: reviewDecision.value,
      comment: reviewComment.value.trim() || undefined,
    });
    message.success(
      reviewDecision.value === "APPROVED" ? "复核通过" : "已驳回",
    );
    reviewOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "复核失败"));
  } finally {
    reviewing.value = false;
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
