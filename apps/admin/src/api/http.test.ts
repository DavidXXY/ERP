// @vitest-environment jsdom
import { beforeEach, describe, expect, it, vi } from "vitest";
import { AUTH_TOKEN_KEY, http, request, requestAllPages } from "./http";

describe("http client", () => {
  beforeEach(() => {
    sessionStorage.clear();
    vi.restoreAllMocks();
  });

  it("adds bearer token to non-login requests", () => {
    sessionStorage.setItem(AUTH_TOKEN_KEY, "token-1");
    const handler = (
      http.interceptors.request as unknown as {
        handlers: Array<{
          fulfilled: (c: Record<string, unknown>) => Record<string, unknown>;
        }>;
      }
    ).handlers[0];
    const config = handler.fulfilled({ url: "/sales/orders", headers: {} });
    expect((config.headers as Record<string, string>).Authorization).toBe(
      "Bearer token-1",
    );
  });

  it("does not add token to login request", () => {
    sessionStorage.setItem(AUTH_TOKEN_KEY, "token-1");
    const handler = (
      http.interceptors.request as unknown as {
        handlers: Array<{
          fulfilled: (c: Record<string, unknown>) => Record<string, unknown>;
        }>;
      }
    ).handlers[0];
    const config = handler.fulfilled({ url: "/auth/login", headers: {} });
    expect(
      (config.headers as Record<string, string>).Authorization,
    ).toBeUndefined();
  });

  it("unwraps successful responses and rejects failed envelopes", async () => {
    vi.spyOn(http, "request").mockResolvedValueOnce({
      data: { success: true, message: "", data: { id: "1" } },
    } as never);
    await expect(request({ url: "/x" })).resolves.toEqual({ id: "1" });

    vi.spyOn(http, "request").mockResolvedValueOnce({
      data: { success: false, message: "无权访问", data: null },
    } as never);
    await expect(request({ url: "/x" })).rejects.toThrow("无权访问");
  });

  it("loads all pages with bounded concurrency", async () => {
    vi.spyOn(http, "request").mockImplementation(async (config) => {
      const page = Number((config as { params: { page: number } }).params.page);
      return {
        data: {
          success: true,
          message: "",
          data: {
            content: [{ page }],
            totalElements: 3,
            totalPages: 3,
            number: page,
            size: 1,
          },
        },
      } as never;
    });

    await expect(requestAllPages({ url: "/x" }, 1)).resolves.toEqual([
      { page: 0 },
      { page: 1 },
      { page: 2 },
    ]);
  });
});
