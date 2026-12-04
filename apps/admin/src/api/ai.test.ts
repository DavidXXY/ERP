import { beforeEach, describe, expect, it, vi } from "vitest";
import { http } from "./http";
import {
  askAi,
  createAiKnowledge,
  draftPurchaseRequest,
  getAiStatus,
  listAiKnowledge,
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
