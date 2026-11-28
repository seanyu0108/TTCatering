<script setup lang="ts">
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { fetchOrders } from '@/api/orders'
import { useCartStore } from '@/stores/cart'
import type { Order } from '@/types/order'
import { formatDateTime, formatFen } from '@/utils/format'

const cart = useCartStore()
const orders = ref<Order[]>([])
const loading = ref(true)
const tableNo = ref('')

onShow(async () => {
  tableNo.value = cart.tableNo
  if (!tableNo.value) {
    loading.value = false
    return
  }

  try {
    orders.value = await fetchOrders(tableNo.value)
  } catch (error) {
    uni.showToast({
      title: error instanceof Error ? error.message : '订单加载失败',
      icon: 'none'
    })
  } finally {
    loading.value = false
  }
})

function openOrder(orderNo: string) {
  uni.navigateTo({
    url: `/pages/order/index?orderNo=${encodeURIComponent(orderNo)}`
  })
}

function goHome() {
  uni.reLaunch({ url: '/pages/home/index' })
}
</script>

<template>
  <view class="orders-page">
    <view class="orders-heading">
      <view class="heading-kicker">ORDER HISTORY</view>
      <view class="orders-title">我的订单</view>
      <view class="orders-subtitle">
        {{ tableNo ? `当前桌号 ${tableNo}` : '选择桌号后可查看历史订单' }}
      </view>
    </view>

    <view v-if="loading" class="empty-state">正在读取历史订单…</view>

    <view v-else-if="orders.length" class="orders-list">
      <button
        v-for="order in orders"
        :key="order.orderNo"
        class="order-item"
        hover-class="order-item-hover"
        @tap="openOrder(order.orderNo)"
      >
        <view class="order-item-top">
          <view class="store-line">
            <view class="store-mark">灶</view>
            <view>
              <view class="store-name">灶边小馆</view>
              <view class="order-number">订单 {{ order.orderNo }}</view>
            </view>
          </view>
          <view class="order-state">已下单</view>
        </view>
        <view class="order-summary">
          {{ order.lines.slice(0, 3).map((line) => line.name).join('、') }}
          {{ order.lines.length > 3 ? ' 等' : '' }}
        </view>
        <view class="order-details">
          <text>桌号 {{ order.tableNo }} · {{ order.orderType === 'TAKEAWAY' ? '打包' : '堂食' }}</text>
          <text>{{ formatDateTime(order.createdAt) }}</text>
        </view>
        <view class="order-item-bottom">
          <view>
            <text class="order-count">共 {{ order.totalQuantity }} 份</text>
            <text v-if="order.discountFen > 0" class="discount-text">
              已优惠 ¥{{ formatFen(order.discountFen) }}
            </text>
          </view>
          <view class="order-price-wrap">
            <text class="order-total">
              <text class="order-currency">¥</text>{{ formatFen(order.totalFen) }}
            </text>
            <text class="order-arrow">再来一单 ›</text>
          </view>
        </view>
      </button>
    </view>

    <view v-else class="orders-empty">
      <view class="empty-mark">单</view>
      <view class="empty-title">{{ tableNo ? '还没有历史订单' : '先选择一个桌号吧' }}</view>
      <view class="empty-copy">
        {{ tableNo ? '完成第一笔点餐后，订单会保存在这里。' : '历史订单按当前桌号查询。' }}
      </view>
      <button class="primary-button empty-button" @tap="goHome">去点餐</button>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.orders-page {
  min-height: 100vh;
  padding: 24rpx 28rpx calc(48rpx + env(safe-area-inset-bottom));
  background: #f3f1ee;
}

.orders-heading {
  padding: 12rpx 5rpx 26rpx;
}

.heading-kicker {
  color: #b21d29;
  font-size: 16rpx;
  font-weight: 750;
  letter-spacing: 3rpx;
}

.orders-title {
  margin-top: 8rpx;
  color: #211c19;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 43rpx;
  font-weight: 800;
}

.orders-subtitle {
  margin-top: 7rpx;
  color: #978d86;
  font-size: 20rpx;
}

.orders-list {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.order-item {
  width: 100%;
  padding: 23rpx;
  color: #352d28;
  text-align: left;
  background: #fff;
  border-radius: 26rpx;
  box-shadow: 0 8rpx 24rpx rgba(57, 42, 35, 0.045);
}

.order-item-hover {
  opacity: 0.82;
}

.order-item-top,
.order-details,
.order-item-bottom {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.store-line {
  display: flex;
  gap: 12rpx;
  align-items: center;
}

.store-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 54rpx;
  height: 54rpx;
  color: #fff;
  font-family: 'Songti SC', serif;
  font-size: 24rpx;
  background: #b71d2a;
  border-radius: 15rpx;
}

.store-name {
  color: #2f2824;
  font-size: 23rpx;
  font-weight: 800;
}

.order-number {
  margin-top: 3rpx;
  color: #a19891;
  font-size: 16rpx;
}

.order-state {
  padding: 7rpx 13rpx;
  color: #ab1c28;
  font-size: 18rpx;
  font-weight: 700;
  background: #fff0f1;
  border-radius: 11rpx;
}

.order-summary {
  margin-top: 20rpx;
  overflow: hidden;
  color: #2b2420;
  font-size: 27rpx;
  font-weight: 750;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.order-details {
  margin-top: 9rpx;
  color: #a0968f;
  font-size: 18rpx;
}

.order-item-bottom {
  margin-top: 19rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0ebe6;
}

.order-count {
  color: #9a8e86;
  font-size: 18rpx;
}

.discount-text {
  margin-left: 10rpx;
  color: #b31d29;
  font-size: 18rpx;
}

.order-price-wrap {
  display: flex;
  gap: 13rpx;
  align-items: center;
}

.order-total {
  color: #20201f;
  font-family: Georgia, serif;
  font-size: 31rpx;
  font-weight: 800;
}

.order-currency {
  margin-right: 2rpx;
  font-family: sans-serif;
  font-size: 18rpx;
}

.order-arrow {
  padding: 10rpx 15rpx;
  color: #fff;
  font-size: 18rpx;
  font-weight: 700;
  background: #c41d2b;
  border-radius: 12rpx;
}

.orders-empty,
.empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 110rpx 32rpx;
  color: #9c928b;
  text-align: center;
}

.empty-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 132rpx;
  height: 132rpx;
  color: #b51d29;
  font-family: 'Songti SC', serif;
  font-size: 42rpx;
  background: #fff0ed;
  border-radius: 42rpx;
}

.empty-title {
  margin-top: 25rpx;
  color: #403630;
  font-size: 29rpx;
  font-weight: 750;
}

.empty-copy {
  margin-top: 8rpx;
  font-size: 20rpx;
}

.empty-button {
  width: 250rpx;
  margin-top: 26rpx;
}
</style>
