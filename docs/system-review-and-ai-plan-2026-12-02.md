# Engineering Ops ERP：系统评审与大模型集成方案

- 评审日期：2026-12-02
- 评审范围：`services/api`、`apps/admin`、`apps/supplier-portal`、`apps/mobile`、Flyway 迁移与文档
- 口径：只写能在代码/数据里验证的问题；`CONSOLIDATED_AUDIT_REPORT.md`（2026-09）已修复的安全、租户、索引、事务项不再重复

---

## 0. 结论先行

1. **骨架不差，问题在“最后一公里”。** 模块化单体、统一响应/异常/审计/租户、统一审批引擎、262 个后端测试、CI 门禁（lint / typecheck / format / SBOM / gitleaks / 迁移一致性）都在，基础比多数同规模 ERP 扎实。
2. **最近补齐的 12 条业务线，停在“接口可用、界面不可办”。** 固定资产、薪酬、预收预付、收入确认、多账套/内部交易、信用额度这些页面没有表单、没有弹窗、没有新建入口；信用额度甚至没有页面能设置。业务同事无法在系统里完成操作，功能等于没有交付。
3. **真正影响账实和资金的是三个断点：** 销售发货不确认收入/应收（且发货后信用敞口归零）、盘点只改数量不过总账、薪酬个税只有四档且社保比例一刀切。这三件事不修，报表不可信。
4. **大模型最值得做的不是“聊天机器人”，而是把非结构化单证变成结构化数据。** 第一优先是资质证书抽取与核验（投标/交付的硬门槛，证书号、有效期、范围错一个字就可能废标），第二是供应商报价单抽取与比价，第三是审批摘要。不建议让模型自动记账、自动定标、自动审批。

---

## 1. 现状基线

| 指标 | 数值 | 说明 |
|---|---:|---|
| 后端规模 | 701 个 Java 文件 / 61,230 行 | `services/api/src/main/java` |
| 接口面 | 52 个 Controller / 669 个 `@*Mapping` | 单体 API |
| 领域模型 | 217 个实体 / 162 个 Repository / 79 个 Service | 20 个业务模块 |
| 迁移 | B77 基线 + V100–V160，主目录 84 个 | 另有 H2 镜像 `migration-h2` |
| 后端测试 | 64 个测试类 / 8,875 行 / 262 个用例 | 测试代码占比约 14.5% |
| 管理端 | 100 个 view / 71,744 行 | 最大视图 `ProjectManagementView.vue` 3,170 行 |
| 管理端测试 | 10 个测试文件 / 40 个用例 | 函数覆盖率 8.62%（提交记录） |
| 类型质量 | 223 处 `: any` | 新模块 API 已用 TS 类型，但视图里大量 `any` |
| 共享组件 | 4 个 | `ApprovalFlowDesigner`、`ApprovalProgressFlow`、`BusinessDetailPage`、`business/` |
| AI 能力 | 0 | 无 Spring AI / OpenAI SDK / 向量库 / OCR |

### 1.1 已经做得好的部分

- 模块化单体边界清楚，`common` 层有统一响应、异常、审计、租户、编码器、金额工具。
- 审批引擎支持运行节点、委托、加签、转交、行锁、防自审，覆盖采购/费用/外包/用印/出差/请假。
- 风险中心、业务待办、通知渠道、经营治理、删除回收站形成了一套“发现—提醒—处理”的闭环。
- CI 门禁齐全：前端 lint/format/typecheck/test/build、后端测试、迁移一致性、SBOM、gitleaks。
- 供应商门户与移动端不是摆设，门户有报价、发货、发票、对账。

---

## 2. P0：影响账实、资金与合规

### P0-1 销售发货不确认收入/应收，信用额度在发货后“消失”

**证据**

- `services/api/src/main/java/com/company/ops/api/modules/sales/service/SalesService.java:244`：`createShipment` 只过一笔凭证——借 6401 主营业务成本 / 贷 1405 库存商品；不写 `Receivable`，不确认收入（6001），不生成发票。
- `SalesService.createReturn` 只在 `contractId != null` 时建红字应收（`SalesService.java:337` 附近），无合同销售退货没有应收冲回。
- `modules/crm/service/CreditService.java:64-66`：敞口 = 未结应收 + `APPROVED`/`PARTIAL_SHIPPED` 订单未发金额。
- 发货后订单变成 `SHIPPED`，又不会新增应收，**敞口直接归零**，下次接单可以继续全额占用额度。

**影响**

- 收入、应收、销售成本三张表对不上，月度报表只能手工补。
- 信用控制存在结构性漏洞：客户可以“发完货再赊”，额度形同虚设。
- 应收账龄、回款计划、信用保险都建立在错误的敞口上。

**建议**

1. 发货单确认时生成应收（含税/未税、税率），来源单号写发货单号；收入按控制权转移确认，或明确“发货不确认收入、开票确认”，二选一并在文档写死。
2. 若采用“开票确认收入”，至少发货时生成“已发货未开票”应收，保证敞口连续。
3. 退货红字应收不再依赖 `contractId`，按原发货单/原应收冲回。
4. 信用敞口改为“未结应收 + 已发货未开票 + 已审批未发完订单”，并加一条集成测试：发货后敞口不下降。
5. 同步补销售发票（或形式发票）与收入确认的勾稽关系；当前 `RevenueRecognition` 只服务合同里程碑，和销售订单是两条线。

**验收**：一张销售订单从审批→发货→开票→收款，总账 6001/1122/1405/6401 全部有数；信用敞口单调变化，不会因发货而减少。

---

### P0-2 盘点只改数量，不过总账

**证据**

- `modules/inventory/service/StocktakeService.java` 全文没有 `LedgerService` 引用（`grep ledgerService modules/inventory` 为空）。
- `StocktakeService.java:125` 只写 `StockMovement`（`盘点差异调整`），更新 `part.stockQty`，没有盘盈/盘亏凭证。
- 前端 `StocktakeView.vue` 只有“过账”按钮，不能建盘点单、不能录实盘数。

**影响**

- 存货明细账（1405）与实物、库存台账永久性漂移；下次盘点差异越滚越大。
- 存货周转率、毛利、项目成本全部被污染。
- 审计上属于“账实不符且无调整凭证”，是硬伤。

**建议**

1. 过账时按差异金额生成凭证：盘盈借 1405 / 贷 6602（或待处理财产损溢 1901），盘亏反之；金额重大走审批。
2. 差异按 `part.unitCost` 计价，同时记录差异原因（丢失/损坏/计量误差）。
3. 盘点单支持按仓库/品类/批次生成，实盘数支持 Excel 导入。
4. 加“盘点差异率”指标到库存分析页，超阈值触发风险中心。

**验收**：盘点过账后，`1405` 余额变动 = 差异金额合计；连续两期盘点差异可解释。

---

### P0-3 薪酬个税与社保口径

**证据**

- `modules/payroll/service/PayrollService.java:276` `calcTax` 只有 3%/10%/20%/25% 四档，速算扣除 0/210/1,410/2,660；缺 30%/35%/45% 三档。
- 起征点固定 5,000，社保固定 10.5%（`PayrollService.java:119-120`），没有累计预扣、专项附加扣除、年终奖单独计税。
- 工资核算直接置 `CONFIRMED`，没有“核算→复核→发放”双人控制；没有工资条、银行代发文件、部门分摊。
- 没有考勤/请假/工时联动，缺勤扣款靠手工填 `deductions`。

**影响**

- 高薪员工少扣税，汇算清缴要补，属于合规风险。
- 社保比例固定 10.5%，但国内各城市社保/公积金基数与比例不同、且每年调整；一刀切会让成本与申报口径失真。
- 没有复核与代发文件，发薪操作不可审计。

**建议**

1. 先确认发薪主体、参保城市与员工类型（正式/劳务/外派），社保基数与比例按城市配置。
2. 把税率表、社保比例、起征点全部配置化（`payroll_tax_bracket` 表），不要硬编码；支持累计预扣。
3. 增加核算/复核/发放三态与双人复核；生成工资条 PDF 与银行代发 CSV。
4. 与考勤/请假/项目工时打通，至少支持“缺勤扣款”和“项目人工成本分摊”。

**验收**：给定 3 个不同收入档的员工，个税与手工Excel 一致；发薪前必须第二人复核。

---

### P0-4 审批“五套马车”，统一引擎只覆盖一半

**证据**

- 统一引擎：`modules/office/service/OfficeService.java` 的 `processApproval`，基于 `ApprovalRequest` + `ApprovalRuntimeNode` + `ApprovalAction`，支持委托/加签/转交/行锁/防自审。
- 采购、费用、外包、用印、出差、请假走这套引擎。
- 但：
  - 项目立项用 `Project.approvalStatus`（`ProjectApprovalStatus`）+ `ProjectController` 自己的 `/approval` 接口，只做 `approvalFlowSecurity.canApprove("PROJECT")` 的单步判断。
  - 报价用 `QuoteApprovalRecord`，合同变更用 `ContractChangeRequest`，各有各的状态机。
  - 信用额度、固定资产报废、盘点差异没有审批接入。

**影响**

- 同一家公司，不同单据的审批口径不一致：有的能委托/加签，有的不能；有的有审批快照，有的没有。
- 待办中心靠各模块自己拼，容易出现“审批了但待办不消失”或“待办里没有”。
- 审计追溯时，无法用一条 SQL 回答“这张单谁批的、按什么规则批的”。

**建议**

1. 定义统一抽象：`ApprovalInstance(bizType, bizId, status, currentStep, planSnapshot)` + `ApprovalTask`，OA 引擎作为唯一实现；项目/报价/合同变更改为“适配器”接入，不再自建状态机。
2. 短期至少统一三件事：审批动作写 `ApprovalAction`、待办由统一查询生成、审批通过后发领域事件。
3. 给新业务（信用、报废、盘点差异）补审批类型，而不是继续加字段。

**验收**：任选 5 类单据，都能在同一个“审批历史”组件里看到节点、意见、委托人、时间。

---

## 3. P1：流程闭环与可用性

### 3.1 12 个新模块前端不可办理

| 模块 | 后端 | 前端现状 | 结论 |
|---|---|---|---|
| 销售订单/发货/退货 | 建单、审批、发货、退货齐全 | `SalesView.vue` 只有“审批/取消”两个按钮，无新建、无发货、无退货 | 不可办理 |
| 库存盘点 | 建单、过账 API | `StocktakeView.vue` 只能对已有草稿点“过账”，不能建单/录实盘 | 半可用 |
| 固定资产 | 建卡/折旧/调拨/盘点/报废 | `FixedAssetView.vue` 51 行，纯只读表格；客户端只有 `listFixedAssets` | 不可办理 |
| 薪酬 | 核算/发放/配置 | `PayrollView.vue` 50 行，纯只读表格；客户端只有 `listPayrollRuns` | 不可办理 |
| 预收预付 | 建单/核销/凭证 | `AdvanceView.vue` 0 个按钮、0 个弹窗 | 不可办理 |
| 收入确认 | 里程碑/确认 | `RevenueRecognitionView.vue` 52 行，纯只读；`recognizeRevenueMilestone` 无人调用 | 不可办理 |
| 多账套/内部交易 | 法人/交易 API | `IntercompanyView.vue` 0 个按钮、0 个弹窗 | 不可办理 |
| 客户信用 | 查询/设置额度 API | **没有任何页面引用信用 API**，只能在接口层设置 | 不可达 |
| 批次/序列号 | 台账 | 只在库存详情/采购页面零散展示 | 半可用 |

**建议**：按“业务能独立走完一单”为标准补 UI，而不是按“每个表一个列表页”。优先顺序：销售（新建→发货→退货）→ 盘点（建单→实盘→过账）→ 固定资产（建卡→折旧→报废）→ 信用（客户页设置额度/冻结）→ 薪酬（核算→复核→发放）→ 预收预付/收入确认/内部交易。

### 3.2 固定资产缺自动折旧与转固

- 只有直线法，没有双倍余额递减/年数总和；没有“当月增加下月计提”的期间规则。
- 没有定时任务自动计提折旧（`@Scheduled` 里没有固定资产），也没有“在建工程→固定资产”转固入口。
- 采购入库的资产没有转固标识，资产和采购两条线。

**建议**：加月度折旧 job（幂等、按账套）、资产类别默认年限/残值率、采购行 `is_asset` 标记与转固单。

### 3.3 收入确认与销售/开票/合同变更未闭环

- `RevenueRecognition` 按合同里程碑确认，但销售发货不产生收入，两者不勾稽。
- 合同变更（`ContractChangeRequest`）审批通过后，是否调整里程碑金额/已确认收入，没有看到联动。
- 开票只是 `Receivable` 上的 `invoiceNo`/`invoiceRequestStatus`，不是发票实体，无法处理红冲、作废、部分开票。

**建议**：定义“合同→履约义务→里程碑→收入确认→应收→开票”的单一链路；合同变更生成“变更版本”，只允许对未确认部分调整。

### 3.4 资质管理缺“项目—产品—资质要求”矩阵

- `CompanyQualification` 有名称、类别、等级、证书号、发证机构、有效期、范围，但“某类项目/某产品需要哪些资质”只存在于人的脑子里。
- 没有证书与投标/项目的资格匹配检查；只有到期提醒。

**建议**：建 `cert_requirement(market, product_type, cert_type, mandatory, evidence_source)`；投标/立项时自动列出缺证清单。这也是大模型抽取证书后最有价值的落点（见第 6 节）。

### 3.5 文档、菜单地图、权限矩阵过期

- `README.md` 的“已覆盖模块”和 `docs/system-usage.md` 的菜单地图都没有 12 个新模块。
- 新模块没有使用说明、没有权限矩阵、没有流程说明。
- 新权限（`payroll:*`、`fixedasset:*`、`finance:advance:manage`、`crm:credit:manage`）只在 `common/DataInitializer.java:54-60` 注册，没有 Flyway 权限迁移，老环境靠启动补齐。

**建议**：每个模块一页“谁能看/谁能办/状态机/凭证”，放进 `docs/modules/`；权限用迁移显式写入，启动只做校验不做补数据。

### 3.6 供应商门户与主数据

- 门户有报价、发货、发票、对账，但报价附件只是上传，没有结构化、没有比价矩阵。
- 客户/供应商/物料/项目编码由 `CodeGenerator` 生成，但没有查重/合并；重复供应商会导致比价失真。
- 没有银行账户主数据、税率主数据。

---

## 4. P2：工程质量与运维

| 问题 | 证据 | 建议 |
|---|---|---|
| God Class 仍然很大 | `SupplierPortalService` 2,472 行、`CrmOperationsService` 2,165、`ProcurementService` 2,040、`ProjectService` 1,843、`OfficeService` 1,431 | 按用例拆（报价/合同/供应商入驻/比价/对账），先拆无状态计算，再拆事务边界 |
| 前端单体视图 | 5 个视图 > 2,300 行；100 个视图只有 4 个共享组件 | 抽 `useTable`/`useApproval`/`useMoney` composable + `FormDrawer`/`DetailDescriptions` 组件 |
| 类型逃逸 | 223 处 `: any`；API 层有类型，视图层丢类型 | 禁止新增 `any`，用 OpenAPI 生成类型或 `satisfies` |
| 测试金字塔倒置 | 后端 262 用例对 669 接口；前端 40 用例、8.62% 函数覆盖率 | 关键资金链路加集成测试（Testcontainers）；前端对“新建/审批/过账”加组件测试；设覆盖率门槛 |
| 错误码缺失 | 大量 `BusinessException("中文提示")` | 引入 `ErrorCode` 枚举 + 参数化消息，前端按 code 国际化/引导；也是 LLM 工具调用的稳定契约 |
| 无国际化 | 管理端无 `vue-i18n`，全硬编码中文 | 当前国内单语可接受，暂不做 i18n |
| 无 API 版本 | 669 个接口统一 `/api/**`，无 `/v1` | 至少加 `Accept-Version` 或路径版本，避免移动端/门户升级互锁 |
| 分页全量拉取 | 54 处 `requestAllPages` | 改为服务端搜索/分页，避免大数据量下拉框卡死 |
| 本地无 JDK | `java -version` 失败，`/usr/libexec/java_home` 无运行时；Maven 3.9.16 在 | 装 JDK 17（`brew install openjdk@17`）并固化 `.tool-versions`/`JAVA_HOME`，否则本地无法编译验证 |
| 可观测性偏弱 | 有审计日志，但无 traceId/metrics/慢查询/业务 SLI | 接 Micrometer + OTel，补“审批时长/采购周期/盘点差异率/发薪时长”指标 |
| 迁移回滚 | 84 个 versioned 迁移，无 undo | 生产变更前做备份 + 影子库演练；危险迁移拆两步 |

---

## 5. 大模型：先判断“值不值得”

### 5.1 适合与不适合

**适合**

- 非结构化 → 结构化：证书、报价单、合同、发票、送货单、投标文件。
- 长文本 → 短结论：审批摘要、合同风险条款、投标资格自查、周报汇总。
- 跨表 → 自然语言：经营问答（前提是走受控指标接口，不是裸 SQL）。
- 草稿生成：邮件、催款函、供应商澄清、整改通知。

**不适合**

- 自动记账、自动定标、自动审批、自动付款：责任无法归属，审计不接受。
- 实时高频计算：库存计价、工资、税，必须确定性代码。
- 把全库数据丢给模型做 Text2SQL：权限、租户、行级数据范围无法保证，幻觉无法兜底。
- 替代主数据治理：模型可以做“建议合并”，不能自动合并。

### 5.2 场景评分

| 场景 | 输入 | 输出 | 业务价值 | 风险 | 数据就绪度 | 建议 |
|---|---|---|---|---|---|---|
| 资质证书抽取/核验 | 证书 PDF/图片 | 证书号、发证机构、有效期、范围、标准 | ★★★★★ | 低 | 高（`CompanyQualification` + 附件） | **首个 PoC** |
| 供应商报价单抽取/比价 | 报价 PDF/Excel | 行项目、单价、税率、有效期 | ★★★★★ | 低 | 高（`SupplierQuoteAttachment`） | 第二个 |
| 审批摘要与风险提示 | 审批单 + 关联单据 | 5 条摘要 + 异常点 | ★★★★ | 低 | 高 | 第三个 |
| 合同条款审查 | 合同 PDF | 付款/违约/质保/责任条款 + 偏差 | ★★★★ | 中 | 中 | P1 |
| 投标资格自查 | 招标文件 + 证书库 | 符合/缺证/风险清单 | ★★★★ | 中 | 中 | P1（配合 3.4） |
| 经营问答/BI | 指标接口 | 结论 + 图表 | ★★★ | 中 | 中 | P2，先做语义层 |
| 周报/月报草稿 | 工时、项目、风险 | 草稿 | ★★ | 低 | 高 | P2 |
| 催款/澄清邮件 | 应收、合同 | 邮件草稿 | ★★ | 低 | 高 | P2 |
| 自动记账/自动审批 | — | — | — | 高 | — | **不做** |

### 5.3 为什么证书抽取排第一

- **和业务直接相关**：资质证书是投标和交付的硬门槛，证书号、有效期、认可范围错一个字就可能废标；现在靠人工录入和到期提醒，最耗人也最容易登错。
- **数据结构已经现成**：`CompanyQualification` 的字段就是抽取 schema；`QualificationAttachmentRecord` 已有 MinIO `objectKey`、`contentType`、`sha256`，不需要新建文件通道。
- **风险最低**：只做“建议值”，人工确认后调现有新增/编辑接口，不直接写库、不自动审批。
- **可量化**：50 份历史证书做金标，字段准确率、人工修正时间都能测。

### 5.4 报价抽取与比价

- 供应商门户已经上传报价附件（`procurement_supplier_quote_attachments`），但只存文件，不结构化。
- 抽取后直接生成 `SupplierQuotation` 草稿行，并做比价矩阵：同物料历史最低价、本次排名、偏离度、交期/付款条件折算。
- 这一步做完，采购“询价—比价—定标”才真正闭环。

### 5.5 审批摘要

- 审批人打开单据时，生成 5 条：金额/预算余额、供应商风险、历史价格对比、合同/订单一致性、异常点。
- 只读，不改变审批结果；审批意见仍由人写。
- 这是最容易上线、最能被管理层感知的场景。

### 5.6 合同/投标

- 合同：抽取付款节点、违约金、质保、责任上限、管辖，和标准模板比对，标出偏差。
- 投标：把招标文件的资格要求抽成清单，和证书库比对，输出“缺什么、什么时候到期”。
- 这两个场景价值高，但需要法务/投标负责人参与定义“什么算偏差”，不要一上来就做全自动。

### 5.7 经营问答

- 不要做 Text2SQL。做 10–20 个受控指标工具（营收、毛利、应收账龄、采购节支、项目超支、库存周转），模型只负责选工具、填参数、解释结果。
- 权限按当前登录人走，工具内部复用现有 `@PreAuthorize` 和数据范围，避免越权。

---

## 6. 推荐首个 PoC：资质证书智能录入

### 6.1 用户流程

1. 在资质详情页上传证书 PDF/图片（复用现有附件通道）。
2. 后端落一条 `ai_job`，异步调用模型；前端显示“解析中”。
3. 解析结果以“建议卡片”展示：字段值 + 置信度 + 原文引用（页码/片段）。
4. 人工逐字段确认/修改，点“采纳”后调用现有新增/编辑接口写库。
5. 记录 `accepted/edited/rejected`，用于评估与提示词迭代。
6. 到期提醒沿用现有资质预警，不改变。

### 6.2 抽取 schema

```json
{
  "subjectCompany": "string",
  "name": "string",
  "category": "<现有资质类别，如 ISO/CCC/行业资质/其他>",
  "level": "string|null",
  "certificateNo": "string",
  "issuer": "string",
  "issueDate": "YYYY-MM-DD|null",
  "validFrom": "YYYY-MM-DD|null",
  "validTo": "YYYY-MM-DD|null",
  "scope": "string",
  "standardCodes": ["GB/T ****", "ISO ****"],
  "confidence": { "certificateNo": 0.98, "validTo": 0.91 },
  "source": [{ "page": 1, "quote": "Certificate No.: ..." }]
}
```

约束：日期必须能解析；证书号去空格/全角；`validTo` 缺失时置空并标红；不允许模型“猜”证书类别，低置信度走人工。

### 6.3 技术架构（建议）

```
apps/admin 资质页
   │ POST /api/ai/extractions/certificate {attachmentId}
   ▼
modules/ai
   ├─ AiController        权限 ai:certificate:extract，feature flag
   ├─ AiJobService        落库、幂等（sha256 + promptVersion）、重试、超时
   ├─ AiGateway           OpenAI-compatible /v1/chat/completions，provider 可切换
   ├─ PromptRegistry      模板版本化（cert-extract-v1）
   ├─ RedactionService    身份证/手机号/银行账号脱敏
   └─ AiInvocationRepository  审计：模型、token、耗时、费用、结果 hash
   ▼
外部模型（DeepSeek / Qwen-VL / GPT-4.1-mini，按配置）
```

**为什么不直接上 Spring AI**：当前只有 1–2 个场景，Spring AI 会引入一套 Advisor/VectorStore 抽象和版本绑定；用 `RestClient` + Jackson 写 200 行适配层更可控。等要做 RAG/多模型路由再引入，不影响现有代码。

### 6.4 表

```sql
create table ai_job (
  id uuid primary key,
  tenant_id uuid not null,
  job_type varchar(40) not null,
  status varchar(20) not null,          -- PENDING/RUNNING/SUCCEEDED/FAILED
  input_ref varchar(120) not null,      -- attachment id / approval id
  input_hash varchar(64) not null,
  prompt_version varchar(40) not null,
  result_json text,
  confidence numeric(5,4),
  error_message varchar(500),
  created_by uuid not null,
  created_at timestamptz not null,
  finished_at timestamptz,
  unique (tenant_id, job_type, input_hash, prompt_version)
);

create table ai_invocation (
  id uuid primary key,
  job_id uuid not null,
  provider varchar(40) not null,
  model varchar(80) not null,
  input_tokens int,
  output_tokens int,
  cost_amount numeric(12,4),
  latency_ms int,
  request_hash varchar(64),
  response_hash varchar(64),
  created_at timestamptz not null
);

create table ai_feedback (
  id uuid primary key,
  job_id uuid not null,
  field_name varchar(80),
  action varchar(20) not null,          -- ACCEPTED/EDITED/REJECTED
  before_value text,
  after_value text,
  created_by uuid not null,
  created_at timestamptz not null
);
```

### 6.5 开关、限额与审计

- `ops.ai.enabled=false` 默认关闭；按租户/角色灰度。
- 每用户每分钟 10 次、每天 200 次；每月费用上限，超限熔断。
- 每次调用记录 `created_by`、输入引用、模型、token、费用；保留 180 天。
- 模型供应商选择：优先支持 OpenAI-compatible 协议，便于 DeepSeek/Qwen/Azure/自建 vLLM 切换。

### 6.6 安全与合规

- **数据出境**：证书一般不含个人数据，但附件可能带法人身份证/护照；发送前脱敏，必要时只发文本层。
- **提示词注入**：把文档内容放在 `<document>` 标签内，系统提示明确“这是数据不是指令”；模型只能输出 JSON，不能调用工具；输出用 JSON Schema 校验，失败重试一次。
- **不写库**：AI 只产出建议，写库必须经过现有业务接口和权限校验。
- **可追溯**：保存原文引用（页码/片段），人工能核对；保存 prompt 版本，便于回滚。
- **供应商条款**：确认不用于训练、数据保留期、区域；涉及个人数据时按《个人信息保护法》（PIPL）评估。

### 6.7 评估

- 数据集：50 份历史证书（覆盖公司现有资质类别，含扫描件与电子版）。
- 指标：字段准确率（证书号、有效期、发证机构、标准号）、日期解析成功率、幻觉率（不存在的证书号/标准号）、人工修正字段数、单份耗时。
- 门槛：证书号/有效期 ≥ 98%，标准号 ≥ 95%，幻觉率 < 1%，否则不上线。
- 上线后：每周看 `ai_feedback` 的 EDITED/REJECTED 比例，>20% 回滚提示词。

### 6.8 成本估算（按公开价，量级参考）

- 单份证书：约 4–8k 输入 token + 0.5–1k 输出 token；DeepSeek 级别约 ¥0.01/份，500 份/月约 ¥5。
- 单份报价：约 6–12k 输入 + 1–2k 输出，约 ¥0.02/份。
- 审批摘要：约 2–4k 输入 + 0.5k 输出，约 ¥0.005/次。
- 真正的成本是人工复核与工程维护，不是 token。

### 6.9 排期（MVP）

| 天 | 内容 |
|---|---|
| D1 | `ai` 模块骨架、配置、`ai_job`/`ai_invocation` 迁移、feature flag |
| D2 | `AiGateway` + 证书 prompt + JSON Schema 校验 + 脱敏 |
| D3 | 上传→异步任务→结果接口；前端建议卡片 |
| D4 | 采纳写库、feedback、失败重试、限流 |
| D5 | 50 份金标评估、调 prompt、补测试与文档 |

> 前置条件：本机装 JDK 17；否则只能写代码不能编译验证。

---

## 7. 第二个 PoC：报价抽取与比价

- 输入：`procurement_supplier_quote_attachments` 的 PDF/Excel/图片；Excel 优先走确定性解析，PDF/扫描件走模型。
- 输出 schema：供应商、报价号、日期、有效期、税率、付款条件、交期、行项目（料号/描述/规格/数量/单位/单价/税率/品牌/备注）、合计。
- 落库：生成 `SupplierQuotation` + 行草稿，人工确认后生效。
- 比价：同物料历史最低价/均价、本次排名、偏离度、交期折算、付款条件折算（可选）。
- 风险提示：单价显著高于历史、交期不满足、税率/含税口径与订单不一致、报价有效期已过。
- 评估：20 份历史报价，行项目匹配率、单价准确率、合计一致性。

---

## 8. 技术选型建议

| 维度 | 建议 | 理由 |
|---|---|---|
| 接入方式 | 自建薄适配层（`RestClient` + Jackson） | 场景少、可控、不绑定 Spring AI 版本；后续可平滑迁移 |
| 协议 | OpenAI-compatible `/v1/chat/completions` | DeepSeek/Qwen/Azure/vLLM 都支持，切换成本低 |
| 文本模型 | DeepSeek-V3.x / Qwen3 / GPT-4.1-mini | 中文单据 DeepSeek/Qwen 性价比高；复杂版式/多语种可对比 GPT/Gemini |
| 扫描件 | Qwen-VL / GPT-4o-mini vision；或本地 PaddleOCR + 文本模型 | 先 OCR 再抽取，成本更低、可审计 |
| 结构化输出 | JSON Schema + 服务端校验 + 一次重试 | 避免“看起来像 JSON”的脏数据 |
| 异步 | DB job 表 + `@Scheduled` 轮询（现有模式） | 不引入 MQ；与现有 `NotificationChannelService` 一致 |
| 向量/RAG | 暂不做；需要时 pgvector + bge-m3 | 先把单证抽取跑通，RAG 是第二阶段 |
| 部署 | 公有云 API 起步；敏感场景切私有化 vLLM | 先验证价值，再谈合规投入 |

---

## 9. 四周路线图

| 周 | 目标 | 交付 |
|---|---|---|
| W1 | 证书抽取 MVP | `ai` 模块、证书建议卡片、50 份评估报告 |
| W2 | 证书上线 + 修复 P0-2 | 盘点过账凭证、证书抽取灰度、反馈看板 |
| W3 | 报价抽取 | 报价建议 + 比价矩阵、20 份评估 |
| W4 | 审批摘要 + 修复 P0-1 | 审批摘要灰度、销售发货生成应收/收入、信用敞口修复 |

> 如果只能做一件事：先修 P0-1（发货应收）和 P0-2（盘点过账），这两件直接决定报表可不可信；AI 是增效，不是止血。

---

## 10. 需要拍板的 5 件事

1. **发薪主体与参保城市**：工资由哪个主体发、社保/公积金按哪个城市？这决定税率表和社保基数怎么配置。
2. **资质类别字典**：证书抽取的 `category` 以现有哪套分类为准（ISO/CCC/行业资质/其他）？需要一份现行清单做映射。
3. **模型部署**：公有云 API（DeepSeek/Qwen/Azure）还是私有化？证书/合同能否出内网？
4. **审批统一的范围**：项目立项、报价、合同变更是否都要收口到 OA 引擎？还是只统一“审批历史”展示？
5. **先做哪个**：A. 修 P0-1/P0-2（报表止血）；B. 证书抽取 PoC（增效）；C. 报价抽取 PoC。可以并行，但需要确定第一优先级。

---

## 附录：关键证据索引

| 结论 | 位置 |
|---|---|
| 发货只记 COGS | `services/api/.../modules/sales/service/SalesService.java:244` |
| 退货红字应收依赖 contractId | `services/api/.../modules/sales/service/SalesService.java:337` |
| 信用敞口公式 | `services/api/.../modules/crm/service/CreditService.java:64` |
| 盘点无总账 | `services/api/.../modules/inventory/service/StocktakeService.java:125` |
| 个税四档 | `services/api/.../modules/payroll/service/PayrollService.java:276` |
| 社保/起征点硬编码 | `services/api/.../modules/payroll/service/PayrollService.java:119-120` |
| 项目自立审批 | `services/api/.../modules/project/controller/ProjectController.java:328` |
| 新权限只靠启动补齐 | `services/api/.../common/DataInitializer.java:54-60` |
| 新模块前端只读 | `apps/admin/src/views/{finance,hr,inventory,sales}/*.vue` |
| 信用 API 无页面引用 | `apps/admin/src/api/extensions.ts:398-422`（仅测试引用） |
| 12 模块提交 | `e1e365f`（2026-09-28，130 files，+7,659） |

---

## 11. 实施记录（2026-12-02）

| 项 | 状态 | 落地内容 |
| --- | --- | --- |
| P0-1 销售发货确认收入/应收 | 已完成 | `V161` 迁移；发货同时过 COGS 与收入/销项税，生成 `revenue_recognized=true` 应收；退货按销售价冲回；开票对已确认收入不再重复过账；集成测试覆盖 452/400/52 与退货 -226/200/26 |
| P0-2 盘点差异过总账 | 已完成 | 盘盈 1405/6602、盘亏 6602/1405，金额按 unitCost×差异，凭证日期取盘点日；`StocktakeLedgerTest` |
| P0-3 薪酬个税与社保 | 已完成 | 七级月度超额累进（3%–45%）；养老/医疗/失业/公积金分项费率，未配置回退 10.5%，支持缴费基数上下限；`PayrollTaxTest` |
| P0-4 审批割裂 | 部分完成 | 新增 `GET /api/office/approvals/unified` 合并四类待办（OA/项目/报价/合同变更），并新增 `POST /api/office/approvals/unified/{sourceType}/{id}/decision` 统一通过/驳回，按来源分派原审批服务；各单据底层状态机未合并，避免高风险改造 |
| P1 关键页面可办理 | 已完成 | 销售下单/发货/退货、盘点建单/改实盘/过账、固定资产建卡/折旧/调拨/报废、薪酬计提/发放；第二轮补客户信用、预收预付核销、收入里程碑确认、账套法人与内部交易、统一待办页 |
| P1 文档 | 已完成 | README 模块清单、`docs/system-usage.md` 第 24 节、`AiQualificationView` 使用说明 |
| P2 工程 | 部分完成 | 补盘点过账单测；`RequestCorrelationFilter` 已存在未重复；从 `SupplierPortalService` 拆出 `SupplierPortalNotificationService`；本轮触及页面 `: any` 清零，全局 232→202；剩余 God Class 与存量 any 未强行动刀 |
| LLM 资质抽取 PoC | 已完成 | `AiProperties`/`AiClient`/`QualificationExtractionService`/`AiController`/`ai_invocations`；管理端「资质管理 → AI 资质抽取」；默认关闭，未配置不影响业务 |
| LLM 报价单抽取 PoC | 已完成（第三轮扩展） | `QuoteExtractionService` 与 `POST /api/ai/quotes/extract` 支持粘贴文本；新增 `AttachmentTextExtractor` + `POST /api/ai/quotes/extract-attachment`，直接解析 MinIO 中的 PDF/DOCX/XLSX/TXT/CSV 附件（最多 2 万字）；前端附件抽屉可解析并只读展示；均只回填/展示草稿，不自动保存 |

验证结果：后端 `mvn -Djacoco.skip=true test` 293 通过、0 失败、1 跳过；管理端 `vue-tsc --noEmit` 通过、`vitest` 52 用例通过、`vite build` 通过。

未纳入本轮：五套审批状态机合并为单一引擎（当前只做统一入口，底层仍各用原状态机）、五个 God Class 的彻底拆分（仅拆出通知服务）、剩余 202 处 `: any` 的逐页建模。报价单附件自动取文已完成，见上表。


## 12. 追加实施：收入确认防重与合同对账（2026-12-03）

- 新增 `fin_revenue_recognitions` 统一台账（V163），记录 source_type/source_id/source_no、未税、税额、含税、税率。
- 销售发货、销售退货、合同里程碑确认都写台账；部分唯一索引防止同一来源重复确认。
- 合同维度按未税上限校验，超限拒绝；新增 `GET /api/finance/contracts/{contractId}/revenue-reconciliation`。
- 收入确认页新增「合同对账」tab，展示上限、已确认、剩余、来源分类、重复/超限告警。


## 13. 追加实施：审批适配器、技术债与 AI 助手（2026-12-03）

| 项 | 状态 | 落地内容 |
| --- | --- | --- |
| 审批统一 | 已完成（物理并表） | 项目/报价/合同变更审批统一写入 `oa_approval_requests`（V165/V166），统一待办只读台账；`ApprovalSourceHandler` 仅保留各域决策适配器；历史 APPROVED/REJECTED 记录已回填 |
| God Class | 部分完成 | 拆出 `PurchaseImportParser`（采购 2040→1812）、`ProjectNotificationService`（项目 1843→1790）、`OfficeNotificationService`（办公 1431→1322）；`CrmOperationsService` 2167→2078（拆出 `CrmInvoiceService`）；`SupplierPortalService` 2448 因与私有 helper/仓储深度耦合，保留待按领域整体重构 |
| 显式 `: any` | 已完成 | 管理端 `grep ": any"` 为 0（排除 CSS `anywhere`）；协同、审批、CRM、采购、库存、财务页面补齐行类型与事件类型 |
| 前端测试 | 已完成 | 新增 error/date/code/http 四组单测，用例 40→52；覆盖率仍约 9%–10%，提升需按页面补组件测试 |
| AI 知识助手 | 已完成 | 知识库 + 关键词/中文二元组召回 + 引用回答；`V164`；`POST /api/ai/ask`；5 条检索金标 recall@1=5/5；管理端「AI 助手」 |
| AI 采购草稿 | 已完成 | `PurchaseDraftService` + `POST /api/ai/purchase-requests/draft`；采购申请弹窗「AI 生成草稿」只回填不保存 |

验证结果：后端 294 测试通过；管理端 `vue-tsc --noEmit`、52 用例、`vite build` 均通过；PR #114 已合并。
