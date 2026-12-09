import request from '@/config/axios'

export interface StockWarningVO {
  productId: number
  productName: string
  unitName?: string
  minStock: number
  count: number
  available: number
  shortage: number
}

export interface StockInOutVO {
  productId: number
  productName: string
  warehouseId: number
  warehouseName: string
  openingCount: number
  inCount: number
  outCount: number
  closingCount: number
}

export const StockReportApi = {
  getWarningList: async () => {
    return await request.get({ url: '/erp/stock-report/warning' })
  },
  getInOutSummary: async (params: any) => {
    return await request.get({ url: '/erp/stock-report/in-out', params })
  }
}
