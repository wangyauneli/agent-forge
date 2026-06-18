import { createRouter, createWebHistory } from 'vue-router'

const routes = [
  {
    path: '/',
    component: () => import('../layouts/MainLayout.vue'),
    redirect: '/chat',
    children: [
      { path: 'chat', name: 'Chat', component: () => import('../views/chat/ChatView.vue'), meta: { title: '智能对话' } },
      { path: 'agent', name: 'Agent', component: () => import('../views/agent/AgentView.vue'), meta: { title: 'Agent 管理' } },
      { path: 'knowledge', name: 'Knowledge', component: () => import('../views/knowledge/KnowledgeView.vue'), meta: { title: '知识库管理' } },
      { path: 'tools', name: 'Tools', component: () => import('../views/tools/ToolsView.vue'), meta: { title: '工具管理' } },
      { path: 'monitor', name: 'Monitor', component: () => import('../views/monitor/MonitorView.vue'), meta: { title: '监控面板' } },
    ]
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
})

export default router
