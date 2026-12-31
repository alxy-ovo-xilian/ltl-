<template>
  <div class="page-shell club-detail">
    <PageHeader
      back
      :title="club?.name || '跑团详情'"
      :description="club?.intro || (loading ? '正在加载跑团信息…' : '查看跑团信息、成员与配速分组。')"
      fallback="/club"
    >
      <template #badges>
        <template v-if="club">
          <el-tag :type="['warning', 'success', 'danger'][club.auditStatus] || 'info'" size="small">
            <span class="tag-dot"></span>{{ ['待审核', '已通过', '已驳回'][club.auditStatus] || '未知状态' }}
          </el-tag>
          <el-tag type="info" size="small">{{ memberCount }} 位成员</el-tag>
        </template>
      </template>
    </PageHeader>

    <el-card v-if="forbidden" shadow="never">
      <div class="permission-panel">
        <span class="permission-panel__icon"><el-icon><Lock /></el-icon></span>
        <div class="permission-panel__title">暂时无法查看该跑团详情</div>
        <div class="permission-panel__desc">加入跑团后即可查看成员与配速分组，或联系团长确认成员状态。</div>
        <el-button type="primary" plain @click="$router.push('/club')">返回跑团广场</el-button>
      </div>
    </el-card>

    <template v-else>
      <el-card v-loading="loading" shadow="never" class="overview-card">
        <template #header>
          <div class="section-title">跑团信息</div>
        </template>
        <div v-if="club" class="info-grid">
          <div class="info-cell">
            <span class="info-cell__label"><el-icon><Location /></el-icon>所在城市</span>
            <span class="info-cell__value">{{ club.city || '未填写' }}</span>
          </div>
          <div class="info-cell">
            <span class="info-cell__label"><el-icon><Place /></el-icon>常跑地点</span>
            <span class="info-cell__value">{{ club.usualPlace || '未填写' }}</span>
          </div>
          <div class="info-cell">
            <span class="info-cell__label"><el-icon><User /></el-icon>成员人数</span>
            <span class="info-cell__value">{{ memberCount }} 人</span>
          </div>
          <div class="info-cell">
            <span class="info-cell__label"><el-icon><Connection /></el-icon>联系方式</span>
            <span class="info-cell__value">{{ club.contact || '暂未填写' }}</span>
          </div>
          <div class="info-cell">
            <span class="info-cell__label"><el-icon><Promotion /></el-icon>入团审核</span>
            <span class="info-cell__value info-cell__value--row">
              <span>{{ club.joinAudit === 0 ? '无需审核（直接加入）' : '需要审核（申请后团长通过）' }}</span>
              <el-button
                v-if="isManager"
                link
                type="primary"
                size="small"
                :loading="switchingAudit"
                @click="toggleJoinAudit"
              >{{ club.joinAudit === 0 ? '改为需要审核' : '改为无需审核' }}</el-button>
            </span>
          </div>
          <div class="info-cell">
            <span class="info-cell__label"><el-icon><Calendar /></el-icon>创建时间</span>
            <span class="info-cell__value">{{ formatDateTime(club.createTime) }}</span>
          </div>
        </div>
        <div v-else-if="!loading" class="empty-wrap"><ElysiaEmpty text="没有找到这个跑团~" mood="neutral" /></div>
      </el-card>

      <el-card v-if="club" shadow="never" class="tabs-card">
        <el-tabs v-model="tab">
          <!-- 成员 -->
          <el-tab-pane :label="`成员${members.length ? ` (${members.length})` : ''}`" name="member">
            <el-table :data="members" v-loading="loading" class="clean-table">
              <el-table-column label="成员" min-width="190">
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
              <el-table-column label="团内身份" width="120">
                <template #default="{ row }">
                  <el-tag :type="row.clubRole === 1 ? 'warning' : row.clubRole === 2 ? 'primary' : 'info'" size="small">
                    {{ clubRoleLabel(row.clubRole) }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="配速分组" min-width="140">
                <template #default="{ row }">{{ groupName(row.groupId) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                    <span class="tag-dot"></span>{{ ['已退出', '正常', '已移除'][row.status] || '未知' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="加入时间" min-width="160">
                <template #default="{ row }">{{ formatDateTime(row.joinTime) }}</template>
              </el-table-column>
              <template #empty><ElysiaEmpty text="跑团里还没有成员~" hint="邀请跑友加入，一起开跑" mood="tea" compact /></template>
            </el-table>
          </el-tab-pane>

          <!-- 入团审核（仅团长/管理员） -->
          <el-tab-pane v-if="isManager" :label="`入团审核${applies.length ? ` (${applies.length})` : ''}`" name="apply">
            <el-table :data="applies" v-loading="loading">
              <el-table-column prop="userId" label="申请人 ID" width="110" />
              <el-table-column label="申请说明" min-width="200">
                <template #default="{ row }">{{ row.applyRemark || '—' }}</template>
              </el-table-column>
              <el-table-column label="申请时间" min-width="160">
                <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
              </el-table-column>
              <el-table-column label="状态" width="100">
                <template #default="{ row }">
                  <el-tag :type="['warning', 'success', 'danger', 'info'][row.status] || 'info'" size="small">
                    <span class="tag-dot"></span>{{ ['待审核', '已通过', '已拒绝', '已取消'][row.status] || '未知' }}
                  </el-tag>
                </template>
              </el-table-column>
              <el-table-column label="操作" width="150" fixed="right">
                <template #default="{ row }">
                  <template v-if="row.status === 0">
                    <el-button link type="success" size="small" :loading="auditingId === row.id && auditingPass === true" @click="doAudit(row, true)">通过</el-button>
                    <el-button link type="danger" size="small" :loading="auditingId === row.id && auditingPass === false" @click="doAudit(row, false)">拒绝</el-button>
                  </template>
                  <span v-else class="text-mute">已处理</span>
                </template>
              </el-table-column>
              <template #empty><ElysiaEmpty text="暂无入团申请~" hint="新的申请会出现在这里" mood="tea" compact /></template>
            </el-table>
          </el-tab-pane>

          <!-- 配速分组 -->
          <el-tab-pane label="配速分组" name="group">
            <div class="toolbar">
              <div class="toolbar__left">
                <span class="section-sub">按配速划分小组，方便活动时分组出发</span>
              </div>
              <div v-if="isManager" class="toolbar__right">
                <el-button type="primary" :icon="Plus" @click="addGroup">新建分组</el-button>
              </div>
            </div>
            <el-table :data="groups" v-loading="loading">
              <el-table-column prop="id" label="ID" width="80" />
              <el-table-column prop="groupName" label="组名" min-width="180" />
              <el-table-column label="配速下限" width="160">
                <template #default="{ row }">{{ row.paceMin ? `${row.paceMin} 秒/公里` : '—' }}</template>
              </el-table-column>
              <el-table-column label="配速上限" width="160">
                <template #default="{ row }">{{ row.paceMax ? `${row.paceMax} 秒/公里` : '—' }}</template>
              </el-table-column>
              <template #empty><ElysiaEmpty text="还没有配速分组~" :hint="isManager ? '点击「新建分组」开始配置' : ''" mood="neutral" compact /></template>
            </el-table>
          </el-tab-pane>
        </el-tabs>
      </el-card>
    </template>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Lock, Location, Place, User, Connection, Promotion, Calendar } from '@element-plus/icons-vue'
import { getClub, pageMembers, pageApplies, auditApply, listGroups, createGroup, switchJoinAudit } from '@/api/club'
import { memberStats } from '@/api/stats'
import { useUserStore } from '@/store/user'
import { formatDateTime, clubRoleLabel } from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const route = useRoute()
const userStore = useUserStore()
const clubId = route.params.id
const isManager = computed(() => userStore.isManager)

const loading = ref(true)
const forbidden = ref(false)
const tab = ref('member')
const club = ref(null)
const memberCount = ref(0)
const members = ref([])
const applies = ref([])
const groups = ref([])
const nicknameMap = reactive({})
const auditingId = ref(null)
const auditingPass = ref(null)
const switchingAudit = ref(false)

function memberName(row) {
  return nicknameMap[row.userId] || `跑友 #${row.userId}`
}
function groupName(gid) {
  const g = groups.value.find((x) => x.id === gid)
  return g ? g.groupName : '未分组'
}

async function loadAll() {
  loading.value = true
  forbidden.value = false
  try {
    const d = (await getClub(clubId)).data
    club.value = d.club
    memberCount.value = Number(d.memberCount || 0)
    members.value = (await pageMembers(clubId, { pageNum: 1, pageSize: 200, status: 1 })).data.list || []
    groups.value = (await listGroups(clubId)).data || []
    if (isManager.value) {
      applies.value = (await pageApplies(clubId, { pageNum: 1, pageSize: 50 })).data.list || []
      try {
        const statRows = (await memberStats(clubId)).data || []
        statRows.forEach((s) => { nicknameMap[s.userId] = s.nickname || s.username })
      } catch (e) { /* 昵称仅作展示增强，失败不影响成员列表 */ }
    }
  } catch (e) {
    if (e?.response?.status === 403) forbidden.value = true
  } finally {
    loading.value = false
  }
}

async function doAudit(row, pass) {
  try {
    await ElMessageBox.confirm(
      pass ? '确定通过该入团申请吗？申请人将加入跑团。' : '确定拒绝该入团申请吗？',
      pass ? '通过入团申请' : '拒绝入团申请',
      { type: 'warning', confirmButtonText: pass ? '通过' : '拒绝', cancelButtonText: '取消' }
    )
  } catch (e) { return }
  auditingId.value = row.id
  auditingPass.value = pass
  try {
    await auditApply(row.id, pass, pass ? '欢迎加入' : '暂不符合')
    ElMessage.success(pass ? '已通过入团申请' : '已拒绝入团申请')
    await loadAll()
  } catch (e) {
    // 错误提示已由拦截器统一给出
  } finally {
    auditingId.value = null
    auditingPass.value = null
  }
}

async function toggleJoinAudit() {
  if (!club.value) return
  const target = club.value.joinAudit === 0 ? 1 : 0
  const tip = target === 0 ? '改为「无需审核」后，跑友申请加入将直接成为成员，不再需要你逐条通过。' : '改为「需要审核」后，跑友申请加入需要你审核通过才能加入。'
  try {
    await ElMessageBox.confirm(tip, target === 0 ? '切换为无需审核' : '切换为需要审核', {
      type: 'warning',
      confirmButtonText: '确认切换',
      cancelButtonText: '取消'
    })
  } catch (e) { return }
  switchingAudit.value = true
  try {
    await switchJoinAudit(clubId, target)
    ElMessage.success('入团审核方式已更新')
    await loadAll()
  } catch (e) {
    // 错误提示已由拦截器统一给出
  } finally {
    switchingAudit.value = false
  }
}

async function addGroup() {
  let value
  try {
    const res = await ElMessageBox.prompt('请输入配速分组名称，例如：进阶组(530)', '新建分组', {
      confirmButtonText: '创建',
      cancelButtonText: '取消',
      inputPlaceholder: '请输入组名',
      inputValidator: (v) => (v && v.trim() ? true : '请输入组名')
    })
    value = res.value
  } catch (e) { return }
  try {
    await createGroup(clubId, { groupName: value.trim() })
    ElMessage.success('分组已创建')
    groups.value = (await listGroups(clubId)).data || []
  } catch (e) {
    // 错误提示已由拦截器统一给出
  }
}

onMounted(loadAll)
</script>

<style scoped lang="scss">
.overview-card :deep(.el-card__body) { padding-top: 16px; padding-bottom: 16px; }
.info-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 12px; }
.info-cell {
  display: flex; flex-direction: column; gap: 5px;
  padding: 12px 14px;
  background: var(--elysia-surface-soft);
  border: 1px solid var(--elysia-border-soft);
  border-radius: 12px;
  min-width: 0;
}
.info-cell__label { display: flex; align-items: center; gap: 5px; font-size: 12px; color: var(--elysia-text-mute); }
.info-cell__label .el-icon { font-size: 13px; color: #b097b8; }
.info-cell__value { font-size: 13.5px; color: var(--elysia-text); font-weight: 550; word-break: break-word; line-height: 1.5; }
.info-cell__value--row { display: flex; align-items: center; justify-content: space-between; gap: 8px; flex-wrap: wrap; }
.tabs-card :deep(.el-tabs__header) { margin-bottom: 12px; }
.empty-wrap { padding: 12px 0 4px; }

@media (max-width: 900px) {
  .info-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 560px) {
  .info-grid { grid-template-columns: 1fr; }
}
</style>
