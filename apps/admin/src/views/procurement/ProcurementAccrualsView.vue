<template>
  <div class="page-stack">
    <a-card>
      <template #title>采购暂估</template>
      <template #extra>
        <a-space>
          <a-date-picker
            v-model:value="month"
            picker="month"
            value-format="YYYY-MM"
            :allow-clear="false"
            @change="loadData"
          />
          <a-button type="primary" :loading="acting" @click="post"
            >计提暂估</a-button
          >
          <a-button :loading="acting" @click="reverse">红字冲回</a-button>
          <a-button :loading="loading" @click="loadData">
            <template #icon><ReloadOutlined /></template>刷新</a-button
          >
        </a-space>
      </template>
      <a-alert
        type="info"
        show-icon
        message="已质检未开票的到货按不含税金额暂估入账（借 1405 / 贷 2201）；发票审核通过时自动冲回。"
        style="margin-bottom: 12px"
      />
      <a-table
        :columns="columns"
        :data-source="rows"
        :loading="loading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: PurchaseAccrualRow) => r.receiptId + r.status"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-tag :color="statusColor(record.status)">{{
              statusText(record.status)
            }}</a-tag>
          </template>
        </template>
      </a-table>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { onMounted, ref } from "vue";
import { message } from "ant-design-vue";
import ReloadOutlined from "@ant-design/icons-vue/ReloadOutlined";
import {
  listPurchaseAccruals,
  postPurchaseAccruals,
  reversePurchaseAccruals,
  type PurchaseAccrualRow,
} from "@/api/procurement";
import { errorText } from "@/utils/error";

const loading = ref(false);
const acting = ref(false);
const month = ref(new Date().toISOString().slice(0, 7));
const rows = ref<PurchaseAccrualRow[]>([]);

const columns = [
  { title: "到货单", dataIndex: "receiptCode", width: 150 },
  { title: "采购订单", dataIndex: "orderCode", width: 150 },
  { title: "合格数量", dataIndex: "qualifiedQty", width: 110 },
  { title: "暂估数量", dataIndex: "accrualQty", width: 110 },
  { title: "含税金额（元）", dataIndex: "grossAmount", width: 130 },
  { title: "暂估金额（元）", dataIndex: "netAmount", width: 130 },
  { title: "状态", key: "status", width: 100 },
];

function statusText(status: string) {
  return (
    { PENDING: "待计提", ACCRUED: "已计提", REVERSED: "已冲回" }[status] ||
    status
  );
}

function statusColor(status: string) {
  return (
    { PENDING: "orange", ACCRUED: "blue", REVERSED: "default" }[status] ||
    "default"
  );
}

function periodParams() {
  const [year, monthValue] = month.value.split("-").map(Number);
  return { year, month: monthValue };
}

onMounted(loadData);

async function loadData() {
  loading.value = true;
  try {
    const { year, month: monthValue } = periodParams();
    rows.value = await listPurchaseAccruals(year, monthValue);
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

async function post() {
  acting.value = true;
  try {
    const { year, month: monthValue } = periodParams();
    const summary = await postPurchaseAccruals(year, monthValue);
    message.success(
      `已计提 ${summary.created} 张到货单，金额 ${Number(summary.amount).toFixed(2)}`,
    );
    await loadData();
  } catch (e) {
    message.error(errorText(e, "计提失败"));
  } finally {
    acting.value = false;
  }
}

async function reverse() {
  acting.value = true;
  try {
    const { year, month: monthValue } = periodParams();
    const summary = await reversePurchaseAccruals(year, monthValue);
    message.success(`已冲回 ${summary.reversed} 笔暂估`);
    await loadData();
  } catch (e) {
    message.error(errorText(e, "冲回失败"));
  } finally {
    acting.value = false;
  }
}
</script>
