<template>
  <ContentWrap>
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="110px"
      v-loading="formLoading"
      :disabled="orderLocked"
    >
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="订单单号" prop="no">
            <el-input disabled v-model="formData.no" placeholder="保存时自动生成" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="订单时间" prop="orderTime">
            <el-date-picker
              v-model="formData.orderTime"
              type="date"
              value-format="x"
              placeholder="选择订单时间"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="客户" prop="customerId">
            <el-select
              v-model="formData.customerId"
              clearable
              filterable
              placeholder="请选择客户"
              class="!w-1/1"
            >
              <el-option
                v-for="item in customerList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="业务模式" prop="businessMode">
            <el-select v-model="formData.businessMode" class="!w-1/1" :disabled="!!formData.id">
              <el-option
                v-for="dict in getIntDictOptions(DICT_TYPE.ERP_BUSINESS_MODE)"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="销售人员" prop="saleUserId">
            <el-select
              v-model="formData.saleUserId"
              clearable
              filterable
              placeholder="请选择销售人员"
              class="!w-1/1"
            >
              <el-option
                v-for="item in userList"
                :key="item.id"
                :label="item.nickname"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="结算账户" prop="accountId" :required="isDropship">
            <el-select
              v-model="formData.accountId"
              clearable
              filterable
              placeholder="请选择结算账户"
              class="!w-1/1"
            >
              <el-option
                v-for="item in accountList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="付款条款" prop="paymentTerm">
            <el-select v-model="formData.paymentTerm" clearable class="!w-1/1">
              <el-option
                v-for="dict in getIntDictOptions(DICT_TYPE.ERP_PAYMENT_TERM_TYPE)"
                :key="dict.value"
                :label="dict.label"
                :value="dict.value"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="定金比例(%)" prop="depositRatio">
            <el-input-number
              v-model="formData.depositRatio"
              controls-position="right"
              :min="0"
              :max="100"
              :precision="2"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="定金金额" prop="depositPrice">
            <el-input-number
              v-model="formData.depositPrice"
              controls-position="right"
              :min="0"
              :precision="2"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="定金到期" prop="depositDueDate">
            <el-date-picker
              v-model="formData.depositDueDate"
              type="date"
              value-format="x"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="尾款到期" prop="balanceDueDate">
            <el-date-picker
              v-model="formData.balanceDueDate"
              type="date"
              value-format="x"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="已收 / 未收">
            <el-input
              disabled
              :model-value="
                (formData.totalReceiptPrice ?? 0) + ' / ' + (formData.unpaidPrice ?? formData.totalPrice ?? 0)
              "
            />
          </el-form-item>
        </el-col>
        <el-col :span="16">
          <el-form-item label="备注" prop="remark">
            <el-input type="textarea" v-model="formData.remark" :rows="1" placeholder="请输入备注" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="附件" prop="fileUrl">
            <UploadFile :is-show-tip="false" v-model="formData.fileUrl" :limit="1" :disabled="orderLocked" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <ContentWrap>
      <el-tabs v-model="subTabsName" class="-mt-15px -mb-10px">
        <el-tab-pane label="订单产品清单" name="item">
          <SaleOrderItemForm
            ref="itemFormRef"
            :items="formData.items"
            :disabled="orderLocked"
            :dropship="isDropship"
            @import="openImportForm"
          />
        </el-tab-pane>
        <el-tab-pane label="跟单节点" name="milestone" v-if="formData.id && isDropship">
          <el-alert
            v-if="!milestoneEditable"
            class="mb-10px"
            type="info"
            show-icon
            :closable="false"
            title="订单尚未审批，跟单节点只读。审批通过后会自动生成节点，届时才能填写计划时间、实际时间和备注。"
          />
          <el-table v-if="milestones.length > 0" :data="milestones" size="small">
            <el-table-column label="节点" min-width="90">
              <template #default="{ row }">
                <dict-tag :type="DICT_TYPE.ERP_ORDER_MILESTONE_NODE" :value="row.nodeCode" />
              </template>
            </el-table-column>
            <el-table-column label="计划时间" min-width="180">
              <template #default="{ row }">
                <el-date-picker
                  v-model="row.planTime"
                  type="datetime"
                  value-format="x"
                  class="!w-1/1"
                  :disabled="!milestoneEditable"
                />
              </template>
            </el-table-column>
            <el-table-column label="实际时间" min-width="180">
              <template #default="{ row }">
                <el-date-picker
                  v-model="row.actualTime"
                  type="datetime"
                  value-format="x"
                  class="!w-1/1"
                  :disabled="!milestoneEditable"
                />
              </template>
            </el-table-column>
            <el-table-column label="备注" min-width="160">
              <template #default="{ row }">
                <el-input v-model="row.remark" :disabled="!milestoneEditable" />
              </template>
            </el-table-column>
            <el-table-column label="逾期" width="80">
              <template #default="{ row }">
                <el-tag v-if="row.overdue" type="danger">逾期</el-tag>
              </template>
            </el-table-column>
          </el-table>
          <div class="mt-10px" v-if="milestoneEditable">
            <el-button type="primary" :loading="milestoneSaving" @click="saveMilestones">
              保存节点
            </el-button>
          </div>
        </el-tab-pane>
      </el-tabs>
    </ContentWrap>
    <el-form :disabled="orderLocked" label-width="110px">
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="优惠率（%）" prop="discountPercent">
            <el-input-number
              v-model="formData.discountPercent"
              controls-position="right"
              :min="0"
              :precision="2"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="优惠金额">
            <el-input disabled v-model="formData.discountPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="优惠后金额">
            <el-input disabled v-model="formData.totalPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <div class="mt-10px">
      <el-button @click="goBack">返 回</el-button>
      <el-button type="primary" :disabled="formLoading" v-if="!orderLocked" @click="submitForm">保 存</el-button>
      <el-button
        type="success"
        v-if="formData.id && formData.status === 10"
        v-hasPermi="['erp:sale-order:update-status']"
        @click="handleUpdateStatus(20)"
      >
        审 批
      </el-button>
      <el-button
        type="danger"
        v-if="formData.id && formData.status === 20"
        v-hasPermi="['erp:sale-order:update-status']"
        @click="handleUpdateStatus(10)"
      >
        反审批
      </el-button>
      <el-button
        type="warning"
        v-if="formData.id && formData.status === 20 && isDropship && !formData.dropshipPosted"
        v-hasPermi="['erp:sale-order:update']"
        @click="handleCreatePurchase"
      >
        生成采购订单
      </el-button>
      <el-button
        type="primary"
        v-if="formData.id && formData.status === 20 && isDropship && !formData.dropshipPosted"
        v-hasPermi="['erp:sale-order:update-status']"
        @click="handlePost"
      >
        直发过账
      </el-button>
      <el-button
        type="danger"
        v-if="formData.id && formData.dropshipPosted"
        v-hasPermi="['erp:sale-order:update-status']"
        @click="handleUnpost"
      >
        撤销过账
      </el-button>
    </div>
  </ContentWrap>
  <ExcelImportForm
    ref="importFormRef"
    action="/erp/sale-order"
    title="销售订单明细导入"
    businessName="明细"
    templateFileName="销售订单明细导入模板.xls"
    mode="rows"
    :show-update-support="false"
    @success="handleImportItems"
  />
</template>
<script setup lang="ts">
import { SaleOrderApi, SaleOrderItemVO, SaleOrderVO } from '@/api/erp/sale/order'
import SaleOrderItemForm from './components/SaleOrderItemForm.vue'
import { CustomerApi, CustomerVO } from '@/api/erp/sale/customer'
import { AccountApi, AccountVO } from '@/api/erp/finance/account'
import { erpPriceInputFormatter, erpPriceMultiply } from '@/utils'
import { DICT_TYPE, getIntDictOptions } from '@/utils/dict'
import { checkPermi } from '@/utils/permission'
import * as UserApi from '@/api/system/user'

defineOptions({ name: 'ErpSaleOrderForm' })

const { t } = useI18n()
const message = useMessage()
const route = useRoute()
const router = useRouter()

const formLoading = ref(false)
const formType = computed(() => (route.query.type as string) || 'create')
const formData = ref<SaleOrderVO>(emptyForm())
const isDropship = computed(() => formData.value.businessMode === 20)
/** 已审批或详情：锁定客户、明细、金额等业务字段，跟单节点单独控制 */
const orderLocked = computed(() => formType.value === 'detail' || formData.value.status === 20)
const milestoneEditable = computed(
  () => isDropship.value && formData.value.status === 20 && checkPermi(['erp:sale-order:update'])
)
const milestoneSaving = ref(false)
const formRules = computed(() => ({
  customerId: [{ required: true, message: '客户不能为空', trigger: 'blur' }],
  orderTime: [{ required: true, message: '订单时间不能为空', trigger: 'blur' }],
  accountId: isDropship.value
    ? [{ required: true, message: '结算账户必填', trigger: 'change' }]
    : []
}))
const formRef = ref()
const customerList = ref<CustomerVO[]>([])
const accountList = ref<AccountVO[]>([])
const userList = ref<UserApi.UserVO[]>([])
const subTabsName = ref('item')
const itemFormRef = ref()
const importFormRef = ref()
const milestones = ref<any[]>([])

watch(
  () => formData.value,
  (val) => {
    if (!val) {
      return
    }
    const totalPrice = val.items.reduce((prev, curr) => prev + (curr.totalPrice || 0), 0)
    const discountPrice =
      val.discountPercent != null ? (erpPriceMultiply(totalPrice, val.discountPercent / 100.0) ?? 0) : 0
    formData.value.discountPrice = discountPrice
    formData.value.totalPrice = totalPrice - discountPrice
  },
  { deep: true }
)

const openImportForm = () => {
  importFormRef.value.open()
}
const handleImportItems = (rows: any[]) => {
  const validItems = (formData.value.items || []).filter((item) => item.productId)
  formData.value.items = [...validItems, ...rows]
}

const goBack = () => {
  router.push({ path: '/erp/sale/order' })
}

const submitForm = async () => {
  await formRef.value.validate()
  await itemFormRef.value.validate()
  formLoading.value = true
  try {
    const data = formData.value as unknown as SaleOrderVO
    if (formType.value === 'create') {
      const id = await SaleOrderApi.createSaleOrder(data)
      message.success(t('common.createSuccess'))
      await router.replace({ path: '/erp/sale/order/form', query: { type: 'update', id } })
    } else {
      await SaleOrderApi.updateSaleOrder(data)
      message.success(t('common.updateSuccess'))
      await loadDetail(formData.value.id!)
    }
  } finally {
    formLoading.value = false
  }
}

const handleUpdateStatus = async (status: number) => {
  await message.confirm(`确定${status === 20 ? '审批' : '反审批'}该订单吗？`)
  await SaleOrderApi.updateSaleOrderStatus(formData.value.id!, status)
  message.success(`${status === 20 ? '审批' : '反审批'}成功`)
  await loadDetail(formData.value.id!)
}

const handleCreatePurchase = async () => {
  await message.confirm('按行工厂拆单生成直发采购订单？')
  await SaleOrderApi.createPurchaseOrders(formData.value.id!)
  message.success('已生成采购订单')
}

const handlePost = async () => {
  await message.confirm('将在同一事务内生成并审核采购入库 + 销售出库，直发仓结存净变化为 0。确定过账？')
  await SaleOrderApi.dropshipPost(formData.value.id!)
  message.success('直发过账成功')
  await loadDetail(formData.value.id!)
}

const handleUnpost = async () => {
  await message.confirm('将反审并删除本单直发入库/出库。确定撤销？')
  await SaleOrderApi.dropshipUnpost(formData.value.id!)
  message.success('已撤销过账')
  await loadDetail(formData.value.id!)
}

const saveMilestones = async () => {
  milestoneSaving.value = true
  try {
    await SaleOrderApi.updateMilestoneBatch(
      milestones.value.map((row) => ({
        id: row.id,
        planTime: row.planTime,
        actualTime: row.actualTime,
        remark: row.remark
      }))
    )
    message.success('节点已保存')
    await loadMilestones(formData.value.id!)
  } finally {
    milestoneSaving.value = false
  }
}

const loadMilestones = async (id: number) => {
  milestones.value = await SaleOrderApi.getMilestoneList(id)
}

const loadDetail = async (id: number) => {
  formLoading.value = true
  try {
    formData.value = await SaleOrderApi.getSaleOrder(id)
    if (isDropship.value) {
      await loadMilestones(id)
    }
  } finally {
    formLoading.value = false
  }
}

function emptyForm(): SaleOrderVO {
  return {
    id: undefined as number | undefined,
    customerId: undefined as number | undefined,
    accountId: undefined as number | undefined,
    saleUserId: undefined as number | undefined,
    orderTime: undefined,
    remark: undefined as string | undefined,
    fileUrl: '',
    discountPercent: 0,
    discountPrice: 0,
    totalPrice: 0,
    depositPrice: 0,
    businessMode: 20,
    paymentTerm: 10,
    depositRatio: 30,
    items: [] as SaleOrderItemVO[],
    no: undefined
  }
}

onMounted(async () => {
  customerList.value = await CustomerApi.getCustomerSimpleList()
  userList.value = await UserApi.getSimpleUserList()
  accountList.value = await AccountApi.getAccountSimpleList()
  if (route.query.tab === 'milestone') {
    subTabsName.value = 'milestone'
  }
  const id = route.query.id ? Number(route.query.id) : undefined
  if (id) {
    await loadDetail(id)
  } else {
    formData.value = emptyForm()
    const defaultAccount = accountList.value.find((item) => item.defaultStatus)
    if (defaultAccount) {
      formData.value.accountId = defaultAccount.id
    }
  }
})
</script>
