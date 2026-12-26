<template>
  <div class="page-shell stats-page">
    <PageHeader title="出勤统计" description="基于报名与签到明细实时汇总活动签到率、成员出勤率与平台运行情况。" />

    <el-card v-if="!isManager" shadow="never">
      <div class="permission-panel">
        <span class="permission-panel__icon"><el-icon><Lock /></el-icon></span>
        <div class="permission-panel__title">出勤统计面向团长与管理员</div>
        <div class="permission-panel__desc">当前账号可继续使用首页、活动报名、我的积分、我的账单等个人功能。如需查看跑团统计，请联系团长或管理员。</div>
        <el-button type="primary" plain @click="$router.push('/dashboard')">返回首页</el-button>
      </div>
    </el-card>

    <template v-else>
      <!-- 跑团核心指标 -->
      <div class="summary-grid" v-loading="summaryLoading">
        <div class="status-card">
          <span class="status-card__label">活动总数</span>
          <span class="status-card__value">{{ summary.activityCount ?? '—' }}<small>场</small></span>
          <span class="status-card__hint">当前跑团全部活动</span>
        </div>
        <div class="status-card">
          <span class="status-card__label">平均签到率</span>
          <span class="status-card__value">{{ summary.avgCheckinRate === undefined ? '—' : formatRate(summary.avgCheckinRate) }}</span>
          <span class="status-card__hint">有效签到 / 有效报名</span>
        </div>
        <div class="status-card">
          <span class="status-card__label">活跃成员</span>
          <span class="status-card__value">{{ summary.activeMemberCount ?? '—' }}<small>人</small></span>
          <span class="status-card__hint">当前在团正常成员</span>
        </div>
        <div class="status-card">
          <span class="status-card__label">总签到人次</span>
          <span class="status-card__value">{{ totalCheckins ?? '—' }}<small>次</small></span>
          <span class="status-card__hint">各活动有效签到合计</span>
        </div>
      </div>

      <el-card shadow="never" class="tabs-card">
        <el-tabs v-model="tab">
          <!-- 活动统计 -->
          <el-tab-pane label="活动统计" name="activity">
            <div class="toolbar list-toolbar">
              <div class="toolbar__left">
                <el-input
                  v-model="activityKeyword"
                  placeholder="搜索活动名称"
                  clearable
                  :prefix-icon="Search"
                  class="filter-input"
                />
                <el-select v-model="activityStatusFilter" placeholder="全部状态" clearable class="filter-select" @change="activityPage = 1">
                  <el-option label="全部状态" value="" />
                  <el-option v-for="(item, key) in ACTIVITY_STATUS" :key="key" :label="item.text" :value="Number(key)" />
                </el-select>
              </div>
              <div class="toolbar__right">
                <el-button :icon="Refresh" size="small" :loading="activityLoading" @click="loadActivity">刷新统计</el-button>
                <span class="result-count">共 {{ filteredActivities.length }} 场活动</span>
              </div>
            </div>

            <el-table :data="pagedActivities" v-loading="activityLoading">
              <el-table-column label="活动" min-width="210">
                <template #default="{ row }">
                  <div class="activity-stat-cell">
                    <span class="activity-stat-title">{{ row.title }}</span>
                    <div class="activity-stat-sub">
                      <el-tag :type="activityStatus(row.status).type" size="small">{{ activityStatus(row.status).text }}</el-tag>
                    </div>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="开始时间" min-width="150">
                <template #default="{ row }">{{ formatDateTime(row.startTime) }}</template>
              </el-table-column>
              <el-table-column label="有效报名" width="96" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col">{{ row.signupCount ?? 0 }}</span></template>
              </el-table-column>
              <el-table-column label="有效签到" width="100" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col">{{ row.checkinCount ?? 0 }}</span></template>
              </el-table-column>
              <el-table-column label="迟到" width="78" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col is-muted">{{ row.lateCount ?? 0 }}</span></template>
              </el-table-column>
              <el-table-column label="缺席" width="78" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col" :class="{ negative: Number(row.absentCount || 0) > 0 }">{{ row.absentCount ?? 0 }}</span></template>
              </el-table-column>
              <el-table-column label="签到率" width="140">
                <template #default="{ row }">
                  <div class="progress-cell">
                    <el-progress :percentage="rateNumber(row.checkinRate)" :show-text="false" :stroke-width="6" />
                    <span class="progress-cell__text">{{ formatRate(row.checkinRate) }}</span>
                  </div>
                </template>
              </el-table-column>
              <template #empty>
                <ElysiaEmpty :text="activityKeyword || activityStatusFilter !== '' ? '没有符合条件的活动统计' : '暂无活动统计~'" :hint="activityKeyword || activityStatusFilter !== '' ? '换一个关键词或状态试试' : '发布活动并产生签到后会自动统计'" mood="neutral" compact />
              </template>
            </el-table>
            <div v-if="filteredActivities.length > activityPageSize" class="pagination-wrap">
              <el-pagination v-model:current-page="activityPage" :page-size="activityPageSize" :total="filteredActivities.length" layout="total, prev, pager, next" />
            </div>
            <p class="helper-text stat-note">统计口径：签到率 = 有效签到人数（正常 + 迟到，含补签）/ 有效报名人数（不含取消和候补）。</p>
          </el-tab-pane>

          <!-- 成员统计 -->
          <el-tab-pane label="成员统计" name="member">
            <div class="toolbar list-toolbar">
              <div class="toolbar__left">
                <el-input
                  v-model="memberKeyword"
                  placeholder="搜索成员昵称或用户名"
                  clearable
                  :prefix-icon="Search"
                  class="filter-input"
                />
                <el-select v-model="memberRoleFilter" placeholder="全部身份" clearable class="filter-select" @change="memberPage = 1">
                  <el-option label="全部身份" value="" />
                  <el-option label="团长" :value="1" />
                  <el-option label="管理员" :value="2" />
                  <el-option label="普通成员" :value="3" />
                </el-select>
              </div>
              <div class="toolbar__right">
                <el-button :icon="Refresh" size="small" :loading="memberLoading" @click="loadMember">刷新统计</el-button>
                <span class="result-count">共 {{ filteredMembers.length }} 位成员</span>
              </div>
            </div>

            <el-table :data="pagedMembers" v-loading="memberLoading">
              <el-table-column label="成员" min-width="200">
                <template #default="{ row }">
                  <div class="person-cell">
                    <span class="avatar-badge">{{ (row.nickname || row.username || '跑').charAt(0) }}</span>
                    <div>
                      <div class="person-cell__name">{{ row.nickname || `跑友 #${row.userId}` }}</div>
                      <div class="person-cell__sub">{{ row.username || `用户 ID：${row.userId}` }}</div>
                    </div>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="团内身份" width="120">
                <template #default="{ row }">
                  <el-tag :type="row.clubRole === 1 ? 'warning' : row.clubRole === 2 ? 'primary' : 'info'" size="small">
                    {{ clubRoleLabel(row.clubRole) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="已报名已结束活动" width="164" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col">{{ row.joinedCount ?? 0 }}<small class="unit"> 次</small></span></template>
              </el-table-column>
              <el-table-column label="有效签到" width="112" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col">{{ row.checkinCount ?? 0 }}<small class="unit"> 次</small></span></template>
              </el-table-column>
              <el-table-column label="出勤率" width="160">
                <template #default="{ row }">
                  <div class="progress-cell">
                    <el-progress :percentage="rateNumber(row.attendanceRate)" :show-text="false" :stroke-width="6" />
                    <span class="progress-cell__text">{{ formatRate(row.attendanceRate) }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="最近签到时间" min-width="160">
                <template #default="{ row }">{{ formatDateTime(row.lastCheckinTime) }}</template>
              </el-table-column>
              <template #empty>
                <ElysiaEmpty :text="memberKeyword || memberRoleFilter !== '' ? '没有符合条件的成员' : '暂无成员统计~'" :hint="memberKeyword || memberRoleFilter !== '' ? '换一个关键词或身份试试' : '成员报名并参加活动后会自动统计'" mood="neutral" compact />
              </template>
            </el-table>
            <div v-if="filteredMembers.length > memberPageSize" class="pagination-wrap">
              <el-pagination v-model:current-page="memberPage" :page-size="memberPageSize" :total="filteredMembers.length" layout="total, prev, pager, next" />
            </div>
            <p class="helper-text stat-note">统计口径：出勤率 = 有效签到次数 / 已报名且活动已结束的活动次数。</p>
          </el-tab-pane>

          <!-- 平台看板 -->
          <el-tab-pane v-if="isAdmin" label="平台看板" name="dashboard">
            <div class="platform-kpi" v-loading="dashLoading">
              <div class="status-card">
                <span class="status-card__label">平台注册用户</span>
                <span class="status-card__value">{{ dash.userCount ?? '—' }}<small>人</small></span>
                <span class="status-card__hint">全部已注册账号</span>
              </div>
              <div class="status-card">
                <span class="status-card__label">平台跑团</span>
                <span class="status-card__value">{{ dash.clubCount ?? '—' }}<small>个</small></span>
                <span class="status-card__hint">已创建跑团数量</span>
              </div>
              <div class="status-card">
                <span class="status-card__label">平台活动</span>
                <span class="status-card__value">{{ dash.activityCount ?? '—' }}<small>场</small></span>
                <span class="status-card__hint">全部活动数量</span>
              </div>
              <div class="status-card">
                <span class="status-card__label">整体签到率</span>
                <span class="status-card__value">{{ dash.totalCheckinRate === undefined || dash.totalCheckinRate === null ? '—' : formatRate(dash.totalCheckinRate) }}</span>
                <span class="status-card__hint">平台有效签到 / 有效报名</span>
              </div>
            </div>

            <div class="trend-card">
              <div class="trend-card__head">
                <div>
                  <div class="section-title">近 7 天新增活动与签到趋势</div>
                  <div class="section-sub">统计周期：最近 7 天（含今天） · 单位：次</div>
                </div>
              </div>
              <TrendChart :data="dash.trend || []" />
            </div>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { Search, Refresh, Lock } from '@element-plus/icons-vue'
import { activityStats, memberStats, clubStats, dashboard as fetchDashboard } from '@/api/stats'
import { useUserStore } from '@/store/user'
import {
  ACTIVITY_STATUS, activityStatus, clubRoleLabel, formatDateTime, formatRate, rateNumber
} from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'
import TrendChart from '@/components/TrendChart.vue'

const userStore = useUserStore()
const isManager = computed(() => userStore.isManager)
const isAdmin = computed(() => userStore.isAdmin)
const tab = ref('activity')

const summary = reactive({})
const summaryLoading = ref(false)
const activityList = ref([])
const activityLoading = ref(false)
const memberList = ref([])
const memberLoading = ref(false)
const dashLoading = ref(false)
const dash = reactive({ userCount: 0, clubCount: 0, activityCount: 0, totalCheckinRate: 0, trend: [] })

const activityKeyword = ref('')
const activityStatusFilter = ref('')
const activityPage = ref(1)
const activityPageSize = 8
const memberKeyword = ref('')
const memberRoleFilter = ref('')
const memberPage = ref(1)
const memberPageSize = 10

const totalCheckins = computed(() => {
  if (!activityList.value.length) return 0
  return activityList.value.reduce((sum, r) => sum + Number(r.checkinCount || 0), 0)
})

const filteredActivities = computed(() => {
  const kw = activityKeyword.value.trim().toLowerCase()
  return activityList.value.filter((r) => {
    if (activityStatusFilter.value !== '' && r.status !== activityStatusFilter.value) return false
    if (kw && !String(r.title || '').toLowerCase().includes(kw)) return false
    return true
  })
})
const pagedActivities = computed(() => {
  const start = (activityPage.value - 1) * activityPageSize
  return filteredActivities.value.slice(start, start + activityPageSize)
})

const filteredMembers = computed(() => {
  const kw = memberKeyword.value.trim().toLowerCase()
  return memberList.value.filter((r) => {
    if (memberRoleFilter.value !== '' && r.clubRole !== memberRoleFilter.value) return false
    if (kw) {
      const hay = `${r.nickname || ''} ${r.username || ''} ${r.userId || ''}`.toLowerCase()
      if (!hay.includes(kw)) return false
    }
    return true
  })
})
const pagedMembers = computed(() => {
  const start = (memberPage.value - 1) * memberPageSize
  return filteredMembers.value.slice(start, start + memberPageSize)
})

watch(activityKeyword, () => { activityPage.value = 1 })
watch(memberKeyword, () => { memberPage.value = 1 })

async function loadSummary() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  summaryLoading.value = true
  try {
    const d = (await clubStats(clubId)).data || {}
    Object.assign(summary, d)
  } catch (e) { /* 拦截器已提示 */ } finally { summaryLoading.value = false }
}

async function loadActivity() {
  const clubId = userStore.currentClubId
  if (!clubId) { activityList.value = []; return }
  activityLoading.value = true
  try {
    activityList.value = (await activityStats(clubId)).data || []
  } catch (e) { activityList.value = [] } finally { activityLoading.value = false }
}

async function loadMember() {
  const clubId = userStore.currentClubId
  if (!clubId) { memberList.value = []; return }
  memberLoading.value = true
  try {
    memberList.value = (await memberStats(clubId)).data || []
  } catch (e) { memberList.value = [] } finally { memberLoading.value = false }
}

async function loadDashboard() {
  if (!isAdmin.value) return
  dashLoading.value = true
  try {
    const d = (await fetchDashboard()).data || {}
    Object.assign(dash, { userCount: d.userCount ?? 0, clubCount: d.clubCount ?? 0, activityCount: d.activityCount ?? 0, totalCheckinRate: d.totalCheckinRate ?? 0, trend: d.trend || [] })
  } catch (e) { /* 拦截器已提示 */ } finally { dashLoading.value = false }
}

async function loadAll() {
  if (!isManager.value) return
  await Promise.all([loadSummary(), loadActivity(), loadMember(), loadDashboard()])
}

watch(() => userStore.clubVersion, () => {
  activityPage.value = 1
  memberPage.value = 1
  Object.keys(summary).forEach((k) => delete summary[k])
  loadAll()
})

onMounted(loadAll)
</script>

<style scoped lang="scss">
.summary-grid { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; }
.tabs-card :deep(.el-tabs__header) { margin-bottom: 14px; }
.filter-input { width: 212px; }
.filter-select { width: 138px; }
.list-toolbar { margin-top: 0; margin-bottom: 12px; }
.result-count { font-size: 12px; color: var(--elysia-text-mute); white-space: nowrap; margin-left: 4px; }
.stat-note { margin-top: 12px; }
.activity-stat-cell { display: flex; flex-direction: column; gap: 4px; min-width: 0; }
.activity-stat-title { font-weight: 550; color: var(--elysia-text); line-height: 1.45; }
.activity-stat-sub { display: flex; align-items: center; gap: 6px; }
.unit { font-size: 11px; color: var(--elysia-text-mute); font-weight: 400; margin-left: 1px; }

.platform-kpi { display: grid; grid-template-columns: repeat(4, minmax(0, 1fr)); gap: 14px; margin-bottom: 16px; }
.trend-card { padding: 16px 18px 8px; border-radius: var(--elysia-radius-lg); border: 1px solid var(--elysia-border-soft); background: var(--elysia-surface-soft); }
.trend-card__head { margin-bottom: 6px; }

@media (max-width: 1000px) {
  .summary-grid, .platform-kpi { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 640px) {
  .summary-grid, .platform-kpi { gap: 10px; }
  .filter-input, .filter-select { width: 100%; }
  .toolbar__left { width: 100%; }
  .toolbar__left > * { flex: 1 1 150px; }
}
</style>
