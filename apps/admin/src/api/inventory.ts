import { request, requestAllPages } from "./http";
import { type ProjectStage } from "./project";

export type StockMovementType =
  | "INBOUND"
  | "OUTBOUND"
  | "RETURN"
  | "SCRAP"
  | "ADJUSTMENT"
  | "TRANSFER_IN"
  | "TRANSFER_OUT";

export type InventoryPart = {
  id: string;
  code?: string;
  name: string;
  model?: string;
  category: string;
  stockQty: number;
  safetyQty: number;
  unitCost: number;
  lowStock: boolean;
};

export type StockMovement = {
  id: string;
  partId: string;
  partName?: string;
  movementType: StockMovementType;
  quantity: number;
  sourceNo?: string;
  remark?: string;
  operatorName?: string;
  createdAt: string;
};

export type CreateStockMovementPayload = {
  movementType: StockMovementType;
  quantity: number;
  sourceNo?: string;
  remark?: string;
};

export type InventoryIssueStatus =
  | "POSTED"
  | "PARTIAL_RETURNED"
  | "FULLY_RETURNED";

export type MaterialIssueLine = {
  id: string;
  partId: string;
  partName: string;
  quantity: number;
  returnedQty: number;
  returnableQty: number;
  unitCost: number;
  amount: number;
};

export type MaterialIssue = {
  id: string;
  code?: string;
  projectId: string;
  projectCode: string;
  projectName: string;
  issueDate: string;
  receiverName: string;
  purpose: string;
  totalAmount: number;
  status: InventoryIssueStatus;
  lines: MaterialIssueLine[];
};

export type InventoryProjectOption = {
  id: string;
  code?: string;
  name: string;
  managerName: string;
  stage: ProjectStage;
};

export type CreateMaterialIssuePayload = {
  code?: string;
  projectId: string;
  issueDate: string;
  receiverName: string;
  purpose: string;
  lines: Array<{ partId: string; quantity: number }>;
};

export type MaterialReturnLine = {
  id: string;
  issueLineId: string;
  partId: string;
  partName: string;
  quantity: number;
  unitCost: number;
  amount: number;
};

export type MaterialReturn = {
  id: string;
  code?: string;
  issueId: string;
  issueCode: string;
  projectId: string;
  projectCode: string;
  projectName: string;
  returnDate: string;
  handlerName: string;
  reason: string;
  totalAmount: number;
  lines: MaterialReturnLine[];
};

export type ReplenishmentSuggestion = {
  partId: string;
  partCode?: string;
  partName: string;
  model?: string;
  stockQty: number;
  safetyQty: number;
  recentOutboundQty: number;
  suggestedQty: number;
  reason: string;
  priority: string;
};

export function listInventoryParts() {
  return requestAllPages<InventoryPart>({
    method: "GET",
    url: "/inventory/parts",
  });
}

export function listReplenishmentSuggestions() {
  return request<ReplenishmentSuggestion[]>({
    method: "GET",
    url: "/inventory/replenishment-suggestions",
  });
}

export function listStockMovements(partId: string) {
  return requestAllPages<StockMovement>({
    method: "GET",
    url: `/inventory/parts/${partId}/movements`,
  });
}

export function listAllStockMovements() {
  return requestAllPages<StockMovement>({
    method: "GET",
    url: "/inventory/stock-movements",
  });
}

export function createStockMovement(
  partId: string,
  payload: CreateStockMovementPayload,
) {
  return request<InventoryPart>({
    method: "POST",
    url: `/inventory/parts/${partId}/movements`,
    data: payload,
  });
}

export function listMaterialIssues() {
  return requestAllPages<MaterialIssue>({
    method: "GET",
    url: "/inventory/issues",
  });
}

export function listInventoryProjectOptions() {
  return request<InventoryProjectOption[]>({
    method: "GET",
    url: "/inventory/eligible-projects",
  });
}

export function createMaterialIssue(payload: CreateMaterialIssuePayload) {
  return request<MaterialIssue>({
    method: "POST",
    url: "/inventory/issues",
    data: payload,
  });
}

export function listMaterialReturns() {
  return requestAllPages<MaterialReturn>({
    method: "GET",
    url: "/inventory/returns",
  });
}

export function createMaterialReturn(
  issueId: string,
  payload: {
    code: string;
    returnDate: string;
    handlerName: string;
    reason: string;
    lines: Array<{ issueLineId: string; quantity: number }>;
  },
) {
  return request<MaterialReturn>({
    method: "POST",
    url: `/inventory/issues/${issueId}/returns`,
    data: payload,
  });
}

export type Warehouse = {
  id: string;
  code: string;
  name: string;
  address?: string;
  manager?: string;
  active: boolean;
};

export type WarehouseStockRow = {
  partId: string;
  partCode?: string;
  partName?: string;
  qty: number;
  unitCost?: number;
};

export type SaveWarehousePayload = {
  code: string;
  name: string;
  address?: string;
  manager?: string;
  active: boolean;
};

export function listWarehouses() {
  return request<Warehouse[]>({ method: "GET", url: "/inventory/warehouses" });
}

export function saveWarehouse(
  id: string | null,
  payload: SaveWarehousePayload,
) {
  return request<Warehouse>({
    method: id ? "PUT" : "POST",
    url: id ? `/inventory/warehouses/${id}` : "/inventory/warehouses",
    data: payload,
  });
}

export function listWarehouseStock(id: string) {
  return request<WarehouseStockRow[]>({
    method: "GET",
    url: `/inventory/warehouses/${id}/stock`,
  });
}

export function transferWarehouseStock(payload: {
  fromWarehouseId: string;
  toWarehouseId: string;
  partId: string;
  quantity: number;
  remark?: string;
}) {
  return request<void>({
    method: "POST",
    url: "/inventory/warehouses/transfer",
    data: payload,
  });
}
