# 全系统流程优化实施记录（2026-12-04）

依据 2026-12-02 系统评审与本次全系统流程审计，按 P0→P1→P2 顺序落地。所有数据库变更通过 Flyway V168–V175 增量迁移完成，未修改历史迁移。

## 验证结果

- 后端编译：`mvn -f services/api/pom.xml -DskipTests compile` 通过。
- 后端测试：`mvn -f services/api/pom.xml test`，303 个测试，0 失败 0 错误（1 跳过）。
- 管理端类型检查：`npm run typecheck` 通过。
- 管理端构建：`npm run build` 通过。

## P0

### 1. 采购暂估（GR/IR）

- 迁移 `V168__purchase_accrual.sql`：`procurement_accruals`，按 `(tenant_id, period, receipt_id)` 唯一。
- 新增 `PurchaseAccrualService`：`preview` / `post` / `reverse` / `reverseForInvoice`。
- 已质检未开票到货按不含税金额借记 1405、贷记 2201（应付账款-暂估）；次月红字冲回；发票审核通过时按到货单自动冲回。
- 接口：`GET /api/procurement/accruals`、`POST /accruals/post`、`POST /accruals/reverse`。
- 前端：`views/procurement/ProcurementAccrualsView.vue`（月度预览、计提、冲回）。

### 2. 收入与应收统一

- 维修验收：`MaintenanceService.createReceivableForAcceptedWorkOrder` 在生成应收的同时确认收入（1122/6001/222101），来源标记 `SOURCE_WORK_ORDER`。
- 项目里程碑：`RevenueRecognitionService.recognizeMilestone` 确认收入后补建 `Receivable`，避免总账有收入、子台账无应收。
- 销售发货保持原有“发货即确认收入并建应收”。

### 3. 采购直付管控

- `ProcurementService.recordPayment` 不再直接过账 2202/1002，改为提交付款申请，由 `FinanceService` 执行“申请人/审批人/执行人”三方分离后付款。
- 回单仍挂在采购应付单，供应商门户提示改为“付款申请已提交”。

### 4. 薪酬三段式

- 迁移 `V171__payroll_review.sql`：`payroll_runs` 增加复核人与发放时间字段。
- 状态机：`CALCULATED → APPROVED/REJECTED → PAID`；复核人≠计提人，发放人≠复核人。
- 接口：`POST /api/payroll/runs/{period}/review`。
- 前端：薪酬页增加复核（通过/驳回）与按状态展示的发放按钮。

### 5. 固定资产折旧自动化与处置审批

- 迁移 `V170__fixedasset_disposal_approval.sql`：处置单增加审批状态与审批人。
- `FixedAssetScheduler` 每月 1 日 02:30 自动计提上一期间折旧（ShedLock 防重）。
- 计提范围增加“取得日期早于期间首日”，落实当月新增下月计提。
- 报废改为“提交申请→审批→过账”，审批人≠申请人。
- 前端：固定资产页增加处置审批区。

### 6. 盘点复盘审批

- 迁移 `V169__stocktake_review.sql`：盘点单增加实盘人、复盘人、差异金额、是否需复盘。
- 状态机：`DRAFT → COUNTED → REVIEWED → POSTED`；差异金额超过 5000 必须复盘，复盘人≠盘点人。
- 前端：盘点页增加“提交复盘 / 复盘审批”和复盘弹窗。

## P1

### 7. 费用报销

- 迁移 `V174__expense_vat.sql`：报销明细增加税率与进项税额。
- 审批通过过账改为逐行“费用净额 + 进项税 / 其他应付款”；税率与税额校验（税额必须小于含税金额）。
- 报销占预算：审批通过时按项目或公司范围调用 `BudgetService.checkAndConsume`。
- 前端：报销明细增加税率、进项税额与自动试算。

### 8. 统一预算

- 迁移 `V172__budget_control.sql`：`fin_budgets` 按年度 + 范围（公司/项目）+ 科目编制，带已用金额与悲观锁。
- `BudgetService` 提供查询、保存、占用校验；未编制预算不拦截，超预算拒绝。
- 接口：`GET/POST /api/finance/budgets`、`GET /api/finance/budgets/check`。
- 前端：财务“预算控制”页（执行率、编制）。

### 9. 信用额度审批

- 迁移 `V173__credit_limit_approval.sql`：`crm_credit_limit_requests`。
- 额度调整改为申请单，审批通过后才写客户额度/冻结标志；审批人≠申请人，同一客户不允许重复在途申请。
- 接口：`GET /api/crm/credit-requests`、`POST /api/crm/credit-requests/{id}/decision`。
- 前端：信用页增加额度调整申请与审批。

### 10. 多仓与库位

- 迁移 `V175__multi_warehouse.sql`：`inv_warehouses`、`inv_warehouse_stocks`，领料单增加仓库。
- 新增仓库/分仓库存/调拨接口与页面；领料、退料、盘点、库存流水同步维护分仓数量。
- 说明：库位（bin）级建模未做，当前为“仓库”粒度。

### 11. 银行自动对账

- `GovernanceService.autoMatch`：区间内未匹配流水优先使用已有建议，否则重新匹配；校验金额、方向、业务唯一性后自动确认。
- 接口：`POST /api/governance/bank-lines/auto-match?from&to`。
- 前端：银行对账页增加“自动勾对”。

### 12. 合同节点与里程碑联动

- 合同里程碑到期前 7 天进入财务提醒中心（去重键 `CONTRACT_MILESTONE_DUE:{id}:{date}`）。
- 说明：节点自动生成开票/收款单未做，仍以提醒 + 人工开票为主。

## P2

### 主数据查重与合并

- 查重：`GET /api/crm/customers/duplicates?name&excludeId`、`GET /api/procurement/suppliers/duplicates?name&creditCode&excludeId`，按规范化名称/统一社会信用代码给出 EXACT/SIMILAR 候选。
- 合并：`POST /api/crm/customers/{id}/merge-into/{targetId}`、`POST /api/procurement/suppliers/{id}/merge-into/{targetId}`，按 `information_schema.columns` 动态迁移全部 `customer_id` / `supplier_id` 引用后删除源记录，整个操作在一个事务内，失败回滚。
- 前端：客户池与供应商列表增加“合并”入口（确认弹窗、目标选择、迁移行数提示）。

### 幂等键

- 迁移 `V176__idempotency_keys.sql`；`IdempotencyFilter` 对带 `X-Idempotency-Key` 的写请求做租户级唯一占位，重复请求返回 409，业务失败自动释放键；7 天过期清理。
- 管理端 `http.ts` 为所有 POST/PUT/PATCH/DELETE 自动附加 `X-Idempotency-Key`。

### 分页

- 保持 `requestAllPages` 的有界并发全量拉取：下拉选项、导出、前端聚合需要完整数据；纯列表页已使用服务端分页。未做进一步改造。

## 其它遗留

- 销售发票实体（红冲/作废/部分开票）、工资条与银行代发文件、部门成本分摊、库位级库存、银行余额调节表、合同节点自动开票。
