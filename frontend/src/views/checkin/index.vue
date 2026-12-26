<template>
  <div class="page-shell checkin-page">
    <PageHeader title="签到管理" description="为活动生成签到二维码，查看签到名单并处理补签。">
      <template #badges>
        <el-tag v-if="currentActivity" :type="activityStatus(currentActivity.status).type" size="small">
          <span class="tag-dot"></span>{{ activityStatus(currentActivity.status).text }}
        </el-tag>
      </template>
      <template #actions>
        <el-button v-if="isManager" :icon="Refresh" :disabled="!activityId" @click="loadCheckins">刷新名单</el-button>
      </template>
    </PageHeader>

    <!-- 非管理端：友好说明，不展示不可用的管理操作 -->
    <el-card v-if="!isManager" shadow="never">
      <div class="permission-panel">
        <span class="permission-panel__icon"><el-icon><Lock /></el-icon></span>
        <div class="permission-panel__title">签到管理台面向团长与管理员</div>
        <div class="permission-panel__desc">跑友报名后，可在活动开始前后使用团长展示的签到二维码扫码签到。如需查看自己的签到状态，可前往活动详情页。</div>
        <el-button type="primary" plain @click="$router.push('/activity')">去活动列表</el-button>
      </div>
    </el-card>

    <template v-else>
      <!-- 签到码 -->
      <el-card shadow="never" class="code-card">
        <template #header>
          <div class="card-head">
            <div>
              <div class="section-title">签到码</div>
              <div class="section-sub">选择活动后生成二维码，跑友扫码即可签到</div>
            </div>
            <el-tag v-if="currentActivity" size="small" type="info">#{{ currentActivity.id }} {{ currentActivity.title }}</el-tag>
          </div>
        </template>

        <div class="code-layout">
          <div class="code-form">
            <div class="field-group">
              <label class="field-label" for="checkin-activity">选择活动 <span class="required">*</span></label>
              <el-select
                id="checkin-activity"
                v-model="activityId"
                filterable
                placeholder="请选择要签到的活动"
                class="field-control"
                @change="onActivityChange"
              >
                <el-option v-for="a in activities" :key="a.id" :label="`#${a.id} ${a.title}`" :value="a.id">
                  <div class="activity-option">
                    <span class="activity-option__title">{{ a.title }}</span>
                    <span class="activity-option__meta">#{{ a.id }} · {{ formatDateTime(a.startTime) }} · {{ activityStatus(a.status).text }}</span>
                  </div>
                </el-option>
              </el-select>
              <p v-if="currentActivity" class="helper-text">
                {{ formatDateTime(currentActivity.startTime) }} 开始
                <template v-if="currentActivity.placeName"> · {{ currentActivity.placeName }}</template>
              </p>
            </div>

            <div class="field-group">
              <label class="field-label" for="checkin-code">自定义签到码 <span class="field-optional">选填</span></label>
              <el-input
                id="checkin-code"
                v-model="customCode"
                placeholder="≤15 个字符，留空由系统自动生成"
                maxlength="15"
                clearable
                class="field-control"
              />
              <p class="helper-text">自定义或由系统随机生成 8 位短码，同活动内签到码不可重复。</p>
            </div>

            <div class="code-form__actions">
              <el-button type="primary" :icon="Key" :disabled="!activityId" :loading="generating" @click="doGenerate">生成签到码</el-button>
              <span v-if="code" class="code-ready"><el-icon><CircleCheckFilled /></el-icon>签到码已生成</span>
            </div>
          </div>

          <div class="qr-panel">
            <template v-if="code">
              <div class="qr-wrap">
                <div class="qr-box">
                  <canvas ref="qrCanvas"></canvas>
                </div>
                <div class="qr-meta">
                  <span class="qr-label">签到码</span>
                  <span class="code-text">{{ code }}</span>
                  <span class="code-tip">请在大屏展示该二维码，跑友扫码即可签到 ♪</span>
                  <span class="code-tip sub">有效期至 {{ expireTime || '—' }}</span>
                  <el-button link type="primary" :icon="CopyDocument" @click="copyCode">复制签到码</el-button>
                </div>
              </div>
            </template>
            <div v-else class="qr-placeholder">
              <span class="qr-placeholder__icon"><el-icon><Grid /></el-icon></span>
              <p class="qr-placeholder__title">签到二维码将在这里显示</p>
              <p class="qr-placeholder__desc">选择活动并生成签到码后，在大屏展示二维码供跑友扫码</p>
            </div>
          </div>
        </div>
      </el-card>

      <!-- 签到名单 -->
      <el-card shadow="never">
        <template #header>
          <div class="card-head">
            <div>
              <div class="section-title">
                签到名单
                <span v-if="activityId" class="count-badge">{{ list.length }}</span>
              </div>
              <div v-if="activityId" class="section-sub">
                正常 {{ normalCount }} 人 · 迟到 {{ lateCount }} 人 · 补签 {{ supplementCount }} 人
              </div>
              <div v-else class="section-sub">选择活动后查看该活动的签到记录</div>
            </div>
            <div class="card-head__actions">
              <el-select v-if="list.length" v-model="statusFilter" size="small" class="status-filter" aria-label="筛选签到记录">
                <el-option label="全部记录" value="all" />
                <el-option label="正常签到" value="normal" />
                <el-option label="迟到签到" value="late" />
                <el-option label="扫码签到" value="scan" />
                <el-option label="补签记录" value="supplement" />
              </el-select>
              <el-button type="warning" plain :icon="Plus" :disabled="!activityId" @click="openSupplement">补签</el-button>
            </div>
          </div>
        </template>

        <el-table :data="filteredList" v-loading="loading">
          <el-table-column label="跑友" min-width="190">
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
          <el-table-column label="签到时间" min-width="172">
            <template #default="{ row }">{{ formatDateTime(row.checkinTime, true) }}</template>
          </el-table-column>
          <el-table-column label="签到状态" width="118">
            <template #default="{ row }">
              <el-tag :type="checkinStatus(row.status).type" size="small">
                <span class="tag-dot"></span>{{ checkinStatus(row.status).text }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="签到来源" width="112">
            <template #default="{ row }">
              <el-tag :type="row.source === 1 ? 'primary' : 'info'" size="small">
                {{ row.source === 1 ? '扫码签到' : '补签登记' }}
              </el-tag>
            </template>
          </el-table-column>
          <el-table-column label="备注" min-width="150">
            <template #default="{ row }">{{ row.remark || '—' }}</template>
          </el-table-column>
          <template #empty>
            <ElysiaEmpty
              :text="activityId ? (statusFilter !== 'all' ? '当前筛选条件下暂无签到记录' : '还没有人签到') : '先选择活动，查看签到名单'"
              :hint="activityId ? (statusFilter !== 'all' ? '换一个筛选条件试试' : '生成签到码，邀请跑友来签到吧~') : '在上方选择活动并生成签到码'"
              mood="neutral"
              compact
            />
          </template>
        </el-table>
      </el-card>
    </template>

    <!-- 补签弹窗 -->
    <el-dialog v-model="supplementDialog" title="补签登记" width="460px" append-to-body :close-on-click-modal="false">
      <div v-if="currentActivity" class="supplement-target">
        <span class="supplement-target__label">补签活动</span>
        <strong>{{ currentActivity.title }}</strong>
        <span class="supplement-target__meta">{{ formatDateTime(currentActivity.startTime) }}</span>
      </div>
      <el-form ref="supplementFormRef" :model="supplementForm" :rules="supplementRules" label-position="top">
        <el-form-item label="跑友用户 ID" prop="userId">
          <el-input v-model="supplementForm.userId" placeholder="请输入需要补签的用户 ID" maxlength="12" />
        </el-form-item>
        <el-form-item label="补签理由" prop="remark">
          <el-input v-model="supplementForm.remark" type="textarea" :rows="3" maxlength="100" show-word-limit placeholder="请填写补签原因，方便后续复核" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="supplementDialog = false">取消</el-button>
        <el-button type="primary" :loading="supplementing" @click="doSupplement">确认补签</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue'
import { ElMessage } from 'element-plus'
import {
  Key, Plus, CopyDocument, Refresh, Lock, Grid, CircleCheckFilled
} from '@element-plus/icons-vue'
import QRCode from 'qrcode'
import { pageActivities } from '@/api/activity'
import { generateCheckinCode, pageCheckins, supplement } from '@/api/checkin'
import { memberStats } from '@/api/stats'
import { useUserStore } from '@/store/user'
import {
  activityStatus, checkinStatus, formatDateTime, roleLabel
} from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const isManager = computed(() => userStore.isManager)

const loading = ref(false)
const generating = ref(false)
const activities = ref([])
const activityId = ref(null)
const customCode = ref('')
const code = ref('')
const expireTime = ref('')
const qrCanvas = ref(null)
const list = ref([])
const statusFilter = ref('all')
const memberNames = reactive({})

const supplementDialog = ref(false)
const supplementing = ref(false)
const supplementFormRef = ref()
const supplementForm = reactive({ userId: '', remark: '' })
const supplementRules = {
  userId: [
    { required: true, message: '请输入跑友用户 ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '用户 ID 应为数字', trigger: 'blur' }
  ],
  remark: [{ required: true, message: '请填写补签理由', trigger: 'blur' }]
}

const currentActivity = computed(() => activities.value.find((a) => a.id === activityId.value) || null)
const normalCount = computed(() => list.value.filter((r) => r.status === 1).length)
const lateCount = computed(() => list.value.filter((r) => r.status === 2).length)
const supplementCount = computed(() => list.value.filter((r) => r.source === 2).length)
const filteredList = computed(() => {
  const f = statusFilter.value
  if (f === 'all') return list.value
  if (f === 'normal') return list.value.filter((r) => r.status === 1)
  if (f === 'late') return list.value.filter((r) => r.status === 2)
  if (f === 'scan') return list.value.filter((r) => r.source === 1)
  if (f === 'supplement') return list.value.filter((r) => r.source === 2)
  return list.value
})

function memberName(row) {
  return memberNames[row.userId] || `跑友 #${row.userId}`
}

async function loadActivities() {
  try {
    const cid = userStore.currentClubId || undefined
    const res = await pageActivities({ pageNum: 1, pageSize: 200, clubId: cid })
    activities.value = res.data?.list || []
  } catch (e) {
    activities.value = []
  }
}

async function loadNames(clubId) {
  if (!clubId || !isManager.value) return
  try {
    const rows = (await memberStats(clubId)).data || []
    rows.forEach((r) => { memberNames[r.userId] = r.nickname || r.username })
  } catch (e) { /* 昵称展示增强，失败不阻塞 */ }
}

async function loadCheckins() {
  if (!activityId.value) { list.value = []; return }
  loading.value = true
  try {
    const res = await pageCheckins(activityId.value, { pageNum: 1, pageSize: 200 })
    list.value = res.data?.list || []
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

async function onActivityChange(val) {
  code.value = ''
  expireTime.value = ''
  statusFilter.value = 'all'
  const act = activities.value.find((a) => a.id === val)
  if (act) loadNames(act.clubId)
  await loadCheckins()
}

async function doGenerate() {
  if (!activityId.value) return
  generating.value = true
  try {
    const res = await generateCheckinCode(activityId.value, customCode.value.trim() || undefined)
    code.value = res.data?.code || res.data
    expireTime.value = res.data?.expireTime || ''
    ElMessage.success('签到码已生成')
    await nextTick()
    if (qrCanvas.value) {
      await QRCode.toCanvas(qrCanvas.value, code.value, { width: 210, margin: 1 })
    }
  } catch (e) {
    // 错误提示由拦截器统一给出
  } finally {
    generating.value = false
  }
}

async function copyCode() {
  try {
    await navigator.clipboard.writeText(code.value)
    ElMessage.success('已复制到剪贴板')
  } catch (e) {
    ElMessage.info(code.value)
  }
}

function openSupplement() {
  supplementForm.userId = ''
  supplementForm.remark = ''
  supplementDialog.value = true
  supplementFormRef.value?.clearValidate?.()
}

async function doSupplement() {
  const valid = await supplementFormRef.value?.validate().catch(() => false)
  if (!valid) return
  supplementing.value = true
  try {
    await supplement(activityId.value, { userId: supplementForm.userId, remark: supplementForm.remark })
    ElMessage.success('补签成功')
    supplementDialog.value = false
    loadCheckins()
  } catch (e) {
    // 错误提示由拦截器统一给出
  } finally {
    supplementing.value = false
  }
}

watch(() => userStore.clubVersion, async () => {
  activityId.value = null
  list.value = []
  code.value = ''
  await loadActivities()
})

onMounted(loadActivities)
</script>

<style scoped lang="scss">
.card-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.card-head__actions { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; }
.status-filter { width: 124px; }

.code-card :deep(.el-card__body) { padding-top: 18px; }
.code-layout { display: grid; grid-template-columns: minmax(0, 1fr) minmax(340px, 1fr); gap: 22px; align-items: stretch; }
.code-form { display: flex; flex-direction: column; gap: 14px; min-width: 0; }
.field-group { display: flex; flex-direction: column; gap: 6px; }
.field-label { font-size: 13px; font-weight: 550; color: #594964; }
.required { color: var(--elysia-danger); margin-left: 2px; }
.field-optional { color: var(--elysia-text-mute); font-weight: 400; font-size: 12px; margin-left: 3px; }
.field-control { width: 100%; }
.code-form__actions { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; margin-top: 2px; }
.code-ready { display: inline-flex; align-items: center; gap: 4px; color: var(--elysia-success); font-size: 12px; }

.qr-panel {
  display: flex; align-items: center; justify-content: center;
  min-height: 230px; padding: 16px;
  border-radius: 14px;
  border: 1px solid var(--elysia-border-soft);
  background: linear-gradient(135deg, #fdf9fc 0%, #f9f4fb 100%);
}
.qr-wrap { display: flex; gap: 20px; align-items: center; flex-wrap: wrap; justify-content: center; }
.qr-box {
  padding: 10px; background: #fff; border-radius: 14px;
  border: 1px solid var(--elysia-border);
  box-shadow: 0 8px 20px rgba(120, 84, 130, 0.1);
  line-height: 0;
}
.qr-meta { display: flex; flex-direction: column; gap: 6px; align-items: flex-start; }
.qr-label { font-size: 11px; color: var(--elysia-text-mute); letter-spacing: 1px; }
.code-text { font-size: 25px; font-weight: 750; letter-spacing: 3px; color: var(--elysia-deep); line-height: 1.4; word-break: break-all; }
.code-tip { font-size: 12.5px; color: var(--elysia-text-sub); line-height: 1.6; }
.code-tip.sub { font-size: 12px; color: var(--elysia-text-mute); }
.qr-placeholder { display: flex; flex-direction: column; align-items: center; text-align: center; gap: 6px; padding: 8px 12px; }
.qr-placeholder__icon {
  width: 46px; height: 46px; border-radius: 14px;
  display: inline-flex; align-items: center; justify-content: center;
  background: #f2e6f2; color: var(--elysia-primary); font-size: 22px; margin-bottom: 2px;
}
.qr-placeholder__title { font-size: 13.5px; font-weight: 600; color: var(--elysia-text-sub); }
.qr-placeholder__desc { font-size: 12px; color: var(--elysia-text-mute); line-height: 1.6; max-width: 280px; }

.activity-option { display: flex; flex-direction: column; line-height: 1.35; padding: 2px 0; }
.activity-option__title { font-size: 13.5px; color: var(--elysia-text); }
.activity-option__meta { font-size: 11.5px; color: var(--elysia-text-mute); margin-top: 2px; }

.count-badge {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 22px; height: 20px; padding: 0 6px; margin-left: 2px;
  border-radius: 999px; background: var(--elysia-primary-softer); color: var(--elysia-primary);
  font-size: 11px; font-weight: 600;
}

.supplement-target {
  display: flex; flex-direction: column; gap: 2px;
  padding: 10px 12px; margin-bottom: 16px;
  border-radius: 10px; background: var(--elysia-primary-softer); border: 1px solid var(--elysia-border-soft);
}
.supplement-target__label { font-size: 11px; color: var(--elysia-text-mute); }
.supplement-target strong { font-size: 13.5px; color: var(--elysia-deep); }
.supplement-target__meta { font-size: 12px; color: var(--elysia-text-sub); }

@media (max-width: 1050px) {
  .code-layout { grid-template-columns: 1fr; }
  .qr-panel { min-height: 200px; }
}
@media (max-width: 520px) {
  .qr-wrap { gap: 14px; }
  .qr-meta { align-items: center; text-align: center; }
  .code-text { font-size: 22px; }
}
</style>
