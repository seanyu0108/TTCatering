<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchOrder } from '@/api/orders'
import { useCartStore } from '@/stores/cart'
import type { Order } from '@/types/order'
import { formatDateTime, formatFen } from '@/utils/format'

const cart = useCartStore()
const order = ref<Order | null>(null)
const loading = ref(true)
const errorMessage = ref('')
const created = ref(false)

const orderTypeLabel = computed(() =>
  order.value?.orderType === 'TAKEAWAY' ? '打包带走' : '堂食'
)
const pickupNumber = computed(() => order.value?.orderNo.slice(-4) || '')

onLoad(async (options) => {
  created.value = options?.created === '1'
  const orderNo = options?.orderNo
  if (!orderNo) {
    loading.value = false
    errorMessage.value = '缺少订单编号'
    return
  }

  try {
    order.value = await fetchOrder(orderNo)
  } catch (error) {
    errorMessage.value = error instanceof Error ? error.message : '订单加载失败'
  } finally {
    loading.value = false
  }
})

function goMenu() {
  uni.redirectTo({
    url: `/pages/menu/index?tableNo=${encodeURIComponent(order.value?.tableNo || cart.tableNo || 'A08')}`
  })
}

function goOrders() {
  uni.redirectTo({ url: '/pages/orders/index' })
}
</script>

<template>
  <view v-if="loading" class="result-state">正在读取订单…</view>

  <view v-else-if="order" class="order-page">
    <view class="success-card">
      <view class="success-mark">
        <view class="check-line check-line-one"></view>
        <view class="check-line check-line-two"></view>
      </view>
      <view class="success-copy">
        <view class="success-kicker">{{ created ? 'ORDER PLACED' : 'ORDER DETAIL' }}</view>
        <view class="success-title">{{ created ? '下单成功' : '订单详情' }}</view>
        <view class="success-subtitle">
          {{ created ? '厨房已经开始准备你的餐点' : '感谢你的光临，请慢慢享用' }}
        </view>
      </view>
      <view class="pickup-block">
        <view class="pickup-caption">取餐序号</view>
        <view class="pickup-number">{{ pickupNumber }}</view>
      </view>
    </view>

    <view class="status-card">
      <view class="status-top">
        <view>
          <view class="status-table">桌号 {{ order.tableNo }}</view>
          <view class="order-type">{{ orderTypeLabel }}</view>
        </view>
        <view class="status-pill">已下单</view>
      </view>
      <view class="progress-track">
        <view class="progress-line progress-line-active"></view>
        <view class="progress-step">
          <view class="progress-dot progress-dot-done"></view>
          <view class="progress-label progress-label-done">已下单</view>
        </view>
        <view class="progress-step">
          <view class="progress-dot"></view>
          <view class="progress-label">制作中</view>
        </view>
        <view class="progress-step">
          <view class="progress-dot"></view>
          <view class="progress-label">已完成</view>
        </view>
      </view>
    </view>

    <view class="detail-card">
      <view class="card-heading">
        <view class="card-title">菜品明细</view>
        <view class="card-count">{{ order.totalQuantity }} 份</view>
      </view>
      <view v-for="line in order.lines" :key="line.itemId" class="order-line">
        <view class="line-index">{{ line.name.slice(0, 1) }}</view>
        <view class="order-line-main">
          <text class="order-line-name">{{ line.name }}</text>
          <text class="order-line-quantity">× {{ line.quantity }}</text>
        </view>
        <view class="order-line-price">¥{{ formatFen(line.lineTotalFen) }}</view>
      </view>
      <view v-if="order.remark" class="order-remark">备注：{{ order.remark }}</view>
      <view v-if="order.discountFen > 0" class="order-summary-row discount-row">
        <text>优惠券 · {{ order.couponTitle }}</text>
        <text>-¥{{ formatFen(order.discountFen) }}</text>
      </view>
      <view class="order-summary-row">
        <text>菜品小计</text>
        <text>¥{{ formatFen(order.originalFen) }}</text>
      </view>
      <view class="total-row">
        <text>实付合计</text>
        <text class="total-price">¥{{ formatFen(order.totalFen) }}</text>
      </view>
    </view>

    <view class="order-meta">
      <view class="meta-row">
        <text>订单编号</text>
        <text>{{ order.orderNo }}</text>
      </view>
      <view class="meta-row">
        <text>下单时间</text>
        <text>{{ formatDateTime(order.createdAt) }}</text>
      </view>
    </view>

    <view class="action-row">
      <button class="secondary-button action-button" @tap="goOrders">全部订单</button>
      <button class="primary-button action-button" @tap="goMenu">继续加菜</button>
    </view>
  </view>

  <view v-else class="result-state">
    <view class="missing-title">没有找到这笔订单</view>
    <view class="missing-copy">{{ errorMessage }}</view>
    <button class="primary-button missing-button" @tap="goMenu">返回菜单</button>
  </view>
</template>

<style lang="scss" scoped>
.order-page {
  min-height: 100vh;
  padding: 20rpx 28rpx calc(52rpx + env(safe-area-inset-bottom));
  background: #f3f1ee;
}

.success-card {
  position: relative;
  display: flex;
  align-items: center;
  min-height: 190rpx;
  padding: 28rpx;
  overflow: hidden;
  color: #fff6e9;
  background: linear-gradient(135deg, #b91d2a, #711018);
  border-radius: 28rpx;
}

.success-card::after {
  position: absolute;
  top: -90rpx;
  right: -50rpx;
  width: 240rpx;
  height: 240rpx;
  content: '';
  border: 2rpx solid rgba(255, 229, 190, 0.2);
  border-radius: 50%;
}

.success-mark {
  position: relative;
  flex: 0 0 92rpx;
  width: 92rpx;
  height: 92rpx;
  background: #f1d7a1;
  border-radius: 50%;
}

.check-line {
  position: absolute;
  height: 7rpx;
  background: #8d1420;
  border-radius: 4rpx;
}

.check-line-one {
  top: 50rpx;
  left: 21rpx;
  width: 25rpx;
  transform: rotate(43deg);
}

.check-line-two {
  top: 43rpx;
  left: 37rpx;
  width: 38rpx;
  transform: rotate(-47deg);
}

.success-copy {
  flex: 1;
  min-width: 0;
  margin-left: 20rpx;
}

.success-kicker {
  color: #eccb98;
  font-size: 15rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
}

.success-title {
  margin-top: 5rpx;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 39rpx;
  font-weight: 800;
}

.success-subtitle {
  margin-top: 5rpx;
  color: rgba(255, 246, 233, 0.6);
  font-size: 18rpx;
}

.pickup-block {
  position: relative;
  z-index: 1;
  flex: 0 0 112rpx;
  text-align: right;
}

.pickup-caption {
  color: rgba(255, 246, 233, 0.55);
  font-size: 16rpx;
}

.pickup-number {
  margin-top: 2rpx;
  color: #f2d29b;
  font-family: Georgia, serif;
  font-size: 46rpx;
  font-weight: 800;
  letter-spacing: 2rpx;
}

.status-card,
.detail-card,
.order-meta {
  margin-top: 17rpx;
  background: #fff;
  border-radius: 26rpx;
}

.status-card {
  padding: 24rpx;
}

.status-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.status-table {
  color: #28221e;
  font-size: 30rpx;
  font-weight: 800;
}

.order-type {
  margin-top: 6rpx;
  color: #9b9088;
  font-size: 19rpx;
}

.status-pill {
  padding: 8rpx 15rpx;
  color: #ad1c28;
  font-size: 19rpx;
  font-weight: 700;
  background: #fff0f1;
  border-radius: 12rpx;
}

.progress-track {
  position: relative;
  display: flex;
  justify-content: space-between;
  margin: 34rpx 20rpx 0;
}

.progress-track::before {
  position: absolute;
  top: 10rpx;
  right: 18rpx;
  left: 18rpx;
  height: 2rpx;
  content: '';
  background: #e9e3de;
}

.progress-line-active {
  position: absolute;
  top: 10rpx;
  left: 18rpx;
  z-index: 1;
  width: 50%;
  height: 2rpx;
  background: #c41d2b;
}

.progress-step {
  position: relative;
  z-index: 2;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.progress-dot {
  width: 20rpx;
  height: 20rpx;
  background: #e8e2dd;
  border: 4rpx solid #fff;
  border-radius: 50%;
}

.progress-dot-done {
  background: #c41d2b;
}

.progress-label {
  margin-top: 6rpx;
  color: #aaa19a;
  font-size: 17rpx;
}

.progress-label-done {
  color: #b41d29;
  font-weight: 700;
}

.detail-card {
  padding: 24rpx;
}

.card-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 17rpx;
  border-bottom: 1rpx solid #f0ebe6;
}

.card-title {
  color: #2b2420;
  font-size: 27rpx;
  font-weight: 800;
}

.card-count {
  color: #a39991;
  font-size: 19rpx;
}

.order-line {
  display: flex;
  align-items: center;
  padding: 17rpx 0;
  border-bottom: 1rpx solid #f4f0ec;
}

.line-index {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 54rpx;
  height: 54rpx;
  margin-right: 13rpx;
  color: #9b3b3c;
  font-family: 'Songti SC', serif;
  font-size: 22rpx;
  background: #fbefed;
  border-radius: 14rpx;
}

.order-line-main {
  display: flex;
  flex: 1;
  gap: 8rpx;
  align-items: baseline;
  min-width: 0;
}

.order-line-name {
  color: #433832;
  font-size: 23rpx;
}

.order-line-quantity {
  color: #aaa099;
  font-size: 18rpx;
}

.order-line-price {
  color: #443a34;
  font-family: Georgia, serif;
  font-size: 23rpx;
  font-weight: 700;
}

.order-remark {
  padding: 13rpx 15rpx;
  margin-top: 15rpx;
  color: #8e827a;
  font-size: 19rpx;
  background: #f7f4f1;
  border-radius: 12rpx;
}

.order-summary-row {
  display: flex;
  justify-content: space-between;
  padding: 15rpx 0 0;
  color: #83766e;
  font-size: 20rpx;
}

.discount-row {
  color: #b31c28;
}

.total-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  padding-top: 18rpx;
  margin-top: 13rpx;
  color: #332b26;
  font-size: 23rpx;
  font-weight: 750;
  border-top: 1rpx solid #eee8e2;
}

.total-price {
  color: #bf1c29;
  font-family: Georgia, serif;
  font-size: 34rpx;
  font-weight: 800;
}

.order-meta {
  padding: 18rpx 22rpx;
}

.meta-row {
  display: flex;
  justify-content: space-between;
  padding: 7rpx 0;
  color: #a0958d;
  font-size: 18rpx;
}

.action-row {
  display: grid;
  grid-template-columns: 1fr 1.3fr;
  gap: 14rpx;
  margin-top: 20rpx;
}

.action-button {
  min-height: 88rpx;
}

.result-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 100vh;
  padding: 60rpx 48rpx;
  color: #938880;
  text-align: center;
  background: #f3f1ee;
}

.missing-title {
  color: #413731;
  font-size: 30rpx;
  font-weight: 750;
}

.missing-copy {
  margin-top: 9rpx;
  font-size: 21rpx;
}

.missing-button {
  width: 280rpx;
  margin-top: 25rpx;
}
</style>
