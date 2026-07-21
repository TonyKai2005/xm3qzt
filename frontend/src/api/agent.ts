import http, { getErrorMessage } from './http'

interface ApiResponse<T> {
  code: number
  message: string
  data: T
}

export interface AgentSummary {
  agentId: number
  agentName: string
  agentType: 'SYSTEM_PRESET' | 'USER_CREATED'
  deleteMode?: 'REMOVE_FROM_USER_LIBRARY' | 'DELETE_USER_AGENT' | 'ADMIN_GLOBAL_DELETE'
  deletable: boolean
  inUserLibrary: boolean
}

export interface ReferencedConversation {
  conversationId: number
  title: string
}

export interface AgentDeleteCheck {
  agentId: number
  agentName: string
  deleteMode: 'REMOVE_FROM_USER_LIBRARY' | 'DELETE_USER_AGENT' | 'ADMIN_GLOBAL_DELETE'
  canDelete: boolean
  reasonCode?: string
  reasonMessage?: string
  referencedConversations: ReferencedConversation[]
  confirmationMessage: string
}

async function withAgentError<T>(operation: () => Promise<T>, fallback: string) {
  try {
    return await operation()
  } catch (error) {
    throw new Error(getErrorMessage(error, fallback))
  }
}

export function listAgents(keyword = '') {
  return withAgentError(async () => {
    const response = await http.get<ApiResponse<AgentSummary[]>>('/api/v1/agents', {
      params: keyword ? { q: keyword } : undefined
    })
    return response.data.data || []
  }, 'Agent列表加载失败')
}

export function listAgentCatalog(keyword = '') {
  return withAgentError(async () => {
    const response = await http.get<ApiResponse<AgentSummary[]>>('/api/v1/agents/catalog', {
      params: keyword ? { q: keyword } : undefined
    })
    return response.data.data || []
  }, '系统Agent库加载失败')
}

export function addAgentToLibrary(agentId: number) {
  return withAgentError(async () => {
    await http.post(`/api/v1/agents/${agentId}/library`)
  }, 'Agent添加失败')
}

export function getAgentDeleteCheck(agentId: number) {
  return withAgentError(async () => {
    const response = await http.get<ApiResponse<AgentDeleteCheck>>(
      `/api/v1/agents/${agentId}/delete-check`
    )
    return response.data.data
  }, '无法检查Agent删除条件')
}

export function deleteAgent(agentId: number) {
  return withAgentError(async () => {
    await http.delete(`/api/v1/agents/${agentId}`)
  }, 'Agent删除失败')
}
