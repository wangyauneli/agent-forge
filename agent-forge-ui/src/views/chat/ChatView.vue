<template>
  <div class="chat-container">
    <!-- Messages area -->
    <div class="chat-messages" ref="messagesRef">
      <!-- Welcome screen -->
      <div v-if="messages.length === 0" class="welcome">
        <div class="welcome-icon">
          <svg width="56" height="56" viewBox="0 0 56 56" fill="none">
            <rect width="56" height="56" rx="16" fill="#E0F2FE"/>
            <path d="M18 28L26 20L34 28L26 36Z" fill="#0369A1" opacity="0.9"/>
            <path d="M26 20L38 20L34 28L38 36L26 36L34 28Z" fill="#0369A1" opacity="0.5"/>
          </svg>
        </div>
        <h2 class="welcome-title">欢迎使用 AgentForge</h2>
        <p class="welcome-desc">我是银企直联智能运维助手，可以帮您诊断付款问题、查询银行状态、分析系统日志。</p>
        <div class="quick-actions">
          <button v-for="q in quickQuestions" :key="q.text" class="quick-btn" @click="sendQuick(q.text)">
            <el-icon :size="16"><component :is="q.icon" /></el-icon>
            <span>{{ q.label }}</span>
          </button>
        </div>
      </div>

      <!-- Message list -->
      <div v-for="(msg, i) in messages" :key="i" class="message-row" :class="msg.role">
        <div class="message-avatar">
          <div v-if="msg.role === 'user'" class="avatar user">U</div>
          <div v-else class="avatar agent">
            <svg width="16" height="16" viewBox="0 0 28 28" fill="none">
              <rect width="28" height="28" rx="8" fill="#3B82F6"/>
              <path d="M8 14L12 10L16 14L12 18Z" fill="white" opacity="0.9"/>
              <path d="M12 10L20 10L16 14L20 18L12 18L16 14Z" fill="white" opacity="0.6"/>
            </svg>
          </div>
        </div>
        <div class="message-body">
          <div class="message-role">{{ msg.role === 'user' ? '你' : 'AgentForge' }}</div>
          <div class="message-bubble" :class="msg.role">
            <div class="message-text" v-html="renderMarkdown(msg.content)"></div>
          </div>
        </div>
      </div>

      <!-- Typing indicator -->
      <div v-if="loading" class="message-row assistant">
        <div class="message-avatar"><div class="avatar agent">···</div></div>
        <div class="message-body">
          <div class="message-role">AgentForge</div>
          <div class="message-bubble assistant typing">
            <span class="dot"></span><span class="dot"></span><span class="dot"></span>
          </div>
        </div>
      </div>
    </div>

    <!-- Input area -->
    <div class="chat-input-area">
      <div class="input-wrapper">
        <textarea
          v-model="inputText"
          class="chat-textarea"
          placeholder="描述您遇到的问题... (Enter 发送, Shift+Enter 换行)"
          @keydown.enter.exact.prevent="sendMessage"
          :disabled="loading"
          rows="1"
          ref="textareaRef"
        ></textarea>
        <button
          class="send-btn"
          :class="{ active: inputText.trim() && !loading }"
          @click="sendMessage"
          :disabled="!inputText.trim() || loading"
        >
          <svg v-if="!loading" width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="2" stroke-linecap="round" stroke-linejoin="round">
            <line x1="22" y1="2" x2="11" y2="13"></line>
            <polygon points="22 2 15 22 11 13 2 9 22 2"></polygon>
          </svg>
          <span v-else class="loading-ring"></span>
        </button>
      </div>
      <div class="input-hint">Agent 会自动检索知识库并调用工具进行诊断</div>
    </div>
  </div>
</template>

<script setup>
import { ref, nextTick } from 'vue'
import { marked } from 'marked'

const messages = ref([])
const inputText = ref('')
const loading = ref(false)
const messagesRef = ref(null)
const textareaRef = ref(null)
const conversationId = ref(null)

const quickQuestions = [
  { text: '查询银行系统状态', label: '查询银行状态', icon: 'Monitor' },
  { text: '诊断付款单 PAY20240101001 超时问题', label: '诊断付款超时', icon: 'Warning' },
  { text: '分析最近的错误日志', label: '分析错误日志', icon: 'Document' },
]

const renderMarkdown = (text) => marked(text || '')

const scrollToBottom = () => {
  nextTick(() => { if (messagesRef.value) messagesRef.value.scrollTop = messagesRef.value.scrollHeight })
}

const sendQuick = (text) => { inputText.value = text; sendMessage() }

const sendMessage = async () => {
  const text = inputText.value.trim()
  if (!text || loading.value) return
  messages.value.push({ role: 'user', content: text })
  inputText.value = ''
  loading.value = true
  scrollToBottom()

  try {
    const response = await fetch('/api/agent/chat', {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ message: text, conversation_id: conversationId.value })
    })
    const reader = response.body.getReader()
    const decoder = new TextDecoder()
    let assistantMsg = ''
    messages.value.push({ role: 'assistant', content: '' })

    while (true) {
      const { done, value } = await reader.read()
      if (done) break
      const chunk = decoder.decode(value)
      for (const line of chunk.split('\n')) {
        if (line.startsWith('data: ')) {
          try {
            const data = JSON.parse(line.slice(6))
            if (data.content) { assistantMsg += data.content; messages.value[messages.value.length - 1].content = assistantMsg; scrollToBottom() }
            if (data.done && data.conversation_id) conversationId.value = data.conversation_id
          } catch (e) {}
        }
      }
    }
  } catch (err) {
    messages.value.push({ role: 'assistant', content: `抱歉，发生了错误：${err.message}` })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}
</script>

<style lang="scss" scoped>
.chat-container {
  height: calc(100vh - 120px);
  display: flex;
  flex-direction: column;
  background: var(--color-surface);
  border-radius: var(--radius-lg);
  border: 1px solid var(--color-border);
  overflow: hidden;
}

/* ── Messages ──────────────────────────────────────────────── */
.chat-messages {
  flex: 1;
  overflow-y: auto;
  padding: var(--space-6);
}

.welcome {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding-top: 15vh;
  text-align: center;
}

.welcome-icon {
  margin-bottom: var(--space-5);
}

.welcome-title {
  font-size: var(--font-size-2xl);
  font-weight: var(--font-weight-extra);
  color: var(--color-text-primary);
  margin-bottom: var(--space-2);
}

.welcome-desc {
  font-size: var(--font-size-base);
  color: var(--color-text-secondary);
  max-width: 480px;
  line-height: 1.6;
  margin-bottom: var(--space-8);
}

.quick-actions {
  display: flex;
  gap: var(--space-3);
  flex-wrap: wrap;
  justify-content: center;
}

.quick-btn {
  display: flex;
  align-items: center;
  gap: var(--space-2);
  padding: var(--space-3) var(--space-4);
  background: var(--color-surface);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-full);
  color: var(--color-text-secondary);
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-medium);
  font-family: var(--font-family);
  cursor: pointer;
  transition: all var(--transition-fast);

  &:hover {
    border-color: var(--color-accent);
    color: var(--color-accent);
    background: var(--color-accent-bg);
  }
}

/* ── Messages ──────────────────────────────────────────────── */
.message-row {
  display: flex;
  gap: var(--space-3);
  margin-bottom: var(--space-6);

  &.user {
    flex-direction: row-reverse;
    .message-body { align-items: flex-end; }
    .message-bubble.user {
      background: var(--color-accent);
      color: white;
      border-radius: var(--radius-lg) var(--radius-sm) var(--radius-lg) var(--radius-lg);
    }
    .message-role { text-align: right; }
  }

  &.assistant {
    .message-bubble.assistant {
      background: var(--color-bg);
      color: var(--color-text-primary);
      border: 1px solid var(--color-border-light);
      border-radius: var(--radius-sm) var(--radius-lg) var(--radius-lg) var(--radius-lg);
    }
  }
}

.message-avatar {
  flex-shrink: 0;
  margin-top: 20px;
}

.avatar {
  width: 32px;
  height: 32px;
  border-radius: var(--radius-md);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--font-size-sm);
  font-weight: var(--font-weight-bold);

  &.user {
    background: var(--color-primary);
    color: white;
  }
  &.agent {
    background: transparent;
  }
}

.message-body {
  display: flex;
  flex-direction: column;
  max-width: 75%;
}

.message-role {
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  margin-bottom: var(--space-1);
  font-weight: var(--font-weight-medium);
}

.message-bubble {
  padding: var(--space-3) var(--space-4);
  line-height: 1.65;
  font-size: var(--font-size-base);

  :deep(pre) {
    background: var(--color-primary);
    color: #A6E3A1;
    padding: var(--space-3) var(--space-4);
    border-radius: var(--radius-md);
    overflow-x: auto;
    margin: var(--space-2) 0;
    font-size: var(--font-size-sm);
  }

  :deep(code) {
    background: var(--color-muted);
    padding: 2px 6px;
    border-radius: var(--radius-sm);
    font-size: var(--font-size-sm);
  }

  :deep(p) { margin-bottom: var(--space-2); &:last-child { margin-bottom: 0; } }
  :deep(ul), :deep(ol) { padding-left: var(--space-5); margin-bottom: var(--space-2); }
}

/* ── Typing indicator ──────────────────────────────────────── */
.typing {
  display: flex;
  gap: 4px;
  align-items: center;
  padding: var(--space-3) var(--space-4);

  .dot {
    width: 7px;
    height: 7px;
    border-radius: 50%;
    background: var(--color-text-tertiary);
    animation: bounce 1.4s infinite ease-in-out;
    &:nth-child(1) { animation-delay: -0.32s; }
    &:nth-child(2) { animation-delay: -0.16s; }
  }
}

@keyframes bounce {
  0%, 80%, 100% { transform: scale(0.6); opacity: 0.4; }
  40% { transform: scale(1); opacity: 1; }
}

/* ── Input area ────────────────────────────────────────────── */
.chat-input-area {
  padding: var(--space-4) var(--space-6);
  border-top: 1px solid var(--color-border);
  background: var(--color-surface);
}

.input-wrapper {
  display: flex;
  align-items: flex-end;
  gap: var(--space-3);
  background: var(--color-bg);
  border: 1px solid var(--color-border);
  border-radius: var(--radius-lg);
  padding: var(--space-3) var(--space-3) var(--space-3) var(--space-4);
  transition: border-color var(--transition-fast);

  &:focus-within {
    border-color: var(--color-accent);
    box-shadow: 0 0 0 3px var(--color-accent-bg);
  }
}

.chat-textarea {
  flex: 1;
  border: none;
  outline: none;
  background: transparent;
  font-family: var(--font-family);
  font-size: var(--font-size-base);
  color: var(--color-text-primary);
  resize: none;
  line-height: 1.5;
  min-height: 24px;
  max-height: 120px;

  &::placeholder { color: var(--color-text-tertiary); }
}

.send-btn {
  width: 36px;
  height: 36px;
  border: none;
  border-radius: var(--radius-md);
  background: var(--color-muted);
  color: var(--color-text-tertiary);
  cursor: not-allowed;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: all var(--transition-fast);

  &.active {
    background: var(--color-accent);
    color: white;
    cursor: pointer;
    &:hover { background: var(--color-accent-light); }
  }
}

.loading-ring {
  width: 16px;
  height: 16px;
  border: 2px solid rgba(255,255,255,0.3);
  border-top-color: white;
  border-radius: 50%;
  animation: spin 0.6s linear infinite;
}

@keyframes spin { to { transform: rotate(360deg); } }

.input-hint {
  margin-top: var(--space-2);
  font-size: var(--font-size-xs);
  color: var(--color-text-tertiary);
  text-align: center;
}
</style>
