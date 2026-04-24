/**
 * 图书数据导入脚本
 *
 * 用法：
 *   node scripts/import-books.js <JSON文件路径>
 *
 * JSON 格式要求（数组）：
 *   [
 *     {
 *       "name": "书名",
 *       "description": "简介",
 *       "price": 59.00,
 *       "stock": 100,
 *       "imageUrl": "/images/xxx.jpg",
 *       "category": "分类",
 *       "rating": 95.0,
 *       "tags": "标签1,标签2"
 *     }
 *   ]
 *
 * 不传文件路径时，默认读取 scripts/books.json
 */

const http = require('http')
const fs = require('fs')
const path = require('path')

// ===== 配置 =====
const API_BASE = 'http://localhost:8081/api'
const DEFAULT_FILE = path.join(__dirname, 'books.json')

// ===== HTTP 请求封装 =====
function request(method, urlPath, body) {
  return new Promise((resolve, reject) => {
    // 确保 urlPath 是相对路径（去掉前导 /），拼接到 base 后面
    const finalUrl = API_BASE + '/' + urlPath.replace(/^\//, '')
    const url = new URL(finalUrl)
    const options = {
      hostname: url.hostname,
      port: url.port,
      path: url.pathname,
      method,
      headers: { 'Content-Type': 'application/json' },
      timeout: 10000,
    }
    const req = http.request(options, (res) => {
      let data = ''
      res.on('data', (chunk) => (data += chunk))
      res.on('end', () => {
        try {
          resolve({ status: res.statusCode, data: JSON.parse(data) })
        } catch {
          resolve({ status: res.statusCode, data })
        }
      })
    })
    req.on('error', reject)
    req.on('timeout', () => { req.destroy(); reject(new Error('请求超时')) })
    if (body) req.write(JSON.stringify(body))
    req.end()
  })
}

// ===== 中英文键名映射 =====
const KEY_MAP = {
  '名称': 'name', '描述': 'description', '价格': 'price',
  '库存': 'stock', '图片URL': 'imageUrl', '分类': 'category',
  '好评率': 'rating', '标签': 'tags',
}

function normalizeBook(raw) {
  // 检测是否使用中文键名（存在任意一个中文键则触发映射）
  const hasChineseKey = Object.keys(raw).some((k) => KEY_MAP[k])
  let book = hasChineseKey ? {} : { ...raw }

  if (hasChineseKey) {
    for (const [cn, en] of Object.entries(KEY_MAP)) {
      book[en] = raw[cn] !== undefined ? raw[cn] : raw[en]
    }
  }

  // 书名去首尾空格和多余书名号，数据库存纯文字
  if (book.name) book.name = book.name.replace(/^[《」「『\s]+|[》」』\s]+$/g, '').trim()

  // 好评率转换：0.98 → 98.0（后端用百分制）
  if (book.rating != null && book.rating < 1) {
    book.rating = Math.round(book.rating * 1000) / 10
  }

  return book
}

// ===== 主逻辑 =====
async function main() {
  // 1. 解析文件路径
  const filePath = process.argv[2] || DEFAULT_FILE
  if (!fs.existsSync(filePath)) {
    console.error(`❌ 文件不存在：${filePath}`)
    console.error('用法：node scripts/import-books.js <JSON文件路径>')
    process.exit(1)
  }

  // 2. 读取 JSON
  const raw = fs.readFileSync(filePath, 'utf-8')
  let books
  try {
    books = JSON.parse(raw)
    if (!Array.isArray(books)) throw new Error('根节点不是数组')
  } catch (e) {
    console.error(`❌ JSON 解析失败：${e.message}`)
    process.exit(1)
  }
  console.log(`📖 从文件中读取到 ${books.length} 条图书数据\n`)

  // 3. 获取已有商品
  console.log('🔍 正在查询已有商品...')
  let existingNames = new Set()
  try {
    const res = await request('GET', '/admin/products')
    if (res.status === 200 && Array.isArray(res.data)) {
      existingNames = new Set(res.data.map((b) => b.name))
      console.log(`   → 数据库中已有 ${existingNames.size} 本书\n`)
    } else {
      console.log('   → 无法获取已有商品，将跳过去重检查\n')
    }
  } catch (e) {
    console.log(`   ⚠️  连接后端失败（${e.message}），将跳过重复检查\n`)
  }

  // 4. 逐条导入
  let success = 0
  let skipped = 0
  let failed = 0

  for (let i = 0; i < books.length; i++) {
    const book = normalizeBook(books[i])
    const index = i + 1

    // 字段校验
    if (!book.name) {
      console.warn(`  ⚠️  [${index}] 跳过：缺少 name 字段`)
      failed++
      continue
    }

    // 去重
    if (existingNames.has(book.name)) {
      console.log(`  ⏭️  [${index}] 跳过（已存在）：${book.name}`)
      skipped++
      continue
    }

    // 补全默认值
    const payload = {
      name: book.name,
      description: book.description || '',
      price: book.price ?? 0,
      stock: book.stock ?? 100,
      imageUrl: book.imageUrl || '/images/default.jpg',
      category: book.category || '未分类',
      rating: book.rating ?? 90.0,
      tags: book.tags || '',
    }

    try {
      const res = await request('POST', '/admin/products', payload)
      if (res.status === 200) {
        console.log(`  ✅ [${index}] 导入成功：${book.name}`)
        success++
      } else {
        console.warn(`  ❌ [${index}] 导入失败（${res.status}）：${book.name} — ${JSON.stringify(res.data)}`)
        failed++
      }
    } catch (e) {
      console.warn(`  ❌ [${index}] 请求异常：${book.name} — ${e.message}`)
      failed++
    }
  }

  // 5. 汇总
  console.log('\n' + '='.repeat(40))
  console.log(`📊 导入完成：成功 ${success}，跳过 ${skipped}，失败 ${failed}`)
  console.log('='.repeat(40))
}

main().catch((e) => {
  console.error('❌ 脚本异常：', e.message)
  process.exit(1)
})
