<template>
  <div class="page-shell point-page">
    <PageHeader title="积分激励" description="参与活动与签到自动获得积分，团长可维护积分规则并手动调整成员积分。" />

    <el-card shadow="never" class="tabs-card">
      <el-tabs v-model="tab">
        <!-- 我的积分 -->
        <el-tab-pane label="我的积分" name="mine">
          <div class="balance-panel">
            <div class="balance-main">
              <span class="balance-label">当前可用积分</span>
              <span class="balance-value">{{ balance }}<small>分</small></span>
              <span class="balance-hint">报名成功、签到成功等行为会自动发放积分</span>
            </div>
            <div class="balance-side">
              <span class="balance-side__label">累计获得</span>
              <span class="balance-side__value">{{ totalPoint }}<small>分</small></span>
            </div>
            <img :src="elysiaMark" class="balance-mark" alt="" aria-hidden="true" />
          </div>

          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <span class="section-title logs-title">积分明细</span>
              <el-select v-if="myLogs.length" v-model="logFilter" size="small" class="biz-filter" aria-label="筛选积分明细类型">
                <el-option label="全部类型" value="" />
                <el-option label="报名奖励" value="SIGNUP" />
                <el-option label="签到奖励" value="CHECKIN" />
                <el-option label="连续签到" value="STREAK" />
                <el-option label="手动调整" value="MANUAL" />
              </el-select>
            </div>
            <div class="toolbar__right">
              <el-button :icon="Refresh" size="small" @click="loadMine">刷新</el-button>
              <span class="result-count">共 {{ filteredLogs.length }} 条记录</span>
            </div>
          </div>

          <el-table :data="filteredLogs" v-loading="myLogsLoading">
            <el-table-column label="时间" min-width="152">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="积分变动" width="112">
              <template #default="{ row }">
                <span class="point-delta" :class="row.changeValue >= 0 ? 'is-plus' : 'is-minus'">
                  {{ row.changeValue >= 0 ? '＋' : '－' }}{{ Math.abs(row.changeValue ?? 0) }}
                </span>
              </template>
            </el-table-column>
            <el-table-column label="变动后余额" width="112" align="right" header-align="right">
              <template #default="{ row }"><span class="amount-col">{{ row.balanceAfter ?? '—' }}</span></template>
            </el-table-column>
            <el-table-column label="类型" width="122">
              <template #default="{ row }">
                <el-tag type="info" size="small">{{ pointBizLabel(row.bizType) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="来源" width="112">
              <template #default="{ row }">{{ pointSourceLabel(row.source) }}</template>
            </el-table-column>
            <el-table-column label="说明" min-width="160">
              <template #default="{ row }">{{ row.remark || '—' }}</template>
            </el-table-column>
            <template #empty>
              <ElysiaEmpty
                :text="logFilter ? '该类型下暂无积分记录' : '暂无积分记录，多参加活动攒积分吧♪'"
                :hint="logFilter ? '切换其他类型看看' : '报名成功 +2 分，签到成功 +5 分'"
                mood="tea"
                compact
              />
            </template>
          </el-table>
        </el-tab-pane>

        <!-- 规则与排行 -->
        <el-tab-pane label="规则与排行" name="club">
          <el-card shadow="never" class="inner-card rules-card">
            <template #header>
              <div class="card-head">
                <div>
                  <div class="section-title">积分规则</div>
                  <div class="section-sub">系统按规则自动发放积分；规则可按跑团需要调整</div>
                </div>
                <el-button v-if="isManager" type="primary" :icon="Plus" @click="openRuleCreate">新增规则</el-button>
              </div>
            </template>
            <el-table :data="rules" v-loading="rulesLoading">
              <el-table-column label="规则" min-width="170">
                <template #default="{ row }">
                  <div class="rule-name">
                    <el-tag :type="ruleCodeType(row.ruleCode)" size="small">{{ ruleCodeLabel(row.ruleCode) }}</el-tag>
                    <span class="rule-name__text">{{ row.ruleName }}</span>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="分值" width="90">
                <template #default="{ row }">
                  <span class="point-delta" :class="row.points >= 0 ? 'is-plus' : 'is-minus'">
                    {{ row.points >= 0 ? '＋' : '－' }}{{ Math.abs(row.points ?? 0) }}
                  </span>
                </template>
              </el-table-column>
              <el-table-column label="每日上限" width="108">
                <template #default="{ row }">{{ row.dailyLimit ?? '不限' }}</template>
              </el-table-column>
              <el-table-column label="单次上限" width="108">
                <template #default="{ row }">{{ row.singleLimit ?? '不限' }}</template>
              </el-table-column>
              <el-table-column label="生效时间" min-width="140">
                <template #default="{ row }">{{ formatDateTime(row.effectTime) }}</template>
              </el-table-column>
              <el-table-column v-if="isManager" label="操作" width="86" fixed="right">
                <template #default="{ row }">
                  <el-button link type="primary" size="small" @click="openRuleEdit(row)">编辑</el-button>
                </template>
              </el-table-column>
              <template #empty>
                <ElysiaEmpty
                  text="暂无积分规则"
                  :hint="isManager ? '点击「新增规则」配置报名、签到等积分规则' : '团长配置后会显示在这里'"
                  mood="neutral"
                  compact
                />
              </template>
            </el-table>
          </el-card>

          <el-card shadow="never" class="inner-card ranking-card">
            <template #header>
              <div class="card-head">
                <div>
                  <div class="section-title">积分排行榜</div>
                  <div class="section-sub">按当前可用积分从高到低排序</div>
                </div>
                <el-button v-if="isManager" type="warning" plain :icon="Edit" @click="openAdjust">手动加减分</el-button>
              </div>
            </template>
            <el-table :data="rankingList" v-loading="rankingLoading">
              <el-table-column label="排名" width="84">
                <template #default="{ row, $index }">
                  <span class="rank-badge" :class="`rank-badge--${rankClass(row.rank ?? $index + 1)}`">{{ row.rank ?? $index + 1 }}</span>
                </template>
              </el-table-column>
              <el-table-column label="成员" min-width="200">
                <template #default="{ row }">
                  <div class="person-cell">
                    <span class="avatar-badge">{{ (row.nickname || '跑').charAt(0) }}</span>
                    <div>
                      <div class="person-cell__name">{{ row.nickname || `跑友 #${row.userId}` }}</div>
                      <div class="person-cell__sub">用户 ID：{{ row.userId }}</div>
                    </div>
                  </div>
                </template>
              </el-table-column>
              <el-table-column label="当前可用积分" width="140" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col rank-points">{{ row.balance ?? 0 }}</span></template>
              </el-table-column>
              <el-table-column label="累计获得" width="120" align="right" header-align="right">
                <template #default="{ row }"><span class="amount-col is-muted">{{ row.totalPoint ?? 0 }}</span></template>
              </el-table-column>
              <template #empty><ElysiaEmpty text="暂无排行数据" hint="成员获得积分后会出现在排行榜中" mood="neutral" compact /></template>
            </el-table>
          </el-card>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 新增 / 编辑规则 -->
    <el-dialog v-model="ruleDialog" :title="editingRuleId ? '编辑积分规则' : '新增积分规则'" width="540px" append-to-body :close-on-click-modal="false">
      <el-form ref="ruleFormRef" :model="ruleForm" :rules="ruleRules" label-position="top">
        <div class="form-section-title">规则信息</div>
        <div class="form-grid">
          <el-form-item label="规则类型" prop="ruleCode">
            <el-select v-model="ruleForm.ruleCode" style="width: 100%">
              <el-option label="报名奖励（SIGNUP）" value="SIGNUP" />
              <el-option label="签到奖励（CHECKIN）" value="CHECKIN" />
              <el-option label="连续签到（STREAK）" value="STREAK" />
              <el-option label="手动调整（MANUAL）" value="MANUAL" />
            </el-select>
          </el-form-item>
          <el-form-item label="规则名称" prop="ruleName">
            <el-input v-model="ruleForm.ruleName" placeholder="例如：报名成功奖励" maxlength="40" />
          </el-form-item>
          <el-form-item label="积分分值" prop="points">
            <el-input-number v-model="ruleForm.points" :min="-1000" :max="1000" :step="1" />
          </el-form-item>
          <el-form-item label="每日上限（次）" prop="dailyLimit">
            <el-input-number v-model="ruleForm.dailyLimit" :min="0" :step="1" placeholder="不限" />
          </el-form-item>
          <el-form-item label="单次上限（分）" prop="singleLimit">
            <el-input-number v-model="ruleForm.singleLimit" :min="0" :step="1" placeholder="不限" />
          </el-form-item>
        </div>
        <p class="helper-text">{{ ruleHint }}</p>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialog = false">取消</el-button>
        <el-button type="primary" :loading="ruleSubmitting" @click="doSaveRule">{{ editingRuleId ? '保存修改' : '创建规则' }}</el-button>
      </template>
    </el-dialog>

    <!-- 手动加减分 -->
    <el-dialog v-model="adjustDialog" title="手动加减分" width="480px" append-to-body :close-on-click-modal="false">
      <el-form ref="adjustFormRef" :model="adjustForm" :rules="adjustRules" label-position="top">
        <el-form-item label="跑友用户 ID" prop="userId">
          <el-input v-model="adjustForm.userId" placeholder="请输入用户 ID" maxlength="12" />
        </el-form-item>
        <el-form-item label="调整分值" prop="changeValue">
          <el-input-number v-model="adjustForm.changeValue" :min="-50" :max="50" :step="1" />
        </el-form-item>
        <el-form-item label="调整理由" prop="remark">
          <el-input v-model="adjustForm.remark" type="textarea" :rows="3" maxlength="120" show-word-limit placeholder="请说明调整原因，便于成员理解与后续查询" />
        </el-form-item>
        <p class="helper-text">正数为加分，负数为扣分；单次调整绝对值不超过 50 分，扣分后余额不能为负。</p>
      </el-form>
      <template #footer>
        <el-button @click="adjustDialog = false">取消</el-button>
        <el-button type="primary" :loading="adjustSubmitting" @click="doAdjust">确认调整</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Edit, Refresh } from '@element-plus/icons-vue'
import {
  myPoints, myPointLogs, listPointRules, createPointRule, updatePointRule, ranking, adjustPoint
} from '@/api/point'
import { useUserStore } from '@/store/user'
import {
  formatDateTime, pointBizLabel, pointSourceLabel
} from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'
import elysiaMark from '@/assets/elysia/elysia-mark.png'

const userStore = useUserStore()
const isManager = computed(() => userStore.isManager)
const tab = ref('mine')

const balance = ref(0)
const totalPoint = ref(0)
const myLogs = ref([])
const myLogsLoading = ref(false)
const logFilter = ref('')
const filteredLogs = computed(() => {
  if (!logFilter.value) return myLogs.value
  return myLogs.value.filter((l) => l.bizType === logFilter.value)
})

const rules = ref([])
const rulesLoading = ref(false)
const rankingList = ref([])
const rankingLoading = ref(false)

const RULE_CODES = {
  SIGNUP: '报名奖励',
  CHECKIN: '签到奖励',
  STREAK: '连续签到',
  MANUAL: '手动调整'
}
function ruleCodeLabel(code) { return RULE_CODES[code] || code || '规则' }
function ruleCodeType(code) {
  return code === 'SIGNUP' ? 'primary' : code === 'CHECKIN' ? 'success' : code === 'STREAK' ? 'warning' : 'info'
}
function rankClass(rank) { return rank === 1 ? 'gold' : rank === 2 ? 'silver' : rank === 3 ? 'bronze' : 'normal' }

const ruleDialog = ref(false)
const ruleFormRef = ref()
const ruleSubmitting = ref(false)
const editingRuleId = ref(null)
const ruleForm = reactive({ ruleCode: 'SIGNUP', ruleName: '', points: 2, dailyLimit: null, singleLimit: null })
const ruleRules = {
  ruleCode: [{ required: true, message: '请选择规则类型', trigger: 'change' }],
  ruleName: [{ required: true, message: '请输入规则名称', trigger: 'blur' }],
  points: [{ required: true, message: '请输入积分分值', trigger: 'change' }]
}
const ruleHint = computed(() => {
  const map = {
    SIGNUP: '报名成功时自动发放，同一报名记录只会发放一次。',
    CHECKIN: '签到成功时自动发放，补签按规则另行计算。',
    STREAK: '用于连续参与活动的奖励配置。',
    MANUAL: '团长手动加减分时参考的分值配置。'
  }
  return map[ruleForm.ruleCode] || ''
})

const adjustDialog = ref(false)
const adjustFormRef = ref()
const adjustSubmitting = ref(false)
const adjustForm = reactive({ userId: '', changeValue: 0, remark: '' })
const adjustRules = {
  userId: [
    { required: true, message: '请输入用户 ID', trigger: 'blur' },
    { pattern: /^\d+$/, message: '用户 ID 应为数字', trigger: 'blur' }
  ],
  changeValue: [
    { required: true, message: '请输入调整分值', trigger: 'change' },
    {
      validator: (rule, value, callback) => {
        if (!value) return callback(new Error('调整分值不能为 0'))
        if (Math.abs(Number(value)) > 50) return callback(new Error('单次调整不能超过 50 分'))
        callback()
      },
      trigger: 'change'
    }
  ],
  remark: [{ required: true, message: '请填写调整理由', trigger: 'blur' }]
}

async function loadMine() {
  myLogsLoading.value = true
  try {
    const [p, logs] = await Promise.all([
      myPoints(),
      myPointLogs({ pageNum: 1, pageSize: 100 })
    ])
    balance.value = p.data?.balance ?? 0
    totalPoint.value = p.data?.totalPoint ?? 0
    myLogs.value = logs.data?.list || []
  } catch (e) {
    myLogs.value = []
  } finally {
    myLogsLoading.value = false
  }
}

async function loadClub() {
  const clubId = userStore.currentClubId
  if (!clubId) { rules.value = []; rankingList.value = []; return }
  rulesLoading.value = true
  rankingLoading.value = true
  try {
    const [r, rank] = await Promise.all([
      listPointRules(clubId),
      ranking(clubId, { topN: 20 })
    ])
    rules.value = r.data || []
    rankingList.value = rank.data || []
  } catch (e) {
    rules.value = []
    rankingList.value = []
  } finally {
    rulesLoading.value = false
    rankingLoading.value = false
  }
}

function openRuleCreate() {
  editingRuleId.value = null
  Object.assign(ruleForm, { ruleCode: 'SIGNUP', ruleName: '', points: 2, dailyLimit: null, singleLimit: null })
  ruleDialog.value = true
  ruleFormRef.value?.clearValidate?.()
}
function openRuleEdit(row) {
  editingRuleId.value = row.id
  Object.assign(ruleForm, {
    ruleCode: row.ruleCode || 'SIGNUP',
    ruleName: row.ruleName || '',
    points: row.points ?? 0,
    dailyLimit: row.dailyLimit ?? null,
    singleLimit: row.singleLimit ?? null
  })
  ruleDialog.value = true
  ruleFormRef.value?.clearValidate?.()
}
async function doSaveRule() {
  const valid = await ruleFormRef.value?.validate().catch(() => false)
  if (!valid) return
  const clubId = userStore.currentClubId
  if (!clubId) { ElMessage.warning('请先选择当前跑团'); return }
  ruleSubmitting.value = true
  try {
    const payload = {
      ruleCode: ruleForm.ruleCode,
      ruleName: ruleForm.ruleName,
      points: ruleForm.points,
      dailyLimit: ruleForm.dailyLimit ?? null,
      singleLimit: ruleForm.singleLimit ?? null
    }
    if (editingRuleId.value) {
      await updatePointRule(editingRuleId.value, payload)
      ElMessage.success('规则已更新')
    } else {
      await createPointRule(clubId, payload)
      ElMessage.success('规则已创建')
    }
    ruleDialog.value = false
    loadClub()
  } catch (e) { /* 拦截器已提示 */ } finally { ruleSubmitting.value = false }
}

function openAdjust() {
  Object.assign(adjustForm, { userId: '', changeValue: 0, remark: '' })
  adjustDialog.value = true
  adjustFormRef.value?.clearValidate?.()
}
async function doAdjust() {
  const valid = await adjustFormRef.value?.validate().catch(() => false)
  if (!valid) return
  const clubId = userStore.currentClubId
  if (!clubId) { ElMessage.warning('请先选择当前跑团'); return }
  adjustSubmitting.value = true
  try {
    await adjustPoint(clubId, {
      userId: adjustForm.userId,
      changeValue: adjustForm.changeValue,
      remark: adjustForm.remark
    })
    ElMessage.success('积分已调整')
    adjustDialog.value = false
    loadClub()
    loadMine()
  } catch (e) { /* 拦截器已提示 */ } finally { adjustSubmitting.value = false }
}

watch(() => userStore.clubVersion, () => {
  loadClub()
  loadMine()
})

onMounted(() => {
  loadMine()
  loadClub()
})
</script>

<style scoped lang="scss">
.tabs-card :deep(.el-tabs__header) { margin-bottom: 16px; }

.balance-panel {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 18px;
  padding: 22px 26px;
  border-radius: var(--elysia-radius-lg);
  border: 1px solid #eedfeb;
  background:
    radial-gradient(circle at 86% 30%, rgba(243, 213, 230, 0.55) 0%, transparent 46%),
    linear-gradient(120deg, #fff 0%, #fcf6fb 100%);
  overflow: hidden;
  margin-bottom: 4px;
}
.balance-main { display: flex; flex-direction: column; gap: 4px; position: relative; z-index: 1; }
.balance-label { font-size: 12.5px; color: var(--elysia-text-sub); }
.balance-value { font-size: 42px; font-weight: 750; color: var(--elysia-deep); line-height: 1.15; font-variant-numeric: tabular-nums; }
.balance-value small { font-size: 14px; color: var(--elysia-text-mute); font-weight: 500; margin-left: 4px; }
.balance-hint { font-size: 12px; color: var(--elysia-text-mute); }
.balance-side { display: flex; flex-direction: column; align-items: flex-end; gap: 3px; padding-right: 86px; position: relative; z-index: 1; }
.balance-side__label { font-size: 12px; color: var(--elysia-text-mute); }
.balance-side__value { font-size: 24px; font-weight: 700; color: var(--elysia-primary); font-variant-numeric: tabular-nums; }
.balance-side__value small { font-size: 12px; font-weight: 500; margin-left: 2px; }
.balance-mark { position: absolute; right: 24px; top: 50%; transform: translateY(-50%); width: 60px; height: 52px; object-fit: contain; opacity: 0.68; }

.list-toolbar { margin-top: 16px; margin-bottom: 12px; }
.logs-title { font-size: 15px; }
.biz-filter { width: 132px; }
.result-count { font-size: 12px; color: var(--elysia-text-mute); white-space: nowrap; margin-left: 4px; }
.point-delta { display: inline-flex; align-items: center; justify-content: center; min-width: 52px; padding: 2px 8px; border-radius: 999px; font-weight: 650; font-variant-numeric: tabular-nums; font-size: 13px; }
.point-delta.is-plus { color: var(--elysia-success); background: var(--el-color-success-light-9); }
.point-delta.is-minus { color: var(--elysia-danger); background: var(--el-color-danger-light-9); }

.inner-card + .inner-card { margin-top: 16px; }
.card-head { display: flex; align-items: center; justify-content: space-between; gap: 12px; flex-wrap: wrap; }
.rule-name { display: flex; align-items: center; gap: 7px; flex-wrap: wrap; }
.rule-name__text { font-weight: 550; color: var(--elysia-text); }

.rank-badge {
  display: inline-flex; align-items: center; justify-content: center;
  width: 28px; height: 28px; border-radius: 9px;
  background: #f5eff7; color: var(--elysia-text-sub);
  font-size: 12.5px; font-weight: 700; font-variant-numeric: tabular-nums;
}
.rank-badge--gold { background: #fbefcb; color: #9a7020; }
.rank-badge--silver { background: #eef0f4; color: #68717f; }
.rank-badge--bronze { background: #f6e7dc; color: #96603a; }
.rank-points { color: var(--elysia-primary); font-size: 15px; }

@media (max-width: 720px) {
  .balance-panel { padding: 18px; flex-wrap: wrap; }
  .balance-side { align-items: flex-start; padding-right: 0; }
  .balance-mark { width: 48px; height: 42px; right: 14px; opacity: 0.45; }
}
@media (max-width: 480px) {
  .balance-value { font-size: 36px; }
  .biz-filter { width: 118px; }
}
</style>
