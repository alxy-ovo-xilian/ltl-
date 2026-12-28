<template>
  <div class="layout-container" :class="[{ 'is-mobile': isMobile }, `theme-${activeBackgroundSetId}`]">
    <div class="module-background" :style="{ backgroundImage: `url(${pageBackground})` }" aria-hidden="true"></div>
    <div class="module-background-veil" aria-hidden="true"></div>
    <!-- 背景柔光：低饱和粉紫 -->
    <div class="bg-glow bg-glow-1" aria-hidden="true"></div>
    <div class="bg-glow bg-glow-2" aria-hidden="true"></div>

    <div v-if="isMobile && mobileOpen" class="sidebar-mask" @click="mobileOpen = false"></div>

    <aside class="sidebar" :class="{ 'is-collapse': sideCollapsed, 'is-mobile-open': mobileOpen }" aria-label="侧边导航">
      <button type="button" class="logo" aria-label="返回首页" @click="goHome">
        <img class="logo-mark" :src="activeBackgroundSetId === 'run-club' ? runMark : elysiaMark" :alt="activeBackgroundSetId === 'run-club' ? '跑团' : '爱莉希雅'" />
        <span v-show="!sideCollapsed" class="logo-copy">
          <span class="logo-text">路跑社群管理</span>
          <span class="logo-sub">Run Club Console</span>
        </span>
      </button>

      <div class="side-nav">
        <nav v-for="group in navGroups" :key="group.label" class="nav-group" :aria-label="group.label">
          <p v-show="!sideCollapsed" class="nav-group__label">{{ group.label }}</p>
          <el-menu
            :default-active="activeMenu"
            :collapse="sideCollapsed"
            :collapse-transition="false"
            background-color="transparent"
            text-color="#6e5a7b"
            active-text-color="var(--elysia-primary-active)"
            router
            @select="onSelect"
          >
            <el-menu-item v-for="item in group.items" :key="item.path" :index="item.path">
              <el-icon><component :is="item.icon" /></el-icon>
              <template #title>{{ item.title }}</template>
            </el-menu-item>
          </el-menu>
        </nav>
      </div>

      <div class="sidebar-foot">
        <div v-if="!sideCollapsed && activeBackgroundSetId !== 'run-club'" class="foot-quote">✦ 愿一切美好如约而至</div>
        <button type="button" class="settings-btn" aria-label="背景设置" title="背景设置" @click="openBackgroundDialog">
          <el-icon><Setting /></el-icon>
        </button>
        <button
          v-if="!isMobile"
          type="button"
          class="collapse-btn"
          :title="sideCollapsed ? '展开侧边栏' : '收起侧边栏'"
          :aria-label="sideCollapsed ? '展开侧边栏' : '收起侧边栏'"
          @click="isCollapse = !isCollapse"
        >
          <el-icon><Expand v-if="sideCollapsed" /><Fold v-else /></el-icon>
        </button>
        <button v-if="isMobile" type="button" class="collapse-btn mobile-close" aria-label="关闭导航" @click="mobileOpen = false">
          <el-icon><Close /></el-icon>
        </button>
      </div>
    </aside>

    <el-dialog v-model="backgroundDialog" title="背景设置" width="720px" class="background-dialog" destroy-on-close>
      <div class="background-dialog__intro">
        <div>
          <div class="background-dialog__title">选择背景套装</div>
          <div class="background-dialog__desc">切换后，各个模块会使用这套背景中的对应画面。</div>
        </div>
        <el-tag type="success" effect="plain">当前使用</el-tag>
      </div>
      <div v-for="set in backgroundSets" :key="set.id" class="background-set-card" :class="{ 'is-active': activeBackgroundSetId === set.id }" @click="chooseBackgroundSet(set.id)">
        <div class="background-set-card__head">
          <div>
            <div class="background-set-card__name">{{ set.name }}</div>
            <div class="background-set-card__meta">{{ set.meta }}</div>
          </div>
          <el-icon v-if="activeBackgroundSetId === set.id" class="background-set-card__check"><CircleCheckFilled /></el-icon>
        </div>
        <div class="background-thumbs">
          <div v-for="item in set.items" :key="item.key" class="background-thumb">
            <img :src="item.src" :alt="item.label" />
            <span>{{ item.label }}</span>
          </div>
        </div>
      </div>
      <div class="background-dialog__future">
        <el-icon><Plus /></el-icon>
        <span>以后可以在这里添加新的背景套装</span>
      </div>
    </el-dialog>

    <div class="main-wrap">
      <header class="topbar">
        <div class="topbar__left">
          <button v-if="isMobile" type="button" class="icon-btn" aria-label="打开导航菜单" @click="mobileOpen = true">
            <el-icon><Expand /></el-icon>
          </button>
          <el-breadcrumb separator="/">
            <el-breadcrumb-item
              v-for="(item, i) in breadcrumbs"
              :key="item.title + i"
              :to="item.to && i < breadcrumbs.length - 1 ? { path: item.to } : undefined"
            >{{ item.title }}</el-breadcrumb-item>
          </el-breadcrumb>
          <span class="topbar-note" aria-hidden="true">✦ 今天也要好好跑呀</span>
        </div>

        <div class="topbar__right">
          <div v-if="clubs.length" class="club-switch">
            <span class="club-switch__label">当前跑团</span>
            <el-select
              :model-value="clubValue"
              size="small"
              class="club-select"
              placeholder="选择跑团"
              aria-label="切换当前跑团"
              @change="handleClubChange"
            >
              <el-option v-for="c in clubs" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </div>

          <div class="user-chip">
            <el-avatar :size="34" :src="userStore.userInfo?.avatar || undefined" class="user-avatar">
              {{ avatarText }}
            </el-avatar>
            <span class="user-meta">
              <span class="user-name">{{ userDisplayName }}</span>
              <span class="user-role">{{ roleText }}</span>
            </span>
          </div>

          <el-tooltip content="退出登录" placement="bottom">
            <button type="button" class="icon-btn logout-btn" aria-label="退出登录" @click="handleLogout">
              <el-icon><SwitchButton /></el-icon>
            </button>
          </el-tooltip>
        </div>
      </header>

      <main class="main-content">
        <router-view />
      </main>
    </div>
  </div>
</template>

<script setup>
import { ref, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import {
  HomeFilled, Flag, Calendar, Position, Money, Trophy, Picture, DataAnalysis,
  User, Fold, Expand, SwitchButton, Close, Setting, CircleCheckFilled, Plus
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { pageClubs } from '@/api/club'
import { roleLabel } from '@/utils/display'
import elysiaMark from '@/assets/elysia/elysia-mark.png'
import bgSystem from '@/assets/elysia/backgrounds/bg-system.webp'
import bgClub from '@/assets/elysia/backgrounds/bg-club.webp'
import bgActivity from '@/assets/elysia/backgrounds/bg-activity.webp'
import bgCheckin from '@/assets/elysia/backgrounds/bg-checkin.webp'
import bgStats from '@/assets/elysia/backgrounds/bg-stats.webp'
import bgFee from '@/assets/elysia/backgrounds/bg-fee.webp'
import bgPoint from '@/assets/elysia/backgrounds/bg-point.webp'
import bgContent from '@/assets/elysia/backgrounds/bg-content.webp'
import runSystem from '@/assets/running/photos/run-system.jpg'
import runClub from '@/assets/running/photos/run-club.jpg'
import runActivity from '@/assets/running/photos/run-activity.jpg'
import runCheckin from '@/assets/running/photos/run-checkin.jpg'
import runStats from '@/assets/running/photos/run-stats.jpg'
import runFee from '@/assets/running/photos/run-fee.jpg'
import runPoint from '@/assets/running/photos/run-point.jpg'
import runContent from '@/assets/running/photos/run-content.jpg'
import runMark from '@/assets/running/run-mark.svg'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const isCollapse = ref(false)
const isMobile = ref(false)
const mobileOpen = ref(false)
const clubs = ref([])
const backgroundDialog = ref(false)

const backgroundSets = [
  { id: 'elysia-garden', name: '爱莉希雅 · 真我花园', meta: '8 张模块背景 · 低透明度适配 · 方案 A', items: [
    { key: 'system', label: '首页', src: bgSystem },
    { key: 'club', label: '跑团广场', src: bgClub },
    { key: 'activity', label: '活动管理', src: bgActivity },
    { key: 'checkin', label: '签到管理', src: bgCheckin },
    { key: 'stats', label: '出勤统计', src: bgStats },
    { key: 'fee', label: '费用管理', src: bgFee },
    { key: 'point', label: '积分激励', src: bgPoint },
    { key: 'content', label: '相册公告', src: bgContent }
  ] },
  { id: 'run-club', name: '晨曦跑团 · 城市晨跑', meta: '8 张跑团主题背景 · 路线与社群氛围', items: [
    { key: 'system', label: '首页', src: runSystem },
    { key: 'club', label: '跑团广场', src: runClub },
    { key: 'activity', label: '活动管理', src: runActivity },
    { key: 'checkin', label: '签到管理', src: runCheckin },
    { key: 'stats', label: '出勤统计', src: runStats },
    { key: 'fee', label: '费用管理', src: runFee },
    { key: 'point', label: '积分激励', src: runPoint },
    { key: 'content', label: '相册公告', src: runContent }
  ] }
]
const activeBackgroundSetId = ref(localStorage.getItem('runclub-background-set') || 'elysia-garden')
const backgroundSet = computed(() => backgroundSets.find((set) => set.id === activeBackgroundSetId.value) || backgroundSets[0])
function openBackgroundDialog() {
  backgroundDialog.value = true
}

const sideCollapsed = computed(() => !isMobile.value && isCollapse.value)
const pageBackground = computed(() => {
  const routeKeys = { system: '/dashboard', club: '/club', activity: '/activity', checkin: '/checkin', stats: '/stats', fee: '/fee', point: '/point', content: '/content' }
  const backgrounds = backgroundSet.value.items.map((item) => [routeKeys[item.key], item.src])
  backgrounds.push(['/system/user', backgroundSet.value.items[0].src])
  const match = backgrounds.find(([path]) => route.path === path || route.path.startsWith(`${path}/`))
  return match?.[1] || bgSystem
})

const navGroups = computed(() => {
  const groups = [
    {
      label: '工作台',
      items: [{ path: '/dashboard', title: '首页', icon: HomeFilled }]
    },
    {
      label: '社群运营',
      items: [
        { path: '/club', title: '跑团广场', icon: Flag },
        { path: '/activity', title: '活动管理', icon: Calendar },
        { path: '/checkin', title: '签到管理', icon: Position }
      ]
    },
    {
      label: '运营管理',
      items: [
        { path: '/fee', title: '费用管理', icon: Money },
        { path: '/point', title: '积分激励', icon: Trophy },
        { path: '/content', title: '相册公告', icon: Picture },
        { path: '/stats', title: '出勤统计', icon: DataAnalysis }
      ]
    }
  ]
  if (userStore.isAdmin) {
    groups.push({ label: '系统管理', items: [{ path: '/system/user', title: '用户管理', icon: User }] })
  }
  return groups
})

// 详情页也保持对应的父菜单选中
const activeMenu = computed(() => {
  if (route.meta.parent) return route.meta.parent
  return route.path
})

const breadcrumbs = computed(() => {
  const m = route.meta || {}
  if (route.path === '/dashboard') return [{ title: '首页' }]
  const list = [{ title: '首页', to: '/dashboard' }]
  if (m.group) {
    list.push({ title: m.group, to: m.parent || undefined })
  }
  if (m.title && m.title !== m.group) list.push({ title: m.title })
  return list
})

const roleText = computed(() => {
  const roles = userStore.userInfo?.roles || userStore.roles || []
  return roles.length ? roles.map(roleLabel).join(' / ') : '跑友'
})
const userDisplayName = computed(() => {
  if (userStore.isAdmin) return '管理员'
  return userStore.userInfo?.nickname || userStore.userInfo?.username || '未登录用户'
})
const avatarText = computed(() => {
  const n = userDisplayName.value || 'U'
  return n.charAt(0).toUpperCase()
})

const clubValue = computed(() => {
  const id = userStore.currentClubId
  return id ? Number(id) : undefined
})

let mq
function syncViewport() {
  isMobile.value = window.innerWidth <= 960
  if (!isMobile.value) mobileOpen.value = false
}
function chooseBackgroundSet(id) {
  activeBackgroundSetId.value = id
  localStorage.setItem('runclub-background-set', id)
  window.dispatchEvent(new CustomEvent('runclub-background-change', { detail: id }))
}
function onMqChange(e) { isMobile.value = e.matches; if (!e.matches) mobileOpen.value = false }

async function loadClubs() {
  try {
    const res = await pageClubs({ pageNum: 1, pageSize: 100 })
    clubs.value = res.data?.list || []
    if (clubs.value.length) {
      const stored = Number(userStore.currentClubId)
      if (!stored || !clubs.value.some((c) => Number(c.id) === stored)) {
        userStore.setCurrentClub(clubs.value[0].id)
      }
    } else {
      userStore.setCurrentClub(null)
    }
  } catch (e) {
    clubs.value = []
  }
}

function handleClubChange(id) {
  userStore.setCurrentClub(id)
  const c = clubs.value.find((x) => Number(x.id) === Number(id))
  if (c) ElMessage.success(`已切换到「${c.name}」`)
}

function goHome() { router.push('/dashboard') }
function onSelect() { if (isMobile.value) mobileOpen.value = false }

function handleLogout() {
  ElMessageBox.confirm('退出后需要重新登录，确定退出吗？', '退出登录', {
    type: 'warning',
    confirmButtonText: '退出登录',
    cancelButtonText: '取消'
  }).then(() => {
    userStore.logout()
    ElMessage.success('已退出登录')
    router.push('/login')
  }).catch(() => {})
}

watch(() => route.fullPath, () => { mobileOpen.value = false })

onMounted(() => {
  mq = window.matchMedia('(max-width: 960px)')
  isMobile.value = mq.matches
  if (mq.addEventListener) mq.addEventListener('change', onMqChange)
  loadClubs()
})
onBeforeUnmount(() => {
  if (mq && mq.removeEventListener) mq.removeEventListener('change', onMqChange)
})
</script>

<style scoped lang="scss">
.layout-container {
  position: relative;
  display: flex;
  height: 100vh;
  padding: 16px;
  overflow: hidden;
  background: #f7f3f9;
}
.module-background {
  position: absolute;
  inset: 0;
  z-index: 0;
  background-position: center;
  background-size: cover;
  background-repeat: no-repeat;
  opacity: 1;
  filter: saturate(0.82) brightness(0.98);
  transition: background-image 0.3s ease, opacity 0.3s ease;
  pointer-events: none;
}
.module-background-veil {
  position: absolute;
  inset: 0;
  z-index: 1;
  background: linear-gradient(135deg, rgba(250, 247, 251, 0.28), rgba(247, 243, 249, 0.36));
  pointer-events: none;
}
.theme-run-club {
  --elysia-primary: #2f9b78;
  --elysia-primary-hover: #248764;
  --elysia-primary-active: #1e7558;
  --elysia-primary-soft: #dff3eb;
  --elysia-primary-softer: #edf9f5;
  --elysia-deep: #244a43;
  --elysia-text-sub: #49645f;
  --elysia-text-mute: #78908a;
  --elysia-border: #c9e3d9;
  --elysia-border-soft: #deeee8;
  --elysia-rose: #f39a55;
  --elysia-bg: #edf7f3;
}
.theme-run-club .module-background-veil { background: linear-gradient(135deg, rgba(255, 252, 241, .2), rgba(237, 247, 243, .28)); }
.theme-run-club .module-background { filter: saturate(1.12) brightness(1.02); }
.theme-run-club .bg-glow { display: none; }
.bg-glow {
  position: absolute;
  z-index: 2;
  border-radius: 50%;
  filter: blur(80px);
  pointer-events: none;
  opacity: 0.08;
}
.bg-glow-1 { width: 320px; height: 320px; background: #f4d9e7; top: -120px; left: 32%; }
.bg-glow-2 { width: 280px; height: 280px; background: #e2d2ee; bottom: -130px; right: 8%; }

/* ===== 侧栏 ===== */
.sidebar {
  position: relative;
  z-index: 20;
  width: 232px;
  flex: none;
  display: flex;
  flex-direction: column;
  border-radius: 22px;
  background: rgba(255, 255, 255, 0.54);
  backdrop-filter: blur(16px);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 14px 36px rgba(108, 74, 124, 0.1), inset 0 0 0 1px rgba(234, 220, 234, 0.5);
  transition: width 0.24s ease, transform 0.24s ease;
  overflow: hidden;
  &.is-collapse { width: 74px; }
}
.logo {
  height: 68px;
  display: flex;
  align-items: center;
  justify-content: flex-start;
  gap: 10px;
  padding: 0 18px;
  color: var(--elysia-deep);
  background: transparent;
  border: none;
  border-bottom: 1px solid var(--elysia-border-soft);
  cursor: pointer;
  text-align: left;
  flex: none;
  .logo-mark {
    width: 34px; height: 30px; object-fit: contain; flex: none;
    filter: drop-shadow(0 2px 4px rgba(110, 74, 130, 0.2));
  }
  .logo-copy { display: flex; flex-direction: column; gap: 1px; min-width: 0; }
  .logo-text { font-size: 15px; font-weight: 700; white-space: nowrap; letter-spacing: 0.4px; color: var(--elysia-deep); }
  .logo-sub { font-size: 10px; color: var(--elysia-text-mute); letter-spacing: 0.4px; white-space: nowrap; }
}
.sidebar.is-collapse .logo { padding: 0; justify-content: center; }

.side-nav { flex: 1; overflow-y: auto; padding: 8px 0 6px; }
.nav-group + .nav-group { margin-top: 2px; }
.nav-group__label {
  font-size: 11px;
  color: var(--elysia-text-mute);
  letter-spacing: 1px;
  padding: 10px 22px 4px;
  user-select: none;
}
.sidebar :deep(.el-menu) { border-right: none; background: transparent; }
.sidebar :deep(.el-menu--collapse) { width: 100%; }
.sidebar :deep(.el-menu-item) {
  color: #6e5a7b;
  height: 42px;
  line-height: 42px;
  margin: 2px 10px;
  padding: 0 12px !important;
  border-radius: 12px;
  font-size: 14px;
  transition: background-color 0.18s ease, color 0.18s ease;
}
.sidebar :deep(.el-menu-item .el-icon) { font-size: 17px; margin-right: 9px; width: 18px; }
.sidebar :deep(.el-menu--collapse .el-menu-item) { padding: 0 !important; justify-content: center; margin: 4px 10px; }
.sidebar :deep(.el-menu--collapse .el-menu-item .el-icon) { margin-right: 0; }
.sidebar :deep(.el-menu-item:hover) { background: var(--elysia-primary-softer); color: var(--elysia-primary); }
.sidebar :deep(.el-menu-item.is-active) {
  background: #f1e2eb;
  color: var(--elysia-primary-active) !important;
  font-weight: 650;
  box-shadow: inset 3px 0 0 rgba(163, 86, 138, 0.55);
}
.sidebar-foot {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  min-height: 50px;
  padding: 8px 14px 10px;
  border-top: 1px solid var(--elysia-border-soft);
}
.foot-quote { font-size: 11px; color: var(--elysia-text-mute); letter-spacing: 0.3px; white-space: nowrap; }
.settings-btn {
  width: 34px; height: 34px;
  display: inline-flex; align-items: center; justify-content: center;
  border: 1px solid transparent; border-radius: 10px;
  background: transparent; color: #8d7898; cursor: pointer; font-size: 17px;
  transition: background-color 0.18s, color 0.18s, border-color 0.18s;
  flex: none;
}
.settings-btn:hover { background: var(--elysia-primary-softer); color: var(--elysia-primary); border-color: var(--elysia-border-soft); }
.collapse-btn, .icon-btn {
  width: 34px; height: 34px;
  display: inline-flex; align-items: center; justify-content: center;
  border-radius: 10px;
  border: 1px solid transparent;
  background: transparent;
  color: #8d7898;
  cursor: pointer;
  font-size: 17px;
  transition: background-color 0.18s, color 0.18s, border-color 0.18s;
  flex: none;
}
.collapse-btn:hover, .icon-btn:hover { background: var(--elysia-primary-softer); color: var(--elysia-primary); border-color: var(--elysia-border-soft); }
.sidebar.is-collapse .sidebar-foot { justify-content: center; padding-left: 0; padding-right: 0; }

:global(.background-dialog) { border-radius: 18px; overflow: hidden; }
:global(.background-dialog .el-dialog__header) { margin-right: 0; padding: 20px 22px 12px; border-bottom: 1px solid var(--elysia-border-soft); }
:global(.background-dialog .el-dialog__body) { padding: 18px 22px 22px; }
.background-dialog__intro { display: flex; align-items: center; justify-content: space-between; gap: 16px; margin-bottom: 14px; }
.background-dialog__title { color: var(--elysia-deep); font-size: 15px; font-weight: 700; }
.background-dialog__desc { margin-top: 4px; color: var(--elysia-text-mute); font-size: 12px; }
.background-set-card { padding: 14px; margin-bottom: 12px; border: 1px solid var(--elysia-border-soft); border-radius: 15px; background: rgba(255,255,255,.66); cursor: pointer; transition: border-color .18s, box-shadow .18s, transform .18s; }
.background-set-card:hover { transform: translateY(-1px); border-color: rgba(177, 112, 159, .4); }
.background-set-card.is-active { border-color: rgba(177, 112, 159, .55); box-shadow: 0 0 0 2px rgba(177,112,159,.09); }
.background-set-card__head { display: flex; align-items: center; justify-content: space-between; gap: 12px; }
.background-set-card__name { color: var(--elysia-deep); font-size: 14px; font-weight: 650; }
.background-set-card__meta { margin-top: 4px; color: var(--elysia-text-mute); font-size: 11px; }
.background-set-card__check { color: var(--elysia-primary); font-size: 22px; }
.background-thumbs { display: grid; grid-template-columns: repeat(4, 1fr); gap: 10px; margin-top: 14px; }
.background-thumb { overflow: hidden; border: 1px solid rgba(228, 211, 229, .9); border-radius: 10px; background: rgba(255,255,255,.75); }
.background-thumb img { display: block; width: 100%; height: 72px; object-fit: cover; filter: saturate(.78) brightness(1.04); }
.background-thumb span { display: block; padding: 6px 7px; color: var(--elysia-text-sub); font-size: 11px; white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.background-dialog__future { display: flex; align-items: center; gap: 7px; margin-top: 12px; padding: 10px 12px; border: 1px dashed var(--elysia-border); border-radius: 11px; color: var(--elysia-text-mute); font-size: 12px; }
.theme-run-club :global(.elysia-empty__img) { display: none; }
.theme-run-club :global(.elysia-empty__halo) { background: linear-gradient(135deg, rgba(225, 239, 233, .95), rgba(241, 232, 221, .95)); border-color: rgba(111, 155, 142, .28); }
.theme-run-club :global(.hero-elysia) { display: none; }
.theme-run-club :global(.album-cover__placeholder) { background: linear-gradient(135deg, #e3eee9, #f0e4d9); color: #6f9b8e; }
.theme-run-club :global(.page-shell) { color: #294a43; }
.theme-run-club :global(.el-card), .theme-run-club :global(.hero-card), .theme-run-club :global(.stat-tile) { border-color: rgba(255,255,255,.86); }
.theme-run-club :global(.balance-mark) { display: none; }
.theme-run-club :global(.balance-panel) { border-color: #c9e3d9; background: radial-gradient(circle at 86% 30%, rgba(188, 231, 216, .55) 0%, transparent 46%), linear-gradient(120deg, #fff 0%, #effaf6 100%); }
.theme-run-club :global(.rank-badge) { background: #e8f5f0; color: #397b68; }
.theme-run-club :global(.el-tabs__active-bar) { background: #2f9b78 !important; }
.theme-run-club :global(.el-tabs__item.is-active) { color: #2f9b78 !important; }
.theme-run-club .sidebar :deep(.el-menu-item.is-active) { background: #dff3eb; color: #1e7558 !important; box-shadow: inset 3px 0 0 rgba(47, 155, 120, .55); }

/* ===== 主区 ===== */
.main-wrap {
  position: relative;
  z-index: 5;
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  margin-left: 16px;
}
.topbar {
  flex: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  height: 62px;
  padding: 0 16px 0 20px;
  border-radius: 18px;
  background: rgba(255, 255, 255, 0.54);
  backdrop-filter: blur(14px);
  border: 1px solid rgba(255, 255, 255, 0.9);
  box-shadow: 0 8px 24px rgba(108, 74, 124, 0.08);
}
.topbar__left { display: flex; align-items: center; gap: 10px; min-width: 0; }
.topbar-note {
  font-size: 12px;
  color: #ad9bb5;
  padding-left: 10px;
  margin-left: 2px;
  border-left: 1px solid var(--elysia-border-soft);
  white-space: nowrap;
}
.topbar :deep(.el-breadcrumb) { font-size: 13px; white-space: nowrap; }
.topbar :deep(.el-breadcrumb__inner) { color: var(--elysia-text-sub); font-weight: 450; }
.topbar :deep(.el-breadcrumb__inner.is-link:hover) { color: var(--elysia-primary); }
.topbar :deep(.el-breadcrumb__item:last-child .el-breadcrumb__inner) { color: var(--elysia-deep); font-weight: 600; }
.topbar__right { display: flex; align-items: center; gap: 10px; min-width: 0; }

.club-switch { display: flex; align-items: center; gap: 7px; }
.club-switch__label { font-size: 12px; color: var(--elysia-text-mute); white-space: nowrap; }
.club-select { width: 148px; }
.club-select :deep(.el-select__wrapper) { min-height: 34px; border-radius: 10px; background: var(--elysia-surface-soft); box-shadow: 0 0 0 1px var(--elysia-border) inset; }

.user-chip {
  display: flex;
  align-items: center;
  gap: 9px;
  padding: 4px 10px 4px 4px;
  border-radius: 999px;
  background: var(--elysia-surface-soft);
  border: 1px solid var(--elysia-border-soft);
  min-width: 0;
}
.user-avatar { background: var(--elysia-primary-soft); color: var(--elysia-primary-active); font-weight: 650; flex: none; }
.user-meta { display: flex; flex-direction: column; line-height: 1.25; min-width: 0; }
.user-name { font-size: 13px; font-weight: 600; color: var(--elysia-deep); max-width: 96px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.user-role { font-size: 10px; color: var(--elysia-text-mute); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 110px; }
.logout-btn { color: #9a85a5; }

.main-content {
  flex: 1;
  min-width: 0;
  overflow-y: auto;
  overflow-x: hidden;
  padding: 18px 2px 26px;
}

.sidebar-mask { display: none; }

/* ===== 平板 / 手机 ===== */
@media (max-width: 1120px) {
  .topbar-note { display: none; }
}
@media (max-width: 960px) {
  .layout-container { padding: 0; }
  .sidebar {
    position: fixed;
    top: 0; left: 0; bottom: 0;
    width: 256px !important;
    border-radius: 0 22px 22px 0;
    transform: translateX(-105%);
    z-index: 60;
    box-shadow: 12px 0 40px rgba(74, 48, 88, 0.18);
  }
  .sidebar.is-mobile-open { transform: translateX(0); }
  .sidebar-mask {
    display: block;
    position: fixed;
    inset: 0;
    z-index: 55;
    background: rgba(58, 38, 68, 0.3);
    backdrop-filter: blur(1px);
  }
  .main-wrap { margin-left: 0; }
  .topbar {
    height: 58px;
    border-radius: 0 0 16px 16px;
    border-left: none; border-right: none; border-top: none;
    padding: 0 12px 0 8px;
    box-shadow: 0 4px 18px rgba(108, 74, 124, 0.08);
  }
  .topbar-note { display: none; }
  .main-content { padding: 14px 12px 22px; }
  .user-chip { padding: 3px; background: transparent; border-color: transparent; }
  .user-meta { display: none; }
  .club-switch__label { display: none; }
  .club-select { width: 128px; }
  .topbar :deep(.el-breadcrumb__item:not(:last-child)) { display: none; }
}
@media (max-width: 640px) {
  :global(.background-dialog) { width: calc(100% - 28px) !important; }
  .background-thumbs { grid-template-columns: repeat(2, 1fr); }
}
@media (max-width: 520px) {
  .club-select { width: 112px; }
  .topbar { gap: 6px; }
  .user-chip { display: none; }
}
</style>
