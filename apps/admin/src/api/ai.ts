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
