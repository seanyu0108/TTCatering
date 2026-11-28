<script setup lang="ts">
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import {
  clearAdminSession,
  fetchAdminMenu,
  getAdminSession,
  resetAdminMenuImage,
  updateAdminMenuItem,
  uploadAdminMenuImage
} from '@/api/admin'
import { resolveImageUrl } from '@/api/client'
import type { AdminMenuCategory, AdminMenuItem } from '@/types/menu'

interface ItemDraft {
  name: string
  description: string
  priceYuan: string
  active: boolean
  saving: boolean
  uploading: boolean
}

const categories = ref<AdminMenuCategory[]>([])
const drafts = ref<Record<string, ItemDraft>>({})
const loading = ref(true)
const loadError = ref('')
const adminName = computed(() => getAdminSession()?.displayName || '门店管理员')

onShow(() => {
  if (!getAdminSession()) {
    redirectToLogin()
    return
  }
  void loadMenu()
})

async function loadMenu() {
  loading.value = true
  loadError.value = ''
  try {
    categories.value = await fetchAdminMenu()
    const nextDrafts: Record<string, ItemDraft> = {}
    for (const category of categories.value) {
      for (const item of category.items) {
        nextDrafts[item.id] = {
          name: item.name,
          description: item.description,
          priceYuan: (item.priceFen / 100).toFixed(2),
          active: item.active,
          saving: false,
          uploading: false
        }
      }
    }
    drafts.value = nextDrafts
  } catch (error) {
    if (handleAuthError(error)) {
      return
    }
    loadError.value = error instanceof Error ? error.message : '菜品加载失败'
  } finally {
    loading.value = false
  }
}

async function saveItem(item: AdminMenuItem) {
  const draft = drafts.value[item.id]
  const priceFen = Math.round(Number(draft.priceYuan) * 100)
  if (!draft.name.trim() || !Number.isFinite(priceFen) || priceFen < 0) {
    uni.showToast({ title: '请检查菜品名称和价格', icon: 'none' })
    return
  }

  draft.saving = true
  try {
    await updateAdminMenuItem(item.id, {
      name: draft.name.trim(),
      description: draft.description.trim(),
      priceFen,
      active: draft.active
    })
    item.name = draft.name.trim()
    item.description = draft.description.trim()
    item.priceFen = priceFen
    item.active = draft.active
    showSuccess('菜品已保存')
  } catch (error) {
    if (!handleAuthError(error)) {
      showError(error, '保存失败')
    }
  } finally {
    draft.saving = false
  }
}

async function toggleItem(item: AdminMenuItem, event: any) {
  const nextActive = Boolean(event.detail.value)
  try {
    const result = await updateAdminMenuItem(item.id, {
      name: item.name,
      description: item.description,
      priceFen: item.priceFen,
      active: nextActive
    })
    item.active = result.active
    drafts.value[item.id].active = result.active
    showSuccess(nextActive ? '菜品已上架' : '菜品已下架')
  } catch (error) {
    drafts.value[item.id].active = item.active
    if (!handleAuthError(error)) {
      showError(error, '状态更新失败')
    }
  }
}

function chooseImage(item: AdminMenuItem) {
  uni.chooseImage({
    count: 1,
    sizeType: ['compressed'],
    sourceType: ['album', 'camera'],
    success: async (result) => {
      const filePath = (result as { tempFilePaths: string[] }).tempFilePaths[0]
      const draft = drafts.value[item.id]
      draft.uploading = true
      try {
        const response = await uploadAdminMenuImage(item.id, filePath)
        item.imageUrl = response.imageUrl
        showSuccess('菜品图片已更新')
      } catch (error) {
        if (!handleAuthError(error)) {
          showError(error, '图片上传失败')
        }
      } finally {
        draft.uploading = false
      }
    }
  })
}

async function resetImage(item: AdminMenuItem) {
  const draft = drafts.value[item.id]
  draft.uploading = true
  try {
    const response = await resetAdminMenuImage(item.id)
    item.imageUrl = response.imageUrl
    showSuccess('已恢复默认菜品图')
  } catch (error) {
    if (!handleAuthError(error)) {
      showError(error, '恢复默认图失败')
    }
  } finally {
    draft.uploading = false
  }
}

function goCoupons() {
  uni.redirectTo({ url: '/pages/admin/coupons/index' })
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

function showSuccess(title: string) {
  uni.showToast({ title, icon: 'success' })
}

function showError(error: unknown, fallback: string) {
  uni.showToast({
    title: error instanceof Error ? error.message : fallback,
    icon: 'none',
    duration: 2400
  })
}
</script>

<template>
  <view class="admin-page">
    <view class="admin-topbar">
      <view>
        <view class="admin-kicker">ZAOBIAN BACK OFFICE</view>
        <view class="admin-title">菜品管理</view>
        <view class="admin-welcome">你好，{{ adminName }}</view>
      </view>
      <button class="logout-button" @tap="logout">退出</button>
    </view>

    <view class="nav-tabs">
      <view class="nav-tab nav-tab-active">菜品与价格</view>
      <button class="nav-tab" @tap="goCoupons">优惠券</button>
    </view>

    <view v-if="loading" class="state-card">正在读取菜品…</view>
    <view v-else-if="loadError" class="state-card">
      <view>{{ loadError }}</view>
      <button class="retry-button" @tap="loadMenu">重新加载</button>
    </view>

    <view v-else class="category-stack">
      <view v-for="category in categories" :key="category.id" class="category-block">
        <view class="category-heading">
          <view>
            <view class="category-name">{{ category.name }}</view>
            <view class="category-copy">{{ category.description }}</view>
          </view>
          <view class="category-count">{{ category.items.length }} 道</view>
        </view>

        <view class="item-stack">
          <view v-for="item in category.items" :key="item.id" class="item-card">
            <view class="item-main">
              <view class="image-wrap">
                <image
                  class="item-image"
                  :src="resolveImageUrl(item.imageUrl)"
                  mode="aspectFill"
                />
                <view v-if="!item.active" class="offline-mask">已下架</view>
              </view>

              <view class="item-fields">
                <view class="field-row field-row-title">
                  <input
                    v-model="drafts[item.id].name"
                    class="name-input"
                    maxlength="100"
                  />
                  <switch
                    :checked="drafts[item.id].active"
                    color="#c51d2b"
                    @change="toggleItem(item, $event)"
                  />
                </view>
                <input
                  v-model="drafts[item.id].description"
                  class="description-input"
                  maxlength="240"
                />
                <view class="price-row">
                  <text class="price-label">售价 ¥</text>
                  <input
                    v-model="drafts[item.id].priceYuan"
                    class="price-input"
                    type="digit"
                  />
                  <text class="price-unit">元</text>
                </view>
              </view>
            </view>

            <view class="item-actions">
              <button
                class="image-action"
                :disabled="drafts[item.id].uploading"
                @tap="chooseImage(item)"
              >
                {{ drafts[item.id].uploading ? '处理中…' : '上传图片' }}
              </button>
              <button class="reset-action" @tap="resetImage(item)">恢复默认图</button>
              <button
                class="save-action"
                :disabled="drafts[item.id].saving"
                @tap="saveItem(item)"
              >
                {{ drafts[item.id].saving ? '保存中…' : '保存修改' }}
              </button>
            </view>
          </view>
        </view>
      </view>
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

.category-stack {
  margin-top: 28rpx;
}

.category-block {
  margin-bottom: 28rpx;
}

.category-heading {
  display: flex;
  align-items: flex-end;
  justify-content: space-between;
  padding: 0 8rpx 16rpx;
}

.category-name {
  color: #231e1b;
  font-size: 30rpx;
  font-weight: 800;
}

.category-copy {
  margin-top: 5rpx;
  color: #99908a;
  font-size: 20rpx;
}

.category-count {
  color: #a1938a;
  font-size: 20rpx;
}

.item-stack {
  display: flex;
  flex-direction: column;
  gap: 16rpx;
}

.item-card {
  padding: 20rpx;
  background: #fff;
  border-radius: 28rpx;
  box-shadow: 0 10rpx 26rpx rgba(58, 43, 36, 0.05);
}

.item-main {
  display: flex;
  gap: 20rpx;
}

.image-wrap {
  position: relative;
  flex: 0 0 164rpx;
  width: 164rpx;
  height: 164rpx;
  overflow: hidden;
  background: #eee7df;
  border-radius: 22rpx;
}

.item-image {
  width: 100%;
  height: 100%;
}

.offline-mask {
  position: absolute;
  right: 0;
  bottom: 0;
  left: 0;
  padding: 10rpx;
  color: #fff;
  font-size: 19rpx;
  text-align: center;
  background: rgba(34, 29, 27, 0.72);
}

.item-fields {
  flex: 1;
  min-width: 0;
}

.field-row-title {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.name-input {
  flex: 1;
  height: 54rpx;
  color: #26201d;
  font-size: 27rpx;
  font-weight: 750;
}

.description-input {
  width: 100%;
  height: 50rpx;
  margin-top: 8rpx;
  color: #988e88;
  font-size: 20rpx;
}

.price-row {
  display: flex;
  align-items: baseline;
  margin-top: 16rpx;
  color: #ad1b28;
}

.price-label,
.price-unit {
  font-size: 20rpx;
  font-weight: 650;
}

.price-input {
  width: 128rpx;
  height: 50rpx;
  padding: 0 8rpx;
  margin: 0 6rpx;
  color: #b01d2b;
  font-family: Georgia, serif;
  font-size: 30rpx;
  font-weight: 750;
  background: #fff2f3;
  border-radius: 10rpx;
}

.item-actions {
  display: grid;
  grid-template-columns: .9fr .9fr 1.2fr;
  gap: 12rpx;
  margin-top: 18rpx;
  padding-top: 16rpx;
  border-top: 1rpx solid #f0ebe6;
}

.image-action,
.reset-action,
.save-action,
.retry-button {
  display: flex;
  align-items: center;
  justify-content: center;
  height: 66rpx;
  font-size: 21rpx;
  font-weight: 650;
  border-radius: 16rpx;
}

.image-action {
  color: #5f524b;
  background: #f5f1ed;
}

.reset-action {
  color: #8d7f77;
  border: 1rpx solid #e5ddd6;
}

.save-action,
.retry-button {
  color: #fff;
  background: #c41d2b;
}

.state-card {
  padding: 80rpx 24rpx;
  margin-top: 28rpx;
  color: #8e8179;
  text-align: center;
  background: #fff;
  border-radius: 28rpx;
}

.retry-button {
  width: 240rpx;
  margin: 24rpx auto 0;
}
</style>
