<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  addAgentToLibrary,
  deleteAgent,
  getAgentDeleteCheck,
  listAgentCatalog,
  listAgents,
  type AgentDeleteCheck,
  type AgentSummary
} from '../api/agent'
import { useAuthStore } from '../stores/auth'

const router = useRouter()
const authStore = useAuthStore()
const agents = ref<AgentSummary[]>([])
const catalog = ref<AgentSummary[]>([])
const search = ref('')
const catalogSearch = ref('')
const loading = ref(false)
const catalogLoading = ref(false)
const showCatalog = ref(false)
const notice = ref('')
const noticeKind = ref<'success' | 'error'>('success')
const checkingAgentId = ref<number>()
const addingAgentId = ref<number>()
const deleteCheck = ref<AgentDeleteCheck>()
const deleting = ref(false)

function showNotice(text: string, kind: 'success' | 'error' = 'success') {
  notice.value = text
  noticeKind.value = kind
}

function errorText(error: unknown, fallback: string) {
  return error instanceof Error && error.message ? error.message : fallback
}

async function loadAgents() {
  loading.value = true
  try {
    agents.value = await listAgents(search.value.trim())
  } catch (error) {
    showNotice(errorText(error, 'Agent列表加载失败'), 'error')
  } finally {
    loading.value = false
  }
}

async function loadCatalog() {
  catalogLoading.value = true
  try {
    catalog.value = await listAgentCatalog(catalogSearch.value.trim())
  } catch (error) {
    showNotice(errorText(error, '系统Agent库加载失败'), 'error')
  } finally {
    catalogLoading.value = false
  }
}

async function toggleCatalog() {
  showCatalog.value = !showCatalog.value
  if (showCatalog.value) await loadCatalog()
}

async function addToLibrary(agent: AgentSummary) {
  if (addingAgentId.value) return
  addingAgentId.value = agent.agentId
  try {
    await addAgentToLibrary(agent.agentId)
    showNotice(`${agent.agentName} 已加入我的Agent`)
    await Promise.all([loadAgents(), loadCatalog()])
  } catch (error) {
    showNotice(errorText(error, 'Agent添加失败'), 'error')
  } finally {
    addingAgentId.value = undefined
  }
}

async function openDelete(agent: AgentSummary) {
  if (!agent.deletable || checkingAgentId.value) return
  checkingAgentId.value = agent.agentId
  notice.value = ''
  try {
    deleteCheck.value = await getAgentDeleteCheck(agent.agentId)
  } catch (error) {
    showNotice(errorText(error, '无法检查Agent删除条件'), 'error')
  } finally {
    checkingAgentId.value = undefined
  }
}

function closeDelete() {
  if (!deleting.value) deleteCheck.value = undefined
}

async function confirmDelete() {
  const check = deleteCheck.value
  if (!check?.canDelete || deleting.value) return
  deleting.value = true
  try {
    await deleteAgent(check.agentId)
    showNotice(check.deleteMode === 'REMOVE_FROM_USER_LIBRARY'
      ? `${check.agentName} 已从我的Agent移除`
      : `${check.agentName} 已删除`)
    deleteCheck.value = undefined
    await Promise.all([loadAgents(), showCatalog.value ? loadCatalog() : Promise.resolve()])
  } catch (error) {
    showNotice(errorText(error, 'Agent删除失败'), 'error')
  } finally {
    deleting.value = false
  }
}

function modeLabel(mode?: AgentDeleteCheck['deleteMode']) {
  if (mode === 'REMOVE_FROM_USER_LIBRARY') return '仅从我的Agent中移除，系统库仍会保留'
  if (mode === 'ADMIN_GLOBAL_DELETE') return '管理员全局删除，所有用户将不可再使用'
  return '删除自己创建的Agent'
}

async function logout() {
  await authStore.logout()
  await router.push('/login')
}

onMounted(loadAgents)
</script>

<template>
  <main class="workspace">
    <header class="topbar">
      <div><span class="brand-mark">企</span><strong>企智通</strong><small>Agent 工作台</small></div>
      <div class="top-actions">
        <span class="role">{{ authStore.profile?.role === 'ADMIN' ? '管理员' : '普通用户' }}</span>
        <button class="ghost" type="button" @click="logout">退出登录</button>
      </div>
    </header>

    <section class="hero">
      <div><p class="eyebrow">MY AGENT LIBRARY</p><h1>我的 Agent</h1><p>管理已使用的系统 Agent，以及你自己创建的智能助手。</p></div>
      <div class="hero-actions">
        <button class="catalog-button" type="button" @click="router.push('/conversation')">开始对话</button>
        <button class="catalog-button" type="button" @click="toggleCatalog">{{ showCatalog ? '返回我的Agent' : '浏览系统Agent库' }}</button>
      </div>
    </section>

    <p v-if="notice" :class="['notice', noticeKind]" role="status">{{ notice }}</p>

    <section v-if="!showCatalog" class="content-card">
      <div class="section-heading">
        <div><h2>已使用的 Agent</h2><span>{{ agents.length }} 个</span></div>
        <form @submit.prevent="loadAgents"><input v-model="search" placeholder="搜索我的Agent" /><button type="submit">搜索</button></form>
      </div>
      <p v-if="loading" class="empty">正在加载…</p>
      <p v-else-if="agents.length === 0" class="empty">暂无Agent，可前往系统Agent库添加。</p>
      <div v-else class="agent-grid">
        <article v-for="agent in agents" :key="agent.agentId" class="agent-card">
          <div class="agent-icon">AI</div>
          <div class="agent-info"><span>{{ agent.agentType === 'SYSTEM_PRESET' ? '系统预置' : '个人创建' }}</span><h3>{{ agent.agentName }}</h3><p>{{ agent.deleteMode === 'REMOVE_FROM_USER_LIBRARY' ? '可从个人列表移除' : '由你管理的智能助手' }}</p></div>
          <button class="danger" type="button" :disabled="!agent.deletable || checkingAgentId === agent.agentId" @click="openDelete(agent)">{{ checkingAgentId === agent.agentId ? '检查中…' : '删除' }}</button>
        </article>
      </div>
    </section>

    <section v-else class="content-card">
      <div class="section-heading">
        <div><h2>系统 Agent 库</h2><span>{{ catalog.length }} 个</span></div>
        <form @submit.prevent="loadCatalog"><input v-model="catalogSearch" placeholder="全局搜索系统Agent" /><button type="submit">搜索</button></form>
      </div>
      <p v-if="catalogLoading" class="empty">正在加载…</p>
      <p v-else-if="catalog.length === 0" class="empty">没有匹配的系统Agent。</p>
      <div v-else class="agent-grid">
        <article v-for="agent in catalog" :key="agent.agentId" class="agent-card">
          <div class="agent-icon system">S</div>
          <div class="agent-info"><span>系统预置</span><h3>{{ agent.agentName }}</h3><p>{{ agent.inUserLibrary ? '已在我的Agent中' : '可添加到个人工作台' }}</p></div>
          <div class="card-actions">
            <button v-if="!agent.inUserLibrary" type="button" :disabled="addingAgentId === agent.agentId" @click="addToLibrary(agent)">{{ addingAgentId === agent.agentId ? '添加中…' : '添加' }}</button>
            <button v-if="agent.deletable" class="danger" type="button" :disabled="checkingAgentId === agent.agentId" @click="openDelete(agent)">删除</button>
          </div>
        </article>
      </div>
    </section>

    <div v-if="deleteCheck" class="modal-backdrop" @click.self="closeDelete">
      <section class="modal" role="dialog" aria-modal="true" aria-labelledby="delete-title">
        <div class="warning-icon">!</div>
        <h2 id="delete-title">{{ deleteCheck.confirmationMessage }}</h2>
        <p class="mode-hint">{{ modeLabel(deleteCheck.deleteMode) }}</p>
        <div v-if="!deleteCheck.canDelete" class="blocked">
          <strong>当前不能删除</strong>
          <p>{{ deleteCheck.reasonMessage }}</p>
          <ul><li v-for="item in deleteCheck.referencedConversations" :key="item.conversationId">{{ item.title }}</li></ul>
        </div>
        <div class="modal-actions"><button class="ghost" type="button" :disabled="deleting" @click="closeDelete">取消</button><button class="danger confirm" type="button" :disabled="!deleteCheck.canDelete || deleting" @click="confirmDelete">{{ deleting ? '删除中…' : '确认删除' }}</button></div>
      </section>
    </div>
  </main>
</template>

<style scoped>
.workspace { min-height: 100vh; padding-bottom: 64px; background: #f3f6fb; color: #172033; }
.topbar { height: 72px; display: flex; align-items: center; justify-content: space-between; padding: 0 clamp(24px, 5vw, 72px); border-bottom: 1px solid #dfe6ef; background: #fff; }
.topbar > div { display: flex; align-items: center; gap: 12px; }.topbar small { color: #718096; }.brand-mark { width: 36px; height: 36px; display: grid; place-items: center; border-radius: 11px; color: #fff; background: linear-gradient(135deg, #2563eb, #0891b2); font-weight: 900; }.top-actions { display: flex; align-items: center; gap: 12px; }.role { padding: 7px 11px; border-radius: 999px; color: #1d4ed8; background: #eff6ff; font-size: 13px; font-weight: 750; }
.hero { display: flex; align-items: end; justify-content: space-between; gap: 24px; padding: 54px clamp(24px, 7vw, 104px) 34px; color: #fff; background: radial-gradient(circle at 82% 18%, #2dd4bf55, transparent 32%), linear-gradient(120deg, #122653, #245da5 62%, #0f766e); }.hero h1 { margin: 6px 0 10px; font-size: clamp(40px, 5vw, 64px); }.hero p { margin: 0; color: #dbeafe; }.eyebrow { color: #99f6e4 !important; font-size: 12px; font-weight: 850; letter-spacing: .18em; }
button { min-height: 40px; padding: 0 15px; border: 1px solid #cbd5e1; border-radius: 10px; color: #244164; background: #fff; font-weight: 750; cursor: pointer; }.catalog-button { border-color: #ffffff55; color: #fff; background: #ffffff16; }.ghost { background: #f8fafc; }button:disabled { cursor: not-allowed; opacity: .5; }
.hero-actions { display: flex; gap: 10px; }
.notice { width: min(1180px, calc(100% - 48px)); margin: 24px auto 0; padding: 12px 15px; border-radius: 12px; font-weight: 700; }.notice.success { color: #116b35; background: #eaf8ef; }.notice.error { color: #b42318; background: #fff0ed; }
.content-card { width: min(1180px, calc(100% - 48px)); margin: 28px auto 0; padding: 28px; border: 1px solid #e0e6ef; border-radius: 20px; background: #fff; box-shadow: 0 18px 44px #1720330d; }.section-heading { display: flex; align-items: center; justify-content: space-between; gap: 20px; margin-bottom: 22px; }.section-heading > div { display: flex; align-items: center; gap: 12px; }.section-heading h2 { margin: 0; }.section-heading span { color: #64748b; }.section-heading form { display: flex; gap: 8px; }.section-heading input { min-width: 240px; height: 42px; padding: 0 13px; border: 1px solid #cbd5e1; border-radius: 10px; }
.agent-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(290px, 1fr)); gap: 14px; }.agent-card { display: grid; grid-template-columns: auto 1fr auto; align-items: center; gap: 15px; min-width: 0; padding: 18px; border: 1px solid #e1e7ef; border-radius: 15px; background: #fbfcfe; }.agent-icon { width: 46px; height: 46px; display: grid; place-items: center; border-radius: 13px; color: #fff; background: linear-gradient(135deg, #2563eb, #0891b2); font-weight: 900; }.agent-icon.system { background: linear-gradient(135deg, #7c3aed, #2563eb); }.agent-info { min-width: 0; }.agent-info span { color: #64748b; font-size: 12px; font-weight: 750; }.agent-info h3 { margin: 4px 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }.agent-info p { margin: 0; color: #718096; font-size: 13px; }.card-actions { display: flex; gap: 7px; }.danger { border-color: #fecaca; color: #b42318; background: #fff5f3; }.empty { padding: 42px 0; text-align: center; color: #718096; }
.modal-backdrop { position: fixed; inset: 0; z-index: 10; display: grid; place-items: center; padding: 20px; background: #0f172a99; }.modal { width: min(100%, 520px); padding: 30px; border-radius: 20px; background: #fff; box-shadow: 0 32px 80px #0005; }.warning-icon { width: 46px; height: 46px; display: grid; place-items: center; border-radius: 50%; color: #b42318; background: #fee2e2; font-size: 25px; font-weight: 900; }.modal h2 { margin: 18px 0 8px; font-size: 23px; }.mode-hint { margin: 0; color: #64748b; line-height: 1.6; }.blocked { margin-top: 18px; padding: 14px; border: 1px solid #fecaca; border-radius: 12px; color: #991b1b; background: #fff5f3; }.blocked p { margin: 6px 0; }.blocked ul { margin-bottom: 0; }.modal-actions { display: flex; justify-content: flex-end; gap: 10px; margin-top: 24px; }.confirm { min-width: 110px; }
@media (max-width: 720px) { .topbar small, .role { display: none; }.hero { align-items: start; flex-direction: column; }.hero-actions { flex-wrap: wrap; }.section-heading { align-items: stretch; flex-direction: column; }.section-heading form { display: grid; grid-template-columns: 1fr auto; }.section-heading input { min-width: 0; }.agent-card { grid-template-columns: auto 1fr; }.agent-card > button, .card-actions { grid-column: 1 / -1; justify-content: flex-end; } }
</style>
