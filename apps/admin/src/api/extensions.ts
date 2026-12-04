import { request, requestAllPages } from "./http";

// ============================================================
// 销售订单 / 发货 / 退货 (sales)
// ============================================================
export type SalesOrderStatus =
  | "DRAFT"
  | "APPROVED"
  | "PARTIAL_SHIPPED"
  | "SHIPPED"
  | "CANCELLED";

export type SalesOrderLine = {
  id: string;
  partId: string;
  partName?: string;
  quantity: number;
  unitPrice: number;
  amount: number;
  shippedQty: number;
  returnedQty: number;
};

export type SalesOrder = {
  id: string;
  code: string;
  customerId: string;
  customerName?: string;
  status: SalesOrderStatus;
  totalAmount: number;
  taxRate: number;
  orderDate: string;
  remark?: string;
  lines: SalesOrderLine[];
};

export type SalesShipmentLine = {
  id: string;
  partId: string;
  partName?: string;
  orderLineId: string;
  quantity: number;
  unitCost: number;
  amount: number;
  returnedQty: number;
};

export type SalesShipment = {
  id: string;
  code: string;
  orderId: string;
  orderCode?: string;
  customerName?: string;
  shipmentDate: string;
  totalCost: number;
  remark?: string;
  lines: SalesShipmentLine[];
};

export type SalesReturnLine = {
  id: string;
  shipmentLineId: string;
  partId: string;
  partName?: string;
  quantity: number;
  unitCost: number;
};

export type SalesReturn = {
  id: string;
  code: string;
  orderId: string;
  orderCode?: string;
  customerName?: string;
  returnDate: string;
  totalAmount: number;
  reason?: string;
  lines: SalesReturnLine[];
};

export type CreateSalesOrderPayload = {
  code?: string;
  customerId: string;
  orderDate: string;
  taxRate?: number;
  remark?: string;
  lines: Array<{ partId: string; quantity: number; unitPrice: number }>;
};

export type CreateSalesShipmentPayload = {
  code?: string;
  orderId: string;
  shipmentDate: string;
  remark?: string;
  lines: Array<{ orderLineId: string; quantity: number }>;
};

export type CreateSalesReturnPayload = {
  code?: string;
  shipmentId: string;
  returnDate: string;
  reason?: string;
  lines: Array<{ shipmentLineId: string; quantity: number }>;
};

export function listSalesOrders() {
  return requestAllPages<SalesOrder>({ method: "GET", url: "/sales/orders" });
}
export function createSalesOrder(payload: CreateSalesOrderPayload) {
  return request<SalesOrder>({
    method: "POST",
    url: "/sales/orders",
    data: payload,
  });
}
export function approveSalesOrder(id: string) {
  return request<SalesOrder>({
    method: "POST",
    url: `/sales/orders/${id}/approve`,
  });
}
export function cancelSalesOrder(id: string) {
  return request<SalesOrder>({
    method: "POST",
    url: `/sales/orders/${id}/cancel`,
  });
}
export function listSalesShipments() {
  return requestAllPages<SalesShipment>({
    method: "GET",
    url: "/sales/shipments",
  });
}
export function createSalesShipment(payload: CreateSalesShipmentPayload) {
  return request<SalesShipment>({
    method: "POST",
    url: "/sales/shipments",
    data: payload,
  });
}
export function listSalesReturns() {
  return requestAllPages<SalesReturn>({ method: "GET", url: "/sales/returns" });
}
export function createSalesReturn(payload: CreateSalesReturnPayload) {
  return request<SalesReturn>({
    method: "POST",
    url: "/sales/returns",
    data: payload,
  });
}

// ============================================================
// 库存盘点 (stocktake)
// ============================================================
export type StocktakeStatus = "DRAFT" | "COUNTED" | "REVIEWED" | "POSTED";

export type StocktakeLine = {
  id: string;
  partId: string;
  partName?: string;
  bookQty: number;
  actualQty: number;
  difference: number;
  unitCost: number;
  remark?: string;
};

export type Stocktake = {
  id: string;
  code: string;
  countDate: string;
  status: StocktakeStatus;
  lines: StocktakeLine[];
  remark?: string;
  countedBy?: string;
  countedAt?: string;
  reviewedBy?: string;
  reviewedAt?: string;
  reviewComment?: string;
  differenceValue?: number;
  requiresReview?: boolean;
};

export type CreateStocktakePayload = {
  code?: string;
  countDate: string;
  remark?: string;
  partIds?: string[];
};

export function listStocktakes() {
  return requestAllPages<Stocktake>({
    method: "GET",
    url: "/inventory/stocktakes",
  });
}
export function createStocktake(payload: CreateStocktakePayload) {
  return request<Stocktake>({
    method: "POST",
    url: "/inventory/stocktakes",
    data: payload,
  });
}
export function updateStocktakeLine(
  stocktakeId: string,
  lineId: string,
  actualQty: number,
) {
  return request<Stocktake>({
    method: "PUT",
    url: `/inventory/stocktakes/${stocktakeId}/lines/${lineId}`,
    data: { actualQty },
  });
}
export function submitStocktake(id: string) {
  return request<Stocktake>({
    method: "POST",
    url: `/inventory/stocktakes/${id}/submit`,
  });
}

export function reviewStocktake(
  id: string,
  payload: { decision: "APPROVED" | "REJECTED"; comment?: string },
) {
  return request<Stocktake>({
    method: "POST",
    url: `/inventory/stocktakes/${id}/review`,
    data: payload,
  });
}

export function postStocktake(id: string) {
  return request<Stocktake>({
    method: "POST",
    url: `/inventory/stocktakes/${id}/post`,
  });
}

// ============================================================
// 批次 / 序列号 (batch/serial)
// ============================================================
export type InventoryBatch = {
  id: string;
  partId: string;
  partName?: string;
  batchNo: string;
  quantity: number;
  unitCost: number;
  receivedDate?: string;
  expiryDate?: string;
  status: string;
};

export type InventorySerial = {
  id: string;
  partId: string;
  partName?: string;
  serialNo: string;
  status: string;
};

export function listBatches() {
  return requestAllPages<InventoryBatch>({
    method: "GET",
    url: "/inventory/batches",
  });
}
export function listSerials() {
  return requestAllPages<InventorySerial>({
    method: "GET",
    url: "/inventory/serials",
  });
}

// ============================================================
// 预收 / 预付 (advance)
// ============================================================
export type AdvanceReceipt = {
  id: string;
  code: string;
  customerId: string;
  customerName?: string;
  amount: number;
  settledAmount: number;
  available: number;
  receivedDate: string;
  referenceNo?: string;
  status: string;
  remark?: string;
};

export type AdvancePayment = {
  id: string;
  code: string;
  supplierId: string;
  supplierName?: string;
  amount: number;
  settledAmount: number;
  available: number;
  paidDate: string;
  referenceNo?: string;
  status: string;
  remark?: string;
};

export function listAdvanceReceipts() {
  return requestAllPages<AdvanceReceipt>({
    method: "GET",
    url: "/finance/advance-receipts",
  });
}
export function createAdvanceReceipt(payload: {
  code?: string;
  customerId: string;
  amount: number;
  receivedDate: string;
  referenceNo?: string;
  remark?: string;
}) {
  return request<AdvanceReceipt>({
    method: "POST",
    url: "/finance/advance-receipts",
    data: payload,
  });
}
export function applyAdvanceReceipt(
  receiptId: string,
  receivableId: string,
  payload: { amount: number; applyDate: string },
) {
  return request<AdvanceReceipt>({
    method: "POST",
    url: `/finance/advance-receipts/${receiptId}/apply/${receivableId}`,
    data: payload,
  });
}
export function listAdvancePayments() {
  return requestAllPages<AdvancePayment>({
    method: "GET",
    url: "/finance/advance-payments",
  });
}
export function createAdvancePayment(payload: {
  code?: string;
  supplierId: string;
  amount: number;
  paidDate: string;
  referenceNo?: string;
  remark?: string;
}) {
  return request<AdvancePayment>({
    method: "POST",
    url: "/finance/advance-payments",
    data: payload,
  });
}
export function applyAdvancePayment(
  paymentId: string,
  payableId: string,
  payload: { amount: number; applyDate: string },
) {
  return request<AdvancePayment>({
    method: "POST",
    url: `/finance/advance-payments/${paymentId}/apply/${payableId}`,
    data: payload,
  });
}

// ============================================================
// 收入确认 (revenue recognition)
// ============================================================
export type RevenueMilestone = {
  id: string;
  contractId: string;
  name: string;
  amount: number;
  plannedDate?: string;
  status: "PENDING" | "RECOGNIZED";
  recognizedDate?: string;
  recognizedBy?: string;
  remark?: string;
};

export type RevenueRecognition = {
  id: string;
  code: string;
  contractId?: string;
  milestoneId?: string;
  sourceType?: "SALES_SHIPMENT" | "SALES_RETURN" | "CONTRACT_MILESTONE";
  sourceNo?: string;
  amount: number;
  taxAmount?: number;
  grossAmount?: number;
  recognizeDate: string;
  recognizedBy?: string;
  remark?: string;
};

export type RevenueReconciliationItem = {
  sourceType?: string;
  sourceNo?: string;
  recognizeDate?: string;
  netAmount: number;
  taxAmount: number;
  grossAmount: number;
  recognizedBy?: string;
  remark?: string;
};

export type ContractRevenueReconciliation = {
  contractId: string;
  contractCode?: string;
  projectName?: string;
  customerId?: string;
  contractGrossAmount?: number | null;
  contractNetAmount?: number | null;
  taxRate?: number;
  recognizedNetAmount: number;
  recognizedTaxAmount: number;
  recognizedGrossAmount: number;
  remainingNetAmount?: number | null;
  shipmentNetAmount: number;
  milestoneNetAmount: number;
  returnNetAmount: number;
  overLimit: boolean;
  duplicateSource: boolean;
  items: RevenueReconciliationItem[];
};

export function listRevenueMilestones(contractId: string) {
  return request<RevenueMilestone[]>({
    method: "GET",
    url: "/finance/revenue-milestones",
    params: { contractId },
  });
}
export function createRevenueMilestone(payload: {
  contractId: string;
  name: string;
  amount: number;
  plannedDate?: string;
  remark?: string;
}) {
  return request<RevenueMilestone>({
    method: "POST",
    url: "/finance/revenue-milestones",
    data: payload,
  });
}
export function recognizeRevenueMilestone(
  id: string,
  payload: { recognizeDate: string },
) {
  return request<RevenueMilestone>({
    method: "POST",
    url: `/finance/revenue-milestones/${id}/recognize`,
    data: payload,
  });
}
export function listRevenueRecognitions() {
  return requestAllPages<RevenueRecognition>({
    method: "GET",
    url: "/finance/revenue-recognitions",
  });
}
export function getContractRevenueReconciliation(contractId: string) {
  return request<ContractRevenueReconciliation>({
    method: "GET",
    url: `/finance/contracts/${contractId}/revenue-reconciliation`,
  });
}

// ============================================================
// 客户信用 (credit)
// ============================================================
export type CreditInfo = {
  customerId: string;
  customerName: string;
  creditLimit: number | null;
  creditBlocked: boolean;
  outstandingReceivables: number;
  openOrderAmount: number;
  totalExposure: number;
};

export function getCustomerCredit(id: string) {
  return request<CreditInfo>({
    method: "GET",
    url: `/crm/customers/${id}/credit`,
  });
}
export type CreditLimitRequest = {
  id: string;
  customerId: string;
  oldCreditLimit: number | null;
  newCreditLimit: number;
  oldBlocked: boolean;
  newBlocked: boolean;
  reason?: string;
  status: string;
  applicant?: string;
  approvedBy?: string;
  approvedAt?: string;
  approvalComment?: string;
  createdAt: string;
};

export function listCreditLimitRequests() {
  return requestAllPages<CreditLimitRequest>({
    method: "GET",
    url: "/crm/credit-requests",
  });
}

export function decideCreditLimitRequest(
  id: string,
  payload: { decision: "APPROVED" | "REJECTED"; comment?: string },
) {
  return request<CreditLimitRequest>({
    method: "POST",
    url: `/crm/credit-requests/${id}/decision`,
    data: payload,
  });
}

export function setCustomerCredit(
  id: string,
  payload: { creditLimit: number; creditBlocked: boolean },
) {
  return request<CreditInfo>({
    method: "PUT",
    url: `/crm/customers/${id}/credit`,
    data: payload,
  });
}

// ============================================================
// 固定资产 (fixed asset)
// ============================================================
export type FixedAsset = {
  id: string;
  code: string;
  name: string;
  category?: string;
  originalValue: number;
  residualValue: number;
  usefulLifeMonths: number;
  monthlyDepreciation: number;
  accumulatedDepreciation: number;
  netValue: number;
  status: string;
  location?: string;
  custodian?: string;
  acquisitionDate?: string;
  lastDepreciatedPeriod?: string;
};

export type CreateFixedAssetPayload = {
  name: string;
  category?: string;
  acquisitionDate?: string;
  originalValue: number;
  residualValue: number;
  usefulLifeMonths: number;
  location?: string;
  custodian?: string;
};

export function listFixedAssets() {
  return requestAllPages<FixedAsset>({
    method: "GET",
    url: "/fixedassets/assets",
  });
}
export function createFixedAsset(payload: CreateFixedAssetPayload) {
  return request<FixedAsset>({
    method: "POST",
    url: "/fixedassets/assets",
    data: payload,
  });
}
export function runDepreciation(period: string) {
  return request<{
    id: string;
    code: string;
    period: string;
    totalAmount: number;
  }>({
    method: "POST",
    url: "/fixedassets/depreciations",
    data: { period },
  });
}
export function transferFixedAsset(payload: {
  assetId: string;
  toLocation?: string;
  toCustodian?: string;
  transferDate: string;
  remark?: string;
}) {
  return request({
    method: "POST",
    url: "/fixedassets/transfers",
    data: payload,
  });
}
export type FixedAssetDisposal = {
  id: string;
  code: string;
  assetId: string;
  disposalDate: string;
  method?: string;
  proceeds: number;
  netBookValue: number;
  gainLoss: number;
  remark?: string;
  createdAt: string;
  status: string;
  applicant?: string;
  approvedBy?: string;
  approvedAt?: string;
  approvalComment?: string;
};

export function listFixedAssetDisposals() {
  return requestAllPages<FixedAssetDisposal>({
    method: "GET",
    url: "/fixedassets/disposals",
  });
}

export function decideFixedAssetDisposal(
  id: string,
  payload: { decision: "APPROVED" | "REJECTED"; comment?: string },
) {
  return request<FixedAssetDisposal>({
    method: "POST",
    url: `/fixedassets/disposals/${id}/decision`,
    data: payload,
  });
}

export function disposeFixedAsset(payload: {
  assetId: string;
  disposalDate: string;
  method?: string;
  proceeds: number;
  remark?: string;
}) {
  return request({
    method: "POST",
    url: "/fixedassets/disposals",
    data: payload,
  });
}

// ============================================================
// 薪酬 (payroll)
// ============================================================
export type PayrollRun = {
  id: string;
  code: string;
  period: string;
  runDate: string;
  totalGross: number;
  totalSocial: number;
  totalTax: number;
  totalNet: number;
  status: string;
  reviewedBy?: string;
  reviewedAt?: string;
  reviewComment?: string;
  paidAt?: string;
};

export function reviewPayroll(
  period: string,
  payload: { decision: "APPROVED" | "REJECTED"; comment?: string },
) {
  return request<PayrollRun>({
    method: "POST",
    url: `/payroll/runs/${period}/review`,
    data: payload,
  });
}

export function listPayrollRuns() {
  return requestAllPages<PayrollRun>({ method: "GET", url: "/payroll/runs" });
}
export function runPayroll(period: string) {
  return request<PayrollRun>({
    method: "POST",
    url: "/payroll/runs",
    data: { period },
  });
}
export function payPayroll(period: string) {
  return request<PayrollRun>({
    method: "POST",
    url: `/payroll/runs/${period}/pay`,
  });
}

// ============================================================
// 法人 / 账套 (legal entity) 与内部交易 (intercompany)
// ============================================================
export type LegalEntity = {
  id: string;
  code: string;
  name: string;
  entityType: string;
  currency: string;
  active: boolean;
  remark?: string;
};

export type IntercompanyTransaction = {
  id: string;
  code: string;
  fromEntityId: string;
  fromEntityName?: string;
  toEntityId: string;
  toEntityName?: string;
  amount: number;
  direction: string;
  transactionDate: string;
  reason?: string;
  status: string;
};

export function listLegalEntities() {
  return requestAllPages<LegalEntity>({
    method: "GET",
    url: "/system/legal-entities",
  });
}
export function createLegalEntity(payload: {
  code: string;
  name: string;
  entityType?: string;
  currency?: string;
  active?: boolean;
  remark?: string;
}) {
  return request<LegalEntity>({
    method: "POST",
    url: "/system/legal-entities",
    data: payload,
  });
}
export function listIntercompanyTransactions() {
  return requestAllPages<IntercompanyTransaction>({
    method: "GET",
    url: "/finance/intercompany-transactions",
  });
}
export function createIntercompanyTransaction(payload: {
  code?: string;
  fromEntityId: string;
  toEntityId: string;
  amount: number;
  direction: string;
  transactionDate: string;
  reason?: string;
}) {
  return request<IntercompanyTransaction>({
    method: "POST",
    url: "/finance/intercompany-transactions",
    data: payload,
  });
}

// ============================================================
// AI 资质抽取 (ai)
// ============================================================
export type AiStatus = {
  enabled: boolean;
  configured: boolean;
  model: string;
};

export type QualificationExtraction = {
  scene: string;
  model: string;
  data: Record<string, unknown>;
  warnings: string[];
  latencyMs: number;
  invokedAt: string;
};

export function getAiStatus() {
  return request<AiStatus>({ method: "GET", url: "/ai/status" });
}

export function extractQualification(text: string) {
  return request<QualificationExtraction>({
    method: "POST",
    url: "/ai/qualifications/extract",
    data: { text },
  });
}

export type QuoteExtraction = QualificationExtraction;

export type QuoteAttachmentExtraction = QuoteExtraction & {
  fileName: string;
  textLength: number;
  truncated: boolean;
};

export function extractQuoteAttachment(
  attachmentId: string,
  expectedItems: string[] = [],
) {
  return request<QuoteAttachmentExtraction>({
    method: "POST",
    url: "/ai/quotes/extract-attachment",
    data: { attachmentId, expectedItems },
  });
}

export function extractQuote(text: string, expectedItems: string[]) {
  return request<QuoteExtraction>({
    method: "POST",
    url: "/ai/quotes/extract",
    data: { text, expectedItems },
  });
}
