<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRouter } from 'vue-router'
import { getProducts, getProduct } from '../api'
import AIChat from '../components/AIChat.vue'
import {
  Search, ShoppingCart, User, Location, Bell, Star,
  TrendCharts, Clock, ChatDotSquare
} from '@element-plus/icons-vue'

const router = useRouter()
const user = JSON.parse(sessionStorage.getItem('mall_user') || '{}')
const products = ref([])
const loading = ref(true)
const searchKeyword = ref('')
const aiSearchEnabled = ref(false)
const highlightId = ref(null)

// ============ 搜索 & 分类筛选 ============
const activeCategory = ref('')
const activeSubCategory = ref('')

const filteredProducts = computed(() => {
  let list = products.value
  // 分类筛选
  if (activeCategory.value) {
    list = list.filter(p => p.category === activeCategory.value)
  }
  // 子分类筛选（匹配标签）
  if (activeSubCategory.value) {
    list = list.filter(p => {
      const tags = (p.tags || '').toLowerCase()
      const name = p.name.toLowerCase()
      const desc = (p.description || '').toLowerCase()
      const kw = activeSubCategory.value.toLowerCase()
      return tags.includes(kw) || name.includes(kw) || desc.includes(kw)
    })
  }
  // 关键词搜索
  if (searchKeyword.value.trim()) {
    const kw = searchKeyword.value.trim().toLowerCase()
    list = list.filter(p =>
      p.name.toLowerCase().includes(kw) ||
      (p.tags || '').toLowerCase().includes(kw) ||
      p.category.toLowerCase().includes(kw) ||
      (p.description || '').toLowerCase().includes(kw)
    )
  }
  return list
})

function handleSearch() {
  // 如果启用了 AI 搜索，弹出 AI 导购面板
  if (aiSearchEnabled.value && searchKeyword.value.trim()) {
    // 将搜索词填入 AI 导购并打开面板 — 通过自定义事件触发 AIChat
    window.dispatchEvent(new CustomEvent('ai-search', {
      detail: { message: searchKeyword.value.trim() }
    }))
    return
  }
  // 否则本地过滤（filteredProducts 自动响应）
}

function filterByCategory(name) {
  activeCategory.value = activeCategory.value === name ? '' : name
  activeSubCategory.value = ''
}

function filterBySubCategory(sub) {
  activeSubCategory.value = activeSubCategory.value === sub ? '' : sub
}

function filterByBanner(category) {
  activeCategory.value = category
  activeSubCategory.value = ''
  // 滚动到商品区
  setTimeout(() => {
    document.querySelector('.recommend-section')?.scrollIntoView({ behavior: 'smooth' })
  }, 100)
}

// ============ 商品详情弹窗 ============
const detailDialog = ref(false)
const detailData = ref(null)

async function showDetail(id) {
  try {
    const res = await getProduct(id)
    detailData.value = res.data
  } catch {
    detailData.value = products.value.find((p) => p.id === id) || null
  }
  detailDialog.value = true
}

// ============ 顶部灰色栏 ============
const topLinks = ['我的订单', '客户服务', '网站导航', '帮助中心']

// ============ 分类侧栏 ============
const categories = [
  { name: '计算机科学', icon: '💻', subs: ['Java', 'Python', '前端开发', '算法', '数据库'] },
  { name: '文学小说', icon: '📖', subs: ['中国文学', '外国文学', '经典名著', '推理悬疑'] },
  { name: '科幻奇幻', icon: '🚀', subs: ['科幻', '奇幻', '科幻', '末日幻想'] },
  { name: '经济管理', icon: '📊', subs: ['投资理财', '管理学', '经济学', '商业史'] },
  { name: '考试考研', icon: '🎯', subs: ['考研', '公务员', '英语考试', '职业资格'] },
  { name: '人文社科', icon: '🏛️', subs: ['哲学', '历史', '心理学', '社会学'] },
  { name: '生活休闲', icon: '🌿', subs: ['烹饪', '旅行', '健身', '摄影'] },
  { name: '少儿读物', icon: '🧒', subs: ['绘本', '科普', '教辅', '童话'] },
]

// ============ 轮播图 ============
const bannerSlides = [
  { bg: 'linear-gradient(135deg, #1a1a2e, #16213e)', icon: '📚', title: '计算机经典', sub: '全场低至 7 折' },
  { bg: 'linear-gradient(135deg, #e1251b, #b71c1c)', icon: '🏆', title: '文学盛宴', sub: '诺贝尔文学奖作品展' },
  { bg: 'linear-gradient(135deg, #0f3460, #1a5276)', icon: '🌌', title: '科幻新纪元', sub: '刘慈欣作品专区' },
  { bg: 'linear-gradient(135deg, #2d3436, #636e72)', icon: '🎓', title: '学习加油站', sub: '考试用书 5 折起' },
]

// ============ 秒杀倒计时 ============
const countdown = ref({ h: 2, m: 30, s: 0 })
let timer = null

function startCountdown() {
  let total = 2 * 3600 + 30 * 60
  timer = setInterval(() => {
    total--
    if (total <= 0) total = 24 * 3600
    countdown.value = {
      h: Math.floor(total / 3600),
      m: Math.floor((total % 3600) / 60),
      s: total % 60,
    }
  }, 1000)
}

// ============ 秒杀商品（取前4个商品+降价） ============
const flashItems = computed(() => {
  return products.value.slice(0, 4).map(p => ({
    ...p,
    flashPrice: +(p.price * (0.5 + Math.random() * 0.3)).toFixed(2),
  }))
})

// ============ 用户快捷入口 ============
const quickEntries = [
  { icon: '🎫', label: '优惠券', count: '3张' },
  { icon: '💎', label: '京豆', count: '1280' },
  { icon: '🧧', label: '红包', count: '5个' },
]

// ============ 数据加载 ============
async function loadProducts() {
  try {
    const res = await getProducts()
    products.value = res.data
  } catch { /* ignore */ }
  finally { loading.value = false }
}

function handleHighlight(id) {
  highlightId.value = id
  setTimeout(() => {
    const el = document.getElementById(`product-${id}`)
    if (el) {
      el.scrollIntoView({ behavior: 'smooth', block: 'center' })
      el.classList.add('highlight-flash')
      setTimeout(() => el.classList.remove('highlight-flash'), 1500)
    }
  }, 200)
}

// ============ 分类主题色映射 ============
const categoryColors = {
  '计算机科学': { bg: '#e3f2fd', icon: '#1976d2' },
  '文学小说': { bg: '#fce4ec', icon: '#c62828' },
  '科幻奇幻': { bg: '#f3e5f5', icon: '#7b1fa2' },
  '科幻小说': { bg: '#f3e5f5', icon: '#7b1fa2' },
  '经济管理': { bg: '#e8f5e9', icon: '#2e7d32' },
  '考试考研': { bg: '#fff3e0', icon: '#e65100' },
  '人文社科': { bg: '#e0f2f1', icon: '#00695c' },
  '生活休闲': { bg: '#f9fbe7', icon: '#827717' },
  '少儿读物': { bg: '#fce4ec', icon: '#d81b60' },
}

function getCategoryColor(category) {
  return categoryColors[category] || { bg: '#f5f7fa', icon: '#909399' }
}

function goAdmin() {
  router.push('/admin')
}

function logout() {
  sessionStorage.removeItem('mall_user')
  router.push('/login')
}

function getRatingTag(rating) {
  if (rating >= 95) return { text: '好评如潮', type: 'success' }
  if (rating >= 90) return { text: '好评率 ' + rating + '%', type: 'primary' }
  if (rating >= 80) return { text: '好评率 ' + rating + '%', type: 'warning' }
  return { text: '好评率 ' + rating + '%', type: 'danger' }
}

onMounted(() => {
  loadProducts()
  startCountdown()
})
onUnmounted(() => { clearInterval(timer) })
</script>

<template>
  <div class="jd-home">
    <!-- ===== 顶部灰色工具栏 ===== -->
    <div class="top-bar">
      <div class="top-bar-inner">
        <div class="top-left">
          <span class="welcome">你好，{{ user.username || 'EIKO纯路人' }}</span>
          <el-divider direction="vertical" />
          <span class="logout-link" @click="logout">退出</span>
        </div>
        <div class="top-right">
          <a v-for="link in topLinks" :key="link" class="top-link">{{ link }}</a>
          <el-divider v-if="user.role === 'ADMIN'" direction="vertical" />
          <a v-if="user.role === 'ADMIN'" class="top-link admin-link" @click="goAdmin">后台管理</a>
        </div>
      </div>
    </div>

    <!-- ===== 搜索区域 ===== -->
    <div class="search-bar">
      <div class="search-inner">
        <!-- Logo -->
        <div class="logo-area" @click="router.push('/')">
          <span class="logo-icon">📚</span>
          <span class="logo-text">Mall<span class="logo-dot">.</span>书城</span>
        </div>

        <!-- 搜索框 -->
        <div class="search-box">
          <div class="search-input-wrap">
            <el-input
              v-model="searchKeyword"
              placeholder="搜索图书、作者、出版社..."
              size="large"
              clearable
              class="search-input"
            />
            <div class="ai-toggle" @click="aiSearchEnabled = !aiSearchEnabled">
              <span class="ai-label" :class="{ active: aiSearchEnabled }">AI</span>
              <span class="ai-label-text">AI 搜索</span>
            </div>
          </div>
          <el-button type="primary" class="search-btn" :icon="Search" @click="handleSearch">搜索</el-button>
        </div>

        <!-- 右侧图标 -->
        <div class="header-actions">
          <el-badge :value="3" :hidden="false" class="cart-badge">
            <el-button :icon="ShoppingCart" text style="color:#666; font-size:20px" />
          </el-badge>
        </div>
      </div>
    </div>

    <!-- ===== 主内容区：分类 + 轮播 + 用户面板 ===== -->
    <div class="hero-section">
      <div class="hero-inner">
        <!-- 左侧分类 -->
        <div class="category-sidebar">
          <div
            v-for="cat in categories"
            :key="cat.name"
            class="category-item"
            :class="{ active: activeCategory === cat.name }"
            @click="filterByCategory(cat.name)"
          >
            <span class="cat-icon">{{ cat.icon }}</span>
            <span class="cat-name">{{ cat.name }}</span>
            <span class="cat-arrow">›</span>
            <!-- 悬浮菜单 -->
            <div class="sub-menu" @click.stop>
              <span
                v-for="sub in cat.subs"
                :key="sub"
                class="sub-item"
                :class="{ active: activeSubCategory === sub }"
                @click="filterBySubCategory(sub)"
              >{{ sub }}</span>
            </div>
          </div>
        </div>

        <!-- 中间轮播 -->
        <div class="carousel-area">
          <el-carousel :interval="4000" height="380px" indicator-position="inside">
            <el-carousel-item v-for="(slide, idx) in bannerSlides" :key="idx">
              <div class="banner-slide" :style="{ background: slide.bg }">
                <div class="banner-content">
                  <span class="banner-icon">{{ slide.icon }}</span>
                  <h2>{{ slide.title }}</h2>
                  <p>{{ slide.sub }}</p>
                  <el-button type="danger" round @click="filterByBanner(slide.title)">立即查看</el-button>
                </div>
              </div>
            </el-carousel-item>
          </el-carousel>
        </div>

        <!-- 右侧用户面板 -->
        <div class="user-panel">
          <!-- 用户信息 -->
          <div class="panel-user">
            <div class="avatar-circle">
              <el-icon :size="28" color="#fff"><User /></el-icon>
            </div>
            <div class="panel-user-info">
              <p class="panel-greeting">你好，{{ user.username || 'EIKO纯路人' }}</p>
              <el-button size="small" text style="color:#e1251b; padding:0" @click="logout">退出</el-button>
            </div>
          </div>

          <!-- 快捷入口 -->
          <div class="quick-entries">
            <div v-for="item in quickEntries" :key="item.label" class="quick-item">
              <span class="quick-icon">{{ item.icon }}</span>
              <span class="quick-label">{{ item.label }}</span>
              <span class="quick-count">{{ item.count }}</span>
            </div>
          </div>

          <!-- AI 导购入口 -->
          <div class="ai-entry-card">
            <div class="ai-entry-left">
              <el-icon :size="24" color="#e1251b"><ChatDotSquare /></el-icon>
              <div>
                <p class="ai-entry-title">AI 智能导购</p>
                <p class="ai-entry-desc">24小时在线为您服务</p>
              </div>
            </div>
            <el-tag type="danger" size="small" round>咨询</el-tag>
          </div>

          <!-- 公告 -->
          <div class="notice-bar">
            <el-icon :size="14" color="#e1251b"><Bell /></el-icon>
            <span class="notice-text">满99包邮 · 新用户首单立减10元</span>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== 秒杀区域 ===== -->
    <div class="flash-section">
      <div class="section-inner">
        <div class="flash-header">
          <div class="flash-title-left">
            <el-icon :size="22" color="#e1251b"><Clock /></el-icon>
            <h3>智能图书秒杀</h3>
          </div>
          <div class="countdown">
            <span class="countdown-label">距结束</span>
            <span class="time-block">{{ String(countdown.h).padStart(2,'0') }}</span>
            <span class="time-sep">:</span>
            <span class="time-block">{{ String(countdown.m).padStart(2,'0') }}</span>
            <span class="time-sep">:</span>
            <span class="time-block">{{ String(countdown.s).padStart(2,'0') }}</span>
          </div>
          <el-button text class="more-link">更多 ›</el-button>
        </div>
        <div class="flash-grid" v-if="!loading">
          <div v-for="item in flashItems" :key="'f'+item.id" class="flash-card" @click="showDetail(item.id)">
            <div class="flash-img">
              <el-icon :size="36" color="#c0c4cc"><Star /></el-icon>
            </div>
            <div class="flash-info">
              <p class="flash-name">{{ item.name }}</p>
              <div class="flash-price-row">
                <span class="flash-price">¥{{ item.flashPrice }}</span>
                <span class="flash-original">¥{{ item.price }}</span>
              </div>
              <el-tag size="small" type="danger" effect="dark" class="flash-tag">秒杀价</el-tag>
            </div>
          </div>
        </div>
      </div>
    </div>

    <!-- ===== 商品推荐 ===== -->
    <div class="recommend-section">
      <div class="section-inner">
        <div class="recommend-header">
          <el-icon :size="20" color="#e1251b"><TrendCharts /></el-icon>
          <h3>为你推荐</h3>
        </div>

        <!-- 加载 -->
        <div v-if="loading" style="padding: 40px 0">
          <el-skeleton :rows="2" animated />
        </div>

        <!-- 筛选状态栏 -->
        <div class="filter-bar" v-if="activeCategory || activeSubCategory || searchKeyword.trim()">
          <span class="filter-label">当前筛选：</span>
          <el-tag v-if="activeCategory" closable size="small" @close="filterByCategory(activeCategory)">
            {{ activeCategory }}
          </el-tag>
          <el-tag v-if="activeSubCategory" closable size="small" @close="filterBySubCategory(activeSubCategory)" type="success">
            {{ activeSubCategory }}
          </el-tag>
          <el-tag v-if="searchKeyword.trim()" closable size="small" @close="searchKeyword = ''" type="warning">
            {{ searchKeyword.trim() }}
          </el-tag>
          <span class="filter-count">共 {{ filteredProducts.length }} 件商品</span>
          <el-button text size="small" style="color:#e1251b" @click="activeCategory=''; activeSubCategory=''; searchKeyword=''">
            清除全部
          </el-button>
        </div>

        <!-- 商品网格 -->
        <div class="product-grid" v-if="filteredProducts.length > 0">
          <div
            v-for="p in filteredProducts"
            :key="p.id"
            :id="`product-${p.id}`"
            class="product-card"
            :class="{ 'is-highlight': highlightId === p.id }"
            @click="showDetail(p.id)"
          >
            <!-- 图片区 -->
            <div class="pc-img" :style="{ background: getCategoryColor(p.category).bg }">
              <el-icon :size="44" :color="getCategoryColor(p.category).icon"><Star /></el-icon>
            </div>

            <!-- 标签 -->
            <div class="pc-tags">
              <el-tag size="small" type="danger" effect="dark" class="jd-tag">京东自营</el-tag>
              <el-tag size="small" :type="getRatingTag(p.rating).type" effect="plain" class="rating-tag">
                {{ getRatingTag(p.rating).text }}
              </el-tag>
            </div>

            <!-- 名称 -->
            <p class="pc-name">{{ p.name }}</p>

            <!-- 标签列表 -->
            <div class="pc-tag-list" v-if="p.tags">
              <span v-for="t in p.tags.split(',')" :key="t" class="pc-tag-item">{{ t }}</span>
            </div>

            <!-- 价格 -->
            <div class="pc-price-row">
              <span class="pc-price">¥{{ p.price }}</span>
            </div>

            <!-- 操作 -->
            <div class="pc-actions">
              <el-button size="small" type="primary" round @click.stop="showDetail(p.id)">查看详情</el-button>
            </div>
          </div>
        </div>

        <!-- 空状态 -->
        <el-empty v-else-if="!loading" description="没有找到匹配的图书" style="padding: 40px 0">
          <el-button type="primary" size="small" @click="activeCategory=''; activeSubCategory=''; searchKeyword=''">
            清除筛选
          </el-button>
        </el-empty>
      </div>
    </div>

    <!-- ===== 商品详情弹窗 ===== -->
    <el-dialog
      v-model="detailDialog"
      :title="detailData?.name || '商品详情'"
      width="520px"
      destroy-on-close
    >
      <template v-if="detailData">
        <div class="detail-layout">
          <!-- 图片占位 -->
          <div class="detail-img" :style="{ background: getCategoryColor(detailData.category).bg }">
            <el-icon :size="56" :color="getCategoryColor(detailData.category).icon"><Star /></el-icon>
          </div>
          <!-- 信息 -->
          <div class="detail-info">
            <div class="detail-meta">
              <span class="detail-label">分类</span>
              <el-tag size="small">{{ detailData.category }}</el-tag>
            </div>
            <div class="detail-meta">
              <span class="detail-label">价格</span>
              <span class="detail-price">¥{{ detailData.price }}</span>
            </div>
            <div class="detail-meta">
              <span class="detail-label">库存</span>
              <span>{{ detailData.stock }} 件</span>
            </div>
            <div class="detail-meta">
              <span class="detail-label">好评率</span>
              <el-tag :type="getRatingTag(detailData.rating).type" effect="dark" size="small">
                {{ detailData.rating }}%
              </el-tag>
            </div>
            <div class="detail-meta" v-if="detailData.tags">
              <span class="detail-label">标签</span>
              <div style="display:flex; flex-wrap:wrap; gap:4px">
                <el-tag v-for="t in detailData.tags.split(',')" :key="t" size="small" type="info">
                  {{ t.trim() }}
                </el-tag>
              </div>
            </div>
          </div>
        </div>
        <el-divider />
        <div class="detail-desc">
          <strong>简介</strong>
          <p>{{ detailData.description }}</p>
        </div>
      </template>
    </el-dialog>

    <!-- ===== 页脚 ===== -->
    <div class="jd-footer">
      <div class="footer-inner">
        <div class="footer-links">
          <a>关于我们</a><span class="dot">·</span>
          <a>联系客服</a><span class="dot">·</span>
          <a>隐私政策</a><span class="dot">·</span>
          <a>用户协议</a>
        </div>
        <p class="footer-copy">Mall 电商平台 © 2026 — Spring Boot 3 + Vue 3</p>
      </div>
    </div>

    <!-- AI 导购 -->
    <AIChat @highlightProduct="handleHighlight" />
  </div>
</template>

<style scoped>
/* ============ 全局 ============ */
.jd-home {
  background: #f4f4f4;
  min-height: 100vh;
  font-family: -apple-system, BlinkMacSystemFont, 'Segoe UI', Roboto, 'PingFang SC', 'Microsoft YaHei', sans-serif;
}
.section-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 16px;
}

/* ============ 顶部工具栏 ============ */
.top-bar {
  background: #f5f5f5;
  border-bottom: 1px solid #eee;
  font-size: 12px;
}
.top-bar-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 16px;
  height: 32px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.top-left, .top-right {
  display: flex;
  align-items: center;
  gap: 8px;
}
.welcome {
  color: #e1251b;
  font-weight: 500;
}
.top-link {
  color: #666;
  cursor: pointer;
  text-decoration: none;
}
.top-link:hover {
  color: #e1251b;
}
.logout-link {
  color: #666;
  cursor: pointer;
}
.logout-link:hover {
  color: #e1251b;
}
.admin-link {
  color: #e1251b;
  font-weight: 500;
}

/* ============ 搜索区域 ============ */
.search-bar {
  background: #fff;
  border-bottom: 2px solid #e1251b;
  padding: 16px 0;
}
.search-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 16px;
  display: flex;
  align-items: center;
  gap: 24px;
}
.logo-area {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  flex-shrink: 0;
}
.logo-icon {
  font-size: 36px;
}
.logo-text {
  font-size: 24px;
  font-weight: 800;
  color: #e1251b;
}
.logo-dot { color: #e1251b; }
.search-box {
  flex: 1;
  display: flex;
  gap: 0;
  max-width: 620px;
}
.search-input-wrap {
  flex: 1;
  display: flex;
  border: 2px solid #e1251b;
  border-right: none;
  border-radius: 4px 0 0 4px;
  overflow: hidden;
}
.search-input-wrap :deep(.el-input__wrapper) {
  border: none !important;
  box-shadow: none !important;
  border-radius: 0;
}
.ai-toggle {
  display: flex;
  align-items: center;
  gap: 4px;
  padding: 0 10px;
  background: #fff;
  border-left: 1px solid #e4e7ed;
  cursor: pointer;
  user-select: none;
  flex-shrink: 0;
}
.ai-label {
  font-size: 11px;
  font-weight: 700;
  color: #c0c4cc;
  background: #f5f5f5;
  padding: 1px 5px;
  border-radius: 3px;
  transition: all 0.2s;
}
.ai-label.active {
  color: #fff;
  background: #e1251b;
}
.ai-label-text {
  font-size: 12px;
  color: #666;
}
.search-btn {
  border-radius: 0 4px 4px 0;
  background: #e1251b;
  border-color: #e1251b;
  padding: 0 24px;
  font-size: 15px;
}
.search-btn:hover {
  background: #c91a12;
  border-color: #c91a12;
}
.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-left: auto;
}

/* ============ Hero 区 ============ */
.hero-section {
  max-width: 1200px;
  margin: 12px auto 0;
  padding: 0 16px;
}
.hero-inner {
  display: flex;
  gap: 12px;
}

/* --- 分类侧栏 --- */
.category-sidebar {
  width: 200px;
  background: #2c2c2c;
  border-radius: 8px;
  overflow: hidden;
  flex-shrink: 0;
}
.category-item {
  display: flex;
  align-items: center;
  padding: 8px 12px;
  cursor: pointer;
  color: #ddd;
  font-size: 13px;
  position: relative;
  transition: background 0.15s;
}
.category-item:hover {
  background: #e1251b;
  color: #fff;
}
.category-item.active {
  background: #e1251b;
  color: #fff;
}
.category-item.active .cat-arrow { color: #fff; }
.category-item:hover .cat-arrow { color: #fff; }
.category-item:hover .sub-menu { display: flex; }
.cat-icon { margin-right: 8px; font-size: 16px; }
.cat-name { flex: 1; }
.cat-arrow { color: #888; font-size: 18px; }
.sub-menu {
  display: none;
  position: absolute;
  left: 100%;
  top: 0;
  width: 600px;
  min-height: 100%;
  background: #fff;
  border: 1px solid #e4e7ed;
  border-radius: 0 8px 8px 0;
  box-shadow: 4px 4px 12px rgba(0,0,0,0.1);
  padding: 20px;
  gap: 12px;
  flex-wrap: wrap;
  align-content: flex-start;
  z-index: 50;
}
.sub-item {
  padding: 4px 14px;
  font-size: 13px;
  color: #333;
  background: #f5f7fa;
  border-radius: 4px;
  cursor: pointer;
  transition: all 0.15s;
}
.sub-item:hover {
  background: #e1251b;
  color: #fff;
}
.sub-item.active {
  background: #e1251b;
  color: #fff;
}

/* --- 轮播 --- */
.carousel-area {
  flex: 1;
  border-radius: 8px;
  overflow: hidden;
}
.banner-slide {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
}
.banner-content {
  text-align: center;
  color: #fff;
}
.banner-icon { font-size: 60px; display: block; margin-bottom: 8px; }
.banner-content h2 { font-size: 32px; margin: 0 0 6px; font-weight: 700; }
.banner-content p { font-size: 16px; margin: 0 0 16px; opacity: 0.9; }

/* --- 用户面板 --- */
.user-panel {
  width: 220px;
  background: #fff;
  border-radius: 8px;
  padding: 16px;
  flex-shrink: 0;
  box-shadow: 0 1px 4px rgba(0,0,0,0.06);
}
.panel-user {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 16px;
}
.avatar-circle {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  background: linear-gradient(135deg, #e1251b, #ff6b6b);
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.panel-user-info p {
  margin: 0;
  font-size: 13px;
  font-weight: 600;
  color: #303133;
}
.quick-entries {
  display: flex;
  justify-content: space-around;
  margin-bottom: 16px;
  padding: 12px 0;
  border-top: 1px solid #f0f0f0;
  border-bottom: 1px solid #f0f0f0;
}
.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
  cursor: pointer;
}
.quick-icon { font-size: 22px; }
.quick-label { font-size: 11px; color: #666; }
.quick-count { font-size: 14px; font-weight: 700; color: #e1251b; }

.ai-entry-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #fff5f5, #fff);
  border: 1px solid #ffd4d4;
  border-radius: 8px;
  padding: 10px 12px;
  margin-bottom: 12px;
  cursor: pointer;
  transition: box-shadow 0.2s;
}
.ai-entry-card:hover { box-shadow: 0 2px 8px rgba(225,37,27,0.12); }
.ai-entry-left {
  display: flex;
  align-items: center;
  gap: 8px;
}
.ai-entry-title { margin: 0; font-size: 13px; font-weight: 600; color: #303133; }
.ai-entry-desc { margin: 2px 0 0; font-size: 11px; color: #909399; }
.notice-bar {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 12px;
  color: #666;
}
.notice-text { overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }

/* ============ 秒杀区域 ============ */
.flash-section {
  margin-top: 16px;
  background: #fff;
  border-radius: 8px;
  padding: 16px 0;
}
.flash-header {
  display: flex;
  align-items: center;
  gap: 16px;
  margin-bottom: 12px;
  padding: 0 16px;
}
.flash-title-left {
  display: flex;
  align-items: center;
  gap: 6px;
}
.flash-title-left h3 {
  margin: 0;
  font-size: 18px;
  color: #e1251b;
}
.countdown {
  display: flex;
  align-items: center;
  gap: 4px;
}
.countdown-label { font-size: 13px; color: #666; }
.time-block {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 28px;
  height: 28px;
  background: #2c2c2c;
  color: #fff;
  font-size: 16px;
  font-weight: 700;
  border-radius: 4px;
}
.time-sep { color: #2c2c2c; font-weight: 700; }
.more-link {
  margin-left: auto;
  color: #e1251b;
}
.flash-grid {
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 12px;
  padding: 0 16px;
}
.flash-card {
  display: flex;
  gap: 10px;
  padding: 12px;
  border: 1px solid #f0f0f0;
  border-radius: 8px;
  cursor: pointer;
  transition: box-shadow 0.2s;
}
.flash-card:hover { box-shadow: 0 2px 8px rgba(0,0,0,0.08); }
.flash-img {
  width: 60px;
  height: 80px;
  background: #f5f7fa;
  border-radius: 6px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.flash-info { flex: 1; min-width: 0; }
.flash-name {
  margin: 0 0 6px;
  font-size: 13px;
  color: #303133;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.flash-price-row {
  display: flex;
  align-items: baseline;
  gap: 6px;
}
.flash-price { color: #e1251b; font-size: 16px; font-weight: 700; }
.flash-original { color: #c0c4cc; font-size: 12px; text-decoration: line-through; }
.flash-tag { margin-top: 4px; }

/* ============ 为你推荐 ============ */
.recommend-section {
  margin-top: 16px;
  background: #fff;
  border-radius: 8px;
  padding: 20px 0 32px;
}
.recommend-header {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 0 16px 16px;
}
.recommend-header h3 {
  margin: 0;
  font-size: 20px;
  color: #303133;
}
.product-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(210px, 1fr));
  gap: 16px;
  padding: 0 16px;
}

/* ============ 筛选状态栏 ============ */
.filter-bar {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 16px 16px;
  flex-wrap: wrap;
}
.filter-label {
  font-size: 13px;
  color: #909399;
  flex-shrink: 0;
}
.filter-count {
  margin-left: auto;
  font-size: 13px;
  color: #909399;
  flex-shrink: 0;
}

/* --- 商品卡片 --- */
.product-card {
  background: #fff;
  border: 1px solid #f0f0f0;
  border-radius: 10px;
  padding: 14px;
  transition: all 0.25s;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.product-card:hover {
  transform: translateY(-4px);
  box-shadow: 0 8px 20px rgba(0,0,0,0.08);
  border-color: #e1251b;
}
.product-card.is-highlight {
  animation: highlightPulse 1.5s ease;
}
@keyframes highlightPulse {
  0%, 100% { transform: scale(1); box-shadow: 0 0 0 0 rgba(225,37,27,0); }
  30% { transform: scale(1.03); box-shadow: 0 0 20px 8px rgba(225,37,27,0.18); }
  70% { transform: scale(1.02); box-shadow: 0 0 12px 4px rgba(225,37,27,0.08); }
}

.pc-img {
  height: 160px;
  background: #f5f7fa;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
}
.pc-tags {
  display: flex;
  gap: 4px;
}
.jd-tag {
  font-size: 11px;
  padding: 0 6px;
  height: 20px;
  line-height: 20px;
}
.rating-tag {
  font-size: 11px;
  padding: 0 6px;
  height: 20px;
  line-height: 20px;
}
.pc-name {
  margin: 0;
  font-size: 14px;
  line-height: 1.4;
  color: #303133;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
  min-height: 40px;
}
.pc-tag-list {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
.pc-tag-item {
  padding: 1px 8px;
  background: #f5f7fa;
  border-radius: 4px;
  font-size: 11px;
  color: #909399;
}
.pc-price-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: auto;
}
.pc-price {
  color: #e1251b;
  font-size: 22px;
  font-weight: 800;
}
.pc-actions {
  display: flex;
  gap: 8px;
}

/* ============ 页脚 ============ */
.jd-footer {
  margin-top: 32px;
  background: #fff;
  border-top: 1px solid #e4e7ed;
  padding: 24px 0;
  text-align: center;
}
.footer-inner {
  max-width: 1200px;
  margin: 0 auto;
  padding: 0 16px;
}
.footer-links {
  display: flex;
  justify-content: center;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}
.footer-links a {
  color: #666;
  font-size: 13px;
  cursor: pointer;
}
.footer-links a:hover { color: #e1251b; }
.dot { color: #dcdfe6; }
.footer-copy { margin: 0; color: #909399; font-size: 12px; }

/* ============ 详情弹窗 ============ */
.detail-layout {
  display: flex;
  gap: 20px;
}
.detail-img {
  width: 160px;
  height: 220px;
  background: #f5f7fa;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}
.detail-info {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 10px;
}
.detail-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 14px;
}
.detail-label {
  color: #909399;
  width: 48px;
  flex-shrink: 0;
}
.detail-price {
  color: #e1251b;
  font-size: 24px;
  font-weight: 800;
}
.detail-desc p {
  margin: 8px 0 0;
  font-size: 14px;
  line-height: 1.7;
  color: #606266;
}
</style>
