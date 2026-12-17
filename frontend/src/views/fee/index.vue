<template>
  <div class="fee-page">
    <el-tabs v-model="tab">
      <!-- 我的账单 -->
      <el-tab-pane label="我的账单" name="mine">
        <el-card shadow="never">
          <el-table :data="myList" v-loading="myLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="itemName" label="收费项目" min-width="140" />
            <el-table-column prop="amount" label="金额" width="110">
              <template #default="{ row }">￥{{ row.amount }}</template>
            </el-table-column>
            <el-table-column prop="paidAmount" label="已缴" width="110">
              <template #default="{ row }">￥{{ row.paidAmount }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="billStatusType(row.status)" size="small">{{ billStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 0 || row.status === 1"
                  link type="primary" size="small"
                  @click="openPay(row)"
                >缴费</el-button>
              </template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无账单，跑起来也要记得缴费哦~" mood="tea" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 跑团费用（团长） -->
      <el-tab-pane label="跑团费用" name="club">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>账单管理</span>
              <div>
                <el-button type="primary" :icon="Coin" @click="doGenerateBills">生成会费应收</el-button>
                <el-button type="warning" :icon="Warning" @click="openArrears">欠费名单</el-button>
              </div>
            </div>
          </template>
          <el-table :data="clubList" v-loading="clubLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="userId" label="用户ID" width="100" />
            <el-table-column prop="itemName" label="收费项目" min-width="140" />
            <el-table-column prop="amount" label="金额" width="110">
              <template #default="{ row }">￥{{ row.amount }}</template>
            </el-table-column>
            <el-table-column prop="paidAmount" label="已缴" width="110">
              <template #default="{ row }">￥{{ row.paidAmount }}</template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="billStatusType(row.status)" size="small">{{ billStatusText(row.status) }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="140" fixed="right">
              <template #default="{ row }">
                <el-button
                  v-if="row.status === 0 || row.status === 1"
                  link type="success" size="small"
                  @click="openOffline(row)"
                >线下收款</el-button>
              </template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无账单，先「生成会费应收」吧~" mood="neutral" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 缴费弹窗 -->
    <el-dialog v-model="payDialog" title="缴费" width="400px">
      <el-form :model="payForm" label-width="80px">
        <el-form-item label="账单金额">￥{{ payTarget?.amount }}</el-form-item>
        <el-form-item label="已缴金额">￥{{ payTarget?.paidAmount }}</el-form-item>
        <el-form-item label="缴费金额"><el-input-number v-model="payForm.amount" :min="0.01" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payDialog = false">取消</el-button>
        <el-button type="primary" @click="doPay">确认缴费</el-button>
      </template>
    </el-dialog>

    <!-- 线下收款弹窗 -->
    <el-dialog v-model="offlineDialog" title="线下收款" width="400px">
      <el-form :model="offlineForm" label-width="80px">
        <el-form-item label="账单金额">￥{{ offlineTarget?.amount }}</el-form-item>
        <el-form-item label="收款金额"><el-input-number v-model="offlineForm.amount" :min="0.01" :precision="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="offlineDialog = false">取消</el-button>
        <el-button type="primary" @click="doOffline">确认收款</el-button>
      </template>
    </el-dialog>

    <!-- 欠费名单 -->
    <el-dialog v-model="arrearsDialog" title="欠费名单" width="560px">
      <el-table :data="arrearsList" v-loading="arrearsLoading" border stripe>
        <el-table-column prop="userId" label="用户ID" width="100" />
        <el-table-column prop="nickname" label="昵称" min-width="120" />
        <el-table-column prop="arrearsAmount" label="欠费金额" width="120">
          <template #default="{ row }">￥{{ row.arrearsAmount }}</template>
        </el-table-column>
        <template #empty><ElysiaEmpty text="太棒啦，没有人欠费~" mood="tea" /></template>
      </el-table>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { Coin, Warning } from '@element-plus/icons-vue'
import { myBills, pageBills, generateBills, payBill, offlinePay, arrears } from '@/api/fee'
import { useUserStore } from '@/store/user'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const tab = ref('mine')

// 我的账单
const myLoading = ref(false)
const myList = ref([])
// 跑团账单
const clubLoading = ref(false)
const clubList = ref([])

const payDialog = ref(false)
const payTarget = ref(null)
const payForm = reactive({ amount: 0 })
const offlineDialog = ref(false)
const offlineTarget = ref(null)
const offlineForm = reactive({ amount: 0 })
const arrearsDialog = ref(false)
const arrearsLoading = ref(false)
const arrearsList = ref([])

const billStatusText = s => ['待缴', '部分', '已缴'][s] || s
const billStatusType = s => ['danger', 'warning', 'success'][s] || 'info'

async function loadMine() {
  myLoading.value = true
  try {
    myList.value = (await myBills({ pageNum: 1, pageSize: 100 })).data.list
  } finally {
    myLoading.value = false
  }
}

async function loadClub() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  clubLoading.value = true
  try {
    clubList.value = (await pageBills(clubId, { pageNum: 1, pageSize: 100 })).data.list
  } finally {
    clubLoading.value = false
  }
}

function openPay(row) {
  payTarget.value = row
  payForm.amount = 0
  payDialog.value = true
}

async function doPay() {
  await payBill(payTarget.value.id, { amount: payForm.amount })
  ElMessage.success('缴费成功')
  payDialog.value = false
  loadMine()
}

async function doGenerateBills() {
  const clubId = userStore.currentClubId
  if (!clubId) return ElMessage.warning('请先选择当前跑团')
  await generateBills(clubId)
  ElMessage.success('已生成会费应收')
  loadClub()
}

function openOffline(row) {
  offlineTarget.value = row
  offlineForm.amount = 0
  offlineDialog.value = true
}

async function doOffline() {
  await offlinePay(offlineTarget.value.id, { amount: offlineForm.amount })
  ElMessage.success('线下收款成功')
  offlineDialog.value = false
  loadClub()
}

async function openArrears() {
  const clubId = userStore.currentClubId
  if (!clubId) return ElMessage.warning('请先选择当前跑团')
  arrearsDialog.value = true
  arrearsLoading.value = true
  try {
    arrearsList.value = (await arrears(clubId)).data
  } finally {
    arrearsLoading.value = false
  }
}

onMounted(() => {
  loadMine()
  loadClub()
})
</script>

<style scoped lang="scss">
.card-header { display: flex; align-items: center; justify-content: space-between; }
</style>
