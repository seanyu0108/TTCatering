<script setup lang="ts">
import { ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { fetchMenu } from '@/api/menu'
import { resolveImageUrl } from '@/api/client'
import { useCartStore } from '@/stores/cart'
import type { MenuItem } from '@/types/menu'
import { formatFen } from '@/utils/format'

const cart = useCartStore()
const tableInput = ref('')
const featuredItems = ref<MenuItem[]>([])
const storeName = ref('灶边小馆')

onLoad((options) => {
  const tableNo = options?.tableNo
  if (tableNo) {
    openMenu(decodeURIComponent(tableNo))
    return
  }
  if (cart.tableNo) {
    tableInput.value = cart.tableNo
  }
})

onShow(() => {
  void loadFeatured()
})

async function loadFeatured() {
  try {
    const menu = await fetchMenu()
    storeName.value = menu.storeName
    featuredItems.value = menu.categories
      .flatMap((category) => category.items)
      .slice(0, 4)
  } catch {
    featuredItems.value = []
  }
}

function extractTableNo(value: string) {
  const content = value.trim()
  if (!content) {
    return ''
  }

  if (/^https?:\/\//i.test(content)) {
    const query = content.split('?')[1] || ''
    const match = query.match(/(?:tableNo|table)=([^&]+)/i)
    return match ? decodeURIComponent(match[1]).toUpperCase() : ''
  }

  return /^[a-z0-9-]{1,12}$/i.test(content) ? content.toUpperCase() : ''
}

function scanTable() {
  uni.scanCode({
    onlyFromCamera: true,
    scanType: ['qrCode'],
    success: (result) => {
      const tableNo = extractTableNo(result.result)
      if (!tableNo) {
        uni.showToast({ title: '未识别到有效桌号', icon: 'none' })
        return
      }
      openMenu(tableNo)
    },
    fail: () => {
      uni.showToast({ title: '扫码未完成，可手动输入桌号', icon: 'none' })
    }
  })
}

function submitTable() {
  const tableNo = tableInput.value.trim().toUpperCase()
  if (!tableNo) {
    uni.showToast({ title: '请先输入桌号', icon: 'none' })
    return
  }
  openMenu(tableNo)
}

function startOrder() {
  openMenu(tableInput.value.trim().toUpperCase() || cart.tableNo || 'A08')
}

function openMenu(tableNo: string) {
  cart.setTableNo(tableNo)
  uni.navigateTo({
    url: `/pages/menu/index?tableNo=${encodeURIComponent(tableNo)}`
  })
}

function openOrders() {
  uni.navigateTo({ url: '/pages/orders/index' })
}

function openCoupons() {
  uni.navigateTo({ url: '/pages/coupons/index' })
}

function openAdmin() {
  uni.navigateTo({ url: '/pages/admin/login/index' })
}
</script>

<template>
  <view class="home-page">
    <view class="topbar">
      <view class="brand">
        <view class="brand-seal">灶</view>
        <view>
          <view class="brand-name">{{ storeName }}</view>
          <view class="brand-caption">ZAOBIAN KITCHEN</view>
        </view>
      </view>
      <button class="history-pill" @tap="openOrders">
        <text class="history-icon">◷</text>
        我的订单
      </button>
    </view>

    <view class="hero-banner">
      <image class="hero-image" src="/static/menu/hero-dishes.jpg" mode="aspectFill" />
      <view class="hero-shade"></view>
      <view class="hero-copy">
        <view class="hero-eyebrow">SCAN · ORDER · ENJOY</view>
        <view class="hero-title">坐下，<br />慢慢吃。</view>
        <view class="hero-note">桌边扫码点餐，热菜现做现上</view>
        <button class="hero-button" @tap="scanTable">
          <text class="hero-button-icon">⌗</text>
          <view>
            <view class="hero-button-title">扫桌码开始点餐</view>
            <view class="hero-button-copy">ORDER NOW</view>
          </view>
          <text class="hero-arrow">›</text>
        </button>
      </view>
    </view>

    <view class="store-card">
      <view class="store-card-top">
        <view>
          <view class="store-status"><text class="status-dot"></text>营业中</view>
          <view class="store-title">{{ storeName }}</view>
          <view class="store-address">大堂桌边服务 · 今日食材新鲜到店</view>
        </view>
        <view class="store-time">
          <view>约 20</view>
          <text>分钟上齐</text>
        </view>
      </view>
      <view class="store-tags">
        <text>现点现做</text>
        <text>桌边服务</text>
        <text>可打包</text>
      </view>
      <button class="order-now" @tap="startOrder">
        <text>开始点餐</text>
        <text class="order-now-sub">ORDER NOW</text>
      </button>
    </view>

    <view class="quick-grid">
      <button class="quick-card quick-card-warm" @tap="openCoupons">
        <view class="quick-icon">券</view>
        <view class="quick-title">领券中心</view>
        <view class="quick-copy">点餐更划算</view>
      </button>
      <button class="quick-card" @tap="openOrders">
        <view class="quick-icon quick-icon-green">单</view>
        <view class="quick-title">我的订单</view>
        <view class="quick-copy">查看历史点餐</view>
      </button>
      <button class="quick-card" @tap="openAdmin">
        <view class="quick-icon quick-icon-dark">管</view>
        <view class="quick-title">商家管理</view>
        <view class="quick-copy">菜品与优惠券</view>
      </button>
    </view>

    <view class="table-card">
      <view>
        <view class="table-label">已到店？</view>
        <view class="table-title">输入桌号直接点餐</view>
      </view>
      <view class="table-entry">
        <text class="table-prefix">桌</text>
        <input
          v-model="tableInput"
          class="table-input"
          maxlength="12"
          placeholder="例如 A08"
          confirm-type="go"
          @confirm="submitTable"
        />
        <button class="table-submit" @tap="submitTable">进入</button>
      </view>
    </view>

    <view v-if="featuredItems.length" class="recommend-section">
      <view class="section-heading">
        <view>
          <view class="section-kicker">CHEF'S PICKS</view>
          <view class="section-title">今日推荐</view>
        </view>
        <button class="section-link" @tap="openMenu(tableInput || 'A08')">查看菜单 ›</button>
      </view>
      <view class="recommend-list">
        <button
          v-for="item in featuredItems"
          :key="item.id"
          class="recommend-card"
          @tap="openMenu(tableInput || 'A08')"
        >
          <image class="recommend-image" :src="resolveImageUrl(item.imageUrl)" mode="aspectFill" />
          <view class="recommend-copy">
            <view class="recommend-name">{{ item.name }}</view>
            <view class="recommend-price"><text>¥</text>{{ formatFen(item.priceFen) }}</view>
          </view>
          <view class="recommend-add">＋</view>
        </button>
      </view>
    </view>

    <view class="home-footer">灶边小馆 · 认真做饭，也认真生活</view>
  </view>
</template>

<style lang="scss" scoped>
.home-page {
  min-height: 100vh;
  padding: calc(env(safe-area-inset-top) + 24rpx) 28rpx calc(48rpx + env(safe-area-inset-bottom));
  background: #f3f1ee;
}

.topbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 22rpx;
  /* #ifdef MP-WEIXIN */
  padding-right: 180rpx;
  /* #endif */
}

.brand {
  display: flex;
  flex: 1;
  gap: 14rpx;
  align-items: center;
  min-width: 0;
}

.brand-seal {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 70rpx;
  height: 70rpx;
  color: #fff6e7;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 34rpx;
  background: #b61c29;
  border-radius: 19rpx;
  box-shadow: 0 10rpx 22rpx rgba(169, 23, 35, 0.18);
}

.brand-name {
  color: #201c1a;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 34rpx;
  font-weight: 800;
  letter-spacing: 2rpx;
}

.brand-caption {
  margin-top: 2rpx;
  color: #9f8d7f;
  font-size: 14rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
}

.history-pill {
  display: flex;
  flex-shrink: 0;
  gap: 7rpx;
  align-items: center;
  height: 62rpx;
  padding: 0 18rpx;
  color: #6f625b;
  font-size: 21rpx;
  background: #fff;
  border: 1rpx solid #e8e1db;
  border-radius: 31rpx;
}

.history-icon {
  color: #b71d29;
  font-size: 27rpx;
}

.hero-banner {
  position: relative;
  height: 470rpx;
  overflow: hidden;
  border-radius: 32rpx;
  box-shadow: 0 22rpx 44rpx rgba(67, 30, 20, 0.2);
}

.hero-image {
  position: absolute;
  width: 100%;
  height: 100%;
}

.hero-shade {
  position: absolute;
  inset: 0;
  background: linear-gradient(90deg, rgba(68, 8, 13, 0.95) 0%, rgba(86, 11, 17, 0.68) 48%, rgba(74, 8, 13, 0.08) 100%);
}

.hero-copy {
  position: relative;
  z-index: 1;
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  width: 56%;
  height: 100%;
  padding: 34rpx 0 30rpx 30rpx;
  color: #fff6e9;
}

.hero-eyebrow {
  color: #f0c88f;
  font-size: 16rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
}

.hero-title {
  margin-top: 16rpx;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 61rpx;
  font-weight: 800;
  line-height: 1.12;
}

.hero-note {
  margin-top: 12rpx;
  color: rgba(255, 246, 233, 0.62);
  font-size: 20rpx;
  line-height: 1.5;
}

.hero-button {
  display: flex;
  gap: 12rpx;
  align-items: center;
  width: 100%;
  min-height: 88rpx;
  padding: 12rpx 16rpx;
  margin-top: auto;
  color: #76131b;
  text-align: left;
  background: #f3d39b;
  border-radius: 19rpx;
}

.hero-button-icon {
  font-size: 32rpx;
}

.hero-button-title {
  font-size: 23rpx;
  font-weight: 750;
}

.hero-button-copy {
  margin-top: 2rpx;
  color: rgba(118, 19, 27, 0.58);
  font-size: 14rpx;
  letter-spacing: 2rpx;
}

.hero-arrow {
  margin-left: auto;
  font-size: 35rpx;
}

.store-card {
  padding: 26rpx;
  margin-top: 20rpx;
  background: #fff;
  border-radius: 28rpx;
  box-shadow: 0 10rpx 28rpx rgba(57, 44, 37, 0.05);
}

.store-card-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
}

.store-status {
  display: flex;
  gap: 8rpx;
  align-items: center;
  color: #4c744a;
  font-size: 19rpx;
  font-weight: 700;
}

.status-dot {
  width: 10rpx;
  height: 10rpx;
  background: #4e9849;
  border-radius: 50%;
  box-shadow: 0 0 0 6rpx rgba(78, 152, 73, 0.1);
}

.store-title {
  margin-top: 9rpx;
  color: #201c1a;
  font-size: 34rpx;
  font-weight: 800;
}

.store-address {
  margin-top: 7rpx;
  color: #9b918a;
  font-size: 20rpx;
}

.store-time {
  min-width: 118rpx;
  color: #b51d29;
  font-family: Georgia, serif;
  font-size: 29rpx;
  font-weight: 700;
  text-align: right;
}

.store-time text {
  display: block;
  margin-top: 3rpx;
  color: #a69b93;
  font-family: sans-serif;
  font-size: 17rpx;
  font-weight: 400;
}

.store-tags {
  display: flex;
  gap: 10rpx;
  margin-top: 18rpx;
}

.store-tags text {
  padding: 7rpx 13rpx;
  color: #81736a;
  font-size: 18rpx;
  background: #f5f2ef;
  border-radius: 10rpx;
}

.order-now {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 88rpx;
  margin-top: 20rpx;
  color: #fff;
  font-size: 27rpx;
  font-weight: 800;
  background: #c51d2b;
  border-radius: 19rpx;
  box-shadow: 0 12rpx 24rpx rgba(184, 26, 39, 0.16);
}

.order-now-sub {
  margin-left: 9rpx;
  font-size: 15rpx;
  font-weight: 500;
  opacity: 0.62;
  letter-spacing: 2rpx;
}

.quick-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 12rpx;
  margin-top: 18rpx;
}

.quick-card {
  display: flex;
  width: 100%;
  min-width: 0;
  flex-direction: column;
  align-items: flex-start;
  padding: 20rpx 17rpx;
  text-align: left;
  background: #fff;
  border-radius: 22rpx;
}

.quick-card-warm {
  background: #fff1e4;
}

.quick-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48rpx;
  height: 48rpx;
  color: #fff;
  font-family: 'Songti SC', serif;
  font-size: 22rpx;
  font-weight: 700;
  background: #c51d2b;
  border-radius: 14rpx;
}

.quick-icon-green {
  background: #64794d;
}

.quick-icon-dark {
  background: #393530;
}

.quick-title {
  margin-top: 13rpx;
  overflow: hidden;
  color: #2d2723;
  font-size: 22rpx;
  font-weight: 750;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.quick-copy {
  margin-top: 4rpx;
  overflow: hidden;
  color: #a39a94;
  font-size: 17rpx;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.table-card {
  padding: 24rpx;
  margin-top: 18rpx;
  background: #fff;
  border-radius: 25rpx;
}

.table-label {
  color: #b21c29;
  font-size: 18rpx;
  font-weight: 700;
  letter-spacing: 2rpx;
}

.table-title {
  margin-top: 5rpx;
  color: #2a2421;
  font-size: 25rpx;
  font-weight: 750;
}

.table-entry {
  display: flex;
  align-items: center;
  height: 76rpx;
  padding-left: 17rpx;
  margin-top: 16rpx;
  background: #f5f2ef;
  border-radius: 17rpx;
}

.table-prefix {
  color: #8e8179;
  font-size: 21rpx;
}

.table-input {
  flex: 1;
  height: 76rpx;
  padding: 0 12rpx;
  color: #2b2522;
  font-size: 24rpx;
}

.table-submit {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 116rpx;
  height: 60rpx;
  margin-right: 8rpx;
  color: #fff;
  font-size: 21rpx;
  font-weight: 700;
  background: #332e2a;
  border-radius: 14rpx;
}

.recommend-section {
  margin-top: 30rpx;
}

.section-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 0 6rpx 15rpx;
}

.section-kicker {
  color: #b21b28;
  font-size: 15rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
}

.section-title {
  margin-top: 5rpx;
  color: #211c19;
  font-size: 33rpx;
  font-weight: 800;
}

.section-link {
  color: #a04f42;
  font-size: 19rpx;
}

.recommend-list {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 13rpx;
}

.recommend-card {
  position: relative;
  overflow: hidden;
  text-align: left;
  background: #fff;
  border-radius: 22rpx;
}

.recommend-image {
  width: 100%;
  height: 215rpx;
}

.recommend-copy {
  padding: 15rpx 16rpx 18rpx;
}

.recommend-name {
  overflow: hidden;
  color: #302925;
  font-size: 23rpx;
  font-weight: 750;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.recommend-price {
  margin-top: 7rpx;
  color: #ba1c29;
  font-family: Georgia, serif;
  font-size: 27rpx;
  font-weight: 750;
}

.recommend-price text {
  margin-right: 2rpx;
  font-size: 17rpx;
}

.recommend-add {
  position: absolute;
  right: 13rpx;
  bottom: 14rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 48rpx;
  height: 48rpx;
  color: #fff;
  font-size: 31rpx;
  background: #c51d2b;
  border-radius: 14rpx;
}

.home-footer {
  padding: 38rpx 0 8rpx;
  color: #b0a8a2;
  font-size: 18rpx;
  text-align: center;
  letter-spacing: 2rpx;
}
</style>
