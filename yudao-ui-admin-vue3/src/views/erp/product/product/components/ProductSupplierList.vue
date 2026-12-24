<template>
  <Dialog v-model="dialogVisible" :title="title" width="720px">
    <div v-loading="loading">
      <el-empty
        v-if="!loading && list.length === 0"
        description="该产品尚未维护供货关系，请到【采购 - 供应商】编辑对应工厂的供货产品"
      />
      <el-table v-else-if="list.length > 0" :data="list" border max-height="520">
        <el-table-column label="工厂/供应商" prop="name" min-width="180" show-overflow-tooltip />
        <el-table-column label="类型" width="90" align="center">
          <template #default="{ row }">
            <dict-tag :type="DICT_TYPE.ERP_SUPPLIER_TYPE" :value="row.supplierType" />
          </template>
        </el-table-column>
        <el-table-column label="联系人" prop="contact" width="100" />
        <el-table-column label="手机" prop="mobile" width="130" />
      </el-table>
    </div>
    <template #footer>
      <el-button @click="dialogVisible = false">关 闭</el-button>
    </template>
  </Dialog>
</template>
<script setup lang="ts">
import { SupplierApi, SupplierVO } from '@/api/erp/purchase/supplier'
import { DICT_TYPE } from '@/utils/dict'

defineOptions({ name: 'ProductSupplierList' })

const dialogVisible = ref(false)
const loading = ref(false)
const productName = ref('')
const list = ref<SupplierVO[]>([])
const title = computed(() => `${productName.value} · 供货工厂`)

const open = async (row: { id: number; name: string }) => {
  dialogVisible.value = true
  productName.value = row.name
  list.value = []
  loading.value = true
  try {
    list.value = (await SupplierApi.getSupplierSimpleList(row.id)) || []
  } finally {
    loading.value = false
  }
}
defineExpose({ open })
</script>
