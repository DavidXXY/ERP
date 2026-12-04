import { beforeEach, describe, expect, it, vi } from "vitest";
import { http } from "./http";
import { addSupplierQuotation, updateSupplierQuotation } from "./procurement";

const ok = (data: unknown) =>
  ({ data: { success: true, message: "", data } }) as never;

describe("supplier quotation api", () => {
  beforeEach(() => vi.restoreAllMocks());

  it("creates a quotation", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(ok({ id: "q1", versionNo: 1 }));
    await addSupplierQuotation("i1", { supplierId: "s1", unitPrice: 100 });
    expect(spy).toHaveBeenCalledWith({
      method: "POST",
      url: "/procurement/inquiries/i1/quotes",
      data: { supplierId: "s1", unitPrice: 100 },
    });
  });

  it("updates a quotation in place with PUT", async () => {
    const spy = vi
      .spyOn(http, "request")
      .mockResolvedValueOnce(ok({ id: "q1", versionNo: 2 }));
    await updateSupplierQuotation("i1", "q1", {
      supplierId: "s1",
      unitPrice: 120,
    });
    expect(spy).toHaveBeenCalledWith({
      method: "PUT",
      url: "/procurement/inquiries/i1/quotes/q1",
      data: { supplierId: "s1", unitPrice: 120 },
    });
  });
});
