import { request } from "./http";

export type AiStatus = {
  enabled: boolean;
  configured: boolean;
  model: string;
};

export type AiKnowledgeItem = {
  id: string;
  title: string;
  sourceType?: string | null;
  sourceNo?: string | null;
  tags?: string | null;
  createdAt: string;
};

export type AiKnowledgeSource = {
  id: string;
  title: string;
  sourceType?: string | null;
};

export type AiAskResult = {
  answer: string;
  sources: AiKnowledgeSource[];
  confidence: number;
  warnings: string[];
  model: string;
};

export const getAiStatus = () => request<AiStatus>({ url: "/ai/status" });

export const listAiKnowledge = () =>
  request<AiKnowledgeItem[]>({ url: "/ai/knowledge" });

export const createAiKnowledge = (payload: {
  title: string;
  content: string;
  sourceType?: string;
  sourceNo?: string;
  tags?: string;
}) =>
  request<AiKnowledgeItem>({
    method: "POST",
    url: "/ai/knowledge",
    data: payload,
  });

export const askAi = (question: string) =>
  request<AiAskResult>({ method: "POST", url: "/ai/ask", data: { question } });

export type PurchaseDraftResult = {
  scene: string;
  model: string;
  data: Record<string, unknown>;
  warnings: string[];
  latencyMs: number;
  invokedAt: string;
};

export const draftPurchaseRequest = (text: string) =>
  request<PurchaseDraftResult>({
    method: "POST",
    url: "/ai/purchase-requests/draft",
    data: { text },
  });

export type AiSettings = {
  enabled: boolean;
  configured: boolean;
  source: "DATABASE" | "ENV" | "NONE";
  baseUrl: string | null;
  model: string | null;
  apiKeyConfigured: boolean;
  apiKeyMasked: string | null;
  timeoutSeconds: number;
  envConfigured: boolean;
  lastTestAt: string | null;
  lastTestOk: boolean | null;
  lastTestMessage: string | null;
  updatedAt: string | null;
  updatedBy: string | null;
};

export type UpdateAiSettingsPayload = {
  enabled: boolean;
  baseUrl: string;
  model: string;
  apiKey?: string;
  timeoutSeconds: number;
  clearApiKey?: boolean;
};

export type AiSettingsTestPayload = {
  enabled: boolean;
  baseUrl: string;
  model: string;
  apiKey?: string;
  timeoutSeconds: number;
};

export type AiSettingsTestResult = {
  ok: boolean;
  latencyMs: number;
  model: string;
  message: string;
};

export const getAiSettings = () => request<AiSettings>({ url: "/ai/settings" });

export const updateAiSettings = (payload: UpdateAiSettingsPayload) =>
  request<AiSettings>({
    method: "PUT",
    url: "/ai/settings",
    data: payload,
  });

export type AiModelList = {
  models: string[];
  total: number;
};

export const listAiModels = (payload: { baseUrl: string; apiKey?: string }) =>
  request<AiModelList>({
    method: "POST",
    url: "/ai/settings/models",
    data: payload,
  });

export const testAiSettings = (payload: AiSettingsTestPayload) =>
  request<AiSettingsTestResult>({
    method: "POST",
    url: "/ai/settings/test",
    data: payload,
  });
