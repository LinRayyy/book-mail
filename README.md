
# 📚 智能图书商城平台 (Shopping_Web)

> **声明**：本人后端/全栈新手，部分功能尚在完善中。欢迎各位技术大佬指正、提交 PR 或 Issue。

---


## 🌟 项目亮点
- **仿京东 UI**：深度定制的响应式布局，包含轮播图、三段式门户架构。
- **AI 智能导购**：集成 DeepSeek R1/V3 模型，根据用户描述实现智能书籍推荐。
- **全栈分离**：SpringBoot 3 + Vue 3 的现代主流开发架构。
- **自动化脚本**：支持通过 JSON 脚本一键批量导入商品数据。

---



## 🛠️ 环境准备
在开始之前，请确保你的本地环境已安装：
- **Java**: JDK 17+
- **Node.js**: 18+ (推荐使用 LTS 版本)
- **Build Tool**: Maven 3.6+
- **Database**: SQLite (无需额外安装，项目启动自动生成)

---



## 🚀 快速启动

### 1. 启动后端 (Backend)
```bash
cd mall-backend
# 确保你已经配置了 .env 或 application.yml 中的 API Key
mvn spring-boot:run
🌐 后端服务运行于：http://localhost:8081

2. 启动前端 (Frontend)
code
Bash
cd mall-frontend
npm install
npm run dev
🌐 前端预览地址：http://localhost:5174

🔑 演示账号
角色	用户名	密码	权限
管理员	admin	admin123	商品增删改查、后台管理
普通用户	user	123456	浏览、AI 导购对话

🤖 AI 功能配置 (Optional)
本项目支持 DeepSeek API 接入：
复制 application-example.yml 为 application.yml。
填入你的 DEEPSEEK_API_KEY。
降级逻辑：若不配置 API Key，系统将自动切换为基于“关键词匹配”的本地推荐模式，确保核心功能不挂掉。

📂 项目结构
code
Text
shopping_Web
├── mall-backend      # SpringBoot 后端项目 (Java)
├── mall-frontend     # Vue 3 前端项目 ( Vite + Element Plus )
├── scripts           # 自动化工具 (数据批量导入脚本)
└── CLAUDE.md         # Agent 行为约束协议 (针对 Claude Code 用户)

📝 开发者备注 (Agent Protocol)
本项目深度结合 Claude Code / Cline 开发。
Agent 使用建议：首次唤醒时请发送：
"我的项目根目录是 D:\xxx\shopping_Web，请读取 CLAUDE.md 并严格遵守其中的开发协议。"


AI 客服从关键词匹配升级为全量 RAG (检索增强生成)

增加购物车结算与模拟支付流程
