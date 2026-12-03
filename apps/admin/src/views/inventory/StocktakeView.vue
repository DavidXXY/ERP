<template>
  <div class="page-stack">
    <a-card>
      <template #title>库存盘点</template>
      <template #extra>
        <a-space>
          <a-button type="primary" @click="openCreate">新建盘点</a-button>
          <a-button :loading="loading" @click="loadData">
            <template #icon><ReloadOutlined /></template>刷新</a-button
          >
        </a-space>
      </template>
      <a-table
        :columns="columns"
        :data-source="stocktakes"
        :loading="loading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: Stocktake) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'status'">
            <a-tag :color="record.status === 'POSTED' ? 'green' : 'orange'">
              {{ record.status === "POSTED" ? "已过账" : "草稿" }}
            </a-tag>
          </template>
          <template v-else-if="column.key === 'difference'">
            {{ totalDifference(record).toFixed(2) }}
          </template>
          <template v-else-if="column.key === 'actions'">
            <a-space>
              <a-button size="small" @click="openDetail(record)">明细</a-button>
              <a-button
                v-if="record.status !== 'POSTED'"
                size="small"
                type="primary"
                :loading="actingId === record.id"
                @click="post(record)"
                >过账</a-button
              >
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="createOpen"
      title="新建盘点"
      :confirm-loading="submitting"
      @ok="submitCreate"
    >
      <a-form layout="vertical">
        <a-form-item label="盘点日期" required>
          <a-date-picker
            v-model:value="createForm.countDate"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="盘点范围">
          <a-select
            v-model:value="createForm.partIds"
            mode="multiple"
            show-search
            option-filter-prop="label"
            :options="partOptions"
            placeholder="不选则盘点全部物料"
          />
        </a-form-item>
        <a-form-item label="备注">
          <a-input v-model:value="createForm.remark" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-drawer v-model:open="detailOpen" title="盘点明细" width="760">
      <template #extra>
        <a-button
          v-if="detail && detail.status !== 'POSTED'"
          type="primary"
          :loading="actingId === detail?.id"
          @click="post(detail)"
          >过账</a-button
        >
      </template>
      <a-descriptions :column="3" size="small" bordered>
        <a-descriptions-item label="单号">{{
          detail?.code
        }}</a-descriptions-item>
        <a-descriptions-item label="日期">{{
          detail?.countDate
        }}</a-descriptions-item>
        <a-descriptions-item label="状态">
          <a-tag :color="detail?.status === 'POSTED' ? 'green' : 'orange'">
            {{ detail?.status === "POSTED" ? "已过账" : "草稿" }}
          </a-tag>
        </a-descriptions-item>
      </a-descriptions>
      <a-table
        style="margin-top: 12px"
        :columns="lineColumns"
        :data-source="detail?.lines || []"
        :pagination="false"
        :row-key="(r: StocktakeLine) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'actualQty'">
            <a-input-number
              v-model:value="record.actualQty"
              :min="0"
              size="small"
              :disabled="detail?.status === 'POSTED'"
              @change="onActualChange(record)"
            />
          </template>
          <template v-else-if="column.key === 'difference'">
            {{
              (
                Number(record.actualQty || 0) - Number(record.bookQty || 0)
              ).toFixed(2)
            }}
          </template>
        </template>
      </a-table>
    </a-drawer>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import ReloadOutlined from "@ant-design/icons-vue/ReloadOutlined";
import { listInventoryParts, type InventoryPart } from "@/api/inventory";
import {
  listStocktakes,
  createStocktake,
  updateStocktakeLine,
  postStocktake,
  type Stocktake,
  type StocktakeLine,
} from "@/api/extensions";
import { errorText } from "@/utils/error";

const loading = ref(false);
const submitting = ref(false);
const actingId = ref("");
const stocktakes = ref<Stocktake[]>([]);
const parts = ref<InventoryPart[]>([]);
const createOpen = ref(false);
const detailOpen = ref(false);
const detail = ref<Stocktake | null>(null);

const createForm = reactive({
  countDate: new Date().toISOString().slice(0, 10),
  partIds: [] as string[],
  remark: "",
});

const partOptions = computed(() =>
  parts.value.map((p) => ({
    value: p.id,
    label: `${p.code || ""} ${p.name}`.trim(),
  })),
);

const columns = [
  { title: "单号", dataIndex: "code", width: 160 },
  { title: "盘点日期", dataIndex: "countDate", width: 120 },
  { title: "状态", key: "status", width: 100 },
  { title: "差异合计", key: "difference", width: 120 },
  { title: "备注", dataIndex: "remark" },
  { title: "操作", key: "actions", width: 150 },
];
const lineColumns = [
  { title: "物料", dataIndex: "partName" },
  { title: "账面数", dataIndex: "bookQty", width: 100 },
  { title: "实盘数", key: "actualQty", width: 130 },
  { title: "差异", key: "difference", width: 100 },
];

function totalDifference(stocktake: Stocktake) {
  return (stocktake.lines || []).reduce(
    (sum, line) =>
      sum +
      (Number(line.actualQty || 0) - Number(line.bookQty || 0)) *
        Number(line.unitCost || 0),
    0,
  );
}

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
    stocktakes.value = await listStocktakes();
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  createForm.countDate = new Date().toISOString().slice(0, 10);
  createForm.partIds = [];
  createForm.remark = "";
  createOpen.value = true;
}

async function submitCreate() {
  if (!createForm.countDate) return message.warning("请选择盘点日期");
  submitting.value = true;
  try {
    const created = await createStocktake({
      countDate: createForm.countDate,
      partIds: createForm.partIds.length ? createForm.partIds : undefined,
      remark: createForm.remark || undefined,
    });
    message.success("盘点单已创建");
    createOpen.value = false;
    await loadData();
    openDetail(created);
  } catch (e) {
    message.error(errorText(e, "创建失败"));
  } finally {
    submitting.value = false;
  }
}

function openDetail(record: Stocktake) {
  detail.value = record;
  detailOpen.value = true;
}

async function onActualChange(line: StocktakeLine) {
  if (!detail.value) return;
  try {
    const updated = await updateStocktakeLine(
      detail.value.id,
      line.id,
      Number(line.actualQty || 0),
    );
    detail.value = updated;
    const idx = stocktakes.value.findIndex((s) => s.id === updated.id);
    if (idx >= 0) stocktakes.value[idx] = updated;
  } catch (e) {
    message.error(errorText(e, "保存失败"));
  }
}

async function post(record: Stocktake) {
  actingId.value = record.id;
  try {
    const updated = await postStocktake(record.id);
    message.success("盘点已过账并生成凭证");
    if (detail.value?.id === updated.id) detail.value = updated;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "过账失败"));
  } finally {
    actingId.value = "";
  }
}
</script>
