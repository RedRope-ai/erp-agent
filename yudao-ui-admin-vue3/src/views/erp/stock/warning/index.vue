<template>
  <ContentWrap>
    <el-alert
      title="只展示设置了安全库存且现存量低于安全库存的产品。在产品资料里填写安全库存后才会出现在这里。"
      type="warning"
      :closable="false"
      show-icon
      class="!mb-16px"
    />
    <el-form class="-mb-15px" :inline="true">
      <el-form-item>
        <el-button @click="getList"><Icon icon="ep:search" class="mr-5px" /> 刷新</el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="产品" align="center" prop="productName" />
      <el-table-column label="单位" align="center" prop="unitName" width="80" />
      <el-table-column
        label="安全库存"
        align="center"
        prop="minStock"
        :formatter="erpCountTableColumnFormatter"
      />
      <el-table-column
        label="现存量"
        align="center"
        prop="count"
        :formatter="erpCountTableColumnFormatter"
      />
      <el-table-column
        label="可用量"
        align="center"
        prop="available"
        :formatter="erpCountTableColumnFormatter"
      />
      <el-table-column
        label="缺口"
        align="center"
        prop="shortage"
        :formatter="erpCountTableColumnFormatter"
      />
    </el-table>
  </ContentWrap>
</template>

<script setup lang="ts">
import { StockReportApi, StockWarningVO } from '@/api/erp/stock/report'
import { erpCountTableColumnFormatter } from '@/utils'

defineOptions({ name: 'ErpStockWarning' })

const loading = ref(true)
const list = ref<StockWarningVO[]>([])

const getList = async () => {
  loading.value = true
  try {
    list.value = await StockReportApi.getWarningList()
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  getList()
})
</script>
