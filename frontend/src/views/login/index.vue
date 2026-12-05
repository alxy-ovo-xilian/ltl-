<template>
  <div class="login-container">
    <!-- 爱莉希雅主题：樱花粉紫光斑背景 -->
    <div class="bg-orb orb-1"></div>
    <div class="bg-orb orb-2"></div>
    <div class="bg-orb orb-3"></div>
    <div class="bg-sparkle"></div>

    <div class="login-box">
      <div class="login-header">
        <div class="deco-star">✦</div>
        <h2>路跑社群活动组织与签到管理系统</h2>
        <p>Run Club Activity &amp; Check-in Management</p>
        <div class="deco-line"></div>
      </div>
      <el-form ref="formRef" :model="form" :rules="rules" class="login-form" @keyup.enter="handleLogin">
        <el-form-item prop="username">
          <el-input v-model="form.username" placeholder="请输入用户名" size="large" :prefix-icon="User" clearable />
        </el-form-item>
        <el-form-item prop="credential">
          <el-input v-model="form.credential" type="credential" placeholder="请输入密码" size="large" :prefix-icon="Lock" show-credential clearable />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" size="large" :loading="loading" class="login-btn" @click="handleLogin">
            登 录
          </el-button>
        </el-form-item>
      </el-form>
      <div class="login-tip">
        测试账号：admin / captain / runner1，密码均为 123456
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, reactive } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { ElMessage } from 'element-plus'
import { User, Lock } from '@element-plus/icons-vue'
import { useUserStore } from '@/store/user'

const router = useRouter()
const route = useRoute()
const userStore = useUserStore()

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
</script>

<style scoped lang="scss">
/* ===== 爱莉希雅主题：樱花粉紫 ===== */
.login-container {
  position: relative;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
  background:
    radial-gradient(circle at 15% 20%, rgba(247, 200, 224, 0.85) 0%, transparent 45%),
    radial-gradient(circle at 85% 15%, rgba(217, 194, 236, 0.85) 0%, transparent 45%),
    radial-gradient(circle at 75% 85%, rgba(233, 166, 196, 0.8) 0%, transparent 50%),
    linear-gradient(135deg, #fbeaf3 0%, #e8dcf5 45%, #f6d9e9 100%);
}

/* 漂浮光斑 */
.bg-orb {
  position: absolute;
  border-radius: 50%;
  filter: blur(60px);
  opacity: 0.65;
  animation: float 12s ease-in-out infinite;
}
.orb-1 { width: 420px; height: 420px; background: #f7c8e0; top: -120px; left: -80px; }
.orb-2 { width: 380px; height: 380px; background: #c9b0e8; bottom: -140px; right: -60px; animation-delay: -4s; }
.orb-3 { width: 300px; height: 300px; background: #ffd6e8; top: 40%; right: 12%; animation-delay: -8s; }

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
}

@keyframes float {
  0%, 100% { transform: translateY(0) scale(1); }
  50% { transform: translateY(-28px) scale(1.06); }
}

.login-box {
  position: relative;
  z-index: 2;
  width: 420px;
  padding: 42px 40px 30px;
  background: rgba(255, 255, 255, 0.72);
  backdrop-filter: blur(18px);
  border: 1px solid rgba(255, 255, 255, 0.9);
  border-radius: 20px;
  box-shadow: 0 18px 50px rgba(180, 120, 170, 0.28), 0 0 0 1px rgba(233, 166, 196, 0.35) inset;
}
.login-header {
  text-align: center;
  margin-bottom: 28px;
  .deco-star {
    font-size: 22px;
    color: #d98cb7;
    margin-bottom: 6px;
    text-shadow: 0 0 12px rgba(233, 166, 196, 0.9);
  }
  h2 { font-size: 21px; color: #6e4e8e; margin-bottom: 8px; letter-spacing: 0.5px; }
  p { font-size: 12px; color: #a98bbd; letter-spacing: 1px; }
  .deco-line {
    width: 70px; height: 3px; margin: 16px auto 0;
    background: linear-gradient(90deg, #f7c8e0, #c9b0e8);
    border-radius: 3px;
  }
}
.login-btn {
  width: 100%;
  background: linear-gradient(135deg, #e9a6c4 0%, #b892d0 100%) !important;
  border: none !important;
  letter-spacing: 4px;
  font-weight: 600;
  box-shadow: 0 8px 20px rgba(184, 146, 208, 0.45);
  transition: transform 0.2s, box-shadow 0.2s;
}
.login-btn:hover {
  transform: translateY(-1px);
  box-shadow: 0 10px 26px rgba(184, 146, 208, 0.6);
}
.login-tip {
  margin-top: 14px;
  font-size: 12px;
  color: #a98bbd;
  text-align: center;
}
</style>
