<script setup lang="ts">
import { onShow } from '@dcloudio/uni-app'
import { ref } from 'vue'
import { getAdminSession, loginAdmin } from '@/api/admin'

const username = ref('admin')
const password = ref('')
const submitting = ref(false)
const errorMessage = ref('')

onShow(() => {
  if (getAdminSession()) {
    uni.redirectTo({ url: '/pages/admin/menu/index' })
  }
})

async function login() {
  if (!username.value.trim() || !password.value) {
    errorMessage.value = '请输入管理员账号和密码'
    return
  }
  submitting.value = true
  errorMessage.value = ''
  try {
    await loginAdmin(username.value.trim(), password.value)
    uni.redirectTo({ url: '/pages/admin/menu/index' })
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '登录失败'
  } finally {
    submitting.value = false
  }
}

function backHome() {
  uni.reLaunch({ url: '/pages/home/index' })
}
</script>

<template>
  <view class="admin-login">
    <view class="login-brand">
      <view class="brand-seal">灶</view>
      <view class="brand-name">灶边小馆</view>
      <view class="brand-subtitle">门店经营管理台</view>
    </view>

    <view class="login-card">
      <view class="card-eyebrow">MANAGER ACCESS</view>
      <view class="login-title">管理员登录</view>
      <view class="login-copy">管理菜品上下架、价格、图片与优惠活动</view>

      <view class="field">
        <text class="field-label">管理员账号</text>
        <input
          v-model="username"
          class="field-input"
          maxlength="60"
          placeholder="请输入账号"
          confirm-type="next"
        />
      </view>
      <view class="field">
        <text class="field-label">登录密码</text>
        <input
          v-model="password"
          class="field-input"
          password
          maxlength="120"
          placeholder="请输入密码"
          confirm-type="done"
          @confirm="login"
        />
      </view>

      <view v-if="errorMessage" class="login-error">{{ errorMessage }}</view>

      <button class="login-button" :disabled="submitting" @tap="login">
        {{ submitting ? '登录中…' : '进入管理后台' }}
      </button>
      <view class="login-hint">首次启动账号由 ADMIN_USERNAME 与 ADMIN_PASSWORD 配置。</view>
    </view>

    <button class="back-button" @tap="backHome">
      返回顾客点餐端
    </button>
  </view>
</template>

<style lang="scss" scoped>
.admin-login {
  min-height: 100vh;
  padding: calc(env(safe-area-inset-top) + 64rpx) 36rpx calc(44rpx + env(safe-area-inset-bottom));
  background:
    radial-gradient(circle at 92% 8%, rgba(255, 214, 156, 0.32), transparent 32%),
    linear-gradient(160deg, #9f1521 0%, #5c0d15 48%, #28080c 100%);
}

.login-brand {
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-bottom: 52rpx;
  color: #fff7eb;
}

.brand-seal {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 108rpx;
  height: 108rpx;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 54rpx;
  background: #f4d7a4;
  color: #8f1721;
  border-radius: 30rpx;
  box-shadow: 0 20rpx 40rpx rgba(20, 0, 0, 0.24);
}

.brand-name {
  margin-top: 22rpx;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 44rpx;
  font-weight: 700;
  letter-spacing: 5rpx;
}

.brand-subtitle {
  margin-top: 8rpx;
  color: rgba(255, 247, 235, 0.58);
  font-size: 21rpx;
  letter-spacing: 5rpx;
}

.login-card {
  padding: 42rpx 34rpx 36rpx;
  color: #261c19;
  background: #fffaf4;
  border-radius: 36rpx;
  box-shadow: 0 30rpx 80rpx rgba(34, 5, 8, 0.28);
}

.card-eyebrow {
  color: #b31d29;
  font-size: 19rpx;
  font-weight: 700;
  letter-spacing: 4rpx;
}

.login-title {
  margin-top: 12rpx;
  font-size: 42rpx;
  font-weight: 800;
}

.login-copy {
  margin-top: 10rpx;
  color: #94847c;
  font-size: 22rpx;
}

.field {
  margin-top: 30rpx;
}

.field-label {
  color: #635750;
  font-size: 22rpx;
  font-weight: 650;
}

.field-input {
  height: 94rpx;
  padding: 0 24rpx;
  margin-top: 12rpx;
  font-size: 28rpx;
  background: #f7f1ea;
  border: 2rpx solid #eaded3;
  border-radius: 22rpx;
}

.login-error {
  padding: 16rpx 20rpx;
  margin-top: 22rpx;
  color: #b21624;
  font-size: 22rpx;
  background: #ffebed;
  border-radius: 16rpx;
}

.login-button {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 98rpx;
  margin-top: 30rpx;
  color: #fff8ef;
  font-size: 29rpx;
  font-weight: 750;
  background: #c51d2b;
  border-radius: 24rpx;
  box-shadow: 0 16rpx 30rpx rgba(171, 21, 34, 0.2);
}

.login-button[disabled] {
  opacity: 0.65;
}

.login-hint {
  margin-top: 18rpx;
  color: #a4968d;
  font-size: 19rpx;
  line-height: 1.6;
  text-align: center;
}

.back-button {
  margin: 36rpx auto 0;
  color: rgba(255, 247, 235, 0.7);
  font-size: 23rpx;
}
</style>
