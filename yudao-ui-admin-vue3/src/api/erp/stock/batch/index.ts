import request from '@/config/axios'

export interface StockBatchVO {
  id: number
  productId: number
  warehouseId: number
  batchNo: string
  count: number
}

export const StockBatchApi = {
  getStockBatchSimpleList: async (productId: number, warehouseId: number) => {
    return await request.get({
      url: `/erp/stock-batch/simple-list`,
      params: { productId, warehouseId }
    })
  }
}
