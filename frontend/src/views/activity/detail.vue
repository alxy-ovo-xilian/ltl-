<template>
  <div class="page-shell activity-detail">
    <PageHeader
      back
      :title="act?.title || '活动详情'"
      :description="act ? `${activityType(act.typeCode)} · ${act.placeName || '集合地点待定'}` : (loading ? '正在加载活动信息…' : '查看活动详情与报名名单。')"
      fallback="/activity"
    >
      <template #badges>
        <template v-if="act">
          <el-tag :type="activityStatus(act.status).type" size="small">
            <span class="tag-dot"></span>{{ activityStatus(act.status).text }}
          </el-tag>
          <el-tag type="info" size="small">名额 {{ act.enrolledCount ?? 0 }}/{{ act.quota ?? 0 }}</el-tag>
        </template>
      </template>
      <template #actions>
        <el-button v-if="act && act.status === 2" type="primary" :icon="Plus" @click="openSignup">立即报名</el-button>
      </template>
    </PageHeader>

    <el-card v-if="!act && !loading" shadow="never">
      <ElysiaEmpty text="没有找到这场活动~" mood="neutral" />
    </el-card>

    <template v-if="act">
      <div class="detail-top">
        <el-card shadow="never" class="overview-card" v-loading="loading">
          <template #header><div class="section-title">活动信息</div></template>
          <div class="info-grid">
            <div class="info-cell">
              <span class="info-cell__label"><el-icon><Clock /></el-icon>开始时间</span>
              <span class="info-cell__value">{{ formatDateTime(act.startTime) }}</span>
            </div>
            <div class="info-cell">
              <span class="info-cell__label"><el-icon><Timer /></el-icon>结束时间</span>
              <span class="info-cell__value">{{ formatDateTime(act.endTime) }}</span>
            </div>
            <div class="info-cell">
              <span class="info-cell__label"><el-icon><Calendar /></el-icon>报名截止</span>
              <span class="info-cell__value">{{ formatDateTime(act.signDeadline) }}</span>
            </div>
            <div class="info-cell">
              <span class="info-cell__label"><el-icon><Location /></el-icon>集合地点</span>
              <span class="info-cell__value">{{ act.placeName || '暂未填写' }}</span>
            </div>
            <div class="info-cell">
              <span class="info-cell__label"><el-icon><Money /></el-icon>报名费</span>
              <span class="info-cell__value amount-col">{{ formatMoney(act.feeAmount) }}</span>
            </div>
            <div class="info-cell">
              <span class="info-cell__label"><el-icon><Flag /></el-icon>活动类型</span>
              <span class="info-cell__value">{{ activityType(act.typeCode) }}</span>
            </div>
          </div>
          <div class="desc-block">
            <div class="desc-block__title">活动说明</div>
            <p class="desc-block__text">{{ act.description || '主办方暂未填写活动说明。' }}</p>
            <p v-if="act.auditRemark && act.status === 7" class="desc-block__audit">
              <el-icon><Warning /></el-icon>审核意见：{{ act.auditRemark }}
            </p>
          </div>
        </el-card>

        <el-card shadow="never" class="quota-card">
          <template #header><div class="section-title">报名进度</div></template>
          <div class="quota-head">
            <div class="quota-number">
              <strong>{{ act.enrolledCount ?? 0 }}</strong>
              <span>/ {{ act.quota ?? 0 }} 人</span>
            </div>
            <el-tag :type="percent >= 100 ? 'warning' : 'success'" size="small">{{ percent }}%</el-tag>
          </div>
          <el-progress :percentage="percent" :show-text="false" :stroke-width="9" />
          <div class="quota-meta">
            <span>剩余名额</span>
            <strong :class="{ negative: remaining === 0 }">{{ remaining }} 个</strong>
          </div>
          <el-divider />
          <p class="quota-tip">{{ statusTip }}</p>
          <el-button v-if="act.status === 2" type="primary" class="quota-btn" :icon="Plus" @click="openSignup">立即报名</el-button>
          <el-button v-else-if="act.status === 3" class="quota-btn" disabled>报名已截止</el-button>
        </el-card>
      </div>

      <el-card shadow="never" class="signups-card">
        <template #header>
          <div class="card-head">
            <div>
              <div class="section-title">报名名单 <span class="count-badge">{{ signups.length }}</span></div>
              <div class="section-sub">按报名顺序展示，当前状态实时同步</div>
            </div>
            <el-select v-if="signups.length" v-model="signupFilter" size="small" class="status-filter" aria-label="筛选报名状态">
              <el-option label="全部状态" value="all" />
              <el-option label="已报名" :value="1" />
              <el-option label="已签到" :value="2" />
              <el-option label="缺席" :value="3" />
              <el-option label="已取消" :value="0" />
            </el-select>
          </div>
        </template>

        <div v-if="signupForbidden" class="permission-panel">
          <span class="permission-panel__icon"><el-icon><Lock /></el-icon></span>
          <div class="permission-panel__title">暂无权限查看报名名单</div>
          <div class="permission-panel__desc">加入跑团或联系团长后可查看活动报名情况。</div>
        </div>
        <el-table v-else :data="filteredSignups" v-loading="loading">
          <el-table-column label="跑友" min-width="180">
            <template #default="{ row }">
              <div class="person-cell">
                <span class="avatar-badge">{{ memberName(row).charAt(0) }}</span>
                <div>
                  <div class="person-cell__name">{{ memberName(row) }}</div>
                  <div class="person-cell__sub">用户 ID：{{ row.userId }}</div>
                </div>
              </div>
            </template>
          </el-table-column>
          <el-table-column label="配速分组" min-width="130">
            <template #default="{ row }">{{ row.groupName || '未分组' }}</template>
          </el-table-column>
          <el-table-column label="状态" width="112">
            <template #default="{ row }">
              <el-tag :type="signupStatus(row.status).type" size="small">
                <span class="tag-dot"></span>{{ signupStatus(row.status).text }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="紧急联系人" min-width="120">
            <template #default="{ row }">{{ row.emergencyName || '—' }}</template>
          </el-table-column>
          <el-table-column label="联系电话" min-width="140">
            <template #default="{ row }">{{ row.emergencyPhone || '—' }}</template>
          </el-table-column>
          <el-table-column label="报名时间" min-width="150">
            <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
          </el-table-column>
          <template #empty>
            <ElysiaEmpty text="还没有人报名，快来当第一个吧♪" :hint="signupFilter !== 'all' ? '当前筛选条件下暂无记录' : ''" mood="neutral" compact />
          </template>
        </el-table>
      </el-card>
    </template>

    <!-- 报名弹窗 -->
    <el-dialog v-model="signupDialog" title="活动报名" width="480px" append-to-body :close-on-click-modal="false">
      <div v-if="act" class="signup-target">
        <span class="signup-target__label">报名活动</span>
        <strong>{{ act.title }}</strong>
        <span class="signup-target__meta">{{ formatDateTime(act.startTime) }} · {{ act.placeName || '地点待定' }}</span>
      </div>
      <el-form ref="signupFormRef" :model="signupForm" :rules="signupRules" label-position="top">
        <div class="form-grid">
          <el-form-item label="紧急联系人" prop="emergencyName">
            <el-input v-model="signupForm.emergencyName" placeholder="请输入紧急联系人姓名" maxlength="30" />
          </el-form-item>
          <el-form-item label="联系电话" prop="emergencyPhone">
            <el-input v-model="signupForm.emergencyPhone" placeholder="请输入联系电话" maxlength="20" />
          </el-form-item>
          <el-form-item class="span-2" label="健康承诺" prop="healthPromise">
            <el-checkbox v-model="signupForm.healthPromise">本人健康状况良好，自愿参加本次路跑活动</el-checkbox>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="signupDialog = false">取消</el-button>
        <el-button type="primary" :loading="signingUp" @click="doSignup">确认报名</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import {
  Plus, Clock, Timer, Calendar, Location, Money, Flag, Warning, Lock
} from '@element-plus/icons-vue'
import { getActivity, signup, pageSignups } from '@/api/activity'
import { activityStatsDetail } from '@/api/stats'
import { useUserStore } from '@/store/user'
import {
  activityStatus, activityType, signupStatus, formatDateTime, formatMoney
} from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const route = useRoute()
const userStore = useUserStore()
const id = route.params.id
const isManager = computed(() => userStore.isManager)

const loading = ref(true)
const act = ref(null)
const signups = ref([])
const signupForbidden = ref(false)
const nicknameMap = reactive({})
const signupFilter = ref('all')

const signupDialog = ref(false)
const signingUp = ref(false)
const signupFormRef = ref()
const signupForm = reactive({ emergencyName: '', emergencyPhone: '', healthPromise: true })
const validatePromise = (rule, value, callback) => {
  if (!value) return callback(new Error('请确认健康承诺后再报名'))
  callback()
}
const signupRules = {
  emergencyName: [{ required: true, message: '请输入紧急联系人姓名', trigger: 'blur' }],
  emergencyPhone: [
    { required: true, message: '请输入联系电话', trigger: 'blur' },
    { pattern: /^[\d+\-\s]{7,20}$/, message: '请输入正确的联系电话', trigger: 'blur' }
  ],
  healthPromise: [{ required: true, validator: validatePromise, trigger: 'change' }]
}

const percent = computed(() => {
  if (!act.value) return 0
  const q = Number(act.value.quota) || 0
  if (!q) return 0
  return Math.max(0, Math.min(100, Math.round((Number(act.value.enrolledCount) || 0) * 100 / q)))
})
const remaining = computed(() => {
  if (!act.value) return 0
  return Math.max(0, (Number(act.value.quota) || 0) - (Number(act.value.enrolledCount) || 0))
})
const statusTip = computed(() => {
  const s = act.value?.status
  const map = {
    0: '活动当前为草稿状态，尚未提交审核。',
    1: '活动正在等待平台审核，通过后开放报名。',
    2: '报名进行中，名额有限，先到先得。',
    3: '报名已截止，请耐心等待活动开始。',
    4: '活动正在进行中，祝跑友们安全完赛。',
    5: '活动已结束，感谢每一位参与者的奔跑。',
    6: '活动已取消，不再接受报名。',
    7: '活动审核未通过，团长可修改后重新提交。'
  }
  return map[s] || ''
})

const filteredSignups = computed(() => {
  if (signupFilter.value === 'all') return signups.value
  return signups.value.filter((r) => r.status === signupFilter.value)
})
function memberName(row) {
  return nicknameMap[row.userId] || `跑友 #${row.userId}`
}

async function loadAll() {
  loading.value = true
  signupForbidden.value = false
  try {
    act.value = (await getActivity(id)).data
  } catch (e) {
    act.value = null
  }
  try {
    signups.value = (await pageSignups(id, { pageNum: 1, pageSize: 200 })).data.list || []
  } catch (e) {
    signups.value = []
    if (e?.response?.status === 403) signupForbidden.value = true
  }
  if (isManager.value) {
    try {
      const rows = (await activityStatsDetail(id)).data || []
      rows.forEach((r) => { nicknameMap[r.userId] = r.nickname || r.username })
    } catch (e) { /* 昵称增强失败不影响名单 */ }
  }
  loading.value = false
}

function openSignup() {
  Object.assign(signupForm, { emergencyName: '', emergencyPhone: '', healthPromise: true })
  signupDialog.value = true
  signupFormRef.value?.clearValidate?.()
}

async function doSignup() {
  const valid = await signupFormRef.value?.validate().catch(() => false)
  if (!valid) return
  signingUp.value = true
  try {
    await signup(id, { ...signupForm })
    ElMessage.success('报名成功，期待在活动现场见到你♪')
    signupDialog.value = false
    loadAll()
  } catch (e) {
    // 名额已满等错误由拦截器提示，保留弹窗便于修改后重试
  } finally {
    signingUp.value = false
  }
}

onMounted(loadAll)
</script>

<style scoped lang="scss">
.detail-top { display: grid; grid-template-columns: minmax(0, 1.65fr) minmax(280px, 1fr); gap: 16px; align-items: start; }
.info-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.info-cell {
  display: flex; flex-direction: column; gap: 5px;
  padding: 12px 14px;
  border-radius: 12px;
  border: 1px solid var(--elysia-border-soft);
  background: var(--elysia-surface-soft);
  min-width: 0;
}
.info-cell__label { display: flex; align-items: center; gap: 5px; font-size: 12px; color: var(--elysia-text-mute); }
.info-cell__label .el-icon { font-size: 13px; color: #b097b8; }
.info-cell__value { font-size: 13.5px; font-weight: 550; color: var(--elysia-text); line-height: 1.5; word-break: break-word; }
.desc-block { margin-top: 16px; padding-top: 14px; border-top: 1px dashed var(--elysia-border); }
.desc-block__title { font-size: 13px; font-weight: 650; color: var(--elysia-deep); margin-bottom: 6px; }
.desc-block__text { font-size: 13.5px; line-height: 1.8; color: var(--elysia-text-sub); white-space: pre-wrap; }
.desc-block__audit { display: flex; align-items: center; gap: 5px; margin-top: 10px; font-size: 12.5px; color: var(--elysia-danger); }

.quota-card :deep(.el-card__body) { padding-top: 16px; }
.quota-head { display: flex; align-items: flex-end; justify-content: space-between; margin-bottom: 10px; }
.quota-number strong { font-size: 32px; line-height: 1.1; color: var(--elysia-deep); font-variant-numeric: tabular-nums; }
.quota-number span { margin-left: 4px; font-size: 13px; color: var(--elysia-text-mute); }
.quota-meta { display: flex; align-items: center; justify-content: space-between; margin-top: 10px; font-size: 12.5px; color: var(--elysia-text-sub); }
.quota-tip { font-size: 12.5px; line-height: 1.7; color: var(--elysia-text-sub); margin-bottom: 14px; }
.quota-btn { width: 100%; }

.card-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.status-filter { width: 122px; }
.count-badge {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 22px; height: 20px; padding: 0 6px; margin-left: 2px;
  border-radius: 999px; background: var(--elysia-primary-softer); color: var(--elysia-primary);
  font-size: 11px; font-weight: 600;
}

.signup-target {
  display: flex; flex-direction: column; gap: 3px;
  padding: 10px 12px; margin-bottom: 16px;
  border-radius: 10px; background: var(--elysia-primary-softer); border: 1px solid var(--elysia-border-soft);
}
.signup-target__label { font-size: 11px; color: var(--elysia-text-mute); }
.signup-target strong { font-size: 13.5px; color: var(--elysia-deep); }
.signup-target__meta { font-size: 12px; color: var(--elysia-text-sub); }

@media (max-width: 1050px) {
  .detail-top { grid-template-columns: 1fr; }
  .quota-card :deep(.el-card__body) { padding-top: 16px; }
}
@media (max-width: 720px) {
  .info-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 480px) {
  .info-grid { grid-template-columns: 1fr; }
}
</style>
