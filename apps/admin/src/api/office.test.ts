import { beforeEach, describe, expect, it, vi } from "vitest";
import { http } from "./http";
import { decideUnifiedApproval, listUnifiedApprovals } from "./office";

const ok = (data: unknown) =>
  ({ data: { success: true, message: "", data } }) as never;

describe("unified approval api", () => {
  beforeEach(() => vi.restoreAllMocks());

  it("lists unified approvals", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(
        ok([{ sourceType: "PROJECT", status: "PENDING" }]),
      );
    await expect(listUnifiedApprovals()).resolves.toHaveLength(1);
    expect(spy).toHaveBeenCalledWith({
      method: "GET",
      url: "/office/approvals/unified",
    });
  });

  it("posts approve/reject decisions with the source type path", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(
        ok({ sourceType: "QUOTE", id: "q1", status: "APPROVED" }),
      );
    await decideUnifiedApproval("QUOTE", "q1", "APPROVED", "同意");
    expect(spy).toHaveBeenCalledWith({
      method: "POST",
      url: "/office/approvals/unified/QUOTE/q1/decision",
      data: { decision: "APPROVED", comment: "同意" },
    });
  });
});
