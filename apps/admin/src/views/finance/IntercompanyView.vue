<template>
  <div class="page-stack">
    <a-card>
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="entities" tab="法人 / 账套">
          <div class="toolbar">
            <a-button type="primary" @click="openEntity">新建法人</a-button>
            <a-button :loading="loading" @click="loadData">刷新</a-button>
          </div>
          <a-table
            :columns="entityColumns"
            :data-source="entities"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: LegalEntity) => r.id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'active'">
                <a-tag :color="record.active ? 'green' : 'red'">{{
                  record.active ? "启用" : "停用"
                }}</a-tag>
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="transactions" tab="内部交易">
          <div class="toolbar">
            <a-button
              type="primary"
              :disabled="entities.length < 2"
              @click="openTransaction"
              >新建内部交易</a-button
            >
            <a-button :loading="loading" @click="loadData">刷新</a-button>
          </div>
          <a-table
            :columns="txColumns"
            :data-source="transactions"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: IntercompanyTransaction) => r.id"
            size="small"
          />
        </a-tab-pane>
      </a-tabs>
    </a-card>

    <a-modal
      v-model:open="entityOpen"
      title="新建法人 / 账套"
      :confirm-loading="submitting"
      @ok="submitEntity"
    >
      <a-form layout="vertical">
        <a-form-item label="编码" required>
          <a-input
            v-model:value="entityForm.code"
            :maxlength="40"
            placeholder="如：CN01"
          />
        </a-form-item>
        <a-form-item label="名称" required>
          <a-input v-model:value="entityForm.name" :maxlength="120" />
        </a-form-item>
        <a-form-item label="类型">
          <a-input
            v-model:value="entityForm.entityType"
            :maxlength="40"
            placeholder="如：有限公司、分公司"
          />
        </a-form-item>
        <a-form-item label="本位币">
          <a-input
            v-model:value="entityForm.currency"
            :maxlength="10"
            placeholder="CNY"
          />
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model:value="entityForm.remark" :rows="2" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="transactionOpen"
      title="新建内部交易"
      :confirm-loading="submitting"
      @ok="submitTransaction"
    >
      <a-form layout="vertical">
        <a-form-item label="发起法人" required>
          <a-select
            v-model:value="txForm.fromEntityId"
            :options="entityOptions"
            placeholder="选择发起法人"
          />
        </a-form-item>
        <a-form-item label="接收法人" required>
          <a-select
            v-model:value="txForm.toEntityId"
            :options="entityOptions"
            placeholder="选择接收法人"
          />
        </a-form-item>
        <a-form-item label="金额（元）" required>
          <a-input-number
            v-model:value="txForm.amount"
            :min="0.01"
            :precision="2"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="交易类型" required>
          <a-select
            v-model:value="txForm.direction"
            :options="directionOptions"
            placeholder="选择类型"
          />
        </a-form-item>
        <a-form-item label="交易日期" required>
          <a-date-picker
            v-model:value="txForm.transactionDate"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="事由">
          <a-textarea
            v-model:value="txForm.reason"
            :rows="2"
            :maxlength="200"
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
import {
  createIntercompanyTransaction,
  createLegalEntity,
  listIntercompanyTransactions,
  listLegalEntities,
  type IntercompanyTransaction,
  type LegalEntity,
} from "@/api/extensions";

const activeTab = ref("entities");
const loading = ref(false);
const submitting = ref(false);
const entities = ref<LegalEntity[]>([]);
const transactions = ref<IntercompanyTransaction[]>([]);
const entityOpen = ref(false);
const transactionOpen = ref(false);

const entityForm = reactive({
  code: "",
  name: "",
  entityType: "",
  currency: "CNY",
  remark: "",
});
const txForm = reactive({
  fromEntityId: undefined as string | undefined,
  toEntityId: undefined as string | undefined,
  amount: 0,
  direction: "资金调拨",
  transactionDate: dayjs(),
  reason: "",
});

const entityOptions = computed(() =>
  entities.value
    .filter((entity) => entity.active)
    .map((entity) => ({
      label: `${entity.code} · ${entity.name}`,
      value: entity.id,
    })),
);
const directionOptions = [
  { label: "资金调拨", value: "资金调拨" },
  { label: "内部借款", value: "内部借款" },
  { label: "服务费", value: "服务费" },
  { label: "费用分摊", value: "费用分摊" },
];

const entityColumns = [
  { title: "编码", dataIndex: "code", width: 120 },
  { title: "名称", dataIndex: "name", width: 220 },
  { title: "类型", dataIndex: "entityType", width: 140 },
  { title: "本位币", dataIndex: "currency", width: 100 },
  { title: "状态", key: "active", width: 100 },
  { title: "备注", dataIndex: "remark" },
];
const txColumns = [
  { title: "单号", dataIndex: "code", width: 150 },
  { title: "发起法人", dataIndex: "fromEntityName", width: 180 },
  { title: "接收法人", dataIndex: "toEntityName", width: 180 },
  { title: "金额（元）", dataIndex: "amount", width: 120 },
  { title: "类型", dataIndex: "direction", width: 120 },
  { title: "日期", dataIndex: "transactionDate", width: 120 },
  { title: "事由", dataIndex: "reason" },
];

async function loadData() {
  loading.value = true;
  try {
    const [entityList, txList] = await Promise.all([
      listLegalEntities(),
      listIntercompanyTransactions(),
    ]);
    entities.value = entityList;
    transactions.value = txList;
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载失败");
  } finally {
    loading.value = false;
  }
}

function openEntity() {
  entityForm.code = "";
  entityForm.name = "";
  entityForm.entityType = "";
  entityForm.currency = "CNY";
  entityForm.remark = "";
  entityOpen.value = true;
}
function openTransaction() {
  txForm.fromEntityId = undefined;
  txForm.toEntityId = undefined;
  txForm.amount = 0;
  txForm.direction = "资金调拨";
  txForm.transactionDate = dayjs();
  txForm.reason = "";
  transactionOpen.value = true;
}

async function submitEntity() {
  if (!entityForm.code.trim() || !entityForm.name.trim()) {
    message.warning("请填写编码与名称");
    return;
  }
  submitting.value = true;
  try {
    await createLegalEntity({
      code: entityForm.code.trim(),
      name: entityForm.name.trim(),
      entityType: entityForm.entityType || undefined,
      currency: entityForm.currency || undefined,
      active: true,
      remark: entityForm.remark || undefined,
    });
    message.success("法人已创建");
    entityOpen.value = false;
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "创建失败");
  } finally {
    submitting.value = false;
  }
}

async function submitTransaction() {
  if (
    !txForm.fromEntityId ||
    !txForm.toEntityId ||
    txForm.fromEntityId === txForm.toEntityId ||
    txForm.amount <= 0 ||
    !txForm.direction
  ) {
    message.warning("请选择两个不同法人并填写金额与类型");
    return;
  }
  submitting.value = true;
  try {
    await createIntercompanyTransaction({
      fromEntityId: txForm.fromEntityId,
      toEntityId: txForm.toEntityId,
      amount: txForm.amount,
      direction: txForm.direction,
      transactionDate: (txForm.transactionDate as Dayjs).format("YYYY-MM-DD"),
      reason: txForm.reason || undefined,
    });
    message.success("内部交易已登记");
    transactionOpen.value = false;
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "保存失败");
  } finally {
    submitting.value = false;
  }
}

onMounted(loadData);
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
</style>
