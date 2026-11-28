<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  clearAdminSession,
  createAdminCoupon,
  fetchAdminCoupons,
  getAdminSession,
  setAdminCouponActive
} from '@/api/admin'
import type { Coupon, CouponDiscountType } from '@/types/coupon'
import { formatFen } from '@/utils/format'

const coupons = ref<Coupon[]>([])
const loading = ref(true)
const submitting = ref(false)
const formOpen = ref(false)
const title = ref('')
const description = ref('')
const discountType = ref<CouponDiscountType>('FIXED')
const discountValue = ref('5')
const minimumYuan = ref('30')
const maxDiscountYuan = ref('')
const totalQuantity = ref('500')
const expiryDate = ref(defaultExpiryDate())
const adminName = computed(() => getAdminSession()?.displayName || '门店管理员')

onShow(() => {
  if (!getAdminSession()) {
    redirectToLogin()
    return
  }
  void loadCoupons()
})

async function loadCoupons() {
  loading.value = true
  try {
    coupons.value = await fetchAdminCoupons()
  } catch (error) {
    if (!handleAuthError(error)) {
      showError(error, '优惠券加载失败')
    }
  } finally {
    loading.value = false
  }
}

async function createCoupon() {
  if (!title.value.trim()) {
    uni.showToast({ title: '请填写优惠券名称', icon: 'none' })
    return
  }
  const value = Number(discountValue.value)
  if (!Number.isFinite(value) || value <= 0) {
    uni.showToast({ title: '请填写正确的优惠额度', icon: 'none' })
    return
  }

  submitting.value = true
  try {
    await createAdminCoupon({
      title: title.value.trim(),
      description: description.value.trim(),
      discountType: discountType.value,
      discountValue: discountType.value === 'FIXED'
        ? Math.round(value * 100)
        : Math.round(value),
      maxDiscountFen: discountType.value === 'PERCENT' && maxDiscountYuan.value
        ? Math.round(Number(maxDiscountYuan.value) * 100)
        : undefined,
      minimumFen: Math.round(Number(minimumYuan.value || 0) * 100),
      totalQuantity: totalQuantity.value
        ? Math.max(1, Math.round(Number(totalQuantity.value)))
        : undefined,
      startsAt: new Date().toISOString(),
      endsAt: new Date(`${expiryDate.value}T23:59:59+08:00`).toISOString(),
      active: true
    })
    formOpen.value = false
    resetForm()
    await loadCoupons()
    uni.showToast({ title: '优惠券已创建', icon: 'success' })
  } catch (error) {
    if (!handleAuthError(error)) {
      showError(error, '创建失败')
    }
  } finally {
    submitting.value = false
  }
}

async function toggleCoupon(coupon: Coupon, event: any) {
  const next = Boolean(event.detail.value)
  try {
    await setAdminCouponActive(coupon.id, next)
    coupon.active = next
    uni.showToast({ title: next ? '优惠券已启用' : '优惠券已停用', icon: 'success' })
  } catch (error) {
    if (!handleAuthError(error)) {
      showError(error, '状态更新失败')
    }
  }
}

function couponValue(coupon: Coupon) {
  if (coupon.discountType === 'FIXED') {
    return `¥${formatFen(coupon.discountValue)}`
  }
  return `${(100 - coupon.discountValue) / 10} 折`
}

function resetForm() {
  title.value = ''
  description.value = ''
  discountType.value = 'FIXED'
  discountValue.value = '5'
  minimumYuan.value = '30'
  maxDiscountYuan.value = ''
  totalQuantity.value = '500'
  expiryDate.value = defaultExpiryDate()
}

function goMenu() {
  uni.redirectTo({ url: '/pages/admin/menu/index' })
}

function logout() {
  clearAdminSession()
  uni.reLaunch({ url: '/pages/admin/login/index' })
}

function handleAuthError(error: unknown) {
  if (
    error instanceof Error
    && (error.message.includes('登录') || error.message.includes('管理员'))
  ) {
    redirectToLogin()
    return true
  }
  return false
}

function redirectToLogin() {
  clearAdminSession()
  uni.reLaunch({ url: '/pages/admin/login/index' })
}

function showError(error: unknown, fallback: string) {
  uni.showToast({
    title: error instanceof Error ? error.message : fallback,
    icon: 'none',
    duration: 2400
  })
}

function defaultExpiryDate() {
  const date = new Date()
  date.setFullYear(date.getFullYear() + 1)
  return date.toISOString().slice(0, 10)
}
</script>

<template>
  <view class="admin-page">
    <view class="admin-topbar">
      <view>
        <view class="admin-kicker">ZAOBIAN BACK OFFICE</view>
        <view class="admin-title">优惠券活动</view>
        <view class="admin-welcome">你好，{{ adminName }}</view>
      </view>
      <button class="logout-button" @tap="logout">退出</button>
    </view>

    <view class="nav-tabs">
      <button class="nav-tab" @tap="goMenu">菜品与价格</button>
      <view class="nav-tab nav-tab-active">优惠券</view>
    </view>

    <button class="create-toggle" @tap="formOpen = !formOpen">
      <text>{{ formOpen ? '收起创建表单' : '＋ 创建新优惠券' }}</text>
      <text class="toggle-arrow">{{ formOpen ? '⌃' : '⌄' }}</text>
    </button>

    <view v-if="formOpen" class="coupon-form">
      <view class="form-title">新建优惠券</view>
      <input v-model="title" class="form-input" placeholder="优惠券名称，例如：新客立减 5 元" maxlength="80" />
      <input v-model="description" class="form-input" placeholder="使用说明" maxlength="180" />

      <view class="type-row">
        <button
          class="type-chip"
          :class="{ 'type-chip-active': discountType === 'FIXED' }"
          @tap="discountType = 'FIXED'"
        >
          满减券
        </button>
        <button
          class="type-chip"
          :class="{ 'type-chip-active': discountType === 'PERCENT' }"
          @tap="discountType = 'PERCENT'"
        >
          折扣券
        </button>
      </view>

      <view class="form-grid">
        <label class="compact-field">
          <text>{{ discountType === 'FIXED' ? '优惠金额（元）' : '折扣比例（%）' }}</text>
          <input v-model="discountValue" class="compact-input" type="digit" />
        </label>
        <label class="compact-field">
          <text>门槛（元）</text>
          <input v-model="minimumYuan" class="compact-input" type="digit" />
        </label>
        <label v-if="discountType === 'PERCENT'" class="compact-field">
          <text>最高优惠（元）</text>
          <input v-model="maxDiscountYuan" class="compact-input" type="digit" />
        </label>
        <label class="compact-field">
          <text>发行数量</text>
          <input v-model="totalQuantity" class="compact-input" type="number" />
        </label>
        <label class="compact-field">
          <text>到期日期</text>
          <picker mode="date" :value="expiryDate" @change="expiryDate = $event.detail.value">
            <view class="date-picker">{{ expiryDate }}</view>
          </picker>
        </label>
      </view>

      <button class="submit-button" :disabled="submitting" @tap="createCoupon">
        {{ submitting ? '创建中…' : '发布优惠券' }}
      </button>
    </view>

    <view v-if="loading" class="state-card">正在读取优惠活动…</view>
    <view v-else class="coupon-list">
      <view v-for="coupon in coupons" :key="coupon.id" class="coupon-card">
        <view class="coupon-accent"></view>
        <view class="coupon-main">
          <view class="coupon-topline">
            <view class="coupon-value">{{ couponValue(coupon) }}</view>
            <switch
              :checked="coupon.active"
              color="#c51d2b"
              @change="toggleCoupon(coupon, $event)"
            />
          </view>
          <view class="coupon-title">{{ coupon.title }}</view>
          <view class="coupon-description">{{ coupon.description }}</view>
          <view class="coupon-meta">
            满 ¥{{ formatFen(coupon.minimumFen) }} 可用
            <text>·</text>
            已领 {{ coupon.claimedCount }}/{{ coupon.totalQuantity ?? '不限' }}
          </view>
          <view class="coupon-date">
            截止 {{ coupon.endsAt.slice(0, 10) }}
            <text :class="coupon.active ? 'status-on' : 'status-off'">
              {{ coupon.active ? '进行中' : '已停用' }}
            </text>
          </view>
        </view>
      </view>
      <view v-if="!coupons.length" class="state-card">还没有优惠券，先创建一张吧。</view>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.admin-page {
  min-height: 100vh;
  padding: calc(env(safe-area-inset-top) + 28rpx) 28rpx calc(52rpx + env(safe-area-inset-bottom));
  background: #f4f2ef;
}

.admin-topbar {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 18rpx 8rpx 24rpx;
}

.admin-kicker {
  color: #b2202c;
  font-size: 17rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
}

.admin-title {
  margin-top: 8rpx;
  color: #191716;
  font-size: 44rpx;
  font-weight: 800;
}

.admin-welcome {
  margin-top: 7rpx;
  color: #968d87;
  font-size: 21rpx;
}

.logout-button {
  padding: 14rpx 20rpx;
  color: #9c3c42;
  font-size: 21rpx;
  background: #fff;
  border: 2rpx solid #eadbdc;
  border-radius: 18rpx;
}

.nav-tabs {
  display: flex;
  gap: 12rpx;
  padding: 8rpx;
  background: #ebe7e2;
  border-radius: 22rpx;
}

.nav-tab {
  display: flex;
  flex: 1;
  align-items: center;
  justify-content: center;
  height: 72rpx;
  color: #766a63;
  font-size: 23rpx;
  font-weight: 650;
  border-radius: 16rpx;
}

.nav-tab-active {
  color: #a91b27;
  background: #fff;
  box-shadow: 0 7rpx 18rpx rgba(51, 37, 31, 0.08);
}

.create-toggle {
  display: flex;
  align-items: center;
  justify-content: space-between;
  width: 100%;
  height: 86rpx;
  padding: 0 24rpx;
  margin-top: 22rpx;
  color: #fff;
  font-size: 24rpx;
  font-weight: 700;
  background: #b61c29;
  border-radius: 22rpx;
}

.toggle-arrow {
  font-size: 28rpx;
}

.coupon-form {
  padding: 24rpx;
  margin-top: 16rpx;
  background: #fff;
  border-radius: 26rpx;
}

.form-title {
  margin-bottom: 16rpx;
  font-size: 28rpx;
  font-weight: 800;
}

.form-input {
  height: 78rpx;
  padding: 0 18rpx;
  margin-top: 12rpx;
  font-size: 23rpx;
  background: #f6f2ed;
  border-radius: 15rpx;
}

.type-row {
  display: flex;
  gap: 12rpx;
  margin-top: 16rpx;
}

.type-chip {
  flex: 1;
  padding: 16rpx;
  color: #756961;
  font-size: 21rpx;
  background: #f5f1ed;
  border: 2rpx solid transparent;
  border-radius: 14rpx;
}

.type-chip-active {
  color: #b21c29;
  font-weight: 700;
  background: #fff1f2;
  border-color: #d9a1a6;
}

.form-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14rpx;
  margin-top: 16rpx;
}

.compact-field {
  display: flex;
  flex-direction: column;
  gap: 8rpx;
  color: #85786f;
  font-size: 19rpx;
}

.compact-input,
.date-picker {
  height: 68rpx;
  padding: 0 16rpx;
  color: #352d29;
  font-size: 23rpx;
  line-height: 68rpx;
  background: #f6f2ed;
  border-radius: 13rpx;
}

.submit-button {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 84rpx;
  margin-top: 22rpx;
  color: #fff;
  font-size: 24rpx;
  font-weight: 700;
  background: #c51d2b;
  border-radius: 18rpx;
}

.coupon-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
  margin-top: 22rpx;
}

.coupon-card {
  position: relative;
  display: flex;
  overflow: hidden;
  background: #fff;
  border-radius: 26rpx;
  box-shadow: 0 8rpx 24rpx rgba(54, 39, 32, 0.05);
}

.coupon-accent {
  width: 12rpx;
  background: linear-gradient(#e6b35b, #c41d2b);
}

.coupon-main {
  flex: 1;
  padding: 22rpx 22rpx 20rpx 24rpx;
}

.coupon-topline {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.coupon-value {
  color: #bd1b29;
  font-family: Georgia, serif;
  font-size: 40rpx;
  font-weight: 800;
}

.coupon-title {
  margin-top: 8rpx;
  color: #261f1c;
  font-size: 27rpx;
  font-weight: 750;
}

.coupon-description {
  margin-top: 7rpx;
  color: #90857e;
  font-size: 20rpx;
  line-height: 1.5;
}

.coupon-meta,
.coupon-date {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-top: 13rpx;
  color: #7c6f66;
  font-size: 19rpx;
}

.coupon-date {
  justify-content: space-between;
  color: #aaa097;
}

.status-on {
  color: #49853e;
}

.status-off {
  color: #aaa09a;
}

.state-card {
  padding: 70rpx 20rpx;
  margin-top: 22rpx;
  color: #8e8179;
  text-align: center;
  background: #fff;
  border-radius: 26rpx;
}
</style>
