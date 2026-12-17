<template>
  <div class="activity-page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>活动管理</span>
          <el-button type="primary" :icon="Plus" @click="openCreate">发布活动</el-button>
        </div>
      </template>
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="title" label="活动标题" min-width="160" />
        <el-table-column prop="startTime" label="开始时间" width="170" />
        <el-table-column label="名额" width="110">
          <template #default="{ row }">{{ row.enrolledCount }} / {{ row.quota }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="statusType(row.status)" size="small">{{ statusText(row.status) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="260" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="$router.push(`/activity/detail/${row.id}`)">详情</el-button>
            <el-button v-if="row.status===0 || row.status===7" link type="warning" size="small" @click="doSubmit(row.id)">提交审核</el-button>
            <el-button v-if="row.status===1" link type="success" size="small" @click="doAudit(row.id,true)">通过</el-button>
            <el-button v-if="row.status===1" link type="danger" size="small" @click="doAudit(row.id,false)">驳回</el-button>
            <el-button v-if="row.status===2||row.status===3" link type="danger" size="small" @click="doCancel(row.id)">取消</el-button>
          </template>
        </el-table-column>
        <template #empty><ElysiaEmpty text="暂时没有活动，发布一个吧♪" /></template>
      </el-table>
      
    </el-card>

    <!-- 发布活动 -->
    <el-dialog v-model="createDialog" title="发布活动" width="620px">
      <el-form :model="form" label-width="100px">
        <el-form-item label="活动标题"><el-input v-model="form.title" /></el-form-item>
        <el-form-item label="所属跑团">
          <el-select v-model="form.clubId" placeholder="选择跑团">
            <el-option v-for="c in clubs" :key="c.id" :label="c.name" :value="c.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="活动类型">
          <el-select v-model="form.typeCode">
            <el-option label="例跑" value="1" /><el-option label="周末拉练" value="2" /><el-option label="赛事陪跑" value="3" />
          </el-select>
        </el-form-item>
        <el-form-item label="开始时间">
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="结束时间">
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="报名截止">
          <el-date-picker v-model="form.signDeadline" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" />
        </el-form-item>
        <el-form-item label="集合地点"><el-input v-model="form.placeName" /></el-form-item>
        <el-form-item label="名额上限"><el-input-number v-model="form.quota" :min="1" /></el-form-item>
        <el-form-item label="报名费"><el-input-number v-model="form.feeAmount" :min="0" :precision="2" /></el-form-item>
        <el-form-item label="活动说明"><el-input v-model="form.description" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog=false">取消</el-button>
        <el-button type="primary" @click="doCreate">保存草稿</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageActivities, createActivity, submitActivity, auditActivity, cancelActivity } from '@/api/activity'
import { pageClubs } from '@/api/club'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const loading = ref(false)
const list = ref([])
const clubs = ref([])
const createDialog = ref(false)
const form = reactive({ title: '', clubId: null, typeCode: '1', startTime: '', endTime: '', signDeadline: '', placeName: '', quota: 30, feeAmount: 0, description: '' })

const statusMap = { 0:'草稿',1:'待审核',2:'报名中',3:'报名截止',4:'进行中',5:'已结束',6:'已取消',7:'审核驳回' }
const statusText = s => statusMap[s] || s
const statusType = s => ['info','warning','success','','primary','','info','danger'][s] || 'info'

async function loadData() {
  loading.value = true
  try { list.value = (await pageActivities({ pageNum: 1, pageSize: 50 })).data.list }
  finally { loading.value = false }
}
async function loadClubs() {
  clubs.value = (await pageClubs({ pageNum: 1, pageSize: 50 })).data.list
}
function openCreate() { loadClubs(); createDialog.value = true }
async function doCreate() {
  await createActivity({ activity: { ...form } })
  ElMessage.success('已保存为草稿')
  createDialog.value = false
  loadData()
}
async function doSubmit(id) { await submitActivity(id); ElMessage.success('已提交审核'); loadData() }
async function doAudit(id, pass) { await auditActivity(id, pass); ElMessage.success(pass?'已通过':'已驳回'); loadData() }
async function doCancel(id) {
  await ElMessageBox.confirm('确定取消该活动？','提示',{type:'warning'})
  await cancelActivity(id); ElMessage.success('已取消'); loadData()
}
onMounted(loadData)
</script>

<style scoped lang="scss">
.card-header { display: flex; align-items: center; justify-content: space-between; }
</style>
