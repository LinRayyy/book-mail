<script setup>
import { ref } from 'vue'
import { getProduct } from '../api'

const props = defineProps({
  product: { type: Object, required: true },
})

const emit = defineEmits(['highlight'])

const dialogVisible = ref(false)
const detail = ref(null)

async function showDetail() {
  try {
    const res = await getProduct(props.product.id)
    detail.value = res.data
  } catch {
    detail.value = props.product
  }
  dialogVisible.value = true
}

function getRatingColor(rating) {
  if (rating >= 95) return '#67C23A'
  if (rating >= 90) return '#409EFF'
  if (rating >= 80) return '#E6A23C'
  return '#F56C6C'
}

function getRatingType(rating) {
  if (rating >= 95) return 'success'
  if (rating >= 90) return 'primary'
  if (rating >= 80) return 'warning'
  return 'danger'
}
</script>

<template>
  <el-card
    shadow="hover"
    class="product-card"
    :body-style="{ padding: '16px' }"
  >
    <!-- 商品图片占位 -->
    <div class="card-image">
      <el-icon :size="48" color="#c0c4cc"><PictureFilled /></el-icon>
    </div>

    <div class="card-body">
      <h3 class="card-title" @click="showDetail">{{ product.name }}</h3>

      <!-- 标签 -->
      <div class="tag-row" v-if="product.tags">
        <el-tag
          v-for="tag in product.tags.split(',')"
          :key="tag"
          size="small"
          type="info"
          class="product-tag"
        >
          {{ tag }}
        </el-tag>
      </div>

      <!-- 价格 -->
      <div class="price-row">
        <span class="price">¥{{ product.price }}</span>
      </div>

      <!-- 好评率 -->
      <div class="rating-row">
        <span class="rating-label">好评率</span>
        <el-tag :type="getRatingType(product.rating)" size="small" effect="dark">
          {{ product.rating }}%
        </el-tag>
      </div>

      <el-button type="primary" size="small" class="detail-btn" @click="showDetail">
        查看详情
      </el-button>
    </div>
  </el-card>

  <!-- 商品详情弹窗 -->
  <el-dialog
    v-model="dialogVisible"
    :title="product.name"
    width="500px"
    destroy-on-close
  >
    <el-descriptions :column="2" border v-if="detail">
      <el-descriptions-item label="价格" width="120px">
        <span style="color: #f56c6c; font-size: 18px; font-weight: bold">
          ¥{{ detail.price }}
        </span>
      </el-descriptions-item>
      <el-descriptions-item label="库存">{{ detail.stock }} 件</el-descriptions-item>
      <el-descriptions-item label="分类">{{ detail.category }}</el-descriptions-item>
      <el-descriptions-item label="好评率">
        <el-tag :type="getRatingType(detail.rating)" size="small" effect="dark">
          {{ detail.rating }}%
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="标签" :span="2">
        <el-tag
          v-for="tag in (detail.tags || '').split(',')"
          :key="tag"
          size="small"
          style="margin-right: 6px"
        >
          {{ tag }}
        </el-tag>
      </el-descriptions-item>
      <el-descriptions-item label="简介" :span="2">
        {{ detail.description }}
      </el-descriptions-item>
    </el-descriptions>
  </el-dialog>
</template>

<style scoped>
.product-card {
  border-radius: 12px;
  transition: transform 0.2s, box-shadow 0.2s;
  cursor: pointer;
}
.product-card:hover {
  transform: translateY(-4px);
}
.card-image {
  height: 140px;
  background: #f5f7fa;
  border-radius: 8px;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 12px;
}
.card-body {
  display: flex;
  flex-direction: column;
  gap: 8px;
}
.card-title {
  margin: 0;
  font-size: 15px;
  font-weight: 600;
  color: #303133;
  line-height: 1.4;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}
.card-title:hover {
  color: #409eff;
}
.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
}
.product-tag {
  margin: 0;
}
.price-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.price {
  color: #f56c6c;
  font-size: 20px;
  font-weight: bold;
}
.rating-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.rating-label {
  font-size: 13px;
  color: #909399;
}
.detail-btn {
  margin-top: 4px;
  width: 100%;
}
</style>
