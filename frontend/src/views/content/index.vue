<template>
  <div class="content-page">
    <el-tabs v-model="tab">
      <!-- 公告 -->
      <el-tab-pane label="公告" name="notice">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>跑团公告</span>
              <el-button v-if="isCaptain" type="primary" :icon="Plus" @click="openCreateNotice">发布公告</el-button>
            </div>
          </template>
          <el-table :data="notices" v-loading="noticesLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="160" />
            <el-table-column prop="createTime" label="发布时间" width="180" />
            <el-table-column label="置顶" width="90">
              <template #default="{ row }">
                <el-tag v-if="row.top" type="danger" size="small">置顶</el-tag>
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                  {{ row.status === 1 ? '已发布' : '已撤回' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="isCaptain" label="操作" width="180" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === 1" link type="warning" size="small" @click="doWithdraw(row)">撤回</el-button>
                <el-button link type="danger" size="small" @click="doDeleteNotice(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无公告，团长发布一条吧~" mood="neutral" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 相册 -->
      <el-tab-pane label="相册" name="album">
        <el-card shadow="never">
          <el-table :data="albums" v-loading="albumsLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="160" />
            <el-table-column label="封面" width="120">
              <template #default="{ row }">
                <el-image
                  v-if="row.coverUrl"
                  :src="row.coverUrl"
                  fit="cover"
                  style="width: 72px; height: 48px; border-radius: 6px"
                  :preview-src-list="[row.coverUrl]"
                  preview-teleported
                />
                <span v-else>-</span>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="120" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" size="small" @click="openAlbum(row)">查看</el-button>
              </template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无相册，活动后上传照片吧♪" mood="tea" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>

      <!-- 我的消息 -->
      <el-tab-pane label="我的消息" name="message">
        <el-card shadow="never">
          <template #header>
            <div class="card-header">
              <span>消息中心</span>
              <el-button type="primary" :icon="Check" @click="doReadAll">全部已读</el-button>
            </div>
          </template>
          <el-table :data="messages" v-loading="messagesLoading" border stripe>
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="title" label="标题" min-width="160" />
            <el-table-column prop="content" label="内容" min-width="200" />
            <el-table-column prop="createTime" label="时间" width="180" />
            <el-table-column label="状态" width="100">
              <template #default="{ row }">
                <el-tag :type="row.read ? 'info' : 'danger'" size="small">{{ row.read ? '已读' : '未读' }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button v-if="!row.read" link type="primary" size="small" @click="doRead(row)">标记已读</el-button>
              </template>
            </el-table-column>
            <template #empty><ElysiaEmpty text="暂无消息~" mood="closed" /></template>
          </el-table>
        </el-card>
      </el-tab-pane>
    </el-tabs>

    <!-- 发布公告 -->
    <el-dialog v-model="noticeDialog" title="发布公告" width="500px">
      <el-form :model="noticeForm" label-width="80px">
        <el-form-item label="标题"><el-input v-model="noticeForm.title" /></el-form-item>
        <el-form-item label="内容"><el-input v-model="noticeForm.content" type="textarea" /></el-form-item>
        <el-form-item label="置顶"><el-switch v-model="noticeForm.top" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeDialog = false">取消</el-button>
        <el-button type="primary" @click="doCreateNotice">发布</el-button>
      </template>
    </el-dialog>

    <!-- 相册详情 -->
    <el-dialog v-model="albumDialog" :title="albumDetail?.title || '相册详情'" width="640px">
      <div v-loading="albumLoading">
        <el-empty v-if="!albumLoading && photos.length === 0" description="暂无照片" />
        <div v-else class="photo-grid">
          <el-image
            v-for="(p, i) in photos"
            :key="i"
            :src="p"
            fit="cover"
            class="photo-item"
            :preview-src-list="photos"
            :initial-index="i"
            preview-teleported
          />
        </div>
      </div>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Check } from '@element-plus/icons-vue'
import { listNotices, createNotice, withdrawNotice, deleteNotice, clubAlbums, albumDetail, pageMessages, readMessage, readAllMessages } from '@/api/content'
import { useUserStore } from '@/store/user'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const tab = ref('notice')
const isCaptain = computed(() => userStore.hasRole('CAPTAIN') || userStore.hasRole('CLUB_ADMIN'))

const notices = ref([])
const noticesLoading = ref(false)
const albums = ref([])
const albumsLoading = ref(false)
const messages = ref([])
const messagesLoading = ref(false)

const noticeDialog = ref(false)
const noticeForm = reactive({ title: '', content: '', top: false })

const albumDialog = ref(false)
const albumLoading = ref(false)
const albumDetailData = ref(null)
const photos = ref([])

async function loadNotices() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  noticesLoading.value = true
  try {
    notices.value = (await listNotices(clubId)).data
  } finally {
    noticesLoading.value = false
  }
}

async function loadAlbums() {
  const clubId = userStore.currentClubId
  if (!clubId) return
  albumsLoading.value = true
  try {
    albums.value = (await clubAlbums(clubId)).data
  } finally {
    albumsLoading.value = false
  }
}

async function loadMessages() {
  messagesLoading.value = true
  try {
    messages.value = (await pageMessages({ pageNum: 1, pageSize: 100 })).data.list
  } finally {
    messagesLoading.value = false
  }
}

function openCreateNotice() {
  noticeForm.title = ''
  noticeForm.content = ''
  noticeForm.top = false
  noticeDialog.value = true
}

async function doCreateNotice() {
  const clubId = userStore.currentClubId
  await createNotice(clubId, { ...noticeForm })
  ElMessage.success('公告已发布')
  noticeDialog.value = false
  loadNotices()
}

async function doWithdraw(row) {
  await ElMessageBox.confirm('确定撤回该公告？', '提示', { type: 'warning' })
  await withdrawNotice(row.id)
  ElMessage.success('已撤回')
  loadNotices()
}

async function doDeleteNotice(row) {
  await ElMessageBox.confirm('确定删除该公告？', '提示', { type: 'warning' })
  await deleteNotice(row.id)
  ElMessage.success('已删除')
  loadNotices()
}

async function openAlbum(row) {
  albumDialog.value = true
  albumLoading.value = true
  photos.value = []
  try {
    const d = (await albumDetail(row.id)).data
    albumDetailData.value = d
    photos.value = d?.photos?.map(p => (typeof p === 'string' ? p : p.url)) || d?.photoUrls || []
  } finally {
    albumLoading.value = false
  }
}

async function doRead(row) {
  await readMessage(row.id)
  ElMessage.success('已标记为已读')
  loadMessages()
}

async function doReadAll() {
  await readAllMessages()
  ElMessage.success('已全部标记为已读')
  loadMessages()
}

onMounted(() => {
  loadNotices()
  loadAlbums()
  loadMessages()
})
</script>

<style scoped lang="scss">
.card-header { display: flex; align-items: center; justify-content: space-between; }
.photo-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  .photo-item { width: 100%; height: 120px; border-radius: 8px; }
}
</style>
