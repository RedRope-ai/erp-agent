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
  '我是聚源进销存助手。可以说「主仓鼠标还有多少」「哪些货低于安全库存」「2026-11 关不了账」。自动审核/关账会被拒绝。查数能力下一阶段接通。'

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
