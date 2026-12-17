<template>
  <div class="point-page">
    <el-tabs v-model="tab">
      <!-- 我的积分 -->
      <el-tab-pane label="我的积分" name="mine">
        <el-card shadow="never" class="balance-card">
          <div class="balance">
            <div class="balance-label">我的积分</div>
            <div class="balance-value">{{ balance }}</div>
          </div>
        </el-card>

        <el-card shadow="never" style="margin-top:16px">
          <template #header>积分明细</template>
          <el-table :data="myLogs" v-loading="myLogsLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="changeAmount" label="变动" width="110">
              <template #default="{ row }">
                <span :style="{ color: row.changeAmount >= 0 ? '#67c23a' : '#f56c6c' }">
                  {{ row.changeAmount >= 0 ? '+' : '' }}{{ row.changeAmount }}
                </span>
              </template>
            </el-table-column>
            <el-table-column prop="reason" label="事由" min-width="160" />
            <el-table-column prop="createTime" label="时间" width="180" />
            <template #empty><ElysiaEmpty text="暂无积分记录，多参加活动攒积分吧♪" mood="tea" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 积分规则 / 排行榜（团长） -->
      <el-tab-pane label="规则与排行" name="club">
        <el-card shadow="never" style="margin-bottom:16px">
          <template #header>
            <div class="card-header">
              <span>积分规则</span>
              <el-button type="primary" :icon="Plus" @click="openRuleCreate">新增规则</el-button>
            </div>
          </template>
          <el-table :data="rules" v-loading="rulesLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="name" label="规则名称" min-width="140" />
            <el-table-column prop="points" label="积分" width="100" />
            <el-table-column prop="description" label="说明" min-width="180" />
            <template #empty><ElysiaEmpty text="暂无积分规则，先配置一条吧~" mood="neutral" /></template>
          </el-table>
        </el-card>

        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>排行榜</span>
              <el-button type="warning" :icon="Edit" @click="openAdjust">手动加减分</el-button>
            </div>
          </template>
          <el-table :data="rankingList" v-loading="rankingLoading" border stripe>
            <el-table-column prop="rank" label="排名" width="90" />
            <el-table-column prop="nickname" label="昵称" min-width="140" />
            <el-table-column prop="points" label="积分" width="120" />
            <template #empty><ElysiaEmpty text="暂无排行数据~" mood="neutral" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 新增规则 -->
    <el-dialog v-model="ruleDialog" title="新增积分规则" width="460px">
      <el-form :model="ruleForm" label-width="90px">
        <el-form-item label="规则名称"><el-input v-model="ruleForm.name" /></el-form-item>
        <el-form-item label="积分"><el-input-number v-model="ruleForm.points" :min="1" /></el-form-item>
        <el-form-item label="说明"><el-input v-model="ruleForm.description" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="ruleDialog = false">取消</el-button>
        <el-button type="primary" @click="doCreateRule">确定</el-button>
      </template>
    </el-dialog>

    <!-- 手动加减分 -->
    <el-dialog v-model="adjustDialog" title="手动加减分" width="440px">
      <el-form :model="adjustForm" label-width="80px">
        <el-form-item label="用户ID"><el-input v-model="adjustForm.userId" /></el-form-item>
        <el-form-item label="分值"><el-input-number v-model="adjustForm.points" /></el-form-item>
        <el-form-item label="理由"><el-input v-model="adjustForm.reason" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustDialog = false">取消</el-button>
        <el-button type="primary" @click="doAdjust">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Edit } from '@element-plus/icons-vue'
import { myPoints, myPointLogs, listPointRules, createPointRule, ranking, adjustPoint } from '@/api/point'
import { useUserStore } from '@/store/user'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const tab = ref('mine')

const balance = ref(0)
const myLogs = ref([])
const myLogsLoading = ref(false)

const rules = ref([])
const rulesLoading = ref(false)
const rankingList = ref([])
const rankingLoading = ref(false)

const ruleDialog = ref(false)
const ruleForm = reactive({ name: '', points: 1, description: '' })
const adjustDialog = ref(false)
const adjustForm = reactive({ userId: '', points: 0, reason: '' })

async function loadMine() {
  balance.value = (await myPoints()).data?.balance ?? 0
  myLogsLoading.value = true
  try {
    myLogs.value = (await myPointLogs({ pageNum: 1, pageSize: 100 })).data.list
  } finally {
    myLogsLoading.value = false
  }
}

async function loadClub() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  rulesLoading.value = true
  rankingLoading.value = true
  try {
    rules.value = (await listPointRules(clubId)).data
    rankingList.value = (await ranking(clubId, { pageNum: 1, pageSize: 100 })).data.list
  } finally {
    rulesLoading.value = false
    rankingLoading.value = false
  }
}

function openRuleCreate() {
  ruleForm.name = ''
  ruleForm.points = 1
  ruleForm.description = ''
  ruleDialog.value = true
}

async function doCreateRule() {
  const clubId = userStore.currentClubId
  await createPointRule(clubId, { ...ruleForm })
  ElMessage.success('规则已创建')
  ruleDialog.value = false
  loadClub()
}

function openAdjust() {
  adjustForm.userId = ''
  adjustForm.points = 0
  adjustForm.reason = ''
  adjustDialog.value = true
}

async function doAdjust() {
  const clubId = userStore.currentClubId
  await adjustPoint(clubId, { ...adjustForm })
  ElMessage.success('已调整积分')
  adjustDialog.value = false
  loadClub()
}

onMounted(() => {
  loadMine()
  loadClub()
})
</script>

<style scoped lang="scss">
.card-header { display: flex; align-items: center; justify-content: space-between; }
.balance-card {
  .balance { text-align: center; padding: 12px 0; }
  .balance-label { font-size: 14px; color: #909399; }
  .balance-value { font-size: 42px; font-weight: 700; color: #6e4e8e; margin-top: 6px; }
}
</style>
