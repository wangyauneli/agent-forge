<template>
  <el-container class="main-layout">
    <!-- Sidebar -->
    <el-aside :width="isCollapsed ? '64px' : '240px'" class="sidebar">
      <!-- Logo -->
      <div class="sidebar-logo">
        <div class="logo-icon">
          <svg width="28" height="28" viewBox="0 0 28 28" fill="none">
            <rect width="28" height="28" rx="8" fill="#3B82F6"/>
            <path d="M8 14L12 10L16 14L12 18Z" fill="white" opacity="0.9"/>
            <path d="M12 10L20 10L16 14L20 18L12 18L16 14Z" fill="white" opacity="0.6"/>
          </svg>
        </div>
        <transition name="fade">
          <span v-show="!isCollapsed" class="logo-text">AgentForge</span>
        </transition>
      </div>

      <!-- Navigation -->
      <nav class="sidebar-nav">
        <router-link
          v-for="item in navItems" :key="item.path"
          :to="item.path"
          class="nav-item"
          :class="{ active: $route.path === item.path }"
        >
          <el-icon :size="20"><component :is="item.icon" /></el-icon>
          <transition name="fade">
            <span v-show="!isCollapsed" class="nav-label">{{ item.label }}</span>
          </transition>
          <transition name="fade">
            <span v-if="item.badge && !isCollapsed" class="nav-badge">{{ item.badge }}</span>
          </transition>
        </router-link>
      </nav>

      <!-- Collapse toggle -->
      <div class="sidebar-footer">
        <button class="collapse-btn" @click="isCollapsed = !isCollapsed">
          <el-icon :size="18">
            <Fold v-if="!isCollapsed" />
            <Expand v-else />
          </el-icon>
        </button>
      </div>
    </el-aside>

    <!-- Main content -->
    <el-container class="main-content">
      <!-- Header -->
      <header class="main-header">
        <div class="header-left">
          <h1 class="page-title">{{ $route.meta.title }}</h1>
        </div>
        <div class="header-right">
          <div class="status-group">
            <div class="status-indicator">
              <span class="status-dot online"></span>
              <span class="status-label">Java 底座</span>
            </div>
            <div class="status-indicator">
              <span class="status-dot online"></span>
              <span class="status-label">Python 大脑</span>
            </div>
          </div>
          <el-divider direction="vertical" />
          <el-avatar :size="32" class="user-avatar">
            <el-icon :size="16"><User /></el-icon>
          </el-avatar>
        </div>
      </header>

      <!-- Page content -->
      <main class="main-body">
        <router-view />
      </main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref } from 'vue'

const isCollapsed = ref(false)

const navItems = [
  { path: '/chat',      icon: 'ChatDotRound', label: '智能对话', badge: null },
  { path: '/agent',     icon: 'User',         label: 'Agent 管理', badge: null },
  { path: '/knowledge', icon: 'Document',     label: '知识库',     badge: null },
  { path: '/tools',     icon: 'SetUp',        label: '工具管理',   badge: null },
  { path: '/monitor',   icon: 'Monitor',      label: '监控面板',   badge: null },
]
</script>

<style lang="scss" scoped>
.main-layout {
  height: 100vh;
  overflow: hidden;
}

/* ── Sidebar ───────────────────────────────────────────────── */
.sidebar {
  background: var(--color-sidebar);
  display: flex;
  flex-direction: column;
  transition: width var(--transition-slow);
  overflow: hidden;
  flex-shrink: 0;
}

.sidebar-logo {
  height: 56px;
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: 0 var(--space-4);
  border-bottom: 1px solid rgba(255, 255, 255, 0.06);
  flex-shrink: 0;
}

.logo-icon {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
}

.logo-text {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-extra);
  color: var(--color-text-inverse);
  white-space: nowrap;
  letter-spacing: -0.02em;
}

.sidebar-nav {
  flex: 1;
  padding: var(--space-3) var(--space-2);
  overflow-y: auto;
  display: flex;
  flex-direction: column;
  gap: var(--space-1);
}

.nav-item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-3);
  border-radius: var(--radius-md);
  color: var(--color-sidebar-text);
  text-decoration: none;
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-medium);
  transition: all var(--transition-fast);
  cursor: pointer;
  position: relative;

  &:hover {
    background: var(--color-sidebar-hover);
    color: var(--color-sidebar-text-active);
  }

  &.active {
    background: var(--color-sidebar-active);
    color: var(--color-sidebar-text-active);

    &::before {
      content: '';
      position: absolute;
      left: -8px;
      top: 50%;
      transform: translateY(-50%);
      width: 3px;
      height: 20px;
      background: var(--color-accent-light);
      border-radius: 0 var(--radius-full) var(--radius-full) 0;
    }
  }
}

.nav-label {
  white-space: nowrap;
}

.nav-badge {
  margin-left: auto;
  background: var(--color-accent);
  color: white;
  font-size: var(--font-size-xs);
  font-weight: var(--font-weight-semi);
  padding: 1px 8px;
  border-radius: var(--radius-full);
  line-height: 1.4;
}

.sidebar-footer {
  padding: var(--space-3);
  border-top: 1px solid rgba(255, 255, 255, 0.06);
  flex-shrink: 0;
}

.collapse-btn {
  width: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: var(--space-2);
  border: none;
  background: transparent;
  color: var(--color-sidebar-text);
  border-radius: var(--radius-md);
  cursor: pointer;
  transition: all var(--transition-fast);

  &:hover {
    background: var(--color-sidebar-hover);
    color: var(--color-sidebar-text-active);
  }
}

/* ── Header ────────────────────────────────────────────────── */
.main-content {
  flex-direction: column;
  overflow: hidden;
}

.main-header {
  height: var(--header-height);
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 0 var(--space-6);
  background: var(--color-surface);
  border-bottom: 1px solid var(--color-border);
  flex-shrink: 0;
}

.page-title {
  font-size: var(--font-size-xl);
  font-weight: var(--font-weight-bold);
  color: var(--color-text-primary);
  letter-spacing: -0.01em;
}

.header-right {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.status-group {
  display: flex;
  align-items: center;
  gap: var(--space-4);
}

.status-indicator {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;

  &.online {
    background: var(--color-success);
    box-shadow: 0 0 0 2px var(--color-success-bg);
  }
  &.offline {
    background: var(--color-danger);
    box-shadow: 0 0 0 2px var(--color-danger-bg);
  }
}

.status-label {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  font-weight: var(--font-weight-medium);
}

.user-avatar {
  background: var(--color-muted);
  color: var(--color-text-secondary);
  cursor: pointer;
  transition: all var(--transition-fast);

  &:hover {
    background: var(--color-accent-bg);
    color: var(--color-accent);
  }
}

/* ── Body ──────────────────────────────────────────────────── */
.main-body {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-5);
  background: var(--color-bg);
}

/* ── Transitions ───────────────────────────────────────────── */
.fade-enter-active,
.fade-leave-active {
  transition: opacity var(--transition-fast);
}
.fade-enter-from,
.fade-leave-to {
  opacity: 0;
}
</style>
