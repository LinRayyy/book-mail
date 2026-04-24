import axios from 'axios'

const api = axios.create({
  baseURL: '/api',
  timeout: 30000,
})

export function login(username, password) {
  return api.post('/login', { username, password })
}

export function getProducts() {
  return api.get('/products')
}

export function getProduct(id) {
  return api.get(`/products/${id}`)
}

export function aiChat(message) {
  return api.post('/ai/chat', { message })
}

// 管理员接口
export function getAdminProducts() {
  return api.get('/admin/products')
}

export function getAdminProduct(id) {
  return api.get(`/admin/products/${id}`)
}

export function createProduct(data) {
  return api.post('/admin/products', data)
}

export function updateProduct(id, data) {
  return api.put(`/admin/products/${id}`, data)
}

export function deleteProduct(id) {
  return api.delete(`/admin/products/${id}`)
}
