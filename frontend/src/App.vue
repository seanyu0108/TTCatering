<script setup lang="ts">
import { onLaunch } from '@dcloudio/uni-app'
import { useCartStore } from '@/stores/cart'

onLaunch(() => {
  useCartStore().restore()
})
</script>

<style lang="scss">
page {
  min-height: 100%;
  color: #28231f;
  font-family:
    -apple-system, BlinkMacSystemFont, 'PingFang SC', 'Microsoft YaHei', sans-serif;
  font-size: 28rpx;
  background: #f3f1ee;
}

view,
text,
input,
textarea,
button,
scroll-view {
  box-sizing: border-box;
}

button {
  padding: 0;
  margin: 0;
  font-size: inherit;
  line-height: inherit;
  background: transparent;
  border-radius: 0;
}

button::after {
  border: 0;
}

.page-shell {
  min-height: 100vh;
  padding: 32rpx;
}

.section-label {
  color: #b11d29;
  font-size: 17rpx;
  font-weight: 700;
  letter-spacing: 3rpx;
}

.primary-button {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 96rpx;
  padding: 0 32rpx;
  color: #fffaf3;
  font-size: 30rpx;
  font-weight: 650;
  background: #c51d2b;
  border-radius: 24rpx;
  box-shadow: 0 14rpx 28rpx rgba(171, 22, 35, 0.18);
}

.secondary-button {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 88rpx;
  padding: 0 28rpx;
  color: #5c5049;
  font-weight: 600;
  background: #fff;
  border: 2rpx solid #e6ded7;
  border-radius: 23rpx;
}

.safe-bottom {
  height: env(safe-area-inset-bottom);
}
</style>

