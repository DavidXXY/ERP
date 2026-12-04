<template>
  <div class="page-stack">
    <a-card>
      <template #title>客户信用额度</template>
      <a-space wrap>
        <a-select
          v-model:value="customerId"
          show-search
          allow-clear
          placeholder="选择客户"
          style="width: 320px"
          :filter-option="filterOption"
          :options="customerOptions"
          @change="loadCredit"
        />
        <a-button :loading="loading" @click="loadCredit">刷新</a-button>
      </a-space>
    </a-card>

    <a-card v-if="credit">
      <template #title>{{ credit.customerName }}</template>
      <template #extra>
        <a-tag :color="credit.creditBlocked ? 'red' : 'green'">
          {{ credit.creditBlocked ? "已冻结接单" : "正常" }}
        </a-tag>
      </template>

      <a-row :gutter="16">
        <a-col :span="6">
          <a-statistic
            title="信用额度（元）"
            :value="credit.creditLimit ?? 0"
            :precision="2"
          />
        </a-col>
        <a-col :span="6">
          <a-statistic
            title="未结应收（元）"
            :value="credit.outstandingReceivables"
            :precision="2"
          />
        </a-col>
        <a-col :span="6">
          <a-statistic
            title="已批未发订单（元）"
            :value="credit.openOrderAmount"
            :precision="2"
          />
        </a-col>
        <a-col :span="6">
          <a-statistic
            title="合计敞口（元）"
            :value="credit.totalExposure"
            :precision="2"
            :value-style="{ color: overLimit ? '#cf1322' : undefined }"
          />
        </a-col>
      </a-row>

      <a-alert
        v-if="overLimit"
        type="warning"
        show-icon
        style="margin-top: 16px"
        message="敞口已超过信用额度"
        description="超过额度后，销售订单审批与发货会被拦截；如需继续接单，请先回款或调整额度。"
      />

      <a-divider />

      <a-form layout="inline" :model="form">
        <a-form-item label="信用额度（元）">
          <a-input-number
            v-model:value="form.creditLimit"
            :min="0"
            :precision="2"
            style="width: 180px"
          />
        </a-form-item>
        <a-form-item label="冻结接单">
          <a-switch v-model:checked="form.creditBlocked" />
        </a-form-item>
        <a-form-item>
          <a-button type="primary" :loading="saving" @click="save"
            >保存</a-button
          >
        </a-form-item>
      </a-form>
      <p class="muted">
        额度为 0
        或留空表示不启用信用管控；冻结后该客户的新订单审批与发货都会被拒绝。
        保存后将生成审批申请，需由他人复核后才生效。
      </p>

      <a-divider>额度调整申请</a-divider>
      <a-table
        :columns="requestColumns"
        :data-source="requests"
        :pagination="{ pageSize: 5 }"
        :row-key="(r: CreditLimitRequest) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'change'">
            {{ Number(record.oldCreditLimit ?? 0).toFixed(2) }} →
            {{ Number(record.newCreditLimit).toFixed(2) }}
          </template>
          <template v-else-if="column.key === 'status'">
            <a-tag :color="requestStatusColor(record.status)">{{
              requestStatusText(record.status)
            }}</a-tag>
          </template>
          <template v-else-if="column.key === 'actions'">
            <a-space v-if="record.status === 'PENDING_APPROVAL'">
              <a-button
                size="small"
                type="primary"
                @click="openReview(record, 'APPROVED')"
                >通过</a-button
              >
              <a-button
                size="small"
                danger
                @click="openReview(record, 'REJECTED')"
                >驳回</a-button
              >
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="reviewOpen"
      :title="reviewDecision === 'APPROVED' ? '通过额度调整' : '驳回额度调整'"
      :confirm-loading="deciding"
      @ok="submitReview"
    >
      <a-textarea
        v-model:value="reviewComment"
        :rows="3"
        placeholder="审批意见"
      />
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import { listCustomers, type CustomerSummary } from "@/api/crm";
import {
  decideCreditLimitRequest,
  getCustomerCredit,
  listCreditLimitRequests,
  setCustomerCredit,
  type CreditInfo,
  type CreditLimitRequest,
} from "@/api/extensions";

const customers = ref<CustomerSummary[]>([]);
const customerId = ref<string>();
const credit = ref<CreditInfo>();
const loading = ref(false);
const saving = ref(false);
const form = reactive({ creditLimit: 0, creditBlocked: false });
const requests = ref<CreditLimitRequest[]>([]);
const reviewOpen = ref(false);
const reviewTarget = ref<CreditLimitRequest>();
const reviewDecision = ref<"APPROVED" | "REJECTED">("APPROVED");
const reviewComment = ref("");
const deciding = ref(false);

const requestColumns = [
  { title: "申请时间", dataIndex: "createdAt", width: 170 },
  { title: "额度变化", key: "change", width: 180 },
  { title: "申请人", dataIndex: "applicant", width: 120 },
  { title: "状态", key: "status", width: 110 },
  { title: "审批人", dataIndex: "approvedBy", width: 120 },
  { title: "操作", key: "actions", width: 140 },
];

function requestStatusText(status: string) {
  return (
    { PENDING_APPROVAL: "待审批", APPROVED: "已通过", REJECTED: "已驳回" }[
      status
    ] || status
  );
}

function requestStatusColor(status: string) {
  return (
    { PENDING_APPROVAL: "blue", APPROVED: "green", REJECTED: "red" }[status] ||
    "default"
  );
}

async function loadRequests() {
  if (!customerId.value) {
    requests.value = [];
    return;
  }
  try {
    const all = await listCreditLimitRequests();
    requests.value = all.filter((item) => item.customerId === customerId.value);
  } catch {
    requests.value = [];
  }
}

function openReview(
  record: CreditLimitRequest,
  decision: "APPROVED" | "REJECTED",
) {
  reviewTarget.value = record;
  reviewDecision.value = decision;
  reviewComment.value = "";
  reviewOpen.value = true;
}

async function submitReview() {
  if (!reviewTarget.value) return;
  deciding.value = true;
  try {
    await decideCreditLimitRequest(reviewTarget.value.id, {
      decision: reviewDecision.value,
      comment: reviewComment.value.trim() || undefined,
    });
    message.success(reviewDecision.value === "APPROVED" ? "已通过" : "已驳回");
    reviewOpen.value = false;
    await loadCredit();
    await loadRequests();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "审批失败");
  } finally {
    deciding.value = false;
  }
}

const customerOptions = computed(() =>
  customers.value.map((customer) => ({
    label: `${customer.name}${customer.code ? `（${customer.code}）` : ""}`,
    value: customer.id,
  })),
);

const overLimit = computed(() => {
  const limit = credit.value?.creditLimit ?? 0;
  return limit > 0 && (credit.value?.totalExposure ?? 0) > limit;
});

function filterOption(input: string, option?: { label?: string }) {
  return (option?.label ?? "").toLowerCase().includes(input.toLowerCase());
}

async function loadCredit() {
  if (!customerId.value) {
    credit.value = undefined;
    return;
  }
  loading.value = true;
  try {
    credit.value = await getCustomerCredit(customerId.value);
    form.creditLimit = credit.value.creditLimit ?? 0;
    form.creditBlocked = credit.value.creditBlocked;
    await loadRequests();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载信用信息失败");
  } finally {
    loading.value = false;
  }
}

async function save() {
  if (!customerId.value) return;
  saving.value = true;
  try {
    credit.value = await setCustomerCredit(customerId.value, {
      creditLimit: form.creditLimit,
      creditBlocked: form.creditBlocked,
    });
    message.success("额度调整已提交审批，审批通过后生效");
    await loadRequests();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "保存失败");
  } finally {
    saving.value = false;
  }
}

onMounted(async () => {
  try {
    customers.value = await listCustomers();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载客户失败");
  }
});
</script>

<style scoped>
.muted {
  margin-top: 12px;
  color: rgba(0, 0, 0, 0.45);
  font-size: 12px;
}
</style>
