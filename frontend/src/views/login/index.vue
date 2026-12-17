<template>
  <div class="login-container">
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

      <!-- 爱莉希雅主视觉 -->
      <div class="elysia-stage">
        <img class="elysia-char" :src="elysiaHeart" alt="爱莉希雅" />
        <div class="elysia-quote">“如你所见，今天也要好好跑♪”</div>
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
import elysiaHeart from '@/assets/elysia/character-heart.webp'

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
/* ===== 爱莉希雅主题：往世乐土大厅 + 樱花粉紫 ===== */
.login-container {
  position: relative;
  height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
  overflow: hidden;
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
/* 粉色柔光纱，让前景文字读得清 */
.bg-veil {
  position: absolute;
  inset: 0;
  background: linear-gradient(135deg, rgba(251, 234, 243, 0.55) 0%, rgba(232, 220, 245, 0.45) 50%, rgba(246, 217, 233, 0.55) 100%);
  backdrop-filter: blur(2px);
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
  gap: 40px;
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
    filter: drop-shadow(0 18px 30px rgba(150, 90, 150, 0.35));
  }
  .elysia-quote {
    margin-top: 4px;
    font-size: 14px;
    color: #7d5b93;
    font-style: italic;
    text-shadow: 0 1px 6px rgba(255, 255, 255, 0.85);
  }
}

.login-box {
  width: 420px;
  padding: 42px 40px 30px;
  background: rgba(255, 255, 255, 0.78);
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

/* 窄屏时收起角色主视觉，保证登录框显示完整 */
@media (max-width: 900px) {
  .elysia-stage { display: none; }
}
</style>
