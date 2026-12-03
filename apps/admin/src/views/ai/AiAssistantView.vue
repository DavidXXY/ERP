<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import RobotOutlined from "@ant-design/icons-vue/RobotOutlined";
import { errorText } from "@/utils/error";
import {
  askAi,
  createAiKnowledge,
  getAiStatus,
  listAiKnowledge,
  type AiAskResult,
  type AiKnowledgeItem,
  type AiStatus,
} from "@/api/ai";

const activeTab = ref("ask");
const status = ref<AiStatus | null>(null);
const question = ref("");
const asking = ref(false);
const answer = ref<AiAskResult | null>(null);

const knowledge = ref<AiKnowledgeItem[]>([]);
const loadingKnowledge = ref(false);
const knowledgeOpen = ref(false);
const saving = ref(false);
const knowledgeForm = reactive({
  title: "",
  content: "",
  sourceType: "制度",
  sourceNo: "",
  tags: "",
});

async function loadStatus() {
  try {
    status.value = await getAiStatus();
  } catch (error) {
    message.error(errorText(error, "AI 状态加载失败"));
  }
}

async function loadKnowledge() {
  loadingKnowledge.value = true;
  try {
    knowledge.value = await listAiKnowledge();
  } catch (error) {
    message.error(errorText(error, "知识库加载失败"));
  } finally {
    loadingKnowledge.value = false;
  }
}

async function submitQuestion() {
  if (!question.value.trim()) {
    message.warning("请输入问题");
    return;
  }
  asking.value = true;
  answer.value = null;
  try {
    answer.value = await askAi(question.value.trim());
  } catch (error) {
    message.error(errorText(error, "AI 回答失败"));
  } finally {
    asking.value = false;
  }
}

function openKnowledge() {
  knowledgeForm.title = "";
  knowledgeForm.content = "";
  knowledgeForm.sourceType = "制度";
  knowledgeForm.sourceNo = "";
  knowledgeForm.tags = "";
  knowledgeOpen.value = true;
}

async function saveKnowledge() {
  if (!knowledgeForm.title.trim() || !knowledgeForm.content.trim()) {
    message.warning("标题和内容不能为空");
    return;
  }
  saving.value = true;
  try {
    await createAiKnowledge({
      title: knowledgeForm.title.trim(),
      content: knowledgeForm.content.trim(),
      sourceType: knowledgeForm.sourceType || undefined,
      sourceNo: knowledgeForm.sourceNo.trim() || undefined,
      tags: knowledgeForm.tags.trim() || undefined,
    });
    message.success("知识已保存");
    knowledgeOpen.value = false;
    await loadKnowledge();
  } catch (error) {
    message.error(errorText(error, "知识保存失败"));
  } finally {
    saving.value = false;
  }
}

onMounted(() => {
  loadStatus();
  loadKnowledge();
});
</script>

<template>
  <div class="page-stack">
    <a-card :bordered="false">
      <div class="ai-head">
        <div>
          <h2><RobotOutlined /> AI 知识助手</h2>
          <p>
            基于知识库检索回答，答案会标注引用来源；不用于自动记账或自动审批。
          </p>
        </div>
        <a-tag :color="status?.configured ? 'green' : 'orange'">
          {{ status?.configured ? `已配置 · ${status.model}` : "未配置" }}
        </a-tag>
      </div>
    </a-card>

    <a-tabs v-model:activeKey="activeTab">
      <a-tab-pane key="ask" tab="知识问答">
        <a-card :bordered="false">
          <a-textarea
            v-model:value="question"
            :rows="3"
            :maxlength="1000"
            show-count
            placeholder="例如：盘点差异应该在什么时候过账？"
            @press-enter.exact.prevent="submitQuestion"
          />
          <div class="ai-actions">
            <a-button
              type="primary"
              :loading="asking"
              :disabled="!status?.configured"
              @click="submitQuestion"
            >
              提问
            </a-button>
            <span v-if="!status?.configured" class="ai-hint">
              请先配置 AI_ENABLED、AI_BASE_URL、AI_API_KEY、AI_MODEL
            </span>
          </div>

          <a-spin :spinning="asking">
            <a-card v-if="answer" class="ai-answer" :bordered="false">
              <div class="ai-answer-text">{{ answer.answer }}</div>
              <div class="ai-meta">
                <a-tag
                  >置信度 {{ (answer.confidence * 100).toFixed(0) }}%</a-tag
                >
                <a-tag
                  v-for="source in answer.sources"
                  :key="source.id"
                  color="blue"
                >
                  引用：{{ source.title }}
                </a-tag>
              </div>
              <a-alert
                v-for="warning in answer.warnings"
                :key="warning"
                type="warning"
                :message="warning"
                show-icon
                class="ai-warning"
              />
            </a-card>
          </a-spin>
        </a-card>
      </a-tab-pane>

      <a-tab-pane key="knowledge" tab="知识库">
        <a-card :bordered="false">
          <div class="ai-actions">
            <a-button type="primary" @click="openKnowledge">新增知识</a-button>
            <a-button :loading="loadingKnowledge" @click="loadKnowledge"
              >刷新</a-button
            >
          </div>
          <a-table
            :data-source="knowledge"
            :loading="loadingKnowledge"
            :pagination="{ pageSize: 10 }"
            row-key="id"
            size="middle"
          >
            <a-table-column title="标题" data-index="title" />
            <a-table-column title="来源" data-index="sourceType" :width="120" />
            <a-table-column
              title="关联单号"
              data-index="sourceNo"
              :width="160"
            />
            <a-table-column title="标签" data-index="tags" :width="180" />
            <a-table-column
              title="创建时间"
              data-index="createdAt"
              :width="190"
            />
          </a-table>
        </a-card>
      </a-tab-pane>
    </a-tabs>

    <a-modal
      v-model:open="knowledgeOpen"
      title="新增知识"
      :confirm-loading="saving"
      width="720px"
      @ok="saveKnowledge"
    >
      <a-form layout="vertical">
        <a-form-item label="标题" required>
          <a-input v-model:value="knowledgeForm.title" :maxlength="200" />
        </a-form-item>
        <a-form-item label="内容" required>
          <a-textarea
            v-model:value="knowledgeForm.content"
            :rows="8"
            :maxlength="8000"
            show-count
            placeholder="写清制度、口径、操作步骤；一段只讲一件事，便于检索"
          />
        </a-form-item>
        <a-row :gutter="12">
          <a-col :span="8">
            <a-form-item label="来源类型">
              <a-input
                v-model:value="knowledgeForm.sourceType"
                :maxlength="40"
              />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="关联单号">
              <a-input
                v-model:value="knowledgeForm.sourceNo"
                :maxlength="120"
              />
            </a-form-item>
          </a-col>
          <a-col :span="8">
            <a-form-item label="标签">
              <a-input v-model:value="knowledgeForm.tags" :maxlength="200" />
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>
  </div>
</template>

<style scoped>
.ai-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
}
.ai-head h2 {
  margin: 0 0 4px;
}
.ai-head p {
  margin: 0;
  color: rgba(0, 0, 0, 0.45);
}
.ai-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin: 12px 0;
}
.ai-hint {
  color: #d46b08;
}
.ai-answer {
  margin-top: 16px;
  background: #fafafa;
}
.ai-answer-text {
  white-space: pre-wrap;
  line-height: 1.8;
}
.ai-meta {
  margin-top: 12px;
}
.ai-warning {
  margin-top: 8px;
}
</style>
