<template>
  <Teleport to="body">
    <button
      v-if="showFab"
      class="agent-fab"
      type="button"
      :style="fabStyle"
      title="智能助手"
      aria-label="智能助手"
      @click.prevent
      @pointerdown="onFabPointerDown"
    >
      <Icon icon="ep:chat-dot-round" :size="22" />
    </button>

    <div v-if="showPanel" class="agent-dock" :style="dockStyle">
      <div class="agent-dock__header" @pointerdown="onDockPointerDown">
        <div class="agent-dock__title">
          <Icon icon="ep:chat-dot-round" :size="16" />
          <span>聚源助手</span>
          <el-tag size="small" type="info" effect="plain">骨架</el-tag>
        </div>
        <div class="agent-dock__actions">
          <el-button link @click.stop="goFullPage" title="在导航中打开">
            <Icon icon="ep:full-screen" :size="14" />
          </el-button>
          <el-button link @click.stop="store.closePanel" title="关闭">
            <Icon icon="ep:close" :size="14" />
          </el-button>
        </div>
      </div>
      <div class="agent-dock__body">
        <AgentChatPanel compact />
      </div>
    </div>
  </Teleport>
</template>

<script lang="ts" setup>
import { computed, onMounted, onUnmounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Icon } from '@/components/Icon'
import { checkPermi } from '@/utils/permission'
import { useErpAgentStore } from '@/store/modules/erpAgent'
import AgentChatPanel from './AgentChatPanel.vue'

defineOptions({ name: 'AgentFloatBall' })

const FAB_KEY = 'erp-agent-fab-pos'
const DOCK_KEY = 'erp-agent-dock-pos'
const FAB_SIZE = 52
const DOCK_W = 400
const DOCK_H = 560

const route = useRoute()
const router = useRouter()
const store = useErpAgentStore()

const onAgentPage = computed(() => String(route.path).includes('/erp/agent'))
const allowed = computed(() => checkPermi(['erp:agent:query']))
const showFab = computed(() => allowed.value && !onAgentPage.value)
const showPanel = computed(() => allowed.value && !onAgentPage.value && store.panelOpen)

const fab = ref({ x: 0, y: 0 })
const dock = ref({ x: 0, y: 0 })

const clamp = (x: number, y: number, w: number, h: number) => {
  const maxX = Math.max(8, window.innerWidth - w - 8)
  const maxY = Math.max(8, window.innerHeight - h - 8)
  return {
    x: Math.min(maxX, Math.max(8, x)),
    y: Math.min(maxY, Math.max(8, y))
  }
}

const defaultFab = () =>
  clamp(window.innerWidth - FAB_SIZE - 24, window.innerHeight - FAB_SIZE - 96, FAB_SIZE, FAB_SIZE)

const defaultDock = () =>
  clamp(window.innerWidth - DOCK_W - 24, window.innerHeight - DOCK_H - 88, DOCK_W, DOCK_H)

const loadPos = (key: string, fallback: () => { x: number; y: number }, w: number, h: number) => {
  try {
    const raw = localStorage.getItem(key)
    if (raw) {
      const parsed = JSON.parse(raw)
      if (typeof parsed.x === 'number' && typeof parsed.y === 'number') {
        return clamp(parsed.x, parsed.y, w, h)
      }
    }
  } catch {
    /* ignore */
  }
  return fallback()
}

const savePos = (key: string, pos: { x: number; y: number }) => {
  localStorage.setItem(key, JSON.stringify(pos))
}

const fabStyle = computed(() => ({ left: fab.value.x + 'px', top: fab.value.y + 'px' }))
const dockStyle = computed(() => ({ left: dock.value.x + 'px', top: dock.value.y + 'px' }))

const bindDrag = (
  e: PointerEvent,
  pos: { value: { x: number; y: number } },
  size: { w: number; h: number },
  key: string,
  onClick?: () => void
) => {
  if ((e.target as HTMLElement).closest('.agent-dock__actions')) {
    return
  }
  e.preventDefault()
  const startX = e.clientX
  const startY = e.clientY
  const orig = { ...pos.value }
  let moved = false
  const onMove = (ev: PointerEvent) => {
    const dx = ev.clientX - startX
    const dy = ev.clientY - startY
    if (Math.abs(dx) + Math.abs(dy) > 6) {
      moved = true
    }
    pos.value = clamp(orig.x + dx, orig.y + dy, size.w, size.h)
  }
  const onUp = () => {
    window.removeEventListener('pointermove', onMove)
    window.removeEventListener('pointerup', onUp)
    savePos(key, pos.value)
    if (!moved && onClick) {
      onClick()
    }
  }
  window.addEventListener('pointermove', onMove)
  window.addEventListener('pointerup', onUp)
}

const onFabPointerDown = (e: PointerEvent) => {
  bindDrag(e, fab, { w: FAB_SIZE, h: FAB_SIZE }, FAB_KEY, () => store.togglePanel())
}

const onDockPointerDown = (e: PointerEvent) => {
  bindDrag(e, dock, { w: DOCK_W, h: DOCK_H }, DOCK_KEY)
}

const goFullPage = () => {
  store.closePanel()
  router.push({ path: '/erp/agent' })
}

const onResize = () => {
  fab.value = clamp(fab.value.x, fab.value.y, FAB_SIZE, FAB_SIZE)
  dock.value = clamp(dock.value.x, dock.value.y, DOCK_W, DOCK_H)
}

onMounted(() => {
  fab.value = loadPos(FAB_KEY, defaultFab, FAB_SIZE, FAB_SIZE)
  dock.value = loadPos(DOCK_KEY, defaultDock, DOCK_W, DOCK_H)
  window.addEventListener('resize', onResize)
})

onUnmounted(() => {
  window.removeEventListener('resize', onResize)
})

watch(onAgentPage, (onPage) => {
  if (onPage) {
    store.closePanel()
  }
})
</script>

<style scoped lang="scss">
.agent-fab {
  position: fixed;
  z-index: 1500;
  display: flex;
  width: 52px;
  height: 52px;
  padding: 0;
  color: var(--el-color-white);
  cursor: grab;
  background: var(--el-color-primary);
  border: 0;
  border-radius: 50%;
  box-shadow: var(--el-box-shadow-light);
  align-items: center;
  justify-content: center;
  touch-action: none;

  &:hover {
    background: var(--el-color-primary-light-3);
  }

  &:active {
    cursor: grabbing;
  }
}

.agent-dock {
  position: fixed;
  z-index: 1501;
  display: flex;
  width: 400px;
  height: 560px;
  overflow: hidden;
  background: var(--el-bg-color);
  border: 1px solid var(--el-border-color);
  border-radius: 8px;
  box-shadow: var(--el-box-shadow);
  flex-direction: column;
  touch-action: none;
}

.agent-dock__header {
  display: flex;
  height: 44px;
  padding: 0 8px 0 12px;
  cursor: grab;
  user-select: none;
  border-bottom: 1px solid var(--el-border-color-lighter);
  align-items: center;
  justify-content: space-between;

  &:active {
    cursor: grabbing;
  }
}

.agent-dock__title {
  display: flex;
  gap: 6px;
  align-items: center;
  font-size: 14px;
  font-weight: 600;
  color: var(--el-text-color-primary);
}

.agent-dock__actions {
  display: flex;
  align-items: center;
}

.agent-dock__body {
  flex: 1;
  min-height: 0;
}
</style>
