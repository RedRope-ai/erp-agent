import agentRequest from './request'

export interface AgentChatReqVO {
  message: string
  sessionId?: string
  probeErp?: boolean
}

export interface AgentChatRespVO {
  sessionId: string
  reply: string
  intent: string
  citations: any[]
  pendingAction: Record<string, any> | null
  traceId?: string | null
}

export const ErpAgentApi = {
  chat: async (data: AgentChatReqVO) => {
    return await agentRequest.post<AgentChatRespVO>({ url: '/api/v1/chat', data })
  }
}
