<template>
  <el-form
    ref="formRef"
    :model="formData"
    :rules="formRules"
    v-loading="formLoading"
    label-width="0px"
    :inline-message="true"
    :disabled="disabled"
  >
    <el-table :data="formData" show-summary :summary-method="getSummaries" class="-mt-10px">
      <el-table-column label="序号" type="index" align="center" width="60" />
      <el-table-column label="销售单据编号" min-width="200">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.bizNo" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="应收金额" prop="totalPrice" fixed="right" min-width="100">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.totalPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="已收金额" prop="receiptedPrice" fixed="right" min-width="100">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.receiptedPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="本次收款" prop="receiptPrice" fixed="right" min-width="115">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.receiptPrice`" class="mb-0px!">
            <el-input-number
              v-model="row.receiptPrice"
              controls-position="right"
              :precision="2"
              class="!w-100%"
            />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="备注" min-width="150">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.remark`" class="mb-0px!">
            <el-input v-model="row.remark" placeholder="请输入备注" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column align="center" fixed="right" label="操作" width="60">
        <template #default="{ $index }">
          <el-button @click="handleDelete($index)" link>—</el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-form>
  <el-row justify="center" class="mt-3" v-if="!disabled">
    <el-button @click="handleOpenSaleOut" round>+ 添加销售出库单</el-button>
    <el-button @click="handleOpenSaleOrder" round>+ 添加销售订单（定金）</el-button>
    <el-button @click="handleOpenSaleReturn" round>+ 添加销售退货单</el-button>
  </el-row>

  <!-- 可收款的【销售出库单】列表 -->
  <SaleOutReceiptEnableList ref="saleOutReceiptEnableListRef" @success="handleAddSaleOut" />
  <SaleOrderReceiptEnableList ref="saleOrderReceiptEnableListRef" @success="handleAddSaleOrder" />
  <!-- 可退款的【销售退货单】列表 -->
  <SaleReturnRefundEnableList ref="saleReturnRefundEnableListRef" @success="handleAddSaleReturn" />
</template>
<script setup lang="ts">
import { erpPriceInputFormatter, getSumValue } from '@/utils'
import SaleOutReceiptEnableList from '@/views/erp/sale/out/components/SaleOutReceiptEnableList.vue'
import SaleReturnRefundEnableList from '@/views/erp/sale/return/components/SaleReturnRefundEnableList.vue'
import SaleOrderReceiptEnableList from '@/views/erp/sale/order/components/SaleOrderReceiptEnableList.vue'
import { SaleOutVO } from '@/api/erp/sale/out'
import { ErpBizType } from '@/utils/constants'
import { SaleReturnVO } from '@/api/erp/sale/return'
import { SaleOrderVO } from '@/api/erp/sale/order'

const props = defineProps<{
  items: any[]
  customerId?: number
  disabled?: boolean
}>()
const message = useMessage()

const formLoading = ref(false) // 表单的加载中
const formData = ref<any[]>([])
const formRules = reactive({
  receiptPrice: [{ required: true, message: '本次收款不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref

/** 初始化设置出库项 */
watch(
  () => props.items,
  async (val) => {
    formData.value = val
  },
  { immediate: true }
)

/** 合计 */
const getSummaries = (param: SummaryMethodProps) => {
  const { columns, data } = param
  const sums: string[] = []
  columns.forEach((column, index: number) => {
    if (index === 0) {
      sums[index] = '合计'
      return
    }
    if (['totalPrice', 'receiptedPrice', 'receiptPrice'].includes(column.property)) {
      const sum = getSumValue(data.map((item) => Number(item[column.property])))
      sums[index] = erpPriceInputFormatter(sum)
    } else {
      sums[index] = ''
    }
  })
  return sums
}

/** 新增【销售出库】按钮操作 */
const saleOutReceiptEnableListRef = ref()
const handleOpenSaleOut = () => {
  if (!props.customerId) {
    message.error('请选择客户')
    return
  }
  saleOutReceiptEnableListRef.value.open(props.customerId)
}
const saleOrderReceiptEnableListRef = ref()
const handleOpenSaleOrder = () => {
  if (!props.customerId) {
    message.error('请选择客户')
    return
  }
  saleOrderReceiptEnableListRef.value.open(props.customerId)
}
const unpaidOf = (row: { unpaidPrice?: number; totalPrice?: number; totalReceiptPrice?: number; receiptPrice?: number }) => {
  if (row.unpaidPrice != null) {
    return Number(row.unpaidPrice)
  }
  const received = Number(row.totalReceiptPrice ?? row.receiptPrice ?? 0)
  return Number(row.totalPrice ?? 0) - received
}

const handleAddSaleOrder = (rows: SaleOrderVO[]) => {
  rows.forEach((row) => {
    const receipted = Number(row.totalReceiptPrice ?? row.receiptPrice ?? 0)
    const unpaid = Math.max(unpaidOf(row), 0)
    if (unpaid <= 0) {
      return
    }
    const depositRemain = Math.max(Number(row.depositPrice ?? 0) - Number(row.receiptPrice ?? 0), 0)
    const suggested =
      row.depositPrice != null && Number(row.depositPrice) > 0
        ? Math.min(depositRemain, unpaid)
        : unpaid
    formData.value.push({
      bizId: row.id,
      bizType: ErpBizType.SALE_ORDER,
      bizNo: row.no,
      orderId: row.id,
      totalPrice: row.totalPrice,
      receiptedPrice: receipted,
      unpaidPrice: unpaid,
      receiptPrice: suggested
    })
  })
}

const handleAddSaleOut = (rows: SaleOutVO[]) => {
  rows.forEach((row) => {
    const docReceived = Number(row.receiptPrice ?? 0)
    const receipted = Number(row.totalReceiptPrice ?? docReceived)
    const unpaid = Math.max(unpaidOf(row), 0)
    if (unpaid <= 0) {
      return
    }
    const docRemain = Number(row.totalPrice ?? 0) - docReceived
    formData.value.push({
      bizId: row.id,
      bizType: ErpBizType.SALE_OUT,
      bizNo: row.no,
      orderId: row.orderId,
      totalPrice: row.totalPrice,
      receiptedPrice: receipted,
      unpaidPrice: unpaid,
      receiptPrice: Math.max(Math.min(docRemain, unpaid), 0)
    })
  })
}

/** 新增【销售退货】按钮操作 */
const saleReturnRefundEnableListRef = ref()
const handleOpenSaleReturn = () => {
  if (!props.customerId) {
    message.error('请选择客户')
    return
  }
  saleReturnRefundEnableListRef.value.open(props.customerId)
}
const handleAddSaleReturn = (rows: SaleReturnVO[]) => {
  rows.forEach((row) => {
    const refundPrice = (row as SaleReturnVO & { refundPrice: number }).refundPrice
    formData.value.push({
      bizId: row.id,
      bizType: ErpBizType.SALE_RETURN,
      bizNo: row.no,
      totalPrice: -row.totalPrice,
      receiptedPrice: -refundPrice,
      receiptPrice: -row.totalPrice + refundPrice
    })
  })
}

/** 删除按钮操作 */
const handleDelete = (index: number) => {
  formData.value.splice(index, 1)
}

/** 表单校验 */
const validate = async () => {
  await formRef.value.validate()
  const collectRows = formData.value.filter(
    (row) => row.bizType === ErpBizType.SALE_ORDER || row.bizType === ErpBizType.SALE_OUT
  )
  if (collectRows.length) {
    const collectSum = collectRows.reduce((sum, row) => sum + Number(row.receiptPrice ?? 0), 0)
    if (collectSum <= 0.001) {
      message.error('本次收款合计必须大于 0，不能保存空收款单')
      return Promise.reject(new Error('receipt amount must be positive'))
    }
    if (collectRows.some((row) => row.unpaidPrice != null && Number(row.unpaidPrice) <= 0.001)) {
      message.error('单据已结清（未收余额为 0），不能再收款')
      return Promise.reject(new Error('receipt biz settled'))
    }
  }
  const extraByOrder = new Map<number, { extra: number; unpaid: number }>()
  for (const row of formData.value) {
    const amount = Number(row.receiptPrice ?? 0)
    if (amount <= 0) {
      continue
    }
    const orderId = Number(row.orderId ?? (row.bizType === ErpBizType.SALE_ORDER ? row.bizId : 0))
    if (!orderId) {
      continue
    }
    if (row.unpaidPrice == null) {
      continue
    }
    const cur = extraByOrder.get(orderId) ?? { extra: 0, unpaid: Number(row.unpaidPrice) }
    cur.extra += amount
    extraByOrder.set(orderId, cur)
  }
  for (const { extra, unpaid } of extraByOrder.values()) {
    if (extra - unpaid > 0.001) {
      message.error(
        `本次收款(${extra.toFixed(2)})超过未收余额(${unpaid.toFixed(2)})，不允许超收`
      )
      return Promise.reject(new Error('receipt exceed unpaid'))
    }
  }
}
defineExpose({ validate })
</script>
