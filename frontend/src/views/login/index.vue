<template>
  <div class="login-container" :class="{ 'theme-run-club': isRunClubTheme }">
    <!-- 爱莉希雅主题：往世乐土大厅背景 + 樱色柔光 -->
    <div class="bg-hall"></div>
    <div class="bg-veil"></div>
    <div class="bg-orb orb-1"></div>
    <div class="bg-orb orb-2"></div>
    <div class="bg-sparkle"></div>

    <div class="login-wrap">
      <div class="login-box">
        <div class="login-header">
          <div class="deco-star">✦</div>
          <h2>路跑社群活动组织与签到管理系统</h2>
          <p>Run Club Activity &amp; Check-in Management</p>
          <div class="deco-line"></div>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" class="login-form" @keyup.enter="handleLogin">
          <el-form-item prop="username">
        <el-input v-model="form.username" placeholder="请输入用户名" size="large" :prefix-icon="User" clearable aria-label="用户名" autocomplete="username" />
          </el-form-item>
          <el-form-item prop="credential">
            <el-input v-model="form.credential" type="password" placeholder="请输入密码" size="large" :prefix-icon="Lock" show-password clearable aria-label="密码" autocomplete="current-password" />
          </el-form-item>
          <el-form-item>
          <el-button type="primary" size="large" :loading="loading" class="login-btn" aria-label="登录" @click="handleLogin">
              登 录
            </el-button>
          </el-form-item>
        </el-form>
        <div class="login-tip">
          测试账号：admin / captain / runner1，密码均为 123456
        </div>
        <div class="login-switch">
          <span v-if="!isRegister">还没有账号？</span>
          <span v-else>已有账号？</span>
          <el-button link type="primary" @click="toggleRegister">
            {{ isRegister ? '返回登录' : '立即注册' }}
          </el-button>
        </div>
      </div>

      <!-- 注册卡片（切换显示） -->
      <div v-if="isRegister" class="login-box register-box">
        <div class="login-header">
          <div class="deco-star">✦</div>
          <h2>注册账号</h2>
          <p>加入路跑社群，开启每一次出发</p>
          <div class="deco-line"></div>
        </div>
        <el-form ref="regFormRef" :model="regForm" :rules="regRules" class="login-form" @keyup.enter="handleRegister">
          <el-form-item prop="roleCode">
            <el-radio-group v-model="regForm.roleCode" class="role-group">
              <el-radio-button value="RUNNER">跑友</el-radio-button>
              <el-radio-button value="CAPTAIN">团长</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item prop="username">
            <el-input v-model="regForm.username" placeholder="用户名（3-50位字母数字下划线）" size="large" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="nickname">
            <el-input v-model="regForm.nickname" placeholder="昵称（可选）" size="large" :prefix-icon="User" clearable />
          </el-form-item>
          <el-form-item prop="phone">
            <el-input v-model="regForm.phone" placeholder="手机号（可选）" size="large" clearable />
          </el-form-item>
          <el-form-item prop="credential">
            <el-input v-model="regForm.credential" type="password" placeholder="密码（至少6位）" size="large" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item prop="confirmPassword">
            <el-input v-model="regForm.confirmPassword" type="password" placeholder="确认密码" size="large" :prefix-icon="Lock" show-password />
          </el-form-item>
          <el-form-item>
            <el-button type="primary" size="large" :loading="regLoading" class="login-btn" @click="handleRegister">
              注 册
            </el-button>
          </el-form-item>
        </el-form>
      </div>

      <!-- 爱莉希雅主视觉 -->
      <div v-if="!isRunClubTheme" class="elysia-stage">
        <img class="elysia-char" :src="elysiaHeart" alt="爱莉希雅" />
        <div class="elysia-quote">“如你所见，今天也要好好跑♪”</div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted, onBeforeUnmount } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'
import { register as registerApi } from '@/api/auth'
import elysiaHeart from '@/assets/elysia/character-heart.webp'
import runClubBackground from '@/assets/running/photos/run-club.jpg'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()
const isRunClubTheme = ref(localStorage.getItem('runclub-background-set') === 'run-club')
function syncBackgroundTheme(event) {
  isRunClubTheme.value = event.detail === 'run-club'
}

const formRef = ref()
const loading = ref(false)
const form = reactive({
  username: 'admin',
  credential: '123456'
})

const rules = {
  username: [{ required: true, message: '请输入用户名', trigger: 'blur' }],
  credential: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

async function handleLogin() {
  await formRef.value.validate(async (valid) => {
    if (!valid) return
    loading.value = true
    try {
      await userStore.login(form)
      ElMessage.success('登录成功')
      const redirect = route.query.redirect || '/dashboard'
      router.push(redirect)
    } catch (e) {
      // 错误已由拦截器提示
    } finally {
      loading.value = false
    }
  })
}

// ===== 注册 =====
const isRegister = ref(false)
const regLoading = ref(false)
const regFormRef = ref()
const regForm = reactive({
  roleCode: 'RUNNER',
  username: '',
  nickname: '',
  phone: '',
  credential: '',
  confirmPassword: ''
})

function validateConfirm(rule, value, callback) {
  if (value !== regForm.credential) {
    callback(new Error('两次输入的密码不一致'))
  } else {
    callback()
  }
}

const regRules = {
  roleCode: [{ required: true, message: '请选择身份', trigger: 'change' }],
  username: [
    { required: true, message: '请输入用户名', trigger: 'blur' },
    { min: 3, max: 50, message: '长度 3-50 位', trigger: 'blur' },
    { pattern: /^[A-Za-z0-9_]+$/, message: '仅字母、数字、下划线', trigger: 'blur' }
  ],
  credential: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 6, max: 64, message: '长度 6-64 位', trigger: 'blur' }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: validateConfirm, trigger: 'blur' }
  ]
}

function toggleRegister() {
  isRegister.value = !isRegister.value
  regFormRef.value?.clearValidate?.()
}

async function handleRegister() {
  await regFormRef.value.validate(async (valid) => {
    if (!valid) return
    regLoading.value = true
    try {
      await registerApi({
        roleCode: regForm.roleCode,
        username: regForm.username,
        nickname: regForm.nickname,
        phone: regForm.phone,
        credential: regForm.credential
      })
      ElMessage.success('注册成功，请登录')
      toggleRegister()
      form.username = regForm.username
      form.credential = ''
    } catch (e) {
      // 错误已由拦截器提示
    } finally {
      regLoading.value = false
    }
  })
}

onMounted(() => window.addEventListener('runclub-background-change', syncBackgroundTheme))
onBeforeUnmount(() => window.removeEventListener('runclub-background-change', syncBackgroundTheme))
</script>

<style scoped lang="scss">
/* ===== 爱莉希雅主题：往世乐土大厅 + 樱花粉紫 ===== */
.login-container {
  position: relative;
  min-height: 100vh;
  min-height: 100dvh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow-x: hidden;
  overflow-y: auto;
  padding: 24px;
  background: #f6e9f3;
}
/* 往世乐土大厅背景图（覆盖整屏，略微放大避免留白） */
.bg-hall {
  position: absolute;
  inset: 0;
  background: url('@/assets/elysia/hall.webp') center / cover no-repeat;
  transform: scale(1.04);
  filter: saturate(1.05) brightness(1.02);
}
.theme-run-club .bg-hall {
  background-image: url('@/assets/running/photos/run-club.jpg');
  filter: saturate(1.08) brightness(.88);
}
/* 粉色柔光纱，让前景文字读得清 */
.bg-veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(251, 234, 243, 0.55) 0%, rgba(232, 220, 245, 0.45) 50%, rgba(246, 217, 233, 0.55) 100%);
  backdrop-filter: blur(2px);
}
.theme-run-club .bg-veil {
  background: linear-gradient(135deg, rgba(223, 244, 239, .72), rgba(215, 234, 248, .58) 52%, rgba(247, 240, 217, .62));
}

/* 漂浮光斑 */
.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(60px);
  opacity: 0.55;
  animation: float 12s ease-in-out infinite;
}
.orb-1 { width: 420px; height: 420px; background: #f7c8e0; top: -120px; left: -80px; }
.orb-2 { width: 380px; height: 380px; background: #c9b0e8; bottom: -140px; right: -60px; animation-delay: -4s; }
.theme-run-club .orb-1 { background: #8fd8c4; }
.theme-run-club .orb-2 { background: #8fc4e8; }

/* 星芒点阵 */
.bg-sparkle {
  position: absolute;
  inset: 0;
  background-image:
    radial-gradient(2px 2px at 20% 30%, #fff 50%, transparent 51%),
    radial-gradient(2px 2px at 70% 20%, #fff 50%, transparent 51%),
    radial-gradient(1.5px 1.5px at 40% 70%, #fff 50%, transparent 51%),
    radial-gradient(1.5px 1.5px at 85% 60%, #fff 50%, transparent 51%),
    radial-gradient(2px 2px at 55% 45%, #fff 50%, transparent 51%);
  opacity: 0.7;
  pointer-events: none;
}

@keyframes float {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-28px) scale(1.06); }
}
@keyframes bob {
  0%, 100% { transform: translateY(0); }
  50% { transform: translateY(-8px); }
}

.login-wrap {
  position: relative;
  z-index: 2;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 48px;
  width: 100%;
  max-width: 1120px;
  margin: auto;
}

/* 爱莉希雅主视觉（登录卡片右侧） */
.elysia-stage {
  display: flex;
  flex-direction: column;
  align-items: center;
  animation: bob 4.5s ease-in-out infinite;
  .elysia-char {
    width: 300px;
    height: auto;
    filter: drop-shadow(0 16px 28px rgba(110, 74, 130, 0.24));
  }
  .elysia-quote {
    margin-top: 4px;
    font-size: 14px;
    color: var(--elysia-deep);
    font-style: italic;
    text-shadow: 0 1px 8px rgba(255, 255, 255, 0.9);
  }
}

.login-box {
  width: min(420px, 100%);
  flex: none;
  padding: 40px 38px 28px;
  background: rgba(255, 255, 255, 0.84);
  backdrop-filter: blur(20px);
  border: 1px solid rgba(255, 255, 255, 0.92);
  border-radius: 22px;
  box-shadow: 0 18px 50px rgba(110, 74, 130, 0.18), 0 0 0 1px rgba(234, 220, 234, 0.55) inset;
}
.theme-run-club .login-box { box-shadow: 0 18px 50px rgba(31, 91, 105, .22), 0 0 0 1px rgba(206, 235, 232, .7) inset; }
.theme-run-club .login-header .deco-star { color: #218b78; text-shadow: 0 0 12px rgba(66, 178, 153, .5); }
.theme-run-club .login-header h2 { color: #194f59; }
.theme-run-club .login-header .deco-line { background: linear-gradient(90deg, #45ad96, #6caed3); }
.theme-run-club .login-btn { background: #2f9b78 !important; box-shadow: 0 8px 20px rgba(39, 132, 113, .28); }
.theme-run-club .login-btn:hover { background: #248764 !important; }
.theme-run-club .login-tip { color: #426d73; }
.login-header {
  text-align: center;
  margin-bottom: 26px;
  .deco-star {
    font-size: 22px;
    color: var(--elysia-primary);
    margin-bottom: 6px;
    text-shadow: 0 0 12px rgba(213, 140, 182, 0.55);
  }
  h2 { font-size: 21px; color: var(--elysia-deep); margin-bottom: 8px; letter-spacing: 0.4px; font-weight: 700; }
  p { font-size: 12px; color: var(--elysia-text-mute); letter-spacing: 0.8px; }
  .deco-line {
    width: 70px; height: 3px; margin: 16px auto 0;
    background: linear-gradient(90deg, #e6b9d2, #c8b2e2);
    border-radius: 3px;
  }
}
.login-btn {
  width: 100%;
  background: var(--elysia-primary) !important;
  border: none !important;
  letter-spacing: 4px;
  font-weight: 600;
  box-shadow: 0 8px 20px rgba(163, 86, 138, 0.26);
  transition: transform 0.2s, box-shadow 0.2s;
}
.login-btn:hover {
  transform: translateY(-1px);
  background: var(--elysia-primary-hover) !important;
  box-shadow: 0 10px 24px rgba(163, 86, 138, 0.34);
}
.login-tip {
  margin-top: 14px;
  font-size: 12px;
  color: var(--elysia-text-sub);
  text-align: center;
  line-height: 1.6;
}
.login-switch {
  margin-top: 10px;
  font-size: 13px;
  color: var(--elysia-text-sub);
  text-align: center;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 4px;
}
.register-box {
  margin-left: 24px;
}
.role-group {
  width: 100%;
  display: flex;
}
.role-group :deep(.el-radio-button) { flex: 1; }
.role-group :deep(.el-radio-button__inner) { width: 100%; }

@media (max-width: 1020px) {
  .login-wrap { gap: 26px; }
  .elysia-stage .elysia-char { width: 248px; }
}
/* 窄屏时收起角色主视觉，保证登录框显示完整 */
@media (max-width: 900px) {
  .elysia-stage { display: none; }
  .login-container { padding: 20px; }
  .login-box { padding: 34px 26px 24px; }
}
@media (max-width: 380px) {
  .login-box { padding: 28px 18px 20px; }
  .login-header h2 { font-size: 19px; }
}
</style>
