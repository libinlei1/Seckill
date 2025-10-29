<template>
  <div class="realtime-monitor">
    <!-- 页面头部 -->
    <div class="header">
      <div class="header-content">
        <h1>🎯 实时抢答监控</h1>
        <p>抢答密码: {{ seckillPassword }}</p>
      </div>
      <el-button type="danger" :icon="Close" @click="handleExit" circle size="large" class="exit-btn" />
    </div>

    <div class="content">
      <!-- 连接状态 -->
      <el-card class="status-card">
        <div class="status-content">
          <div class="status-item">
            <span class="status-label">连接状态:</span>
            <el-tag :type="connectionStatus === '已连接' ? 'success' : 'info'" size="large">
              {{ connectionStatus }}
            </el-tag>
          </div>
          <div class="status-item">
            <span class="status-label">当前抢答成功数:</span>
            <el-tag type="primary" size="large">{{ results.length }}</el-tag>
          </div>
        </div>
      </el-card>

      <!-- 抢答结果列表 -->
      <el-card class="results-card">
        <template #header>
          <div class="card-header">
            <span>📊 实时抢答结果</span>
            <el-tag type="success" v-if="results.length > 0">实时更新中...</el-tag>
          </div>
        </template>

        <el-empty v-if="results.length === 0" description="等待抢答..." />

        <el-table v-else :data="results" stripe style="width: 100%" :height="500">
          <el-table-column type="index" label="排名" width="100" />
          <el-table-column prop="deviceId" label="设备ID" width="200">
            <template #default="{ row, $index }">
              <el-tag 
                :type="$index === 0 ? 'danger' : $index === 1 ? 'warning' : 'success'" 
                size="large"
              >
                <span v-if="$index === 0">🥇 </span>
                <span v-else-if="$index === 1">🥈 </span>
                <span v-else-if="$index === 2">🥉 </span>
                设备 #{{ row.deviceId }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column prop="timestamp" label="抢答成功时间">
            <template #default="{ row }">
              {{ formatTime(row.timestamp) }}
            </template>
          </el-table-column>
          <el-table-column label="状态" width="120">
            <template #default>
              <el-tag type="success">✅ 成功</el-tag>
            </template>
          </el-table-column>
        </el-table>
      </el-card>

      <!-- 统计信息 -->
      <div class="stats-grid">
        <div class="stat-card">
          <div class="stat-icon">🏆</div>
          <h3>{{ results.length > 0 ? results[0]?.deviceId : '-' }}</h3>
          <p>第一名</p>
        </div>
        <div class="stat-card">
          <div class="stat-icon">📊</div>
          <h3>{{ results.length }}</h3>
          <p>成功抢答数</p>
        </div>
        <div class="stat-card">
          <div class="stat-icon">⏱️</div>
          <h3>{{ timeDiff }}</h3>
          <p>第一第二差距</p>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Close } from '@element-plus/icons-vue'
import { Client } from '@stomp/stompjs'
import type { SeckillResult } from '@/types'
import SockJS from 'sockjs-client'

const route = useRoute()
const router = useRouter()

const seckillPassword = ref<string>(route.params.password as string)
const results = ref<SeckillResult[]>([])
const connectionStatus = ref('连接中...')

let stompClient: Client | null = null

// 计算第一第二名时间差（微秒精度）
const timeDiff = computed(() => {
  if (results.value.length < 2) return '-'
  
  // 解析ISO 8601时间戳，提取微秒
  const parseTimestamp = (timestamp: string) => {
    const date = new Date(timestamp)
    const milliseconds = date.getTime()
    
    // 从ISO字符串中提取微秒（如果有）
    const match = timestamp.match(/\.(\d{1,9})Z?$/)
    if (match) {
      const fracStr = match[1].padEnd(6, '0').substring(0, 6) // 补齐到6位或截取6位
      const microseconds = parseInt(fracStr)
      return milliseconds * 1000 + microseconds
    }
    return milliseconds * 1000
  }
  
  const firstMicros = parseTimestamp(results.value[0].timestamp)
  const secondMicros = parseTimestamp(results.value[1].timestamp)
  const diffMicros = Math.abs(secondMicros - firstMicros)
  
  // 格式化显示
  if (diffMicros >= 1000) {
    return (diffMicros / 1000).toFixed(3) + ' ms'
  } else {
    return diffMicros + ' μs'
  }
})

// 连接WebSocket
const connectWebSocket = () => {
  try {
    stompClient = new Client({
      webSocketFactory: () => new SockJS('http://localhost:8080/ws-seckill'),
      debug: (str) => {
        console.log('STOMP:', str)
      },
      reconnectDelay: 5000,
      heartbeatIncoming: 4000,
      heartbeatOutgoing: 4000,
    })

    stompClient.onConnect = () => {
      console.log('WebSocket连接成功')
      connectionStatus.value = '已连接'
      ElMessage.success('实时监控已启动')

      // 订阅抢答结果主题
      stompClient?.subscribe(`/topic/seckill/${seckillPassword.value}`, (message) => {
        console.log('收到WebSocket原始消息:', message.body)
        try {
          const data = JSON.parse(message.body)
          console.log('解析后的数据:', data)
          
          // 验证数据格式
          if (Array.isArray(data)) {
            data.forEach((item, index) => {
              console.log(`结果${index + 1}:`, {
                deviceId: item.deviceId,
                timestamp: item.timestamp,
                timestampType: typeof item.timestamp
              })
            })
          }
          
          results.value = data
        } catch (error) {
          console.error('解析WebSocket消息失败:', error)
        }
      })
    }

    stompClient.onStompError = (frame) => {
      console.error('STOMP错误:', frame)
      connectionStatus.value = '连接失败'
      ElMessage.error('WebSocket连接失败')
    }

    stompClient.onWebSocketClose = () => {
      console.log('WebSocket连接关闭')
      connectionStatus.value = '已断开'
    }

    stompClient.activate()
  } catch (error) {
    console.error('WebSocket连接异常:', error)
    connectionStatus.value = '连接失败'
    ElMessage.error('无法连接到服务器')
  }
}

// 断开连接
const disconnectWebSocket = () => {
  if (stompClient) {
    stompClient.deactivate()
    stompClient = null
  }
}

// 退出监控
const handleExit = () => {
  ElMessageBox.confirm('确定要退出实时监控吗？', '提示', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    type: 'warning',
  }).then(() => {
    disconnectWebSocket()
    router.push('/')
  }).catch(() => {
    // 取消退出
  })
}

// 格式化时间（支持微秒精度）
const formatTime = (timestamp: string) => {
  console.log('formatTime接收到的timestamp:', timestamp, 'type:', typeof timestamp)
  
  if (!timestamp) {
    return '无效时间'
  }
  
  try {
    const date = new Date(timestamp)
    console.log('Date对象:', date, 'getTime():', date.getTime())
    
    // 验证日期是否有效
    if (isNaN(date.getTime())) {
      console.error('Invalid timestamp:', timestamp)
      return '时间格式错误: ' + timestamp
    }
    
    // 使用本地时间而不是UTC（因为后端返回的是UTC时间，Date会自动转换到本地）
    const year = date.getFullYear()
    const month = String(date.getMonth() + 1).padStart(2, '0')
    const day = String(date.getDate()).padStart(2, '0')
    const hours = String(date.getHours()).padStart(2, '0')
    const minutes = String(date.getMinutes()).padStart(2, '0')
    const seconds = String(date.getSeconds()).padStart(2, '0')
    
    // 从ISO 8601字符串中提取完整的小数秒部分（支持微秒和纳秒）
    // 例如: 2025-10-28T13:22:44.141983Z -> .141983
    const match = timestamp.match(/\.(\d{1,9})Z?$/)
    let microseconds = '000000' // 默认6位微秒
    if (match) {
      // 保留前6位（微秒精度），不足6位补0
      microseconds = match[1].padEnd(6, '0').substring(0, 6)
    }
    
    return `${year}/${month}/${day} ${hours}:${minutes}:${seconds}.${microseconds}`
  } catch (error) {
    console.error('Format time error:', error, timestamp)
    return '时间解析失败'
  }
}

onMounted(() => {
  if (!seckillPassword.value) {
    ElMessage.error('缺少抢答密码参数')
    router.push('/')
    return
  }
  connectWebSocket()
})

onUnmounted(() => {
  disconnectWebSocket()
})
</script>

<style scoped>
.realtime-monitor {
  width: 100%;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.header {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  color: white;
  padding: 30px 40px;
  border-radius: 20px;
  margin-bottom: 30px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.header-content h1 {
  font-size: 2.5em;
  margin-bottom: 10px;
  font-weight: 300;
}

.header-content p {
  font-size: 1.2em;
  opacity: 0.9;
}

.exit-btn {
  background: rgba(255, 255, 255, 0.2);
  border: none;
  color: white;
  font-size: 20px;
  transition: all 0.3s ease;
}

.exit-btn:hover {
  background: rgba(255, 255, 255, 0.3);
  transform: scale(1.1);
}

.content {
  max-width: 1400px;
  margin: 0 auto;
}

.status-card {
  margin-bottom: 20px;
  border-radius: 15px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
}

.status-content {
  display: flex;
  justify-content: space-around;
  align-items: center;
  padding: 10px 0;
}

.status-item {
  display: flex;
  align-items: center;
  gap: 15px;
}

.status-label {
  font-size: 16px;
  font-weight: 500;
  color: #666;
}

.results-card {
  margin-bottom: 30px;
  border-radius: 15px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
}

.card-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 1.3em;
  font-weight: 600;
  color: #333;
}

.stats-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(250px, 1fr));
  gap: 20px;
}

.stat-card {
  background: white;
  padding: 30px;
  border-radius: 15px;
  text-align: center;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-5px);
}

.stat-icon {
  font-size: 3em;
  margin-bottom: 10px;
}

.stat-card h3 {
  font-size: 2em;
  margin-bottom: 10px;
  color: #333;
  font-weight: bold;
}

.stat-card p {
  font-size: 1em;
  color: #666;
}

@media (max-width: 768px) {
  .header {
    flex-direction: column;
    gap: 15px;
  }
  
  .header-content h1 {
    font-size: 2em;
  }
  
  .status-content {
    flex-direction: column;
    gap: 15px;
  }
}
</style>

