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
      <el-table-column label="仓库名称" min-width="125">
        <template #default="{ row, $index }">
          <el-form-item
            :prop="`${$index}.warehouseId`"
            :rules="formRules.warehouseId"
            class="mb-0px!"
          >
            <el-select
              v-model="row.warehouseId"
              clearable
              filterable
              placeholder="请选择仓库"
              :disabled="!!row.warehouseLocked"
              @change="onChangeWarehouse($event, row)"
            >
              <el-option
                v-for="item in warehouseList"
                :key="item.id"
                :label="item.name"
                :value="item.id"
              />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="产品名称" min-width="180">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.productName" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="库存" min-width="100">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.stockCount" :formatter="erpCountInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="条码" min-width="150">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.productBarCode" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="单位" min-width="80">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.productUnitName" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column
        label="原数量"
        fixed="right"
        min-width="80"
        v-if="formData[0]?.totalCount != null"
      >
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.totalCount" :formatter="erpCountInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column
        label="已出库"
        fixed="right"
        min-width="80"
        v-if="formData[0]?.outCount != null"
      >
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.outCount" :formatter="erpCountInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column
        label="已关"
        fixed="right"
        min-width="80"
        v-if="formData[0]?.closedCount != null"
      >
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.closedCount" :formatter="erpCountInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column v-if="hasBatchColumn" label="批次" min-width="150">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-select
              v-model="row.batchNo"
              clearable
              filterable
              allow-create
              default-first-option
              :disabled="!row.batchEnabled"
              placeholder="空=FIFO"
              class="!w-100%"
              @focus="loadBatches(row)"
            >
              <el-option label="FIFO（按入库先后）" value="" />
              <el-option
                v-for="item in row.batchOptions || []"
                :key="item.batchNo"
                :label="`${item.batchNo}（${item.count}）`"
                :value="item.batchNo"
              />
            </el-select>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column v-if="hasSerialColumn" min-width="200">
        <template #header>
          <span>序列号</span>
          <el-tooltip placement="top" content="多个序列号用逗号分隔；个数必须等于数量，审批时校验">
            <Icon icon="ep:question-filled" class="ml-4px cursor-pointer" />
          </el-tooltip>
        </template>
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input
              v-model="row.serialNos"
              :disabled="!row.serialEnabled"
              :placeholder="row.serialEnabled ? '必填' : '该产品未启用序列号'"
            />
            <div
              v-if="row.serialEnabled"
              class="w-full text-11px leading-4"
              :class="serialHint(row).color"
            >
              {{ serialHint(row).text }}
            </div>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="数量" prop="count" fixed="right" min-width="140">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.count`" :rules="formRules.count" class="mb-0px!">
            <el-input-number
              v-model="row.count"
              controls-position="right"
              :min="0.001"
              :precision="3"
              class="!w-100%"
            />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="产品单价" fixed="right" min-width="120">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.productPrice`" class="mb-0px!">
            <el-input-number
              v-model="row.productPrice"
              controls-position="right"
              :min="0.01"
              :precision="2"
              class="!w-100%"
            />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="金额" prop="totalProductPrice" fixed="right" min-width="100">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.totalProductPrice`" class="mb-0px!">
            <el-input
              disabled
              v-model="row.totalProductPrice"
              :formatter="erpPriceInputFormatter"
            />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="税率（%）" fixed="right" min-width="115">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.taxPercent`" class="mb-0px!">
            <el-input-number
              v-model="row.taxPercent"
              controls-position="right"
              :min="0"
              :precision="2"
              class="!w-100%"
            />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="税额" prop="taxPrice" fixed="right" min-width="120">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.taxPrice`" class="mb-0px!">
            <el-form-item :prop="`${$index}.taxPrice`" class="mb-0px!">
              <el-input disabled v-model="row.taxPrice" :formatter="erpPriceInputFormatter" />
            </el-form-item>
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="税额合计" prop="totalPrice" fixed="right" min-width="100">
        <template #default="{ row, $index }">
          <el-form-item :prop="`${$index}.totalPrice`" class="mb-0px!">
            <el-input disabled v-model="row.totalPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="出库成本" prop="costPrice" min-width="110">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.costPrice" :formatter="erpPriceInputFormatter" />
          </el-form-item>
        </template>
      </el-table-column>
      <el-table-column label="成本金额" prop="costAmount" min-width="110">
        <template #default="{ row }">
          <el-form-item class="mb-0px!">
            <el-input disabled v-model="row.costAmount" :formatter="erpPriceInputFormatter" />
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
          <el-button :disabled="formData.length === 1" @click="handleDelete($index)" link>
            —
          </el-button>
        </template>
      </el-table-column>
    </el-table>
  </el-form>
</template>
<script setup lang="ts">
import { StockApi } from '@/api/erp/stock/stock'
import { StockBatchApi } from '@/api/erp/stock/batch'
import {
  erpCountInputFormatter,
  erpParseSerialNos,
  erpPriceInputFormatter,
  erpPriceMultiply,
  getSumValue
} from '@/utils'
import { WarehouseApi, WarehouseVO } from '@/api/erp/stock/warehouse'

const props = defineProps<{
  items: any[]
  disabled?: boolean
}>()
const formLoading = ref(false) // 表单的加载中
const formData = ref<any[]>([])
const formRules = reactive({
  warehouseId: [{ required: true, message: '仓库不能为空', trigger: 'blur' }],
  productId: [{ required: true, message: '产品不能为空', trigger: 'blur' }],
  count: [{ required: true, message: '产品数量不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref
const warehouseList = ref<WarehouseVO[]>([]) // 仓库列表
const defaultWarehouse = ref<WarehouseVO>() // 默认仓库
const hasBatchColumn = computed(() => formData.value.some((r) => r.batchEnabled))
const hasSerialColumn = computed(() => formData.value.some((r) => r.serialEnabled))

/** 初始化设置出库项 */
watch(
  () => props.items,
  async (val) => {
    val.forEach((item) => {
      if (item.warehouseId != null) {
        item.warehouseLocked = true
      } else {
        item.warehouseId = defaultWarehouse.value?.id
      }
      if (item.stockCount === null && item.warehouseId != null) {
        setStockCount(item)
      }
    })
    formData.value = val
  },
  { immediate: true }
)

/** 监听合同产品变化，计算合同产品总价 */
watch(
  () => formData.value,
  (val) => {
    if (!val || val.length === 0) {
      return
    }
    // 循环处理
    val.forEach((item) => {
      item.totalProductPrice = erpPriceMultiply(item.productPrice, item.count)
      item.taxPrice = erpPriceMultiply(item.totalProductPrice, item.taxPercent / 100.0)
      if (item.totalProductPrice != null) {
        item.totalPrice = item.totalProductPrice + (item.taxPrice || 0)
      } else {
        item.totalPrice = undefined
      }
    })
  },
  { deep: true }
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
    if (['count', 'totalProductPrice', 'taxPrice', 'totalPrice', 'costAmount'].includes(column.property)) {
      const sum = getSumValue(data.map((item) => Number(item[column.property])))
      sums[index] =
        column.property === 'count' ? erpCountInputFormatter(sum) : erpPriceInputFormatter(sum)
    } else {
      sums[index] = ''
    }
  })

  return sums
}

/** 删除按钮操作 */
const handleDelete = (index: number) => {
  formData.value.splice(index, 1)
}

/** 处理仓库变更 */
const onChangeWarehouse = (_warehouseId: number, row: any) => {
  setStockCount(row)
}

const loadBatches = async (row: any) => {
  if (!row.productId || !row.warehouseId) {
    return
  }
  row.batchOptions = (await StockBatchApi.getStockBatchSimpleList(row.productId, row.warehouseId)) || []
}

/** 加载库存 */
const setStockCount = async (row: any) => {
  if (!row.productId) {
    return
  }
  const count =
    row.warehouseId == null
      ? await StockApi.getStockCount(row.productId)
      : (await StockApi.getStock2(row.productId, row.warehouseId))?.count
  row.stockCount = count || 0
}

const serialHint = (row: any) => {
  const need = Number(row.count ?? 0)
  const filled = erpParseSerialNos(row.serialNos).length
  if (need <= 0) return { text: '', color: '' }
  if (!Number.isInteger(need)) {
    return { text: `数量须为整数，当前 ${need}`, color: 'text-[#f56c6c]' }
  }
  if (filled === need) {
    return { text: `已填 ${filled} / 应填 ${need}`, color: 'text-[#909399]' }
  }
  return { text: `已填 ${filled} / 应填 ${need}，不一致`, color: 'text-[#f56c6c]' }
}

/** 表单校验 */
const validate = () => {
  return formRef.value.validate()
}

/** 序列号数量不一致的提示项，没有则为空数组 */
const getSerialCountWarnings = () => {
  const warnings: string[] = []
  formData.value.forEach((row, index) => {
    if (!row.serialEnabled) return
    const need = Number(row.count ?? 0)
    if (need <= 0) return
    if (!Number.isInteger(need)) {
      warnings.push(`第 ${index + 1} 行「${row.productName}」：启用序列号的产品，数量必须是整数（当前 ${need}）`)
      return
    }
    const filled = erpParseSerialNos(row.serialNos).length
    if (filled !== need) {
      warnings.push(`第 ${index + 1} 行「${row.productName}」：数量 ${need}，已填序列号 ${filled} 个`)
    }
  })
  return warnings
}
defineExpose({ validate, getSerialCountWarnings })

/** 初始化 */
onMounted(async () => {
  warehouseList.value = await WarehouseApi.getWarehouseSimpleList()
  defaultWarehouse.value = warehouseList.value.find((item) => item.defaultStatus)
})
</script>
