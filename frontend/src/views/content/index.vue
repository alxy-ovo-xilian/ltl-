<template>
  <div class="page-shell content-page">
    <PageHeader title="相册公告" description="查看跑团公告、活动相册与站内消息；团长可发布公告并维护相册。" />

    <el-card shadow="never" class="tabs-card">
      <el-tabs v-model="tab">
        <!-- 公告 -->
        <el-tab-pane name="notice">
          <template #label><span class="tab-label"><el-icon><Bell /></el-icon>公告<span v-if="notices.length" class="tab-count">{{ notices.length }}</span></span></template>
          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <span class="section-sub">发布跑团通知、活动提醒与重要说明</span>
            </div>
            <div class="toolbar__right">
              <el-button :icon="Refresh" size="small" :loading="noticesLoading" @click="loadNotices">刷新</el-button>
              <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreateNotice">发布公告</el-button>
            </div>
          </div>

          <el-table :data="notices" v-loading="noticesLoading">
            <el-table-column label="公告" min-width="300">
              <template #default="{ row }">
                <div class="notice-cell">
                  <div class="notice-title-row">
                    <el-tag v-if="row.topFlag === 1" type="warning" size="small">置顶</el-tag>
                    <span class="notice-title">{{ row.title }}</span>
                  </div>
                  <el-tooltip :content="row.content || ''" placement="top" :disabled="!row.content" :show-after="400">
                    <p class="notice-excerpt">{{ row.content || '暂无正文内容' }}</p>
                  </el-tooltip>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="发布时间" min-width="152">
              <template #default="{ row }">{{ formatDateTime(row.publishTime || row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="状态" width="112">
              <template #default="{ row }">
                <el-tag :type="row.status === 1 ? 'success' : 'info'" size="small">
                  <span class="tag-dot"></span>{{ row.status === 1 ? '已发布' : '已撤回' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column v-if="isManager" label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.status === 1" link type="warning" size="small" @click="doWithdraw(row)">撤回</el-button>
                <el-button link type="danger" size="small" @click="doDeleteNotice(row)">删除</el-button>
              </template>
            </el-table-column>
            <template #empty>
              <ElysiaEmpty
                text="暂无公告"
                :hint="isManager ? '点击「发布公告」向跑友同步跑团动态' : '团长发布公告后会显示在这里'"
                mood="neutral"
                compact
              />
            </template>
          </el-table>
        </el-tab-pane>

        <!-- 相册 -->
        <el-tab-pane name="album">
          <template #label><span class="tab-label"><el-icon><Picture /></el-icon>相册<span v-if="albums.length" class="tab-count">{{ albums.length }}</span></span></template>
          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <span class="section-sub">记录活动瞬间，与跑友一起回味每一次出发</span>
            </div>
            <div class="toolbar__right">
              <el-button :icon="Refresh" size="small" :loading="albumsLoading" @click="loadAlbums">刷新</el-button>
              <el-button v-if="isManager" type="primary" :icon="Plus" @click="openCreateAlbum">新建相册</el-button>
            </div>
          </div>

          <div v-loading="albumsLoading" class="album-wrap">
            <div v-if="albums.length" class="album-grid">
              <button v-for="album in albums" :key="album.id" type="button" class="album-card" @click="openAlbum(album)">
                <div class="album-cover">
                  <el-image v-if="album.cover" :src="album.cover" fit="cover" class="album-cover__img" lazy />
                  <div v-else class="album-cover__placeholder"><el-icon><Picture /></el-icon><span>暂无封面</span></div>
                </div>
                <div class="album-info">
                  <div class="album-title-row">
                    <span class="album-title">{{ album.title }}</span>
                    <el-tag :type="album.visible === 1 ? 'success' : 'info'" size="small">{{ album.visible === 1 ? '可见' : '私密' }}</el-tag>
                  </div>
                  <p class="album-intro">{{ album.intro || '用照片记录这次活动的奔跑与欢笑。' }}</p>
                  <span class="album-time">{{ formatDateTime(album.createTime) }} · 点击查看相册</span>
                </div>
              </button>
            </div>
            <div v-else-if="!albumsLoading" class="empty-wrap">
              <ElysiaEmpty
                text="暂无相册"
                :hint="isManager ? '点击「新建相册」，上传活动照片留住精彩瞬间' : '团长创建相册后会显示在这里'"
                mood="tea"
              />
            </div>
          </div>
        </el-tab-pane>

        <!-- 我的消息 -->
        <el-tab-pane name="message">
          <template #label><span class="tab-label"><el-icon><Bell /></el-icon>我的消息<span v-if="unreadCount" class="tab-count tab-count--unread">{{ unreadCount }}</span></span></template>
          <div class="toolbar list-toolbar">
            <div class="toolbar__left">
              <el-select v-model="messageFilter" size="small" class="status-filter" aria-label="筛选消息状态">
                <el-option label="全部消息" value="all" />
                <el-option label="仅未读" value="unread" />
              </el-select>
              <span class="section-sub">{{ unreadCount ? `有 ${unreadCount} 条未读消息` : '全部消息已读' }}</span>
            </div>
            <div class="toolbar__right">
              <el-button :icon="Refresh" size="small" :loading="messagesLoading" @click="loadMessages">刷新</el-button>
              <el-button type="primary" plain :icon="Check" :disabled="unreadCount === 0" :loading="readingAll" @click="doReadAll">全部已读</el-button>
            </div>
          </div>

          <el-table :data="filteredMessages" v-loading="messagesLoading">
            <el-table-column label="状态" width="96">
              <template #default="{ row }">
                <el-tag :type="row.isRead === 1 ? 'info' : 'danger'" size="small">
                  <span class="tag-dot"></span>{{ row.isRead === 1 ? '已读' : '未读' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="消息内容" min-width="300">
              <template #default="{ row }">
                <div class="notice-cell">
                  <span class="notice-title">{{ row.title || '系统消息' }}</span>
                  <p class="notice-excerpt">{{ row.content || '—' }}</p>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="时间" min-width="152">
              <template #default="{ row }">{{ formatDateTime(row.createTime) }}</template>
            </el-table-column>
            <el-table-column label="操作" width="112" fixed="right">
              <template #default="{ row }">
                <el-button v-if="row.isRead !== 1" link type="primary" size="small" @click="doRead(row)">标记已读</el-button>
                <span v-else class="text-mute">—</span>
              </template>
            </el-table-column>
            <template #empty>
              <ElysiaEmpty :text="messageFilter === 'unread' ? '没有未读消息啦~' : '暂无消息'" :hint="messageFilter === 'unread' ? '所有消息都已处理完成' : '新的通知会出现在这里'" mood="closed" compact />
            </template>
          </el-table>
        </el-tab-pane>
      </el-tabs>
    </el-card>

    <!-- 发布公告 -->
    <el-dialog v-model="noticeDialog" title="发布公告" width="560px" append-to-body :close-on-click-modal="false">
      <el-form ref="noticeFormRef" :model="noticeForm" :rules="noticeRules" label-position="top">
        <el-form-item label="公告标题" prop="title">
          <el-input v-model="noticeForm.title" placeholder="例如：周末拉练集合安排" maxlength="80" show-word-limit />
        </el-form-item>
        <el-form-item label="公告内容" prop="content">
          <el-input v-model="noticeForm.content" type="textarea" :rows="5" maxlength="1000" show-word-limit placeholder="请输入公告正文" />
        </el-form-item>
        <el-form-item label="是否置顶">
          <el-switch v-model="noticeForm.top" active-text="置顶展示" inactive-text="普通公告" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeDialog = false">取消</el-button>
        <el-button type="primary" :loading="noticeSubmitting" @click="doCreateNotice">发布公告</el-button>
      </template>
    </el-dialog>

    <!-- 相册详情 -->
    <el-dialog v-model="albumDialog" :title="albumDetailData?.album?.title || '相册详情'" width="760px" append-to-body>
      <div v-loading="albumLoading" class="album-detail">
        <div class="album-detail__meta">
          <p class="album-detail__intro">{{ albumDetailData?.album?.intro || '用照片记录本次活动的精彩瞬间。' }}</p>
          <div class="album-detail__actions">
            <span class="text-mute">共 {{ photos.length }} 张照片<template v-if="albumDetailData?.album?.createTime"> · {{ formatDateTime(albumDetailData.album.createTime) }}</template></span>
            <el-button v-if="isManager" type="primary" plain size="small" :icon="Plus" @click="openPhotoDialog">添加照片</el-button>
          </div>
        </div>
        <div v-if="!albumLoading && photos.length === 0" class="empty-wrap">
          <ElysiaEmpty text="相册里还没有照片" :hint="isManager ? '点击「添加照片」上传精彩瞬间' : '等待团长上传活动照片~'" mood="neutral" compact />
        </div>
        <div v-else class="photo-grid">
          <el-image
            v-for="(url, i) in photos"
            :key="i + url"
            :src="url"
            fit="cover"
            class="photo-item"
            :preview-src-list="photos"
            :initial-index="i"
            preview-teleported
            lazy
          >
            <template #error><div class="photo-error"><el-icon><Picture /></el-icon><span>图片加载失败</span></div></template>
          </el-image>
        </div>
      </div>
    </el-dialog>

    <!-- 新建相册 -->
    <el-dialog v-model="albumCreateDialog" title="新建相册" width="560px" append-to-body :close-on-click-modal="false">
      <el-form ref="albumFormRef" :model="albumForm" :rules="albumRules" label-position="top">
        <div class="form-grid">
          <el-form-item class="span-2" label="所属活动" prop="activityId">
            <el-select v-model="albumForm.activityId" placeholder="选择要关联的活动" filterable style="width: 100%">
              <el-option v-for="a in activities" :key="a.id" :label="`#${a.id} ${a.title}`" :value="a.id" />
            </el-select>
          </el-form-item>
          <el-form-item class="span-2" label="相册标题" prop="title">
            <el-input v-model="albumForm.title" placeholder="例如：第28期周三滨海例跑活动相册" maxlength="80" show-word-limit />
          </el-form-item>
          <el-form-item class="span-2" label="相册简介" prop="intro">
            <el-input v-model="albumForm.intro" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="一句话介绍这个相册（选填）" />
          </el-form-item>
          <el-form-item class="span-2" label="封面图片地址" prop="cover">
            <el-input v-model="albumForm.cover" placeholder="可选，填写图片地址（https://... 或站内路径）" clearable />
          </el-form-item>
          <el-form-item label="可见范围">
            <el-switch v-model="albumForm.visible" active-text="跑团成员可见" inactive-text="仅自己可见" />
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="albumCreateDialog = false">取消</el-button>
        <el-button type="primary" :loading="albumSubmitting" @click="doCreateAlbum">创建相册</el-button>
      </template>
    </el-dialog>

    <!-- 添加照片 -->
    <el-dialog v-model="photoDialog" title="添加照片" width="500px" append-to-body :close-on-click-modal="false">
      <el-form ref="photoFormRef" :model="photoForm" :rules="photoRules" label-position="top">
        <el-form-item label="照片地址" prop="url">
          <el-input v-model="photoForm.url" placeholder="填写图片地址（https://... 或站内路径）" clearable />
        </el-form-item>
        <p class="helper-text">当前版本通过图片地址添加照片，添加后跑友可在相册中点击放大预览。</p>
      </el-form>
      <template #footer>
        <el-button @click="photoDialog = false">取消</el-button>
        <el-button type="primary" :loading="photoSubmitting" @click="doUploadPhoto">添加照片</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted, watch } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Plus, Check, Picture, Bell, Refresh } from '@element-plus/icons-vue'
import {
  listNotices, createNotice, withdrawNotice, deleteNotice,
  clubAlbums, albumDetail, createAlbum, uploadPhoto,
  pageMessages, readMessage, readAllMessages
} from '@/api/content'
import { pageActivities } from '@/api/activity'
import { useUserStore } from '@/store/user'
import { formatDateTime } from '@/utils/display'
import PageHeader from '@/components/PageHeader.vue'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const userStore = useUserStore()
const isManager = computed(() => userStore.isManager)
const tab = ref('notice')

const notices = ref([])
const noticesLoading = ref(false)
const albums = ref([])
const albumsLoading = ref(false)
const messages = ref([])
const messagesLoading = ref(false)
const messageFilter = ref('all')
const readingAll = ref(false)
const activities = ref([])

const unreadCount = computed(() => messages.value.filter((m) => m.isRead !== 1).length)
const filteredMessages = computed(() =>
  messageFilter.value === 'unread' ? messages.value.filter((m) => m.isRead !== 1) : messages.value
)

// ==== 公告 ====
async function loadNotices() {
  const clubId = userStore.currentClubId
  if (!clubId) { notices.value = []; return }
  noticesLoading.value = true
  try {
    notices.value = (await listNotices(clubId)).data || []
  } catch (e) { notices.value = [] } finally { noticesLoading.value = false }
}

const noticeDialog = ref(false)
const noticeFormRef = ref()
const noticeSubmitting = ref(false)
const noticeForm = reactive({ title: '', content: '', top: false })
const noticeRules = {
  title: [{ required: true, message: '请输入公告标题', trigger: 'blur' }],
  content: [{ required: true, message: '请输入公告内容', trigger: 'blur' }]
}
function openCreateNotice() {
  Object.assign(noticeForm, { title: '', content: '', top: false })
  noticeDialog.value = true
  noticeFormRef.value?.clearValidate?.()
}
async function doCreateNotice() {
  const valid = await noticeFormRef.value?.validate().catch(() => false)
  if (!valid) return
  const clubId = userStore.currentClubId
  if (!clubId) { ElMessage.warning('请先选择当前跑团'); return }
  noticeSubmitting.value = true
  try {
    await createNotice(clubId, {
      title: noticeForm.title,
      content: noticeForm.content,
      topFlag: noticeForm.top ? 1 : 0,
      visible: 1
    })
    ElMessage.success('公告已发布')
    noticeDialog.value = false
    loadNotices()
  } catch (e) { /* 拦截器已提示 */ } finally { noticeSubmitting.value = false }
}
async function doWithdraw(row) {
  try {
    await ElMessageBox.confirm('撤回后跑友将不再看到这条公告，可稍后重新发布。确定撤回吗？', '撤回公告', {
      type: 'warning', confirmButtonText: '撤回', cancelButtonText: '取消'
    })
  } catch (e) { return }
  try {
    await withdrawNotice(row.id)
    ElMessage.success('公告已撤回')
    loadNotices()
  } catch (e) { /* 拦截器已提示 */ }
}
async function doDeleteNotice(row) {
  try {
    await ElMessageBox.confirm('删除后公告将无法恢复，确定删除该公告吗？', '删除公告', {
      type: 'warning', confirmButtonText: '删除', cancelButtonText: '取消'
    })
  } catch (e) { return }
  try {
    await deleteNotice(row.id)
    ElMessage.success('公告已删除')
    loadNotices()
  } catch (e) { /* 拦截器已提示 */ }
}

// ==== 相册 ====
async function loadAlbums() {
  const clubId = userStore.currentClubId
  if (!clubId) { albums.value = []; return }
  albumsLoading.value = true
  try {
    albums.value = (await clubAlbums(clubId)).data || []
  } catch (e) { albums.value = [] } finally { albumsLoading.value = false }
}
async function loadActivities() {
  try {
    const cid = userStore.currentClubId || undefined
    activities.value = (await pageActivities({ pageNum: 1, pageSize: 200, clubId: cid })).data?.list || []
  } catch (e) { activities.value = [] }
}

const albumDialog = ref(false)
const albumLoading = ref(false)
const albumDetailData = ref(null)
const photos = ref([])
const currentAlbumId = ref(null)

async function openAlbum(album) {
  currentAlbumId.value = album.id
  albumDialog.value = true
  albumLoading.value = true
  albumDetailData.value = { album }
  photos.value = []
  try {
    const d = (await albumDetail(album.id)).data
    albumDetailData.value = d
    photos.value = (d?.photos || []).map((p) => (typeof p === 'string' ? p : p.url)).filter(Boolean)
  } catch (e) {
    photos.value = []
  } finally {
    albumLoading.value = false
  }
}

const albumCreateDialog = ref(false)
const albumFormRef = ref()
const albumSubmitting = ref(false)
const albumForm = reactive({ activityId: null, title: '', intro: '', cover: '', visible: true })
const albumRules = {
  activityId: [{ required: true, message: '请选择所属活动', trigger: 'change' }],
  title: [{ required: true, message: '请输入相册标题', trigger: 'blur' }],
  cover: [{
    validator: (rule, value, callback) => {
      if (!value || /^(https?:\/\/|\/)/.test(value.trim())) callback()
      else callback(new Error('请输入 http(s) 开头或站内路径的图片地址'))
    },
    trigger: 'blur'
  }]
}
async function openCreateAlbum() {
  Object.assign(albumForm, { activityId: null, title: '', intro: '', cover: '', visible: true })
  albumCreateDialog.value = true
  albumFormRef.value?.clearValidate?.()
  if (!activities.value.length) await loadActivities()
}
async function doCreateAlbum() {
  const valid = await albumFormRef.value?.validate().catch(() => false)
  if (!valid) return
  albumSubmitting.value = true
  try {
    await createAlbum(albumForm.activityId, {
      title: albumForm.title,
      intro: albumForm.intro,
      cover: albumForm.cover ? albumForm.cover.trim() : null,
      visible: albumForm.visible ? 1 : 0
    })
    ElMessage.success('相册已创建')
    albumCreateDialog.value = false
    loadAlbums()
  } catch (e) { /* 拦截器已提示 */ } finally { albumSubmitting.value = false }
}

const photoDialog = ref(false)
const photoFormRef = ref()
const photoSubmitting = ref(false)
const photoForm = reactive({ url: '' })
const photoRules = {
  url: [
    { required: true, message: '请输入照片地址', trigger: 'blur' },
    {
      validator: (rule, value, callback) => {
        if (/^(https?:\/\/|\/)/.test((value || '').trim())) callback()
        else callback(new Error('请输入 http(s) 开头或站内路径的图片地址'))
      },
      trigger: 'blur'
    }
  ]
}
function openPhotoDialog() {
  photoForm.url = ''
  photoDialog.value = true
  photoFormRef.value?.clearValidate?.()
}
async function doUploadPhoto() {
  const valid = await photoFormRef.value?.validate().catch(() => false)
  if (!valid) return
  photoSubmitting.value = true
  try {
    await uploadPhoto(currentAlbumId.value, { url: photoForm.url.trim() })
    ElMessage.success('照片已添加')
    photoDialog.value = false
    const d = (await albumDetail(currentAlbumId.value)).data
    albumDetailData.value = d
    photos.value = (d?.photos || []).map((p) => (typeof p === 'string' ? p : p.url)).filter(Boolean)
  } catch (e) { /* 拦截器已提示 */ } finally { photoSubmitting.value = false }
}

// ==== 消息 ====
async function loadMessages() {
  messagesLoading.value = true
  try {
    messages.value = (await pageMessages({ pageNum: 1, pageSize: 100 })).data?.list || []
  } catch (e) { messages.value = [] } finally { messagesLoading.value = false }
}
async function doRead(row) {
  try {
    await readMessage(row.id)
    ElMessage.success('已标记为已读')
    loadMessages()
  } catch (e) { /* 拦截器已提示 */ }
}
async function doReadAll() {
  readingAll.value = true
  try {
    await readAllMessages()
    ElMessage.success('已全部标记为已读')
    loadMessages()
  } catch (e) { /* 拦截器已提示 */ } finally { readingAll.value = false }
}

watch(() => userStore.clubVersion, () => {
  loadNotices()
  loadAlbums()
  loadActivities()
})

onMounted(() => {
  loadNotices()
  loadAlbums()
  loadMessages()
  loadActivities()
})
</script>

<style scoped lang="scss">
.tabs-card :deep(.el-tabs__header) { margin-bottom: 14px; }
.tab-label { display: inline-flex; align-items: center; gap: 5px; }
.tab-label .el-icon { font-size: 15px; }
.tab-count {
  display: inline-flex; align-items: center; justify-content: center;
  min-width: 18px; height: 18px; padding: 0 5px; margin-left: 2px;
  border-radius: 999px; background: #f2e9f4; color: var(--elysia-text-sub);
  font-size: 10px; font-weight: 600;
}
.tab-count--unread { background: var(--elysia-danger); color: #fff; }
.list-toolbar { margin-top: 0; margin-bottom: 12px; }
.status-filter { width: 116px; }

.notice-cell { display: flex; flex-direction: column; gap: 3px; min-width: 0; }
.notice-title-row { display: flex; align-items: center; gap: 7px; flex-wrap: wrap; }
.notice-title { font-size: 13.5px; font-weight: 600; color: var(--elysia-text); line-height: 1.5; }
.notice-excerpt {
  margin: 0; font-size: 12.5px; color: var(--elysia-text-sub); line-height: 1.6;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
  white-space: normal;
}

.album-wrap { min-height: 220px; }
.album-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 16px; }
.album-card {
  display: flex; flex-direction: column;
  padding: 0; border-radius: var(--elysia-radius-lg);
  border: 1px solid var(--elysia-border);
  background: #fff; box-shadow: var(--elysia-shadow-soft);
  overflow: hidden; text-align: left; cursor: pointer;
  transition: transform 0.18s ease, box-shadow 0.18s ease, border-color 0.18s ease;
  min-width: 0;
}
.album-card:hover { transform: translateY(-2px); box-shadow: var(--elysia-shadow); border-color: #ddc9de; }
.album-cover { aspect-ratio: 16 / 10; width: 100%; background: #f7eff8; overflow: hidden; }
.album-cover__img { width: 100%; height: 100%; display: block; }
.album-cover__placeholder {
  width: 100%; height: 100%;
  display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 5px;
  background: linear-gradient(135deg, #faf2f8 0%, #f1e9fa 100%);
  color: #b79bc5; font-size: 12px;
}
.album-cover__placeholder .el-icon { font-size: 26px; }
.album-info { padding: 13px 15px 14px; display: flex; flex-direction: column; gap: 5px; min-width: 0; }
.album-title-row { display: flex; align-items: center; justify-content: space-between; gap: 8px; }
.album-title { font-size: 14px; font-weight: 650; color: var(--elysia-deep); overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.album-intro {
  margin: 0; font-size: 12.5px; color: var(--elysia-text-sub); line-height: 1.65;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden; min-height: 40px;
}
.album-time { font-size: 11.5px; color: var(--elysia-text-mute); }
.empty-wrap { padding: 16px 0; }

.album-detail { min-height: 150px; }
.album-detail__meta { display: flex; align-items: flex-start; justify-content: space-between; gap: 12px; flex-wrap: wrap; margin-bottom: 14px; }
.album-detail__intro { font-size: 13px; color: var(--elysia-text-sub); line-height: 1.7; margin: 0; flex: 1; min-width: 200px; }
.album-detail__actions { display: flex; align-items: center; gap: 10px; flex-wrap: wrap; font-size: 12px; }
.photo-grid { display: grid; grid-template-columns: repeat(3, minmax(0, 1fr)); gap: 10px; }
.photo-item { width: 100%; aspect-ratio: 4 / 3; border-radius: 10px; overflow: hidden; cursor: zoom-in; background: #f7eff8; }
.photo-error { width: 100%; height: 100%; display: flex; flex-direction: column; align-items: center; justify-content: center; gap: 4px; font-size: 11px; color: var(--elysia-text-mute); background: #faf4fa; }
.photo-error .el-icon { font-size: 20px; }

@media (max-width: 1050px) {
  .album-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
@media (max-width: 640px) {
  .album-grid { grid-template-columns: 1fr; }
  .photo-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
}
</style>
