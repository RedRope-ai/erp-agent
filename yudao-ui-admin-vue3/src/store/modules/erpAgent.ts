import { defineStore } from 'pinia'
import { store } from '@/store'
import { ErpAgentApi } from '@/api/erp/agent'

export interface AgentChatMessage {
  id: string
  role: 'user' | 'assistant'
  content: string
  intent?: string
}

const welcome =
  '我是聚源进销存助手。当前是工程骨架阶段：可以打个招呼，或点「探测库存连通」验证登录权限。后续会按阶段接入库存问数、预警解读、补货草稿等。'

const newId = () =>
  typeof crypto !== 'undefined' && crypto.randomUUID
    ? crypto.randomUUID()
    : `${Date.now()}-${Math.random().toString(16).slice(2)}`

export const useErpAgentStore = defineStore('erp-agent', {
  state: () => ({
    sessionId: '',
    messages: [] as AgentChatMessage[],
    sending: false,
    panelOpen: false
  }),
  actions: {
    ensureWelcome() {
      if (this.messages.length === 0) {
        this.messages.push({ id: newId(), role: 'assistant', content: welcome })
      }
    },
    openPanel() {
      this.ensureWelcome()
      this.panelOpen = true
    },
    closePanel() {
      this.panelOpen = false
    },
    togglePanel() {
      if (this.panelOpen) {
        this.closePanel()
      } else {
        this.openPanel()
      }
    },
    async send(text: string, probeErp = false) {
      const content = text.trim()
      if (!content || this.sending) {
        return
      }
      this.ensureWelcome()
      if (!this.sessionId) {
        this.sessionId = newId()
      }
      this.messages.push({ id: newId(), role: 'user', content })
      this.sending = true
      try {
        const res = await ErpAgentApi.chat({
          message: content,
          sessionId: this.sessionId,
          probeErp
        })
        if (res.sessionId) {
          this.sessionId = res.sessionId
        }
        this.messages.push({
          id: newId(),
          role: 'assistant',
          content: res.reply || '（无回复）',
          intent: res.intent
        })
      } catch (e: any) {
        this.messages.push({
          id: newId(),
          role: 'assistant',
          content: e?.message || '助手暂时不可用'
        })
      } finally {
        this.sending = false
      }
    }
  }
})

export const useErpAgentStoreWithOut = () => {
  return useErpAgentStore(store)
}
