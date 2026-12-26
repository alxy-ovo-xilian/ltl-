<template>
  <header class="page-header">
    <div class="page-header__main">
      <el-button v-if="back" link class="page-back" aria-label="返回上一页" @click="goBack">
        <el-icon><ArrowLeft /></el-icon>
      </el-button>
      <div class="page-header__text">
        <div class="page-header__title-row">
          <h1 class="page-title">{{ title }}</h1>
          <slot name="badges" />
        </div>
        <p v-if="description" class="page-desc">{{ description }}</p>
      </div>
    </div>
    <div v-if="$slots.actions" class="page-header__actions">
      <slot name="actions" />
    </div>
  </header>
</template>

<script setup>
import { useRouter } from 'vue-router'
import { ArrowLeft } from '@element-plus/icons-vue'

const props = defineProps({
  title: { type: String, required: true },
  description: { type: String, default: '' },
  back: { type: Boolean, default: false },
  fallback: { type: String, default: '/dashboard' }
})
const router = useRouter()
function goBack() {
  if (window.history.length > 1) router.back()
  else router.push(props.fallback)
}
</script>
