<template>
  <div class="page-stack">
    <a-card>
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="orders" tab="销售订单">
          <div class="toolbar">
            <a-button type="primary" @click="openOrderModal">新建订单</a-button>
            <a-button @click="loadData">刷新</a-button>
          </div>
          <a-table
            :columns="orderColumns"
            :data-source="orders"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: SalesOrder) => r.id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'status'">
                <a-tag :color="orderStatusColor(record.status)">{{
                  orderStatusLabel(record.status)
                }}</a-tag>
              </template>
              <template v-else-if="column.key === 'actions'">
                <a-space>
                  <a-button
                    v-if="record.status === 'DRAFT'"
                    size="small"
                    type="primary"
                    :loading="actingId === record.id"
                    @click="approveOrder(record)"
                    >审批</a-button
                  >
                  <a-button
                    v-if="
                      record.status === 'APPROVED' ||
                      record.status === 'PARTIAL_SHIPPED'
                    "
                    size="small"
                    type="primary"
                    ghost
                    @click="openShipmentModal(record)"
                    >发货</a-button
                  >
                  <a-button
                    v-if="record.status === 'DRAFT'"
                    size="small"
                    danger
                    @click="cancelOrder(record)"
                    >取消</a-button
                  >
                </a-space>
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="shipments" tab="发货记录">
          <a-table
            :columns="shipmentColumns"
            :data-source="shipments"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: SalesShipment) => r.id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'actions'">
                <a-button size="small" @click="openReturnModal(record)"
                  >退货</a-button
                >
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="returns" tab="退货记录">
          <a-table
            :columns="returnColumns"
            :data-source="returns"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: SalesReturn) => r.id"
            size="small"
          />
        </a-tab-pane>
      </a-tabs>
    </a-card>

    <a-modal
      v-model:open="orderModalOpen"
      title="新建销售订单"
      width="820px"
      :confirm-loading="submitting"
      @ok="submitOrder"
    >
      <a-form layout="vertical">
        <a-row :gutter="12">
          <a-col :span="8">
            <a-form-item label="客户" required>
              <a-select
                v-model:value="orderForm.customerId"
                show-search
                option-filter-prop="label"
                :options="customerOptions"
                placeholder="选择客户"
              />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="订单日期" required>
              <a-date-picker
                v-model:value="orderForm.orderDate"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="税率（%）">
              <a-input-number
                v-model:value="orderForm.taxRate"
                :min="0"
                :max="100"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="备注">
          <a-input v-model:value="orderForm.remark" />
        </a-form-item>
        <a-form-item label="订单明细" required>
          <a-table
            :columns="orderLineColumns"
            :data-source="orderForm.lines"
            :pagination="false"
            :row-key="(r: OrderFormLine) => r.partId"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'part'">
                <a-select
                  v-model:value="record.partId"
                  show-search
                  option-filter-prop="label"
                  :options="partOptions"
                  placeholder="选择物料"
                  style="width: 100%"
                />
              </template>
              <template v-else-if="column.key === 'quantity'">
                <a-input-number
                  v-model:value="record.quantity"
                  :min="0.01"
                  style="width: 100%"
                />
              </template>
              <template v-else-if="column.key === 'unitPrice'">
                <a-input-number
                  v-model:value="record.unitPrice"
                  :min="0"
                  style="width: 100%"
                />
              </template>
              <template v-else-if="column.key === 'amount'">
                {{ lineAmount(record).toFixed(2) }}
              </template>
              <template v-else-if="column.key === 'op'">
                <a-button
                  type="link"
                  danger
                  size="small"
                  @click="removeOrderLine(record)"
                  >删除</a-button
                >
              </template>
            </template>
          </a-table>
          <a-button
            type="dashed"
            block
            style="margin-top: 8px"
            @click="addOrderLine"
            >添加明细</a-button
          >
        </a-form-item>
        <div class="total-line">
          含税金额合计：<strong>{{ orderTotal.toFixed(2) }}</strong> 元
        </div>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="shipmentModalOpen"
      title="销售发货"
      width="720px"
      :confirm-loading="submitting"
      @ok="submitShipment"
    >
      <a-form layout="vertical">
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="订单">
              <a-input :value="shipmentOrder?.code" disabled />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="发货日期" required>
              <a-date-picker
                v-model:value="shipmentForm.shipmentDate"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="发货明细" required>
          <a-table
            :columns="shipLineColumns"
            :data-source="shipmentForm.lines"
            :pagination="false"
            :row-key="(r: SalesShipmentLine) => r.orderLineId"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'part'">{{
                record.partName || record.partId
              }}</template>
              <template v-else-if="column.key === 'remaining'">{{
                record.remaining
              }}</template>
              <template v-else-if="column.key === 'quantity'">
                <a-input-number
                  v-model:value="record.quantity"
                  :min="0"
                  :max="record.remaining"
                  style="width: 100%"
                />
              </template>
            </template>
          </a-table>
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="returnModalOpen"
      title="销售退货"
      width="720px"
      :confirm-loading="submitting"
      @ok="submitReturn"
    >
      <a-form layout="vertical">
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="发货单">
              <a-input :value="returnShipment?.code" disabled />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="退货日期" required>
              <a-date-picker
                v-model:value="returnForm.returnDate"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="退货原因">
          <a-input v-model:value="returnForm.reason" />
        </a-form-item>
        <a-form-item label="退货明细" required>
          <a-table
            :columns="returnLineColumns"
            :data-source="returnForm.lines"
            :pagination="false"
            :row-key="(r: SalesReturnLine) => r.shipmentLineId"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'part'">{{
                record.partName || record.partId
              }}</template>
              <template v-else-if="column.key === 'remaining'">{{
                record.remaining
              }}</template>
              <template v-else-if="column.key === 'quantity'">
                <a-input-number
                  v-model:value="record.quantity"
                  :min="0"
                  :max="record.remaining"
                  style="width: 100%"
                />
              </template>
            </template>
          </a-table>
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import { listCustomers, type CustomerSummary } from "@/api/crm";
import { listInventoryParts, type InventoryPart } from "@/api/inventory";
import {
  listSalesOrders,
  listSalesShipments,
  listSalesReturns,
  createSalesOrder,
  createSalesShipment,
  createSalesReturn,
  approveSalesOrder,
  cancelSalesOrder,
  type SalesOrder,
  type SalesOrderLine,
  type SalesShipment,
  type SalesShipmentLine,
  type SalesReturn,
  type SalesReturnLine,
} from "@/api/extensions";
import { errorText } from "@/utils/error";

type OrderFormLine = {
  partId: string;
  quantity: number;
  unitPrice: number;
  partName?: string;
};

const activeTab = ref("orders");
const loading = ref(false);
const submitting = ref(false);
const actingId = ref("");
const orders = ref<SalesOrder[]>([]);
const shipments = ref<SalesShipment[]>([]);
const returns = ref<SalesReturn[]>([]);
const customers = ref<CustomerSummary[]>([]);
const parts = ref<InventoryPart[]>([]);

const orderModalOpen = ref(false);
const shipmentModalOpen = ref(false);
const returnModalOpen = ref(false);
const shipmentOrder = ref<SalesOrder | null>(null);
const returnShipment = ref<SalesShipment | null>(null);

const orderForm = reactive({
  customerId: "",
  orderDate: new Date().toISOString().slice(0, 10),
  taxRate: 13,
  remark: "",
  lines: [] as Array<{
    partId: string;
    quantity: number;
    unitPrice: number;
    partName?: string;
  }>,
});
const shipmentForm = reactive({
  shipmentDate: new Date().toISOString().slice(0, 10),
  lines: [] as Array<{
    orderLineId: string;
    partId: string;
    partName?: string;
    quantity: number;
    remaining: number;
  }>,
});
const returnForm = reactive({
  returnDate: new Date().toISOString().slice(0, 10),
  reason: "",
  lines: [] as Array<{
    shipmentLineId: string;
    partId: string;
    partName?: string;
    quantity: number;
    remaining: number;
  }>,
});

const customerOptions = computed(() =>
  customers.value.map((c) => ({
    value: c.id,
    label: `${c.code || ""} ${c.name}`.trim(),
  })),
);
const partOptions = computed(() =>
  parts.value.map((p) => ({
    value: p.id,
    label: `${p.code || ""} ${p.name}`.trim(),
    part: p,
  })),
);

const orderColumns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "客户", dataIndex: "customerName", width: 160 },
  { title: "金额（含税，元）", dataIndex: "totalAmount", width: 120 },
  { title: "状态", key: "status", width: 110 },
  { title: "日期", dataIndex: "orderDate", width: 120 },
  { title: "操作", key: "actions", width: 180 },
];
const shipmentColumns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "订单", dataIndex: "orderCode", width: 150 },
  { title: "客户", dataIndex: "customerName", width: 160 },
  { title: "成本", dataIndex: "totalCost", width: 120 },
  { title: "日期", dataIndex: "shipmentDate", width: 120 },
  { title: "操作", key: "actions", width: 90 },
];
const returnColumns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "订单", dataIndex: "orderCode", width: 150 },
  { title: "客户", dataIndex: "customerName", width: 160 },
  { title: "金额（含税，元）", dataIndex: "totalAmount", width: 120 },
  { title: "日期", dataIndex: "returnDate", width: 120 },
];
const orderLineColumns = [
  { title: "物料", key: "part" },
  { title: "数量", key: "quantity", width: 110 },
  { title: "含税单价（元）", key: "unitPrice", width: 120 },
  { title: "金额（元）", key: "amount", width: 100 },
  { title: "", key: "op", width: 60 },
];
const shipLineColumns = [
  { title: "物料", key: "part" },
  { title: "可发", key: "remaining", width: 90 },
  { title: "本次发货", key: "quantity", width: 120 },
];
const returnLineColumns = [
  { title: "物料", key: "part" },
  { title: "可退", key: "remaining", width: 90 },
  { title: "本次退货", key: "quantity", width: 120 },
];

const orderTotal = computed(() =>
  orderForm.lines.reduce((sum, line) => sum + lineAmount(line), 0),
);

function lineAmount(line: { quantity: number; unitPrice: number }) {
  return Number(line.quantity || 0) * Number(line.unitPrice || 0);
}

function orderStatusLabel(s: string) {
  return (
    (
      {
        DRAFT: "草稿",
        APPROVED: "已审批",
        PARTIAL_SHIPPED: "部分发货",
        SHIPPED: "已发货",
        CANCELLED: "已取消",
      } as Record<string, string>
    )[s] || s
  );
}
function orderStatusColor(s: string) {
  return (
    (
      {
        DRAFT: "default",
        APPROVED: "blue",
        PARTIAL_SHIPPED: "cyan",
        SHIPPED: "green",
        CANCELLED: "red",
      } as Record<string, string>
    )[s] || "default"
  );
}

onMounted(async () => {
  await loadData();
  try {
    const [c, p] = await Promise.all([listCustomers(), listInventoryParts()]);
    customers.value = c;
    parts.value = p;
  } catch (e) {
    message.error(errorText(e, "基础数据加载失败"));
  }
});

async function loadData() {
  loading.value = true;
  try {
    const [o, s, r] = await Promise.all([
      listSalesOrders(),
      listSalesShipments(),
      listSalesReturns(),
    ]);
    orders.value = o;
    shipments.value = s;
    returns.value = r;
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

function openOrderModal() {
  orderForm.customerId = "";
  orderForm.orderDate = new Date().toISOString().slice(0, 10);
  orderForm.taxRate = 13;
  orderForm.remark = "";
  orderForm.lines = [{ partId: "", quantity: 1, unitPrice: 0 }];
  orderModalOpen.value = true;
}

function addOrderLine() {
  orderForm.lines.push({ partId: "", quantity: 1, unitPrice: 0 });
}

function removeOrderLine(line: { partId: string }) {
  orderForm.lines = orderForm.lines.filter((item) => item !== line);
}

async function submitOrder() {
  if (!orderForm.customerId) return message.warning("请选择客户");
  const lines = orderForm.lines.filter(
    (line) => line.partId && line.quantity > 0,
  );
  if (!lines.length) return message.warning("请至少添加一条明细");
  submitting.value = true;
  try {
    await createSalesOrder({
      customerId: orderForm.customerId,
      orderDate: orderForm.orderDate,
      taxRate: orderForm.taxRate,
      remark: orderForm.remark || undefined,
      lines: lines.map((line) => ({
        partId: line.partId,
        quantity: line.quantity,
        unitPrice: line.unitPrice,
      })),
    });
    message.success("订单已创建");
    orderModalOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "创建失败"));
  } finally {
    submitting.value = false;
  }
}

function openShipmentModal(order: SalesOrder) {
  shipmentOrder.value = order;
  shipmentForm.shipmentDate = new Date().toISOString().slice(0, 10);
  shipmentForm.lines = order.lines
    .map((line) => ({
      orderLineId: line.id,
      partId: line.partId,
      partName: line.partName,
      quantity: Math.max(0, Number(line.quantity) - Number(line.shippedQty)),
      remaining: Math.max(0, Number(line.quantity) - Number(line.shippedQty)),
    }))
    .filter((line) => line.remaining > 0);
  shipmentModalOpen.value = true;
}

async function submitShipment() {
  if (!shipmentOrder.value) return;
  const lines = shipmentForm.lines.filter(
    (line) => line.quantity > 0 && line.quantity <= line.remaining,
  );
  if (!lines.length) return message.warning("请填写发货数量");
  submitting.value = true;
  try {
    await createSalesShipment({
      orderId: shipmentOrder.value.id,
      shipmentDate: shipmentForm.shipmentDate,
      lines: lines.map((line) => ({
        orderLineId: line.orderLineId,
        quantity: line.quantity,
      })),
    });
    message.success("发货已过账");
    shipmentModalOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "发货失败"));
  } finally {
    submitting.value = false;
  }
}

function openReturnModal(shipment: SalesShipment) {
  returnShipment.value = shipment;
  returnForm.returnDate = new Date().toISOString().slice(0, 10);
  returnForm.reason = "";
  returnForm.lines = shipment.lines
    .map((line) => ({
      shipmentLineId: line.id,
      partId: line.partId,
      partName: line.partName,
      quantity: Math.max(
        0,
        Number(line.quantity) - Number(line.returnedQty || 0),
      ),
      remaining: Math.max(
        0,
        Number(line.quantity) - Number(line.returnedQty || 0),
      ),
    }))
    .filter((line) => line.remaining > 0);
  returnModalOpen.value = true;
}

async function submitReturn() {
  if (!returnShipment.value) return;
  const lines = returnForm.lines.filter(
    (line) => line.quantity > 0 && line.quantity <= line.remaining,
  );
  if (!lines.length) return message.warning("请填写退货数量");
  submitting.value = true;
  try {
    await createSalesReturn({
      shipmentId: returnShipment.value.id,
      returnDate: returnForm.returnDate,
      reason: returnForm.reason || undefined,
      lines: lines.map((line) => ({
        shipmentLineId: line.shipmentLineId,
        quantity: line.quantity,
      })),
    });
    message.success("退货已过账");
    returnModalOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "退货失败"));
  } finally {
    submitting.value = false;
  }
}

async function approveOrder(order: SalesOrder) {
  actingId.value = order.id;
  try {
    await approveSalesOrder(order.id);
    message.success("订单已审批");
    await loadData();
  } catch (e) {
    message.error(errorText(e, "审批失败"));
  } finally {
    actingId.value = "";
  }
}
async function cancelOrder(order: SalesOrder) {
  try {
    await cancelSalesOrder(order.id);
    message.success("订单已取消");
    await loadData();
  } catch (e) {
    message.error(errorText(e, "取消失败"));
  }
}
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
.total-line {
  text-align: right;
  margin-top: 8px;
  color: #555;
}
</style>
