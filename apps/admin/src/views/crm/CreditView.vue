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
      </p>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import { listCustomers, type CustomerSummary } from "@/api/crm";
import {
  getCustomerCredit,
  setCustomerCredit,
  type CreditInfo,
} from "@/api/extensions";

const customers = ref<CustomerSummary[]>([]);
const customerId = ref<string>();
const credit = ref<CreditInfo>();
const loading = ref(false);
const saving = ref(false);
const form = reactive({ creditLimit: 0, creditBlocked: false });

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
    message.success("信用额度已保存");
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
