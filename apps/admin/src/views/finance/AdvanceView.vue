<template>
  <div class="page-stack">
    <a-card>
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="receipts" tab="预收款">
          <template #tab>
            <span>预收款</span>
          </template>
          <div class="toolbar">
            <a-button type="primary" @click="openReceipt">新建预收</a-button>
            <a-button :loading="loading" @click="loadData">刷新</a-button>
          </div>
          <a-table
            :columns="receiptColumns"
            :data-source="receipts"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: AdvanceReceipt) => r.id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'status'">
                <a-tag :color="statusColor(record.status)">{{
                  statusLabel(record.status)
                }}</a-tag>
              </template>
              <template v-else-if="column.key === 'actions'">
                <a-button
                  size="small"
                  :disabled="
                    record.available <= 0 || record.status === 'SETTLED'
                  "
                  @click="openApplyReceipt(record)"
                  >核销</a-button
                >
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="payments" tab="预付款">
          <div class="toolbar">
            <a-button type="primary" @click="openPayment">新建预付</a-button>
            <a-button :loading="loading" @click="loadData">刷新</a-button>
          </div>
          <a-table
            :columns="paymentColumns"
            :data-source="payments"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: AdvancePayment) => r.id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'status'">
                <a-tag :color="statusColor(record.status)">{{
                  statusLabel(record.status)
                }}</a-tag>
              </template>
              <template v-else-if="column.key === 'actions'">
                <a-button
                  size="small"
                  :disabled="
                    record.available <= 0 || record.status === 'SETTLED'
                  "
                  @click="openApplyPayment(record)"
                  >核销</a-button
                >
              </template>
            </template>
          </a-table>
        </a-tab-pane>
      </a-tabs>
    </a-card>

    <a-modal
      v-model:open="receiptOpen"
      title="新建预收款"
      :confirm-loading="submitting"
      @ok="submitReceipt"
    >
      <a-form layout="vertical">
        <a-form-item label="客户" required>
          <a-select
            v-model:value="receiptForm.customerId"
            show-search
            :filter-option="filterOption"
            :options="customerOptions"
            placeholder="选择客户"
          />
        </a-form-item>
        <a-form-item label="收款金额（元）" required>
          <a-input-number
            v-model:value="receiptForm.amount"
            :min="0.01"
            :precision="2"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="收款日期" required>
          <a-date-picker
            v-model:value="receiptForm.receivedDate"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="银行流水号">
          <a-input v-model:value="receiptForm.referenceNo" :maxlength="80" />
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model:value="receiptForm.remark" :rows="2" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="paymentOpen"
      title="新建预付款"
      :confirm-loading="submitting"
      @ok="submitPayment"
    >
      <a-form layout="vertical">
        <a-form-item label="供应商" required>
          <a-select
            v-model:value="paymentForm.supplierId"
            show-search
            :filter-option="filterOption"
            :options="supplierOptions"
            placeholder="选择供应商"
          />
        </a-form-item>
        <a-form-item label="付款金额（元）" required>
          <a-input-number
            v-model:value="paymentForm.amount"
            :min="0.01"
            :precision="2"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="付款日期" required>
          <a-date-picker
            v-model:value="paymentForm.paidDate"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="银行流水号">
          <a-input v-model:value="paymentForm.referenceNo" :maxlength="80" />
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model:value="paymentForm.remark" :rows="2" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="applyReceiptOpen"
      title="核销预收款"
      :confirm-loading="submitting"
      @ok="submitApplyReceipt"
    >
      <a-form layout="vertical">
        <a-form-item label="预收单">
          <a-input :value="applyingReceipt?.code" disabled />
        </a-form-item>
        <a-form-item label="核销应收" required>
          <a-select
            v-model:value="applyReceiptForm.receivableId"
            :options="openReceivableOptions"
            placeholder="选择该客户未结应收"
            @change="onReceivableChange"
          />
        </a-form-item>
        <a-form-item label="核销金额（元）" required>
          <a-input-number
            v-model:value="applyReceiptForm.amount"
            :min="0.01"
            :max="applyReceiptMax"
            :precision="2"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="核销日期" required>
          <a-date-picker
            v-model:value="applyReceiptForm.applyDate"
            style="width: 100%"
          />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="applyPaymentOpen"
      title="核销预付款"
      :confirm-loading="submitting"
      @ok="submitApplyPayment"
    >
      <a-form layout="vertical">
        <a-form-item label="预付单">
          <a-input :value="applyingPayment?.code" disabled />
        </a-form-item>
        <a-form-item label="核销应付" required>
          <a-select
            v-model:value="applyPaymentForm.payableId"
            :options="openPayableOptions"
            placeholder="选择该供应商未结应付"
            @change="onPayableChange"
          />
        </a-form-item>
        <a-form-item label="核销金额（元）" required>
          <a-input-number
            v-model:value="applyPaymentForm.amount"
            :min="0.01"
            :max="applyPaymentMax"
            :precision="2"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="核销日期" required>
          <a-date-picker
            v-model:value="applyPaymentForm.applyDate"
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
import dayjs, { type Dayjs } from "dayjs";
import { listCustomers } from "@/api/crm";
import { listSuppliers } from "@/api/procurement";
import { listFinancePayables } from "@/api/finance";
import {
  applyAdvancePayment,
  applyAdvanceReceipt,
  createAdvancePayment,
  createAdvanceReceipt,
  listAdvancePayments,
  listAdvanceReceipts,
  type AdvancePayment,
  type AdvanceReceipt,
} from "@/api/extensions";

type ReceivableOption = {
  id: string;
  customerId: string;
  label: string;
  outstanding: number;
};
type PayableOption = {
  id: string;
  supplierId: string;
  label: string;
  outstanding: number;
};

const activeTab = ref("receipts");
const loading = ref(false);
const submitting = ref(false);
const receipts = ref<AdvanceReceipt[]>([]);
const payments = ref<AdvancePayment[]>([]);
const customerOptions = ref<{ label: string; value: string }[]>([]);
const supplierOptions = ref<{ label: string; value: string }[]>([]);
const receivableOptions = ref<ReceivableOption[]>([]);
const payableOptions = ref<PayableOption[]>([]);

const receiptOpen = ref(false);
const paymentOpen = ref(false);
const applyReceiptOpen = ref(false);
const applyPaymentOpen = ref(false);
const applyingReceipt = ref<AdvanceReceipt>();
const applyingPayment = ref<AdvancePayment>();

const today = () => dayjs();
const receiptForm = reactive({
  customerId: undefined as string | undefined,
  amount: 0,
  receivedDate: today(),
  referenceNo: "",
  remark: "",
});
const paymentForm = reactive({
  supplierId: undefined as string | undefined,
  amount: 0,
  paidDate: today(),
  referenceNo: "",
  remark: "",
});
const applyReceiptForm = reactive({
  receivableId: undefined as string | undefined,
  amount: 0,
  applyDate: today(),
});
const applyPaymentForm = reactive({
  payableId: undefined as string | undefined,
  amount: 0,
  applyDate: today(),
});

const applyReceiptMax = computed(() =>
  Math.min(
    applyingReceipt.value?.available ?? 0,
    receivableOptions.value.find(
      (option) => option.id === applyReceiptForm.receivableId,
    )?.outstanding ?? 0,
  ),
);
const applyPaymentMax = computed(() =>
  Math.min(
    applyingPayment.value?.available ?? 0,
    payableOptions.value.find(
      (option) => option.id === applyPaymentForm.payableId,
    )?.outstanding ?? 0,
  ),
);

const openReceivableOptions = computed(() =>
  receivableOptions.value
    .filter((option) => option.customerId === applyingReceipt.value?.customerId)
    .map((option) => ({
      label: option.label,
      value: option.id,
    })),
);
const openPayableOptions = computed(() =>
  payableOptions.value
    .filter((option) => option.supplierId === applyingPayment.value?.supplierId)
    .map((option) => ({
      label: option.label,
      value: option.id,
    })),
);

const receiptColumns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "客户", dataIndex: "customerName", width: 160 },
  { title: "金额（元）", dataIndex: "amount", width: 110 },
  { title: "已核销", dataIndex: "settledAmount", width: 110 },
  { title: "可用", dataIndex: "available", width: 110 },
  { title: "状态", key: "status", width: 100 },
  { title: "收款日", dataIndex: "receivedDate", width: 110 },
  { title: "操作", key: "actions", width: 80 },
];
const paymentColumns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "供应商", dataIndex: "supplierName", width: 160 },
  { title: "金额（元）", dataIndex: "amount", width: 110 },
  { title: "已核销", dataIndex: "settledAmount", width: 110 },
  { title: "可用", dataIndex: "available", width: 110 },
  { title: "状态", key: "status", width: 100 },
  { title: "付款日", dataIndex: "paidDate", width: 110 },
  { title: "操作", key: "actions", width: 80 },
];

function statusColor(status: string) {
  return status === "SETTLED"
    ? "green"
    : status === "PARTIAL"
      ? "blue"
      : "orange";
}
function statusLabel(status: string) {
  return status === "SETTLED"
    ? "已核销"
    : status === "PARTIAL"
      ? "部分核销"
      : "未核销";
}
function filterOption(input: string, option?: { label?: string }) {
  return (option?.label ?? "").toLowerCase().includes(input.toLowerCase());
}

async function loadData() {
  loading.value = true;
  try {
    const [r, p] = await Promise.all([
      listAdvanceReceipts(),
      listAdvancePayments(),
    ]);
    receipts.value = r;
    payments.value = p;
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载失败");
  } finally {
    loading.value = false;
  }
}

async function loadOptions() {
  try {
    const [customers, suppliers, receivables, payables] = await Promise.all([
      listCustomers(),
      listSuppliers(0, 200),
      listFinanceReceivables(),
      listFinancePayables(),
    ]);
    customerOptions.value = customers.map((customer) => ({
      label: customer.name,
      value: customer.id,
    }));
    supplierOptions.value = suppliers.content.map((supplier) => ({
      label: supplier.name,
      value: supplier.id,
    }));
    receivableOptions.value = receivables
      .filter((receivable) => receivable.status !== "SETTLED")
      .filter((receivable) => (receivable.outstandingAmount ?? 0) > 0)
      .map((receivable) => ({
        id: receivable.id,
        customerId: receivable.customerId,
        outline: receivable.outstandingAmount,
        outstanding: receivable.outstandingAmount,
        label: `${receivable.code ?? receivable.sourceNo} · ${receivable.contractName ?? ""} · 未结 ${receivable.outstandingAmount.toFixed(2)} 元`,
      }));
    payableOptions.value = payables
      .filter(
        (payable) =>
          payable.status !== "PAID" && payable.status !== "CANCELLED",
      )
      .filter((payable) => (payable.outstandingAmount ?? 0) > 0)
      .map((payable) => ({
        id: payable.id,
        supplierId: payable.supplierId,
        outstanding: payable.outstandingAmount,
        label: `${payable.code ?? payable.orderCode} · ${payable.supplierName} · 未结 ${payable.outstandingAmount.toFixed(2)} 元`,
      }));
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载选项失败");
  }
}

// Receivable 与应付分别来自 CRM 与财务模块，避免与本页类型命名冲突
async function listFinanceReceivables() {
  const { listReceivables } = await import("@/api/crm");
  return listReceivables();
}

function openReceipt() {
  receiptForm.customerId = undefined;
  receiptForm.amount = 0;
  receiptForm.receivedDate = today();
  receiptForm.referenceNo = "";
  receiptForm.remark = "";
  receiptOpen.value = true;
}
function openPayment() {
  paymentForm.supplierId = undefined;
  paymentForm.amount = 0;
  paymentForm.paidDate = today();
  paymentForm.referenceNo = "";
  paymentForm.remark = "";
  paymentOpen.value = true;
}

async function submitReceipt() {
  if (!receiptForm.customerId || receiptForm.amount <= 0) {
    message.warning("请选择客户并填写金额");
    return;
  }
  submitting.value = true;
  try {
    await createAdvanceReceipt({
      customerId: receiptForm.customerId,
      amount: receiptForm.amount,
      receivedDate: receiptForm.receivedDate.format("YYYY-MM-DD"),
      referenceNo: receiptForm.referenceNo || undefined,
      remark: receiptForm.remark || undefined,
    });
    message.success("预收款已登记");
    receiptOpen.value = false;
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "保存失败");
  } finally {
    submitting.value = false;
  }
}

async function submitPayment() {
  if (!paymentForm.supplierId || paymentForm.amount <= 0) {
    message.warning("请选择供应商并填写金额");
    return;
  }
  submitting.value = true;
  try {
    await createAdvancePayment({
      supplierId: paymentForm.supplierId,
      amount: paymentForm.amount,
      paidDate: paymentForm.paidDate.format("YYYY-MM-DD"),
      referenceNo: paymentForm.referenceNo || undefined,
      remark: paymentForm.remark || undefined,
    });
    message.success("预付款已登记");
    paymentOpen.value = false;
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "保存失败");
  } finally {
    submitting.value = false;
  }
}

function openApplyReceipt(record: AdvanceReceipt) {
  applyingReceipt.value = record;
  applyReceiptForm.receivableId = undefined;
  applyReceiptForm.amount = 0;
  applyReceiptForm.applyDate = today();
  applyReceiptOpen.value = true;
}
function openApplyPayment(record: AdvancePayment) {
  applyingPayment.value = record;
  applyPaymentForm.payableId = undefined;
  applyPaymentForm.amount = 0;
  applyPaymentForm.applyDate = today();
  applyPaymentOpen.value = true;
}

function onReceivableChange(value: string) {
  const option = receivableOptions.value.find((item) => item.id === value);
  applyReceiptForm.amount = Math.min(
    applyingReceipt.value?.available ?? 0,
    option?.outstanding ?? 0,
  );
}
function onPayableChange(value: string) {
  const option = payableOptions.value.find((item) => item.id === value);
  applyPaymentForm.amount = Math.min(
    applyingPayment.value?.available ?? 0,
    option?.outstanding ?? 0,
  );
}

async function submitApplyReceipt() {
  if (
    !applyingReceipt.value ||
    !applyReceiptForm.receivableId ||
    applyReceiptForm.amount <= 0
  ) {
    message.warning("请选择应收并填写核销金额");
    return;
  }
  submitting.value = true;
  try {
    await applyAdvanceReceipt(
      applyingReceipt.value.id,
      applyReceiptForm.receivableId,
      {
        amount: applyReceiptForm.amount,
        applyDate: applyReceiptForm.applyDate.format("YYYY-MM-DD"),
      },
    );
    message.success("核销成功");
    applyReceiptOpen.value = false;
    await Promise.all([loadData(), loadOptions()]);
  } catch (error) {
    message.error(error instanceof Error ? error.message : "核销失败");
  } finally {
    submitting.value = false;
  }
}

async function submitApplyPayment() {
  if (
    !applyingPayment.value ||
    !applyPaymentForm.payableId ||
    applyPaymentForm.amount <= 0
  ) {
    message.warning("请选择应付并填写核销金额");
    return;
  }
  submitting.value = true;
  try {
    await applyAdvancePayment(
      applyingPayment.value.id,
      applyPaymentForm.payableId,
      {
        amount: applyPaymentForm.amount,
        applyDate: applyPaymentForm.applyDate.format("YYYY-MM-DD"),
      },
    );
    message.success("核销成功");
    applyPaymentOpen.value = false;
    await Promise.all([loadData(), loadOptions()]);
  } catch (error) {
    message.error(error instanceof Error ? error.message : "核销失败");
  } finally {
    submitting.value = false;
  }
}

onMounted(async () => {
  await Promise.all([loadData(), loadOptions()]);
});
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
</style>
