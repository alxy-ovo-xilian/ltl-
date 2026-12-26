<template>
  <div class="page-shell fee-page">
    <PageHeader title="费用管理" description="查看并缴纳个人账单；团长可生成本团应收、登记线下收款并维护收费项目。" />

    <el-card shadow="never" class="tabs-card">
      <el-tabs v-model="tab">
        <!-- 我的账单 -->
        <el-tab-pane label="我的账单" name="mine">
          <div class="summary-grid">
            <div class="status-card">
              <span class="status-card__label">待缴金额</span>
              <span class="status-card__value" :class="{ negative: myUnpaidTotal > 0 }">{{ formatMoney(myUnpaidTotal) }}</span>
              <span class="status-card__hint">共 {{ myUnpaidCount }} 笔账单待处理</span>
            </div>
            <div class="status-card">
              <span class="status-card__label">已缴金额</span>
              <span class="status-card__value positive">{{ formatMoney(myPaidTotal) }}</span>
              <span class="status-card__hint">历史累计实缴</span>
            </div>
            <div class="status-card">
              <span class="status-card__label">账单总数</span>
              <span class="status-card__value">{{ myList.length }}<small>笔</small></span>
              <span class="status-card__hint">包含已缴清、已退费等记录</span>
            </div>
          </div>

          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <el-select v-model="myStatusFilter" size="small" class="status-filter" aria-label="筛选我的账单状态">
                <el-option label="全部状态" value="" />
                <el-option v-for="(item, key) in BILL_STATUS" :key="key" :label="item.text" :value="Number(key)" />
              </el-select>
            </div>
            <div class="toolbar__right">
              <el-button :icon="Refresh" size="small" @click="loadMine">刷新账单</el-button>
              <span class="result-count">共 {{ filteredMyList.length }} 笔</span>
            </div>
          </div>

          <el-table :data="filteredMyList" v-loading="myLoading">
            <el-table-column label="收费项目" min-width="180">
              <template #default="{ row }">
                <div class="bill-item">
                  <span class="bill-item__name">{{ itemName(row.itemId) }}</span>
                  <span class="cell-sub">账单 #{{ row.id }}<template v-if="row.periodKey"> · 账期 {{ row.periodKey }}</template></span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="应收金额" width="120" align="right" header-align="right">
              <template #default="{ row }"><span class="amount-col">{{ formatMoney(row.amount) }}</span></template>
            </el-table-column>
            <el-table-column label="已缴金额" width="120" align="right" header-align="right">
              <template #default="{ row }"><span class="amount-col is-muted">{{ formatMoney(row.paidAmount) }}</span></template>
            </el-table-column>
            <el-table-column label="待缴金额" width="120" align="right" header-align="right">
              <template #default="{ row }">
                <span class="amount-col" :class="remaining(row) > 0 ? 'negative' : 'is-muted'">{{ formatMoney(remaining(row)) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="112">
              <template #default="{ row }">
                <el-tag :type="billStatus(row.status).type" size="small"><span class="tag-dot"></span>{{ billStatus(row.status).text }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createTime" label="生成时间" min-width="150">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="96" fixed="right">
              <template #default="{ row }">
                <el-button v-if="[0, 1].includes(row.status)" type="primary" size="small" :disabled="remaining(row) <= 0" @click="openPay(row)">缴费</el-button>
                <span v-else class="text-mute">—</span>
              </template>
            </el-table-column>
            <template #empty>
              <ElysiaEmpty
                :text="myStatusFilter !== '' ? '当前状态下没有账单' : '暂无账单，跑起来也要记得缴费哦~'"
                :hint="myStatusFilter !== '' ? '切换其他状态看看' : '团长生成应收后会显示在这里'"
                mood="tea"
                compact
              />
            </template>
          </el-table>
        </el-tab-pane>

        <!-- 跑团账单（团长） -->
        <el-tab-pane v-if="isManager" label="跑团账单" name="club">
          <el-alert
            v-if="!hasMembershipItem"
            type="warning"
            :closable="false"
            show-icon
            class="fee-alert"
            title="尚未配置会费收费项目，无法生成会费应收"
          >
            <template #default>
              请先到「收费项目」标签页新增一个类型为「会费」的项目并设置全团收费标准。
              <el-button link type="primary" @click="tab = 'items'">去配置收费项目</el-button>
            </template>
          </el-alert>

          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <el-select v-model="clubQuery.status" placeholder="全部状态" clearable class="status-filter" @change="handleClubStatusChange">
                <el-option label="全部状态" value="" />
                <el-option v-for="(item, key) in BILL_STATUS" :key="key" :label="item.text" :value="Number(key)" />
              </el-select>
            </div>
            <div class="toolbar__right">
              <el-button type="primary" :icon="Coin" :loading="generatingBills" @click="doGenerateBills">生成会费应收</el-button>
              <el-button type="warning" plain :icon="Warning" @click="openArrears">欠费名单</el-button>
            </div>
          </div>

          <el-table :data="clubList" v-loading="clubLoading">
            <el-table-column label="缴费成员" min-width="160">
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
            <el-table-column label="收费项目" min-width="150">
              <template #default="{ row }">
                <div class="bill-item">
                  <span class="bill-item__name">{{ itemName(row.itemId) }}</span>
                  <span class="cell-sub">账单 #{{ row.id }}<template v-if="row.periodKey"> · {{ row.periodKey }}</template></span>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="应收金额" width="116" align="right" header-align="right">
              <template #default="{ row }"><span class="amount-col">{{ formatMoney(row.amount) }}</span></template>
            </el-table-column>
            <el-table-column label="已缴金额" width="116" align="right" header-align="right">
              <template #default="{ row }"><span class="amount-col is-muted">{{ formatMoney(row.paidAmount) }}</span></template>
            </el-table-column>
            <el-table-column label="待缴金额" width="116" align="right" header-align="right">
              <template #default="{ row }">
                <span class="amount-col" :class="remaining(row) > 0 ? 'negative' : 'is-muted'">{{ formatMoney(remaining(row)) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="110">
              <template #default="{ row }">
                <el-tag :type="billStatus(row.status).type" size="small"><span class="tag-dot"></span>{{ billStatus(row.status).text }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="116" fixed="right">
              <template #default="{ row }">
                <el-button v-if="[0, 1].includes(row.status)" link type="primary" size="small" @click="openOffline(row)">线下收款</el-button>
                <span v-else class="text-mute">—</span>
              </template>
            </el-table-column>
            <template #empty>
              <ElysiaEmpty text="暂无账单" hint="配置会费项目与标准后，点击「生成会费应收」" mood="neutral" compact />
            </template>
          </el-table>

          <div v-if="clubTotal > clubQuery.pageSize" class="pagination-wrap">
            <el-pagination
              v-model:current-page="clubQuery.pageNum"
              v-model:page-size="clubQuery.pageSize"
              :total="clubTotal"
              :page-sizes="[10, 20, 50]"
              layout="total, sizes, prev, pager, next"
              @size-change="handleClubSizeChange"
              @current-change="loadClub"
            />
          </div>
        </el-tab-pane>

        <!-- 收费项目（团长） -->
        <el-tab-pane v-if="isManager" label="收费项目" name="items">
          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <span class="section-sub">会费项目需设置全团收费标准后，才能生成会费应收。</span>
            </div>
            <div class="toolbar__right">
              <el-button type="primary" :icon="Plus" @click="openItemCreate">新增收费项目</el-button>
            </div>
          </div>

          <el-table :data="feeItems" v-loading="itemsLoading">
            <el-table-column prop="id" label="ID" width="76" />
            <el-table-column prop="itemName" label="项目名称" min-width="180" />
            <el-table-column label="项目类型" width="130">
              <template #default="{ row }">
                <el-tag :type="row.itemType === 1 ? 'warning' : row.itemType === 2 ? 'primary' : 'info'" size="small">
                  {{ feeItemTypeLabel(row.itemType) }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="openStandard(row)">配置收费标准</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <ElysiaEmpty text="还没有收费项目" hint="点击「新增收费项目」开始配置会费或其他费用" mood="neutral" compact />
            </template>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 缴费弹窗 -->
    <el-dialog v-model="payDialog" title="缴纳账单" width="460px" append-to-body :close-on-click-modal="false">
      <div v-if="payTarget" class="bill-target">
        <div class="bill-target__row"><span>收费项目</span><strong>{{ itemName(payTarget.itemId) }}</strong></div>
        <div class="bill-target__amounts">
          <div><span>应收</span><strong>{{ formatMoney(payTarget.amount) }}</strong></div>
          <div><span>已缴</span><strong>{{ formatMoney(payTarget.paidAmount) }}</strong></div>
          <div class="highlight"><span>待缴</span><strong>{{ formatMoney(remaining(payTarget)) }}</strong></div>
        </div>
      </div>
      <el-form ref="payFormRef" :model="payForm" :rules="payRules" label-position="top">
        <el-form-item label="本次缴费金额（元）" prop="amount">
          <el-input-number v-model="payForm.amount" :min="0.01" :max="payMax" :precision="2" :step="1" />
        </el-form-item>
        <p class="helper-text">支持部分缴费，本次最多可缴 {{ formatMoney(payMax) }}。</p>
      </el-form>
      <template #footer>
        <el-button @click="payDialog = false">取消</el-button>
        <el-button type="primary" :loading="paying" @click="doPay">确认缴费</el-button>
      </template>
    </el-dialog>

    <!-- 线下收款弹窗 -->
    <el-dialog v-model="offlineDialog" title="登记线下收款" width="460px" append-to-body :close-on-click-modal="false">
      <div v-if="offlineTarget" class="bill-target">
        <div class="bill-target__row"><span>缴费成员</span><strong>{{ memberName(offlineTarget) }}</strong></div>
        <div class="bill-target__row"><span>收费项目</span><strong>{{ itemName(offlineTarget.itemId) }}</strong></div>
        <div class="bill-target__amounts">
          <div><span>应收</span><strong>{{ formatMoney(offlineTarget.amount) }}</strong></div>
          <div><span>已缴</span><strong>{{ formatMoney(offlineTarget.paidAmount) }}</strong></div>
          <div class="highlight"><span>待缴</span><strong>{{ formatMoney(remaining(offlineTarget)) }}</strong></div>
        </div>
      </div>
      <el-form ref="offlineFormRef" :model="offlineForm" :rules="offlineRules" label-position="top">
        <el-form-item label="本次收款金额（元）" prop="amount">
          <el-input-number v-model="offlineForm.amount" :min="0.01" :max="offlineMax" :precision="2" :step="1" />
        </el-form-item>
        <p class="helper-text">用于登记线下已收到的现金或转账，本次最多可收 {{ formatMoney(offlineMax) }}。</p>
      </el-form>
      <template #footer>
        <el-button @click="offlineDialog = false">取消</el-button>
        <el-button type="primary" :loading="offlining" @click="doOffline">确认收款</el-button>
      </template>
    </el-dialog>

    <!-- 欠费名单 -->
    <el-dialog v-model="arrearsDialog" title="欠费名单" width="700px" append-to-body>
      <div class="arrears-summary">当前共有 <strong>{{ arrearsList.length }}</strong> 笔欠费账单，请及时提醒相关成员。</div>
      <el-table :data="arrearsList" v-loading="arrearsLoading" max-height="400">
        <el-table-column label="缴费成员" min-width="150">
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
        <el-table-column label="收费项目" min-width="130">
          <template #default="{ row }">{{ itemName(row.itemId) }}</template>
        </el-table-column>
        <el-table-column label="账期" width="100">
          <template #default="{ row }">{{ row.periodKey || '—' }}</template>
        </el-table-column>
        <el-table-column label="欠费金额" width="120" align="right" header-align="right">
          <template #default="{ row }"><span class="amount-col negative">{{ formatMoney(remaining(row)) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }"><el-tag :type="billStatus(row.status).type" size="small">{{ billStatus(row.status).text }}</el-tag></template>
        </el-table-column>
        <template #empty><ElysiaEmpty text="太棒啦，目前没有欠费账单~" mood="tea" compact /></template>
      </el-table>
    </el-dialog>

    <!-- 新增收费项目 -->
    <el-dialog v-model="itemDialog" title="新增收费项目" width="520px" append-to-body :close-on-click-modal="false">
      <el-form ref="itemFormRef" :model="itemForm" :rules="itemRules" label-position="top">
        <div class="form-section-title">项目信息</div>
        <div class="form-grid">
          <el-form-item label="项目名称" prop="itemName">
            <el-input v-model="itemForm.itemName" placeholder="例如：2026年度会费" maxlength="50" />
          </el-form-item>
          <el-form-item label="项目类型" prop="itemType">
            <el-select v-model="itemForm.itemType" style="width: 100%">
              <el-option label="会费" :value="1" />
              <el-option label="活动报名费" :value="2" />
              <el-option label="其他" :value="3" />
            </el-select>
          </el-form-item>
        </div>
        <div class="form-section-title">收费标准（可选）</div>
        <div class="form-grid">
          <el-form-item label="收费金额（元）" prop="amount">
            <el-input-number v-model="itemForm.amount" :min="0.01" :precision="2" :step="5" placeholder="留空可稍后配置" />
          </el-form-item>
          <el-form-item label="收费周期" prop="period">
            <el-select v-model="itemForm.period" style="width: 100%">
              <el-option label="按月" :value="1" />
              <el-option label="按季度" :value="2" />
              <el-option label="按年" :value="3" />
            </el-select>
          </el-form-item>
        </div>
        <p class="helper-text">收费标准默认面向全团成员；设置金额后立即生效。</p>
      </el-form>
      <template #footer>
        <el-button @click="itemDialog = false">取消</el-button>
        <el-button type="primary" :loading="itemSubmitting" @click="doCreateItem">创建项目</el-button>
      </template>
    </el-dialog>

    <!-- 配置收费标准 -->
    <el-dialog v-model="standardDialog" title="配置收费标准" width="480px" append-to-body :close-on-click-modal="false">
      <div v-if="standardTarget" class="bill-target">
        <div class="bill-target__row"><span>收费项目</span><strong>{{ standardTarget.itemName }}</strong></div>
        <div class="bill-target__row"><span>项目类型</span><span>{{ feeItemTypeLabel(standardTarget.itemType) }}</span></div>
      </div>
      <el-alert type="info" :closable="false" show-icon class="fee-alert" title="保存后将覆盖该项目原有的全团收费标准" />
      <el-form ref="standardFormRef" :model="standardForm" :rules="standardRules" label-position="top">
        <div class="form-grid">
          <el-form-item label="收费金额（元）" prop="amount">
            <el-input-number v-model="standardForm.amount" :min="0.01" :precision="2" :step="5" />
          </el-form-item>
          <el-form-item label="收费周期" prop="period">
            <el-select v-model="standardForm.period" style="width: 100%">
              <el-option label="按月" :value="1" />
              <el-option label="按季度" :value="2" />
              <el-option label="按年" :value="3" />
            </el-select>
          </el-form-item>
        </div>
        <div class="soft-panel standard-scope"><span>适用范围</span><strong>全团成员</strong></div>
      </el-form>
      <template #footer>
        <el-button @click="standardDialog = false">取消</el-button>
        <el-button type="primary" :loading="standardSubmitting" @click="doSetStandard">保存标准</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Refresh, Plus, Coin, Warning } from '@element-plus/icons-vue'
import { myBills, pageBills, generateBills, payBill, offlinePay, arrears, listFeeItems, createFeeItem, setFeeStandard } from '@/api/fee'
import { memberStats } from '@/api/stats'
import { useUserStore } from '@/store/user'
import {
  BILL_STATUS, billStatus, formatMoney, formatDateTime, feeItemTypeLabel
} from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const isManager = computed(() => userStore.isManager)
const tab = ref('mine')

const myLoading = ref(false)
const myList = ref([])
const myStatusFilter = ref('')

const clubLoading = ref(false)
const clubList = ref([])
const clubTotal = ref(0)
const clubQuery = reactive({ pageNum: 1, pageSize: 10, status: '' })
const generatingBills = ref(false)

const feeItems = ref([])
const itemsLoading = ref(false)
const memberNames = reactive({})
const hasMembershipItem = computed(() => feeItems.value.some((i) => i.itemType === 1))

const filteredMyList = computed(() => {
  if (myStatusFilter.value === '') return myList.value
  return myList.value.filter((b) => b.status === myStatusFilter.value)
})
const myUnpaidTotal = computed(() =>
  myList.value.filter((b) => [0, 1, 5].includes(b.status)).reduce((s, b) => s + Math.max(0, remaining(b)), 0)
)
const myUnpaidCount = computed(() => myList.value.filter((b) => [0, 1, 5].includes(b.status)).length)
const myPaidTotal = computed(() => myList.value.reduce((s, b) => s + Number(b.paidAmount || 0), 0))

function remaining(row) {
  if (!row) return 0
  return Math.max(0, Number((Number(row.amount || 0) - Number(row.paidAmount || 0)).toFixed(2)))
}
function itemName(itemId) {
  const item = feeItems.value.find((i) => i.id === itemId)
  return item ? item.itemName : (itemId ? `费用项目 #${itemId}` : '未关联项目')
}
function memberName(row) {
  return memberNames[row.userId] || `跑友 #${row.userId}`
}

async function loadMine() {
  myLoading.value = true
  try {
    const res = await myBills({ pageNum: 1, pageSize: 100 })
    myList.value = res.data?.list || []
  } catch (e) { myList.value = [] } finally { myLoading.value = false }
}

async function loadFeeItems() {
  const clubId = userStore.currentClubId
  if (!clubId) { feeItems.value = []; return }
  itemsLoading.value = true
  try {
    feeItems.value = (await listFeeItems(clubId)).data || []
  } catch (e) { feeItems.value = [] } finally { itemsLoading.value = false }
}

async function loadNames() {
  const clubId = userStore.currentClubId
  if (!clubId || !isManager.value) return
  try {
    const rows = (await memberStats(clubId)).data || []
    rows.forEach((r) => { memberNames[r.userId] = r.nickname || r.username })
  } catch (e) { /* 昵称增强失败不影响账单 */ }
}

async function loadClub() {
  const clubId = userStore.currentClubId
  if (!clubId || !isManager.value) { clubList.value = []; clubTotal.value = 0; return }
  clubLoading.value = true
  try {
    const params = { pageNum: clubQuery.pageNum, pageSize: clubQuery.pageSize }
    if (clubQuery.status !== '') params.status = clubQuery.status
    const res = await pageBills(clubId, params)
    clubList.value = res.data?.list || []
    clubTotal.value = Number(res.data?.total || clubList.value.length)
  } catch (e) { clubList.value = []; clubTotal.value = 0 } finally { clubLoading.value = false }
}
function handleClubStatusChange() { clubQuery.pageNum = 1; loadClub() }
function handleClubSizeChange() { clubQuery.pageNum = 1; loadClub() }

// ==== 缴费 ====
const payDialog = ref(false)
const payTarget = ref(null)
const payFormRef = ref()
const paying = ref(false)
const payForm = reactive({ amount: 0 })
const payMax = computed(() => remaining(payTarget.value))
const payRules = {
  amount: [{ required: true, message: '请输入本次缴费金额', trigger: 'change' }]
}
function openPay(row) {
  payTarget.value = row
  payForm.amount = remaining(row)
  payDialog.value = true
  payFormRef.value?.clearValidate?.()
}
async function doPay() {
  const valid = await payFormRef.value?.validate().catch(() => false)
  if (!valid) return
  if (payForm.amount > payMax.value + 0.001) { ElMessage.warning('缴费金额不能超过待缴金额'); return }
  paying.value = true
  try {
    await payBill(payTarget.value.id, { amount: payForm.amount })
    ElMessage.success('缴费成功')
    payDialog.value = false
    loadMine()
  } catch (e) { /* 拦截器已提示 */ } finally { paying.value = false }
}

// ==== 线下收款 ====
const offlineDialog = ref(false)
const offlineTarget = ref(null)
const offlineFormRef = ref()
const offlining = ref(false)
const offlineForm = reactive({ amount: 0 })
const offlineMax = computed(() => remaining(offlineTarget.value))
const offlineRules = {
  amount: [{ required: true, message: '请输入本次收款金额', trigger: 'change' }]
}
function openOffline(row) {
  offlineTarget.value = row
  offlineForm.amount = remaining(row)
  offlineDialog.value = true
  offlineFormRef.value?.clearValidate?.()
}
async function doOffline() {
  const valid = await offlineFormRef.value?.validate().catch(() => false)
  if (!valid) return
  if (offlineForm.amount > offlineMax.value + 0.001) { ElMessage.warning('收款金额不能超过待缴金额'); return }
  offlining.value = true
  try {
    await offlinePay(offlineTarget.value.id, { amount: offlineForm.amount })
    ElMessage.success('线下收款已登记')
    offlineDialog.value = false
    loadClub()
  } catch (e) { /* 拦截器已提示 */ } finally { offlining.value = false }
}

async function doGenerateBills() {
  try {
    await ElMessageBox.confirm(
      '将为本跑团全体正常成员生成当前账期的会费应收账单，已生成的账单不会重复创建。确定继续吗？',
      '生成会费应收',
      { type: 'warning', confirmButtonText: '生成应收', cancelButtonText: '取消' }
    )
  } catch (e) { return }
  generatingBills.value = true
  try {
    const res = await generateBills(userStore.currentClubId)
    const count = Number(res.data ?? 0)
    ElMessage.success(count > 0 ? `已生成 ${count} 条会费应收账单` : '当前账期没有新增应收账单')
    // 若此前尚未配置项目/标准，生成失败时错误信息由拦截器给出
    loadClub()
  } catch (e) { /* 拦截器已提示 */ } finally { generatingBills.value = false }
}

// ==== 欠费名单 ====
const arrearsDialog = ref(false)
const arrearsLoading = ref(false)
const arrearsList = ref([])
async function openArrears() {
  const clubId = userStore.currentClubId
  if (!clubId) { ElMessage.warning('请先选择当前跑团'); return }
  arrearsDialog.value = true
  arrearsLoading.value = true
  try {
    arrearsList.value = (await arrears(clubId)).data || []
  } catch (e) { arrearsList.value = [] } finally { arrearsLoading.value = false }
}

// ==== 新增收费项目 ====
const itemDialog = ref(false)
const itemFormRef = ref()
const itemSubmitting = ref(false)
const itemForm = reactive({ itemName: '', itemType: 1, amount: null, period: 1 })
const itemRules = {
  itemName: [{ required: true, message: '请输入项目名称', trigger: 'blur' }],
  itemType: [{ required: true, message: '请选择项目类型', trigger: 'change' }]
}
function openItemCreate() {
  Object.assign(itemForm, { itemName: '', itemType: 1, amount: null, period: 1 })
  itemDialog.value = true
  itemFormRef.value?.clearValidate?.()
}
async function doCreateItem() {
  const valid = await itemFormRef.value?.validate().catch(() => false)
  if (!valid) return
  const clubId = userStore.currentClubId
  if (!clubId) { ElMessage.warning('请先选择当前跑团'); return }
  itemSubmitting.value = true
  let createdId = null
  try {
    const res = await createFeeItem(clubId, { itemName: itemForm.itemName, itemType: itemForm.itemType })
    createdId = res.data
  } catch (e) {
    itemSubmitting.value = false
    return
  }
  if (itemForm.amount !== null && itemForm.amount !== undefined && createdId) {
    try {
      await setFeeStandard(createdId, [{ amount: itemForm.amount, period: itemForm.period, applyScope: 1 }])
      ElMessage.success('收费项目与收费标准已创建')
    } catch (e) {
      ElMessage.warning('收费项目已创建，但收费标准设置失败，可在列表中重新配置')
    }
  } else {
    ElMessage.success('收费项目已创建，可继续为其配置收费标准')
  }
  itemSubmitting.value = false
  itemDialog.value = false
  await loadFeeItems()
}

// ==== 配置收费标准 ====
const standardDialog = ref(false)
const standardTarget = ref(null)
const standardFormRef = ref()
const standardSubmitting = ref(false)
const standardForm = reactive({ amount: null, period: 1 })
const standardRules = {
  amount: [{ required: true, message: '请输入收费金额', trigger: 'change' }],
  period: [{ required: true, message: '请选择收费周期', trigger: 'change' }]
}
function openStandard(row) {
  standardTarget.value = row
  Object.assign(standardForm, { amount: null, period: 1 })
  standardDialog.value = true
  standardFormRef.value?.clearValidate?.()
}
async function doSetStandard() {
  const valid = await standardFormRef.value?.validate().catch(() => false)
  if (!valid) return
  standardSubmitting.value = true
  try {
    await setFeeStandard(standardTarget.value.id, [{ amount: standardForm.amount, period: standardForm.period, applyScope: 1 }])
    ElMessage.success('收费标准已保存')
    standardDialog.value = false
  } catch (e) { /* 拦截器已提示 */ } finally { standardSubmitting.value = false }
}

async function loadAll() {
  await Promise.all([loadMine(), loadFeeItems(), loadNames()])
  if (isManager.value) loadClub()
}

watch(() => userStore.clubVersion, async () => {
  clubQuery.pageNum = 1
  await loadAll()
})

onMounted(loadAll)
</script>

<style scoped lang="scss">
.tabs-card :deep(.el-tabs__header) { margin-bottom: 16px; }
.summary-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 14px; margin-bottom: 4px; }
.list-toolbar { margin-top: 14px; margin-bottom: 12px; }
.status-filter { width: 132px; }
.result-count { font-size: 12px; color: var(--elysia-text-mute); white-space: nowrap; margin-left: 4px; }
.bill-item { display: flex; flex-direction: column; gap: 1px; }
.bill-item__name { font-weight: 550; color: var(--elysia-text); }
.fee-alert { border-radius: 12px; margin-bottom: 14px; }

.bill-target {
  padding: 13px 14px; margin-bottom: 16px;
  border-radius: 12px; background: var(--elysia-surface-soft); border: 1px solid var(--elysia-border-soft);
}
.bill-target__row { display: flex; align-items: center; justify-content: space-between; gap: 12px; font-size: 13px; color: var(--elysia-text-sub); padding: 2px 0; }
.bill-target__row strong { color: var(--elysia-deep); font-weight: 600; }
.bill-target__amounts { display: grid; grid-template-columns: repeat(3, 1fr); gap: 8px; margin-top: 10px; padding-top: 10px; border-top: 1px dashed var(--elysia-border); }
.bill-target__amounts > div { display: flex; flex-direction: column; gap: 2px; font-size: 11.5px; color: var(--elysia-text-mute); }
.bill-target__amounts strong { font-size: 15px; color: var(--elysia-text); font-variant-numeric: tabular-nums; }
.bill-target__amounts .highlight strong { color: var(--elysia-danger); }
.arrears-summary { font-size: 13px; color: var(--elysia-text-sub); margin-bottom: 12px; }
.arrears-summary strong { color: var(--elysia-deep); font-size: 15px; }
.standard-scope { display: flex; align-items: center; justify-content: space-between; margin-top: 2px; font-size: 12.5px; color: var(--elysia-text-sub); }
.standard-scope strong { color: var(--elysia-deep); }

@media (max-width: 900px) {
  .summary-grid { grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; }
  .status-card { padding: 14px; }
  .status-card__value { font-size: 22px; }
}
@media (max-width: 640px) {
  .summary-grid { grid-template-columns: 1fr; }
  .bill-target__amounts { grid-template-columns: 1fr; }
  .bill-target__amounts > div { flex-direction: row; justify-content: space-between; align-items: center; }
}
</style>
