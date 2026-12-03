import { describe, expect, it } from "vitest";
import { errorText } from "./error";

describe("errorText", () => {
  it("returns Error.message", () => {
    expect(errorText(new Error("库存不足"))).toBe("库存不足");
  });

  it("returns non-empty strings as-is", () => {
    expect(errorText("网络断开")).toBe("网络断开");
  });

  it("falls back for unknown values", () => {
    expect(errorText({ code: 500 }, "保存失败")).toBe("保存失败");
    expect(errorText(null, "保存失败")).toBe("保存失败");
    expect(errorText("   ", "保存失败")).toBe("保存失败");
  });
});
