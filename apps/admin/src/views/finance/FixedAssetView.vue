<template>
  <div class="page-stack">
    <a-card>
      <template #title>固定资产</template>
      <template #extra>
        <a-space>
          <a-button type="primary" @click="openCreate">新建资产</a-button>
          <a-button @click="openDepreciation">计提折旧</a-button>
          <a-button :loading="loading" @click="loadData">
            <template #icon><ReloadOutlined /></template>刷新</a-button
          >
        </a-space>
      </template>
      <a-table
        :columns="columns"
        :data-source="assets"
        :loading="loading"
        :pagination="{ pageSize: 10 }"
        :row-key="(r: FixedAsset) => r.id"
        size="small"
      >
        <template #bodyCell="{ column, record }">
          <template v-if="column.key === 'actions'">
            <a-space>
              <a-button size="small" @click="openTransfer(record)"
                >调拨</a-button
              >
              <a-button size="small" danger @click="openDispose(record)"
                >报废</a-button
              >
            </a-space>
          </template>
        </template>
      </a-table>
    </a-card>

    <a-modal
      v-model:open="createOpen"
      title="新建固定资产"
      :confirm-loading="submitting"
      @ok="submitCreate"
    >
      <a-form layout="vertical">
        <a-form-item label="名称" required
          ><a-input v-model:value="createForm.name"
        /></a-form-item>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="类别"
              ><a-input v-model:value="createForm.category"
            /></a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="取得日期">
              <a-date-picker
                v-model:value="createForm.acquisitionDate"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="原值" required>
              <a-input-number
                v-model:value="createForm.originalValue"
                :min="0"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="残值" required>
              <a-input-number
                v-model:value="createForm.residualValue"
                :min="0"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
        </a-row>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="使用月数" required>
              <a-input-number
                v-model:value="createForm.usefulLifeMonths"
                :min="1"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="存放地点"
              ><a-input v-model:value="createForm.location"
            /></a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="保管人"
          ><a-input v-model:value="createForm.custodian"
        /></a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="depreciationOpen"
      title="计提折旧"
      :confirm-loading="submitting"
      @ok="submitDepreciation"
    >
      <a-form layout="vertical">
        <a-form-item label="期间（YYYY-MM）" required>
          <a-input v-model:value="depreciationPeriod" placeholder="2026-12" />
        </a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="transferOpen"
      title="资产调拨"
      :confirm-loading="submitting"
      @ok="submitTransfer"
    >
      <a-form layout="vertical">
        <a-form-item label="资产"
          ><a-input :value="currentAsset?.name" disabled
        /></a-form-item>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="调入地点"
              ><a-input v-model:value="transferForm.toLocation"
            /></a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="调入保管人"
              ><a-input v-model:value="transferForm.toCustodian"
            /></a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="调拨日期" required>
          <a-date-picker
            v-model:value="transferForm.transferDate"
            value-format="YYYY-MM-DD"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="备注"
          ><a-input v-model:value="transferForm.remark"
        /></a-form-item>
      </a-form>
    </a-modal>

    <a-modal
      v-model:open="disposeOpen"
      title="资产报废"
      :confirm-loading="submitting"
      @ok="submitDispose"
    >
      <a-form layout="vertical">
        <a-form-item label="资产"
          ><a-input :value="currentAsset?.name" disabled
        /></a-form-item>
        <a-row :gutter="12">
          <a-col :span="12">
            <a-form-item label="报废日期" required>
              <a-date-picker
                v-model:value="disposeForm.disposalDate"
                value-format="YYYY-MM-DD"
                style="width: 100%"
              />
            </a-form-item>
          </a-col>
          <a-col :span="12">
            <a-form-item label="处置方式"
              ><a-input
                v-model:value="disposeForm.method"
                placeholder="出售/报废"
            /></a-form-item>
          </a-col>
        </a-row>
        <a-form-item label="处置收入">
          <a-input-number
            v-model:value="disposeForm.proceeds"
            :min="0"
            style="width: 100%"
          />
        </a-form-item>
        <a-form-item label="备注"
          ><a-input v-model:value="disposeForm.remark"
        /></a-form-item>
      </a-form>
    </a-modal>
  </div>
</template>

<script setup lang="ts">
import { onMounted, reactive, ref } from "vue";
import { message } from "ant-design-vue";
import ReloadOutlined from "@ant-design/icons-vue/ReloadOutlined";
import {
  listFixedAssets,
  createFixedAsset,
  runDepreciation,
  transferFixedAsset,
  disposeFixedAsset,
  type FixedAsset,
} from "@/api/extensions";
import { errorText } from "@/utils/error";

const loading = ref(false);
const submitting = ref(false);
const assets = ref<FixedAsset[]>([]);
const createOpen = ref(false);
const depreciationOpen = ref(false);
const transferOpen = ref(false);
const disposeOpen = ref(false);
const currentAsset = ref<FixedAsset | null>(null);
const depreciationPeriod = ref(new Date().toISOString().slice(0, 7));

const createForm = reactive({
  name: "",
  category: "",
  acquisitionDate: new Date().toISOString().slice(0, 10),
  originalValue: 0,
  residualValue: 0,
  usefulLifeMonths: 60,
  location: "",
  custodian: "",
});
const transferForm = reactive({
  toLocation: "",
  toCustodian: "",
  transferDate: new Date().toISOString().slice(0, 10),
  remark: "",
});
const disposeForm = reactive({
  disposalDate: new Date().toISOString().slice(0, 10),
  method: "报废",
  proceeds: 0,
  remark: "",
});

const columns = [
  { title: "编码", dataIndex: "code", width: 150 },
  { title: "名称", dataIndex: "name", width: 160 },
  { title: "类别", dataIndex: "category", width: 110 },
  { title: "原值", dataIndex: "originalValue", width: 110 },
  { title: "累计折旧", dataIndex: "accumulatedDepreciation", width: 110 },
  { title: "净值", dataIndex: "netValue", width: 110 },
  { title: "状态", dataIndex: "status", width: 100 },
  { title: "存放地点", dataIndex: "location", width: 120 },
  { title: "操作", key: "actions", width: 140 },
];

onMounted(loadData);
async function loadData() {
  loading.value = true;
  try {
    assets.value = await listFixedAssets();
  } catch (e) {
    message.error(errorText(e, "加载失败"));
  } finally {
    loading.value = false;
  }
}

function openCreate() {
  Object.assign(createForm, {
    name: "",
    category: "",
    acquisitionDate: new Date().toISOString().slice(0, 10),
    originalValue: 0,
    residualValue: 0,
    usefulLifeMonths: 60,
    location: "",
    custodian: "",
  });
  createOpen.value = true;
}

async function submitCreate() {
  if (!createForm.name) return message.warning("请填写资产名称");
  submitting.value = true;
  try {
    await createFixedAsset({
      ...createForm,
      category: createForm.category || undefined,
    });
    message.success("资产已建卡");
    createOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "建卡失败"));
  } finally {
    submitting.value = false;
  }
}

function openDepreciation() {
  depreciationPeriod.value = new Date().toISOString().slice(0, 7);
  depreciationOpen.value = true;
}

async function submitDepreciation() {
  if (!/^\d{4}-\d{2}$/.test(depreciationPeriod.value))
    return message.warning("期间格式应为 YYYY-MM");
  submitting.value = true;
  try {
    const result = await runDepreciation(depreciationPeriod.value);
    message.success(`已计提 ${result.totalAmount ?? 0} 元`);
    depreciationOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "计提失败"));
  } finally {
    submitting.value = false;
  }
}

function openTransfer(asset: FixedAsset) {
  currentAsset.value = asset;
  Object.assign(transferForm, {
    toLocation: asset.location || "",
    toCustodian: asset.custodian || "",
    transferDate: new Date().toISOString().slice(0, 10),
    remark: "",
  });
  transferOpen.value = true;
}

async function submitTransfer() {
  if (!currentAsset.value) return;
  submitting.value = true;
  try {
    await transferFixedAsset({
      assetId: currentAsset.value.id,
      ...transferForm,
    });
    message.success("调拨完成");
    transferOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "调拨失败"));
  } finally {
    submitting.value = false;
  }
}

function openDispose(asset: FixedAsset) {
  currentAsset.value = asset;
  Object.assign(disposeForm, {
    disposalDate: new Date().toISOString().slice(0, 10),
    method: "报废",
    proceeds: 0,
    remark: "",
  });
  disposeOpen.value = true;
}

async function submitDispose() {
  if (!currentAsset.value) return;
  submitting.value = true;
  try {
    await disposeFixedAsset({ assetId: currentAsset.value.id, ...disposeForm });
    message.success("报废已过账");
    disposeOpen.value = false;
    await loadData();
  } catch (e) {
    message.error(errorText(e, "报废失败"));
  } finally {
    submitting.value = false;
  }
}
</script>
