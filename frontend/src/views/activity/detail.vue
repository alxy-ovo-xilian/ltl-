<template>
  <div class="activity-detail">
    <el-page-header @back="$router.back()" content="活动详情" style="margin-bottom:16px" />

    <el-card shadow="never" v-if="act">
      <div class="head">
        <div>
          <h2>{{ act.title }}</h2>
          <el-tag :type="statusType(act.status)" size="small">{{ statusText(act.status) }}</el-tag>
          <el-tag size="small" type="info" style="margin-left:8px">名额 {{ act.enrolledCount }}/{{ act.quota }}</el-tag>
        </div>
        <div>
          <el-button v-if="act.status===2" type="primary" @click="openSignup">立即报名</el-button>
        </div>
      </div>
      <el-descriptions :column="2" border style="margin-top:16px">
        <el-descriptions-item label="开始时间">{{ act.startTime }}</el-descriptions-item>
        <el-descriptions-item label="结束时间">{{ act.endTime }}</el-descriptions-item>
        <el-descriptions-item label="报名截止">{{ act.signDeadline }}</el-descriptions-item>
        <el-descriptions-item label="集合地点">{{ act.placeName }}</el-descriptions-item>
        <el-descriptions-item label="报名费">￥{{ act.feeAmount }}</el-descriptions-item>
        <el-descriptions-item label="活动说明">{{ act.description || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card shadow="never" style="margin-top:16px">
      <template #header>报名名单</template>
      <el-table :data="signups" border stripe>
        <el-table-column prop="userId" label="用户ID" width="90" />
        <el-table-column prop="groupName" label="配速分组" width="130" />
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="['info','success','','warning'][row.status]" size="small">
              {{ ['已取消','已报名','已签到','缺席'][row.status] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="emergencyName" label="紧急联系人" width="130" />
        <el-table-column prop="emergencyPhone" label="联系电话" width="130" />
        <template #empty><ElysiaEmpty text="还没有人报名，快来当第一个吧♪" /></template>
      </el-table>
      
    </el-card>

    <!-- 报名弹窗 -->
    <el-dialog v-model="signupDialog" title="活动报名" width="460px">
      <el-form :model="signupForm" label-width="90px">
        <el-form-item label="紧急联系人"><el-input v-model="signupForm.emergencyName" /></el-form-item>
        <el-form-item label="联系电话"><el-input v-model="signupForm.emergencyPhone" /></el-form-item>
        <el-form-item label="健康承诺">
          <el-checkbox v-model="signupForm.healthPromise">本人健康状况良好，自愿参加</el-checkbox>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="signupDialog=false">取消</el-button>
        <el-button type="primary" @click="doSignup">确认报名</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getActivity, signup, pageSignups } from '@/api/activity'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const route = useRoute()
const id = route.params.id
const act = ref(null)
const signups = ref([])
const signupDialog = ref(false)
const signupForm = reactive({ emergencyName: '', emergencyPhone: '', healthPromise: true })

const statusMap = { 0:'草稿',1:'待审核',2:'报名中',3:'报名截止',4:'进行中',5:'已结束',6:'已取消',7:'审核驳回' }
const statusText = s => statusMap[s] || s
const statusType = s => ['info','warning','success','','primary','','info','danger'][s] || 'info'

async function loadAll() {
  act.value = (await getActivity(id)).data
  signups.value = (await pageSignups(id, { pageNum: 1, pageSize: 100 })).data.list
}
function openSignup() { signupDialog.value = true }
async function doSignup() {
  try {
    await signup(id, signupForm)
    ElMessage.success('报名成功')
    signupDialog.value = false
    loadAll()
  } catch (e) {
    // 名额满等由拦截器提示
    signupDialog.value = false
  }
}
onMounted(loadAll)
</script>

<style scoped lang="scss">
.head { display: flex; align-items: center; justify-content: space-between; }
.head h2 { margin: 0 0 8px; }
</style>
