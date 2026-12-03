<template>
  <div class="page-stack">
    <a-card>
      <template #title>统一待办</template>
      <template #extra>
        <a-button :loading="loading" @click="loadData">刷新</a-button>
      </template>

      <a-space wrap class="toolbar">
        <a-radio-group v-model:value="source" button-style="solid" size="small">
          <a-radio-button value="all">全部 ({{ items.length }})</a-radio-button>
          <a-radio-button value="OA"
            >办公室 ({{ countOf("OA") }})</a-radio-button
          >
          <a-radio-button value="PROJECT"
            >项目立项 ({{ countOf("PROJECT") }})</a-radio-button
          >
          <a-radio-button value="QUOTE"
            >报价 ({{ countOf("QUOTE") }})</a-radio-button
          >
          <a-radio-button value="CONTRACT_CHANGE"
            >合同变更 ({{ countOf("CONTRACT_CHANGE") }})</a-radio-button
          >
        </a-radio-group>
        <a-input
          v-model:value="keyword"
          allow-clear
          placeholder="搜索单号/标题/申请人"
          style="width: 240px"
        />
      </a-space>

      <a-table
        :columns="columns"
        :data-source="filtered"
        :loading="loading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: UnifiedApprovalItem) => `${r.sourceType}-${r.id}`"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'source'">
            <a-tag :color="sourceColor(record.sourceType)">{{
              sourceLabel(record.sourceType)
            }}</a-tag>
          </template>
          <template v-else-if="column.key === 'code'">
            <a-button type="link" size="small" @click="openDetail(record)">{{
              record.code
            }}</a-button>
          </template>
          <template v-else-if="column.key === 'amount'">{{
            money(record.amount)
          }}</template>
          <template v-else-if="column.key === 'submittedAt'">{{
            formatTime(record.submittedAt)
          }}</template>
          <template v-else-if="column.key === 'status'">
            <a-tag color="orange">{{ statusLabel(record.status) }}</a-tag>
          </template>
          <template v-else-if="column.key === 'actions'">
            <a-space>
              <a-button size="small" @click="openDetail(record)">查看</a-button>
              <a-button
                v-if="canDecide(record.sourceType)"
                size="small"
                type="primary"
                @click="openDecision(record, 'APPROVED')"
                >通过</a-button
              >
              <a-button
                v-if="canDecide(record.sourceType)"
                size="small"
                danger
                @click="openDecision(record, 'REJECTED')"
                >驳回</a-button
              >
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="decisionOpen"
      :title="decisionValue === 'APPROVED' ? '通过审批' : '驳回审批'"
      @ok="submitDecision"
    >
      <a-descriptions
        v-if="decisionRecord"
        bordered
        size="small"
        :column="1"
        style="margin-bottom: 12px"
      >
        <a-descriptions-item label="单号">{{
          decisionRecord.code
        }}</a-descriptions-item>
        <a-descriptions-item label="标题">{{
          decisionRecord.title
        }}</a-descriptions-item>
        <a-descriptions-item label="来源">{{
          sourceLabel(decisionRecord.sourceType)
        }}</a-descriptions-item>
      </a-descriptions>
      <a-form layout="vertical">
        <a-form-item label="审批意见">
          <a-textarea
            v-model:value="decisionComment"
            :rows="3"
            :maxlength="500"
            placeholder="可留空，默认填写同意/驳回"
          />
        </a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { useRouter } from "vue-router";
import { message } from "ant-design-vue";
import {
  decideUnifiedApproval,
  listUnifiedApprovals,
  type UnifiedApprovalItem,
} from "@/api/office";
import { useAuthStore } from "@/stores/auth";

const router = useRouter();
const auth = useAuthStore();
const loading = ref(false);
const items = ref<UnifiedApprovalItem[]>([]);
const source = ref("all");
const keyword = ref("");
const decisionOpen = ref(false);
const decisionRecord = ref<UnifiedApprovalItem | null>(null);
const decisionValue = ref<"APPROVED" | "REJECTED">("APPROVED");
const decisionComment = ref("");
const decisionPermission: Record<string, string> = {
  OA: "office:approval:process",
  PROJECT: "project:approve",
  QUOTE: "crm:quote:approve",
  CONTRACT_CHANGE: "crm:contract:update",
};

const columns = [
  { title: "来源", key: "source", width: 110 },
  { title: "单号", key: "code", width: 170 },
  { title: "标题", dataIndex: "title", ellipsis: true },
  { title: "类型", dataIndex: "approvalType", width: 130 },
  { title: "金额（元）", key: "amount", width: 120, align: "right" },
  { title: "申请人", dataIndex: "applicantName", width: 110 },
  { title: "提交时间", key: "submittedAt", width: 160 },
  { title: "状态", key: "status", width: 100 },
  { title: "操作", key: "actions", width: 210 },
];

const filtered = computed(() => {
  const query = keyword.value.trim().toLowerCase();
  return items.value.filter((item) => {
    if (source.value !== "all" && item.sourceType !== source.value)
      return false;
    if (!query) return true;
    return [item.code, item.title, item.applicantName]
      .filter(Boolean)
      .some((value) => String(value).toLowerCase().includes(query));
  });
});

function countOf(type: string) {
  return items.value.filter((item) => item.sourceType === type).length;
}
function sourceLabel(type: string) {
  return (
    {
      OA: "办公室",
      PROJECT: "项目立项",
      QUOTE: "报价审批",
      CONTRACT_CHANGE: "合同变更",
    }[type] ?? type
  );
}
function sourceColor(type: string) {
  return (
    {
      OA: "blue",
      PROJECT: "green",
      QUOTE: "purple",
      CONTRACT_CHANGE: "orange",
    }[type] ?? "default"
  );
}
function statusLabel(status: string) {
  return status === "PENDING" ? "待审批" : status;
}
function money(value?: number) {
  return value == null ? "-" : value.toFixed(2);
}
function formatTime(value?: string) {
  return value ? value.replace("T", " ").slice(0, 16) : "-";
}
function openDetail(record: UnifiedApprovalItem) {
  void router.push(record.detailPath);
}

function canDecide(sourceType: string) {
  const permission = decisionPermission[sourceType];
  return !!permission && auth.can(permission);
}

function openDecision(
  record: UnifiedApprovalItem,
  decision: "APPROVED" | "REJECTED",
) {
  decisionRecord.value = record;
  decisionValue.value = decision;
  decisionComment.value = "";
  decisionOpen.value = true;
}

async function submitDecision() {
  if (!decisionRecord.value) return;
  try {
    const result = await decideUnifiedApproval(
      decisionRecord.value.sourceType,
      decisionRecord.value.id,
      decisionValue.value,
      decisionComment.value.trim(),
    );
    message.success(result.message || "审批结论已提交");
    decisionOpen.value = false;
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "审批处理失败");
  }
}

async function loadData() {
  loading.value = true;
  try {
    items.value = await listUnifiedApprovals();
  } catch (error) {
    message.error(error instanceof Error ? error.message : "加载失败");
  } finally {
    loading.value = false;
  }
}

onMounted(loadData);
</script>

<style scoped>
.toolbar {
  margin-bottom: 12px;
}
</style>
