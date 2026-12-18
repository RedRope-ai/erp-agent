<template>
  <Dialog :title="dialogTitle" v-model="dialogVisible" width="800px">
    <el-form
      ref="formRef"
      :model="formData"
      :rules="formRules"
      label-width="100px"
      v-loading="formLoading"
    >
      <el-row :gutter="20">
        <el-col :span="12">
          <el-form-item label="名称" prop="name">
            <el-input v-model="formData.name" placeholder="请输入名称" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="类型" prop="supplierType">
            <el-radio-group v-model="formData.supplierType">
              <el-radio
                v-for="dict in getIntDictOptions(DICT_TYPE.ERP_SUPPLIER_TYPE)"
                :key="dict.value"
                :value="dict.value"
              >
                {{ dict.label }}
              </el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="联系人" prop="contact">
            <el-input v-model="formData.contact" placeholder="请输入联系人" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="手机号码" prop="mobile">
            <el-input v-model="formData.mobile" placeholder="请输入手机号码" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="联系电话" prop="telephone">
            <el-input v-model="formData.telephone" placeholder="请输入联系电话" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="电子邮箱" prop="email">
            <el-input v-model="formData.email" placeholder="请输入电子邮箱" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="传真" prop="fax">
            <el-input v-model="formData.fax" placeholder="请输入传真" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="开启状态" prop="status">
            <el-radio-group v-model="formData.status">
              <el-radio
                v-for="dict in getIntDictOptions(DICT_TYPE.COMMON_STATUS)"
                :key="dict.value"
                :value="dict.value"
              >
                {{ dict.label }}
              </el-radio>
            </el-radio-group>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="排序" prop="sort">
            <el-input-number
              v-model="formData.sort"
              placeholder="默认排最后，可改"
              class="!w-1/1"
              :precision="0"
            />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="供货产品">
            <div class="w-full">
              <el-table :data="formData.products" border size="small">
                <el-table-column label="产品" min-width="260">
                  <template #default="{ row }">
                    <el-select
                      v-model="row.productId"
                      filterable
                      clearable
                      placeholder="请选择产品"
                      class="!w-1/1"
                    >
                      <el-option
                        v-for="item in availableProducts(row)"
                        :key="item.id"
                        :label="`${item.name}（${item.barCode}）`"
                        :value="item.id"
                      />
                    </el-select>
                  </template>
                </el-table-column>
                <el-table-column label="协议价" width="160">
                  <template #default="{ row }">
                    <el-input-number
                      v-model="row.supplyPrice"
                      :min="0"
                      :precision="2"
                      controls-position="right"
                      placeholder="留空=未约定"
                      class="!w-1/1"
                    />
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="70" align="center">
                  <template #default="{ $index }">
                    <el-button link type="danger" @click="removeProductRow($index)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <div class="mt-8px flex items-center justify-between">
                <el-button link type="primary" @click="addProductRow">+ 添加产品</el-button>
                <span class="text-12px text-gray-400">
                  不添加表示该供应商不限制供货品类，下单时可选择任意产品
                </span>
              </div>
            </div>
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="纳税人识别号" prop="taxNo">
            <el-input v-model="formData.taxNo" placeholder="请输入纳税人识别号" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="税率(%)" prop="taxPercent">
            <el-input-number
              v-model="formData.taxPercent"
              :min="0"
              :precision="2"
              placeholder="请输入税率"
              class="!w-1/1"
            />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="开户行" prop="bankName">
            <el-input v-model="formData.bankName" placeholder="请输入开户行" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="开户账号" prop="bankAccount">
            <el-input v-model="formData.bankAccount" placeholder="请输入开户账号" />
          </el-form-item>
        </el-col>
        <el-col :span="12">
          <el-form-item label="开户地址" prop="bankAddress">
            <el-input v-model="formData.bankAddress" placeholder="请输入开户地址" />
          </el-form-item>
        </el-col>
        <el-col :span="24">
          <el-form-item label="备注" prop="remark">
            <el-input type="textarea" v-model="formData.remark" placeholder="请输入备注" />
          </el-form-item>
        </el-col>
      </el-row>
    </el-form>
    <template #footer>
      <el-button @click="submitForm" type="primary" :disabled="formLoading">确 定</el-button>
      <el-button @click="dialogVisible = false">取 消</el-button>
    </template>
  </Dialog>
</template>
<script setup lang="ts">
import { getIntDictOptions, DICT_TYPE } from '@/utils/dict'
import { SupplierApi, SupplierVO } from '@/api/erp/purchase/supplier'
import { ProductApi, ProductVO } from '@/api/erp/product/product'
import { CommonStatusEnum } from '@/utils/constants'

/** ERP  表单 */
defineOptions({ name: 'SupplierForm' })

const { t } = useI18n() // 国际化
const message = useMessage() // 消息弹窗

const dialogVisible = ref(false) // 弹窗的是否展示
const dialogTitle = ref('') // 弹窗的标题
const formLoading = ref(false) // 表单的加载中：1）修改时的数据加载；2）提交的按钮禁用
const formType = ref('') // 表单的类型：create - 新增；update - 修改
const formData = ref({
  id: undefined as number | undefined,
  name: undefined as string | undefined,
  contact: undefined as string | undefined,
  mobile: undefined as string | undefined,
  telephone: undefined as string | undefined,
  email: undefined as string | undefined,
  fax: undefined as string | undefined,
  remark: undefined as string | undefined,
  status: undefined as number | undefined,
  supplierType: 10 as number | undefined,
  sort: undefined as number | undefined,
  taxNo: undefined as string | undefined,
  taxPercent: undefined as number | undefined,
  bankName: undefined as string | undefined,
  bankAccount: undefined as string | undefined,
  bankAddress: undefined as string | undefined,
  products: [] as Array<{ productId?: number; supplyPrice?: number }>
})
const productList = ref<ProductVO[]>([])
const formRules = reactive({
  name: [{ required: true, message: '名称不能为空', trigger: 'blur' }],
  supplierType: [{ required: true, message: '供应商类型不能为空', trigger: 'change' }],
  status: [{ required: true, message: '开启状态不能为空', trigger: 'blur' }],
  sort: [{ required: true, message: '排序不能为空', trigger: 'blur' }]
})
const formRef = ref() // 表单 Ref

/** 产品下拉只列还没被其他行选走的产品 */
const availableProducts = (currentRow: any) => {
  const picked = new Set(
    formData.value.products.map((p) => p.productId).filter((id) => id != null)
  )
  return productList.value.filter((p) => p.id === currentRow.productId || !picked.has(p.id))
}

const addProductRow = () => {
  formData.value.products.push({ productId: undefined, supplyPrice: undefined })
}

const removeProductRow = (index: number) => {
  formData.value.products.splice(index, 1)
}

/** 打开弹窗 */
const open = async (type: string, id?: number) => {
  dialogVisible.value = true
  dialogTitle.value = t('action.' + type)
  formType.value = type
  resetForm()
  productList.value = await ProductApi.getProductSimpleList()
  formLoading.value = true
  try {
    if (id) {
      formData.value = await SupplierApi.getSupplier(id)
      formData.value.products = (formData.value.products ?? []).map((p) => ({
        productId: p.productId,
        supplyPrice: p.supplyPrice
      }))
    } else {
      formData.value.sort = await SupplierApi.getNextSort()
    }
  } finally {
    formLoading.value = false
  }
}
defineExpose({ open }) // 提供 open 方法，用于打开弹窗

/** 提交表单 */
const emit = defineEmits(['success']) // 定义 success 事件，用于操作成功后的回调
const submitForm = async () => {
  // 校验表单
  await formRef.value.validate()
  // 提交请求
  formLoading.value = true
  try {
    const data = {
      ...formData.value,
      products: formData.value.products
        .filter((p) => p.productId != null)
        .map((p) => ({ productId: p.productId, supplyPrice: p.supplyPrice }))
    } as unknown as SupplierVO
    if (formType.value === 'create') {
      await SupplierApi.createSupplier(data)
      message.success(t('common.createSuccess'))
    } else {
      await SupplierApi.updateSupplier(data)
      message.success(t('common.updateSuccess'))
    }
    dialogVisible.value = false
    // 发送操作成功的事件
    emit('success')
  } finally {
    formLoading.value = false
  }
}

/** 重置表单 */
const resetForm = () => {
  formData.value = {
    id: undefined,
    name: undefined,
    contact: undefined,
    mobile: undefined,
    telephone: undefined,
    email: undefined,
    fax: undefined,
    remark: undefined,
    status: CommonStatusEnum.ENABLE,
    supplierType: 10,
    sort: undefined,
    taxNo: undefined,
    taxPercent: undefined,
    bankName: undefined,
    bankAccount: undefined,
    bankAddress: undefined,
    products: []
  }
  formRef.value?.resetFields()
}
</script>
