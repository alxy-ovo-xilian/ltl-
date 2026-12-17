<template>
  <div class="stats-page">
    <el-tabs v-model="tab">
      <!-- 活动统计 -->
      <el-tab-pane label="活动统计" name="activity">
        <el-card shadow="never">
          <el-table :data="activityList" v-loading="activityLoading" border stripe>
            <el-table-column prop="title" label="活动标题" min-width="160" />
            <el-table-column prop="signupCount" label="报名数" width="100" />
            <el-table-column prop="checkinCount" label="签到数" width="100" />
            <el-table-column prop="lateCount" label="迟到" width="90" />
            <el-table-column prop="absentCount" label="缺席" width="90" />
            <el-table-column label="签到率" width="110">
              <template #default="{ row }">{{ rate(row.checkinRate) }}</template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无活动统计~" mood="neutral" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 成员统计 -->
      <el-tab-pane label="成员统计" name="member">
        <el-card shadow="never">
          <el-table :data="memberList" v-loading="memberLoading" border stripe>
            <el-table-column prop="nickname" label="昵称" min-width="140" />
            <el-table-column prop="participateCount" label="参与次数" width="120" />
            <el-table-column prop="checkinCount" label="签到次数" width="120" />
            <el-table-column label="出勤率" width="110">
              <template #default="{ row }">{{ rate(row.attendanceRate) }}</template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无成员统计~" mood="neutral" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 平台看板（管理员） -->
      <el-tab-pane v-if="userStore.hasRole('ADMIN')" label="平台看板" name="dashboard">
        <el-card shadow="never">
          <el-descriptions :column="2" border v-loading="dashLoading">
            <el-descriptions-item label="用户数">{{ dash.userCount ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="跑团数">{{ dash.clubCount ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="活动数">{{ dash.activityCount ?? '-' }}</el-descriptions-item>
            <el-descriptions-item label="签到率">{{ rate(dash.checkinRate) }}</el-descriptions-item>
          </el-descriptions>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { activityStats, memberStats, dashboard } from '@/api/stats'
import { useUserStore } from '@/store/user'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const tab = ref('activity')

const activityList = ref([])
const activityLoading = ref(false)
const memberList = ref([])
const memberLoading = ref(false)
const dashLoading = ref(false)
const dash = reactive({ userCount: 0, clubCount: 0, activityCount: 0, checkinRate: 0 })

function rate(v) {
  if (v === null || v === undefined) return '-'
  const n = Number(v)
  return `${(n * 100).toFixed(1)}%`
}

async function loadActivity() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  activityLoading.value = true
  try {
    activityList.value = (await activityStats(clubId)).data
  } finally {
    activityLoading.value = false
  }
}

async function loadMember() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  memberLoading.value = true
  try {
    memberList.value = (await memberStats(clubId)).data
  } finally {
    memberLoading.value = false
  }
}

async function loadDashboard() {
  if (!userStore.hasRole('ADMIN')) return
  dashLoading.value = true
  try {
    const d = (await dashboard()).data
    Object.assign(dash, d)
  } finally {
    dashLoading.value = false
  }
}

onMounted(() => {
  loadActivity()
  loadMember()
  loadDashboard()
})
</script>

<style scoped lang="scss">
</style>
