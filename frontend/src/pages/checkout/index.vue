<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { createOrder } from '@/api/orders'
import { fetchCoupons } from '@/api/coupons'
import { resolveImageUrl } from '@/api/client'
import { useCartStore } from '@/stores/cart'
import type { Coupon } from '@/types/coupon'
import type { OrderType } from '@/types/order'
import { formatFen } from '@/utils/format'

const cart = useCartStore()
const orderType = ref<OrderType>('DINE_IN')
const remark = ref('')
const submitting = ref(false)
const coupons = ref<Coupon[]>([])
const selectedCouponClaimId = ref('')
const idempotencyKey = `web-${Date.now()}-${Math.random().toString(16).slice(2)}`

const tableNo = computed(() => cart.tableNo || 'A08')
const claimedCoupons = computed(() =>
  coupons.value.filter((coupon) => coupon.claimed && coupon.claimId && !coupon.usedAt)
)
const selectedCoupon = computed(() =>
  claimedCoupons.value.find((coupon) => coupon.claimId === selectedCouponClaimId.value)
)
const discountFen = computed(() =>
  selectedCoupon.value ? couponDiscount(selectedCoupon.value) : 0
)
const payableFen = computed(() => Math.max(0, cart.totalFen - discountFen.value))

onShow(() => {
  void loadCoupons()
})

async function loadCoupons() {
  try {
    coupons.value = await fetchCoupons()
    const best = claimedCoupons.value
      .map((coupon) => ({ coupon, discount: couponDiscount(coupon) }))
      .filter((entry) => entry.discount > 0)
      .sort((left, right) => right.discount - left.discount)[0]
    selectedCouponClaimId.value = best?.coupon.claimId || ''
  } catch {
    coupons.value = []
  }
}

function couponDiscount(coupon: Coupon) {
  if (cart.totalFen < coupon.minimumFen) {
    return 0
  }
  if (coupon.discountType === 'FIXED') {
    return Math.min(cart.totalFen, coupon.discountValue)
  }
  const raw = Math.floor(cart.totalFen * coupon.discountValue / 100)
  return Math.min(
    cart.totalFen,
    coupon.maxDiscountFen ? Math.min(raw, coupon.maxDiscountFen) : raw
  )
}

function couponValue(coupon: Coupon) {
  if (coupon.discountType === 'FIXED') {
    return `减 ¥${formatFen(coupon.discountValue)}`
  }
  return `${(100 - coupon.discountValue) / 10} 折`
}

function chooseCoupon(claimId: string) {
  selectedCouponClaimId.value = claimId
}

function openCoupons() {
  uni.navigateTo({ url: '/pages/coupons/index' })
}

async function submitOrder() {
  if (!cart.lines.length || submitting.value) {
    return
  }

  submitting.value = true
  try {
    const order = await createOrder(
      {
        tableNo: tableNo.value,
        orderType: orderType.value,
        remark: remark.value.trim(),
        couponClaimId: selectedCouponClaimId.value || undefined,
        lines: cart.lines.map((line) => ({
          itemId: line.id,
          quantity: line.quantity
        }))
      },
      idempotencyKey
    )

    cart.clear()
    uni.redirectTo({
      url: `/pages/order/index?orderNo=${encodeURIComponent(order.orderNo)}&created=1`
    })
  } catch (error) {
    uni.showToast({
      title: error instanceof Error ? error.message : '下单失败，请重试',
      icon: 'none',
      duration: 2600
    })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <view class="checkout-page">
    <view class="checkout-heading">
      <view class="heading-kicker">CONFIRM ORDER</view>
      <view class="checkout-title">确认一下，马上开做</view>
      <view class="checkout-subtitle">桌号 {{ tableNo }} · 共 {{ cart.totalQuantity }} 份</view>
    </view>

    <view v-if="cart.lines.length" class="content-stack">
      <view class="panel">
        <view class="panel-heading">
          <view>
            <view class="panel-title">取餐方式</view>
            <view class="panel-caption">请选择本次用餐方式</view>
          </view>
          <view class="table-badge">桌 {{ tableNo }}</view>
        </view>
        <view class="order-type-grid">
          <button
            class="order-type-card"
            :class="{ 'order-type-active': orderType === 'DINE_IN' }"
            @tap="orderType = 'DINE_IN'"
          >
            <view class="type-icon">筷</view>
            <view class="type-copy">
              <view class="order-type-name">堂食</view>
              <view class="order-type-note">在店内享用</view>
            </view>
            <view class="type-check">{{ orderType === 'DINE_IN' ? '✓' : '' }}</view>
          </button>
          <button
            class="order-type-card"
            :class="{ 'order-type-active': orderType === 'TAKEAWAY' }"
            @tap="orderType = 'TAKEAWAY'"
          >
            <view class="type-icon">袋</view>
            <view class="type-copy">
              <view class="order-type-name">打包</view>
              <view class="order-type-note">打包带走</view>
            </view>
            <view class="type-check">{{ orderType === 'TAKEAWAY' ? '✓' : '' }}</view>
          </button>
        </view>
      </view>

      <view class="panel">
        <view class="panel-heading">
          <view>
            <view class="panel-title">菜品明细</view>
            <view class="panel-caption">厨房会按此清单准备</view>
          </view>
          <view class="quantity-badge">{{ cart.totalQuantity }} 份</view>
        </view>
        <view v-for="line in cart.lines" :key="line.id" class="checkout-line">
          <image
            v-if="line.imageUrl"
            class="line-image"
            :src="resolveImageUrl(line.imageUrl)"
            mode="aspectFill"
          />
          <view v-else class="line-visual" :style="{ background: line.tone }">
            {{ line.emoji }}
          </view>
          <view class="line-copy">
            <view class="line-name">{{ line.name }}</view>
            <view class="line-meta">¥{{ formatFen(line.priceFen) }} × {{ line.quantity }}</view>
          </view>
          <view class="line-total">¥{{ formatFen(line.priceFen * line.quantity) }}</view>
        </view>
      </view>

      <view class="coupon-panel">
        <view class="coupon-panel-head">
          <view class="coupon-title-wrap">
            <view class="coupon-icon">券</view>
            <view>
              <view class="panel-title">优惠券</view>
              <view class="panel-caption">
                {{ claimedCoupons.length ? `${claimedCoupons.length} 张已领取` : '先领券，点餐更划算' }}
              </view>
            </view>
          </view>
          <button class="coupon-manage" @tap="openCoupons">
            {{ claimedCoupons.length ? '去选券' : '去领券' }} ›
          </button>
        </view>
        <view v-if="claimedCoupons.length" class="coupon-options">
          <button
            v-for="coupon in claimedCoupons"
            :key="coupon.claimId"
            class="coupon-option"
            :class="{
              'coupon-option-active': selectedCouponClaimId === coupon.claimId,
              'coupon-option-disabled': couponDiscount(coupon) <= 0
            }"
            :disabled="couponDiscount(coupon) <= 0"
            @tap="chooseCoupon(coupon.claimId || '')"
          >
            <view class="option-radio">
              {{ selectedCouponClaimId === coupon.claimId ? '✓' : '' }}
            </view>
            <view class="option-main">
              <view class="option-value">{{ couponValue(coupon) }}</view>
              <view class="option-title">{{ coupon.title }}</view>
              <view class="option-meta">
                满 ¥{{ formatFen(coupon.minimumFen) }} 可用
                <text v-if="couponDiscount(coupon) <= 0"> · 当前订单未达门槛</text>
              </view>
            </view>
          </button>
          <button class="coupon-option no-coupon-option" @tap="chooseCoupon('')">
            <view class="option-radio">
              {{ !selectedCouponClaimId ? '✓' : '' }}
            </view>
            <view class="option-title">本单不使用优惠券</view>
          </button>
        </view>
      </view>

      <view class="panel remark-panel">
        <view class="panel-heading">
          <view class="panel-title">口味备注</view>
          <view class="panel-caption">选填</view>
        </view>
        <textarea
          v-model="remark"
          class="remark-input"
          maxlength="120"
          auto-height
          placeholder="例如：少辣，不要香菜"
          placeholder-class="remark-placeholder"
        ></textarea>
      </view>

      <view class="summary-panel">
        <view class="summary-row">
          <text>菜品小计</text>
          <text>¥{{ formatFen(cart.totalFen) }}</text>
        </view>
        <view v-if="discountFen > 0" class="summary-row summary-discount">
          <text>优惠券</text>
          <text>-¥{{ formatFen(discountFen) }}</text>
        </view>
        <view class="summary-row summary-total">
          <text>合计</text>
          <text><text class="summary-currency">¥</text>{{ formatFen(payableFen) }}</text>
        </view>
        <view class="summary-note">价格由服务端最终核算，当前演示版本不产生实际扣款</view>
      </view>
    </view>

    <view v-else class="empty-state">
      <view class="empty-icon">碗</view>
      <view class="empty-title">购物车还是空的</view>
      <view class="empty-copy">返回菜单挑选几道喜欢的菜吧</view>
    </view>

    <view class="checkout-footer">
      <view class="footer-total">
        <view class="footer-label">
          合计
          <text v-if="discountFen > 0" class="footer-saving">已优惠 ¥{{ formatFen(discountFen) }}</text>
        </view>
        <text class="footer-price">
          <text class="footer-currency">¥</text>{{ formatFen(payableFen) }}
        </text>
      </view>
      <button
        class="submit-button"
        :disabled="!cart.lines.length || submitting"
        @tap="submitOrder"
      >
        {{ submitting ? '提交中…' : '确认下单' }}
      </button>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.checkout-page {
  min-height: 100vh;
  padding: 24rpx 28rpx calc(154rpx + env(safe-area-inset-bottom));
  background: #f3f1ee;
}

.checkout-heading {
  padding: 12rpx 5rpx 26rpx;
}

.heading-kicker {
  color: #b21d29;
  font-size: 16rpx;
  font-weight: 750;
  letter-spacing: 3rpx;
}

.checkout-title {
  margin-top: 8rpx;
  color: #211c19;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 43rpx;
  font-weight: 800;
}

.checkout-subtitle {
  margin-top: 8rpx;
  color: #978c84;
  font-size: 21rpx;
}

.content-stack {
  display: flex;
  flex-direction: column;
  gap: 17rpx;
}

.panel,
.coupon-panel {
  padding: 24rpx;
  background: #fff;
  border-radius: 27rpx;
  box-shadow: 0 8rpx 24rpx rgba(57, 43, 36, 0.04);
}

.panel-heading {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
}

.panel-title {
  color: #2a2420;
  font-size: 27rpx;
  font-weight: 800;
}

.panel-caption {
  margin-top: 4rpx;
  color: #9e948d;
  font-size: 18rpx;
}

.table-badge,
.quantity-badge {
  padding: 8rpx 14rpx;
  color: #a41b27;
  font-size: 19rpx;
  font-weight: 700;
  background: #fff0f1;
  border-radius: 12rpx;
}

.order-type-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 14rpx;
}

.order-type-card {
  position: relative;
  display: flex;
  gap: 13rpx;
  align-items: center;
  min-height: 120rpx;
  padding: 17rpx;
  color: #5d514a;
  text-align: left;
  background: #f6f3ef;
  border: 2rpx solid transparent;
  border-radius: 20rpx;
}

.order-type-active {
  color: #9e1724;
  background: #fff3f1;
  border-color: #c82331;
}

.type-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 54rpx;
  height: 54rpx;
  color: #b4433f;
  font-family: 'Songti SC', serif;
  font-size: 24rpx;
  background: #fff;
  border-radius: 16rpx;
}

.type-copy {
  flex: 1;
}

.order-type-name {
  font-size: 24rpx;
  font-weight: 800;
}

.order-type-note {
  margin-top: 4rpx;
  color: #a39890;
  font-size: 17rpx;
}

.type-check {
  position: absolute;
  top: -2rpx;
  right: -2rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 34rpx;
  height: 34rpx;
  color: #fff;
  font-size: 19rpx;
  background: #c61e2c;
  border-radius: 0 18rpx 0 14rpx;
}

.checkout-line {
  display: flex;
  align-items: center;
  padding: 15rpx 0;
  border-top: 1rpx solid #f1ece7;
}

.checkout-line:first-of-type {
  padding-top: 0;
  border-top: 0;
}

.line-image,
.line-visual {
  width: 86rpx;
  height: 86rpx;
  margin-right: 17rpx;
  border-radius: 16rpx;
}

.line-visual {
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 39rpx;
}

.line-copy {
  flex: 1;
  min-width: 0;
}

.line-name {
  color: #302925;
  font-size: 24rpx;
  font-weight: 750;
}

.line-meta {
  margin-top: 7rpx;
  color: #9c928b;
  font-size: 18rpx;
}

.line-total {
  margin-left: 16rpx;
  color: #3a312c;
  font-family: Georgia, serif;
  font-size: 25rpx;
  font-weight: 750;
}

.coupon-panel {
  color: #fff4df;
  background: linear-gradient(135deg, #9f1722, #5d0e15);
}

.coupon-panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.coupon-title-wrap {
  display: flex;
  gap: 13rpx;
  align-items: center;
}

.coupon-title-wrap .panel-title {
  color: #fff4df;
}

.coupon-title-wrap .panel-caption {
  color: rgba(255, 244, 223, 0.58);
}

.coupon-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 54rpx;
  height: 54rpx;
  color: #79131b;
  font-family: 'Songti SC', serif;
  font-size: 24rpx;
  font-weight: 800;
  background: #efcf96;
  border-radius: 15rpx;
}

.coupon-manage {
  color: #efcf96;
  font-size: 19rpx;
  font-weight: 700;
}

.coupon-options {
  margin-top: 18rpx;
}

.coupon-option {
  display: flex;
  gap: 12rpx;
  align-items: flex-start;
  width: 100%;
  padding: 16rpx;
  margin-top: 10rpx;
  color: #f9e9ce;
  text-align: left;
  background: rgba(255, 255, 255, 0.08);
  border: 1rpx solid rgba(255, 226, 180, 0.16);
  border-radius: 17rpx;
}

.coupon-option-active {
  color: #5f1118;
  background: #f4dbad;
  border-color: #f4dbad;
}

.coupon-option-disabled {
  opacity: 0.42;
}

.option-radio {
  display: flex;
  flex: 0 0 31rpx;
  align-items: center;
  justify-content: center;
  width: 31rpx;
  height: 31rpx;
  margin-top: 2rpx;
  font-size: 17rpx;
  border: 2rpx solid currentColor;
  border-radius: 50%;
}

.option-main {
  flex: 1;
}

.option-value {
  font-family: Georgia, serif;
  font-size: 26rpx;
  font-weight: 800;
}

.option-title {
  font-size: 21rpx;
  font-weight: 700;
}

.option-meta {
  margin-top: 4rpx;
  color: inherit;
  font-size: 17rpx;
  opacity: 0.65;
}

.no-coupon-option {
  align-items: center;
}

.remark-input {
  width: 100%;
  min-height: 100rpx;
  padding: 18rpx;
  color: #3f352f;
  font-size: 22rpx;
  line-height: 1.6;
  background: #f7f4f1;
  border-radius: 17rpx;
}

.remark-placeholder {
  color: #b3a9a2;
}

.summary-panel {
  padding: 12rpx 6rpx 10rpx;
}

.summary-row {
  display: flex;
  justify-content: space-between;
  padding: 11rpx 5rpx;
  color: #776b63;
  font-size: 22rpx;
}

.summary-discount {
  color: #b51d29;
}

.summary-total {
  align-items: baseline;
  margin-top: 5rpx;
  padding-top: 20rpx;
  color: #29231f;
  font-family: Georgia, serif;
  font-size: 29rpx;
  font-weight: 800;
  border-top: 1rpx solid #ded7d0;
}

.summary-currency,
.footer-currency {
  margin-right: 3rpx;
  font-family: sans-serif;
  font-size: 18rpx;
}

.summary-note {
  padding: 8rpx 5rpx 0;
  color: #aaa19a;
  font-size: 17rpx;
}

.empty-state {
  padding: 120rpx 30rpx;
  text-align: center;
}

.empty-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 132rpx;
  height: 132rpx;
  margin: 0 auto;
  color: #aa9b91;
  font-family: 'Songti SC', serif;
  font-size: 40rpx;
  background: #e9e3dc;
  border-radius: 50%;
}

.empty-title {
  margin-top: 22rpx;
  color: #3e3530;
  font-size: 30rpx;
  font-weight: 750;
}

.empty-copy {
  margin-top: 8rpx;
  color: #9d938c;
  font-size: 21rpx;
}

.checkout-footer {
  position: fixed;
  right: 0;
  bottom: 0;
  left: 0;
  z-index: 10;
  display: flex;
  align-items: center;
  padding: 16rpx 24rpx calc(16rpx + env(safe-area-inset-bottom));
  background: #fff;
  border-top: 1rpx solid #ece5df;
}

.footer-total {
  display: flex;
  flex: 1;
  flex-direction: column;
}

.footer-label {
  color: #8d8179;
  font-size: 18rpx;
}

.footer-saving {
  margin-left: 7rpx;
  color: #b21c29;
}

.footer-price {
  margin-top: 2rpx;
  color: #c01d2a;
  font-family: Georgia, serif;
  font-size: 39rpx;
  font-weight: 800;
}

.submit-button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 314rpx;
  height: 94rpx;
  color: #fff;
  font-size: 27rpx;
  font-weight: 800;
  background: #c51d2b;
  border-radius: 23rpx;
}

.submit-button[disabled] {
  opacity: 0.5;
}
</style>
