<template>
  <ContentWrap>
    <el-alert
      title="期初 + 本期入 - 本期出 = 期末。按库存流水的审核时间统计，期末与当前库存在结束时间为现在时一致。"
      type="info"
      :closable="false"
      show-icon
      class="!mb-16px"
    />
    <el-form
      class="-mb-15px"
      :model="queryParams"
      ref="queryFormRef"
      :inline="true"
      label-width="68px"
    >
      <el-form-item label="期间" required>
        <el-date-picker
          v-model="queryParams.time"
          value-format="YYYY-MM-DD HH:mm:ss"
          type="daterange"
          start-placeholder="开始日期"
          end-placeholder="结束日期"
          :default-time="[new Date('1 00:00:00'), new Date('1 23:59:59')]"
          class="!w-360px"
        />
      </el-form-item>
      <el-form-item label="产品" prop="productId">
        <el-select
          v-model="queryParams.productId"
          clearable
          filterable
          placeholder="请选择产品"
          class="!w-200px"
        >
          <el-option
            v-for="item in productList"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item label="仓库" prop="warehouseId">
        <el-select
          v-model="queryParams.warehouseId"
          clearable
          filterable
          placeholder="请选择仓库"
          class="!w-200px"
        >
          <el-option
            v-for="item in warehouseList"
            :key="item.id"
            :label="item.name"
            :value="item.id"
          />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button type="primary" @click="getList"><Icon icon="ep:search" class="mr-5px" /> 查询</el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="产品" align="center" prop="productName" />
      <el-table-column label="仓库" align="center" prop="warehouseName" />
      <el-table-column
        label="期初"
        align="center"
        prop="openingCount"
        :formatter="erpCountTableColumnFormatter"
      />
      <el-table-column
        label="本期入"
        align="center"
        prop="inCount"
        :formatter="erpCountTableColumnFormatter"
      />
      <el-table-column
        label="本期出"
        align="center"
        prop="outCount"
        :formatter="erpCountTableColumnFormatter"
      />
      <el-table-column
        label="期末"
        align="center"
        prop="closingCount"
        :formatter="erpCountTableColumnFormatter"
      />
    </el-table>
  </ContentWrap>
</template>

<script setup lang="ts">
import { StockReportApi, StockInOutVO } from '@/api/erp/stock/report'
import { ProductApi, ProductVO } from '@/api/erp/product/product'
import { WarehouseApi, WarehouseVO } from '@/api/erp/stock/warehouse'
import { erpCountTableColumnFormatter } from '@/utils'

defineOptions({ name: 'ErpStockReport' })

const message = useMessage()
const loading = ref(false)
const list = ref<StockInOutVO[]>([])
const productList = ref<ProductVO[]>([])
const warehouseList = ref<WarehouseVO[]>([])
const queryParams = reactive({
  time: undefined as string[] | undefined,
  productId: undefined as number | undefined,
  warehouseId: undefined as number | undefined
})

const getList = async () => {
  if (!queryParams.time || queryParams.time.length !== 2) {
    message.warning('请选择期间')
    return
  }
  loading.value = true
  try {
    list.value = await StockReportApi.getInOutSummary({
      startTime: queryParams.time[0],
      endTime: queryParams.time[1],
      productId: queryParams.productId,
      warehouseId: queryParams.warehouseId
    })
  } finally {
    loading.value = false
  }
}

onMounted(async () => {
  productList.value = await ProductApi.getProductSimpleList()
  warehouseList.value = await WarehouseApi.getWarehouseSimpleList()
})
</script>
