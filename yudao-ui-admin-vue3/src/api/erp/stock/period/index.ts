import request from '@/config/axios'

export interface StockPeriodCloseVO {
  id?: number
  period: string
  closed: boolean
  closedTime?: Date
  closedBy?: number
  closedByName?: string
  createTime?: Date
}

export const StockPeriodCloseApi = {
  getPeriodClosePage: async (params: any) => {
    return await request.get({ url: `/erp/stock-period/page`, params })
  },
  closePeriod: async (period: string) => {
    return await request.put({ url: `/erp/stock-period/close`, params: { period } })
  },
  openPeriod: async (period: string) => {
    return await request.put({ url: `/erp/stock-period/open`, params: { period } })
  }
}
