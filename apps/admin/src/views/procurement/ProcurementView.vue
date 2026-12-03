<template>
  <div class="page-stack">
    <a-card title="供应链采购">
      <template #extra>
        <a-button :loading="loading" @click="loadData">
          <template #icon><ReloadOutlined /></template>
          刷新
        </a-button>
      </template>

      <a-alert
        v-if="errorMessage"
        class="section-alert"
        type="warning"
        show-icon
        :message="errorMessage"
        description="请确认后端服务已启动，并重新登录以刷新采购权限。"
      />

      <a-row :gutter="[16, 16]" class="metric-row">
        <a-col :xs="12" :lg="8" :xl="4"
          ><a-statistic
            title="待审批申请"
            :value="pendingApprovalCount"
            suffix="条"
        /></a-col>
        <a-col :xs="12" :lg="8" :xl="4"
          ><a-statistic title="待收货订单" :value="openOrderCount" suffix="单"
        /></a-col>
        <a-col :xs="12" :lg="8" :xl="4"
          ><a-statistic
            title="累计入库金额（含税，元）"
            :value="receiptAmount"
            :formatter="moneyFormatter"
        /></a-col>
        <a-col :xs="12" :lg="8" :xl="4"
          ><a-statistic
            title="采购待付（含税，元）"
            :value="outstandingPayable"
            :formatter="moneyFormatter"
        /></a-col>
        <a-col :xs="12" :lg="8" :xl="4"
          ><a-statistic
            title="项目采购成本（含税，元）"
            :value="projectCostAmount"
            :formatter="moneyFormatter"
        /></a-col>
        <a-col :xs="12" :lg="8" :xl="4"
          ><a-statistic
            title="部门采购成本（含税，元）"
            :value="departmentCostAmount"
            :formatter="moneyFormatter"
        /></a-col>
      </a-row>

      <div class="portal-collab-bar" :class="{ 'is-empty': collabTotal === 0 }">
        <span class="portal-collab-title"><TeamOutlined /> 门户协同待办</span>
        <template v-if="collabItems.length > 0">
          <a-tag
            v-for="item in collabItems"
            :key="item.label"
            :color="item.color"
            class="collab-tag"
            @click="router.push(item.to)"
          >
            {{ item.label }} {{ item.count }}
          </a-tag>
        </template>
        <span v-else class="collab-empty">暂无门户协同待办</span>
      </div>

      <a-tabs :active-key="activeTab" @update:activeKey="handleTabChange">
        <a-tab-pane key="requests" tab="采购申请">
          <div class="table-toolbar">
            <a-space wrap>
              <a-button @click="handleExportRequests">导出</a-button>
              <a-button
                v-if="auth.can('procurement:purchase:create')"
                type="primary"
                @click="openRequest"
              >
                <template #icon><PlusOutlined /></template>
                新增采购申请
              </a-button>
              <a-tag color="orange">待审批 {{ pendingApprovalCount }}</a-tag>
            </a-space>
            <a-space class="filter-space">
              <a-select
                v-model:value="requestFilters.status"
                allow-clear
                placeholder="申请状态"
                style="width: 130px"
                :options="requestStatusOptions"
              />
              <a-select
                v-model:value="requestFilters.approvalStatus"
                allow-clear
                placeholder="审批状态"
                style="width: 120px"
                :options="requestApprovalOptions"
              />
              <a-select
                v-model:value="requestFilters.costType"
                allow-clear
                placeholder="成本归属"
                style="width: 120px"
                :options="costTypeOptions"
              />
              <a-input-search
                v-model:value="requestFilters.search"
                placeholder="搜索申请编号/物料/申请人"
                style="width: 260px"
                @search="handleRequestFilter"
              />
              <a-button @click="handleRequestFilter">查询</a-button>
            </a-space>
          </div>
          <a-table
            :row-selection="{
              selectedRowKeys: selectedRequestKeys,
              onChange: (keys: any) => (selectedRequestKeys.values = keys),
            }"
            :columns="requestColumns"
            :data-source="purchaseRequests"
            :loading="requestLoading"
            :pagination="{
              current: requestPage + 1,
              pageSize: requestSize,
              total: requestTotal,
              showSizeChanger: true,
              showQuickJumper: true,
              showTotal: (total: number) => `共 ${total} 条`,
              onChange: handleRequestPageChange,
            }"
            :row-key="(record: PurchaseRequest) => record.id"
            :scroll="{ x: 880 }"
            size="middle"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'code'">
                <strong>{{ record.code }}</strong>
                <span class="table-subtitle"
                  >{{ record.requesterName }} ·
                  {{ record.reason || "无备注" }}</span
                >
              </template>
              <template v-else-if="column.key === 'part'">
                {{ record.partName }}
                <span class="table-subtitle"
                  >申请数量 {{ formatQuantity(record.quantity) }}</span
                >
                <span class="table-subtitle"
                  >预计 {{ formatMoney(record.totalAmount || 0) }} · 税率
                  {{ formatTaxRate(record.taxRate) }}</span
                >
              </template>
              <template v-else-if="column.key === 'costTarget'">
                <a-tag :color="costTypeColor(record.costType)">{{
                  costTypeLabel(record.costType)
                }}</a-tag>
                <strong>{{ record.costTargetName }}</strong>
                <span class="table-subtitle">{{ record.costTargetCode }}</span>
              </template>
              <template v-else-if="column.key === 'status'">
                <a-tag :color="requestColor(record.status)">{{
                  requestLabel(record.status)
                }}</a-tag>
                <a-tag :color="approvalColor(record.approvalStatus)">{{
                  approvalLabel(record.approvalStatus)
                }}</a-tag>
                <span v-if="record.lastApproverName" class="table-subtitle">
                  {{ record.lastApproverName }} ·
                  {{ record.lastApprovalComment }}
                </span>
              </template>
              <template v-else-if="column.key === 'action'">
                <a-space>
                  <a-button
                    v-if="
                      auth.can('procurement:purchase:create') &&
                      (record.approvalStatus === 'PENDING' ||
                        record.approvalStatus === 'REJECTED')
                    "
                    type="link"
                    size="small"
                    @click="openEditRequest(record)"
                  >
                    编辑
                  </a-button>
                  <a-button
                    v-if="
                      auth.can('procurement:request:approve') &&
                      record.approvalStatus === 'PENDING'
                    "
                    type="link"
                    size="small"
                    @click="openApproval(record)"
                  >
                    审批处理
                  </a-button>
                  <span
                    v-else-if="
                      !auth.can('procurement:purchase:create') ||
                      (record.approvalStatus !== 'PENDING' &&
                        record.approvalStatus !== 'REJECTED')
                    "
                    class="muted"
                  >
                    {{
                      record.approvalStatus === "APPROVED"
                        ? "已审批"
                        : record.approvalStatus === "REJECTED"
                          ? "已驳回"
                          : "无需处理"
                    }}
                  </span>
                </a-space>
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="orders" tab="采购订单">
          <div class="table-toolbar">
            <a-space wrap>
              <a-button
                v-if="auth.can('procurement:purchase:create')"
                type="primary"
                @click="openOrder"
              >
                <template #icon><ShoppingCartOutlined /></template>
                根据审批申请下单
              </a-button>
              <span class="muted"
                >当前有 {{ requestOptions.length }} 条已审批申请可下单</span
              >
              <a-button
                style="float: right"
                size="small"
                @click="handleRequestFilter"
                >刷新列表</a-button
              >
            </a-space>
            <a-space class="filter-space">
              <a-select
                v-model:value="orderFilters.status"
                allow-clear
                placeholder="订单状态"
                style="width: 130px"
                :options="orderStatusOptions"
              />
              <a-select
                v-model:value="orderFilters.costType"
                allow-clear
                placeholder="成本归属"
                style="width: 120px"
                :options="costTypeOptions"
              />
              <a-input-search
                v-model:value="orderFilters.search"
                placeholder="搜索订单编号/物料"
                style="width: 220px"
                @search="handleRequestFilter"
              />
              <a-button @click="handleRequestFilter">查询</a-button>
            </a-space>
          </div>
          <a-table
            :columns="orderColumns"
            :data-source="purchaseOrders"
            :loading="orderLoading"
            :pagination="{
              current: orderPage + 1,
              pageSize: orderSize,
              total: orderTotal,
              showSizeChanger: true,
              showQuickJumper: true,
              showTotal: (total: number) => `共 ${total} 条`,
              onChange: handleRequestPageChange,
            }"
            :row-key="(record: PurchaseOrder) => record.id"
            :scroll="{ x: 880 }"
            size="middle"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'code'">
                <strong>{{ record.code }}</strong>
                <span class="table-subtitle"
                  >{{ record.supplierName }} · 来源
                  {{ record.requestCode || "未关联申请" }}</span
                >
                <span class="table-subtitle"
                  >{{ costTypeLabel(record.costType) }} ·
                  {{ record.costTargetName }}</span
                >
              </template>
              <template v-else-if="column.key === 'part'">
                {{ record.partName || "未关联物料" }}
                <span class="table-subtitle"
                  >单价 {{ formatMoney(record.unitPrice) }} · 税率
                  {{ formatTaxRate(record.taxRate) }}</span
                >
                <span class="table-subtitle"
                  >订单金额 {{ formatMoney(record.orderAmount) }}</span
                >
              </template>
              <template v-else-if="column.key === 'quantity'">
                <strong
                  >{{ formatQuantity(record.receivedQty) }} /
                  {{ formatQuantity(record.orderedQty) }}</strong
                >
                <a-progress
                  :percent="receivedPercent(record)"
                  size="small"
                  :show-info="false"
                  :status="record.status === 'RECEIVED' ? 'success' : 'active'"
                />
              </template>
              <template v-else-if="column.key === 'amount'">
                <strong>{{ formatMoney(record.orderAmount) }}</strong>
              </template>
              <template v-else-if="column.key === 'contract'">
                <a
                  v-if="record.contractNo"
                  @click="router.push(`/procurement/orders/${record.id}`)"
                  >{{ record.contractNo }}</a
                ><span v-else class="table-subtitle">未关联</span>
                <a-tag v-if="record.contractStatus === 'ACTIVE'" color="green"
                  >已生效</a-tag
                >
                <a-tag
                  v-else-if="record.contractStatus === 'REJECTED'"
                  color="red"
                  >已取消</a-tag
                >
                <a-tag v-else-if="record.contractStatus" color="orange"
                  >待生效</a-tag
                >
              </template>
              <template v-else-if="column.key === 'costTarget'">
                <a-tag :color="costTypeColor(record.costType)">{{
                  costTypeLabel(record.costType)
                }}</a-tag>
                <span>{{ record.costTargetName }}</span>
              </template>
              <template v-else-if="column.key === 'status'">
                <a-tag :color="orderColor(record.status)">{{
                  orderLabel(record.status)
                }}</a-tag>
              </template>
              <template v-else-if="column.key === 'action'">
                <a-space>
                  <a-button
                    type="link"
                    size="small"
                    @click="router.push(`/procurement/orders/${record.id}`)"
                  >
                    详情
                  </a-button>
                  <a-button
                    v-if="auth.can('procurement:purchase:create')"
                    type="link"
                    size="small"
                    @click="
                      router.push(
                        `/procurement/orders/${record.id}?tab=documents`,
                      )
                    "
                  >
                    上传合同
                  </a-button>
                  <a-button
                    v-if="
                      auth.can('procurement:purchase:create') &&
                      record.status === 'DRAFT' &&
                      (!record.submittedAt ||
                        record.approvalStatus === 'REJECTED')
                    "
                    type="link"
                    size="small"
                    @click="handleSubmitOrder(record)"
                  >
                    提交审批
                  </a-button>
                  <a-button
                    v-if="
                      auth.can('procurement:request:approve') &&
                      record.status === 'DRAFT' &&
                      record.approvalStatus === 'PENDING' &&
                      record.submittedAt
                    "
                    type="link"
                    size="small"
                    @click="handleApproveOrder(record)"
                  >
                    审批通过
                  </a-button>
                  <a-button
                    v-if="
                      auth.can('procurement:order:receive') &&
                      canReceive(record)
                    "
                    type="link"
                    size="small"
                    @click="openReceipt(record)"
                  >
                    到货入库
                  </a-button>
                  <a-button
                    v-if="
                      auth.can('procurement:purchase:create') &&
                      record.status === 'ORDERED'
                    "
                    type="link"
                    size="small"
                    danger
                    @click="handleCancelOrder(record)"
                  >
                    取消订单
                  </a-button>
                  <span
                    v-if="
                      record.status === 'RECEIVED' ||
                      record.status === 'CANCELLED' ||
                      (record.status === 'DRAFT' &&
                        record.submittedAt &&
                        !auth.can('procurement:request:approve'))
                    "
                    class="muted"
                  >
                    {{
                      record.status === "RECEIVED"
                        ? "已全部入库"
                        : record.status === "CANCELLED"
                          ? "已取消"
                          : "待审批"
                    }}
                  </span>
                </a-space>
              </template>
            </template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="receipts" tab="到货入库">
          <a-table
            :columns="receiptColumns"
            :data-source="goodsReceipts"
            :loading="loading"
            :pagination="{ pageSize: 8 }"
            :row-key="(record: GoodsReceipt) => record.id"
            :scroll="{ x: 900 }"
            size="middle"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'receipt'">
                <strong>{{ record.code }}</strong>
                <span class="table-subtitle">订单 {{ record.orderCode }}</span>
              </template>
              <template v-else-if="column.key === 'quantity'">
                {{ formatQuantity(record.quantity) }} ×
                {{ formatMoney(record.unitPrice) }}
              </template>
              <template v-else-if="column.key === 'amount'"
                ><strong>{{ formatMoney(record.amount) }}</strong
                ><span class="table-subtitle"
                  >税率 {{ formatTaxRate(record.taxRate) }}</span
                ></template
              >
              <template v-else-if="column.key === 'costTarget'">
                <a-tag :color="costTypeColor(record.costType)">{{
                  costTypeLabel(record.costType)
                }}</a-tag>
                <span>{{ record.costTargetName }}</span>
              </template>
            </template>
            <template #emptyText>订单收货后，到货入库记录会显示在这里</template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="costs" tab="成本归集">
          <div class="table-toolbar">
            <a-segmented
              v-model:value="costFilter"
              :options="costFilterOptions"
            />
          </div>
          <a-table
            :columns="costAllocationColumns"
            :data-source="filteredCostAllocations"
            :loading="loading"
            :pagination="{ pageSize: 8 }"
            :row-key="(record: ProcurementCostAllocation) => record.id"
            :scroll="{ x: 840 }"
            size="middle"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'source'">
                <strong>{{ record.receiptCode }}</strong>
                <span class="table-subtitle">订单 {{ record.orderCode }}</span>
              </template>
              <template v-else-if="column.key === 'costTarget'">
                <a-tag :color="costTypeColor(record.costType)">{{
                  costTypeLabel(record.costType)
                }}</a-tag>
                <strong>{{ record.costTargetName }}</strong>
                <span class="table-subtitle">{{ record.costTargetCode }}</span>
              </template>
              <template v-else-if="column.key === 'amount'"
                ><strong>{{ formatMoney(record.amount) }}</strong></template
              >
            </template>
            <template #emptyText>暂无采购成本归集记录</template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane
          v-if="auth.can('procurement:payable:view')"
          key="payables"
          tab="采购应付"
        >
          <a-table
            :columns="payableColumns"
            :data-source="payables"
            :loading="loading"
            :pagination="{ pageSize: 8 }"
            :row-key="(record: ProcurementPayable) => record.id"
            :scroll="{ x: 900 }"
            size="middle"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'payable'">
                <strong>{{ record.code }}</strong>
                <span class="table-subtitle">订单 {{ record.orderCode }}</span>
              </template>
              <template v-else-if="column.key === 'amount'">
                <strong>{{ formatMoney(record.amount) }}</strong>
                <span class="table-subtitle"
                  >待付 {{ formatMoney(record.outstandingAmount) }} · 税率
                  {{ formatTaxRate(record.taxRate) }}</span
                >
              </template>
              <template v-else-if="column.key === 'costTarget'">
                <a-tag :color="costTypeColor(record.costType)">{{
                  costTypeLabel(record.costType)
                }}</a-tag>
                <span>{{ record.costTargetName }}</span>
              </template>
              <template v-else-if="column.key === 'status'">
                <a-tag :color="payableColor(record.status)">{{
                  payableLabel(record.status)
                }}</a-tag>
                <a-tag v-if="isOverdue(record)" color="red">已逾期</a-tag>
              </template>
              <template v-else-if="column.key === 'actions'">
                <a-space>
                  <a-button
                    v-if="
                      record.status !== 'CANCELLED' &&
                      record.outstandingAmount > 0
                    "
                    type="link"
                    @click="openPayment(record)"
                    >登记付款</a-button
                  >
                  <a
                    v-if="record.paymentReceiptFileName"
                    class="download-link"
                    @click.prevent="downloadReceipt(record)"
                    >回单</a
                  >
                </a-space>
              </template>
            </template>
            <template #emptyText>采购收货后，应付单会自动生成</template>
          </a-table>
        </a-tab-pane>

        <a-tab-pane key="suppliers" tab="供应商">
          <div class="table-toolbar">
            <a-button
              v-if="auth.can('procurement:supplier:create')"
              type="primary"
              @click="openSupplier"
            >
              <template #icon><PlusOutlined /></template>
              新增供应商
            </a-button>
          </div>
          <a-table
            :columns="supplierColumns"
            :data-source="suppliers"
            :loading="loading"
            :pagination="{ pageSize: 8 }"
            :row-key="(record: Supplier) => record.id"
            :scroll="{ x: 900 }"
            size="middle"
          >
            <template #bodyCell="{ column, record }">
              <template v-if="column.key === 'name'">
                <strong>{{ record.name }}</strong>
                <span class="table-subtitle"
                  >{{ record.code }} · {{ record.category || "未分类" }}</span
                >
              </template>
              <template v-else-if="column.key === 'risk'">
                <a-tag :color="supplierRiskColor(record.riskStatus)">{{
                  supplierRiskLabel(record.riskStatus)
                }}</a-tag>
              </template>
            </template>
          </a-table>
        </a-tab-pane>
      </a-tabs>
    </a-card>

    <a-modal
      v-model:open="supplierOpen"
      title="新增供应商"
      width="720px"
      :confirm-loading="savingSupplier"
      @ok="handleCreateSupplier"
    >
      <a-form
        ref="supplierFormRef"
        :model="supplierForm"
        :rules="supplierRules"
        layout="vertical"
      >
        <a-alert
          type="info"
          show-icon
          message="新增后自动进入待准入审批"
          description="请在供应商页面补齐工商、资质、税务和银行资料；审批通过后才能参与采购。"
          class="section-alert"
        />
        <a-row :gutter="16">
          <a-col :xs="24" :md="16"
            ><a-form-item label="供应商名称" name="name"
              ><a-input v-model:value="supplierForm.name" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="供应商类别" name="category"
              ><a-select
                v-model:value="supplierForm.category"
                :options="supplierCategoryOptions"
                placeholder="请选择供应商类别" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="账期"
              ><a-input
                v-model:value="supplierForm.settlementTerms"
                placeholder="例如：月结30天" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="联系人"
              ><a-input v-model:value="supplierForm.contactName" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="电话"
              ><a-input v-model:value="supplierForm.phone" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="风险状态"
              ><a-select
                v-model:value="supplierForm.riskStatus"
                :options="supplierRiskOptions" /></a-form-item
          ></a-col>
        </a-row>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="requestOpen"
      :title="editingRequestId ? '编辑采购申请' : '新增采购申请'"
      width="760px"
      :confirm-loading="savingRequest"
      @ok="handleSaveRequest"
    >
      <a-form
        ref="requestFormRef"
        :model="requestForm"
        :rules="requestRules"
        layout="vertical"
      >
        <a-row :gutter="16">
          <a-col :xs="24" :md="8"
            ><a-form-item label="申请人" name="requesterName"
              ><a-input
                v-model:value="requestForm.requesterName" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="期望到货"
              ><a-input
                v-model:value="requestForm.expectedDate"
                type="date" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="关联物料" name="partId"
              ><a-select
                v-model:value="requestForm.partId"
                :options="partOptions"
                show-search
                option-filter-prop="label"
                placeholder="选择物料"
                @change="syncRequestPart" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="采购物料名称"
              ><a-input
                v-model:value="requestForm.partName"
                disabled /></a-form-item
          ></a-col>
          <a-col :span="24"
            ><a-form-item label="成本归属" name="costType"
              ><a-segmented
                v-model:value="requestForm.costType"
                :options="costTypeOptions"
                @change="changeCostType" /></a-form-item
          ></a-col>
          <a-col v-if="requestForm.costType === 'PROJECT'" :span="24"
            ><a-form-item
              label="关联项目"
              name="projectId"
              :rules="[{ required: true, message: '请选择成本项目' }]"
              ><a-select
                v-model:value="requestForm.projectId"
                :options="projectOptions"
                show-search
                option-filter-prop="label"
                placeholder="选择已审批且未关闭的项目" /></a-form-item
          ></a-col>
          <a-col v-else :span="24"
            ><a-form-item
              label="成本部门"
              name="departmentId"
              :rules="[{ required: true, message: '请选择成本部门' }]"
              ><a-select
                v-model:value="requestForm.departmentId"
                :options="departmentOptions"
                show-search
                option-filter-prop="label"
                placeholder="选择承担采购成本的部门" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="数量" name="quantity"
              ><a-input-number
                v-model:value="requestForm.quantity"
                :min="0.01"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="预计单价（含税，元）"
              ><a-input-number
                v-model:value="requestForm.unitPrice"
                :min="0"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="税率(%)"
              ><a-input-number
                v-model:value="requestForm.taxRate"
                :min="0"
                :max="100"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="16"
            ><a-form-item label="采购原因"
              ><a-input v-model:value="requestForm.reason" /></a-form-item
          ></a-col>
        </a-row>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="approvalOpen"
      title="采购申请审批"
      width="720px"
      :confirm-loading="savingApproval"
      @ok="handleApproval"
    >
      <a-alert
        v-if="selectedRequest"
        class="section-alert"
        type="info"
        :message="`${selectedRequest.code} · ${selectedRequest.partName} · ${costTypeLabel(selectedRequest.costType)}：${selectedRequest.costTargetName}`"
      />
      <a-form
        ref="approvalFormRef"
        :model="approvalForm"
        :rules="approvalRules"
        layout="vertical"
      >
        <a-row :gutter="16">
          <a-col :xs="24" :md="10"
            ><a-form-item label="审批结论" name="decision"
              ><a-radio-group
                v-model:value="approvalForm.decision"
                button-style="solid"
                ><a-radio-button value="APPROVED">通过</a-radio-button
                ><a-radio-button value="REJECTED"
                  >驳回</a-radio-button
                ></a-radio-group
              ></a-form-item
            ></a-col
          >
          <a-col :xs="24" :md="14"
            ><a-form-item label="审批人" name="approverName"
              ><a-input
                v-model:value="approvalForm.approverName" /></a-form-item
          ></a-col>
          <a-col :span="24"
            ><a-form-item label="审批意见" name="comment"
              ><a-textarea
                v-model:value="approvalForm.comment"
                :rows="3" /></a-form-item
          ></a-col>
        </a-row>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="orderOpen"
      title="创建采购订单（订单即合同）"
      width="760px"
      :confirm-loading="savingOrder"
      @ok="handleCreateOrder"
    >
      <a-form
        ref="orderFormRef"
        :model="orderForm"
        :rules="orderRules"
        layout="vertical"
      >
        <a-row :gutter="16">
          <a-col :xs="24" :md="16"
            ><a-form-item label="关联采购申请" name="requestId"
              ><a-select
                v-model:value="orderForm.requestId"
                :options="requestOptions"
                show-search
                option-filter-prop="label"
                placeholder="仅显示已审批且未下单的申请"
                @change="syncOrderRequest" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="16"
            ><a-form-item label="供应商" name="supplierId"
              ><a-select
                v-model:value="orderForm.supplierId"
                :options="supplierOptions"
                show-search
                option-filter-prop="label"
                placeholder="停用供应商不会显示"
                @change="syncSupplierForOrder" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="16"
            ><a-form-item label="合同名称（订单即合同）"
              ><a-input
                v-model:value="orderForm.contractName"
                placeholder="留空默认：供应商名 + 采购合同" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="合同开始日期"
              ><a-input
                v-model:value="orderForm.contractStartDate"
                type="date" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="合同结束日期"
              ><a-input
                v-model:value="orderForm.contractEndDate"
                type="date" /></a-form-item
          ></a-col>
          <a-col :span="24"
            ><a-form-item label="付款条款"
              ><a-input
                v-model:value="orderForm.paymentTerms"
                placeholder="如：货到验收合格后 30 日内付款" /></a-form-item
          ></a-col>
          <a-col :span="24"
            ><a-alert
              type="info"
              show-icon
              message="订单即合同：下单自动生成合同，订单审批通过即生效，供应商门户同步可见"
          /></a-col>
          <a-col v-if="frameworkQuote" :span="24"
            ><a-alert
              type="success"
              show-icon
              :message="`已匹配框架协议 ${frameworkQuote.agreementCode}（${frameworkQuote.agreementTitle}），自动带出协议单价 ${frameworkQuote.unitPrice} 元与税率`"
          /></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="预计到货"
              ><a-input
                v-model:value="orderForm.expectedDeliveryDate"
                type="date" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="本单采购数量" name="orderedQty"
              ><a-input-number
                v-model:value="orderForm.orderedQty"
                :min="0.01"
                :max="selectedOrderRequest?.quantity || undefined"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="含税单价（元）" name="unitPrice"
              ><a-input-number
                v-model:value="orderForm.unitPrice"
                :min="0.01"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="税率(%)"
              ><a-input-number
                v-model:value="orderForm.taxRate"
                :min="0"
                :max="100"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="订单金额（含税，元）"
              ><a-input
                :value="formatMoney(orderAmount)"
                disabled /></a-form-item
          ></a-col>
          <a-col :span="24"
            ><a-form-item label="成本归属"
              ><a-input
                :value="
                  selectedOrderRequest
                    ? `${costTypeLabel(selectedOrderRequest.costType)} · ${selectedOrderRequest.costTargetName}`
                    : ''
                "
                disabled /></a-form-item
          ></a-col>
          <a-col :span="24"
            ><a-form-item label="寻源/直接采购依据" name="sourceReason"
              ><a-textarea
                v-model:value="orderForm.sourceReason"
                placeholder="已询价请填写定标依据；未询价必须说明直接采购原因" /></a-form-item
          ></a-col>
        </a-row>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="receiptOpen"
      title="采购订单到货入库"
      width="760px"
      :confirm-loading="savingReceipt"
      @ok="handleReceive"
    >
      <a-alert
        v-if="selectedOrder"
        class="section-alert"
        type="info"
        :message="`${selectedOrder.code} · 剩余可收 ${formatQuantity(remainingQuantity)} · ${costTypeLabel(selectedOrder.costType)}：${selectedOrder.costTargetName}`"
      />
      <a-form
        ref="receiptFormRef"
        :model="receiptForm"
        :rules="receiptRules"
        layout="vertical"
      >
        <a-row :gutter="16">
          <a-col :xs="24" :md="8"
            ><a-form-item label="本次到货数量" name="quantity"
              ><a-input-number
                v-model:value="receiptForm.quantity"
                :min="0.01"
                :max="remainingQuantity"
                :precision="2"
                class="full-input" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="到货日期" name="receivedDate"
              ><a-input
                v-model:value="receiptForm.receivedDate"
                type="date" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="8"
            ><a-form-item label="应付到期日" name="payableDueDate"
              ><a-input
                v-model:value="receiptForm.payableDueDate"
                type="date" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="送货单号" name="deliveryNo"
              ><a-input v-model:value="receiptForm.deliveryNo" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="承运方" name="carrier"
              ><a-input
                v-model:value="receiptForm.carrier"
                placeholder="供应商回传的承运方将自动填入" /></a-form-item
          ></a-col>
          <a-col :xs="24" :md="12"
            ><a-form-item label="收货人" name="receiverName"
              ><a-input v-model:value="receiptForm.receiverName" /></a-form-item
          ></a-col>
        </a-row>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="paymentOpen"
      title="登记付款"
      width="640px"
      :confirm-loading="savingPayment"
      @ok="handleRecordPayment"
    >
      <a-alert
        v-if="paymentTarget"
        class="section-alert"
        type="info"
        :message="`${paymentTarget.code} · ${paymentTarget.supplierName} · 应付 ${formatMoney(paymentTarget.amount)} · 待付 ${formatMoney(paymentTarget.outstandingAmount)}`"
      />
      <a-form
        ref="paymentFormRef"
        :model="paymentForm"
        :rules="paymentRules"
        layout="vertical"
      >
        <a-row :gutter="16">
          <a-col :xs="24" :md="12"
            ><a-form-item label="付款方式拆分">
              <a-alert
                class="section-alert"
                type="info"
                show-icon
                :message="`已填合计 ${formatMoney(paymentTotal)} / 待付 ${formatMoney(paymentTarget?.outstandingAmount || 0)}（含税，元）`"
              />
              <div
                v-for="(split, index) in paymentForm.splits"
                :key="index"
                class="split-row"
              >
                <a-input-number
                  v-model:value="split.amount"
                  :min="0.01"
                  :precision="2"
                  placeholder="金额"
                  style="width: 130px"
                />
                <a-input
                  v-model:value="split.paidDate"
                  type="date"
                  style="width: 145px"
                />
                <a-select
                  v-model:value="split.paymentMethod"
                  :options="paymentMethodOptions"
                  style="width: 130px"
                />
                <a-input
                  v-model:value="split.bankReference"
                  placeholder="银行流水/凭证号"
                  style="width: 180px"
                />
                <a-button
                  type="link"
                  danger
                  :disabled="paymentForm.splits.length <= 1"
                  @click="removePaymentSplit(index)"
                  >移除</a-button
                >
              </div>
              <a-button type="dashed" block @click="addPaymentSplit"
                >+ 添加付款方式</a-button
              >
            </a-form-item>
          </a-col>
          <a-col :span="24"
            ><a-form-item label="付款说明"
              ><a-input
                v-model:value="paymentForm.paymentNote"
                placeholder="选填，例如银行转账、承兑汇票等" /></a-form-item
          ></a-col>
          <a-col :xs="24"
            ><a-form-item label="付款回单附件（选填，供应商可在门户下载）">
              <a-upload
                :before-upload="handleReceiptFile"
                :show-upload-list="false"
                :accept="'image/*,.pdf'"
              >
                <a-button>
                  <template #icon><UploadOutlined /></template>
                  {{
                    paymentReceiptFile
                      ? paymentReceiptFile.name
                      : "选择回单文件"
                  }}
                </a-button>
              </a-upload>
              <a-button
                v-if="paymentReceiptFile"
                class="download-link"
                type="link"
                @click="paymentReceiptFile = undefined"
                >移除</a-button
              >
            </a-form-item>
          </a-col>
        </a-row>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { errorText } from "@/utils/error";
import { computed, nextTick, onMounted, reactive, ref, watch } from "vue";
import { message, Modal } from "ant-design-vue";
import { useRoute, useRouter } from "vue-router";
import PlusOutlined from "@ant-design/icons-vue/PlusOutlined";
import ReloadOutlined from "@ant-design/icons-vue/ReloadOutlined";
import ShoppingCartOutlined from "@ant-design/icons-vue/ShoppingCartOutlined";
import TeamOutlined from "@ant-design/icons-vue/TeamOutlined";
import UploadOutlined from "@ant-design/icons-vue/UploadOutlined";
import {
  getPortalCollaborationSummary,
  cancelPurchaseOrder,
  approvePurchaseOrder,
  createPurchaseOrder,
  createPurchaseRequest,
  createSupplier,
  downloadPaymentReceipt,
  quoteFrameworkAgreement,
  listGoodsReceipts,
  listProcurementCostAllocations,
  listProcurementCostTargets,
  listProcurementInquiries,
  listProcurementMaterials,
  listProcurementPayables,
  listOrderShipments,
  listPurchaseOrders,
  listPurchaseRequests,
  listSuppliers,
  listSupplierCategories,
  processPurchaseRequestApproval,
  recordPayablePayment,
  updatePurchaseRequest,
  registerPurchaseArrival,
  submitPurchaseOrder,
  type ApprovalStatus,
  type CreatePurchaseOrderPayload,
  type CreatePurchaseRequestPayload,
  type FrameworkAgreementQuote,
  type CreateSupplierPayload,
  type GoodsReceipt,
  type PayableStatus,
  type ProcurementCostAllocation,
  type ProcurementCostTargetOptions,
  type ProcurementCostType,
  type ProcurementInquiry,
  type ProcurementMaterial,
  type ProcurementPayable,
  type PurchaseOrder,
  type PurchaseOrderStatus,
  type PurchaseRequest,
  type PurchaseRequestStatus,
  type Supplier,
  type SupplierCategory,
  type SupplierRiskStatus,
} from "@/api/procurement";
import { useAuthStore } from "@/stores/auth";
import { downloadCsv } from "@/views/crm/crm-export";
import { toLocalDateString } from "@/utils/date";
import {
  getErrorMessage,
  showBudgetOverrunPrompt,
} from "@/utils/budget-overrun";

type ApprovalForm = {
  decision: ApprovalStatus;
  comment: string;
  approverName: string;
};
type ReceiptForm = {
  quantity: number;
  receivedDate: string;
  deliveryNo: string;
  carrier: string;
  receiverName: string;
  payableDueDate: string;
};

const auth = useAuthStore();
const activeTab = ref("requests");
const collab = ref<{
  pendingAccounts: number;
  pendingAdmissions: number;
  pendingDocuments: number;
  pendingQuoteConfirmations: number;
  pendingChangeResponses: number;
  pendingChangeDecisions: number;
  pendingInvoiceSubmissions: number;
  pendingAppeals: number;
  pendingSupplierChanges: number;
  pendingPerformanceAppeals: number;
} | null>(null);
const collabItems = computed(() => {
  const data = collab.value;
  if (!data) return [];
  return [
    {
      label: "门户账号待审",
      count: data.pendingAccounts,
      to: "/procurement/suppliers",
      color: "orange",
    },
    {
      label: "准入待审",
      count: data.pendingAdmissions,
      to: "/procurement/suppliers",
      color: "orange",
    },
    {
      label: "资质文件待审",
      count: data.pendingDocuments,
      to: "/procurement/suppliers",
      color: "orange",
    },
    {
      label: "报价待供应商确认",
      count: data.pendingQuoteConfirmations,
      to: "/procurement/inquiries",
      color: "blue",
    },
    {
      label: "变更待供应商响应",
      count: data.pendingChangeResponses,
      to: "/procurement/orders",
      color: "blue",
    },
    {
      label: "变更待采购决策",
      count: data.pendingChangeDecisions,
      to: "/procurement/orders",
      color: "geekblue",
    },
    {
      label: "开票资料待审",
      count: data.pendingInvoiceSubmissions,
      to: "/procurement/invoices",
      color: "purple",
    },
    {
      label: "质检申诉待处理",
      count: data.pendingAppeals,
      to: "/procurement/receipts",
      color: "red",
    },
    {
      label: "供应商变更待审",
      count: data.pendingSupplierChanges,
      to: "/procurement/suppliers",
      color: "orange",
    },
    {
      label: "绩效申诉待处理",
      count: data.pendingPerformanceAppeals,
      to: "/procurement/suppliers",
      color: "red",
    },
  ].filter((item) => item.count > 0);
});
const collabTotal = computed(() =>
  collabItems.value.reduce((sum, item) => sum + item.count, 0),
);
function handleExportRequests() {
  const headers = [
    "申请编号",
    "物料",
    "规格型号",
    "数量",
    "单价（含税，元）",
    "金额（含税，元）",
    "需求日期",
    "状态",
    "申请人",
    "说明",
  ];
  const rows = purchaseRequests.value.map((r: any) => [
    r.code || "",
    r.materialName || "",
    r.materialSpec || "",
    String(r.quantity || 0),
    String(r.unitPrice || 0),
    String(r.totalAmount || 0),
    r.requiredDate || "",
    r.status || "",
    r.applicantName || "",
    r.reason || "",
  ]);
  downloadCsv("采购申请.csv", headers, rows);
}

function handleTabChange(key: string) {
  nextTick(() => {
    activeTab.value = key;
  });
}

const route = useRoute();
const router = useRouter();
const tabPathMap: Record<string, string> = {
  requests: "/procurement/requests",
  orders: "/procurement/orders",
  receipts: "/procurement/receipts",
  costs: "/procurement/costs",
  payables: "/procurement/payables",
  suppliers: "/procurement/suppliers",
};
function tabFromPath(p: string) {
  if (p.includes("/orders")) return "orders";
  if (p.includes("/receipts")) return "receipts";
  if (p.includes("/costs")) return "costs";
  if (p.includes("/payables")) return "payables";
  if (p.includes("/suppliers")) return "suppliers";
  return "requests";
}
watch(
  () => [route.path, route.query.tab] as const,
  ([path, queryTab]) => {
    const t = typeof queryTab === "string" ? queryTab : tabFromPath(path);
    if (t && Object.prototype.hasOwnProperty.call(tabPathMap, t)) {
      activeTab.value = t;
    }
  },
  { immediate: true },
);
const suppliers = ref<Supplier[]>([]);
const purchaseRequests = ref<PurchaseRequest[]>([]);
const purchaseOrders = ref<PurchaseOrder[]>([]);
const procurementInquiries = ref<ProcurementInquiry[]>([]);
const goodsReceipts = ref<GoodsReceipt[]>([]);
const payables = ref<ProcurementPayable[]>([]);
const costAllocations = ref<ProcurementCostAllocation[]>([]);
const costTargets = ref<ProcurementCostTargetOptions>({
  projects: [],
  departments: [],
});
const costFilter = ref<"ALL" | ProcurementCostType>("ALL");
const parts = ref<ProcurementMaterial[]>([]);
const loading = ref(false);
const requestLoading = ref(false);
const orderLoading = ref(false);
const errorMessage = ref("");

// Pagination state
const requestPage = ref(0);
const requestSize = ref(10);
const requestTotal = ref(0);
const orderPage = ref(0);
const orderSize = ref(10);
const orderTotal = ref(0);

// Filter state
const requestFilters = reactive<{
  status?: PurchaseRequestStatus;
  approvalStatus?: ApprovalStatus;
  costType?: ProcurementCostType;
  search: string;
}>({
  status: undefined,
  approvalStatus: undefined,
  costType: undefined,
  search: "",
});
const orderFilters = reactive<{
  status?: PurchaseOrderStatus;
  costType?: ProcurementCostType;
  search: string;
}>({
  status: undefined,
  costType: undefined,
  search: "",
});
const supplierOpen = ref(false);
const editingRequestId = ref<string | null>(null);
const requestOpen = ref(false);
const approvalOpen = ref(false);
const orderOpen = ref(false);
const receiptOpen = ref(false);
const savingSupplier = ref(false);
const savingRequest = ref(false);
const savingApproval = ref(false);
const savingOrder = ref(false);
const savingReceipt = ref(false);
const savingPayment = ref(false);
const supplierFormRef = ref();
const requestFormRef = ref();
const approvalFormRef = ref();
const orderFormRef = ref();
const receiptFormRef = ref();
const paymentFormRef = ref();
const selectedRequest = ref<PurchaseRequest | null>(null);
const selectedOrder = ref<PurchaseOrder | null>(null);
const paymentTarget = ref<ProcurementPayable | null>(null);
const paymentOpen = ref(false);
const paymentReceiptFile = ref<File>();
const supplierForm = reactive<CreateSupplierPayload>(initialSupplierForm());
const supplierCategories = ref<SupplierCategory[]>([]);
const requestForm =
  reactive<CreatePurchaseRequestPayload>(initialRequestForm());
const approvalForm = reactive<ApprovalForm>(initialApprovalForm());
const orderForm = reactive<CreatePurchaseOrderPayload>(initialOrderForm());
const frameworkQuote = ref<FrameworkAgreementQuote | null>(null);
const receiptForm = reactive<ReceiptForm>(initialReceiptForm());
const paymentForm = reactive<{
  paymentNote: string;
  splits: Array<{
    amount: number;
    paidDate: string;
    paymentMethod: string;
    bankReference: string;
  }>;
}>({ paymentNote: "", splits: [] });
const paymentMethodOptions = [
  { label: "银行转账", value: "BANK_TRANSFER" },
  { label: "支票", value: "CHECK" },
  { label: "现金", value: "CASH" },
  { label: "其他", value: "OTHER" },
];
const paymentTotal = computed(() =>
  paymentForm.splits.reduce((sum, split) => sum + Number(split.amount || 0), 0),
);
function addPaymentSplit() {
  paymentForm.splits.push({
    amount: 0,
    paidDate: addDays(0),
    paymentMethod: "BANK_TRANSFER",
    bankReference: "",
  });
}
function removePaymentSplit(index: number) {
  paymentForm.splits.splice(index, 1);
}

// Filter options
const requestStatusOptions = [
  { value: "SUBMITTED", label: "已提交" },
  { value: "APPROVED", label: "已审批" },
  { value: "ORDERED", label: "已下单" },
  { value: "RECEIVED", label: "已到货" },
  { value: "CANCELLED", label: "已取消" },
];
const requestApprovalOptions = [
  { value: "PENDING", label: "待审批" },
  { value: "APPROVED", label: "审批通过" },
  { value: "REJECTED", label: "已驳回" },
];
const orderStatusOptions = [
  { value: "ORDERED", label: "已下单" },
  { value: "PARTIAL_RECEIVED", label: "部分到货" },
  { value: "RECEIVED", label: "已到货" },
  { value: "CANCELLED", label: "已取消" },
];

const requestColumns = [
  { title: "申请", key: "code", width: 180, sorter: true },
  { title: "物料 / 数量", key: "part", width: 170 },
  { title: "成本归属", key: "costTarget", width: 170 },
  { title: "期望到货", dataIndex: "expectedDate", width: 95, sorter: true },
  { title: "状态 / 审批", key: "status", width: 170 },
  { title: "操作", key: "action", width: 90, fixed: "right" },
];
const orderColumns = [
  { title: "订单", key: "code", width: 230, sorter: true },
  { title: "负责人", dataIndex: "responsibleName", width: 100 },
  {
    title: "供应商",
    dataIndex: "supplierName",
    width: 180,
    responsive: ["xxl"],
  },
  { title: "物料 / 单价（含税，元）", key: "part", width: 250 },
  {
    title: "成本归属",
    key: "costTarget",
    width: 200,
    responsive: ["xxl"],
  },
  { title: "已收 / 订购", key: "quantity", width: 160 },
  {
    title: "订单金额（含税，元）",
    key: "amount",
    width: 190,
    sorter: true,
    responsive: ["xxl"],
  },
  {
    title: "预计到货",
    dataIndex: "expectedDeliveryDate",
    width: 120,
    responsive: ["xxl"],
    sorter: true,
  },
  { title: "订单合同", key: "contract", width: 170 },
  { title: "状态", key: "status", width: 110 },
  { title: "操作", key: "action", width: 150, fixed: "right" },
];
const receiptColumns = [
  { title: "入库单", key: "receipt", width: 250 },
  { title: "物料", dataIndex: "partName", width: 190 },
  { title: "数量 / 单价（含税，元）", key: "quantity", width: 240 },
  { title: "入库金额（含税，元）", key: "amount", width: 190 },
  { title: "成本归属", key: "costTarget", width: 200 },
  { title: "到货日期", dataIndex: "receivedDate", width: 120 },
  { title: "送货单号", dataIndex: "deliveryNo", width: 150 },
  { title: "收货人", dataIndex: "receiverName", width: 110 },
];
const payableColumns = [
  { title: "应付单", key: "payable", width: 250 },
  { title: "供应商", dataIndex: "supplierName", width: 220 },
  { title: "应付金额（含税，元）", key: "amount", width: 200 },
  { title: "成本归属", key: "costTarget", width: 200 },
  {
    title: "已付金额（含税，元）",
    dataIndex: "paidAmount",
    customRender: ({ text }: { text: number }) => formatMoney(text),
    width: 190,
  },
  { title: "到期日", dataIndex: "dueDate", width: 120 },
  { title: "状态", key: "status", width: 160 },
  { title: "操作", key: "actions", width: 160, fixed: "right" },
];
const supplierColumns = [
  { title: "供应商", key: "name", width: 300 },
  { title: "联系人", dataIndex: "contactName", width: 120 },
  { title: "电话", dataIndex: "phone", width: 140 },
  { title: "账期", dataIndex: "settlementTerms", width: 180 },
  { title: "风险", key: "risk", width: 110 },
];
const costAllocationColumns = [
  { title: "来源单据", key: "source", width: 220 },
  { title: "成本归属", key: "costTarget", width: 260 },
  { title: "采购物料", dataIndex: "partName", width: 220 },
  { title: "归集金额（含税，元）", key: "amount", width: 190 },
  { title: "归集日期", dataIndex: "incurredDate", width: 130 },
];

const supplierRiskOptions = [
  { label: "正常", value: "NORMAL" },
  { label: "关注", value: "WATCHLIST" },
  { label: "停用", value: "BLOCKED" },
];
const costTypeOptions = [
  { label: "项目采购", value: "PROJECT" },
  { label: "部门采购", value: "DEPARTMENT" },
];
const costFilterOptions = [{ label: "全部", value: "ALL" }, ...costTypeOptions];
const supplierRules = {
  code: [{ required: true, message: "请输入供应商编码" }],
  name: [{ required: true, message: "请输入供应商名称" }],
  category: [{ required: true, message: "请选择供应商类别" }],
};
const requestRules = {
  requesterName: [{ required: true, message: "请输入申请人" }],
  partId: [{ required: true, message: "请选择关联物料" }],
  quantity: [{ required: true, message: "请输入数量" }],
  costType: [{ required: true, message: "请选择成本归属" }],
};
const approvalRules = {
  decision: [{ required: true, message: "请选择审批结论" }],
  approverName: [{ required: true, message: "请输入审批人" }],
  comment: [{ required: true, message: "请输入审批意见" }],
};
const orderRules = {
  requestId: [{ required: true, message: "请选择已审批采购申请" }],
  supplierId: [{ required: true, message: "请选择供应商" }],
  unitPrice: [{ required: true, message: "请输入含税单价" }],
  orderedQty: [{ required: true, message: "请输入本单采购数量" }],
  sourceReason: [{ required: true, message: "请填写寻源或直接采购依据" }],
};
const receiptRules = {
  quantity: [{ required: true, message: "请输入本次到货数量" }],
  receivedDate: [{ required: true, message: "请选择到货日期" }],
  payableDueDate: [{ required: true, message: "请选择应付到期日" }],
  deliveryNo: [{ required: true, message: "请输入送货单号" }],
  receiverName: [{ required: true, message: "请输入收货人" }],
};
const paymentRules = {};

const pendingApprovalCount = computed(
  () =>
    purchaseRequests.value.filter((item) => item.approvalStatus === "PENDING")
      .length,
);
const openOrderCount = computed(
  () => purchaseOrders.value.filter(canReceive).length,
);
const receiptAmount = computed(() =>
  goodsReceipts.value.reduce((sum, item) => sum + Number(item.amount || 0), 0),
);
const outstandingPayable = computed(() =>
  payables.value.reduce(
    (sum, item) => sum + Number(item.outstandingAmount || 0),
    0,
  ),
);
const projectCostAmount = computed(() =>
  costAllocations.value
    .filter((item) => item.costType === "PROJECT")
    .reduce((sum, item) => sum + Number(item.amount || 0), 0),
);
const departmentCostAmount = computed(() =>
  costAllocations.value
    .filter((item) => item.costType === "DEPARTMENT")
    .reduce((sum, item) => sum + Number(item.amount || 0), 0),
);
const filteredCostAllocations = computed(() =>
  costFilter.value === "ALL"
    ? costAllocations.value
    : costAllocations.value.filter(
        (item) => item.costType === costFilter.value,
      ),
);
const partOptions = computed(() =>
  parts.value.map((part) => ({
    label: `${part.name} (${part.code}) · 库存 ${formatQuantity(part.stockQty)}`,
    value: part.id,
  })),
);
const supplierOptions = computed(() =>
  suppliers.value
    .filter(
      (item) =>
        item.riskStatus !== "BLOCKED" && item.admissionStatus === "APPROVED",
    )
    .map((item) => ({
      label: `${item.name} (${item.code})${item.riskStatus === "WATCHLIST" ? " · 关注" : ""}`,
      value: item.id,
    })),
);
const supplierCategoryOptions = computed(() =>
  supplierCategories.value
    .filter((item) => item.enabled)
    .map((item) => ({ label: item.name, value: item.name })),
);
const projectOptions = computed(() =>
  costTargets.value.projects.map((item) => ({
    label: `${item.name} (${item.code})`,
    value: item.id,
  })),
);
const departmentOptions = computed(() =>
  costTargets.value.departments.map((item) => ({
    label: `${item.name} (${item.code})`,
    value: item.id,
  })),
);
const requestOptions = computed(() =>
  purchaseRequests.value
    .filter(
      (item) =>
        item.approvalStatus === "APPROVED" && item.status === "APPROVED",
    )
    .map((item) => ({
      label: `${item.code} · ${item.partName} · ${item.costTargetName}`,
      value: item.id,
    })),
);
const selectedOrderRequest = computed(
  () =>
    purchaseRequests.value.find((item) => item.id === orderForm.requestId) ||
    null,
);
const orderAmount = computed(
  () =>
    Number(orderForm.orderedQty || selectedOrderRequest.value?.quantity || 0) *
      Number(orderForm.unitPrice || 0) +
    Number(orderForm.freightAmount || 0),
);
const remainingQuantity = computed(() =>
  Math.max(
    0,
    Number(selectedOrder.value?.orderedQty || 0) -
      Number(selectedOrder.value?.receivedQty || 0),
  ),
);

onMounted(async () => {
  await loadData();
  if (route.query.createOrder === "1") {
    activeTab.value = "orders";
    openOrder();
    const requestId = String(route.query.requestId || "");
    if (
      requestId &&
      purchaseRequests.value.some((item) => item.id === requestId)
    ) {
      orderForm.requestId = requestId;
      syncOrderRequest(requestId);
    }
  }
});

async function loadData() {
  loading.value = true;
  errorMessage.value = "";
  try {
    const [
      supplierData,
      requestData,
      orderData,
      partData,
      receiptData,
      payableData,
      targetData,
      allocationData,
      inquiryData,
      categoryData,
      collabData,
    ] = await Promise.all([
      listSuppliers(),
      listPurchaseRequests(),
      listPurchaseOrders(),
      listProcurementMaterials(),
      listGoodsReceipts(),
      auth.can("procurement:payable:view")
        ? listProcurementPayables()
        : Promise.resolve([]),
      listProcurementCostTargets(),
      listProcurementCostAllocations(),
      listProcurementInquiries(),
      listSupplierCategories(),
      auth.can("procurement:view")
        ? getPortalCollaborationSummary().catch(() => null)
        : Promise.resolve(null),
    ]);
    suppliers.value = supplierData.content || supplierData;
    purchaseRequests.value = requestData.content || requestData;
    purchaseOrders.value = orderData.content || orderData;
    parts.value = partData;
    goodsReceipts.value = receiptData;
    payables.value = payableData;
    costTargets.value = targetData;
    costAllocations.value = allocationData;
    procurementInquiries.value = inquiryData;
    supplierCategories.value = categoryData;
    collab.value = collabData;
  } catch (error) {
    errorMessage.value =
      error instanceof Error ? errorText(error) : "采购数据加载失败";
  } finally {
    loading.value = false;
  }
}

const selectedRequestKeys = ref<string[]>([]);
function handleRequestFilter() {
  loadRequests();
}
function handleRequestPageChange() {
  loadRequests();
}

async function loadRequests() {
  try {
    const result = await listPurchaseRequests({ page: 0, size: 999 });
    purchaseRequests.value = result.content;
  } catch (e: unknown) {
    message.error(e instanceof Error ? errorText(e) : "加载采购申请失败");
  }
}
async function loadOrders() {
  try {
    const result = await listPurchaseOrders({ page: 0, size: 999 });
    purchaseOrders.value = result.content;
  } catch (e: unknown) {
    message.error(e instanceof Error ? errorText(e) : "加载采购订单失败");
  }
}

function openSupplier() {
  Object.assign(supplierForm, initialSupplierForm());
  supplierForm.category =
    supplierCategories.value.find((item) => item.enabled)?.name || "";
  supplierOpen.value = true;
}
function openEditRequest(record: PurchaseRequest) {
  editingRequestId.value = record.id;
  Object.assign(requestForm, {
    requesterName: record.requesterName,
    partId: record.partId as any,
    partName: record.partName,
    quantity: record.quantity,
    unitPrice: record.unitPrice || 0,
    taxRate: record.taxRate ?? 13,
    expectedDate: record.expectedDate,
    reason: record.reason || "",
    costType: record.costType,
    projectId: record.projectId as any,
    departmentId: record.departmentId as any,
  });
  requestOpen.value = true;
}

function openRequest() {
  editingRequestId.value = null;
  Object.assign(requestForm, initialRequestForm());
  requestOpen.value = true;
}
function openApproval(record: PurchaseRequest) {
  selectedRequest.value = record;
  Object.assign(approvalForm, initialApprovalForm());
  approvalOpen.value = true;
}
function openOrder() {
  if (!requestOptions.value.length) {
    message.warning("暂无已审批且未下单的采购申请");
    return;
  }
  Object.assign(orderForm, initialOrderForm());
  frameworkQuote.value = null;
  orderForm.contractStartDate = addDays(0);
  orderForm.contractEndDate = addDays(365);
  orderOpen.value = true;
}
async function openReceipt(record: PurchaseOrder) {
  selectedOrder.value = record;
  Object.assign(receiptForm, initialReceiptForm(), {
    quantity: Number(record.orderedQty) - Number(record.receivedQty),
  });
  try {
    const shipments = await listOrderShipments(record.id);
    const latest =
      shipments.find((item) => item.status === "PENDING") || shipments[0];
    if (latest) {
      receiptForm.deliveryNo = latest.deliveryNo || receiptForm.deliveryNo;
      receiptForm.carrier = latest.carrier || receiptForm.carrier;
    }
  } catch {
    // 供应商尚未回传发货信息时使用空值
  }
  receiptOpen.value = true;
}

function syncRequestPart(partId: string) {
  requestForm.partName =
    parts.value.find((item) => item.id === partId)?.name || "";
}
function changeCostType(value: string | number) {
  requestForm.costType = value as ProcurementCostType;
  requestForm.projectId = undefined;
  requestForm.departmentId = undefined;
  requestFormRef.value?.clearValidate(["projectId", "departmentId"]);
}
async function syncOrderRequest(requestId: string) {
  const request = purchaseRequests.value.find((item) => item.id === requestId);
  const part = parts.value.find((item) => item.id === request?.partId);
  const awardedInquiries = procurementInquiries.value.filter(
    (item) =>
      item.status === "AWARDED" &&
      (item.requestId === requestId || item.requestIds?.includes(requestId)),
  );
  const inquiry =
    awardedInquiries.length === 1 ? awardedInquiries[0] : undefined;
  const quote = inquiry?.quotes.find(
    (item) => item.id === inquiry.selectedQuoteId || item.selected,
  );
  const quoteLine = quote?.lines.find((item) => item.requestId === requestId);
  orderForm.inquiryId = inquiry?.id;
  orderForm.supplierId = quote?.supplierId || "";
  orderForm.expectedDeliveryDate = request?.expectedDate;
  orderForm.unitPrice =
    Number(quoteLine?.unitPrice || quote?.unitPrice || 0) > 0
      ? Number(quoteLine?.unitPrice || quote?.unitPrice)
      : Number(request?.unitPrice || 0) > 0
        ? Number(request?.unitPrice)
        : Number(part?.unitCost || 0) > 0
          ? Number(part?.unitCost)
          : 0.01;
  orderForm.taxRate =
    quoteLine?.taxRate ?? quote?.taxRate ?? request?.taxRate ?? 13;
  orderForm.orderedQty = request?.quantity || 1;
  orderForm.currency = quote?.currency || "CNY";
  orderForm.freightAmount = Number(quote?.freightAmount || 0);
  orderForm.sourceReason = inquiry
    ? `询价单 ${inquiry.code} 已定标${inquiry.selectionReason ? `：${inquiry.selectionReason}` : ""}`
    : "";
  await refreshFrameworkQuote();
  syncSupplierForOrder(orderForm.supplierId);
}

async function syncSupplierForOrder(supplierId?: string) {
  if (!supplierId) return;
  const supplier = suppliers.value.find((item) => item.id === supplierId);
  if (!orderForm.contractName && supplier?.name) {
    orderForm.contractName = `${supplier.name}采购合同`;
  }
  await refreshFrameworkQuote();
}

async function refreshFrameworkQuote() {
  const partId = selectedOrderRequest.value?.partId || "";
  const supplierId = orderForm.supplierId;
  frameworkQuote.value = null;
  orderForm.frameworkAgreementId = undefined;
  if (!supplierId || !partId) return;
  try {
    const quote = await quoteFrameworkAgreement(supplierId, partId);
    if (quote) {
      frameworkQuote.value = quote;
      orderForm.frameworkAgreementId = quote.agreementId;
      if (Number(quote.unitPrice) > 0) {
        orderForm.unitPrice = Number(quote.unitPrice);
      }
      orderForm.taxRate = Number(quote.taxRate ?? orderForm.taxRate ?? 13);
    }
  } catch {
    // 无有效框架协议时保持手工价格
  }
}

async function handleCreateSupplier() {
  try {
    await supplierFormRef.value?.validate();
  } catch {
    return;
  }
  savingSupplier.value = true;
  try {
    await createSupplier({ ...supplierForm });
    supplierOpen.value = false;
    message.success("供应商已新增并提交准入审批");
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? errorText(error) : "供应商新增失败");
  } finally {
    savingSupplier.value = false;
  }
}
async function handleSaveRequest() {
  try {
    await requestFormRef.value?.validate();
  } catch {
    return;
  }
  savingRequest.value = true;
  try {
    if (editingRequestId.value) {
      await updatePurchaseRequest(editingRequestId.value, { ...requestForm });
      message.success("采购申请已更新");
    } else {
      await createPurchaseRequest({ ...requestForm });
      message.success("采购申请已提交审批");
    }
    requestOpen.value = false;
    editingRequestId.value = null;
    await loadRequests();
  } catch (error) {
    if (
      !showBudgetOverrunPrompt(
        error,
        router,
        requestForm.costType === "PROJECT" ? requestForm.projectId : undefined,
      )
    ) {
      message.error(getErrorMessage(error));
    }
  } finally {
    savingRequest.value = false;
  }
}
async function handleApproval() {
  if (!selectedRequest.value) return;
  try {
    await approvalFormRef.value?.validate();
  } catch {
    return;
  }
  savingApproval.value = true;
  try {
    await processPurchaseRequestApproval(selectedRequest.value.id, {
      ...approvalForm,
    });
    approvalOpen.value = false;
    message.success(
      approvalForm.decision === "APPROVED"
        ? "采购申请已审批通过"
        : "采购申请已驳回",
    );
    await loadRequests();
  } catch (error) {
    message.error(error instanceof Error ? errorText(error) : "审批处理失败");
  } finally {
    savingApproval.value = false;
  }
}
async function handleSubmitOrder(record: PurchaseOrder) {
  try {
    await submitPurchaseOrder(record.id);
    message.success("采购订单已提交审批");
    await loadOrders();
  } catch (error) {
    message.error(error instanceof Error ? errorText(error) : "提交失败");
  }
}

async function handleApproveOrder(record: PurchaseOrder) {
  try {
    await approvePurchaseOrder(record.id, {
      decision: "APPROVED",
      approverName: auth.user?.displayName || "审批人",
      comment: "同意采购订单",
    });
    message.success("采购订单审批通过");
    await loadOrders();
  } catch (error) {
    message.error(error instanceof Error ? errorText(error) : "审批失败");
  }
}

function handleCancelOrder(record: PurchaseOrder) {
  Modal.confirm({
    title: "确认取消订单",
    content: `确定要取消订单 ${record.code} 吗？此操作不可撤销。`,
    okText: "确认取消",
    okType: "danger",
    cancelText: "暂不取消",
    onOk: async () => {
      try {
        await cancelPurchaseOrder(record.id);
        message.success("采购订单已取消");
        await loadOrders();
      } catch (error) {
        message.error(error instanceof Error ? errorText(error) : "取消失败");
      }
    },
  });
}

async function handleCreateOrder() {
  try {
    await orderFormRef.value?.validate();
  } catch {
    return;
  }
  savingOrder.value = true;
  try {
    await createPurchaseOrder({
      ...orderForm,
      generateContract: true,
    });
    orderOpen.value = false;
    activeTab.value = "orders";
    message.success("采购订单已创建");
    await loadOrders();
  } catch (error) {
    message.error(
      error instanceof Error ? errorText(error) : "采购订单新增失败",
    );
  } finally {
    savingOrder.value = false;
  }
}
async function handleReceive() {
  if (!selectedOrder.value) return;
  try {
    await receiptFormRef.value?.validate();
  } catch {
    return;
  }
  savingReceipt.value = true;
  try {
    await registerPurchaseArrival(selectedOrder.value.id, {
      ...receiptForm,
      clientRequestId: `arrival-${selectedOrder.value.id}-${Date.now()}`,
    });
    receiptOpen.value = false;
    message.success(
      "到货已登记，请在到货入库页面完成质检；合格后才入库并生成应付",
    );
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? errorText(error) : "到货入库失败");
  } finally {
    savingReceipt.value = false;
  }
}

function openPayment(record: ProcurementPayable) {
  paymentTarget.value = record;
  Object.assign(paymentForm, {
    paymentNote: "",
    splits: [
      {
        amount: Number(record.outstandingAmount),
        paidDate: addDays(0),
        paymentMethod: "BANK_TRANSFER",
        bankReference: "",
      },
    ],
  });
  paymentReceiptFile.value = undefined;
  paymentOpen.value = true;
}

function handleReceiptFile(file: File) {
  paymentReceiptFile.value = file;
  return false;
}

async function handleRecordPayment() {
  if (!paymentTarget.value) return;
  try {
    await paymentFormRef.value?.validate();
  } catch {
    return;
  }
  if (paymentTotal.value <= 0) {
    message.error("请填写大于零的付款金额");
    return;
  }
  if (
    paymentForm.splits.some(
      (split) =>
        Number(split.amount || 0) <= 0 ||
        !split.bankReference.trim() ||
        !split.paidDate,
    )
  ) {
    message.error("请完整填写每笔拆分的金额、付款日期与流水号");
    return;
  }
  if (paymentTotal.value > Number(paymentTarget.value.outstandingAmount)) {
    message.error("拆分合计不能超过待付金额");
    return;
  }
  savingPayment.value = true;
  try {
    await recordPayablePayment(
      paymentTarget.value.id,
      {
        payments: paymentForm.splits,
        paymentNote: paymentForm.paymentNote.trim() || undefined,
      },
      paymentReceiptFile.value,
    );
    paymentOpen.value = false;
    message.success("付款已登记，供应商门户可查看付款进度与回单");
    await loadData();
  } catch (error) {
    message.error(error instanceof Error ? errorText(error) : "付款登记失败");
  } finally {
    savingPayment.value = false;
  }
}

function downloadReceipt(record: ProcurementPayable) {
  downloadPaymentReceipt(record);
}

function initialSupplierForm(): CreateSupplierPayload {
  return {
    code: "",
    name: "",
    category: "",
    contactName: "",
    phone: "",
    settlementTerms: "",
    riskStatus: "NORMAL",
  };
}
function initialRequestForm(): CreatePurchaseRequestPayload {
  return {
    code: "",
    requesterName: auth.user?.displayName || "",
    partId: undefined,
    partName: "",
    quantity: 1,
    unitPrice: 0,
    taxRate: 13,
    expectedDate: addDays(7),
    reason: "",
    costType: "DEPARTMENT",
    projectId: undefined,
    departmentId: undefined,
  };
}
function initialApprovalForm(): ApprovalForm {
  return {
    decision: "APPROVED",
    comment: "同意采购",
    approverName: auth.user?.displayName || "",
  };
}
function initialOrderForm(): CreatePurchaseOrderPayload {
  return {
    code: "",
    supplierId: "",
    requestId: "",
    unitPrice: 0.01,
    taxRate: 13,
    expectedDeliveryDate: undefined,
    orderedQty: 1,
    currency: "CNY",
    freightAmount: 0,
    sourceReason: "",
    generateContract: true,
    contractNo: undefined,
    contractName: "",
    paymentTerms: "",
    contractStartDate: undefined,
    contractEndDate: undefined,
    frameworkAgreementId: undefined,
  };
}
function initialReceiptForm(): ReceiptForm {
  return {
    quantity: 1,
    receivedDate: addDays(0),
    deliveryNo: "",
    carrier: "",
    receiverName: auth.user?.displayName || "",
    payableDueDate: addDays(30),
  };
}
function addDays(days: number) {
  const date = new Date();
  date.setDate(date.getDate() + days);
  return toLocalDateString(date);
}

function canReceive(order: PurchaseOrder) {
  return order.status === "ORDERED" || order.status === "PARTIAL_RECEIVED";
}
function receivedPercent(order: PurchaseOrder) {
  return order.orderedQty > 0
    ? Math.min(
        100,
        Math.round(
          (Number(order.receivedQty) / Number(order.orderedQty)) * 100,
        ),
      )
    : 0;
}
function isOverdue(item: ProcurementPayable) {
  return (
    item.status !== "PAID" &&
    item.status !== "CANCELLED" &&
    item.dueDate < addDays(0)
  );
}
function moneyFormatter({ value }: { value: number | string }) {
  return formatMoney(Number(value));
}
function formatMoney(value: number) {
  return new Intl.NumberFormat("zh-CN", {
    style: "currency",
    currency: "CNY",
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  }).format(value || 0);
}
function formatQuantity(value: number) {
  return new Intl.NumberFormat("zh-CN", { maximumFractionDigits: 2 }).format(
    value || 0,
  );
}
function formatTaxRate(value?: number) {
  return `${Number(value ?? 13)
    .toFixed(2)
    .replace(/\.?0+$/, "")}%`;
}
function supplierRiskLabel(status: SupplierRiskStatus) {
  return (
    supplierRiskOptions.find((item) => item.value === status)?.label || status
  );
}
function supplierRiskColor(status: SupplierRiskStatus) {
  return (
    { NORMAL: "green", WATCHLIST: "orange", BLOCKED: "red" } as Record<
      SupplierRiskStatus,
      string
    >
  )[status];
}
function costTypeLabel(type: ProcurementCostType) {
  return type === "PROJECT" ? "项目采购" : "部门采购";
}
function costTypeColor(type: ProcurementCostType) {
  return type === "PROJECT" ? "blue" : "cyan";
}
function requestLabel(status: PurchaseRequestStatus) {
  return (
    {
      DRAFT: "草稿",
      SUBMITTED: "已提交",
      APPROVED: "已审批",
      ORDERED: "已下单",
      RECEIVED: "已到货",
      CANCELLED: "已取消",
    } as Record<PurchaseRequestStatus, string>
  )[status];
}
function requestColor(status: PurchaseRequestStatus) {
  return (
    {
      DRAFT: "default",
      SUBMITTED: "blue",
      APPROVED: "green",
      ORDERED: "purple",
      RECEIVED: "cyan",
      CANCELLED: "red",
    } as Record<PurchaseRequestStatus, string>
  )[status];
}
function approvalLabel(status: ApprovalStatus) {
  return (
    { PENDING: "待审批", APPROVED: "审批通过", REJECTED: "已驳回" } as Record<
      ApprovalStatus,
      string
    >
  )[status];
}
function approvalColor(status: ApprovalStatus) {
  return (
    { PENDING: "orange", APPROVED: "green", REJECTED: "red" } as Record<
      ApprovalStatus,
      string
    >
  )[status];
}
function orderLabel(status: PurchaseOrderStatus) {
  return (
    {
      DRAFT: "草稿",
      ORDERED: "已下单",
      PARTIAL_RECEIVED: "部分到货",
      RECEIVED: "已到货",
      CLOSED: "已关闭",
      CANCELLED: "已取消",
    } as Record<PurchaseOrderStatus, string>
  )[status];
}
function orderColor(status: PurchaseOrderStatus) {
  return (
    {
      DRAFT: "default",
      ORDERED: "blue",
      PARTIAL_RECEIVED: "orange",
      RECEIVED: "green",
      CLOSED: "default",
      CANCELLED: "red",
    } as Record<PurchaseOrderStatus, string>
  )[status];
}
function payableLabel(status: PayableStatus) {
  return (
    {
      PENDING: "待付款",
      PARTIAL_PAID: "部分付款",
      PAID: "已付款",
      CANCELLED: "已取消",
    } as Record<PayableStatus, string>
  )[status];
}
function payableColor(status: PayableStatus) {
  return (
    {
      PENDING: "orange",
      PARTIAL_PAID: "blue",
      PAID: "green",
      CANCELLED: "default",
    } as Record<PayableStatus, string>
  )[status];
}

function handleOrderFilter() {}
function handleOrderPageChange() {}
</script>

<style scoped>
.portal-collab-bar {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  margin-bottom: 16px;
  border: 1px solid #d9d9d9;
  border-radius: 8px;
  background: #fafafa;
}
.portal-collab-bar.is-empty {
  display: none;
}
.portal-collab-title {
  color: #595959;
  font-weight: 600;
  margin-right: 4px;
}
.collab-tag {
  cursor: pointer;
  user-select: none;
}
.collab-tag:hover {
  filter: brightness(0.92);
}

.split-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.collab-empty {
  color: #8c8c8c;
  font-size: 13px;
}
</style>
