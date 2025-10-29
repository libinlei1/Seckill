<template>
  <div class="seckill-management">
    <!-- 页面头部 -->
    <div class="header">
      <h1>🎯 物联网抢答器管理系统</h1>
      <p>实时管理抢答活动，查看抢答结果</p>
    </div>

    <div class="content">
      <!-- 设置抢答活动 -->
      <el-card class="section-card">
        <template #header>
          <div class="card-header">
            <span>📝 设置抢答活动</span>
          </div>
        </template>
        
        <el-form :model="createForm" label-width="100px">
          <el-form-item label="抢答密码">
            <el-input-number 
              v-model="createForm.seckillPassword" 
              :min="1" 
              placeholder="请输入抢答密码"
              style="width: 100%"
            />
          </el-form-item>
          
          <el-form-item label="抢答名额">
            <el-input-number 
              v-model="createForm.amount" 
              :min="1" 
              placeholder="请输入抢答名额数量"
              style="width: 100%"
            />
          </el-form-item>
          
          <el-form-item label="随机秒数">
            <el-input-number 
              v-model="createForm.randomSeconds" 
              :min="0" 
              :max="60"
              placeholder="请输入随机秒数"
              style="width: 100%"
            />
            <div style="color: #909399; font-size: 12px; margin-top: 5px;">
              设置抢答开始的随机延迟时间（0-60秒）
            </div>
          </el-form-item>
          
          <el-form-item>
            <el-button type="primary" @click="createSeckill" :loading="createLoading">
              <el-icon><CirclePlus /></el-icon>
              创建抢答活动
            </el-button>
          </el-form-item>
        </el-form>
      </el-card>

      <!-- 查看抢答结果 -->
      <el-card class="section-card">
        <template #header>
          <div class="card-header">
            <span>📊 查看抢答结果</span>
          </div>
        </template>
        
        <el-form inline>
          <el-form-item label="抢答密码">
            <el-input-number 
              v-model="queryPassword" 
              :min="1" 
              placeholder="请输入要查询的抢答密码"
            />
          </el-form-item>
          
          <el-form-item>
            <el-button type="primary" @click="queryResults" :loading="queryLoading">
              <el-icon><Search /></el-icon>
              查询结果
            </el-button>
            <el-button @click="refreshResults" :loading="queryLoading">
              <el-icon><Refresh /></el-icon>
              刷新
            </el-button>
          </el-form-item>
        </el-form>

        <!-- 结果列表 -->
        <div v-if="results.length > 0" class="result-container">
          <h3>🎯 抢答密码 {{ queryPassword }} 的结果</h3>
          <el-table :data="results" stripe style="width: 100%; margin-top: 20px">
            <el-table-column type="index" label="排名" width="80" />
            <el-table-column prop="deviceId" label="设备ID" width="150">
              <template #default="{ row }">
                <el-tag type="success" size="large">设备 #{{ row.deviceId }}</el-tag>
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
        </div>
        
        <el-empty v-else-if="hasQueried" description="暂无抢答结果" />
      </el-card>

      <!-- 实时统计 -->
      <el-card class="section-card">
        <template #header>
          <div class="card-header">
            <span>📈 实时统计</span>
          </div>
        </template>
        
        <div class="stats">
          <div class="stat-card">
            <h3>{{ stats.totalAnswers }}</h3>
            <p>总抢答次数</p>
          </div>
          <div class="stat-card">
            <h3>{{ stats.successCount }}</h3>
            <p>成功抢答数</p>
          </div>
          <div class="stat-card">
            <h3>{{ stats.successRate }}%</h3>
            <p>成功率</p>
          </div>
        </div>
      </el-card>
    </div>
  </div>
</template>

<script setup lang="ts">
import { ref, reactive, computed } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import { CirclePlus, Search, Refresh } from '@element-plus/icons-vue'
import type { CreateSeckillParams, SeckillResult } from '@/types'
import { createSeckillApi, querySeckillResultApi } from '@/api/seckill'

const router = useRouter()

// 创建抢答活动表单
const createForm = reactive<CreateSeckillParams>({
  seckillPassword: undefined as any,
  amount: undefined as any,
  randomSeconds: undefined as any
})

const createLoading = ref(false)

// 查询相关
const queryPassword = ref<number>()
const queryLoading = ref(false)
const results = ref<SeckillResult[]>([])
const hasQueried = ref(false)

// 统计数据
const stats = computed(() => {
  const successCount = results.value.length
  const totalAnswers = successCount // 简化处理
  const successRate = totalAnswers > 0 ? Math.round((successCount / totalAnswers) * 100) : 0
  
  return {
    totalAnswers,
    successCount,
    successRate
  }
})

// 创建抢答活动
const createSeckill = async () => {
  if (!createForm.seckillPassword || !createForm.amount || createForm.randomSeconds === undefined) {
    ElMessage.warning('请填写完整信息')
    return
  }
  
  createLoading.value = true
  try {
    const result = await createSeckillApi(createForm)
    if (result.code === 1) {
      ElMessage.success('抢答活动创建成功！正在进入实时监控...')
      const password = createForm.seckillPassword
      
      // 清空表单
      createForm.seckillPassword = undefined as any
      createForm.amount = undefined as any
      createForm.randomSeconds = undefined as any
      
      // 跳转到实时监控页面
      setTimeout(() => {
        console.log('准备跳转到监控页面，密码:', password)
        router.push(`/monitor/${password}`).then(() => {
          console.log('路由跳转成功')
        }).catch(err => {
          console.error('路由跳转失败:', err)
          ElMessage.error('跳转失败: ' + err.message)
        })
      }, 1000)
    } else {
      ElMessage.error(`创建失败: ${result.msg}`)
    }
  } catch (error: any) {
    ElMessage.error(`网络错误: ${error.message}`)
  } finally {
    createLoading.value = false
  }
}

// 查询抢答结果
const queryResults = async () => {
  if (!queryPassword.value) {
    ElMessage.warning('请输入抢答密码')
    return
  }
  
  queryLoading.value = true
  hasQueried.value = true
  
  try {
    const result = await querySeckillResultApi({ seckillPassword: queryPassword.value })
    if (result.code === 1) {
      results.value = result.data || []
      if (results.value.length === 0) {
        ElMessage.info('暂无抢答结果')
      }
    } else {
      ElMessage.error(`查询失败: ${result.msg}`)
      results.value = []
    }
  } catch (error: any) {
    ElMessage.error(`网络错误: ${error.message}`)
    results.value = []
  } finally {
    queryLoading.value = false
  }
}

// 刷新结果
const refreshResults = () => {
  if (queryPassword.value) {
    queryResults()
  }
}

// 格式化时间（支持微秒精度）
const formatTime = (timestamp: string) => {
  if (!timestamp) {
    return '无效时间'
  }
  
  try {
    const date = new Date(timestamp)
    
    // 验证日期是否有效
    if (isNaN(date.getTime())) {
      console.error('Invalid timestamp:', timestamp)
      return '时间格式错误'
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
</script>

<style scoped>
.seckill-management {
  width: 100%;
  min-height: 100vh;
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  padding: 20px;
}

.header {
  background: linear-gradient(135deg, #4facfe 0%, #00f2fe 100%);
  color: white;
  padding: 40px;
  text-align: center;
  border-radius: 20px;
  margin-bottom: 30px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.2);
}

.header h1 {
  font-size: 2.5em;
  margin-bottom: 10px;
  font-weight: 300;
}

.header p {
  font-size: 1.1em;
  opacity: 0.9;
}

.content {
  max-width: 1200px;
  margin: 0 auto;
}

.section-card {
  margin-bottom: 30px;
  border-radius: 15px;
  box-shadow: 0 10px 30px rgba(0, 0, 0, 0.1);
}

.card-header {
  font-size: 1.3em;
  font-weight: 600;
  color: #333;
}

.result-container {
  margin-top: 20px;
}

.result-container h3 {
  color: #333;
  margin-bottom: 10px;
}

.stats {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 20px;
}

.stat-card {
  background: linear-gradient(135deg, #667eea 0%, #764ba2 100%);
  color: white;
  padding: 30px;
  border-radius: 15px;
  text-align: center;
  box-shadow: 0 5px 15px rgba(0, 0, 0, 0.1);
  transition: transform 0.3s ease;
}

.stat-card:hover {
  transform: translateY(-5px);
}

.stat-card h3 {
  font-size: 2.5em;
  margin-bottom: 10px;
  font-weight: bold;
}

.stat-card p {
  font-size: 1em;
  opacity: 0.9;
}

@media (max-width: 768px) {
  .header h1 {
    font-size: 2em;
  }
  
  .stat-card h3 {
    font-size: 2em;
  }
}
</style>

