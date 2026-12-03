import { describe, expect, it } from "vitest";
import {
  toLocalDateString,
  toLocalDateTimeString,
  toLocalMonthString,
} from "./date";

describe("local date helpers", () => {
  it("formats date without UTC shift", () => {
    const localMidnight = new Date(2026, 0, 2, 0, 30);
    expect(toLocalDateString(localMidnight)).toBe("2026-01-02");
  });

  it("formats month with zero padding", () => {
    expect(toLocalMonthString(new Date(2026, 8, 9))).toBe("2026-09");
  });

  it("formats date time with T or space", () => {
    const value = new Date(2026, 11, 3, 8, 5);
    expect(toLocalDateTimeString(value)).toBe("2026-12-03T08:05");
    expect(toLocalDateTimeString(value, " ")).toBe("2026-12-03 08:05");
  });

  it("accepts ISO date strings", () => {
    expect(toLocalDateString("2026-06-18T10:00:00")).toBe("2026-06-18");
  });
});
