# 物联网抢答器管理系统 - 前端

基于 Vue 3 + TypeScript + Vite + Element Plus 的现代化前端项目

## 技术栈

- **框架**: Vue 3.4
- **构建工具**: Vite 5.0
- **语言**: TypeScript 5.3
- **UI库**: Element Plus 2.5
- **状态管理**: Pinia 2.1
- **路由**: Vue Router 4.2
- **HTTP客户端**: Axios 1.6

## 项目结构

```
frontend/
├── public/               # 静态资源
├── src/
│   ├── api/             # API接口
│   │   ├── request.ts   # Axios封装
│   │   ├── seckill.ts   # 抢答相关API
│   │   └── index.ts     # API统一导出
│   ├── assets/          # 资源文件
│   ├── components/      # 公共组件
│   ├── views/           # 页面视图
│   │   └── SeckillManagement.vue  # 抢答管理页面
│   ├── router/          # 路由配置
│   │   └── index.ts
│   ├── stores/          # 状态管理
│   ├── types/           # TypeScript类型定义
│   │   └── index.ts
│   ├── styles/          # 全局样式
│   │   └── index.css
│   ├── App.vue          # 根组件
│   └── main.ts          # 入口文件
├── index.html           # HTML入口
├── vite.config.ts       # Vite配置
├── tsconfig.json        # TypeScript配置
└── package.json         # 项目配置

```

## 开发指南

### 1. 安装依赖

```bash
npm install
```

### 2. 启动开发服务器

```bash
npm run dev
```

访问: http://localhost:5173

### 3. 打包生产版本

```bash
npm run build
```

### 4. 预览生产版本

```bash
npm run preview
```

## 功能特性

### ✅ 已实现

- 📝 **创建抢答活动**: 设置抢答密码和名额
- 📊 **查询抢答结果**: 实时查看抢答排名
- 📈 **实时统计**: 总抢答次数、成功数、成功率
- 🎨 **现代化UI**: 基于Element Plus的美观界面
- 📱 **响应式设计**: 支持各种屏幕尺寸
- 🔄 **自动刷新**: 一键刷新抢答结果
- ⚡ **快速开发**: Vite提供极速的热更新

### 页面展示

#### 主页面包含三个部分：

1. **设置抢答活动**
   - 输入抢答密码
   - 设置抢答名额
   - 一键创建活动

2. **查看抢答结果**
   - 输入密码查询
   - 表格展示结果
   - 显示排名和时间戳
   - 支持刷新功能

3. **实时统计**
   - 总抢答次数
   - 成功抢答数
   - 成功率百分比

## API代理配置

在 `vite.config.ts` 中配置了代理，前端请求 `/api` 会被转发到后端 `http://localhost:8080`

```typescript
proxy: {
  '/api': {
    target: 'http://localhost:8080',
    changeOrigin: true,
    rewrite: (path) => path.replace(/^\/api/, '')
  }
}
```

## 环境要求

- Node.js >= 18.0
- npm >= 9.0

## 注意事项

1. **启动顺序**: 请先启动后端服务（端口8080），再启动前端服务
2. **跨域问题**: 已通过Vite代理解决，无需额外配置
3. **类型安全**: 使用TypeScript确保类型安全，减少运行时错误

## 开发建议

### 添加新页面

1. 在 `src/views/` 创建新的 `.vue` 文件
2. 在 `src/router/index.ts` 添加路由配置
3. 在需要的地方使用 `<router-link>` 或 `router.push()` 跳转

### 添加新API

1. 在 `src/types/index.ts` 定义类型
2. 在 `src/api/` 创建新的API文件
3. 在组件中导入使用

### 状态管理

如需全局状态，可在 `src/stores/` 创建Pinia store

```typescript
import { defineStore } from 'pinia'

export const useUserStore = defineStore('user', {
  state: () => ({
    // 状态
  }),
  actions: {
    // 方法
  }
})
```

## 常见问题

### 1. 依赖安装失败

```bash
# 清除缓存重新安装
npm cache clean --force
npm install
```

### 2. 端口被占用

修改 `vite.config.ts` 中的端口配置

```typescript
server: {
  port: 5173, // 改为其他端口
}
```

### 3. 后端连接失败

- 确保后端服务已启动在 8080 端口
- 检查 `vite.config.ts` 中的代理配置
- 查看浏览器控制台错误信息

## 相比旧HTML版本的优势

### 旧版本（单HTML文件）
- ❌ 代码混乱，难以维护
- ❌ 无法复用组件
- ❌ 没有类型检查
- ❌ 难以扩展新功能
- ❌ 没有工程化支持

### 新版本（Vue3项目）
- ✅ 组件化开发，代码清晰
- ✅ TypeScript类型安全
- ✅ 热更新，开发体验好
- ✅ Element Plus丰富组件
- ✅ 易于扩展和维护
- ✅ 现代化工程化体系

## 作者

抢答器管理系统前端团队

## 许可证

MIT

