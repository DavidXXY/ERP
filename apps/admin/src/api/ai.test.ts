import { beforeEach, describe, expect, it, vi } from "vitest";
import { http } from "./http";
import {
  askAi,
  createAiKnowledge,
  draftPurchaseRequest,
  getAiSettings,
  getAiStatus,
  listAiKnowledge,
  listAiModels,
  testAiSettings,
  updateAiSettings,
} from "./ai";

const ok = (data: unknown) =>
  ({ data: { success: true, message: "", data } }) as never;

describe("ai api", () => {
  beforeEach(() => vi.restoreAllMocks());

  it("reads status and knowledge list", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(
        ok({ enabled: true, configured: true, model: "test" }),
      );
    await expect(getAiStatus()).resolves.toMatchObject({ model: "test" });
    expect(spy).toHaveBeenCalledWith({ url: "/ai/status" });

    spy.mockResolvedValueOnce(ok([]));
    await expect(listAiKnowledge()).resolves.toEqual([]);
    expect(spy).toHaveBeenLastCalledWith({ url: "/ai/knowledge" });
  });

  it("creates knowledge entries", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(
        ok({ id: "k1", title: "制度", createdAt: "2026-12-03" }),
      );
    await createAiKnowledge({
      title: "制度",
      content: "内容",
      sourceType: "MANUAL",
      tags: "制度",
    });
    expect(spy).toHaveBeenCalledWith({
      method: "POST",
      url: "/ai/knowledge",
      data: {
        title: "制度",
        content: "内容",
        sourceType: "MANUAL",
        tags: "制度",
      },
    });
  });

  it("reads and updates administrator AI settings", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(ok({ source: "DATABASE", configured: false }));
    await getAiSettings();
    expect(spy).toHaveBeenCalledWith({ url: "/ai/settings" });

    const payload = {
      enabled: true,
      baseUrl: "https://api.deepseek.com/v1",
      model: "deepseek-chat",
      apiKey: "sk-test",
      timeoutSeconds: 30,
    };
    spy.mockResolvedValueOnce(ok({ configured: true }));
    await updateAiSettings(payload);
    expect(spy).toHaveBeenLastCalledWith({
      method: "PUT",
      url: "/ai/settings",
      data: payload,
    });

    spy.mockResolvedValueOnce(ok({ models: ["deepseek-chat"], total: 1 }));
    await listAiModels({
      baseUrl: "https://api.deepseek.com/v1",
      apiKey: "sk-test",
    });
    expect(spy).toHaveBeenLastCalledWith({
      method: "POST",
      url: "/ai/settings/models",
      data: { baseUrl: "https://api.deepseek.com/v1", apiKey: "sk-test" },
    });

    spy.mockResolvedValueOnce(ok({ ok: true, latencyMs: 12 }));
    await testAiSettings(payload);
    expect(spy).toHaveBeenLastCalledWith({
      method: "POST",
      url: "/ai/settings/test",
      data: payload,
    });
  });

  it("posts questions and purchase drafts", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(
        ok({ answer: "答案", sources: [], confidence: 0.9, warnings: [] }),
      );
    await askAi("怎么报销？");
    expect(spy).toHaveBeenCalledWith({
      method: "POST",
      url: "/ai/ask",
      data: { question: "怎么报销？" },
    });

    spy.mockResolvedValueOnce(ok({ scene: "PURCHASE_DRAFT", warnings: [] }));
    await draftPurchaseRequest("买 20 个轴承");
    expect(spy).toHaveBeenLastCalledWith({
      method: "POST",
      url: "/ai/purchase-requests/draft",
      data: { text: "买 20 个轴承" },
    });
  });
});
