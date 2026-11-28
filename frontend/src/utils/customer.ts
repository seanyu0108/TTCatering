const CUSTOMER_KEY = 'scan_order_customer_key'

export function getCustomerKey() {
  let key = uni.getStorageSync(CUSTOMER_KEY) as string
  if (key && /^[A-Za-z0-9_-]{8,80}$/.test(key)) {
    return key
  }

  key = `guest_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 12)}`
  uni.setStorageSync(CUSTOMER_KEY, key)
  return key
}
