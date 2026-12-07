import request from '@/config/axios'

export interface SerialNumberVO {
  id: number
  serialNo: string
  productId: number
  warehouseId: number
  batchNo?: string
  status: number
}

export const SerialNumberApi = {
  getInStockList: async (productId: number, warehouseId: number) => {
    return await request.get({
      url: `/erp/serial-number/in-stock-list`,
      params: { productId, warehouseId }
    })
  }
}
