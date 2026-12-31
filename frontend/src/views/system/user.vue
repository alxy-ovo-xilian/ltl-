<template>
  <div class="page-shell user-page">
    <PageHeader title="用户管理" description="查看平台注册用户、账号状态与基础资料；账号角色与权限由权限系统统一维护。" />

    <el-card shadow="never">
      <div class="toolbar">
        <div class="toolbar__left">
          <el-input
            v-model="query.username"
            placeholder="按用户名搜索"
            clearable
            class="filter-input"
            :prefix-icon="Search"
            @keyup.enter="handleSearch"
            @clear="handleSearch"
          />
          <el-button type="primary" :icon="Search" @click="handleSearch">查询</el-button>
          <el-button v-if="query.username" link type="primary" @click="resetQuery">重置</el-button>
        </div>
        <div class="toolbar__right">
          <span class="result-count">共 {{ total }} 位用户</span>
        </div>
      </div>

      <el-table :data="list" v-loading="loading" row-key="id">
        <el-table-column label="用户" min-width="210">
          <template #default="{ row }">
            <div class="person-cell">
              <span class="avatar-badge">
                <img v-if="row.avatar" :src="row.avatar" alt="" />
                <template v-else>{{ displayName(row).charAt(0) }}</template>
              </span>
              <div>
                <div class="person-cell__name">{{ displayName(row) }}</div>
                <div class="person-cell__sub">@{{ displayUsername(row) }}</div>
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="用户 ID" width="96">
          <template #default="{ row }"><span class="amount-col is-muted">#{{ row.id }}</span></template>
        </el-table-column>
        <el-table-column label="手机号" min-width="140">
          <template #default="{ row }">{{ row.phone || '—' }}</template>
        </el-table-column>
        <el-table-column label="性别" width="86">
          <template #default="{ row }">{{ genderText(row.gender) }}</template>
        </el-table-column>
        <el-table-column label="账号状态" width="112">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'danger'" size="small">
              <span class="tag-dot"></span>{{ row.status === 1 ? '正常' : '禁用' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="创建时间" min-width="160">
          <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="96" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="openDetail(row)">查看资料</el-button>
          </template>
        </el-table-column>
        <template #empty>
          <ElysiaEmpty
            :text="query.username ? '没有找到匹配的用户' : '暂无用户数据~'"
            :hint="query.username ? '换个用户名关键词试试' : ''"
            mood="neutral"
            compact
          />
        </template>
      </el-table>

      <div class="pagination-wrap">
        <el-pagination
          v-model:current-page="query.pageNum"
          v-model:page-size="query.pageSize"
          :total="total"
          :page-sizes="[10, 20, 50]"
          layout="total, sizes, prev, pager, next, jumper"
          background
          @size-change="handleSizeChange"
          @current-change="loadData"
        />
      </div>
    </el-card>

    <!-- 用户资料（只读） -->
    <el-dialog v-model="detailDialog" title="用户资料" width="500px" append-to-body>
      <template v-if="detailUser">
        <div class="detail-head">
          <span class="detail-avatar">{{ displayName(detailUser).charAt(0) }}</span>
          <div class="detail-head__info">
            <span class="detail-name">{{ displayName(detailUser) }}</span>
            <span class="detail-username">@{{ displayUsername(detailUser) }}</span>
          </div>
          <el-tag :type="detailUser.status === 1 ? 'success' : 'danger'" size="small">
            <span class="tag-dot"></span>{{ detailUser.status === 1 ? '正常' : '禁用' }}
          </el-tag>
        </div>
        <div class="readonly-banner">
          <el-icon><Lock /></el-icon>
          <span>以下为只读信息；当前版本仅支持查看用户资料，不在此处修改账号状态或角色权限。</span>
        </div>
        <div class="detail-grid">
          <div class="detail-item"><span>用户 ID</span><strong>#{{ detailUser.id }}</strong></div>
          <div class="detail-item"><span>用户名</span><strong>{{ displayUsername(detailUser) }}</strong></div>
          <div class="detail-item"><span>注册密码</span><strong>{{ detailUser.plainCredential || '未记录' }}</strong></div>
          <div class="detail-item"><span>昵称</span><strong>{{ displayName(detailUser) }}</strong></div>
          <div class="detail-item"><span>手机号</span><strong>{{ detailUser.phone || '—' }}</strong></div>
          <div class="detail-item"><span>性别</span><strong>{{ genderText(detailUser.gender) }}</strong></div>
          <div class="detail-item"><span>账号状态</span><strong>{{ detailUser.status === 1 ? '正常' : '禁用' }}</strong></div>
          <div class="detail-item"><span>创建时间</span><strong>{{ formatDateTime(detailUser.createTime) }}</strong></div>
          <div class="detail-item"><span>最近更新</span><strong>{{ formatDateTime(detailUser.updateTime) }}</strong></div>
        </div>
      </template>
      <template #footer>
        <el-button type="warning" plain :loading="resetting" @click="openResetPwd">重置密码</el-button>
        <el-button type="primary" @click="detailDialog = false">关闭</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Lock } from '@element-plus/icons-vue'
import { pageUsers, resetPassword } from '@/api/auth'
import { formatDateTime } from '@/utils/display'
import { useUserStore } from '@/store/user'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const loading = ref(false)
const list = ref([])
const total = ref(0)
const query = reactive({ pageNum: 1, pageSize: 10, username: '' })

const detailDialog = ref(false)
const detailUser = ref(null)
const resetting = ref(false)

function isCurrentAdmin(user) {
  return userStore.isAdmin && Number(user?.id) === Number(userStore.userInfo?.id)
}

function displayName(user) {
  if (isCurrentAdmin(user)) return '管理员'
  return user?.nickname || '未填写昵称'
}

function displayUsername(user) {
  if (isCurrentAdmin(user)) return '管理员'
  return user?.username || '—'
}

function genderText(g) {
  return ['未知', '男', '女'][g] || '未知'
}

async function loadData() {
  loading.value = true
  try {
    const params = { pageNum: query.pageNum, pageSize: query.pageSize }
    if (query.username.trim()) params.username = query.username.trim()
    const res = await pageUsers(params)
    list.value = res.data?.list || []
    total.value = Number(res.data?.total || 0)
  } catch (e) {
    list.value = []
    total.value = 0
  } finally {
    loading.value = false
  }
}

function handleSearch() { query.pageNum = 1; loadData() }
function resetQuery() { query.username = ''; query.pageNum = 1; loadData() }
function handleSizeChange() { query.pageNum = 1; loadData() }
function openDetail(row) {
  detailUser.value = row
  detailDialog.value = true
}

async function openResetPwd() {
  if (!detailUser.value) return
  let newPwd = ''
  try {
    const r = await ElMessageBox.prompt(
      `为用户「${displayUsername(detailUser.value)}」设置新密码（重置后旧密码立即失效）`,
      '重置密码',
      {
        type: 'warning',
        confirmButtonText: '确认重置',
        cancelButtonText: '取消',
        inputPlaceholder: '请输入 6-64 位新密码',
        inputType: 'password',
        inputValidator: (v) => {
          if (!v) return '请输入新密码'
          if (v.length < 6 || v.length > 64) return '密码长度需在 6-64 位之间'
          return true
        }
      }
    )
    newPwd = r.value
  } catch (e) {
    return
  }
  resetting.value = true
  try {
    await resetPassword(detailUser.value.id, newPwd)
    ElMessage.success('密码已重置')
    detailUser.value.plainCredential = newPwd
    loadData()
  } catch (e) {
    // 错误提示已由拦截器统一给出
  } finally {
    resetting.value = false
  }
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.filter-input { width: 240px; }
.result-count { font-size: 12px; color: var(--elysia-text-mute); white-space: nowrap; }
.detail-head { display: flex; align-items: center; gap: 12px; padding: 12px 14px; background: var(--elysia-surface-soft); border: 1px solid var(--elysia-border-soft); border-radius: 14px; }
.detail-avatar {
  width: 46px; height: 46px; border-radius: 14px; flex: none;
  display: inline-flex; align-items: center; justify-content: center;
  background: var(--elysia-primary-soft); color: var(--elysia-primary-active);
  font-size: 18px; font-weight: 700;
}
.detail-head__info { flex: 1; min-width: 0; display: flex; flex-direction: column; gap: 2px; }
.detail-name { font-size: 15px; font-weight: 650; color: var(--elysia-deep); }
.detail-username { font-size: 12px; color: var(--elysia-text-mute); }
.readonly-banner { display: flex; align-items: flex-start; gap: 7px; margin: 12px 0; padding: 9px 11px; border-radius: 10px; background: #faf6fc; border: 1px solid var(--elysia-border-soft); font-size: 12px; line-height: 1.6; color: var(--elysia-text-sub); }
.readonly-banner .el-icon { color: var(--elysia-text-mute); margin-top: 2px; flex: none; }
.detail-grid { display: grid; grid-template-columns: repeat(2, minmax(0, 1fr)); gap: 10px; }
.detail-item { display: flex; flex-direction: column; gap: 3px; padding: 10px 12px; border-radius: 10px; border: 1px solid var(--elysia-border-soft); background: #fff; min-width: 0; }
.detail-item span { font-size: 11.5px; color: var(--elysia-text-mute); }
.detail-item strong { font-size: 13px; color: var(--elysia-text); font-weight: 550; word-break: break-word; }
@media (max-width: 640px) {
  .filter-input { width: 100%; }
  .toolbar__left { width: 100%; }
  .detail-grid { grid-template-columns: 1fr; }
}
</style>
