<template>
  <div class="dashboard">
    <el-card shadow="never" class="welcome-card">
      <div class="welcome">
        <div class="welcome-text">
          <h2>👋 你好，{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</h2>
          <p>欢迎使用路跑社群活动组织与签到管理系统</p>
          <div class="roles">
            当前身份：
            <el-tag v-for="r in userStore.roles" :key="r" size="small" style="margin-right:6px">{{ roleLabel(r) }}</el-tag>
          </div>
        </div>
        <div class="welcome-elysia">
          <img :src="elysiaNeutral" alt="爱莉希雅" class="welcome-char" />
          <div class="welcome-quote">✦ 要不要一起跑一场？</div>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16" class="stat-row">
      <el-col :span="6" v-for="s in stats" :key="s.label">
        <el-card shadow="hover">
          <div class="stat-item">
            <el-icon :size="32" :color="s.color"><component :is="s.icon" /></el-icon>
            <div class="stat-text">
              <div class="stat-value">{{ s.value }}</div>
              <div class="stat-label">{{ s.label }}</div>
            </div>
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never" class="info-card">
      <template #header>系统信息</template>
      <el-descriptions :column="2" border>
        <el-descriptions-item label="系统名称">路跑社群活动组织与签到管理系统</el-descriptions-item>
        <el-descriptions-item label="当前版本">v1.0.0（中期版）</el-descriptions-item>
        <el-descriptions-item label="技术栈">Spring Boot 3.5 + Vue 3.5 + MySQL 9.x</el-descriptions-item>
        <el-descriptions-item label="后端状态">
          <el-tag type="success">运行中</el-tag>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>
  </div>
</template>

<script setup>
import { useUserStore } from '@/store/user'
import elysiaNeutral from '@/assets/elysia/character-neutral.webp'

const userStore = useUserStore()

const roleLabelMap = {
  ADMIN: '平台管理员',
  CAPTAIN: '跑团团长',
  CLUB_ADMIN: '跑团管理员',
  RUNNER: '普通跑友'
}
function roleLabel(r) { return roleLabelMap[r] || r }

const stats = [
  { label: '跑团数', value: '2', icon: 'Flag', color: '#409eff' },
  { label: '活动数', value: '5', icon: 'Calendar', color: '#67c23a' },
  { label: '成员数', value: '7', icon: 'User', color: '#e6a23c' },
  { label: '今日签到', value: '3', icon: 'CircleCheck', color: '#f56c6c' }
]
</script>

<style scoped lang="scss">
.welcome-card { margin-bottom: 16px; }
.welcome {
  display: flex;
  align-items: center;
  justify-content: space-between;
  h2 { margin: 0 0 8px; font-size: 20px; color: #6e4e8e; }
  p { color: #909399; margin: 0 0 10px; }
  .roles { font-size: 14px; color: #606266; }
}
.welcome-elysia {
  display: flex;
  flex-direction: column;
  align-items: center;
  .welcome-char { width: 92px; height: auto; filter: drop-shadow(0 6px 12px rgba(180, 120, 190, 0.25)); }
  .welcome-quote { font-size: 12px; color: #b58cc5; font-style: italic; }
}
.stat-row { margin-bottom: 16px; }
.stat-item { display: flex; align-items: center; gap: 16px; }
.stat-value { font-size: 26px; font-weight: 700; color: #303133; }
.stat-label { font-size: 13px; color: #909399; }
</style>
