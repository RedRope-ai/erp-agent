<template>
  <Dialog v-model="dialogVisible" :title="title" width="1000px">
    <div v-loading="loading">
      <div class="mb-10px flex items-center gap-12px text-14px">
        <span>共 <b>{{ list.length }}</b> 个产品</span>
        <span v-if="cheaperCount > 0" class="text-green-600">
          其中 {{ cheaperCount }} 个协议价低于档案价
        </span>
        <span v-if="higherCount > 0" class="text-red-500">
          {{ higherCount }} 个高于档案价
        </span>
      </div>

      <el-empty v-if="!loading && list.length === 0" description="该供应商未配置供货范围，下单时不受产品限制" />

      <el-table v-else-if="list.length > 0" :data="list" border max-height="520">
        <el-table-column label="产品名称" prop="productName" min-width="180" show-overflow-tooltip />
        <el-table-column label="条码" prop="barCode" width="100" />
        <el-table-column label="规格" prop="standard" min-width="150" show-overflow-tooltip />
        <el-table-column label="分类" prop="categoryName" width="100" />
        <el-table-column label="单位" prop="unitName" width="70" align="center" />
        <el-table-column label="协议价" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.supplyPrice != null">{{ erpPriceInputFormatter(row.supplyPrice) }}</span>
            <span v-else class="text-gray-400">未约定</span>
          </template>
        </el-table-column>
        <el-table-column label="档案采购价" width="110" align="right">
          <template #default="{ row }">{{ erpPriceInputFormatter(row.purchasePrice) }}</template>
        </el-table-column>
        <el-table-column label="差价" width="100" align="right">
          <template #default="{ row }">
            <span v-if="row.supplyPrice == null" class="text-gray-400">—</span>
            <span v-else :class="diffClass(row)">{{ diffText(row) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="批次/序列号" width="140" align="center">
          <template #default="{ row }">
            <el-tag v-if="row.batchEnabled" size="small" class="mr-4px">批次</el-tag>
            <el-tag v-if="row.serialEnabled" size="small" type="warning">序列号</el-tag>
            <span v-if="!row.batchEnabled && !row.serialEnabled" class="text-gray-400">—</span>
          </template>
        </el-table-column>
        <el-table-column label="备注" prop="remark" min-width="120" show-overflow-tooltip />
      </el-table>
    </div>
    <template #footer>
      <el-button @click="dialogVisible = false">关 闭</el-button>
    </template>
  </Dialog>
</template>
<script setup lang="ts">
import { SupplierApi, SupplierProductVO, SupplierVO } from '@/api/erp/purchase/supplier'
import { erpPriceInputFormatter } from '@/utils'

defineOptions({ name: 'SupplierProductList' })

const dialogVisible = ref(false)
const loading = ref(false)
const supplierName = ref('')
const list = ref<SupplierProductVO[]>([])
const title = computed(() => `${supplierName.value} · 供货清单`)

const diff = (row: SupplierProductVO) => {
  if (row.supplyPrice == null || row.purchasePrice == null) {
    return null
  }
  return Number(row.supplyPrice) - Number(row.purchasePrice)
}
const diffText = (row: SupplierProductVO) => {
  const d = diff(row)
  if (d == null) {
    return '—'
  }
  return d === 0 ? '持平' : (d > 0 ? '+' : '') + d.toFixed(2)
}
const diffClass = (row: SupplierProductVO) => {
  const d = diff(row)
  return d != null && d < 0 ? 'text-green-600' : d != null && d > 0 ? 'text-red-500' : 'text-gray-500'
}
const cheaperCount = computed(() => list.value.filter((i) => diff(i) != null && diff(i)! < 0).length)
const higherCount = computed(() => list.value.filter((i) => diff(i) != null && diff(i)! > 0).length)

const open = async (row: SupplierVO) => {
  dialogVisible.value = true
  supplierName.value = row.name
  list.value = []
  loading.value = true
  try {
    list.value = (await SupplierApi.getSupplierProductList(row.id)) || []
  } finally {
    loading.value = false
  }
}
defineExpose({ open })
</script>
