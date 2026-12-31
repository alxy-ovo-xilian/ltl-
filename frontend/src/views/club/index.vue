<template>
  <div class="page-shell club-page">
    <PageHeader title="跑团广场" description="发现同频的跑友社群，浏览跑团信息并申请加入。">
      <template #actions>
        <el-button type="primary" :icon="Plus" @click="openCreate">创建跑团</el-button>
      </template>
    </PageHeader>

    <el-card shadow="never">
      <div class="toolbar">
        <div class="toolbar__left">
          <el-input
            v-model="query.name"
            placeholder="搜索跑团名称"
            clearable
            class="filter-input"
            :prefix-icon="Search"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
          <el-select v-model="query.auditStatus" placeholder="全部状态" clearable class="filter-select" @change="handleSearch">
            <el-option label="全部状态" value="" />
            <el-option label="待审核" :value="0" />
            <el-option label="已通过" :value="1" />
            <el-option label="已驳回" :value="2" />
          </el-select>
        </div>
        <div class="toolbar__right">
          <el-button :icon="Search" @click="handleSearch">查询</el-button>
          <el-button v-if="hasFilter" link type="primary" @click="resetQuery">重置筛选</el-button>
          <span class="result-count">共 {{ total }} 个跑团</span>
        </div>
      </div>

      <div v-loading="loading" class="club-grid-wrap">
        <div v-if="list.length" class="club-grid">
          <article v-for="club in list" :key="club.id" class="club-card">
            <div class="club-card__head">
              <div class="club-identity">
                <span class="club-logo">
                  <img v-if="club.logo" :src="club.logo" alt="" />
                  <span v-else>{{ (club.name || '跑').charAt(0) }}</span>
                </span>
                <div class="club-title-wrap">
                  <h3 class="club-name">{{ club.name }}</h3>
                  <span class="club-id">跑团编号 #{{ club.id }}</span>
                </div>
              </div>
              <el-tag :type="['warning', 'success', 'danger', 'info'][club.auditStatus] || 'info'" size="small">
                <span class="tag-dot"></span>{{ ['待审核', '已通过', '已驳回', '已撤销'][club.auditStatus] || '未知状态' }}
              </el-tag>
            </div>

            <p class="club-intro">{{ club.intro || '这个跑团还没有填写简介，期待你来补充它的故事~' }}</p>

            <div class="club-meta">
              <span class="club-meta__item"><el-icon><Location /></el-icon>{{ club.city || '城市未填写' }}</span>
              <span class="club-meta__item"><el-icon><Place /></el-icon>{{ club.usualPlace || '常跑地点未填写' }}</span>
              <span class="club-meta__item"><el-icon><User /></el-icon>{{ club.memberCount }} 位成员</span>
            </div>

            <div class="club-card__foot">
              <span class="club-join-type">{{ club.joinType === 2 ? '邀请码加入' : '申请审核加入' }}</span>
              <div class="club-actions">
                <el-button link type="primary" :icon="View" @click="$router.push(`/club/detail/${club.id}`)">查看详情</el-button>
                <el-button
                  v-if="club.auditStatus === 1 && !userStore.isAdmin"
                  type="primary"
                  size="small"
                  :icon="UserFilled"
                  @click="openApply(club)"
                >申请加入</el-button>
                <template v-if="userStore.isAdmin && club.auditStatus === 0">
                  <el-button type="success" size="small" :icon="CircleCheck" @click="auditPass(club)">通过</el-button>
                  <el-button type="danger" size="small" :icon="CircleClose" @click="auditReject(club)">驳回</el-button>
                </template>
                <el-button
                  v-if="userStore.isAdmin && club.auditStatus === 1"
                  type="danger"
                  size="small"
                  plain
                  :icon="Delete"
                  @click="revokeClubConfirm(club)"
                >撤销跑团</el-button>
              </div>
            </div>
          </article>
        </div>
        <div v-else-if="!loading" class="empty-wrap">
          <ElysiaEmpty
            :text="hasFilter ? '没有找到符合条件的跑团' : '还没有跑团，创建一个吧~'"
            :hint="hasFilter ? '换个关键词或清空筛选条件试试' : '创建跑团，邀请跑友一起开跑'"
            mood="neutral"
          />
        </div>
      </div>

      <div v-if="total > query.pageSize" class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          :page-size="query.pageSize"
          :total="total"
          layout="total, prev, pager, next"
          @current-change="loadData"
        />
      </div>
    </el-card>

    <!-- 创建跑团 -->
    <el-dialog v-model="createDialog" title="创建跑团" width="560px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="form-section-title">基本信息</div>
        <div class="form-grid">
          <el-form-item label="跑团名称" prop="name">
            <el-input v-model="form.name" placeholder="例如：晨曦跑团" maxlength="50" show-word-limit />
          </el-form-item>
          <el-form-item label="所在城市" prop="city">
            <el-input v-model="form.city" placeholder="例如：青岛" maxlength="30" />
          </el-form-item>
          <el-form-item label="常跑地点" prop="usualPlace">
            <el-input v-model="form.usualPlace" placeholder="例如：金沙滩滨海步道" maxlength="80" />
          </el-form-item>
          <el-form-item label="入团审核" prop="joinAudit">
            <el-radio-group v-model="form.joinAudit" style="width: 100%">
              <el-radio-button :value="1">需要审核</el-radio-button>
              <el-radio-button :value="0">无需审核</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item class="span-2" label="跑团简介" prop="intro">
            <el-input v-model="form.intro" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="介绍一下跑团的特色、活动节奏与欢迎的跑友~" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doCreate">创建跑团</el-button>
      </template>
    </el-dialog>

    <!-- 申请加入 -->
    <el-dialog v-model="applyDialog" title="申请加入跑团" width="480px" append-to-body>
      <div class="apply-target">
        <span class="apply-target__label">申请加入</span>
        <strong>{{ applyClubName }}</strong>
      </div>
      <el-form :model="applyForm" label-position="top">
        <el-form-item label="申请说明">
          <el-input
            v-model="applyForm.applyRemark"
            type="textarea"
            :rows="3"
            maxlength="200"
            show-word-limit
            placeholder="简单介绍一下自己，比如常跑配速、跑步习惯等（选填）"
          />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyDialog = false">取消</el-button>
        <el-button type="primary" :loading="applying" @click="doApply">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Search, View, UserFilled, Location, Place, User, CircleCheck, CircleClose, Delete } from '@element-plus/icons-vue'
import { pageClubs, createClub, applyJoin, getClub, auditClub, revokeClub } from '@/api/club'
import { useUserStore } from '@/store/user'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 9, name: '', auditStatus: '' })
const hasFilter = computed(() => Boolean(query.name.trim()) || query.auditStatus !== '')

const createDialog = ref(false)
const formRef = ref()
const submitting = ref(false)
const form = reactive({ name: '', city: '', usualPlace: '', joinType: 1, joinAudit: 1, intro: '' })
const rules = {
  name: [{ required: true, message: '请输入跑团名称', trigger: 'blur' }],
  city: [{ required: true, message: '请输入所在城市', trigger: 'blur' }],
  usualPlace: [{ required: true, message: '请输入常跑地点', trigger: 'blur' }],
  joinAudit: [{ required: true, message: '请选择入团审核方式', trigger: 'change' }]
}

const applyDialog = ref(false)
const applyClubId = ref(null)
const applyClubName = ref('')
const applying = ref(false)
const applyForm = reactive({ applyRemark: '' })

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (query.name.trim()) params.name = query.name.trim()
    if (query.auditStatus !== '') params.auditStatus = query.auditStatus
    const res = await pageClubs(params)
    const rows = res.data?.list || []
    total.value = Number(res.data?.total || rows.length)
    // 成员数来自跑团详情接口（真实数据）
    const enriched = await Promise.all(rows.map(async (c) => {
      try {
        const detail = await getClub(c.id)
        return { ...c, memberCount: Number(detail.data?.memberCount || 0) }
      } catch (e) {
        return { ...c, memberCount: 0 }
      }
    }))
    list.value = enriched
  } catch (e) {
    list.value = []
  } finally {
    loading.value = false
  }
}

function handleSearch() { query.pageNum = 1; loadData() }
function resetQuery() { query.name = ''; query.auditStatus = ''; query.pageNum = 1; loadData() }

function openCreate() {
  Object.assign(form, { name: '', city: '', usualPlace: '', joinType: 1, joinAudit: 1, intro: '' })
  createDialog.value = true
  formRef.value?.clearValidate?.()
}

async function doCreate() {
  const valid = await formRef.value?.validate().catch(() => false)
  if (!valid) return
  submitting.value = true
  try {
    await createClub({ ...form })
    ElMessage.success('创建成功，等待管理员审核')
    createDialog.value = false
    query.pageNum = 1
    loadData()
  } catch (e) {
    // 错误提示已由请求拦截器统一给出
  } finally {
    submitting.value = false
  }
}

function openApply(row) {
  applyClubId.value = row.id
  applyClubName.value = row.name
  applyForm.applyRemark = ''
  applyDialog.value = true
}

async function doApply() {
  applying.value = true
  try {
    await applyJoin(applyClubId.value, { applyRemark: applyForm.applyRemark })
    ElMessage.success('申请已提交，等待团长审核')
    applyDialog.value = false
  } catch (e) {
    // 错误提示已由请求拦截器统一给出
  } finally {
    applying.value = false
  }
}

async function auditPass(club) {
  try {
    await ElMessageBox.confirm(`确认通过跑团「${club.name}」的入驻申请吗？`, '入驻审核', {
      type: 'warning',
      confirmButtonText: '通过',
      cancelButtonText: '取消'
    })
  } catch (e) {
    return
  }
  try {
    await auditClub(club.id, true)
    ElMessage.success('已通过入驻申请')
    loadData()
  } catch (e) {
    // 错误提示已由拦截器给出
  }
}

async function auditReject(club) {
  let reason = ''
  try {
    const r = await ElMessageBox.prompt('请输入驳回原因', '驳回入驻申请', {
      type: 'warning',
      confirmButtonText: '驳回',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：资质信息不完整，请补充后重新提交',
      inputValidator: (v) => (v && v.trim() ? true : '驳回原因不能为空')
    })
    reason = r.value.trim()
  } catch (e) {
    return
  }
  try {
    await auditClub(club.id, false, reason)
    ElMessage.success('已驳回入驻申请')
    loadData()
  } catch (e) {
    // 错误提示已由拦截器给出
  }
}

async function revokeClubConfirm(club) {
  let reason = ''
  try {
    const r = await ElMessageBox.prompt('撤销后该跑团将停止运营，成员无法再报名其活动。请输入撤销原因', '撤销跑团', {
      type: 'warning',
      confirmButtonText: '确认撤销',
      cancelButtonText: '取消',
      inputPlaceholder: '例如：长期未运营 / 违规',
      inputValidator: (v) => (v && v.trim() ? true : '撤销原因不能为空')
    })
    reason = r.value.trim()
  } catch (e) {
    return
  }
  try {
    await revokeClub(club.id, reason)
    ElMessage.success('已撤销该跑团')
    loadData()
  } catch (e) {
    // 错误提示已由拦截器给出
  }
}

watch(() => userStore.clubVersion, () => { query.pageNum = 1; loadData() })
onMounted(loadData)
</script>

<style scoped lang="scss">
.filter-input { width: 220px; }
.filter-select { width: 144px; }
.result-count { font-size: 12px; color: var(--elysia-text-mute); margin-left: 4px; white-space: nowrap; }
.club-grid-wrap { min-height: 220px; }
.club-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }

.club-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding: 18px;
  border-radius: var(--elysia-radius-lg);
  border: 1px solid var(--elysia-border);
  background: linear-gradient(180deg, #fff 0%, #fdfaff 100%);
  box-shadow: var(--elysia-shadow-soft);
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
  min-width: 0;
}
.club-card:hover { transform: translateY(-2px); box-shadow: var(--elysia-shadow); border-color: #ddc9de; }
.club-card__head { display: flex; align-items: flex-start; justify-content: space-between; gap: 10px; }
.club-identity { display: flex; align-items: center; gap: 11px; min-width: 0; }
.club-logo {
  width: 44px; height: 44px; border-radius: 14px; flex: none;
  display: inline-flex; align-items: center; justify-content: center;
  background: linear-gradient(135deg, #f5e1ec, #ece2f8);
  color: var(--elysia-primary-active);
  font-size: 19px; font-weight: 700;
  overflow: hidden;
}
.club-logo img { width: 100%; height: 100%; object-fit: cover; }
.club-title-wrap { min-width: 0; }
.club-name { font-size: 16px; font-weight: 650; color: var(--elysia-deep); line-height: 1.4; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.club-id { font-size: 11px; color: var(--elysia-text-mute); }
.club-intro {
  margin: 0; font-size: 13px; color: var(--elysia-text-sub); line-height: 1.7;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  min-height: 44px;
}
.club-meta { display: flex; flex-direction: column; gap: 6px; padding: 10px 12px; border-radius: 11px; background: var(--elysia-surface-soft); }
.club-meta__item { display: flex; align-items: center; gap: 7px; font-size: 12px; color: var(--elysia-text-sub); }
.club-meta__item .el-icon { color: #b297b9; font-size: 14px; flex: none; }
.club-card__foot { display: flex; align-items: center; justify-content: space-between; gap: 8px; margin-top: auto; padding-top: 2px; }
.club-join-type { font-size: 11.5px; color: var(--elysia-text-mute); }
.club-actions { display: flex; align-items: center; gap: 2px; flex-wrap: wrap; justify-content: flex-end; }
.empty-wrap { padding: 24px 0 16px; }

.apply-target { display: flex; align-items: center; gap: 8px; padding: 10px 12px; border-radius: 10px; background: var(--elysia-primary-softer); border: 1px solid var(--elysia-border-soft); margin-bottom: 16px; font-size: 13px; color: var(--elysia-text-sub); }
.apply-target strong { color: var(--elysia-deep); }

@media (max-width: 1180px) {
  .club-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 720px) {
  .club-grid { grid-template-columns: 1fr; }
  .filter-input, .filter-select { width: 100%; }
  .toolbar__left { width: 100%; }
  .toolbar__left > * { flex: 1 1 150px; }
}
</style>
