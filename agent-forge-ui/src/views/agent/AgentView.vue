<template>
  <div class="agent-view">
    <div class="page-toolbar">
      <div class="toolbar-left">
        <el-input v-model="search" placeholder="搜索 Agent..." clearable style="width: 280px" size="default">
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
      </div>
      <el-button type="primary" @click="showDialog = true"><el-icon><Plus /></el-icon> 新建 Agent</el-button>
    </div>

    <div class="agent-grid">
      <div v-for="agent in filteredAgents" :key="agent.id" class="agent-card">
        <div class="agent-card-header">
          <div class="agent-avatar" :class="agent.status.toLowerCase()">
            {{ agent.name.charAt(0) }}
          </div>
          <el-tag :type="agent.status === 'ACTIVE' ? 'success' : 'info'" size="small" effect="dark" round>
            {{ agent.status === 'ACTIVE' ? '运行中' : '已停用' }}
          </el-tag>
        </div>
        <h3 class="agent-name">{{ agent.name }}</h3>
        <p class="agent-desc">{{ agent.description }}</p>
        <div class="agent-meta">
          <span class="meta-item"><el-icon :size="14"><Cpu /></el-icon> {{ agent.modelId }}</span>
          <span class="meta-item"><el-icon :size="14"><MagicStick /></el-icon> T={{ agent.temperature }}</span>
        </div>
        <div class="agent-actions">
          <el-button size="small" @click="editAgent(agent)">编辑</el-button>
          <el-button size="small" :type="agent.status === 'ACTIVE' ? 'warning' : 'success'" plain>
            {{ agent.status === 'ACTIVE' ? '停用' : '启用' }}
          </el-button>
        </div>
      </div>
    </div>

    <el-dialog v-model="showDialog" title="Agent 配置" width="600px" destroy-on-close>
      <el-form :model="form" label-width="100px">
        <el-form-item label="名称" required><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="描述"><el-input v-model="form.description" type="textarea" :rows="2" /></el-form-item>
        <el-form-item label="系统提示词"><el-input v-model="form.systemPrompt" type="textarea" :rows="5" placeholder="定义 Agent 的角色和行为规范..." /></el-form-item>
        <el-form-item label="模型">
          <el-select v-model="form.modelId" style="width: 100%">
            <el-option label="GPT-4o Mini (推荐)" value="gpt-4o-mini" />
            <el-option label="GPT-4o" value="gpt-4o" />
            <el-option label="Claude 3.5 Sonnet" value="claude-3-5-sonnet" />
          </el-select>
        </el-form-item>
        <el-form-item label="Temperature">
          <el-slider v-model="form.temperature" :min="0" :max="2" :step="0.1" show-input />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showDialog = false">取消</el-button>
        <el-button type="primary" @click="saveAgent">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import request from '@/utils/request'

const agents = ref([])
const search = ref('')
const showDialog = ref(false)
const form = ref({ name: '', description: '', systemPrompt: '', modelId: 'gpt-4o-mini', temperature: 0.7 })

const filteredAgents = computed(() => {
  if (!search.value) return agents.value
  const q = search.value.toLowerCase()
  return agents.value.filter(a => a.name.toLowerCase().includes(q) || (a.description || '').toLowerCase().includes(q))
})

const loadAgents = async () => {
  try {
    const data = await request.get('/api/agents')
    agents.value = data.data || data || []
  } catch (e) {
    agents.value = [{ id: 1, name: '银企运维专家', description: 'Enterprise banking operations specialist — 银企直联智能运维', modelId: 'gpt-4o-mini', status: 'ACTIVE', temperature: 0.7 }]
  }
}

const editAgent = (agent) => { form.value = { ...agent }; showDialog.value = true }

const saveAgent = async () => {
  try { await request.post('/api/agents', form.value); showDialog.value = false; loadAgents() } catch (e) { console.error(e) }
}

onMounted(loadAgents)
</script>

<style lang="scss" scoped>
.agent-view { display: flex; flex-direction: column; gap: var(--space-5); }

.page-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.agent-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(320px, 1fr));
  gap: var(--space-4);
}

.agent-card {
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-5);
  transition: all var(--transition-fast);

  &:hover {
    box-shadow: var(--shadow-md);
    transform: translateY(-2px);
  }
}

.agent-card-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  margin-bottom: var(--space-4);
}

.agent-avatar {
  width: 44px;
  height: 44px;
  border-radius: var(--radius-lg);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-size-xl);
  font-weight: var(--font-weight-extra);
  color: white;

  &.active { background: var(--color-accent); }
  &.inactive { background: var(--color-text-tertiary); }
}

.agent-name {
  font-size: var(--font-size-lg);
  font-weight: var(--font-weight-bold);
  color: var(--color-text-primary);
  margin-bottom: var(--space-1);
}

.agent-desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  line-height: 1.5;
  margin-bottom: var(--space-4);
}

.agent-meta {
  display: flex;
  gap: var(--space-4);
  margin-bottom: var(--space-4);
}

.meta-item {
  display: flex;
  align-items: center;
  gap: var(--space-1);
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}

.agent-actions {
  display: flex;
  gap: var(--space-2);
  padding-top: var(--space-4);
  border-top: 1px solid var(--color-border-light);
}
</style>
