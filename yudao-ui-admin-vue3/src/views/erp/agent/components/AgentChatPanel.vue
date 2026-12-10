<template>
  <div class="agent-chat" :class="{ 'is-compact': compact }">
    <el-scrollbar ref="scrollRef" class="agent-chat__list">
      <div class="agent-chat__inner">
        <div
          v-for="item in store.messages"
          :key="item.id"
          class="agent-msg"
          :class="'is-' + item.role"
        >
          <div class="agent-msg__bubble">
            <div class="agent-msg__text">{{ item.content }}</div>
            <div v-if="item.intent && item.role === 'assistant'" class="agent-msg__meta">
              {{ item.intent }}
            </div>
          </div>
        </div>
        <div v-if="store.sending" class="agent-msg is-assistant">
          <div class="agent-msg__bubble agent-msg__bubble--pending">正在查询…</div>
        </div>
      </div>
    </el-scrollbar>

    <div class="agent-chat__hints">
      <el-button size="small" plain :disabled="store.sending" @click="sendHello">你好</el-button>
      <el-button size="small" plain :disabled="store.sending" @click="probeStock">
        探测库存连通
      </el-button>
    </div>

    <div class="agent-chat__composer">
      <el-input
        v-model="draft"
        type="textarea"
        :autosize="{ minRows: compact ? 2 : 3, maxRows: 6 }"
        placeholder="输入问题，Enter 发送，Shift+Enter 换行"
        :disabled="store.sending"
        @keydown="onKeydown"
      />
      <el-button type="primary" :loading="store.sending" :disabled="!draft.trim()" @click="send">
        发送
      </el-button>
    </div>
  </div>
</template>

<script lang="ts" setup>
import { nextTick, watch } from 'vue'
import { useErpAgentStore } from '@/store/modules/erpAgent'

defineProps<{ compact?: boolean }>()

const store = useErpAgentStore()
store.ensureWelcome()

const draft = ref('')
const scrollRef = ref()

const scrollToBottom = async () => {
  await nextTick()
  const bar = scrollRef.value
  if (bar?.setScrollTop) {
    bar.setScrollTop(Number.MAX_SAFE_INTEGER)
  }
}

watch(
  () => store.messages.length,
  () => scrollToBottom()
)

const send = async () => {
  const text = draft.value
  draft.value = ''
  await store.send(text)
}

const sendHello = () => store.send('你好')
const probeStock = () => store.send('探测库存连通', true)

const onKeydown = (e: KeyboardEvent) => {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    send()
  }
}
</script>

<style scoped lang="scss">
.agent-chat {
  display: flex;
  flex-direction: column;
  height: 100%;
  min-height: 0;
  background: var(--el-bg-color);
}

.agent-chat__list {
  flex: 1;
  min-height: 0;
}

.agent-chat__inner {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 16px;
}

.agent-msg {
  display: flex;

  &.is-user {
    justify-content: flex-end;
  }

  &.is-assistant {
    justify-content: flex-start;
  }
}

.agent-msg__bubble {
  max-width: 86%;
  padding: 8px 12px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--el-text-color-primary);
  word-break: break-word;
  background: var(--el-fill-color-light);
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}

.is-user .agent-msg__bubble {
  color: var(--el-color-white);
  background: var(--el-color-primary);
  border-color: var(--el-color-primary);
}

.agent-msg__bubble--pending {
  color: var(--el-text-color-secondary);
}

.agent-msg__meta {
  margin-top: 4px;
  font-size: 11px;
  color: var(--el-text-color-secondary);
}

.is-user .agent-msg__meta {
  color: rgb(255 255 255 / 75%);
}

.agent-chat__hints {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 0 16px 8px;
}

.agent-chat__composer {
  display: flex;
  gap: 8px;
  align-items: flex-end;
  padding: 12px 16px 16px;
  border-top: 1px solid var(--el-border-color-lighter);
}

.agent-chat.is-compact .agent-chat__inner {
  padding: 12px;
}
</style>
