<script setup>
import { ref, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import {
  getAdminProducts, createProduct, updateProduct, deleteProduct
} from '../api'
import { Plus, Edit, Delete } from '@element-plus/icons-vue'

const router = useRouter()
const products = ref([])
const loading = ref(false)

// 表单弹窗
const dialogVisible = ref(false)
const dialogTitle = ref('')
const form = ref({ name: '', description: '', price: 0, stock: 0, imageUrl: '', category: '', rating: 90, tags: '' })
const editingId = ref(null)
const formLoading = ref(false)

// 删除确认
const deletingId = ref(null)
const deleteVisible = ref(false)

const user = JSON.parse(sessionStorage.getItem('mall_user') || '{}')

async function loadData() {
  loading.value = true
  try {
    const res = await getAdminProducts()
    products.value = res.data
  } catch { /* ignore */ }
  finally { loading.value = false }
}

function openAdd() {
  editingId.value = null
  dialogTitle.value = '添加商品'
  form.value = { name: '', description: '', price: 0, stock: 0, imageUrl: '', category: '', rating: 90, tags: '' }
  dialogVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  dialogTitle.value = '编辑商品'
  form.value = { ...row }
  dialogVisible.value = true
}

async function save() {
  formLoading.value = true
  try {
    if (editingId.value) {
      await updateProduct(editingId.value, form.value)
    } else {
      await createProduct(form.value)
    }
    dialogVisible.value = false
    await loadData()
  } catch { /* ignore */ }
  finally { formLoading.value = false }
}

function confirmDelete(row) {
  deletingId.value = row.id
  deleteVisible.value = true
}

async function doDelete() {
  try {
    await deleteProduct(deletingId.value)
    deleteVisible.value = false
    await loadData()
  } catch { /* ignore */ }
}

function logout() {
  sessionStorage.removeItem('mall_user')
  router.push('/login')
}

function backToShop() {
  router.push('/')
}

onMounted(loadData)
</script>

<template>
  <el-container>
    <!-- 顶部导航 -->
    <el-header class="admin-header">
      <div class="header-left">
        <span class="logo">📚 Mall 后台管理</span>
      </div>
      <div class="header-right">
        <el-tag type="warning" effect="dark" size="small">
          管理员：{{ user.username }}
        </el-tag>
        <el-button size="small" @click="backToShop">返回商城</el-button>
        <el-button size="small" type="danger" @click="logout">退出登录</el-button>
      </div>
    </el-header>

    <el-main class="admin-main">
      <!-- 工具栏 -->
      <div class="toolbar">
        <h3>商品管理</h3>
        <el-button type="primary" :icon="Plus" @click="openAdd">添加商品</el-button>
      </div>

      <!-- 表格 -->
      <el-table
        :data="products"
        v-loading="loading"
        stripe
        border
        style="width: 100%"
      >
        <el-table-column prop="id" label="ID" width="60" align="center" />
        <el-table-column prop="name" label="名称" min-width="180" show-overflow-tooltip />
        <el-table-column prop="category" label="分类" width="120" />
        <el-table-column prop="price" label="价格" width="100" align="center">
          <template #default="{ row }">
            <span style="color: #f56c6c; font-weight: bold">¥{{ row.price }}</span>
          </template>
        </el-table-column>
        <el-table-column prop="stock" label="库存" width="80" align="center" />
        <el-table-column prop="rating" label="好评率" width="100" align="center">
          <template #default="{ row }">
            <el-tag
              :type="row.rating >= 95 ? 'success' : row.rating >= 90 ? 'primary' : row.rating >= 80 ? 'warning' : 'danger'"
              size="small"
              effect="dark"
            >
              {{ row.rating }}%
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="160" align="center" fixed="right">
          <template #default="{ row }">
            <el-button size="small" :icon="Edit" @click="openEdit(row)">编辑</el-button>
            <el-button size="small" type="danger" :icon="Delete" @click="confirmDelete(row)">删除</el-button>
          </template>
        </el-table-column>
      </el-table>
    </el-main>
  </el-container>

  <!-- 添加/编辑 弹窗 -->
  <el-dialog
    v-model="dialogVisible"
    :title="dialogTitle"
    width="600px"
    destroy-on-close
  >
    <el-form :model="form" label-width="80px">
      <el-form-item label="名称" required>
        <el-input v-model="form.name" placeholder="请输入商品名称" />
      </el-form-item>
      <el-form-item label="简介">
        <el-input v-model="form.description" type="textarea" :rows="3" placeholder="请输入商品描述" />
      </el-form-item>
      <el-row :gutter="16">
        <el-col :span="8">
          <el-form-item label="价格" required>
            <el-input-number v-model="form.price" :min="0.01" :step="10" :precision="2" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="库存" required>
            <el-input-number v-model="form.stock" :min="0" :step="10" style="width: 100%" />
          </el-form-item>
        </el-col>
        <el-col :span="8">
          <el-form-item label="好评率" required>
            <el-input-number v-model="form.rating" :min="0" :max="100" :step="1" style="width: 100%" />
          </el-form-item>
        </el-col>
      </el-row>
      <el-form-item label="分类" required>
        <el-input v-model="form.category" placeholder="如：计算机科学、文学小说" />
      </el-form-item>
      <el-form-item label="标签">
        <el-input v-model="form.tags" placeholder="多个标签用逗号分隔，如：Java,入门" />
      </el-form-item>
      <el-form-item label="图片URL">
        <el-input v-model="form.imageUrl" placeholder="/images/xxx.jpg" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="dialogVisible = false">取消</el-button>
      <el-button type="primary" :loading="formLoading" @click="save">保存</el-button>
    </template>
  </el-dialog>

  <!-- 删除确认 -->
  <el-dialog v-model="deleteVisible" title="确认删除" width="360px">
    <p>确定要删除该商品吗？此操作不可撤销。</p>
    <template #footer>
      <el-button @click="deleteVisible = false">取消</el-button>
      <el-button type="danger" @click="doDelete">确认删除</el-button>
    </template>
  </el-dialog>
</template>

<style scoped>
.admin-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: linear-gradient(135deg, #1a1a2e, #16213e);
  color: #fff;
  padding: 0 24px;
}
.header-left, .header-right {
  display: flex;
  align-items: center;
  gap: 12px;
}
.logo {
  font-size: 18px;
  font-weight: 700;
}
.admin-main {
  padding: 20px;
  max-width: 1200px;
  margin: 0 auto;
  width: 100%;
}
.toolbar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}
.toolbar h3 {
  margin: 0;
  font-size: 18px;
  color: #303133;
}
</style>
