<template>
  <div class="page-stack ai-settings-page">
    <a-card :bordered="false">
      <template #title>AI 模型配置</template>
      <template #extra>
        <a-space>
          <a-button :loading="loading" @click="load">刷新</a-button>
          <a-button
            type="primary"
            :loading="saving"
            :disabled="loading"
            @click="save"
            >保存配置</a-button
          >
        </a-space>
      </template>

      <a-alert
        v-if="settings && !settings.configured"
        type="warning"
        show-icon
        message="AI 当前未启用"
        description="配置并保存后，资质抽取、报价解析、AI 助手和采购草稿才可调用模型。未配置不影响其他业务。"
      />
      <a-alert
        v-else-if="settings"
        type="success"
        show-icon
        message="AI 已启用"
        :description="`当前模型 ${settings.model || '-'}，配置来源：${sourceLabel}。`"
      />
      <a-alert
        v-if="settings?.envConfigured && settings?.source === 'ENV'"
        class="env-hint"
        type="info"
        show-icon
        message="检测到环境变量中的 AI 配置"
        description="保存本页后，后台配置将覆盖环境变量；以后台设置为准。"
      />
    </a-card>

    <a-row :gutter="[16, 16]">
      <a-col :xs="24" :xl="15">
        <a-card :bordered="false">
          <template #title>连接参数</template>
          <a-form layout="vertical" :model="form">
            <a-row :gutter="16">
              <a-col :xs="24" :md="8">
                <a-form-item label="启用 AI">
                  <a-switch
                    v-model:checked="form.enabled"
                    checked-children="启用"
                    un-checked-children="停用"
                  />
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="16">
                <a-form-item label="服务商模板">
                  <a-select
                    v-model:value="presetKey"
                    allow-clear
                    placeholder="选择后自动填充地址和模型，可再修改"
                    :options="presetOptions"
                    @change="applyPreset"
                  />
                </a-form-item>
              </a-col>
              <a-col :span="24">
                <a-form-item label="接口地址 Base URL" required>
                  <a-input
                    v-model:value="form.baseUrl"
                    placeholder="https://api.deepseek.com/v1"
                    autocomplete="off"
                  />
                  <div class="field-hint">
                    必须包含 /v1；程序会在后面拼接
                    <code>/chat/completions</code>。
                  </div>
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="14">
                <a-form-item label="模型名称" required>
                  <a-space-compact class="model-picker">
                    <a-auto-complete
                      v-model:value="form.model"
                      :options="modelOptions"
                      placeholder="输入或拉取后选择，如 deepseek-chat"
                      :filter-option="filterModel"
                      allow-clear
                      class="model-input"
                    />
                    <a-button
                      :loading="modelsLoading"
                      :disabled="saving"
                      @click="fetchModels()"
                      >拉取模型</a-button
                    >
                  </a-space-compact>
                  <div class="field-hint">
                    填写 Base URL 和 API Key 后点「拉取模型」，会调用
                    <code>/models</code>
                    读取可用模型；测试连接成功后也会自动拉取。
                  </div>
                </a-form-item>
              </a-col>
              <a-col :xs="24" :md="10">
                <a-form-item label="超时（秒）">
                  <a-input-number
                    v-model:value="form.timeoutSeconds"
                    :min="5"
                    :max="120"
                    :precision="0"
                    class="full-input"
                  />
                </a-form-item>
              </a-col>
              <a-col :span="24">
                <a-form-item label="API Key">
                  <a-input-password
                    v-model:value="form.apiKey"
                    :placeholder="apiKeyPlaceholder"
                    autocomplete="new-password"
                  />
                  <div class="field-hint">
                    已保存的 Key 不会回显；留空表示保持不变。Key
                    使用数据加密密钥加密后存储，接口只返回掩码。
                  </div>
                </a-form-item>
              </a-col>
              <a-col :span="24">
                <a-checkbox v-model:checked="form.clearApiKey">
                  清除已保存的 API Key（停用 AI 时可勾选）
                </a-checkbox>
              </a-col>
            </a-row>

            <div class="form-actions">
              <a-space>
                <a-button
                  :loading="testing"
                  :disabled="saving"
                  @click="testConnection"
                  >测试连接</a-button
                >
                <a-button type="primary" :loading="saving" @click="save"
                  >保存配置</a-button
                >
              </a-space>
              <span class="actions-hint"
                >测试连接使用当前表单值，不会自动保存。</span
              >
            </div>

            <a-alert
              v-if="testResult"
              class="test-result"
              :type="testResult.ok ? 'success' : 'error'"
              show-icon
              :message="testResult.ok ? '连接成功' : '连接失败'"
              :description="`${testResult.message}（${testResult.latencyMs} ms）`"
            />
          </a-form>
        </a-card>
      </a-col>

      <a-col :xs="24" :xl="9">
        <a-card :bordered="false">
          <template #title>当前状态</template>
          <a-descriptions :column="1" size="small" bordered>
            <a-descriptions-item label="配置来源">
              {{ sourceLabel }}
            </a-descriptions-item>
            <a-descriptions-item label="启用状态">
              <a-tag :color="settings?.enabled ? 'green' : 'default'">
                {{ settings?.enabled ? "已启用" : "未启用" }}
              </a-tag>
            </a-descriptions-item>
            <a-descriptions-item label="可用状态">
              <a-tag :color="settings?.configured ? 'green' : 'orange'">
                {{ settings?.configured ? "已就绪" : "缺少配置" }}
              </a-tag>
            </a-descriptions-item>
            <a-descriptions-item label="模型">
              {{ settings?.model || "-" }}
            </a-descriptions-item>
            <a-descriptions-item label="API Key">
              {{ settings?.apiKeyMasked || "未配置" }}
            </a-descriptions-item>
            <a-descriptions-item label="最近测试">
              <template v-if="settings?.lastTestAt">
                <a-tag :color="settings.lastTestOk ? 'green' : 'red'">
                  {{ settings.lastTestOk ? "通过" : "失败" }}
                </a-tag>
                {{ formatTime(settings.lastTestAt) }}
              </template>
              <span v-else class="muted">尚未测试</span>
            </a-descriptions-item>
            <a-descriptions-item label="最近保存">
              <template v-if="settings?.updatedAt">
                {{ formatTime(settings.updatedAt) }}
                <span v-if="settings.updatedBy" class="muted"
                  >· {{ settings.updatedBy }}</span
                >
              </template>
              <span v-else class="muted">-</span>
            </a-descriptions-item>
          </a-descriptions>

          <a-alert
            v-if="settings?.lastTestMessage"
            class="last-test-message"
            :type="settings.lastTestOk ? 'success' : 'error'"
            :message="settings.lastTestMessage"
          />
        </a-card>

        <a-card :bordered="false" class="guide-card">
          <template #title>使用范围</template>
          <ul class="guide-list">
            <li>资质证书抽取：资质管理 → AI 资质抽取</li>
            <li>供应商报价解析：询价 → 报价附件 → AI 解析</li>
            <li>AI 助手：知识库问答与引用</li>
            <li>采购申请草稿：采购申请 → AI 生成草稿</li>
          </ul>
          <p class="guide-note">
            模型需支持 OpenAI 兼容的
            <code>response_format: json_object</code
            >；不支持时抽取类功能会返回格式错误。
          </p>
        </a-card>
      </a-col>
    </a-row>
  </div>
</template>

<script setup lang="ts">
import { computed, onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import {
  getAiSettings,
  listAiModels,
  testAiSettings,
  updateAiSettings,
  type AiSettings,
  type AiSettingsTestResult,
} from "@/api/ai";
import { errorText } from "@/utils/error";

const loading = ref(false);
const saving = ref(false);
const testing = ref(false);
const settings = ref<AiSettings | null>(null);
const testResult = ref<AiSettingsTestResult | null>(null);
const presetKey = ref<string | undefined>(undefined);
const modelsLoading = ref(false);
const modelNames = ref<string[]>([]);
const modelOptions = computed(() =>
  modelNames.value.map((value) => ({ value })),
);

const form = reactive({
  enabled: false,
  baseUrl: "",
  model: "",
  apiKey: "",
  timeoutSeconds: 30,
  clearApiKey: false,
});

const presets = [
  {
    value: "deepseek",
    label: "DeepSeek",
    baseUrl: "https://api.deepseek.com/v1",
    model: "deepseek-chat",
  },
  {
    value: "qwen",
    label: "阿里百炼 / 通义",
    baseUrl: "https://dashscope.aliyuncs.com/compatible-mode/v1",
    model: "qwen-plus",
  },
  {
    value: "zhipu",
    label: "智谱 GLM",
    baseUrl: "https://open.bigmodel.cn/api/paas/v4",
    model: "glm-4-flash",
  },
  {
    value: "openai",
    label: "OpenAI",
    baseUrl: "https://api.openai.com/v1",
    model: "gpt-4o-mini",
  },
];

const presetOptions = presets.map(({ value, label }) => ({ value, label }));

const sourceLabel = computed(() => {
  if (!settings.value) return "-";
  if (settings.value.source === "DATABASE") return "后台设置";
  if (settings.value.source === "ENV") return "环境变量";
  return "未配置";
});

const apiKeyPlaceholder = computed(() =>
  settings.value?.apiKeyConfigured
    ? `已配置 ${settings.value.apiKeyMasked || ""}，留空保持不变`
    : "sk-...",
);

function formatTime(value: string | null) {
  if (!value) return "-";
  const date = new Date(value);
  return Number.isNaN(date.getTime()) ? value : date.toLocaleString("zh-CN");
}

function applyPreset(value?: string) {
  const preset = presets.find((item) => item.value === value);
  if (!preset) return;
  form.baseUrl = preset.baseUrl;
  form.model = preset.model;
  modelNames.value = [];
}

function filterModel(input: string, option?: { value?: string }) {
  const value = option?.value ?? "";
  return value.toLowerCase().includes(input.toLowerCase());
}

async function fetchModels(silent = false) {
  if (!form.baseUrl.trim()) {
    if (!silent) message.warning("请先填写接口地址");
    return;
  }
  modelsLoading.value = true;
  try {
    const data = await listAiModels({
      baseUrl: form.baseUrl.trim(),
      ...(form.apiKey.trim() ? { apiKey: form.apiKey.trim() } : {}),
    });
    modelNames.value = data.models;
    if (!silent) {
      message.success(`已获取 ${data.total} 个模型，可从下拉中选择`);
    }
    if (!form.model.trim() && data.models.length > 0) {
      form.model = data.models[0];
    }
  } catch (error) {
    if (!silent) message.error(errorText(error, "拉取模型失败"));
  } finally {
    modelsLoading.value = false;
  }
}

function payload() {
  return {
    enabled: form.enabled,
    baseUrl: form.baseUrl.trim(),
    model: form.model.trim(),
    timeoutSeconds: form.timeoutSeconds,
    ...(form.clearApiKey
      ? { clearApiKey: true }
      : form.apiKey.trim()
        ? { apiKey: form.apiKey.trim() }
        : {}),
  };
}

async function load() {
  loading.value = true;
  try {
    const data = await getAiSettings();
    settings.value = data;
    form.enabled = data.enabled;
    form.baseUrl = data.baseUrl || "";
    form.model = data.model || "";
    form.timeoutSeconds = data.timeoutSeconds || 30;
    form.apiKey = "";
    form.clearApiKey = false;
    presetKey.value = undefined;
    modelNames.value = [];
  } catch (error) {
    message.error(errorText(error, "加载 AI 配置失败"));
  } finally {
    loading.value = false;
  }
}

async function save() {
  if (form.enabled && !form.baseUrl.trim()) {
    message.warning("启用 AI 时必须填写接口地址");
    return;
  }
  if (form.enabled && !form.model.trim()) {
    message.warning("启用 AI 时必须填写模型名称");
    return;
  }
  if (
    form.enabled &&
    !form.apiKey.trim() &&
    !settings.value?.apiKeyConfigured
  ) {
    message.warning("启用 AI 时必须填写 API Key");
    return;
  }
  saving.value = true;
  try {
    const data = await updateAiSettings(payload());
    settings.value = data;
    form.apiKey = "";
    form.clearApiKey = false;
    testResult.value = null;
    message.success("AI 配置已保存");
  } catch (error) {
    message.error(errorText(error, "保存 AI 配置失败"));
  } finally {
    saving.value = false;
  }
}

async function testConnection() {
  if (!form.baseUrl.trim() || !form.model.trim()) {
    message.warning("请先填写接口地址和模型名称");
    return;
  }
  testing.value = true;
  testResult.value = null;
  try {
    const data = await testAiSettings(payload());
    testResult.value = data;
    if (data.ok) {
      message.success("连接成功");
      await fetchModels(true);
    } else {
      message.error("连接失败，请查看下方详情");
    }
  } catch (error) {
    message.error(errorText(error, "测试连接失败"));
  } finally {
    testing.value = false;
  }
}

onMounted(load);
</script>

<style scoped>
.full-input {
  width: 100%;
}

.model-picker {
  display: flex;
  width: 100%;
}

.model-input {
  flex: 1;
  min-width: 0;
}

.env-hint {
  margin-top: 12px;
}

.field-hint {
  margin-top: 6px;
  color: #5f706c;
  font-size: 12px;
  line-height: 1.6;
}

.field-hint code,
.guide-note code {
  padding: 1px 4px;
  border: 1px solid #d6ddda;
  border-radius: 3px;
  background: #f3f5f3;
  font-size: 11px;
}

.form-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
  align-items: center;
  justify-content: space-between;
  margin-top: 4px;
  padding-top: 16px;
  border-top: 1px solid #e5eae7;
}

.actions-hint {
  color: #5f706c;
  font-size: 12px;
}

.test-result {
  margin-top: 16px;
}

.last-test-message {
  margin-top: 16px;
}

.guide-card {
  margin-top: 16px;
}

.guide-list {
  margin: 0;
  padding-left: 18px;
  color: #33413e;
  line-height: 2;
}

.guide-note {
  margin: 12px 0 0;
  color: #5f706c;
  font-size: 12px;
  line-height: 1.7;
}

.muted {
  color: #8a9692;
}

@media (max-width: 768px) {
  .form-actions {
    align-items: flex-start;
    flex-direction: column;
  }
}
</style>
