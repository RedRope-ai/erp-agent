<template>
  <ContentWrap>
    <el-alert
      title="关账前会扫描本月未审核单据，有未审核就不能关。关账后该月单据不能新增、修改或反审。关账与订单「关单」不是同一件事。"
      type="warning"
      :closable="false"
      show-icon
      class="!mb-16px"
    />
    <el-form class="-mb-15px" :inline="true" label-width="68px">
      <el-form-item label="关账月份">
        <el-date-picker
          v-model="closePeriod"
          type="month"
          value-format="YYYY-MM"
          format="YYYY年MM月"
          placeholder="选择月份"
          class="!w-240px"
        />
      </el-form-item>
      <el-form-item>
        <el-button
          type="primary"
          plain
          :disabled="!closePeriod"
          v-hasPermi="['erp:stock-period:close']"
          @click="handleClose"
        >
          <Icon icon="ep:lock" class="mr-5px" /> 关账
        </el-button>
        <el-button
          type="warning"
          plain
          :disabled="!closePeriod"
          v-hasPermi="['erp:stock-period:open']"
          @click="handleOpen"
        >
          <Icon icon="ep:unlock" class="mr-5px" /> 反关账
        </el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-form
      class="-mb-15px"
      :model="queryParams"
      ref="queryFormRef"
      :inline="true"
      label-width="68px"
    >
      <el-form-item label="期间" prop="period">
        <el-date-picker
          v-model="queryParams.period"
          type="month"
          value-format="YYYY-MM"
          format="YYYY年MM月"
          placeholder="请选择期间"
          class="!w-240px"
        />
      </el-form-item>
      <el-form-item label="状态" prop="closed">
        <el-select v-model="queryParams.closed" placeholder="请选择" clearable class="!w-240px">
          <el-option label="已关账" :value="true" />
          <el-option label="已反关账" :value="false" />
        </el-select>
      </el-form-item>
      <el-form-item>
        <el-button @click="handleQuery"><Icon icon="ep:search" class="mr-5px" /> 搜索</el-button>
        <el-button @click="resetQuery"><Icon icon="ep:refresh" class="mr-5px" /> 重置</el-button>
      </el-form-item>
    </el-form>
  </ContentWrap>

  <ContentWrap>
    <el-table v-loading="loading" :data="list" :stripe="true" :show-overflow-tooltip="true">
      <el-table-column label="期间" align="center" prop="period" />
      <el-table-column label="状态" align="center" prop="closed">
        <template #default="{ row }">
          <el-tag :type="row.closed ? 'danger' : 'success'">
            {{ row.closed ? '已关账' : '已反关账' }}
          </el-tag>
        </template>
      </el-table-column>
      <el-table-column
        label="关账时间"
        align="center"
        prop="closedTime"
        :formatter="dateFormatter"
        width="180px"
      />
      <el-table-column label="关账人" align="center" prop="closedByName" />
      <el-table-column label="操作" align="center" width="120">
        <template #default="{ row }">
          <el-button
            v-if="row.closed"
            link
            type="warning"
            v-hasPermi="['erp:stock-period:open']"
            @click="handleOpenRow(row.period)"
          >
            反关账
          </el-button>
          <el-button
            v-else
            link
            type="primary"
            v-hasPermi="['erp:stock-period:close']"
            @click="handleCloseRow(row.period)"
          >
            重新关账
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <Pagination
      :total="total"
      v-model:page="queryParams.pageNo"
      v-model:limit="queryParams.pageSize"
      @pagination="getList"
    />
  </ContentWrap>
</template>

<script setup lang="ts">
import { dateFormatter } from '@/utils/formatTime'
import { StockPeriodCloseApi, StockPeriodCloseVO } from '@/api/erp/stock/period'

defineOptions({ name: 'ErpStockPeriod' })

const message = useMessage()
const loading = ref(true)
const list = ref<StockPeriodCloseVO[]>([])
const total = ref(0)
const closePeriod = ref<string>()
const queryParams = reactive({
  pageNo: 1,
  pageSize: 10,
  period: undefined as string | undefined,
  closed: undefined as boolean | undefined
})
const queryFormRef = ref()

const getList = async () => {
  loading.value = true
  try {
    const data = await StockPeriodCloseApi.getPeriodClosePage(queryParams)
    list.value = data.list
    total.value = data.total
  } finally {
    loading.value = false
  }
}

const handleQuery = () => {
  queryParams.pageNo = 1
  getList()
}

const resetQuery = () => {
  queryFormRef.value.resetFields()
  handleQuery()
}

const handleClose = async () => {
  if (!closePeriod.value) {
    return
  }
  await handleCloseRow(closePeriod.value)
}

const handleOpen = async () => {
  if (!closePeriod.value) {
    return
  }
  await handleOpenRow(closePeriod.value)
}

const handleCloseRow = async (period: string) => {
  try {
    await message.confirm(`确认关账 ${period}？本月还有未审核单据时会失败。关账后该月单据不能新增、修改或反审。`)
    await StockPeriodCloseApi.closePeriod(period)
    message.success('关账成功')
    await getList()
  } catch {}
}

const handleOpenRow = async (period: string) => {
  try {
    await message.confirm(`确认反关账 ${period}？`)
    await StockPeriodCloseApi.openPeriod(period)
    message.success('反关账成功')
    await getList()
  } catch {}
}

onMounted(() => {
  getList()
})
</script>
