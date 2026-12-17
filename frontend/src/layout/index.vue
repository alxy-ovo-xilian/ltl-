<template>
  <div class="layout-container">
    <!-- 背景：柔光渐变 + 小光斑 -->
    <div class="bg-glow bg-glow-1"></div>
    <div class="bg-glow bg-glow-2"></div>

    <!-- 浮岛式侧边栏（悬浮圆角 + 毛玻璃） -->
    <aside class="sidebar" :class="{ 'is-collapse': isCollapse }">
      <div class="logo">
        <img class="logo-mark" :src="elysiaMark" alt="爱莉希雅" />
        <span v-show="!isCollapse" class="logo-text">路跑社群管理</span>
      </div>
      <el-menu
        :default-active="activeMenu"
        :collapse="isCollapse"
        :collapse-transition="false"
        background-color="transparent"
        text-color="#7d5b93"
        active-text-color="#6e4e8e"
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
        <el-menu-item index="/checkin">
          <el-icon><Position /></el-icon>
          <template #title>签到管理</template>
        </el-menu-item>
        <el-menu-item index="/fee">
          <el-icon><Money /></el-icon>
          <template #title>费用管理</template>
        </el-menu-item>
        <el-menu-item index="/point">
          <el-icon><Trophy /></el-icon>
          <template #title>积分激励</template>
        </el-menu-item>
        <el-menu-item index="/content">
          <el-icon><Picture /></el-icon>
          <template #title>相册公告</template>
        </el-menu-item>
        <el-menu-item index="/stats">
          <el-icon><DataAnalysis /></el-icon>
          <template #title>出勤统计</template>
        </el-menu-item>
        <el-menu-item v-if="userStore.hasRole('ADMIN')" index="/system/user">
          <el-icon><User /></el-icon>
          <template #title>用户管理</template>
        </el-menu-item>
      </el-menu>

      <!-- 侧栏底部：角色小语 + 折叠按钮 -->
      <div class="sidebar-foot">
        <div v-show="!isCollapse" class="foot-quote">✦ 愿一切美好如约而至</div>
        <el-icon class="collapse-btn" @click="isCollapse = !isCollapse">
          <Fold v-if="!isCollapse" /><Expand v-else />
        </el-icon>
      </div>
    </aside>

    <!-- 右侧主区 -->
    <div class="main-wrap">
      <!-- 玻璃顶栏 -->
      <header class="topbar">
        <div class="left">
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
      </header>

      <!-- 主内容 -->
      <main class="main-content">
        <router-view />
      </main>
    </div>
  </div>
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
/* ===== 爱莉希雅主题 · 浮岛式布局（悬浮圆角侧栏 + 毛玻璃） ===== */
.layout-container {
  position: relative;
  display: flex;
  gap: 0;
  height: 100vh;
  padding: 16px;
  box-sizing: border-box;
  overflow: hidden;
  background:
    radial-gradient(circle at 8% 0%, rgba(247, 200, 224, 0.55) 0%, transparent 42%),
    radial-gradient(circle at 100% 100%, rgba(201, 176, 232, 0.5) 0%, transparent 45%),
    linear-gradient(135deg, #faf1f8 0%, #f3ecfa 100%);
}

/* 背景柔光斑 */
.bg-glow {
  position: absolute;
  border-radius: 50%;
  filter: blur(70px);
  pointer-events: none;
  opacity: 0.5;
}
.bg-glow-1 { width: 360px; height: 360px; background: #f7c8e0; top: -120px; left: 30%; }
.bg-glow-2 { width: 320px; height: 320px; background: #c9b0e8; bottom: -140px; right: 6%; }

/* ---- 浮岛侧栏：悬浮圆角卡片 + 毛玻璃 ---- */
.sidebar {
  position: relative;
  z-index: 2;
  width: 224px;
  flex: none;
  display: flex;
  flex-direction: column;
  border-radius: 20px;
  background: linear-gradient(180deg, rgba(255, 255, 255, 0.78) 0%, rgba(247, 232, 246, 0.72) 100%);
  backdrop-filter: blur(18px) saturate(1.1);
  border: 1px solid rgba(255, 255, 255, 0.85);
  box-shadow: 0 16px 40px rgba(180, 130, 190, 0.28), inset 0 0 0 1px rgba(233, 166, 196, 0.25);
  transition: width 0.28s;
  overflow: hidden;

  &.is-collapse { width: 64px; }

  .logo {
    height: 58px;
    display: flex;
    align-items: center;
    justify-content: center;
    gap: 8px;
    color: var(--elysia-deep);
    border-bottom: 1px solid rgba(233, 166, 196, 0.28);
    .logo-mark { width: 30px; height: 26px; object-fit: contain; filter: drop-shadow(0 2px 4px rgba(120, 80, 140, 0.35)); }
    .logo-text { font-size: 15px; font-weight: 700; white-space: nowrap; letter-spacing: 1px; }
  }

  :deep(.el-menu) { border-right: none; background: transparent; flex: 1; }
  :deep(.el-menu-item) {
    color: #7d5b93;
    margin: 6px 10px;
    border-radius: 12px;
    transition: all 0.22s;
    height: 44px;
    line-height: 44px;
  }
  :deep(.el-menu-item:hover) {
    background: rgba(247, 200, 224, 0.45);
    color: var(--elysia-deep);
  }
  :deep(.el-menu-item.is-active) {
    background: linear-gradient(135deg, #f7c8e0 0%, #e9a6c4 100%);
    color: #6e4e8e !important;
    font-weight: 700;
    box-shadow: 0 6px 16px rgba(233, 166, 196, 0.5);
  }
}

.sidebar-foot {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6px;
  padding: 10px 0 12px;
  border-top: 1px solid rgba(233, 166, 196, 0.28);
  .foot-quote { font-size: 12px; color: #b58cc5; font-style: italic; letter-spacing: 0.5px; }
  .collapse-btn { font-size: 18px; cursor: pointer; color: #b98fc9; }
}

/* ---- 右侧主区 ---- */
.main-wrap {
  position: relative;
  z-index: 2;
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  margin-left: 16px;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 56px;
  padding: 0 18px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(255, 255, 255, 0.85);
  box-shadow: 0 8px 24px rgba(200, 160, 200, 0.18);
  .left { display: flex; align-items: center; gap: 14px; }
  .greeting { font-size: 13px; color: #c096c2; margin-left: 4px; letter-spacing: 0.5px; }
  .user-info { display: flex; align-items: center; gap: 8px; cursor: pointer; }
  .nickname { font-size: 14px; color: #6e4e8e; font-weight: 500; }
}

.main-content {
  flex: 1;
  overflow: auto;
  padding: 16px 2px 0;
}
</style>
