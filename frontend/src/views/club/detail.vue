<template>
  <div class="club-detail">
    <el-page-header @back="$router.back()" content="跑团详情" style="margin-bottom:16px" />

    <el-card shadow="never" v-if="club">
      <div class="club-head">
        <div>
          <h2>{{ club.name }}</h2>
          <p>{{ club.intro || '暂无简介' }}</p>
          <el-tag size="small">城市：{{ club.city || '-' }}</el-tag>
          <el-tag size="small" type="info" style="margin-left:8px">成员数：{{ memberCount }}</el-tag>
        </div>
      </div>
    </el-card>

    <el-tabs v-model="tab" style="margin-top:16px">
      <!-- 成员 -->
      <el-tab-pane label="成员" name="member">
        <el-card shadow="never">
          <el-table :data="members" border stripe>
            <el-table-column prop="userId" label="用户ID" width="90" />
            <el-table-column label="团内身份" width="120">
              <template #default="{ row }">{{ ['','团长','管理员','普通成员'][row.clubRole] }}</template>
            </el-table-column>
            <el-table-column label="配速分组" width="140">
              <template #default="{ row }">{{ groupName(row.groupId) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status===1?'success':'info'" size="small">{{ ['已退出','正常','已移除'][row.status] }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="joinTime" label="加入时间" width="180" />
            <template #empty><ElysiaEmpty text="暂无入团申请~" mood="tea" /></template>
      </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 入团审核 -->
      <el-tab-pane label="入团审核" name="apply">
        <el-card shadow="never">
          <el-table :data="applies" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="userId" label="申请人ID" width="100" />
            <el-table-column prop="applyRemark" label="申请说明" min-width="160" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="['warning','success','danger','info'][row.status]" size="small">
                  {{ ['待审核','已通过','已拒绝','已取消'][row.status] }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="160" fixed="right">
              <template #default="{ row }">
                <template v-if="row.status === 0">
                  <el-button link type="success" size="small" @click="doAudit(row.id, true)">通过</el-button>
                  <el-button link type="danger" size="small" @click="doAudit(row.id, false)">拒绝</el-button>
                </template>
              </template>
            </el-table-column>
          </el-table>
          
        </el-card>
      </el-tab-pane>

      <!-- 配速分组 -->
      <el-tab-pane label="配速分组" name="group">
        <el-card shadow="never">
          <div style="margin-bottom:12px">
            <el-button type="primary" :icon="Plus" @click="addGroup">新建分组</el-button>
          </div>
          <el-table :data="groups" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="groupName" label="组名" />
            <el-table-column prop="paceMin" label="配速下限(秒/km)" width="160" />
            <el-table-column prop="paceMax" label="配速上限(秒/km)" width="160" />
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { getClub, pageMembers, pageApplies, auditApply, listGroups, createGroup } from '@/api/club'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const route = useRoute()
const clubId = route.params.id
const tab = ref('member')
const club = ref(null)
const memberCount = ref(0)
const members = ref([])
const applies = ref([])
const groups = ref([])

function groupName(gid) {
  const g = groups.value.find(x => x.id === gid)
  return g ? g.groupName : '未分组'
}

async function loadAll() {
  const d = (await getClub(clubId)).data
  club.value = d.club
  memberCount.value = d.memberCount
  members.value = (await pageMembers(clubId, { pageNum: 1, pageSize: 100, status: 1 })).data.list
  applies.value = (await pageApplies(clubId, { pageNum: 1, pageSize: 50 })).data.list
  groups.value = (await listGroups(clubId)).data
}

async function doAudit(id, pass) {
  await auditApply(id, pass, pass ? '欢迎加入' : '暂不符合')
  ElMessage.success(pass ? '已通过' : '已拒绝')
  loadAll()
}

async function addGroup() {
  const { value } = await ElMessageBox.prompt('请输入组名', '新建分组')
  if (!value) return
  await createGroup(clubId, { groupName: value })
  ElMessage.success('已创建')
  loadAll()
}

onMounted(loadAll)
</script>

<style scoped lang="scss">
.club-head h2 { margin: 0 0 8px; }
.club-head p { color: #909399; margin: 0 0 12px; }
</style>
