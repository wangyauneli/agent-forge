<template>
  <div class="monitor-view">
    <!-- KPI Cards -->
    <div class="kpi-grid">
      <div v-for="card in stats" :key="card.label" class="kpi-card">
        <div class="kpi-icon" :style="{ background: card.bg }">
          <el-icon :size="20" :color="card.color"><component :is="card.icon" /></el-icon>
        </div>
        <div class="kpi-body">
          <div class="kpi-value" :style="{ color: card.color }">{{ card.value }}</div>
          <div class="kpi-label">{{ card.label }}</div>
        </div>
      </div>
    </div>

    <!-- Service Status + Recent Chats -->
    <div class="content-grid">
      <div class="content-card">
        <div class="card-header">
          <h3>服务状态</h3>
          <el-tag type="success" size="small" effect="plain">全部在线</el-tag>
        </div>
        <div class="service-list">
          <div v-for="svc in services" :key="svc.name" class="service-row">
            <div class="service-info">
              <span class="status-dot" :class="svc.status === 'UP' ? 'online' : 'offline'"></span>
              <span class="service-name">{{ svc.name }}</span>
            </div>
            <div class="service-meta">
              <span class="service-uptime">{{ svc.uptime }}</span>
              <el-tag :type="svc.status === 'UP' ? 'success' : 'danger'" size="small" effect="dark" round>
                {{ svc.status }}
              </el-tag>
            </div>
          </div>
        </div>
      </div>

      <div class="content-card">
        <div class="card-header">
          <h3>最近对话</h3>
          <el-button text size="small" type="primary">查看全部</el-button>
        </div>
        <div class="chat-list">
          <div v-for="chat in recentChats" :key="chat.conversationId" class="chat-row">
            <div class="chat-icon">
              <el-icon :size="16"><ChatDotRound /></el-icon>
            </div>
            <div class="chat-body">
              <div class="chat-id">{{ chat.conversationId }}</div>
              <div class="chat-preview">{{ chat.lastMessage }}</div>
            </div>
            <div class="chat-time">{{ chat.time }}</div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref } from 'vue'

const stats = ref([
  { label: '今日对话', value: '128', color: '#0369A1', bg: '#E0F2FE', icon: 'ChatDotRound' },
  { label: '工具调用', value: '356', color: '#16A34A', bg: '#DCFCE7', icon: 'SetUp' },
  { label: '知识库文档', value: '42', color: '#D97706', bg: '#FEF3C7', icon: 'Document' },
  { label: '平均响应', value: '2.3s', color: '#DC2626', bg: '#FEE2E2', icon: 'Timer' },
])

const services = ref([
  { name: 'API Gateway', status: 'UP', uptime: '7d 12h' },
  { name: '银企工具服务', status: 'UP', uptime: '7d 12h' },
  { name: 'Python Agent Harness', status: 'UP', uptime: '7d 12h' },
  { name: '知识库服务', status: 'UP', uptime: '7d 12h' },
  { name: '数据服务', status: 'UP', uptime: '7d 12h' },
])

const recentChats = ref([
  { conversationId: 'conv-001', lastMessage: '付款单 PAY20240101001 超时，需要诊断原因...', time: '10:30' },
  { conversationId: 'conv-002', lastMessage: '查询工商银行银企直联系统状态...', time: '10:15' },
  { conversationId: 'conv-003', lastMessage: '分析 2024-01-15 的 ERROR 级别日志...', time: '09:45' },
  { conversationId: 'conv-004', lastMessage: '付款单 PAY20240101003 失败，尝试重发...', time: '09:20' },
])
</script>

<style lang="scss" scoped>
.monitor-view {
  display: flex;
  flex-direction: column;
  gap: var(--space-5);
}

/* ── KPI Cards ─────────────────────────────────────────────── */
.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: var(--space-4);
}

.kpi-card {
  display: flex;
  align-items: center;
  gap: var(--space-4);
  padding: var(--space-5);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  transition: all var(--transition-fast);

  &:hover {
    box-shadow: var(--shadow-md);
    transform: translateY(-1px);
  }
}

.kpi-icon {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.kpi-value {
  font-size: var(--font-size-2xl);
  font-weight: var(--font-weight-extra);
  letter-spacing: -0.02em;
  line-height: 1;
}

.kpi-label {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  margin-top: var(--space-1);
  font-weight: var(--font-weight-medium);
}

/* ── Content Grid ──────────────────────────────────────────── */
.content-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: var(--space-4);
}

.content-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--space-4) var(--space-5);
  border-bottom: 1px solid var(--color-border-light);

  h3 {
    font-size: var(--font-size-base);
    font-weight: var(--font-weight-semi);
    color: var(--color-text-primary);
  }
}

/* ── Service List ──────────────────────────────────────────── */
.service-list {
  padding: var(--space-2) 0;
}

.service-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--space-3) var(--space-5);
  transition: background var(--transition-fast);

  &:hover { background: var(--color-surface-hover); }
}

.service-info {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  flex-shrink: 0;

  &.online { background: var(--color-success); }
  &.offline { background: var(--color-danger); }
}

.service-name {
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-medium);
  color: var(--color-text-primary);
}

.service-meta {
  display: flex;
  align-items: center;
  gap: var(--space-3);
}

.service-uptime {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}

/* ── Chat List ─────────────────────────────────────────────── */
.chat-list {
  padding: var(--space-2) 0;
}

.chat-row {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-5);
  transition: background var(--transition-fast);
  cursor: pointer;

  &:hover { background: var(--color-surface-hover); }
}

.chat-icon {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-md);
  background: var(--color-accent-bg);
  color: var(--color-accent);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.chat-body {
  flex: 1;
  min-width: 0;
}

.chat-id {
  font-size: var(--font-size-xs);
  font-weight: var(--font-weight-semi);
  color: var(--color-text-primary);
}

.chat-preview {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.chat-time {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  flex-shrink: 0;
}

/* ── Responsive ────────────────────────────────────────────── */
@media (max-width: 1200px) {
  .kpi-grid { grid-template-columns: repeat(2, 1fr); }
  .content-grid { grid-template-columns: 1fr; }
}
</style>
