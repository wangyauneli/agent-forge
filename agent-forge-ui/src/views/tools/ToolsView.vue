<template>
  <div class="tools-view">
    <div class="page-toolbar">
      <el-input v-model="search" placeholder="搜索工具..." clearable style="width: 280px">
        <template #prefix><el-icon><Search /></el-icon></template>
      </el-input>
      <el-button @click="refreshTools"><el-icon><Refresh /></el-icon> 刷新</el-button>
    </div>

    <div class="tools-grid">
      <div v-for="tool in filteredTools" :key="tool.name" class="tool-card">
        <div class="tool-header">
          <div class="tool-icon">
            <el-icon :size="20"><SetUp /></el-icon>
          </div>
          <span class="status-dot online"></span>
        </div>
        <h3 class="tool-name">{{ tool.name }}</h3>
        <p class="tool-desc">{{ tool.description }}</p>
        <div class="tool-footer">
          <el-tag size="small" type="info" effect="plain">{{ tool.service }}</el-tag>
          <el-button size="small" type="primary" plain @click="testTool(tool)">测试</el-button>
        </div>
      </div>
    </div>

    <!-- Test Dialog -->
    <el-dialog v-model="showTest" :title="'测试工具: ' + currentTool?.name" width="640px" destroy-on-close>
      <el-form label-width="80px">
        <el-form-item label="工具描述">
          <span class="test-desc">{{ currentTool?.description }}</span>
        </el-form-item>
        <el-form-item label="参数">
          <el-input v-model="testParams" type="textarea" :rows="5" placeholder='{"paymentId": "PAY20240101001"}' />
        </el-form-item>
      </el-form>
      <div v-if="testResult" class="test-result">
        <div class="result-header">
          <span>执行结果</span>
          <el-tag :type="testResult.error ? 'danger' : 'success'" size="small" effect="dark" round>
            {{ testResult.error ? '失败' : '成功' }}
          </el-tag>
        </div>
        <pre class="result-body">{{ JSON.stringify(testResult, null, 2) }}</pre>
      </div>
      <template #footer>
        <el-button @click="showTest = false">关闭</el-button>
        <el-button type="primary" @click="executeTool" :loading="testLoading">执行测试</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed } from 'vue'
import request from '@/utils/request'

const search = ref('')
const tools = ref([
  { name: 'diagnose_payment', description: '诊断付款单问题，分析超时/失败原因', service: 'tool-bank', path: '/mcp/tools/bank/diagnose/payment' },
  { name: 'query_bank_status', description: '查询银行系统运行状态和响应时间', service: 'tool-bank', path: '/mcp/tools/bank/status' },
  { name: 'analyze_logs', description: '按时间段和级别分析系统日志', service: 'tool-bank', path: '/mcp/tools/bank/logs/analyze' },
  { name: 'sync_payment_status', description: '从银行重新同步付款单最新状态', service: 'tool-bank', path: '/mcp/tools/bank/payment/sync' },
  { name: 'resend_failed_payment', description: '重新发送失败的付款请求', service: 'tool-bank', path: '/mcp/tools/bank/payment/retry' },
  { name: 'get_payment_details', description: '查询付款单详细信息（金额、收付方等）', service: 'tool-bank', path: '/mcp/tools/bank/payment' },
])

const showTest = ref(false)
const currentTool = ref(null)
const testParams = ref('')
const testResult = ref(null)
const testLoading = ref(false)

const filteredTools = computed(() => {
  if (!search.value) return tools.value
  const q = search.value.toLowerCase()
  return tools.value.filter(t => t.name.includes(q) || t.description.includes(q))
})

const refreshTools = () => { /* reload */ }

const testTool = (tool) => {
  currentTool.value = tool
  testParams.value = '{"paymentId": "PAY20240101001"}'
  testResult.value = null
  showTest.value = true
}

const executeTool = async () => {
  testLoading.value = true
  try {
    const params = JSON.parse(testParams.value)
    const data = await request.post(`/api${currentTool.value.path}`, params)
    testResult.value = data
  } catch (e) {
    testResult.value = { error: e.message }
  } finally {
    testLoading.value = false
  }
}
</script>

<style lang="scss" scoped>
.tools-view { display: flex; flex-direction: column; gap: var(--space-5); }

.page-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.tools-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(300px, 1fr));
  gap: var(--space-4);
}

.tool-card {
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

.tool-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-4);
}

.tool-icon {
  width: 40px;
  height: 40px;
  border-radius: var(--radius-lg);
  background: var(--color-accent-bg);
  color: var(--color-accent);
  display: flex;
  align-items: center;
  justify-content: center;
}

.status-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  &.online { background: var(--color-success); }
}

.tool-name {
  font-size: var(--font-size-base);
  font-weight: var(--font-weight-bold);
  color: var(--color-text-primary);
  font-family: 'Courier New', monospace;
  margin-bottom: var(--space-1);
}

.tool-desc {
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
  line-height: 1.5;
  margin-bottom: var(--space-4);
}

.tool-footer {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding-top: var(--space-4);
  border-top: 1px solid var(--color-border-light);
}

.test-desc {
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
}

.test-result {
  margin-top: var(--space-4);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
}

.result-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--space-3) var(--space-4);
  background: var(--color-bg);
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-semi);
  border-bottom: 1px solid var(--color-border-light);
}

.result-body {
  padding: var(--space-4);
  font-size: var(--font-size-sm);
  line-height: 1.5;
  color: var(--color-text-primary);
  background: var(--color-primary);
  color: #A6E3A1;
  margin: 0;
  max-height: 300px;
  overflow: auto;
}
</style>
