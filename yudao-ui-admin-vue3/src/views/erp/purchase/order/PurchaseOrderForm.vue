<template>
  <ContentWrap>
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      v-loading="formLoading"
      :disabled="disabled"
    >
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="订单单号" prop="no">
            <el-input disabled v-model="formData.no" placeholder="保存时自动生成" />
            <el-tag v-if="formData.factoryDirect" type="success" class="ml-8px">工厂直发</el-tag>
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
          <el-form-item label="供应商" prop="supplierId">
            <el-select
              v-model="formData.supplierId"
              clearable
              filterable
              placeholder="请选择供应商"
              class="!w-1/1"
              @change="onChangeSupplier"
            >
              <el-option
                v-for="item in supplierList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </el-col>
        <el-col :span="16">
          <el-form-item label="备注" prop="remark">
            <el-input
              type="textarea"
              v-model="formData.remark"
              :rows="1"
              placeholder="请输入备注"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="附件" prop="fileUrl">
            <UploadFile :is-show-tip="false" v-model="formData.fileUrl" :limit="1" />
          </el-form-item>
        </el-col>
      </el-row>
      <!-- 子表的表单 -->
      <ContentWrap>
        <el-tabs v-model="subTabsName" class="-mt-15px -mb-10px">
          <el-tab-pane label="订单产品清单" name="item">
            <PurchaseOrderItemForm
              ref="itemFormRef"
              :items="formData.items"
              :supplier-id="formData.supplierId"
              :disabled="disabled"
              :factory-direct="formData.factoryDirect"
              :dropship-locked="formData.dropshipLocked"
              @import="openImportForm"
            />
          </el-tab-pane>
        </el-tabs>
      </ContentWrap>
      <el-row :gutter="20">
        <el-col :span="8">
          <el-form-item label="优惠率（%）" prop="discountPercent">
            <el-input-number
              v-model="formData.discountPercent"
              controls-position="right"
              :min="0"
              :precision="2"
              placeholder="请输入优惠率"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="付款优惠" prop="discountPrice">
            <el-input
              disabled
              v-model="formData.discountPrice"
              :formatter="erpPriceInputFormatter"
            />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="优惠后金额">
            <el-input disabled v-model="formData.totalPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="结算账户" prop="accountId">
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
          <el-form-item label="支付订金" prop="depositPrice">
            <el-input-number
              v-model="formData.depositPrice"
              controls-position="right"
              :min="0"
              :precision="2"
              placeholder="请输入支付订金"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <div class="mt-10px">
      <el-button @click="goBack">返 回</el-button>
      <el-button @click="submitForm" type="primary" :disabled="formLoading" v-if="!disabled">
        保 存
      </el-button>
    </div>
  </ContentWrap>
  <ExcelImportForm
    ref="importFormRef"
    action="/erp/purchase-order"
    title="采购订单明细导入"
    businessName="明细"
    templateFileName="采购订单明细导入模板.xls"
    mode="rows"
    :show-update-support="false"
    @success="handleImportItems"
  />
</template>
<script setup lang="ts">
import { PurchaseOrderApi, PurchaseOrderItemVO, PurchaseOrderVO } from '@/api/erp/purchase/order'
import PurchaseOrderItemForm from './components/PurchaseOrderItemForm.vue'
import { SupplierApi, SupplierVO } from '@/api/erp/purchase/supplier'
import { erpPriceInputFormatter, erpPriceMultiply } from '@/utils'
import * as UserApi from '@/api/system/user'
import { AccountApi, AccountVO } from '@/api/erp/finance/account'

/** ERP 销售订单表单 */
defineOptions({ name: 'ErpPurchaseOrderForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗
const route = useRoute()
const router = useRouter()

const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = computed(() => (route.query.type as string) || 'create')
const formData = ref<PurchaseOrderVO>({
  id: undefined as number | undefined,
  supplierId: undefined as number | undefined,
  accountId: undefined as number | undefined,
  orderTime: undefined,
  remark: undefined as string | undefined,
  fileUrl: '',
  discountPercent: 0,
  discountPrice: 0,
  totalPrice: 0,
  depositPrice: 0,
  items: [] as PurchaseOrderItemVO[],
  no: undefined as string | undefined // 订单单号，后端返回
})
const formRules = reactive({
  supplierId: [{ required: true, message: '供应商不能为空', trigger: 'blur' }],
  orderTime: [{ required: true, message: '订单时间不能为空', trigger: 'blur' }]
})
const disabled = computed(() => formType.value === 'detail')
const formRef = ref() // 表单 Ref
const supplierList = ref<SupplierVO[]>([]) // 供应商列表
const accountList = ref<AccountVO[]>([]) // 账户列表
const userList = ref<UserApi.UserVO[]>([]) // 用户列表
const previousSupplierId = ref<number | undefined>()

const onChangeSupplier = async () => {
  const hasFilledItems = formData.value.items?.some((item) => item.productId)
  if (!hasFilledItems) {
    previousSupplierId.value = formData.value.supplierId
    return
  }
  try {
    await message.confirm('更换供应商会清空已填的产品明细，是否继续？')
  } catch {
    formData.value.supplierId = previousSupplierId.value
    return
  }
  formData.value.items = []
  previousSupplierId.value = formData.value.supplierId
}

/** 子表的表单 */
const subTabsName = ref('item')
const itemFormRef = ref()

/** Excel 明细导入 */
const importFormRef = ref()
const openImportForm = () => {
  importFormRef.value.open()
}
/** 导入明细：把后端解析的明细行追加到当前表单，并移除默认空行 */
const handleImportItems = (rows: any[]) => {
  // 新增表单默认初始化一行未选择产品的空行，导入时将其移除
  const validItems = (formData.value.items || []).filter((item) => item.productId)
  formData.value.items = [...validItems, ...rows]
}

/** 计算 discountPrice、totalPrice 价格 */
watch(
  () => formData.value,
  (val) => {
    if (!val) {
      return
    }
    const totalPrice = val.items.reduce((prev, curr) => prev + (curr.totalPrice || 0), 0)
    const discountPrice =
      val.discountPercent != null
        ? (erpPriceMultiply(totalPrice, val.discountPercent / 100.0) ?? 0)
        : 0
    formData.value.discountPrice = discountPrice
    formData.value.totalPrice = totalPrice - discountPrice
  },
  { deep: true }
)

const goBack = () => {
  router.push({ path: '/erp/purchase/order' })
}

const submitForm = async () => {
  // 校验表单
  await formRef.value.validate()
  await itemFormRef.value.validate()
  // 提交请求
  formLoading.value = true
  try {
    const data = formData.value as unknown as PurchaseOrderVO
    if (formType.value === 'create') {
      const id = await PurchaseOrderApi.createPurchaseOrder(data)
      message.success(t('common.createSuccess'))
      await router.replace({ path: '/erp/purchase/order/form', query: { type: 'update', id } })
    } else {
      await PurchaseOrderApi.updatePurchaseOrder(data)
      message.success(t('common.updateSuccess'))
    }
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined as number | undefined,
    supplierId: undefined as number | undefined,
    accountId: undefined as number | undefined,
    orderTime: undefined,
    remark: undefined as string | undefined,
    fileUrl: '',
    discountPercent: 0,
    discountPrice: 0,
    totalPrice: 0,
    depositPrice: 0,
    items: [] as PurchaseOrderItemVO[],
    no: undefined
  }
  previousSupplierId.value = undefined
  formRef.value?.resetFields()
}

onMounted(async () => {
  supplierList.value = await SupplierApi.getSupplierSimpleList()
  userList.value = await UserApi.getSimpleUserList()
  accountList.value = await AccountApi.getAccountSimpleList()
  const id = route.query.id ? Number(route.query.id) : undefined
  if (id) {
    formLoading.value = true
    try {
      formData.value = await PurchaseOrderApi.getPurchaseOrder(id)
    } finally {
      formLoading.value = false
    }
  } else {
    resetForm()
    const defaultAccount = accountList.value.find((item) => item.defaultStatus)
    if (defaultAccount) {
      formData.value.accountId = defaultAccount.id
    }
  }
  previousSupplierId.value = formData.value.supplierId
})
</script>
