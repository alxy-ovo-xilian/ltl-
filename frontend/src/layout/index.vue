<template>
  <el-container class="layout-container">
    <!-- 侧边栏 -->
    <el-aside :width="isCollapse ? '64px' : '220px'" class="sidebar">
      <div class="logo">
        <img class="logo-mark" :src="elysiaMark" alt="爱莉希雅" />
        <span v-show="!isCollapse" class="logo-text">路跑社群管理</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        background-color="transparent"
        text-color="#f3e3f5"
        active-text-color="#ffffff"
        router
      >
        <el-menu-item index="/dashboard">
          <el-icon><HomeFilled /></el-icon>
          <template #title>首页</template>
        </el-menu-item>
        <el-menu-item index="/club">
          <el-icon><Flag /></el-icon>
          <template #title>跑团广场</template>
        </el-menu-item>
        <el-menu-item index="/activity">
          <el-icon><Calendar /></el-icon>
          <template #title>活动管理</template>
        </el-menu-item>
        <el-menu-item v-if="userStore.hasRole('ADMIN')" index="/system/user">
          <el-icon><User /></el-icon>
          <template #title>用户管理</template>
        </el-menu-item>
      </el-menu>
    </el-aside>

    <el-container>
      <!-- 顶栏 -->
      <el-header class="topbar">
        <div class="left">
          <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
            <Fold v-if="!isCollapse" /><Expand v-else />
          </el-icon>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item :to="{ path: '/dashboard' }">首页</el-breadcrumb-item>
            <el-breadcrumb-item v-if="route.meta.title">{{ route.meta.title }}</el-breadcrumb-item>
          </el-breadcrumb>
          <span class="greeting">✦ 今天也要好好跑呀♪</span>
        </div>
        <div class="right">
          <el-dropdown @command="handleCommand">
            <span class="user-info">
              <el-avatar :size="30" :src="userStore.userInfo?.avatar">
                {{ userStore.userInfo?.nickname?.charAt(0) || 'U' }}
              </el-avatar>
              <span class="nickname">{{ userStore.userInfo?.nickname || userStore.userInfo?.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </span>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">
                  <el-icon><UserFilled /></el-icon> 个人中心
                </el-dropdown-item>
                <el-dropdown-item command="logout" divided>
                  <el-icon><SwitchButton /></el-icon> 退出登录
                </el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </div>
      </el-header>

      <!-- 主内容 -->
      <el-main class="main-content">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { ref, computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useUserStore } from '@/store/user'
import elysiaMark from '@/assets/elysia/elysia-mark.png'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const isCollapse = ref(false)

const activeMenu = computed(() => route.path)

function handleCommand(command) {
  if (command === 'logout') {
    ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' }).then(() => {
      userStore.logout()
      ElMessage.success('已退出登录')
      router.push('/login')
    }).catch(() => {})
  } else if (command === 'profile') {
    ElMessage.info('个人中心（示例）')
  }
}
</script>

<style scoped lang="scss">
/* ===== 爱莉希雅主题：粉紫 ===== */
.layout-container { height: 100vh; }

.sidebar {
  position: relative;
  background: linear-gradient(180deg, #c9a7dd 0%, #b892d0 40%, #a97cc4 100%);
  box-shadow: 4px 0 18px rgba(169, 124, 196, 0.35);
  transition: width 0.28s;
  overflow: hidden;
  .logo {
    height: 56px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: #fff;
    background: rgba(255, 255, 255, 0.14);
    border-bottom: 1px solid rgba(255, 255, 255, 0.18);
    .logo-text { font-size: 15px; font-weight: 700; white-space: nowrap; letter-spacing: 1px; }
    .logo-mark { width: 30px; height: 26px; object-fit: contain; filter: drop-shadow(0 2px 4px rgba(120, 80, 140, 0.35)); }
  }
  :deep(.el-menu) { border-right: none; background: transparent; }
  :deep(.el-menu-item) {
    color: #f6e9fa;
    margin: 6px 10px;
    border-radius: 10px;
    transition: all 0.22s;
  }
  :deep(.el-menu-item:hover) {
    background: rgba(255, 255, 255, 0.18);
    color: #fff;
  }
  :deep(.el-menu-item.is-active) {
    background: linear-gradient(135deg, #f7c8e0 0%, #e9a6c4 100%);
    color: #6e4e8e !important;
    font-weight: 700;
    box-shadow: 0 6px 16px rgba(233, 166, 196, 0.55);
  }
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  background: rgba(255, 255, 255, 0.82);
  backdrop-filter: blur(10px);
  border-bottom: 1px solid rgba(233, 166, 196, 0.3);
  box-shadow: 0 2px 12px rgba(200, 160, 200, 0.12);
  padding: 0 16px;
  .left { display: flex; align-items: center; gap: 14px; }
  .collapse-btn { font-size: 20px; cursor: pointer; color: #a98bbd; }
  .greeting { font-size: 13px; color: #c096c2; margin-left: 8px; letter-spacing: 0.5px; }
  .user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
  .nickname { font-size: 14px; color: #6e4e8e; font-weight: 500; }
}

.main-content {
  background:
    radial-gradient(circle at 12% 10%, rgba(247, 200, 224, 0.35) 0%, transparent 40%),
    radial-gradient(circle at 90% 90%, rgba(201, 176, 232, 0.35) 0%, transparent 40%),
    linear-gradient(135deg, #faf1f8 0%, #f3ecfa 100%);
  padding: 16px;
}
</style>
