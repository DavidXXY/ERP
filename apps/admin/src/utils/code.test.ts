import { afterEach, describe, expect, it, vi } from "vitest";
import { generateCode } from "./code";

describe("generateCode", () => {
  afterEach(() => vi.useRealTimers());

  it("uses local date/time and a two digit suffix", () => {
    vi.useFakeTimers();
    vi.setSystemTime(new Date(2026, 11, 3, 9, 7, 5));
    vi.spyOn(Math, "random").mockReturnValue(0.42);

    expect(generateCode("PO")).toBe("PO-20261203-09070542");
  });
});
