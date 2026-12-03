<template>
  <div class="page-stack">
    <a-card>
      <template #title>AI 资质抽取</template>
      <template #extra>
        <a-tag :color="status?.configured ? 'green' : 'default'">
          {{ status?.configured ? "已启用" : "未启用" }}
        </a-tag>
      </template>

      <a-alert
        v-if="status && !status.configured"
        type="info"
        show-icon
        message="AI 未启用"
        description="这是可选能力。配置 AI_ENABLED=true、AI_BASE_URL、AI_API_KEY、AI_MODEL 后重启后端即可使用；不配置不影响任何现有业务。"
        style="margin-bottom: 16px"
      />

      <a-textarea
        v-model:value="text"
        :rows="10"
        :maxlength="20000"
        show-count
        placeholder="把证书上的文字（或 OCR 结果）粘贴到这里，例如：质量管理体系认证证书、证书编号、发证机构、有效期、认证范围……"
      />
      <a-space style="margin-top: 16px">
        <a-button
          type="primary"
          :loading="loading"
          :disabled="!status?.configured || !text.trim()"
          @click="run"
          >抽取为结构化草稿</a-button
        >
        <span class="muted">结果只作录入草稿，保存前仍需人工复核。</span>
      </a-space>
    </a-card>

    <a-card v-if="result">
      <template #title>抽取结果</template>
      <template #extra>
        <span class="muted"
          >{{ result.model }} · {{ result.latencyMs }} ms</span
        >
      </template>
      <a-descriptions bordered :column="2" size="small">
        <a-descriptions-item
          v-for="(value, key) in displayFields"
          :key="key"
          :label="labels[key] || key"
        >
          {{ value ?? "—" }}
        </a-descriptions-item>
      </a-descriptions>
      <a-alert
        v-if="result.warnings.length"
        type="warning"
        show-icon
        style="margin-top: 16px"
        message="需要人工复核"
      >
        <ul style="margin: 0; padding-left: 18px">
          <li v-for="warning in result.warnings" :key="warning">
            {{ warning }}
          </li>
        </ul>
      </a-alert>
      <a-collapse ghost style="margin-top: 12px">
        <a-collapse-panel key="raw" header="查看原始 JSON">
          <pre class="raw-json">{{ pretty }}</pre>
        </a-collapse-panel>
      </a-collapse>
    </a-card>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, ref } from "vue";
import { message } from "ant-design-vue";
import {
  extractQualification,
  getAiStatus,
  type AiStatus,
  type QualificationExtraction,
} from "@/api/extensions";

const status = ref<AiStatus>();
const text = ref("");
const loading = ref(false);
const result = ref<QualificationExtraction>();

const labels: Record<string, string> = {
  companyName: "企业名称",
  certificateName: "证书名称",
  certificateNo: "证书编号",
  issuer: "发证机构",
  level: "等级",
  validFrom: "生效日期",
  validTo: "到期日期",
  scope: "认证范围",
  category: "证书类别",
  confidence: "置信度",
};

const displayFields = computed(() => {
  const data = result.value?.data ?? {};
  return Object.fromEntries(
    Object.keys(labels)
      .filter((key) => key in data)
      .map((key) => [key, data[key] as string | number | null]),
  );
});

const pretty = computed(() =>
  JSON.stringify(result.value?.data ?? {}, null, 2),
);

async function run() {
  loading.value = true;
  try {
    result.value = await extractQualification(text.value);
  } catch (error) {
    message.error(error instanceof Error ? error.message : "AI 抽取失败");
  } finally {
    loading.value = false;
  }
}

onMounted(async () => {
  try {
    status.value = await getAiStatus();
  } catch {
    status.value = undefined;
  }
});
</script>

<style scoped>
.muted {
  color: rgba(0, 0, 0, 0.45);
  font-size: 12px;
}
.raw-json {
  max-height: 320px;
  overflow: auto;
  margin: 0;
  padding: 12px;
  background: #fafafa;
  border-radius: 6px;
  font-size: 12px;
}
</style>
