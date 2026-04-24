<script setup>
import { ref, onMounted } from 'vue'
import { getProducts } from '../api'
import ProductCard from '../components/ProductCard.vue'
import AIChat from '../components/AIChat.vue'

const products = ref([])
const loading = ref(true)
const error = ref('')
const highlightId = ref(null)

async function loadProducts() {
  try {
    const res = await getProducts()
    products.value = res.data
  } catch {
    error.value = '无法加载商品数据，请检查后端是否启动。'
  } finally {
    loading.value = false
  }
}

function handleHighlight(productId) {
  highlightId.value = productId
  setTimeout(() => {
    const el = document.getElementById(`product-${productId}`)
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
      el.classList.add('highlight-flash')
      setTimeout(() => el.classList.remove('highlight-flash'), 1500)
    }
  }, 200)
}

onMounted(loadProducts)
</script>

<template>
  <div class="page-wrap">
    <!-- 页面标题 -->
    <div class="page-title">
      <h2>所有商品</h2>
      <p>精选好书，AI 智能推荐</p>
    </div>

    <!-- 加载状态 -->
    <div v-if="loading" class="loading-wrap">
      <el-skeleton :rows="3" animated />
    </div>

    <!-- 错误提示 -->
    <el-alert v-if="error" :title="error" type="error" show-icon :closable="false" />

    <!-- 响应式商品网格 -->
    <el-row v-else :gutter="20">
      <el-col
        v-for="p in products"
        :key="p.id"
        :xs="24"
        :sm="12"
        :md="8"
        :lg="6"
        class="col-item"
      >
        <div
          :id="`product-${p.id}`"
          class="card-wrap"
          :class="{ 'is-highlight': highlightId === p.id }"
        >
          <ProductCard :product="p" @highlight="handleHighlight" />
        </div>
      </el-col>
    </el-row>

    <!-- AI 导购 -->
    <AIChat @highlightProduct="handleHighlight" />
  </div>
</template>

<style scoped>
.page-wrap {
  max-width: 1200px;
  margin: 0 auto;
  padding: 28px 20px 40px;
  min-height: calc(100vh - 60px);
}
.page-title {
  text-align: center;
  margin-bottom: 32px;
}
.page-title h2 {
  margin: 0 0 6px;
  font-size: 26px;
  color: #303133;
}
.page-title p {
  margin: 0;
  color: #909399;
  font-size: 14px;
}
.loading-wrap {
  padding: 60px 20px;
}
.col-item {
  margin-bottom: 20px;
}
.card-wrap {
  transition: all 0.3s;
  height: 100%;
}
.card-wrap.is-highlight {
  animation: highlightPulse 1.5s ease;
}
@keyframes highlightPulse {
  0%, 100% { transform: scale(1); box-shadow: 0 0 0 0 rgba(64, 158, 255, 0); }
  30% { transform: scale(1.03); box-shadow: 0 0 20px 8px rgba(64, 158, 255, 0.25); }
  70% { transform: scale(1.02); box-shadow: 0 0 12px 4px rgba(64, 158, 255, 0.12); }
}
</style>
