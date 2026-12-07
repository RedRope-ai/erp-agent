import request from '@/config/axios'

export interface SerialNumberVO {
  id: number
  serialNo: string
  productId: number
  warehouseId: number
  batchNo?: string
  status: number
  createTime?: Date
  productName?: string
  unitName?: string
  warehouseName?: string
}

export const SerialNumberApi = {
  getInStockList: async (productId: number, warehouseId: number) => {
    return await request.get({
      url: `/erp/serial-number/in-stock-list`,
      params: { productId, warehouseId }
    })
  },

  getSerialNumberPage: async (params: any) => {
    return await request.get({ url: `/erp/serial-number/page`, params })
  }
}
