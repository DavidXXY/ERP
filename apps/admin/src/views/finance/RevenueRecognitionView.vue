<template>
  <div class="page-stack">
    <a-card>
      <a-tabs v-model:activeKey="activeTab">
        <a-tab-pane key="milestones" tab="合同里程碑">
          <div class="toolbar">
            <a-select
              v-model:value="contractId"
              show-search
              :filter-option="filterOption"
              :options="contractOptions"
              placeholder="选择合同"
              style="width: 340px"
              @change="loadMilestones"
            />
            <a-button type="primary" :disabled="!contractId" @click="openCreate"
              >新建里程碑</a-button
            >
            <a-button :loading="loading" @click="reload">刷新</a-button>
          </div>
          <a-table
            :columns="milestoneColumns"
            :data-source="milestones"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: RevenueMilestone) => r.id"
            size="small"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'status'">
                <a-tag
                  :color="record.status === 'RECOGNIZED' ? 'green' : 'orange'"
                >
                  {{ record.status === "RECOGNIZED" ? "已确认" : "待确认" }}
                </a-tag>
              </template>
              <template v-else-if="column.key === 'actions'">
                <a-button
                  size="small"
                  :disabled="record.status === 'RECOGNIZED'"
                  @click="openRecognize(record)"
                  >确认收入</a-button
                >
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="records" tab="确认记录">
          <div class="toolbar">
            <a-button :loading="loading" @click="loadData">刷新</a-button>
          </div>
          <a-table
            :columns="recordColumns"
            :data-source="recognitions"
            :loading="loading"
            :pagination="{ pageSize: 10 }"
            :row-key="(r: RevenueRecognition) => r.id"
            size="small"
          />
        </a-tab-pane>
      </a-tabs>
    </a-card>

    <a-modal
      v-model:open="createOpen"
      title="新建收入里程碑"
      :confirm-loading="submitting"
      @ok="submitCreate"
    >
      <a-form layout="vertical">
        <a-form-item label="合同">
          <a-input :value="selectedContractLabel" disabled />
        </a-form-item>
        <a-form-item label="里程碑名称" required>
          <a-input
            v-model:value="form.name"
            :maxlength="120"
            placeholder="如：设备到货验收"
          />
        </a-form-item>
        <a-form-item label="金额（未税，元）" required>
          <a-input-number
            v-model:value="form.amount"
            :min="0.01"
            :precision="2"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="计划确认日">
          <a-date-picker v-model:value="form.plannedDate" style="width: 100%" />
        </a-form-item>
        <a-form-item label="备注">
          <a-textarea v-model:value="form.remark" :rows="2" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="recognizeOpen"
      title="确认收入"
      :confirm-loading="submitting"
      @ok="submitRecognize"
    >
      <a-form layout="vertical">
        <a-form-item label="里程碑">
          <a-input :value="recognizing?.name" disabled />
        </a-form-item>
        <a-form-item label="确认金额（未税，元）">
          <a-input :value="money(recognizing?.amount)" disabled />
        </a-form-item>
        <a-form-item label="确认日期" required>
          <a-date-picker v-model:value="recognizeDate" style="width: 100%" />
        </a-form-item>
        <a-alert
          type="info"
          show-icon
          message="确认后按里程碑金额过账：借 1122 应收账款 / 贷 6001 主营业务收入，不做价税拆分。"
        />
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import dayjs, { type Dayjs } from "dayjs";
import { listContracts } from "@/api/crm";
import {
  createRevenueMilestone,
  listRevenueMilestones,
  listRevenueRecognitions,
  recognizeRevenueMilestone,
  type RevenueMilestone,
  type RevenueRecognition,
} from "@/api/extensions";

const activeTab = ref("milestones");
const loading = ref(false);
const submitting = ref(false);
const contractId = ref<string>();
const contracts = ref<
  { id: string; code?: string; projectName: string; customerName: string }[]
>([]);
const milestones = ref<RevenueMilestone[]>([]);
const recognitions = ref<RevenueRecognition[]>([]);
const createOpen = ref(false);
const recognizeOpen = ref(false);
const recognizing = ref<RevenueMilestone>();
const recognizeDate = ref<Dayjs>(dayjs());

const form = reactive({
  name: "",
  amount: 0,
  plannedDate: undefined as Dayjs | undefined,
  remark: "",
});

const contractOptions = computed(() =>
  contracts.value.map((contract) => ({
    label: `${contract.code ?? ""} ${contract.projectName} · ${contract.customerName}`,
    value: contract.id,
  })),
);
const selectedContractLabel = computed(
  () =>
    contractOptions.value.find((option) => option.value === contractId.value)
      ?.label ?? "",
);

const milestoneColumns = [
  { title: "名称", dataIndex: "name", width: 220 },
  { title: "金额（未税，元）", dataIndex: "amount", width: 140 },
  { title: "计划日期", dataIndex: "plannedDate", width: 120 },
  { title: "状态", key: "status", width: 100 },
  { title: "确认日", dataIndex: "recognizedDate", width: 120 },
  { title: "确认人", dataIndex: "recognizedBy", width: 110 },
  { title: "备注", dataIndex: "remark" },
  { title: "操作", key: "actions", width: 110 },
];
const recordColumns = [
  { title: "单号", dataIndex: "code", width: 160 },
  { title: "合同", dataIndex: "contractName", width: 240 },
  { title: "金额（未税，元）", dataIndex: "amount", width: 130 },
  { title: "确认日", dataIndex: "recognizeDate", width: 120 },
  { title: "确认人", dataIndex: "recognizedBy", width: 110 },
  { title: "备注", dataIndex: "remark" },
];

function money(value?: number) {
  return value == null ? "-" : value.toFixed(2);
}
function filterOption(input: string, option?: { label?: string }) {
  return (option?.label ?? "").toLowerCase().includes(input.toLowerCase());
}

async function loadContracts() {
  try {
    contracts.value = await listContracts();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载合同失败");
  }
}
async function loadMilestones() {
  if (!contractId.value) {
    milestones.value = [];
    return;
  }
  loading.value = true;
  try {
    milestones.value = await listRevenueMilestones(contractId.value);
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载里程碑失败");
  } finally {
    loading.value = false;
  }
}
async function loadData() {
  loading.value = true;
  try {
    recognitions.value = await listRevenueRecognitions();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载确认记录失败");
  } finally {
    loading.value = false;
  }
}
function reload() {
  void Promise.all([loadMilestones(), loadData()]);
}

function openCreate() {
  form.name = "";
  form.amount = 0;
  form.plannedDate = undefined;
  form.remark = "";
  createOpen.value = true;
}
function openRecognize(record: RevenueMilestone) {
  recognizing.value = record;
  recognizeDate.value = dayjs();
  recognizeOpen.value = true;
}

async function submitCreate() {
  if (!contractId.value || !form.name.trim() || form.amount <= 0) {
    message.warning("请填写里程碑名称与金额");
    return;
  }
  submitting.value = true;
  try {
    await createRevenueMilestone({
      contractId: contractId.value,
      name: form.name.trim(),
      amount: form.amount,
      plannedDate: form.plannedDate?.format("YYYY-MM-DD"),
      remark: form.remark || undefined,
    });
    message.success("里程碑已创建");
    createOpen.value = false;
    await loadMilestones();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "创建失败");
  } finally {
    submitting.value = false;
  }
}

async function submitRecognize() {
  if (!recognizing.value) return;
  submitting.value = true;
  try {
    await recognizeRevenueMilestone(recognizing.value.id, {
      recognizeDate: recognizeDate.value.format("YYYY-MM-DD"),
    });
    message.success("收入已确认并过账");
    recognizeOpen.value = false;
    await Promise.all([loadMilestones(), loadData()]);
  } catch (error) {
    message.error(error instanceof Error ? error.message : "确认失败");
  } finally {
    submitting.value = false;
  }
}

onMounted(async () => {
  await Promise.all([loadContracts(), loadData()]);
});
</script>

<style scoped>
.toolbar {
  display: flex;
  gap: 8px;
  margin-bottom: 12px;
}
</style>
