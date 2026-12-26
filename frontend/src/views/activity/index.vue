<template>
  <div class="page-shell activity-page">
    <PageHeader title="活动管理" description="发布、审核并跟进每一场跑团活动，及时掌握报名进度。">
      <template #actions>
        <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreate">发布活动</el-button>
      </template>
    </PageHeader>

    <el-card shadow="never">
      <div class="toolbar">
        <div class="toolbar__left">
          <el-input
            v-model="query.keyword"
            placeholder="搜索活动名称"
            clearable
            class="filter-input"
            :prefix-icon="Search"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
          <el-select v-model="query.status" placeholder="全部状态" clearable class="filter-select" @change="handleSearch">
            <el-option label="全部状态" value="" />
            <el-option v-for="(item, key) in statusOptions" :key="key" :label="item.text" :value="Number(key)" />
          </el-select>
          <el-select
            v-if="clubs.length > 1"
            v-model="query.clubId"
            placeholder="全部跑团"
            class="filter-select"
            @change="handleSearch"
          >
            <el-option label="全部跑团" value="" />
            <el-option v-for="c in clubs" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </div>
        <div class="toolbar__right">
          <el-button :icon="Refresh" @click="loadData">刷新列表</el-button>
          <span class="result-count">共 {{ total }} 场活动</span>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" row-key="id">
        <el-table-column label="活动" min-width="220">
          <template #default="{ row }">
            <div class="activity-cell">
              <span class="activity-title">{{ row.title }}</span>
              <div class="activity-subline">
                <el-tag size="small" effect="plain">{{ activityType(row.typeCode) }}</el-tag>
                <span class="cell-sub">{{ clubName(row.clubId) }}</span>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="开始时间" min-width="158">
          <template #default="{ row }">
            <div>{{ formatDateTime(row.startTime) }}</div>
            <div class="cell-sub">报名截止 {{ formatDateTime(row.signDeadline) }}</div>
          </template>
        </el-table-column>
        <el-table-column label="集合地点" min-width="130">
          <template #default="{ row }"><span class="ellipsis-text" :title="row.placeName">{{ row.placeName || '—' }}</span></template>
        </el-table-column>
        <el-table-column label="名额进度" width="124">
          <template #default="{ row }">
            <div class="progress-cell">
              <el-progress :percentage="quotaPercent(row)" :show-text="false" :stroke-width="6" />
              <span class="progress-cell__text">{{ row.enrolledCount ?? 0 }} / {{ row.quota ?? 0 }} 人</span>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="状态" width="108">
          <template #default="{ row }">
            <el-tag :type="activityStatus(row.status).type" size="small">
              <span class="tag-dot"></span>{{ activityStatus(row.status).text }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="236" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="$router.push(`/activity/detail/${row.id}`)">详情</el-button>
            <el-button v-if="isManager && [0, 7].includes(row.status)" link type="primary" size="small" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="isManager && [0, 7].includes(row.status)" link type="warning" size="small" @click="doSubmit(row)">提交审核</el-button>
            <el-button v-if="isAdmin && row.status === 1" link type="success" size="small" @click="doAudit(row, true)">通过</el-button>
            <el-button v-if="isAdmin && row.status === 1" link type="danger" size="small" @click="doAudit(row, false)">驳回</el-button>
            <el-button v-if="isManager && [2, 3].includes(row.status)" link type="danger" size="small" @click="doCancel(row)">取消</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <ElysiaEmpty
            :text="hasFilter ? '没有找到符合条件的活动' : '暂时没有活动，发布一个吧♪'"
            :hint="hasFilter ? '换个关键词或清空筛选条件试试' : ''"
            mood="neutral"
          />
        </template>
      </el-table>

      <div v-if="total > query.pageSize" class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[8, 12, 20]"
          layout="total, sizes, prev, pager, next"
          @size-change="handleSizeChange"
          @current-change="loadData"
        />
      </div>
    </el-card>

    <!-- 发布 / 编辑活动 -->
    <el-dialog
      v-model="createDialog"
      :title="editingId ? '编辑活动' : '发布活动'"
      width="720px"
      append-to-body
      :close-on-click-modal="false"
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-section-title">基础信息</div>
        <div class="form-grid">
          <el-form-item class="span-2" label="活动标题" prop="title">
            <el-input v-model="form.title" placeholder="例如：第32期周三滨海例跑（10公里）" maxlength="80" show-word-limit />
          </el-form-item>
          <el-form-item label="所属跑团" prop="clubId">
            <el-select v-model="form.clubId" placeholder="选择跑团" style="width: 100%">
              <el-option v-for="c in clubs" :key="c.id" :label="c.name" :value="c.id" />
            </el-select>
          </el-form-item>
          <el-form-item label="活动类型" prop="typeCode">
            <el-select v-model="form.typeCode" style="width: 100%">
              <el-option label="例跑" value="1" />
              <el-option label="周末拉练" value="2" />
              <el-option label="赛事陪跑" value="3" />
            </el-select>
          </el-form-item>
          <el-form-item class="span-2" label="活动说明" prop="description">
            <el-input v-model="form.description" type="textarea" :rows="3" maxlength="500" show-word-limit placeholder="路线、配速安排、补给与注意事项等" />
          </el-form-item>
        </div>

        <div class="form-section-title">时间安排</div>
        <div class="form-grid form-grid--three">
          <el-form-item label="开始时间" prop="startTime">
            <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm" placeholder="选择开始时间" style="width: 100%" @change="revalidateTime" />
          </el-form-item>
          <el-form-item label="结束时间" prop="endTime">
            <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm" placeholder="选择结束时间" style="width: 100%" @change="revalidateTime" />
          </el-form-item>
          <el-form-item label="报名截止" prop="signDeadline">
            <el-date-picker v-model="form.signDeadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" format="YYYY-MM-DD HH:mm" placeholder="选择截止时间" style="width: 100%" @change="revalidateTime" />
          </el-form-item>
        </div>

        <div class="form-section-title">地点与名额</div>
        <div class="form-grid form-grid--three">
          <el-form-item label="集合地点" prop="placeName">
            <el-input v-model="form.placeName" placeholder="例如：金沙滩滨海步道起点" maxlength="100" />
          </el-form-item>
          <el-form-item label="名额上限" prop="quota">
            <el-input-number v-model="form.quota" :min="1" :max="10000" :step="5" />
          </el-form-item>
          <el-form-item label="报名费（元）" prop="feeAmount">
            <el-input-number v-model="form.feeAmount" :min="0" :precision="2" :step="5" />
          </el-form-item>
        </div>
        <p class="helper-text dialog-helper">发布后活动为「草稿」状态，提交审核并通过后跑友方可报名。</p>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doCreate">{{ editingId ? '保存修改' : '保存草稿' }}</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, Refresh } from '@element-plus/icons-vue'
import {
  pageActivities, createActivity, updateActivity, getActivity,
  submitActivity, auditActivity, cancelActivity
} from '@/api/activity'
import { pageClubs } from '@/api/club'
import { useUserStore } from '@/store/user'
import {
  ACTIVITY_STATUS, activityStatus, activityType, formatDateTime
} from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const isManager = computed(() => userStore.isManager)
const isAdmin = computed(() => userStore.isAdmin)
const statusOptions = ACTIVITY_STATUS

const loading = ref(false)
const list = ref([])
const total = ref(0)
const clubs = ref([])
const query = reactive({ pageNum: 1, pageSize: 8, keyword: '', status: '', clubId: '' })
const hasFilter = computed(() => Boolean(query.keyword.trim()) || query.status !== '' || (clubs.value.length > 1 && query.clubId !== ''))

const createDialog = ref(false)
const formRef = ref()
const submitting = ref(false)
const editingId = ref(null)
const editVersion = ref(null)
const defaultForm = () => ({
  title: '', clubId: userStore.currentClubId ? Number(userStore.currentClubId) : null, typeCode: '1',
  startTime: '', endTime: '', signDeadline: '', placeName: '', quota: 30, feeAmount: 0, description: ''
})
const form = reactive(defaultForm())

const validateEndTime = (rule, value, callback) => {
  if (!value) return callback(new Error('请选择结束时间'))
  if (form.startTime && value <= form.startTime) return callback(new Error('结束时间需晚于开始时间'))
  callback()
}
const validateDeadline = (rule, value, callback) => {
  if (!value) return callback(new Error('请选择报名截止时间'))
  if (form.startTime && value > form.startTime) return callback(new Error('报名截止时间不能晚于活动开始时间'))
  callback()
}
const rules = {
  title: [{ required: true, message: '请输入活动标题', trigger: 'blur' }],
  clubId: [{ required: true, message: '请选择所属跑团', trigger: 'change' }],
  typeCode: [{ required: true, message: '请选择活动类型', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, validator: validateEndTime, trigger: 'change' }],
  signDeadline: [{ required: true, validator: validateDeadline, trigger: 'change' }],
  placeName: [{ required: true, message: '请输入集合地点', trigger: 'blur' }],
  quota: [{ required: true, message: '请输入名额上限', trigger: 'change' }]
}

function revalidateTime() {
  formRef.value?.validateField?.('endTime').catch(() => {})
  formRef.value?.validateField?.('signDeadline').catch(() => {})
}
function clubName(id) {
  return clubs.value.find((c) => c.id === id)?.name || `跑团 #${id}`
}
function quotaPercent(row) {
  const q = Number(row.quota) || 0
  if (!q) return 0
  return Math.max(0, Math.min(100, Math.round((Number(row.enrolledCount) || 0) * 100 / q)))
}

async function loadClubs() {
  try {
    const res = await pageClubs({ pageNum: 1, pageSize: 100 })
    clubs.value = res.data?.list || []
  } catch (e) { clubs.value = [] }
}

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (query.keyword.trim()) params.keyword = query.keyword.trim()
    if (query.status !== '') params.status = query.status
    if (query.clubId !== '' && query.clubId !== null) params.clubId = query.clubId
    const res = await pageActivities(params)
    list.value = res.data?.list || []
    total.value = Number(res.data?.total || list.value.length)
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() { query.pageNum = 1; loadData() }
function handleSizeChange() { query.pageNum = 1; loadData() }

function openCreate() {
  editingId.value = null
  editVersion.value = null
  Object.assign(form, defaultForm())
  createDialog.value = true
  formRef.value?.clearValidate?.()
}

async function openEdit(row) {
  try {
    const detail = (await getActivity(row.id)).data
    editingId.value = row.id
    editVersion.value = detail.version ?? null
    Object.assign(form, {
      title: detail.title || '', clubId: detail.clubId,
      typeCode: String(detail.typeCode || '1'),
      startTime: detail.startTime || '', endTime: detail.endTime || '',
      signDeadline: detail.signDeadline || '', placeName: detail.placeName || '',
      quota: detail.quota ?? 30, feeAmount: Number(detail.feeAmount ?? 0),
      description: detail.description || ''
    })
    createDialog.value = true
    formRef.value?.clearValidate?.()
  } catch (e) { /* 错误提示已由拦截器统一给出 */ }
}

async function doCreate() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    const activity = { ...form }
    if (editingId.value) {
      activity.id = editingId.value
      if (editVersion.value !== null) activity.version = editVersion.value
      await updateActivity(editingId.value, { activity })
      ElMessage.success('活动已更新')
    } else {
      await createActivity({ activity })
      ElMessage.success('已保存为草稿')
    }
    createDialog.value = false
    loadData()
  } catch (e) {
    // 错误提示已由拦截器统一给出
  } finally {
    submitting.value = false
  }
}

async function doSubmit(row) {
  try {
    await ElMessageBox.confirm('提交审核后将不能编辑，确定提交该活动吗？', '提交审核', {
      type: 'warning', confirmButtonText: '提交审核', cancelButtonText: '取消'
    })
  } catch (e) { return }
  try {
    await submitActivity(row.id)
    ElMessage.success('已提交审核')
    loadData()
  } catch (e) { /* 拦截器已提示 */ }
}

async function doAudit(row, pass) {
  let remark
  if (pass) {
    try {
      await ElMessageBox.confirm('通过后活动将按计划开放报名，确定通过该活动吗？', '通过审核', {
        type: 'warning', confirmButtonText: '通过', cancelButtonText: '取消'
      })
    } catch (e) { return }
  } else {
    try {
      const res = await ElMessageBox.prompt('请输入驳回原因（选填），方便团长修改后重新提交。', '驳回活动', {
        confirmButtonText: '驳回', cancelButtonText: '取消', inputPlaceholder: '例如：活动信息不完整'
      })
      remark = res.value
    } catch (e) { return }
  }
  try {
    await auditActivity(row.id, pass, remark)
    ElMessage.success(pass ? '已通过，活动进入报名阶段' : '已驳回该活动')
    loadData()
  } catch (e) { /* 拦截器已提示 */ }
}

async function doCancel(row) {
  try {
    await ElMessageBox.confirm('取消后活动将不可继续报名，已报名跑友将被标记为活动取消，确定取消吗？', '取消活动', {
      type: 'warning', confirmButtonText: '确定取消', cancelButtonText: '再想想'
    })
  } catch (e) { return }
  try {
    await cancelActivity(row.id)
    ElMessage.success('活动已取消')
    loadData()
  } catch (e) { /* 拦截器已提示 */ }
}

watch(() => userStore.clubVersion, () => {
  query.clubId = userStore.currentClubId ? Number(userStore.currentClubId) : ''
  query.pageNum = 1
  loadData()
})

onMounted(async () => {
  query.clubId = userStore.currentClubId ? Number(userStore.currentClubId) : ''
  await loadClubs()
  await loadData()
})
</script>

<style scoped lang="scss">
.filter-input { width: 210px; }
.filter-select { width: 138px; }
.result-count { font-size: 12px; color: var(--elysia-text-mute); white-space: nowrap; margin-left: 4px; }
.activity-cell { display: flex; flex-direction: column; gap: 5px; min-width: 0; }
.activity-title { font-weight: 600; color: var(--elysia-deep); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.activity-subline { display: flex; align-items: center; gap: 7px; flex-wrap: wrap; }
.activity-subline .cell-sub { margin-top: 0; }
.ellipsis-text { display: inline-block; max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; vertical-align: bottom; }
.dialog-helper { margin-top: 2px; }
.form-grid--three { grid-template-columns: repeat(3, minmax(0, 1fr)); }
@media (max-width: 900px) {
  .form-grid--three { grid-template-columns: 1fr; }
}
@media (max-width: 720px) {
  .filter-input, .filter-select { width: 100%; }
  .toolbar__left { width: 100%; }
  .toolbar__left > * { flex: 1 1 150px; }
}
</style>
