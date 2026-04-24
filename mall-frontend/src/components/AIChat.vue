<script setup>
import { ref, nextTick, onMounted, onUnmounted } from 'vue'
import { aiChat } from '../api'
import { ChatDotSquare, Promotion } from '@element-plus/icons-vue'

const emit = defineEmits(['highlightProduct'])

const visible = ref(false)
const loading = ref(false)
const messages = ref([
  { role: 'ai', text: '你好！我是 AI 导购助手，告诉我你想找什么样的书，我来为你推荐！' },
])
const input = ref('')
const chatBody = ref(null)

function togglePanel() {
  visible.value = !visible.value
}

async function sendMessage() {
  const text = input.value.trim()
  if (!text || loading.value) return

  messages.value.push({ role: 'user', text })
  input.value = ''
  loading.value = true

  try {
    const res = await aiChat(text)
    const data = res.data

    if (data.recommendations && data.recommendations.length > 0) {
      let reply = data.summary + '\n\n'
      data.recommendations.forEach((r, i) => {
        reply += `${i + 1}. ${r.productName}\n`
        reply += `   ${r.reason}\n\n`
      })
      messages.value.push({ role: 'ai', text: reply.trim(), products: data.recommendations })
    } else {
      messages.value.push({ role: 'ai', text: data.summary || '抱歉，没有找到合适的商品。' })
    }
  } catch {
    messages.value.push({ role: 'ai', text: '网络异常，请稍后再试。' })
  } finally {
    loading.value = false
    scrollToBottom()
  }
}

function handleProductClick(productId) {
  emit('highlightProduct', productId)
}

function scrollToBottom() {
  nextTick(() => {
    if (chatBody.value) {
      chatBody.value.scrollTop = chatBody.value.scrollHeight
    }
  })
}

function handleKeydown(e) {
  if (e.key === 'Enter' && !e.shiftKey) {
    e.preventDefault()
    sendMessage()
  }
}

function handleAiSearch(e) {
  visible.value = true
  input.value = e.detail.message
  sendMessage()
}

onMounted(() => {
  window.addEventListener('ai-search', handleAiSearch)
})
onUnmounted(() => {
  window.removeEventListener('ai-search', handleAiSearch)
})
</script>

<template>
  <!-- 浮动按钮 -->
  <div class="ai-fab" @click="togglePanel">
    <el-badge :value="visible ? '' : 'AI'" :hidden="visible" type="danger">
      <el-button
        :type="visible ? 'danger' : 'primary'"
        circle
        :icon="ChatDotSquare"
        size="large"
        class="fab-btn"
      />
    </el-badge>
  </div>

  <!-- 对话面板 -->
  <transition name="slide">
    <div v-show="visible" class="ai-panel">
      <div class="panel-header">
        <el-icon :size="20"><Promotion /></el-icon>
        <span>AI 智能导购</span>
        <el-button text :icon="ChatDotSquare" @click="togglePanel" style="margin-left: auto" />
      </div>

      <div class="panel-body" ref="chatBody">
        <div
          v-for="(msg, idx) in messages"
          :key="idx"
          :class="['msg-row', msg.role === 'user' ? 'msg-user' : 'msg-ai']"
        >
          <div class="msg-content">
            <template v-if="msg.role === 'ai'">
              <div class="ai-avatar">AI</div>
              <div class="msg-bubble ai-bubble">
                <div style="white-space: pre-wrap">{{ msg.text }}</div>
                <div v-if="msg.products" class="recommend-links">
                  <el-tag
                    v-for="p in msg.products"
                    :key="p.productId"
                    type="success"
                    effect="plain"
                    size="small"
                    class="rec-tag"
                    @click="handleProductClick(p.productId)"
                  >
                    {{ p.productName }}
                  </el-tag>
                </div>
              </div>
            </template>
            <template v-else>
              <div class="msg-bubble user-bubble">{{ msg.text }}</div>
              <div class="user-avatar">我</div>
            </template>
          </div>
        </div>

        <div v-if="loading" class="msg-row msg-ai">
          <div class="msg-content">
            <div class="ai-avatar">AI</div>
            <div class="msg-bubble ai-bubble">
              <span class="loading-dots">思考中<span>.</span><span>.</span><span>.</span></span>
            </div>
          </div>
        </div>
      </div>

      <div class="panel-footer">
        <el-input
          v-model="input"
          type="textarea"
          :rows="2"
          placeholder="输入你想看的书，比如：推荐一本计算机经典..."
          :disabled="loading"
          @keydown="handleKeydown"
        />
        <el-button
          type="primary"
          :loading="loading"
          @click="sendMessage"
          style="margin-top: 8px; width: 100%"
        >
          发送
        </el-button>
      </div>
    </div>
  </transition>
</template>

<style scoped>
/* 浮动按钮 */
.ai-fab {
  position: fixed;
  right: 24px;
  bottom: 24px;
  z-index: 2000;
  cursor: pointer;
}
.fab-btn {
  width: 52px;
  height: 52px;
  font-size: 22px;
  box-shadow: 0 4px 14px rgba(64, 158, 255, 0.4);
}

/* 对话面板 */
.ai-panel {
  position: fixed;
  right: 24px;
  bottom: 88px;
  width: 380px;
  height: 560px;
  background: #fff;
  border-radius: 16px;
  box-shadow: 0 8px 32px rgba(0, 0, 0, 0.15);
  z-index: 1999;
  display: flex;
  flex-direction: column;
  overflow: hidden;
}
.panel-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 14px 16px;
  background: linear-gradient(135deg, #409eff, #337ecc);
  color: #fff;
  font-size: 15px;
  font-weight: 600;
}
.panel-body {
  flex: 1;
  overflow-y: auto;
  padding: 12px 14px;
  background: #f5f7fa;
}
.panel-footer {
  padding: 12px 14px;
  border-top: 1px solid #e4e7ed;
  background: #fff;
}

/* 消息 */
.msg-row {
  margin-bottom: 14px;
}
.msg-content {
  display: flex;
  gap: 8px;
  align-items: flex-start;
}
.msg-user .msg-content {
  justify-content: flex-end;
}
.msg-ai .msg-content {
  justify-content: flex-start;
}
.ai-avatar,
.user-avatar {
  width: 32px;
  height: 32px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 12px;
  font-weight: bold;
  flex-shrink: 0;
}
.ai-avatar {
  background: #409eff;
  color: #fff;
}
.user-avatar {
  background: #67c23a;
  color: #fff;
}
.msg-bubble {
  max-width: 260px;
  padding: 10px 14px;
  border-radius: 12px;
  font-size: 14px;
  line-height: 1.6;
  color: #303133;
}
.ai-bubble {
  background: #fff;
  border-top-left-radius: 4px;
  box-shadow: 0 1px 4px rgba(0, 0, 0, 0.06);
}
.user-bubble {
  background: #409eff;
  color: #fff;
  border-top-right-radius: 4px;
}

/* 推荐标签 */
.recommend-links {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-top: 8px;
}
.rec-tag {
  cursor: pointer;
  transition: transform 0.15s;
}
.rec-tag:hover {
  transform: scale(1.05);
}

/* 加载动画 */
.loading-dots span {
  animation: dot 1.4s infinite;
  opacity: 0;
}
.loading-dots span:nth-child(2) { animation-delay: 0.2s; }
.loading-dots span:nth-child(3) { animation-delay: 0.4s; }
@keyframes dot {
  0%, 60%, 100% { opacity: 0; }
  30% { opacity: 1; }
}

/* 过渡 */
.slide-enter-active,
.slide-leave-active {
  transition: all 0.3s ease;
}
.slide-enter-from,
.slide-leave-to {
  opacity: 0;
  transform: translateY(20px) scale(0.95);
}
</style>
