<template>
  <Dialog title="选择销售订单（定金，仅展示可收款）" v-model="dialogVisible" :appendToBody="true" :scroll="true" width="900">
    <ContentWrap>
      <el-table
        v-loading="loading"
        :data="list"
        :show-overflow-tooltip="true"
        :stripe="true"
        @selection-change="handleSelectionChange"
      >
        <el-table-column width="30" label="选择" type="selection" />
        <el-table-column min-width="180" label="订单单号" align="center" prop="no" />
        <el-table-column label="客户" align="center" prop="customerName" />
        <el-table-column
          label="订单金额"
          align="center"
          prop="totalPrice"
          :formatter="erpPriceTableColumnFormatter"
        />
        <el-table-column
          label="定金"
          align="center"
          prop="depositPrice"
          :formatter="erpPriceTableColumnFormatter"
        />
        <el-table-column
          label="已收合计"
          align="center"
          prop="totalReceiptPrice"
          :formatter="erpPriceTableColumnFormatter"
        />
        <el-table-column
          label="未收"
          align="center"
          prop="unpaidPrice"
          :formatter="erpPriceTableColumnFormatter"
        />
      </el-table>
      <Pagination
        v-model:limit="queryParams.pageSize"
        v-model:page="queryParams.pageNo"
        :total="total"
        @pagination="getList"
      />
    </ContentWrap>
    <template #footer>
      <el-button :disabled="!selectionList.length" type="primary" @click="submitForm">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>
<script lang="ts" setup>
import { erpPriceTableColumnFormatter } from '@/utils'
import { SaleOrderApi, SaleOrderVO } from '@/api/erp/sale/order'

defineOptions({ name: 'SaleOrderReceiptEnableList' })

const list = ref<SaleOrderVO[]>([])
const total = ref(0)
const loading = ref(false)
const dialogVisible = ref(false)
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  receiptEnable: true,
  customerId: undefined as number | undefined
})
const selectionList = ref<SaleOrderVO[]>([])
const handleSelectionChange = (rows: SaleOrderVO[]) => {
  selectionList.value = rows
}

const open = async (customerId: number) => {
  dialogVisible.value = true
  queryParams.customerId = customerId
  queryParams.pageNo = 1
  await getList()
}
defineExpose({ open })

const emits = defineEmits<{
  (e: 'success', value: SaleOrderVO[]): void
}>()
const submitForm = () => {
  try {
    emits('success', selectionList.value)
  } finally {
    dialogVisible.value = false
  }
}

const getList = async () => {
  loading.value = true
  try {
    const data = await SaleOrderApi.getSaleOrderPage(queryParams)
    list.value = (data.list || []).filter((row) => Number(row.unpaidPrice ?? 0) > 0)
    total.value = data.total
  } finally {
    loading.value = false
  }
}
</script>
