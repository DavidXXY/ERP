<template>
  <div class="page-stack">
    <a-card>
      <template #title>仓库与库位</template>
      <template #extra>
        <a-space>
          <a-button v-if="auth.can('inventory:manage')" @click="openCreate"
            >新建仓库</a-button
          >
          <a-button
            v-if="auth.can('inventory:manage')"
            @click="transferOpen = true"
            >库存调拨</a-button
          >
          <a-button :loading="loading" @click="loadData">
            <template #icon><ReloadOutlined /></template>刷新</a-button
          >
        </a-space>
      </template>
      <a-table
        :columns="columns"
        :data-source="warehouses"
        :loading="loading"
        :pagination="false"
        :row-key="(r: Warehouse) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'active'">
            <a-tag :color="record.active ? 'green' : 'default'">{{
              record.active ? "启用" : "停用"
            }}</a-tag>
          </template>
          <template v-else-if="column.key === 'actions'">
            <a-space>
              <a-button size="small" @click="openStock(record)">库存</a-button>
              <a-button
                v-if="auth.can('inventory:manage')"
                size="small"
                @click="openEdit(record)"
                >编辑</a-button
              >
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="editOpen"
      :title="editing ? '编辑仓库' : '新建仓库'"
      :confirm-loading="submitting"
      @ok="submitWarehouse"
    >
      <a-form layout="vertical">
        <a-form-item label="仓库编码" required>
          <a-input v-model:value="form.code" :disabled="!!editing" />
        </a-form-item>
        <a-form-item label="仓库名称" required>
          <a-input v-model:value="form.name" />
        </a-form-item>
        <a-form-item label="地址">
          <a-input v-model:value="form.address" />
        </a-form-item>
        <a-form-item label="负责人">
          <a-input v-model:value="form.manager" />
        </a-form-item>
        <a-form-item label="状态">
          <a-switch
            v-model:checked="form.active"
            checked-children="启用"
            un-checked-children="停用"
          />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-drawer v-model:open="stockOpen" title="分仓库存" width="720">
      <a-table
        :columns="stockColumns"
        :data-source="stockRows"
        :loading="stockLoading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: WarehouseStockRow) => r.partId"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'amount'">
            {{
              (Number(record.qty || 0) * Number(record.unitCost || 0)).toFixed(
                2,
              )
            }}
          </template>
        </template>
      </a-table>
    </a-drawer>

    <a-modal
      v-model:open="transferOpen"
      title="库存调拨"
      :confirm-loading="submitting"
      @ok="submitTransfer"
    >
      <a-form layout="vertical">
        <a-form-item label="调出仓库" required>
          <a-select
            v-model:value="transferForm.fromWarehouseId"
            :options="warehouseOptions"
          />
        </a-form-item>
        <a-form-item label="调入仓库" required>
          <a-select
            v-model:value="transferForm.toWarehouseId"
            :options="warehouseOptions"
          />
        </a-form-item>
        <a-form-item label="物料" required>
          <a-select
            v-model:value="transferForm.partId"
            show-search
            option-filter-prop="label"
            :options="partOptions"
          />
        </a-form-item>
        <a-form-item label="数量" required>
          <a-input-number
            v-model:value="transferForm.quantity"
            :min="0.0001"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="transferForm.remark" />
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
  listInventoryParts,
  listWarehouses,
  listWarehouseStock,
  saveWarehouse,
  transferWarehouseStock,
  type InventoryPart,
  type Warehouse,
  type WarehouseStockRow,
} from "@/api/inventory";
import { useAuthStore } from "@/stores/auth";
import { errorText } from "@/utils/error";

const auth = useAuthStore();
const loading = ref(false);
const submitting = ref(false);
const stockLoading = ref(false);
const warehouses = ref<Warehouse[]>([]);
const parts = ref<InventoryPart[]>([]);
const stockRows = ref<WarehouseStockRow[]>([]);
const stockOpen = ref(false);
const editOpen = ref(false);
const transferOpen = ref(false);
const editing = ref<Warehouse | null>(null);

const form = reactive({
  code: "",
  name: "",
  address: "",
  manager: "",
  active: true,
});

const transferForm = reactive({
  fromWarehouseId: "",
  toWarehouseId: "",
  partId: "",
  quantity: 1,
  remark: "",
});

const columns = [
  { title: "编码", dataIndex: "code", width: 140 },
  { title: "名称", dataIndex: "name" },
  { title: "负责人", dataIndex: "manager", width: 120 },
  { title: "地址", dataIndex: "address" },
  { title: "状态", key: "active", width: 90 },
  { title: "操作", key: "actions", width: 140 },
];

const stockColumns = [
  { title: "物料编码", dataIndex: "partCode", width: 140 },
  { title: "物料名称", dataIndex: "partName" },
  { title: "数量", dataIndex: "qty", width: 110 },
  { title: "单位成本（元）", dataIndex: "unitCost", width: 110 },
  { title: "金额（元）", key: "amount", width: 120 },
];

const warehouseOptions = computed(() =>
  warehouses.value
    .filter((w) => w.active)
    .map((w) => ({ value: w.id, label: `${w.code} ${w.name}` })),
);

const partOptions = computed(() =>
  parts.value.map((p) => ({
    value: p.id,
    label: `${p.code || ""} ${p.name}`.trim(),
  })),
);

onMounted(async () => {
  await loadData();
  try {
    parts.value = await listInventoryParts();
  } catch (e) {
    message.error(errorText(e, "物料加载失败"));
  }
});

async function loadData() {
  loading.value = true;
  try {
    warehouses.value = await listWarehouses();
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  editing.value = null;
  Object.assign(form, {
    code: "",
    name: "",
    address: "",
    manager: "",
    active: true,
  });
  editOpen.value = true;
}

function openEdit(record: Warehouse) {
  editing.value = record;
  Object.assign(form, {
    code: record.code,
    name: record.name,
    address: record.address || "",
    manager: record.manager || "",
    active: record.active,
  });
  editOpen.value = true;
}

async function submitWarehouse() {
  if (!form.code.trim() || !form.name.trim())
    return message.warning("请填写编码和名称");
  submitting.value = true;
  try {
    await saveWarehouse(editing.value?.id || null, {
      code: form.code.trim(),
      name: form.name.trim(),
      address: form.address || undefined,
      manager: form.manager || undefined,
      active: form.active,
    });
    message.success("已保存");
    editOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "保存失败"));
  } finally {
    submitting.value = false;
  }
}

async function openStock(record: Warehouse) {
  stockOpen.value = true;
  stockLoading.value = true;
  try {
    stockRows.value = await listWarehouseStock(record.id);
  } catch (e) {
    message.error(errorText(e, "加载库存失败"));
  } finally {
    stockLoading.value = false;
  }
}

async function submitTransfer() {
  if (
    !transferForm.fromWarehouseId ||
    !transferForm.toWarehouseId ||
    !transferForm.partId
  ) {
    return message.warning("请选择调出/调入仓库与物料");
  }
  submitting.value = true;
  try {
    await transferWarehouseStock({
      fromWarehouseId: transferForm.fromWarehouseId,
      toWarehouseId: transferForm.toWarehouseId,
      partId: transferForm.partId,
      quantity: transferForm.quantity,
      remark: transferForm.remark || undefined,
    });
    message.success("调拨完成");
    transferOpen.value = false;
    transferForm.quantity = 1;
    transferForm.remark = "";
    await loadData();
  } catch (e) {
    message.error(errorText(e, "调拨失败"));
  } finally {
    submitting.value = false;
  }
}
</script>
