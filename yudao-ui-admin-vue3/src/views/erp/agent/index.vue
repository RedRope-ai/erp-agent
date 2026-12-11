<template>
  <ContentWrap>
    <div class="agent-page">
      <aside class="agent-page__side">
        <div class="agent-page__brand">
          <Icon icon="ep:chat-dot-round" :size="20" />
          <div>
            <div class="agent-page__name">聚源助手</div>
            <div class="agent-page__phase">Agent-1 意图识别</div>
          </div>
        </div>
        <p class="agent-page__desc">
          用当前登录账号问进销存。本阶段先识别意图并拒答越权写操作；库存数字要等数据中台接通后才查。
        </p>
        <div class="agent-page__roadmap">
          <div class="is-now">当前：意图 / 拒答 / 澄清</div>
          <div>后续：只读问数、RAG、记忆、补货草稿确认</div>
        </div>
      </aside>
      <section class="agent-page__main">
        <AgentChatPanel />
      </section>
    </div>
  </ContentWrap>
</template>

<script lang="ts" setup>
import { Icon } from '@/components/Icon'
import AgentChatPanel from './components/AgentChatPanel.vue'

defineOptions({ name: 'ErpAgent' })
</script>

<style scoped lang="scss">
.agent-page {
  display: flex;
  height: calc(100vh - 180px);
  overflow: hidden;
  border: 1px solid var(--el-border-color-lighter);
  border-radius: 8px;
}

.agent-page__side {
  width: 240px;
  padding: 20px 16px;
  background: var(--el-fill-color-extra-light);
  border-right: 1px solid var(--el-border-color-lighter);
}

.agent-page__brand {
  display: flex;
  gap: 10px;
  align-items: flex-start;
  margin-bottom: 12px;
  color: var(--el-color-primary);
}

.agent-page__name {
  font-size: 16px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.agent-page__phase {
  margin-top: 2px;
  font-size: 12px;
  color: var(--el-text-color-secondary);
}

.agent-page__desc {
  margin: 0 0 16px;
  font-size: 13px;
  line-height: 1.6;
  color: var(--el-text-color-regular);
}

.agent-page__roadmap {
  font-size: 12px;
  line-height: 1.7;
  color: var(--el-text-color-secondary);

  .is-now {
    color: var(--el-text-color-primary);
  }
}

.agent-page__main {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
}
</style>
