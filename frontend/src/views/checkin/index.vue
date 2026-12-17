<template>
  <div class="checkin-page">
    <!-- 选择活动 + 生成签到码 -->
    <el-card shadow="never" style="margin-bottom:16px">
      <template #header>签到码</template>
      <div class="code-bar">
        <el-select
          v-model="activityId"
          filterable
          placeholder="选择活动"
          style="width: 320px"
          @change="loadCheckins"
        >
          <el-option v-for="a in activities" :key="a.id" :label="`#${a.id} ${a.title}`" :value="a.id" />
        </el-select>
        <el-button type="primary" :icon="Key" :disabled="!activityId" @click="doGenerate">生成签到码</el-button>
      </div>

      <el-alert
        v-if="token"
        type="success"
        :closable="false"
        show-icon
        style="margin-top:14px"
      >
        <template #title>
          <div class="token-row">
            <span class="token-text">{{ token }}</span>
            <el-button link type="primary" :icon="CopyDocument" @click="copyToken">复制</el-button>
          </div>
        </template>
        <template #default>请在大屏展示该签到码，跑友扫码即可签到 ♪</template>
      </el-alert>
    </el-card>

    <!-- 签到名单 -->
    <el-card shadow="never">
      <template #header>
        <div class="card-header">
          <span>签到名单</span>
          <el-button type="warning" :icon="Plus" :disabled="!activityId" @click="openSupplement">补签</el-button>
        </div>
      </template>
      <el-table :data="list" v-loading="loading" border stripe>
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="checkinTime" label="签到时间" min-width="170" />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="row.status === 1 ? 'success' : 'warning'" size="small">
              {{ row.status === 1 ? '正常' : '迟到' }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column label="来源" width="100">
          <template #default="{ row }">
            <el-tag :type="row.source === 1 ? 'primary' : 'info'" size="small">
              {{ row.source === 1 ? '扫码' : '补签' }}
            </el-tag>
          </template>
        </el-table-column>
        <template #empty><ElysiaEmpty text="暂无签到记录，生成签到码开始签到吧~" mood="neutral" /></template>
      </el-table>
    </el-card>

    <!-- 补签弹窗 -->
    <el-dialog v-model="supplementDialog" title="补签" width="440px">
      <el-form :model="supplementForm" label-width="80px">
        <el-form-item label="用户ID"><el-input v-model="supplementForm.userId" /></el-form-item>
        <el-form-item label="补签理由"><el-input v-model="supplementForm.reason" type="textarea" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="supplementDialog = false">取消</el-button>
        <el-button type="primary" @click="doSupplement">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Key, Plus, CopyDocument } from '@element-plus/icons-vue'
import { pageActivities } from '@/api/activity'
import { generateCheckinCode, pageCheckins, supplement } from '@/api/checkin'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const loading = ref(false)
const activities = ref([])
const activityId = ref(null)
const token = ref('')
const list = ref([])
const supplementDialog = ref(false)
const supplementForm = reactive({ userId: '', reason: '' })

async function loadActivities() {
  activities.value = (await pageActivities({ pageNum: 1, pageSize: 100 })).data.list
}

async function loadCheckins() {
  if (!activityId.value) return
  loading.value = true
  try {
    list.value = (await pageCheckins(activityId.value, { pageNum: 1, pageSize: 100 })).data.list
  } finally {
    loading.value = false
  }
}

async function doGenerate() {
  const res = await generateCheckinCode(activityId.value)
  token.value = res.data?.token || res.data
  ElMessage.success('签到码已生成')
}

async function copyToken() {
  try {
    await navigator.clipboard.writeText(token.value)
    ElMessage.success('已复制到剪贴板')
  } catch (e) {
    ElMessage.info(token.value)
  }
}

function openSupplement() {
  supplementForm.userId = ''
  supplementForm.reason = ''
  supplementDialog.value = true
}

async function doSupplement() {
  await supplement(activityId.value, { ...supplementForm })
  ElMessage.success('补签成功')
  supplementDialog.value = false
  loadCheckins()
}

onMounted(loadActivities)
</script>

<style scoped lang="scss">
.code-bar { display: flex; align-items: center; gap: 12px; }
.card-header { display: flex; align-items: center; justify-content: space-between; }
.token-row { display: flex; align-items: center; gap: 8px; }
.token-text { font-size: 18px; font-weight: 700; letter-spacing: 2px; color: #6e4e8e; }
</style>
