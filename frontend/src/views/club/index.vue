<template>
  <div class="club-page">
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>跑团广场</span>
          <el-button type="primary" :icon="Plus" @click="createDialog = true">创建跑团</el-button>
        </div>
      </template>

      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="id" label="ID" width="70" />
        <el-table-column prop="name" label="跑团名称" min-width="140" />
        <el-table-column prop="city" label="城市" width="100" />
        <el-table-column prop="usualPlace" label="常跑地点" min-width="140" />
        <el-table-column label="审核状态" width="110">
          <template #default="{ row }">
            <el-tag :type="['warning','success','danger'][row.auditStatus]" size="small">
              {{ ['待审核','已通过','已驳回'][row.auditStatus] }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="220" fixed="right">
          <template #default="{ row }">
            <el-button link type="primary" size="small" @click="$router.push(`/club/detail/${row.id}`)">详情</el-button>
            <el-button v-if="row.auditStatus === 1" link type="success" size="small" @click="openApply(row)">申请加入</el-button>
          </template>
        </el-table-column>
        <template #empty><ElysiaEmpty text="暂时没有跑团，创建一个吧♪" /></template>
      </el-table>
      
    </el-card>

    <!-- 创建跑团 -->
    <el-dialog v-model="createDialog" title="创建跑团" width="500px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="跑团名称"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="所在城市"><el-input v-model="form.city" /></el-form-item>
        <el-form-item label="常跑地点"><el-input v-model="form.usualPlace" /></el-form-item>
        <el-form-item label="加入方式">
          <el-select v-model="form.joinType">
            <el-option label="申请审核" :value="1" />
            <el-option label="邀请码" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="简介"><el-input v-model="form.intro" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createDialog = false">取消</el-button>
        <el-button type="primary" @click="doCreate">确定</el-button>
      </template>
    </el-dialog>

    <!-- 申请加入 -->
    <el-dialog v-model="applyDialog" title="申请加入跑团" width="420px">
      <el-form :model="applyForm" label-width="80px">
        <el-form-item label="申请说明"><el-input v-model="applyForm.applyRemark" type="textarea" placeholder="简单介绍一下自己" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyDialog = false">取消</el-button>
        <el-button type="primary" @click="doApply">提交申请</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus } from '@element-plus/icons-vue'
import { pageClubs, createClub, applyJoin } from '@/api/club'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const loading = ref(false)
const list = ref([])
const createDialog = ref(false)
const applyDialog = ref(false)
const applyClubId = ref(null)
const form = reactive({ name: '', city: '', usualPlace: '', joinType: 1, intro: '' })
const applyForm = reactive({ applyRemark: '' })

async function loadData() {
  loading.value = true
  try {
    const res = await pageClubs({ pageNum: 1, pageSize: 50 })
    list.value = res.data.list
  } finally { loading.value = false }
}

async function doCreate() {
  await createClub(form)
  ElMessage.success('创建成功，等待管理员审核')
  createDialog.value = false
  loadData()
}

function openApply(row) {
  applyClubId.value = row.id
  applyForm.applyRemark = ''
  applyDialog.value = true
}

async function doApply() {
  await applyJoin(applyClubId.value, applyForm)
  ElMessage.success('申请已提交，等待团长审核')
  applyDialog.value = false
}

onMounted(loadData)
</script>

<style scoped lang="scss">
.card-header { display: flex; align-items: center; justify-content: space-between; }
</style>
