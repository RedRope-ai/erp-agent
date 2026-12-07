<template>
  <el-card shadow="never">
    <div class="flex items-center">
      <el-avatar :src="avatar" :size="56">
        <img src="@/assets/imgs/avatar.svg" alt="" />
      </el-avatar>
      <div class="ml-16px">
        <div class="text-20px">{{ t('workplace.welcome') }}，{{ username }}</div>
        <div class="mt-8px text-14px text-gray-500">{{ t('workplace.toady') }}</div>
      </div>
    </div>
  </el-card>

  <el-card shadow="never" class="mt-8px">
    <template #header>
      <span>{{ t('workplace.shortcutOperation') }}</span>
    </template>
    <el-row>
      <el-col v-for="item in shortcut" :key="item.name" :span="8" class="mb-16px">
        <div class="flex items-center">
          <Icon :icon="item.icon" class="mr-8px" :style="{ color: item.color }" />
          <el-link type="default" :underline="false" @click="router.push(item.url)">
            {{ item.name }}
          </el-link>
        </div>
      </el-col>
    </el-row>
  </el-card>
</template>
<script lang="ts" setup>
import { useUserStore } from '@/store/modules/user'

defineOptions({ name: 'Index' })

const { t } = useI18n()
const router = useRouter()
const userStore = useUserStore()
const avatar = userStore.getUser.avatar
const username = userStore.getUser.nickname

const shortcut = [
  { name: 'ERP 首页', icon: 'ep:home-filled', url: '/erp/home', color: '#3fb27f' },
  { name: '销售订单', icon: 'ep:document', url: '/erp/sale/order', color: '#409eff' },
  { name: '采购订单', icon: 'ep:document-checked', url: '/erp/purchase/order', color: '#e6a23c' },
  { name: '产品库存', icon: 'ep:box', url: '/erp/stock/stock', color: '#1b3a5f' },
  { name: '仓库信息', icon: 'ep:office-building', url: '/erp/stock/warehouse', color: '#2a9b8f' },
  { name: '产品信息', icon: 'ep:goods', url: '/erp/product/product', color: '#606266' }
]
</script>
