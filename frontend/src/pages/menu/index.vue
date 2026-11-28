<script setup lang="ts">
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import { fetchMenu } from '@/api/menu'
import { resolveImageUrl } from '@/api/client'
import { useCartStore } from '@/stores/cart'
import type { MenuCategory, MenuItem } from '@/types/menu'
import { formatFen } from '@/utils/format'

const cart = useCartStore()
const categories = ref<MenuCategory[]>([])
const activeCategoryId = ref('')
const storeName = ref('灶边小馆')
const tableNo = ref('A08')
const loading = ref(true)
const loadError = ref('')
const searchKeyword = ref('')

const activeCategory = computed(
  () => categories.value.find((category) => category.id === activeCategoryId.value)
    || categories.value[0]
)

const visibleItems = computed(() => {
  const items = activeCategory.value?.items || []
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) {
    return items
  }
  return items.filter((item) =>
    `${item.name}${item.description}`.toLowerCase().includes(keyword)
  )
})

onLoad((options) => {
  const requestedTable = options?.tableNo || cart.tableNo
  if (requestedTable) {
    tableNo.value = decodeURIComponent(requestedTable).toUpperCase()
    cart.setTableNo(tableNo.value)
  }
  void loadMenu()
})

async function loadMenu() {
  loading.value = true
  loadError.value = ''
  try {
    const response = await fetchMenu()
    categories.value = response.categories
    storeName.value = response.storeName
    activeCategoryId.value = response.categories[0]?.id || ''
  } catch (error) {
    loadError.value = error instanceof Error ? error.message : '菜单加载失败'
  } finally {
    loading.value = false
  }
}

function selectCategory(categoryId: string) {
  activeCategoryId.value = categoryId
  searchKeyword.value = ''
}

function addItem(item: MenuItem) {
  cart.setTableNo(tableNo.value)
  cart.add(item)
}

function openCheckout() {
  if (!cart.totalQuantity) {
    uni.showToast({ title: '请先选择菜品', icon: 'none' })
    return
  }
  uni.navigateTo({ url: '/pages/checkout/index' })
}

function openCoupons() {
  uni.navigateTo({ url: '/pages/coupons/index' })
}

function goBack() {
  if (getCurrentPages().length > 1) {
    uni.navigateBack()
  } else {
    uni.reLaunch({ url: '/pages/home/index' })
  }
}
</script>

<template>
  <view class="menu-page">
    <view class="menu-header">
      <view class="nav-row">
        <button class="back-button" @tap="goBack">‹</button>
        <view class="nav-brand">
          <view class="nav-brand-name">{{ storeName }}</view>
          <view class="nav-brand-caption">堂食点餐</view>
        </view>
        <view class="table-chip">桌 {{ tableNo }}</view>
      </view>
      <view class="search-box">
        <text class="search-icon">⌕</text>
        <input
          v-model="searchKeyword"
          class="search-input"
          placeholder="搜索当前分类的菜品"
          confirm-type="search"
        />
      </view>
    </view>

    <view class="store-strip">
      <view class="open-badge"><text class="open-dot"></text>营业中</view>
      <view class="strip-copy">新鲜现做 · 预计 20 分钟上齐</view>
      <button class="coupon-shortcut" @tap="openCoupons">领券 ›</button>
    </view>

    <view v-if="loading" class="state-panel">
      <view class="loading-mark">灶</view>
      <view class="state-title">正在准备今日菜单</view>
      <view class="state-copy">请稍候片刻</view>
    </view>

    <view v-else-if="loadError" class="state-panel">
      <view class="state-title">菜单暂时没有端上来</view>
      <view class="state-copy">{{ loadError }}</view>
      <button class="retry-button" @tap="loadMenu">重新加载</button>
    </view>

    <view v-else class="menu-body">
      <scroll-view class="category-rail" scroll-y :show-scrollbar="false">
        <button
          v-for="category in categories"
          :key="category.id"
          class="category-tab"
          :class="{ 'category-tab-active': activeCategoryId === category.id }"
          @tap="selectCategory(category.id)"
        >
          <text class="category-tab-name">{{ category.name }}</text>
          <text class="category-tab-count">{{ category.items.length }}</text>
        </button>
      </scroll-view>

      <scroll-view class="dish-panel" scroll-y :show-scrollbar="false">
        <view v-if="activeCategory" class="dish-content">
          <view class="category-hero">
            <view>
              <view class="category-eyebrow">{{ activeCategory.eyebrow }}</view>
              <view class="category-title">{{ activeCategory.name }}</view>
              <view class="category-description">{{ activeCategory.description }}</view>
            </view>
            <view class="respect-note">按需点餐<br />珍惜粮食</view>
          </view>

          <view class="dish-list">
            <view
              v-for="item in visibleItems"
              :key="item.id"
              class="dish-card"
            >
              <view class="dish-visual" :style="{ background: item.tone }">
                <image
                  v-if="item.imageUrl"
                  class="dish-image"
                  :src="resolveImageUrl(item.imageUrl)"
                  mode="aspectFill"
                />
                <text v-else class="dish-emoji">{{ item.emoji }}</text>
                <text v-if="item.badge" class="dish-badge">{{ item.badge }}</text>
              </view>
              <view class="dish-info">
                <view class="dish-name">{{ item.name }}</view>
                <view class="dish-description">{{ item.description }}</view>
                <view class="dish-bottom">
                  <view class="dish-price">
                    <text class="currency">¥</text>{{ formatFen(item.priceFen) }}
                  </view>
                  <view class="quantity-control">
                    <button
                      v-if="cart.quantityOf(item.id)"
                      class="quantity-button minus-button"
                      @tap="cart.decrease(item.id)"
                    >
                      −
                    </button>
                    <text v-if="cart.quantityOf(item.id)" class="quantity-value">
                      {{ cart.quantityOf(item.id) }}
                    </text>
                    <button class="quantity-button plus-button" @tap="addItem(item)">＋</button>
                  </view>
                </view>
              </view>
            </view>
            <view v-if="!visibleItems.length" class="no-result">
              没有找到相关菜品，换个关键词试试。
            </view>
          </view>
        </view>
      </scroll-view>
    </view>

    <view class="cart-dock">
      <button class="coupon-assistant" @tap="openCoupons">
        <view class="assistant-icon">券</view>
        <view>
          <view class="assistant-title">优惠助手</view>
          <view class="assistant-copy">先领券再点餐</view>
        </view>
      </button>
      <button
        class="cart-button"
        :class="{ 'cart-button-empty': !cart.totalQuantity }"
        @tap="openCheckout"
      >
        <view class="cart-icon-wrap">
          <text class="cart-icon">▱</text>
          <view v-if="cart.totalQuantity" class="cart-badge">{{ cart.totalQuantity }}</view>
        </view>
        <view class="cart-price-wrap">
          <view class="cart-price">
            <text class="cart-currency">¥</text>{{ formatFen(cart.totalFen) }}
          </view>
          <view class="cart-copy">
            {{ cart.totalQuantity ? `共 ${cart.totalQuantity} 份` : '还没有选菜' }}
          </view>
        </view>
        <view class="cart-action">{{ cart.totalQuantity ? '选好了' : '去选菜' }}</view>
      </button>
    </view>
  </view>
</template>

<style lang="scss" scoped>
.menu-page {
  display: flex;
  flex-direction: column;
  height: 100vh;
  overflow: hidden;
  background: #f3f1ee;
}

.menu-header {
  flex: 0 0 auto;
  padding: calc(env(safe-area-inset-top) + 16rpx) 24rpx 18rpx;
  background: #fff;
}

.nav-row {
  display: flex;
  align-items: center;
  min-height: 68rpx;
  /* #ifdef MP-WEIXIN */
  padding-right: 180rpx;
  /* #endif */
}

.back-button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52rpx;
  height: 52rpx;
  color: #342e2a;
  font-size: 50rpx;
  line-height: 1;
}

.nav-brand {
  flex: 1;
  margin-left: 6rpx;
}

.nav-brand-name {
  color: #201c1a;
  font-family: 'Songti SC', 'STSong', serif;
  font-size: 32rpx;
  font-weight: 800;
}

.nav-brand-caption {
  margin-top: 2rpx;
  color: #a29489;
  font-size: 17rpx;
}

.table-chip {
  padding: 10rpx 17rpx;
  color: #a71925;
  font-size: 21rpx;
  font-weight: 700;
  background: #fff0f1;
  border: 1rpx solid #f2c8cc;
  border-radius: 15rpx;
}

.search-box {
  display: flex;
  align-items: center;
  height: 68rpx;
  padding: 0 19rpx;
  margin-top: 13rpx;
  background: #f4f2ef;
  border: 1rpx solid #e8e2dd;
  border-radius: 35rpx;
}

.search-icon {
  color: #9f938b;
  font-size: 31rpx;
}

.search-input {
  flex: 1;
  height: 68rpx;
  padding: 0 13rpx;
  color: #3b332e;
  font-size: 22rpx;
}

.store-strip {
  display: flex;
  flex: 0 0 auto;
  gap: 10rpx;
  align-items: center;
  height: 70rpx;
  padding: 0 24rpx;
  background: #fbf8f3;
  border-bottom: 1rpx solid #eee8e1;
}

.open-badge {
  display: flex;
  gap: 7rpx;
  align-items: center;
  color: #4c7e48;
  font-size: 18rpx;
  font-weight: 700;
}

.open-dot {
  width: 8rpx;
  height: 8rpx;
  background: #4c9349;
  border-radius: 50%;
}

.strip-copy {
  flex: 1;
  color: #8e837c;
  font-size: 18rpx;
}

.coupon-shortcut {
  color: #ad1b27;
  font-size: 19rpx;
  font-weight: 700;
}

.menu-body {
  display: flex;
  flex: 1;
  min-height: 0;
  padding-bottom: 116rpx;
}

.category-rail {
  flex: 0 0 154rpx;
  width: 154rpx;
  height: 100%;
  background: #ece8e3;
}

.category-tab {
  position: relative;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  width: 100%;
  min-height: 104rpx;
  padding: 16rpx 8rpx;
  color: #6e625b;
  font-size: 22rpx;
  line-height: 1.25;
}

.category-tab-active {
  color: #211c1a;
  font-weight: 800;
  background: #fff;
}

.category-tab-active::before {
  position: absolute;
  top: 30rpx;
  bottom: 30rpx;
  left: 0;
  width: 6rpx;
  content: '';
  background: #c31d2b;
  border-radius: 0 6rpx 6rpx 0;
}

.category-tab-name {
  text-align: center;
}

.category-tab-count {
  margin-top: 5rpx;
  color: #aaa097;
  font-size: 16rpx;
  font-weight: 400;
}

.dish-panel {
  flex: 1;
  width: 0;
  height: 100%;
}

.dish-content {
  min-height: 100%;
  padding: 20rpx 20rpx 34rpx;
  background: #fff;
}

.category-hero {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 3rpx 3rpx 18rpx;
}

.category-eyebrow {
  color: #b11d29;
  font-size: 15rpx;
  font-weight: 750;
  letter-spacing: 2rpx;
}

.category-title {
  margin-top: 5rpx;
  color: #211d1a;
  font-size: 31rpx;
  font-weight: 800;
}

.category-description {
  max-width: 380rpx;
  margin-top: 5rpx;
  color: #9b918a;
  font-size: 18rpx;
  line-height: 1.45;
}

.respect-note {
  padding: 8rpx 11rpx;
  color: #7c8e67;
  font-size: 14rpx;
  line-height: 1.35;
  text-align: right;
  background: #f0f4ea;
  border-radius: 10rpx;
}

.dish-list {
  display: flex;
  flex-direction: column;
  gap: 18rpx;
}

.dish-card {
  display: flex;
  gap: 17rpx;
  min-height: 190rpx;
}

.dish-visual {
  position: relative;
  flex: 0 0 184rpx;
  width: 184rpx;
  height: 184rpx;
  overflow: hidden;
  border-radius: 20rpx;
  box-shadow: 0 9rpx 18rpx rgba(52, 37, 30, 0.1);
}

.dish-image {
  width: 100%;
  height: 100%;
}

.dish-emoji {
  position: absolute;
  top: 50%;
  left: 50%;
  font-size: 78rpx;
  transform: translate(-50%, -50%);
}

.dish-badge {
  position: absolute;
  top: 9rpx;
  left: 9rpx;
  padding: 5rpx 10rpx;
  color: #fff;
  font-size: 15rpx;
  font-weight: 700;
  background: rgba(179, 25, 38, 0.9);
  border-radius: 8rpx;
}

.dish-info {
  display: flex;
  flex: 1;
  flex-direction: column;
  min-width: 0;
  padding: 5rpx 0 3rpx;
}

.dish-name {
  color: #251f1c;
  font-size: 27rpx;
  font-weight: 800;
  line-height: 1.25;
}

.dish-description {
  display: -webkit-box;
  margin-top: 8rpx;
  overflow: hidden;
  color: #9a9089;
  font-size: 18rpx;
  line-height: 1.45;
  -webkit-box-orient: vertical;
  -webkit-line-clamp: 2;
}

.dish-bottom {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  margin-top: auto;
}

.dish-price {
  color: #bd1c29;
  font-family: Georgia, 'Times New Roman', serif;
  font-size: 33rpx;
  font-weight: 800;
}

.currency {
  margin-right: 2rpx;
  font-family: sans-serif;
  font-size: 17rpx;
}

.quantity-control {
  display: flex;
  gap: 8rpx;
  align-items: center;
}

.quantity-button {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 50rpx;
  height: 50rpx;
  font-size: 31rpx;
  border-radius: 50%;
}

.plus-button {
  color: #fff;
  background: #c31d2b;
}

.minus-button {
  color: #a52c36;
  background: #fff0f1;
}

.quantity-value {
  min-width: 29rpx;
  color: #4c413b;
  font-size: 21rpx;
  font-weight: 700;
  text-align: center;
}

.no-result {
  padding: 90rpx 20rpx;
  color: #999089;
  font-size: 21rpx;
  text-align: center;
}

.state-panel {
  display: flex;
  flex: 1;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 80rpx 40rpx;
  text-align: center;
}

.loading-mark {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 96rpx;
  height: 96rpx;
  color: #fff;
  font-family: 'Songti SC', serif;
  font-size: 38rpx;
  background: #c31d2b;
  border-radius: 28rpx;
}

.state-title {
  margin-top: 22rpx;
  color: #3c332e;
  font-size: 28rpx;
  font-weight: 700;
}

.state-copy {
  margin-top: 8rpx;
  color: #9c928b;
  font-size: 21rpx;
}

.retry-button {
  padding: 16rpx 30rpx;
  margin-top: 22rpx;
  color: #fff;
  background: #c31d2b;
  border-radius: 18rpx;
}

.cart-dock {
  position: fixed;
  right: 16rpx;
  bottom: calc(14rpx + env(safe-area-inset-bottom));
  left: 16rpx;
  z-index: 20;
  display: flex;
  gap: 10rpx;
  height: 100rpx;
}

.coupon-assistant {
  display: flex;
  flex: 0 0 190rpx;
  gap: 10rpx;
  align-items: center;
  justify-content: center;
  color: #f6dcaa;
  background: #1e1c1a;
  border-radius: 22rpx;
}

.assistant-icon {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 44rpx;
  height: 44rpx;
  color: #2b2220;
  font-family: 'Songti SC', serif;
  font-size: 20rpx;
  font-weight: 700;
  background: #f0c681;
  border-radius: 12rpx;
}

.assistant-title {
  font-size: 21rpx;
  font-weight: 700;
}

.assistant-copy {
  margin-top: 3rpx;
  color: rgba(246, 220, 170, 0.55);
  font-size: 15rpx;
}

.cart-button {
  display: flex;
  flex: 1;
  align-items: center;
  min-width: 0;
  padding: 0 12rpx 0 18rpx;
  color: #fff;
  text-align: left;
  background: #c51d2b;
  border-radius: 22rpx;
  box-shadow: 0 15rpx 30rpx rgba(128, 15, 25, 0.22);
}

.cart-button-empty {
  background: #5f5650;
  box-shadow: none;
}

.cart-icon-wrap {
  position: relative;
  display: flex;
  align-items: center;
  justify-content: center;
  width: 52rpx;
  height: 52rpx;
}

.cart-icon {
  font-size: 38rpx;
}

.cart-badge {
  position: absolute;
  top: -7rpx;
  right: -5rpx;
  min-width: 29rpx;
  height: 29rpx;
  padding: 0 5rpx;
  color: #c41d2b;
  font-size: 16rpx;
  line-height: 29rpx;
  text-align: center;
  background: #fff;
  border-radius: 15rpx;
}

.cart-price-wrap {
  min-width: 0;
  margin-left: 10rpx;
}

.cart-price {
  font-family: Georgia, serif;
  font-size: 30rpx;
  font-weight: 800;
}

.cart-currency {
  margin-right: 2rpx;
  font-family: sans-serif;
  font-size: 17rpx;
}

.cart-copy {
  margin-top: 1rpx;
  color: rgba(255, 255, 255, 0.58);
  font-size: 15rpx;
}

.cart-action {
  margin-left: auto;
  padding-left: 10rpx;
  font-size: 23rpx;
  font-weight: 800;
  text-align: right;
}
</style>
