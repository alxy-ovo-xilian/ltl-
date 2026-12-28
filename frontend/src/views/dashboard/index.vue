<template>
  <div class="page-shell dashboard-page">
    <!-- 欢迎区：保留爱莉希雅陪伴，但不抢占主要操作 -->
    <section class="hero-card">
      <div class="hero-copy">
        <div class="hero-kicker">
          <span>{{ todayText }}</span>
          <span class="hero-kicker__dot"></span>
          <span>{{ roleText }}</span>
        </div>
        <h1 class="page-title">{{ greeting }}</h1>
        <p class="hero-desc">
          欢迎回到路跑社群{{ currentClub ? `，当前跑团「${currentClub.name}」` : '' }}。
          <template v-if="isManager">查看近期活动、处理待办，让每一次组织都更从容。</template>
          <template v-else>发现喜欢的活动，报名出发，把每一步都跑成风景。</template>
        </p>
        <div class="hero-actions">
          <el-button type="primary" :icon="Calendar" @click="router.push('/activity')">浏览活动</el-button>
          <el-button :icon="isManager ? Position : Trophy" @click="router.push(isManager ? '/checkin' : '/point')">
            {{ isManager ? '签到管理' : '我的积分' }}
          </el-button>
        </div>
      </div>
      <div v-if="!isRunClubTheme" class="hero-elysia" aria-hidden="true">
        <img :src="elysiaHeart" alt="" class="hero-char" />
        <span class="hero-quote">“如你所见，今天也要好好跑♪”</span>
      </div>
    </section>

    <!-- 真实统计：可点击进入对应管理页 -->
    <section class="stat-grid" aria-label="数据概览">
      <button
        v-for="card in statCards"
        :key="card.key"
        type="button"
        class="stat-tile"
        :class="`stat-tile--${card.tone}`"
        @click="router.push(card.to)"
      >
        <span class="stat-tile__icon"><el-icon><component :is="card.icon" /></el-icon></span>
        <span class="stat-tile__body">
          <span class="stat-tile__label">{{ card.label }}</span>
          <span class="stat-tile__value">{{ card.value }}<small v-if="card.unit">{{ card.unit }}</small></span>
          <span class="stat-tile__hint">{{ card.hint }}</span>
        </span>
        <el-icon class="stat-tile__arrow"><ArrowRight /></el-icon>
      </button>
    </section>

    <div class="dashboard-grid">
      <!-- 近期活动 -->
      <el-card shadow="never" class="recent-card">
        <template #header>
          <div class="card-head">
            <div>
              <div class="section-title">近期活动</div>
              <div class="section-sub">当前跑团已发布活动，按时间为你整理</div>
            </div>
            <el-button link type="primary" @click="router.push('/activity')">
              全部活动<el-icon class="el-icon--right"><ArrowRight /></el-icon>
            </el-button>
          </div>
        </template>
        <div v-if="loading" class="recent-list">
          <div v-for="i in 3" :key="i" class="recent-item is-skeleton">
            <span class="recent-date-skeleton"></span>
            <span class="recent-body-skeleton"></span>
          </div>
        </div>
        <div v-else-if="recentActivities.length" class="recent-list">
          <button
            v-for="a in recentActivities"
            :key="a.id"
            type="button"
            class="recent-item"
            @click="router.push(`/activity/detail/${a.id}`)"
          >
            <span class="recent-date">
              <span class="recent-date__day">{{ dayOf(a.startTime) }}</span>
              <span class="recent-date__month">{{ monthOf(a.startTime) }}</span>
            </span>
            <span class="recent-info">
              <span class="recent-title">{{ a.title }}</span>
              <span class="recent-meta">
                {{ formatDateTime(a.startTime) }}<template v-if="a.placeName"> · {{ a.placeName }}</template>
              </span>
              <span class="recent-quota">
                <el-progress :percentage="quotaPercent(a)" :stroke-width="6" :show-text="false" />
                <span>{{ a.enrolledCount ?? 0 }}/{{ a.quota ?? 0 }} 人</span>
              </span>
            </span>
            <el-tag :type="activityStatus(a.status).type" size="small" class="recent-status">{{ activityStatus(a.status).text }}</el-tag>
          </button>
        </div>
        <ElysiaEmpty v-else text="暂时没有活动" hint="发布一场活动，邀请跑友一起出发吧~" mood="neutral" compact />
      </el-card>

      <div class="side-column">
        <!-- 快捷操作 -->
        <el-card shadow="never">
          <template #header>
            <div class="section-title">快捷操作</div>
          </template>
          <div class="quick-grid">
            <button
              v-for="q in quickActions"
              :key="q.title"
              type="button"
              class="quick-item"
              @click="router.push(q.to)"
            >
              <span class="quick-item__icon"><el-icon><component :is="q.icon" /></el-icon></span>
              <span class="quick-item__text">{{ q.title }}</span>
            </button>
          </div>
        </el-card>

        <!-- 待办提醒 -->
        <el-card shadow="never">
          <template #header>
            <div class="card-head">
              <div class="section-title">待办提醒</div>
              <el-tag v-if="pendingItems.length" size="small" type="warning">{{ pendingItems.length }} 项</el-tag>
            </div>
          </template>
          <div v-if="pendingItems.length" class="pending-list">
            <button
              v-for="p in pendingItems"
              :key="p.label"
              type="button"
              class="pending-item"
              @click="router.push(p.to)"
            >
              <span class="pending-dot" :class="`pending-dot--${p.tone}`"></span>
              <span class="pending-info">
                <span class="pending-title">{{ p.label }}</span>
                <span class="pending-desc">{{ p.desc }}</span>
              </span>
              <span class="pending-count">{{ p.count }}</span>
              <el-icon class="pending-arrow"><ArrowRight /></el-icon>
            </button>
          </div>
          <div v-else class="pending-empty">
            <span class="pending-empty__icon"><el-icon><CircleCheck /></el-icon></span>
            <span>目前没有待处理事项，保持好心情~</span>
          </div>
        </el-card>
      </div>
    </div>

    <!-- 系统信息：降低视觉权重，放在底部紧凑展示 -->
    <div class="system-strip" aria-label="系统信息">
      <span class="system-strip__item"><span class="system-strip__key">系统版本</span>v1.0.0 · 中期版</span>
      <span class="system-strip__divider"></span>
      <span class="system-strip__item"><span class="system-strip__key">技术栈</span>Spring Boot 3.2.5 + Vue 3.5 + MySQL 8</span>
      <span class="system-strip__divider"></span>
      <span class="system-strip__item system-strip__status"><span class="status-dot"></span>后端运行中</span>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRouter } from 'vue-router'
import {
  Calendar, Position, Trophy, Flag, Money, DataAnalysis, Picture, Plus,
  ArrowRight, CircleCheck, User, CircleCheckFilled
} from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { pageClubs, getClub, pageApplies } from '@/api/club'
import { pageActivities } from '@/api/activity'
import { dashboard as fetchPlatformDashboard } from '@/api/stats'
import { pageCheckins } from '@/api/checkin'
import { myBills } from '@/api/fee'
import {
  formatDateTime, formatMoney, activityStatus, roleLabel
} from '@/utils/display'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'
import elysiaHeart from '@/assets/elysia/character-heart.webp'

const router = useRouter()
const userStore = useUserStore()

const loading = ref(true)
const clubs = ref([])
const activities = ref([])
const pendingCounts = reactive({ activities: 0, applies: 0, bills: 0, billsAmount: 0 })
const stats = reactive({ clubs: 0, activities: 0, members: 0, todayCheckin: 0 })
const todayCheckinKnown = ref(false)
const isRunClubTheme = ref(localStorage.getItem('runclub-background-set') === 'run-club')
function syncBackgroundTheme(event) {
  isRunClubTheme.value = event.detail === 'run-club'
}

const currentClub = computed(() => clubs.value.find((c) => Number(c.id) === Number(userStore.currentClubId)) || null)
const isManager = computed(() => userStore.isManager)

const roleText = computed(() => {
  const roles = userStore.userInfo?.roles || userStore.roles || []
  return roles.length ? roles.map(roleLabel).join(' / ') : '跑友'
})
const displayName = computed(() => userStore.isAdmin
  ? '管理员'
  : (userStore.userInfo?.nickname || userStore.userInfo?.username || '跑友'))

const greeting = computed(() => {
  const h = new Date().getHours()
  let period = '晚上好'
  if (h < 6) period = '夜深了'
  else if (h < 12) period = '上午好'
  else if (h < 14) period = '中午好'
  else if (h < 18) period = '下午好'
  return `${period}，${displayName.value}`
})

const todayText = computed(() => {
  try {
    return new Intl.DateTimeFormat('zh-CN', { month: 'long', day: 'numeric', weekday: 'long' }).format(new Date())
  } catch (e) {
    return ''
  }
})

function dayOf(v) { return v ? String(v).replace('T', ' ').slice(8, 10) : '--' }
function monthOf(v) {
  if (!v) return ''
  const s = String(v).replace('T', ' ')
  return `${s.slice(5, 7)}月`
}
function quotaPercent(a) {
  const quota = Number(a.quota) || 0
  if (!quota) return 0
  return Math.max(0, Math.min(100, Math.round((Number(a.enrolledCount) || 0) * 100 / quota)))
}

const recentActivities = computed(() => {
  const list = (activities.value || []).slice()
  const upcoming = list
    .filter((a) => [2, 3, 4].includes(a.status))
    .sort((a, b) => String(a.startTime || '').localeCompare(String(b.startTime || '')))
  const source = upcoming.length ? upcoming : list.sort((a, b) => String(b.startTime || '').localeCompare(String(a.startTime || '')))
  return source.slice(0, 4)
})

const statCards = computed(() => [
  {
    key: 'clubs', label: '跑团数', value: loading.value ? '—' : stats.clubs, unit: '个',
    hint: '查看跑团广场', to: '/club', icon: Flag, tone: 'rose'
  },
  {
    key: 'activities', label: '活动数', value: loading.value ? '—' : stats.activities, unit: '场',
    hint: '进入活动管理', to: '/activity', icon: Calendar, tone: 'lilac'
  },
  {
    key: 'members', label: '成员数', value: loading.value ? '—' : stats.members, unit: '人',
    hint: currentClub.value ? currentClub.value.name : '查看跑团详情', to: currentClub.value ? `/club/detail/${currentClub.value.id}` : '/club', icon: User, tone: 'sky'
  },
  {
    key: 'todayCheckin', label: '今日签到', value: loading.value ? '—' : (todayCheckinKnown.value ? stats.todayCheckin : '—'), unit: todayCheckinKnown.value ? '次' : '',
    hint: todayCheckinKnown.value ? '查看签到管理' : '仅管理端可查看', to: '/checkin', icon: CircleCheckFilled, tone: 'green'
  }
])

const quickActions = computed(() => {
  if (isManager.value) {
    return [
      { title: '发布活动', to: '/activity', icon: Plus },
      { title: '签到管理', to: '/checkin', icon: Position },
      { title: '出勤统计', to: '/stats', icon: DataAnalysis },
      { title: '相册公告', to: '/content', icon: Picture }
    ]
  }
  return [
    { title: '浏览活动', to: '/activity', icon: Calendar },
    { title: '我的账单', to: '/fee', icon: Money },
    { title: '我的积分', to: '/point', icon: Trophy },
    { title: '跑团广场', to: '/club', icon: Flag }
  ]
})

const pendingItems = computed(() => {
  const list = []
  if (isManager.value) {
    if (pendingCounts.activities > 0) {
      list.push({ label: '待审核活动', desc: '提交审核的活动等待处理', count: pendingCounts.activities, tone: 'warning', to: '/activity' })
    }
    if (pendingCounts.applies > 0) {
      list.push({ label: '待处理入团申请', desc: '跑友申请加入当前跑团', count: pendingCounts.applies, tone: 'primary', to: currentClub.value ? `/club/detail/${currentClub.value.id}` : '/club' })
    }
  }
  if (pendingCounts.bills > 0) {
    list.push({
      label: '待缴账单',
      desc: `合计 ${formatMoney(pendingCounts.billsAmount)}`,
      count: pendingCounts.bills,
      tone: 'danger',
      to: '/fee'
    })
  }
  return list
})

async function fetchTodayCheckin(clubId) {
  // 管理员可直接读取平台看板近7天趋势中的今日签到
  if (userStore.isAdmin) {
    try {
      const d = (await fetchPlatformDashboard()).data
      const trend = d?.trend || []
      stats.todayCheckin = Number(trend[trend.length - 1]?.checkinCount || 0)
      todayCheckinKnown.value = true
      return
    } catch (e) { /* fallthrough */ }
  }
  if (!isManager.value || !clubId) { todayCheckinKnown.value = false; return }
  try {
    const today = new Date()
    const pad = (n) => String(n).padStart(2, '0')
    const todayStr = `${today.getFullYear()}-${pad(today.getMonth() + 1)}-${pad(today.getDate())}`
    const todays = activities.value.filter((a) => String(a.startTime || '').startsWith(todayStr))
    let total = 0
    for (const a of todays.slice(0, 5)) {
      try {
        const r = await pageCheckins(a.id, { pageNum: 1, pageSize: 1 })
        total += Number(r.data?.total || 0)
      } catch (e) { /* ignore single failure */ }
    }
    stats.todayCheckin = total
    todayCheckinKnown.value = true
  } catch (e) {
    todayCheckinKnown.value = false
  }
}

async function loadAll() {
  loading.value = true
  try {
    const clubId = userStore.currentClubId || undefined
    const [clubsRes, actsRes, billsRes] = await Promise.all([
      pageClubs({ pageNum: 1, pageSize: 100 }),
      pageActivities({ pageNum: 1, pageSize: 100, clubId }),
      myBills({ pageNum: 1, pageSize: 100 }).catch(() => ({ data: { list: [] } }))
    ])
    clubs.value = clubsRes.data?.list || []
    stats.clubs = Number(clubsRes.data?.total || clubs.value.length || 0)
    activities.value = actsRes.data?.list || []
    stats.activities = Number(actsRes.data?.total || activities.value.length || 0)

    const cid = userStore.currentClubId
    let memberCount = 0
    if (cid) {
      try {
        const detail = await getClub(cid)
        memberCount = Number(detail.data?.memberCount || 0)
      } catch (e) { memberCount = 0 }
    }
    stats.members = memberCount

    // 今日签到
    await fetchTodayCheckin(cid)

    // 我的待缴账单
    const bills = billsRes.data?.list || []
    const unpaid = bills.filter((b) => [0, 1, 5].includes(b.status))
    pendingCounts.bills = billsRes.data?.total && unpaid.length === bills.length ? billsRes.data.total : unpaid.length
    pendingCounts.billsAmount = unpaid.reduce((sum, b) => sum + Math.max(0, Number(b.amount || 0) - Number(b.paidAmount || 0)), 0)

    // 管理端待办（真实计数；无权限时静默为 0）
    pendingCounts.activities = 0
    pendingCounts.applies = 0
    if (isManager.value) {
      try {
        const r = await pageActivities({ pageNum: 1, pageSize: 1, status: 1, clubId: cid })
        pendingCounts.activities = Number(r.data?.total || 0)
      } catch (e) { /* ignore */ }
      if (cid) {
        try {
          const r = await pageApplies(cid, { pageNum: 1, pageSize: 1, status: 0 })
          pendingCounts.applies = Number(r.data?.total || 0)
        } catch (e) { /* ignore */ }
      }
    }
  } finally {
    loading.value = false
  }
}

watch(() => userStore.clubVersion, loadAll)
onMounted(() => {
  loadAll()
  window.addEventListener('runclub-background-change', syncBackgroundTheme)
})
onBeforeUnmount(() => window.removeEventListener('runclub-background-change', syncBackgroundTheme))
</script>

<style scoped lang="scss">
.dashboard-page { gap: 18px; }

/* 欢迎区 */
.hero-card {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  min-height: 172px;
  padding: 26px 30px;
  border-radius: var(--elysia-radius-xl);
  border: 1px solid #f0e2ee;
  background:
    radial-gradient(circle at 88% 20%, rgba(244, 214, 231, 0.55) 0%, transparent 42%),
    linear-gradient(115deg, #fff 0%, #fdf8fb 55%, #f8f1fa 100%);
  box-shadow: var(--elysia-shadow-soft);
  overflow: hidden;
}
.hero-copy { min-width: 0; position: relative; z-index: 1; }
.hero-kicker { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 12px; color: var(--elysia-text-mute); margin-bottom: 10px; }
.hero-kicker__dot { width: 3px; height: 3px; border-radius: 50%; background: #c7b4d0; }
.hero-desc { margin-top: 8px; max-width: 620px; font-size: 13.5px; line-height: 1.75; color: var(--elysia-text-sub); }
.hero-actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin-top: 18px; }
.hero-elysia {
  flex: none;
  display: flex;
  flex-direction: column;
  align-items: center;
  padding-right: 4px;
}
.hero-char { width: 112px; height: auto; object-fit: contain; filter: drop-shadow(0 8px 14px rgba(160, 110, 160, 0.18)); }
.hero-quote { margin-top: 2px; font-size: 11px; color: #9f87ab; font-style: italic; white-space: nowrap; }

/* 统计卡片（可点击） */
.stat-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.stat-tile {
  position: relative;
  display: flex;
  align-items: center;
  gap: 13px;
  text-align: left;
  width: 100%;
  padding: 18px 16px;
  border: 1px solid var(--elysia-border);
  border-radius: var(--elysia-radius-lg);
  background: var(--elysia-surface);
  box-shadow: var(--elysia-shadow-soft);
  cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
  min-width: 0;
}
.stat-tile:hover { transform: translateY(-2px); box-shadow: var(--elysia-shadow); border-color: #deccdf; }
.stat-tile__icon {
  width: 42px; height: 42px; border-radius: 13px; flex: none;
  display: inline-flex; align-items: center; justify-content: center;
  font-size: 21px;
}
.stat-tile--rose .stat-tile__icon { background: #f8e7f0; color: var(--elysia-primary); }
.stat-tile--lilac .stat-tile__icon { background: #f0eaf9; color: #7c67aa; }
.stat-tile--sky .stat-tile__icon { background: #e9f1fa; color: #5c7fa9; }
.stat-tile--green .stat-tile__icon { background: #eaf3ed; color: #4d8762; }
.stat-tile__body { display: flex; flex-direction: column; min-width: 0; flex: 1; }
.stat-tile__label { font-size: 12.5px; color: var(--elysia-text-sub); }
.stat-tile__value { font-size: 26px; font-weight: 700; color: var(--elysia-deep); line-height: 1.3; font-variant-numeric: tabular-nums; }
.stat-tile__value small { font-size: 12px; color: var(--elysia-text-mute); font-weight: 500; margin-left: 3px; }
.stat-tile__hint { font-size: 11px; color: var(--elysia-text-mute); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
.stat-tile__arrow { color: #c2afca; font-size: 14px; flex: none; opacity: 0.75; }

/* 主体两栏 */
.dashboard-grid { display: grid; grid-template-columns: minmax(0, 1.55fr) minmax(280px, 1fr); gap: 18px; align-items: start; }
.card-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; }

/* 近期活动 */
.recent-list { display: flex; flex-direction: column; gap: 2px; }
.recent-item {
  display: flex;
  align-items: center;
  gap: 14px;
  width: 100%;
  padding: 13px 8px;
  border: none;
  border-bottom: 1px solid var(--elysia-border-soft);
  background: transparent;
  cursor: pointer;
  text-align: left;
  border-radius: 10px;
  transition: background-color 0.18s ease;
}
.recent-item:last-child { border-bottom: none; }
.recent-item:hover { background: var(--elysia-primary-softer); }
.recent-date {
  width: 48px; height: 50px; border-radius: 13px; flex: none;
  display: flex; flex-direction: column; align-items: center; justify-content: center;
  background: var(--elysia-primary-softer);
  border: 1px solid var(--elysia-border-soft);
  color: var(--elysia-primary);
}
.recent-date__day { font-size: 19px; font-weight: 700; line-height: 1.1; font-variant-numeric: tabular-nums; }
.recent-date__month { font-size: 10px; color: var(--elysia-text-mute); margin-top: 2px; }
.recent-info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 3px; }
.recent-title { font-size: 14px; font-weight: 600; color: var(--elysia-text); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.recent-meta { font-size: 12px; color: var(--elysia-text-mute); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.recent-quota { display: flex; align-items: center; gap: 8px; font-size: 11px; color: var(--elysia-text-mute); }
.recent-quota .el-progress { width: 88px; flex: none; }
.recent-status { flex: none; }
.is-skeleton { pointer-events: none; }
.recent-date-skeleton { width: 48px; height: 50px; border-radius: 13px; background: #f5eef5; flex: none; }
.recent-body-skeleton { height: 36px; flex: 1; border-radius: 8px; background: #f8f2f7; }

/* 侧栏卡 */
.side-column { display: flex; flex-direction: column; gap: 18px; min-width: 0; }
.quick-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 8px; }
.quick-item {
  display: flex; flex-direction: column; align-items: center; gap: 6px;
  padding: 10px 4px;
  border: 1px solid transparent;
  border-radius: 12px;
  background: transparent;
  cursor: pointer;
  transition: background-color 0.18s, border-color 0.18s;
}
.quick-item:hover { background: var(--elysia-primary-softer); border-color: var(--elysia-border-soft); }
.quick-item__icon {
  width: 34px; height: 34px; border-radius: 11px;
  display: inline-flex; align-items: center; justify-content: center;
  background: #f7ebf2; color: var(--elysia-primary); font-size: 17px;
}
.quick-item__text { font-size: 12px; color: var(--elysia-text-sub); white-space: nowrap; }

.pending-list { display: flex; flex-direction: column; gap: 6px; }
.pending-item {
  display: flex; align-items: center; gap: 9px; width: 100%;
  padding: 9px 8px; border-radius: 10px; border: none; background: transparent;
  cursor: pointer; text-align: left;
  transition: background-color 0.18s;
}
.pending-item:hover { background: var(--elysia-primary-softer); }
.pending-dot { width: 7px; height: 7px; border-radius: 50%; flex: none; background: var(--elysia-primary); }
.pending-dot--warning { background: var(--elysia-warning); }
.pending-dot--danger { background: var(--elysia-danger); }
.pending-dot--primary { background: var(--elysia-primary); }
.pending-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.pending-title { font-size: 13px; font-weight: 550; color: var(--elysia-text); }
.pending-desc { font-size: 11.5px; color: var(--elysia-text-mute); margin-top: 1px; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.pending-count { font-size: 17px; font-weight: 700; color: var(--elysia-deep); font-variant-numeric: tabular-nums; }
.pending-arrow { color: #c4b3cc; font-size: 13px; }
.pending-empty { display: flex; align-items: center; gap: 8px; color: var(--elysia-text-sub); font-size: 13px; padding: 8px 2px 6px; }
.pending-empty__icon { color: var(--elysia-success); font-size: 18px; display: inline-flex; }

/* 底部系统信息 */
.system-strip {
  display: flex; align-items: center; flex-wrap: wrap; gap: 10px 14px;
  padding: 10px 18px;
  border-radius: 14px;
  background: rgba(255, 255, 255, 0.5);
  border: 1px solid rgba(234, 220, 234, 0.65);
  color: var(--elysia-text-mute);
  font-size: 12px;
  line-height: 1.5;
}
.system-strip__key { color: #a292ad; margin-right: 6px; }
.system-strip__divider { width: 1px; height: 12px; background: #e7dbe8; }
.system-strip__status { display: inline-flex; align-items: center; gap: 5px; color: var(--elysia-success); }
.status-dot { width: 6px; height: 6px; border-radius: 50%; background: var(--elysia-success); box-shadow: 0 0 0 3px rgba(77, 135, 98, 0.12); }

@media (max-width: 1180px) {
  .dashboard-grid { grid-template-columns: 1fr; }
  .side-column { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); align-items: start; }
}
@media (max-width: 900px) {
  .stat-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .hero-card { padding: 22px 22px; min-height: 0; }
  .hero-char { width: 96px; }
}
@media (max-width: 680px) {
  .hero-elysia { display: none; }
  .side-column { grid-template-columns: 1fr; }
  .hero-desc { font-size: 13px; }
}
@media (max-width: 460px) {
  .stat-grid { gap: 10px; }
  .stat-tile { padding: 14px 12px; gap: 9px; }
  .stat-tile__icon { width: 36px; height: 36px; font-size: 18px; border-radius: 11px; }
  .stat-tile__value { font-size: 23px; }
  .stat-tile__arrow { display: none; }
  .quick-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .system-strip__divider { display: none; }
}
</style>
