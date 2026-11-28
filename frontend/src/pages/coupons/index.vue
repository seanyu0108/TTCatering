<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { claimCoupon, fetchCoupons } from '@/api/coupons'
import type { Coupon } from '@/types/coupon'
import { formatFen } from '@/utils/format'

const coupons = ref<Coupon[]>([])
const loading = ref(true)
const claimingId = ref('')
const claimedCount = computed(() => coupons.value.filter((coupon) => coupon.claimed).length)

onShow(() => {
  void loadCoupons()
})

async function loadCoupons() {
  loading.value = true
  try {
    coupons.value = await fetchCoupons()
  } catch (error) {
    uni.showToast({
      title: error instanceof Error ? error.message : '优惠券加载失败',
      icon: 'none'
    })
  } finally {
    loading.value = false
  }
}

async function claim(coupon: Coupon) {
  if (coupon.claimed || claimingId.value) {
    return
  }
  claimingId.value = coupon.id
  try {
    const response = await claimCoupon(coupon.id)
    coupon.claimId = response.claimId
    coupon.claimed = true
    coupon.claimedCount += 1
    if (coupon.remainingQuantity !== undefined) {
      coupon.remainingQuantity = Math.max(0, coupon.remainingQuantity - 1)
    }
    uni.showToast({ title: '领取成功', icon: 'success' })
  } catch (error) {
    uni.showToast({
      title: error instanceof Error ? error.message : '领取失败',
      icon: 'none'
    })
  } finally {
    claimingId.value = ''
  }
}

function valueText(coupon: Coupon) {
  if (coupon.discountType === 'FIXED') {
    return `¥${formatFen(coupon.discountValue)}`
  }
  return `${(100 - coupon.discountValue) / 10}折`
}

function goMenu() {
  const pages = getCurrentPages()
  if (pages.length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/home/index' })
  }
}
</script>

<template>
  <view class="coupon-page">
    <view class="coupon-hero">
      <view class="hero-kicker">MY COUPONS</view>
      <view class="hero-title">今天也要好好吃饭</view>
      <view class="hero-copy">先领券，再点餐。结算时自动选择可用优惠。</view>
      <view class="wallet-badge">已领 {{ claimedCount }} 张</view>
    </view>

    <view v-if="loading" class="state">正在准备优惠券…</view>
    <view v-else class="coupon-stack">
      <view v-for="coupon in coupons" :key="coupon.id" class="coupon-ticket">
        <view class="ticket-value">
          <view class="value-main">{{ valueText(coupon) }}</view>
          <view class="value-caption">
            {{ coupon.discountType === 'FIXED' ? '立减' : '折扣' }}
          </view>
        </view>
        <view class="ticket-divider">
          <view class="ticket-notch ticket-notch-top"></view>
          <view class="ticket-dash"></view>
          <view class="ticket-notch ticket-notch-bottom"></view>
        </view>
        <view class="ticket-content">
          <view class="ticket-title">{{ coupon.title }}</view>
          <view class="ticket-description">{{ coupon.description }}</view>
          <view class="ticket-meta">满 ¥{{ formatFen(coupon.minimumFen) }} 可用</view>
          <button
            class="claim-button"
            :class="{ 'claim-button-done': coupon.claimed }"
            :disabled="coupon.claimed"
            @tap="claim(coupon)"
          >
            {{ coupon.claimed ? '已领取' : claimingId === coupon.id ? '领取中…' : '立即领取' }}
          </button>
        </view>
      </view>
      <view v-if="!coupons.length" class="empty-card">
        <view class="empty-title">暂时没有可领取的优惠券</view>
        <view class="empty-copy">新活动上线后会出现在这里。</view>
      </view>
    </view>

    <view class="coupon-tip">优惠券仅限当前顾客设备领取，每张优惠券限使用一次。</view>
    <button class="back-menu" @tap="goMenu">返回点餐</button>
  </view>
</template>

<style lang="scss" scoped>
.coupon-page {
  min-height: 100vh;
  padding: 24rpx 28rpx calc(48rpx + env(safe-area-inset-bottom));
  background: #f4f2ef;
}

.coupon-hero {
  position: relative;
  overflow: hidden;
  padding: 38rpx 30rpx 34rpx;
  color: #fff6e9;
  background: linear-gradient(135deg, #c7202f, #7e111b);
  border-radius: 30rpx;
}

.coupon-hero::before,
.coupon-hero::after {
  position: absolute;
  border-radius: 50%;
  content: '';
}

.coupon-hero::before {
  top: -90rpx;
  right: -70rpx;
  width: 260rpx;
  height: 260rpx;
  background: rgba(255, 221, 164, 0.16);
}

.coupon-hero::after {
  right: 70rpx;
  bottom: -150rpx;
  width: 210rpx;
  height: 210rpx;
  border: 2rpx solid rgba(255, 225, 179, 0.24);
}

.hero-kicker {
  color: #f3cc91;
  font-size: 18rpx;
  font-weight: 700;
  letter-spacing: 4rpx;
}

.hero-title {
  margin-top: 13rpx;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 44rpx;
  font-weight: 800;
}

.hero-copy {
  width: 76%;
  margin-top: 10rpx;
  color: rgba(255, 246, 233, 0.66);
  font-size: 21rpx;
  line-height: 1.6;
}

.wallet-badge {
  position: absolute;
  right: 28rpx;
  bottom: 28rpx;
  padding: 10rpx 16rpx;
  color: #7d111a;
  font-size: 19rpx;
  font-weight: 700;
  background: #f3d49d;
  border-radius: 14rpx;
}

.coupon-stack {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
  margin-top: 22rpx;
}

.coupon-ticket {
  display: flex;
  min-height: 230rpx;
  overflow: hidden;
  background: #fffaf5;
  border-radius: 26rpx;
  box-shadow: 0 10rpx 28rpx rgba(52, 38, 32, 0.06);
}

.ticket-value {
  display: flex;
  flex: 0 0 176rpx;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  color: #bd1d2a;
  background: #fff0ed;
}

.value-main {
  font-family: Georgia, 'Times New Roman', serif;
  font-size: 43rpx;
  font-weight: 800;
}

.value-caption {
  margin-top: 4rpx;
  color: #b46461;
  font-size: 19rpx;
}

.ticket-divider {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  width: 28rpx;
}

.ticket-dash {
  width: 2rpx;
  height: 100%;
  border-left: 2rpx dashed #eadad0;
}

.ticket-notch {
  position: absolute;
  left: 0;
  width: 28rpx;
  height: 28rpx;
  background: #f4f2ef;
  border-radius: 50%;
}

.ticket-notch-top {
  top: -14rpx;
}

.ticket-notch-bottom {
  bottom: -14rpx;
}

.ticket-content {
  position: relative;
  flex: 1;
  min-width: 0;
  padding: 22rpx 22rpx 20rpx 15rpx;
}

.ticket-title {
  color: #2b2320;
  font-size: 27rpx;
  font-weight: 800;
}

.ticket-description {
  margin-top: 7rpx;
  color: #948780;
  font-size: 19rpx;
  line-height: 1.45;
}

.ticket-meta {
  margin-top: 10rpx;
  color: #ac8b72;
  font-size: 19rpx;
}

.claim-button {
  position: absolute;
  right: 20rpx;
  bottom: 18rpx;
  padding: 10rpx 18rpx;
  color: #fff;
  font-size: 20rpx;
  font-weight: 700;
  background: #c51d2b;
  border-radius: 14rpx;
}

.claim-button-done {
  color: #9d9188;
  background: #eeeae6;
}

.coupon-tip {
  padding: 24rpx 18rpx;
  color: #a19992;
  font-size: 19rpx;
  line-height: 1.6;
  text-align: center;
}

.empty-card,
.state {
  padding: 90rpx 30rpx;
  color: #8c817a;
  text-align: center;
  background: #fff;
  border-radius: 26rpx;
}

.empty-title {
  color: #453a34;
  font-size: 28rpx;
  font-weight: 700;
}

.empty-copy {
  margin-top: 8rpx;
  font-size: 20rpx;
}

.back-menu {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 86rpx;
  color: #aa1e2a;
  font-size: 23rpx;
  font-weight: 700;
  background: #fff;
  border: 2rpx solid #ead9d5;
  border-radius: 22rpx;
}
</style>
