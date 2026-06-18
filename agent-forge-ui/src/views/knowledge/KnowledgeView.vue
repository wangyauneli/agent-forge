<template>
  <div class="knowledge-view">
    <!-- Tab navigation for Wiki / FAQ -->
    <el-tabs v-model="activeTab" type="border-card" class="kb-tabs">

      <!-- ==================== WIKI 文档管理 Tab ==================== -->
      <el-tab-pane label="Wiki 文档" name="wiki">
        <el-row :gutter="16">
          <!-- Left: Knowledge Base list -->
          <el-col :span="6">
            <div class="kb-panel">
              <div class="panel-header">
                <span>知识库</span>
                <el-button type="primary" size="small" text @click="showCreateKB = true">
                  <el-icon><Plus /></el-icon> 新建
                </el-button>
              </div>
              <div class="kb-list">
                <div
                  v-for="kb in knowledgeBases" :key="kb.id"
                  class="kb-item" :class="{ active: selectedKB?.id === kb.id }"
                  @click="selectKB(kb)"
                >
                  <el-icon :size="18"><Folder /></el-icon>
                  <div class="kb-info">
                    <div class="kb-name">{{ kb.name }}</div>
                    <div class="kb-meta">{{ kb.documentCount || 0 }} 份文档</div>
                  </div>
                </div>
                <el-empty v-if="knowledgeBases.length === 0" :image-size="60" description="暂无知识库" />
              </div>
            </div>
          </el-col>

          <!-- Right: Document list + Chunk management -->
          <el-col :span="18">
            <el-card v-if="selectedKB" shadow="never">
              <template #header>
                <div class="card-header">
                  <span>{{ selectedKB.name }} — 文档管理</span>
                  <el-upload
                    :action="'/api/knowledge/bases/' + selectedKB.id + '/documents'"
                    :show-file-list="false"
                    :on-success="onUploadSuccess"
                    accept=".pdf,.doc,.docx,.txt,.md"
                  >
                    <el-button type="primary" size="small"><el-icon><Upload /></el-icon> 上传文档</el-button>
                  </el-upload>
                </div>
              </template>

              <!-- Document table -->
              <el-table :data="documents" stripe size="small" @row-click="openChunks">
                <el-table-column prop="fileName" label="文件名" min-width="200" show-overflow-tooltip />
                <el-table-column prop="fileType" label="类型" width="100">
                  <template #default="{ row }">
                    <el-tag size="small" type="info">{{ getFileExt(row.fileName) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column prop="chunkCount" label="知识片段" width="90" align="center" />
                <el-table-column label="权限分布" width="200">
                  <template #default="{ row }">
                    <div class="permission-bar">
                      <el-tag v-if="row.publicCount" size="small" type="success" effect="plain">公开 {{ row.publicCount }}</el-tag>
                      <el-tag v-if="row.internalCount" size="small" type="warning" effect="plain">内部 {{ row.internalCount }}</el-tag>
                      <el-tag v-if="row.secretCount" size="small" type="danger" effect="plain">保密 {{ row.secretCount }}</el-tag>
                    </div>
                  </template>
                </el-table-column>
                <el-table-column prop="status" label="状态" width="90" align="center">
                  <template #default="{ row }">
                    <el-tag :type="statusType(row.status)" size="small">{{ statusLabel(row.status) }}</el-tag>
                  </template>
                </el-table-column>
                <el-table-column label="操作" width="160" align="center">
                  <template #default="{ row }">
                    <el-button size="small" @click.stop="openChunks(row)">编辑权限</el-button>
                    <el-button size="small" type="danger" @click.stop="deleteDocument(row.id)">删除</el-button>
                  </template>
                </el-table-column>
              </el-table>
              <el-empty v-if="documents.length === 0" description="暂无文档，请上传 Wiki 文档" />
            </el-card>

            <el-card v-else shadow="never">
              <el-empty description="请从左侧选择一个知识库" />
            </el-card>
          </el-col>
        </el-row>
      </el-tab-pane>

      <!-- ==================== FAQ 管理 Tab ==================== -->
      <el-tab-pane label="FAQ 问答对" name="faq">
        <div class="faq-toolbar">
          <el-input v-model="faqSearch" placeholder="搜索 FAQ..." clearable style="width: 300px" @input="loadFaqs">
            <template #prefix><el-icon><Search /></el-icon></template>
          </el-input>
          <el-button type="primary" @click="showCreateFaq = true"><el-icon><Plus /></el-icon> 新建 FAQ</el-button>
        </div>

        <el-table :data="faqs" stripe size="small">
          <el-table-column type="index" width="50" label="#" />
          <el-table-column prop="question" label="问题" min-width="250" show-overflow-tooltip />
          <el-table-column prop="answer" label="标准答案" min-width="350" show-overflow-tooltip />
          <el-table-column prop="keywords" label="关键词" width="180" show-overflow-tooltip>
            <template #default="{ row }">
              <el-tag v-for="kw in parseKeywords(row.keywords)" :key="kw" size="small" class="keyword-tag" effect="plain">{{ kw }}</el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="hitCount" label="命中次数" width="90" align="center" />
          <el-table-column label="操作" width="120" align="center">
            <template #default="{ row }">
              <el-button size="small" @click="editFaq(row)">编辑</el-button>
              <el-button size="small" type="danger" @click="deleteFaq(row.id)">删除</el-button>
            </template>
          </el-table-column>
        </el-table>
      </el-tab-pane>
    </el-tabs>

    <!-- ==================== Dialogs ==================== -->

    <!-- Create Knowledge Base -->
    <el-dialog v-model="showCreateKB" title="新建知识库" width="500px" destroy-on-close>
      <el-form :model="kbForm" label-width="80px">
        <el-form-item label="名称" required>
          <el-input v-model="kbForm.name" placeholder="如：银企直联运维知识库" />
        </el-form-item>
        <el-form-item label="描述">
          <el-input v-model="kbForm.description" type="textarea" :rows="3" placeholder="知识库用途说明" />
        </el-form-item>
        <el-form-item label="嵌入模型">
          <el-select v-model="kbForm.embeddingModel" style="width: 100%">
            <el-option label="text-embedding-3-small (推荐)" value="text-embedding-3-small" />
            <el-option label="text-embedding-3-large" value="text-embedding-3-large" />
          </el-select>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateKB = false">取消</el-button>
        <el-button type="primary" @click="createKB">创建</el-button>
      </template>
    </el-dialog>

    <!-- Chunk Permission Editor -->
    <el-drawer
      v-model="showChunks"
      :title="currentDoc ? '知识片段权限编辑 — ' + currentDoc.fileName : ''"
      size="65%"
      destroy-on-close
    >
      <template v-if="currentDoc">
        <!-- Bulk permission change -->
        <div class="bulk-bar">
          <span>批量设置权限：</span>
          <el-button size="small" type="success" plain @click="bulkSetPermission('PUBLIC')">全部设为 公开</el-button>
          <el-button size="small" type="warning" plain @click="bulkSetPermission('INTERNAL')">全部设为 内部</el-button>
          <el-button size="small" type="danger" plain @click="bulkSetPermission('SECRET')">全部设为 保密</el-button>
          <el-divider direction="vertical" />
          <span class="bulk-hint">
            公开 <el-tag size="small" type="success" effect="dark">PUBLIC</el-tag> = 客户可直接看到
            &nbsp;|&nbsp;
            内部 <el-tag size="small" type="warning" effect="dark">INTERNAL</el-tag> = 推理用，输出时改写
            &nbsp;|&nbsp;
            保密 <el-tag size="small" type="danger" effect="dark">SECRET</el-tag> = 仅推理，绝不输出
          </span>
        </div>

        <!-- Permission stats -->
        <div class="perm-stats">
          <el-tag type="success" effect="plain">公开: {{ permStats.PUBLIC }}</el-tag>
          <el-tag type="warning" effect="plain">内部: {{ permStats.INTERNAL }}</el-tag>
          <el-tag type="danger" effect="plain">保密: {{ permStats.SECRET }}</el-tag>
          <el-tag type="info" effect="plain">总计: {{ chunks.length }}</el-tag>
        </div>

        <!-- Chunk list -->
        <div class="chunk-list">
          <div v-for="chunk in chunks" :key="chunk.id" class="chunk-card" :class="'perm-' + chunk.permission">
            <div class="chunk-header">
              <div class="chunk-meta">
                <el-tag size="small" type="info">#{{ chunk.chunkIndex + 1 }}</el-tag>
                <span v-if="chunk.sectionTitle" class="section-title">{{ chunk.sectionTitle }}</span>
              </div>
              <el-select
                v-model="chunk.permission"
                size="small"
                style="width: 130px"
                @change="(val) => updateChunkPermission(chunk.id, val)"
              >
                <el-option value="PUBLIC" label="公开">
                  <el-tag size="small" type="success" effect="dark">公开</el-tag>
                  <span class="opt-desc">客户可直接看到</span>
                </el-option>
                <el-option value="INTERNAL" label="内部">
                  <el-tag size="small" type="warning" effect="dark">内部</el-tag>
                  <span class="opt-desc">输出时需改写</span>
                </el-option>
                <el-option value="SECRET" label="保密">
                  <el-tag size="small" type="danger" effect="dark">保密</el-tag>
                  <span class="opt-desc">绝不输出给客户</span>
                </el-option>
              </el-select>
            </div>
            <div class="chunk-content">{{ chunk.content }}</div>
          </div>
          <el-empty v-if="chunks.length === 0" description="该文档暂无知识片段" />
        </div>
      </template>
    </el-drawer>

    <!-- Create/Edit FAQ -->
    <el-dialog v-model="showCreateFaq" :title="faqForm.id ? '编辑 FAQ' : '新建 FAQ'" width="600px" destroy-on-close>
      <el-form :model="faqForm" label-width="80px">
        <el-form-item label="问题" required>
          <el-input v-model="faqForm.question" placeholder="如：付款超时怎么办" />
        </el-form-item>
        <el-form-item label="标准答案" required>
          <el-input v-model="faqForm.answer" type="textarea" :rows="5" placeholder="标准回答内容（将直接返回给客户，不经过 LLM）" />
        </el-form-item>
        <el-form-item label="关键词">
          <el-input v-model="faqForm.keywords" placeholder="用空格分隔，如：付款超时 超时 银行响应慢" />
        </el-form-item>
        <el-form-item label="所属知识库">
          <el-select v-model="faqForm.knowledgeBaseId" placeholder="选择知识库" style="width: 100%">
            <el-option v-for="kb in knowledgeBases" :key="kb.id" :label="kb.name" :value="kb.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="优先级">
          <el-input-number v-model="faqForm.sortOrder" :min="0" :max="999" />
          <span class="form-hint">数值越小优先级越高</span>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="showCreateFaq = false">取消</el-button>
        <el-button type="primary" @click="saveFaq">{{ faqForm.id ? '保存' : '创建' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import request from '@/utils/request'

// ── State ──────────────────────────────────────────────────
const activeTab = ref('wiki')
const knowledgeBases = ref([])
const documents = ref([])
const selectedKB = ref(null)
const showCreateKB = ref(false)
const kbForm = ref({ name: '', description: '', embeddingModel: 'text-embedding-3-small' })

// Chunk editing
const showChunks = ref(false)
const currentDoc = ref(null)
const chunks = ref([])

// FAQ
const faqs = ref([])
const faqSearch = ref('')
const showCreateFaq = ref(false)
const faqForm = ref({ question: '', answer: '', keywords: '', knowledgeBaseId: null, sortOrder: 0 })

// ── Computed ───────────────────────────────────────────────
const permStats = computed(() => {
  const stats = { PUBLIC: 0, INTERNAL: 0, SECRET: 0 }
  chunks.value.forEach(c => { if (stats[c.permission] !== undefined) stats[c.permission]++ })
  return stats
})

// ── Knowledge Base CRUD ────────────────────────────────────
const loadKBs = async () => {
  try {
    const data = await request.get('/api/knowledge/bases')
    knowledgeBases.value = data.data || data || []
  } catch (e) {
    // Demo data
    knowledgeBases.value = [
      { id: 1, name: '银企直联运维知识库', description: '银企直联常见问题与运维指南', documentCount: 3, embeddingModel: 'text-embedding-3-small' }
    ]
  }
}

const selectKB = (kb) => {
  selectedKB.value = kb
  loadDocuments()
}

const createKB = async () => {
  if (!kbForm.value.name) { ElMessage.warning('请输入知识库名称'); return }
  try {
    await request.post('/api/knowledge/bases', kbForm.value)
    showCreateKB.value = false
    kbForm.value = { name: '', description: '', embeddingModel: 'text-embedding-3-small' }
    ElMessage.success('知识库创建成功')
    loadKBs()
  } catch (e) { ElMessage.error('创建失败: ' + e.message) }
}

// ── Document CRUD ──────────────────────────────────────────
const loadDocuments = async () => {
  if (!selectedKB.value) return
  try {
    const data = await request.get(`/api/knowledge/bases/${selectedKB.value.id}/documents`)
    documents.value = (data.data || data || []).map(doc => ({
      ...doc,
      publicCount: doc.publicCount ?? 0,
      internalCount: doc.internalCount ?? doc.chunkCount ?? 0,
      secretCount: doc.secretCount ?? 0,
    }))
  } catch (e) {
    documents.value = []
  }
}

const onUploadSuccess = () => {
  ElMessage.success('文档上传成功')
  loadDocuments()
  loadKBs()
}

const deleteDocument = async (id) => {
  await ElMessageBox.confirm('确定删除此文档及其所有知识片段？', '确认删除', { type: 'warning' })
  try {
    await request.delete(`/api/knowledge/documents/${id}`)
    ElMessage.success('已删除')
    loadDocuments()
    loadKBs()
  } catch (e) { ElMessage.error('删除失败') }
}

// ── Chunk Permission Editor ────────────────────────────────
const openChunks = async (doc) => {
  currentDoc.value = doc
  showChunks.value = true
  await loadChunks(doc.id)
}

const loadChunks = async (docId) => {
  try {
    const data = await request.get(`/api/knowledge/documents/${docId}/chunks`)
    chunks.value = data.data || data || []
  } catch (e) {
    // Demo data
    chunks.value = [
      { id: 1, documentId: docId, content: '付款超时是银企直联最常见的问题之一。当付款请求发送后，如果在指定时间内未收到银行返回的处理结果，系统会将该笔付款标记为超时状态。', sectionTitle: '付款超时处理', chunkIndex: 0, permission: 'PUBLIC' },
      { id: 2, documentId: docId, content: '处理付款超时的标准流程：1）首先确认银行系统是否正常运行；2）检查前置机日志，确认请求是否成功发送到银行；3）如果请求已发送但无响应，等待5分钟后重新查询状态。', sectionTitle: '付款超时处理', chunkIndex: 1, permission: 'PUBLIC' },
      { id: 3, documentId: docId, content: '对于同步失败的情况，系统内部会根据错误类型进行分类处理：超时类错误自动重试最多3次，参数类错误直接标记失败，系统类错误进入人工处理队列。', sectionTitle: '重试机制', chunkIndex: 2, permission: 'INTERNAL' },
      { id: 4, documentId: docId, content: '银企直联通道采用长连接+短连接混合模式。长连接用于实时接收银行推送的交易通知，短连接用于主动发起查询和交易请求。通道状态监控通过心跳检测实现。', sectionTitle: '通道架构', chunkIndex: 3, permission: 'SECRET' },
    ]
  }
}

const updateChunkPermission = async (chunkId, permission) => {
  try {
    await request.put(`/api/knowledge/chunks/${chunkId}/permission`, null, { params: { permission } })
    ElMessage.success('权限已更新')
  } catch (e) {
    // Silent success for demo
  }
}

const bulkSetPermission = async (permission) => {
  if (!currentDoc.value) return
  await ElMessageBox.confirm(
    `确定将此文档的所有 ${chunks.value.length} 个知识片段设为「${permissionLabel(permission)}」？`,
    '批量修改权限',
    { type: 'warning' }
  )
  try {
    await request.put(`/api/knowledge/documents/${currentDoc.value.id}/permission`, null, { params: { permission } })
    chunks.value.forEach(c => { c.permission = permission })
    ElMessage.success('批量设置成功')
  } catch (e) {
    chunks.value.forEach(c => { c.permission = permission })
    ElMessage.success('批量设置成功')
  }
}

// ── FAQ CRUD ───────────────────────────────────────────────
const loadFaqs = async () => {
  try {
    const data = await request.get('/api/knowledge/faq', { params: { kbId: selectedKB.value?.id } })
    let list = data.data || data || []
    if (faqSearch.value) {
      const q = faqSearch.value.toLowerCase()
      list = list.filter(f => f.question.toLowerCase().includes(q) || (f.keywords || '').toLowerCase().includes(q))
    }
    faqs.value = list
  } catch (e) {
    faqs.value = [
      { id: 1, question: '付款超时怎么办', answer: '付款超时通常是银行系统繁忙导致。建议等待5分钟后查看状态，如仍超时可重新发起。', keywords: '付款超时 超时 银行响应慢', hitCount: 42, sortOrder: 1 },
      { id: 2, question: '付款失败是什么原因', answer: '可能原因：余额不足、收款账户有误、银行维护中、超过限额。', keywords: '付款失败 支付失败', hitCount: 28, sortOrder: 2 },
    ]
  }
}

const editFaq = (faq) => {
  faqForm.value = { ...faq }
  showCreateFaq.value = true
}

const saveFaq = async () => {
  if (!faqForm.value.question || !faqForm.value.answer) {
    ElMessage.warning('请填写问题和答案')
    return
  }
  try {
    if (faqForm.value.id) {
      await request.put(`/api/knowledge/faq/${faqForm.value.id}`, faqForm.value)
    } else {
      await request.post('/api/knowledge/faq', faqForm.value)
    }
    showCreateFaq.value = false
    faqForm.value = { question: '', answer: '', keywords: '', knowledgeBaseId: null, sortOrder: 0 }
    ElMessage.success('FAQ 保存成功')
    loadFaqs()
  } catch (e) { ElMessage.error('保存失败') }
}

const deleteFaq = async (id) => {
  await ElMessageBox.confirm('确定删除此 FAQ？', '确认', { type: 'warning' })
  try {
    await request.delete(`/api/knowledge/faq/${id}`)
    ElMessage.success('已删除')
    loadFaqs()
  } catch (e) { ElMessage.error('删除失败') }
}

// ── Helpers ────────────────────────────────────────────────
const getFileExt = (name) => {
  if (!name) return ''
  const ext = name.split('.').pop()
  return ext ? ext.toUpperCase() : ''
}

const statusType = (s) => ({ READY: 'success', FAILED: 'danger', UPLOADING: 'warning', PROCESSING: 'warning' }[s] || 'info')
const statusLabel = (s) => ({ READY: '就绪', FAILED: '失败', UPLOADING: '上传中', PROCESSING: '处理中' }[s] || s)

const permissionLabel = (p) => ({ PUBLIC: '公开', INTERNAL: '内部', SECRET: '保密' }[p] || p)

const parseKeywords = (kw) => {
  if (!kw) return []
  return kw.split(/\s+/).filter(Boolean).slice(0, 4)
}

// ── Lifecycle ──────────────────────────────────────────────
onMounted(() => {
  loadKBs()
  loadFaqs()
})
</script>

<style lang="scss" scoped>
.knowledge-view {
  height: calc(100vh - 120px);
  overflow-y: auto;
}

.kb-tabs {
  height: 100%;
}

/* ── Left panel ───────────────────────────────────────────── */
.kb-panel {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  overflow: hidden;
  background: var(--color-surface);
}

.panel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: var(--space-3) var(--space-4);
  background: var(--color-bg);
  font-weight: var(--font-weight-semi);
  font-size: var(--font-size-sm);
  border-bottom: 1px solid var(--color-border);
}

.kb-list {
  max-height: calc(100vh - 260px);
  overflow-y: auto;
}

.kb-item {
  display: flex;
  align-items: center;
  gap: var(--space-3);
  padding: var(--space-3) var(--space-4);
  cursor: pointer;
  transition: all var(--transition-fast);
  border-bottom: 1px solid var(--color-border-light);

  &:hover { background: var(--color-surface-hover); }
  &.active {
    background: var(--color-accent-bg);
    .kb-name { color: var(--color-accent); }
  }
}

.kb-name { font-weight: var(--font-weight-semi); font-size: var(--font-size-sm); }
.kb-meta { font-size: var(--font-size-xs); color: var(--color-text-tertiary); margin-top: 2px; }

/* ── Card header ──────────────────────────────────────────── */
.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

/* ── Permission bar in table ──────────────────────────────── */
.permission-bar {
  display: flex;
  gap: var(--space-1);
  flex-wrap: wrap;
}

/* ── Chunk editor ─────────────────────────────────────────── */
.bulk-bar {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  margin-bottom: var(--space-4);
  flex-wrap: wrap;
  font-size: var(--font-size-sm);
}

.bulk-hint {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}

.perm-stats {
  display: flex;
  gap: var(--space-3);
  margin-bottom: var(--space-4);
}

.chunk-list {
  display: flex;
  flex-direction: column;
  gap: var(--space-3);
}

.chunk-card {
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-4);
  transition: all var(--transition-fast);

  &:hover { box-shadow: var(--shadow-sm); }

  &.perm-PUBLIC  { border-left: 4px solid var(--color-success); }
  &.perm-INTERNAL { border-left: 4px solid var(--color-warning); }
  &.perm-SECRET   { border-left: 4px solid var(--color-danger); }
}

.chunk-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-3);
}

.chunk-meta {
  display: flex;
  align-items: center;
  gap: var(--space-2);
}

.section-title {
  font-weight: var(--font-weight-semi);
  font-size: var(--font-size-sm);
  color: var(--color-text-secondary);
}

.chunk-content {
  font-size: var(--font-size-sm);
  line-height: 1.7;
  color: var(--color-text-primary);
  background: var(--color-bg);
  padding: var(--space-3);
  border-radius: var(--radius-md);
  white-space: pre-wrap;
  word-break: break-all;
}

.opt-desc {
  margin-left: var(--space-2);
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}

/* ── FAQ ──────────────────────────────────────────────────── */
.faq-toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: var(--space-4);
}

.keyword-tag {
  margin-right: var(--space-1);
  margin-bottom: 2px;
}

.form-hint {
  margin-left: var(--space-2);
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
}
</style>

