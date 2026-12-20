<template>
  <!-- FR-UC-035 订单列表（卡片式布局）/ FR-UC-036 倒计时 / FR-UC-037 动态操作按钮 -->
  <view class="page">
    <!-- 分类 Tab -->
    <scroll-view class="tabs" scroll-x :show-scrollbar="false">
      <view
        v-for="t in tabs"
        :key="t.value"
        class="tab"
        :class="{ active: currentTab === t.value }"
        @click="switchTab(t.value)"
      >{{ t.label }}</view>
    </scroll-view>

    <!-- 空态 -->
    <view v-if="orders.length === 0 && !loading" class="empty">
      <text class="empty-icon">📋</text>
      <text>暂无订单</text>
    </view>

    <!-- 订单卡片 -->
    <view v-for="o in orders" :key="o.orderId" class="order-card">
      <view class="card-head">
        <view class="store-line" @click="goDetail(o.orderId)">
          <text class="store-name">{{ o.storeName }}</text>
          <text class="arrow">›</text>
        </view>
        <text class="status" :class="`st-${o.status}`">{{ o.statusDesc }}</text>
      </view>

      <view class="time-row">
        <view class="clock" />
        <text class="time">{{ fmt(o.startTime) }} → {{ fmt(o.endTime) }}</text>
        <text class="pay">¥{{ o.payAmount }}</text>
      </view>

      <view class="info">
        <view class="info-line">
          <text class="label">座位</text>
          <text class="value">{{ o.seatNo }} 号 · {{ o.packageName }}</text>
        </view>
        <view class="info-line">
          <text class="label">下单</text>
          <text class="value">{{ fmt(o.createTime) }}</text>
        </view>
        <view class="info-line">
          <text class="label">单号</text>
          <text class="value order-no">{{ o.orderNo }}</text>
          <text class="copy" @click.stop="copyNo(o.orderNo)">复制</text>
        </view>
        <view v-if="o.refundAmount > 0" class="info-line">
          <text class="label">退款</text>
          <text class="value refund">¥{{ o.refundAmount }}</text>
        </view>
      </view>

      <!-- FR-UC-036 倒计时三态 -->
      <view v-if="countdownText(o)" class="countdown" :class="countdownClass(o)">
        {{ countdownText(o) }}
      </view>

      <view class="card-foot">
        <!-- FR-UC-037 动态操作按钮：后端计算 actions，前端零逻辑渲染 -->
        <view class="actions">
          <view
            v-for="a in o.actions"
            :key="a"
            class="action-btn"
            :class="`btn-${a}`"
            @click.stop="onAction(a, o)"
          >{{ actionLabel(a) }}</view>
        </view>
        <view class="detail-btn" @click.stop="goDetail(o.orderId)">详情</view>
      </view>
    </view>

    <view v-if="loading" class="loading">加载中…</view>
    <view v-else-if="finished && orders.length > 0" class="loading">没有更多了</view>
  </view>
</template>

<script setup>
/**
 * 订单列表页 —— FR-UC-035/036/037（底部「订单」tab）
 * 六 Tab：0全部/1待支付/2已预约/3进行中/4已完成/5已取消
 * 倒计时三态：待支付(红)=payDeadline、已预约(绿)=startTime、进行中(绿)=endTime
 * 操作按钮：后端 actions 数组驱动，前端只做映射与跳转
 */
import { ref } from 'vue'
import { onPullDownRefresh, onReachBottom, onShow, onHide } from '@dcloudio/uni-app'
import dayjs from 'dayjs'
import { getOrderList, cancelOrder } from '@/api/order'

const tabs = [
  { value: 0, label: '全部' },
  { value: 1, label: '待支付' },
  { value: 2, label: '已预约' },
  { value: 3, label: '进行中' },
  { value: 4, label: '已完成' },
  { value: 5, label: '已取消' }
]

const currentTab = ref(0)
const orders = ref([])
const page = ref(1)
const size = 10
const total = ref(0)
const loading = ref(false)
const finished = ref(false)
/** 秒级 tick 驱动倒计时刷新 */
const now = ref(Date.now())
let timer = null

const fmt = (t) => (t ? dayjs(t).format('MM-DD HH:mm') : '')

/* ---------- FR-UC-036 倒计时三态 ---------- */
function countdownTarget(o) {
  if (o.status === 0 && o.payDeadline) return { target: o.payDeadline, prefix: '支付剩余', cls: 'cd-red' }
  if (o.status === 1 && o.signTime == null && o.startTime) return { target: o.startTime, prefix: '开始于', cls: 'cd-green' }
  if (o.status === 2 && o.endTime) return { target: o.endTime, prefix: '结束剩余', cls: 'cd-green' }
  return null
}

function countdownText(o) {
  const c = countdownTarget(o)
  if (!c) return ''
  const diff = dayjs(c.target).valueOf() - now.value
  if (c.prefix === '开始于') return diff > 0 ? `${c.prefix} ${fmt(c.target)}` : '已到开始时间，请签到'
  if (diff <= 0) return c.cls === 'cd-red' ? '支付已超时' : '已结束'
  const min = Math.floor(diff / 60000)
  if (min >= 60) {
    const h = Math.floor(min / 60)
    return `${c.prefix} ${h}小时${min % 60}分`
  }
  if (min >= 1) return `${c.prefix} ${min}分${Math.floor((diff % 60000) / 1000)}秒`
  return `${c.prefix} ${Math.floor(diff / 1000)}秒`
}

function countdownClass(o) {
  const c = countdownTarget(o)
  return c ? c.cls : ''
}

/* ---------- FR-UC-037 操作按钮 ---------- */
const ACTION_LABELS = {
  pay: '去支付', cancel: '取消订单', sign: '扫码签到', end: '结束使用',
  review: '评价', appeal: '申诉'
}
const actionLabel = (a) => ACTION_LABELS[a] || a

function onAction(action, o) {
  switch (action) {
    case 'pay':
      goDetail(o.orderId)
      break
    case 'cancel':
      confirmCancel(o)
      break
    case 'sign':
      uni.navigateTo({ url: '/pages/sign/checkin' })
      break
    case 'end':
      uni.navigateTo({ url: `/pages/order/usage?orderId=${o.orderId}` })
      break
    case 'review':
      uni.navigateTo({ url: `/pages/review/create?orderId=${o.orderId}&storeName=${encodeURIComponent(o.storeName)}` })
      break
    case 'appeal':
      // 爽约申诉：进入订单详情并自动展开申诉表单（FR-UC-032）
      uni.navigateTo({ url: `/pages/order/detail?orderId=${o.orderId}&appeal=1` })
      break
  }
}

/** FR-UC-027 取消订单（阶梯退款提示） */
function confirmCancel(o) {
  uni.showModal({
    title: '取消订单',
    content: o.status === 0
      ? '订单尚未支付，取消不产生扣款，确认取消吗？'
      : '提前 60 分钟及以上取消全额退款，15～60 分钟退 90%，15 分钟内退 70%，确认取消吗？',
    confirmColor: '#e74c3c',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await cancelOrder(o.orderId)
        uni.showToast({ title: '已取消订单', icon: 'success' })
        refresh()
      } catch (e) { /* 请求层已提示 */ }
    }
  })
}

function copyNo(no) {
  if (!no) return
  uni.setClipboardData({ data: String(no), success: () => uni.showToast({ title: '已复制单号', icon: 'none' }) })
}

/* ---------- 分页加载 ---------- */
async function load(reset = false) {
  if (loading.value) return
  if (reset) {
    page.value = 1
    finished.value = false
  } else if (finished.value) return
  loading.value = true
  try {
    const res = await getOrderList(currentTab.value, page.value, size)
    const list = res.list || []
    orders.value = reset ? list : orders.value.concat(list)
    total.value = res.total || 0
    if (orders.value.length >= total.value || list.length < size) finished.value = true
    else page.value++
  } finally {
    loading.value = false
  }
}

function refresh() { load(true) }

function switchTab(v) {
  if (currentTab.value === v) return
  currentTab.value = v
  orders.value = []
  refresh()
}

function goDetail(orderId) {
  uni.navigateTo({ url: `/pages/order/detail?orderId=${orderId}` })
}

onPullDownRefresh(async () => {
  await load(true)
  uni.stopPullDownRefresh()
})

onReachBottom(() => load(false))

onShow(() => {
  refresh()
  timer = setInterval(() => { now.value = Date.now() }, 1000)
})
onHide(() => { if (timer) clearInterval(timer) })
</script>

<style scoped>
.page { padding: 0 24rpx 160rpx; background: #f5f7f6; min-height: 100vh; }

/* ---------- 分类 Tab ---------- */
.tabs {
  white-space: nowrap;
  background: #fff; padding: 0 8rpx;
  margin: 0 -24rpx 20rpx; border-bottom: 1rpx solid #eef1f3;
}
.tab {
  display: inline-block; padding: 26rpx 20rpx 22rpx;
  font-size: 27rpx; color: #606266; position: relative;
}
.tab.active { color: #1a1d1f; font-weight: 600; }
.tab.active::after {
  content: ''; position: absolute; left: 50%; bottom: 8rpx;
  width: 40rpx; height: 6rpx; margin-left: -20rpx;
  background: #22b573; border-radius: 999rpx;
}

/* ---------- 订单卡片 ---------- */
.order-card {
  background: #fff; border-radius: 24rpx; padding: 26rpx 26rpx 22rpx;
  margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, .04);
}
.card-head { display: flex; align-items: center; justify-content: space-between; }
.store-line { display: flex; align-items: center; min-width: 0; }
.store-name {
  font-size: 30rpx; font-weight: 600; color: #1a1d1f;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.arrow { margin-left: 6rpx; color: #b6bcc4; font-size: 30rpx; }
.status { flex-shrink: 0; margin-left: 16rpx; font-size: 25rpx; }
.st-0 { color: #f04438; } .st-1 { color: #22b573; } .st-2 { color: #22b573; }
.st-3 { color: #909399; } .st-4, .st-5, .st-6, .st-7 { color: #b0b3ba; }

.time-row {
  display: flex; align-items: center; margin-top: 18rpx;
  padding-bottom: 18rpx; border-bottom: 1rpx dashed #eef1f3;
}
.clock {
  position: relative; width: 26rpx; height: 26rpx; margin-right: 12rpx;
  border: 3rpx solid #22b573; border-radius: 50%; flex-shrink: 0;
}
.clock::after {
  content: ''; position: absolute; left: 50%; top: 50%;
  width: 3rpx; height: 9rpx; margin-left: -1rpx; margin-top: -1rpx;
  background: #22b573; transform-origin: bottom center; transform: rotate(0deg);
}
.time { flex: 1; font-size: 27rpx; color: #1a1d1f; font-weight: 500; }
.pay { font-size: 32rpx; font-weight: 700; color: #f04438; }

.info { padding-top: 16rpx; }
.info-line { display: flex; align-items: center; font-size: 24rpx; line-height: 42rpx; }
.label { width: 76rpx; color: #9aa3ad; flex-shrink: 0; }
.value { color: #4e5969; }
.order-no { flex: 1; min-width: 0; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
.copy { margin-left: 12rpx; padding: 2rpx 14rpx; border: 1rpx solid #d9dee3; border-radius: 6rpx; font-size: 20rpx; color: #86909c; }
.refund { color: #22b573; }

.countdown { margin-top: 10rpx; font-size: 24rpx; font-weight: 600; }
.cd-red { color: #f04438; }
.cd-green { color: #22b573; }

.card-foot {
  display: flex; align-items: center; justify-content: flex-end;
  gap: 16rpx; margin-top: 20rpx;
}
.actions { display: flex; gap: 14rpx; }
.action-btn {
  padding: 12rpx 28rpx; border-radius: 999rpx; font-size: 25rpx;
  border: 1rpx solid #dcdfe6; color: #4e5969; background: #fff;
}
.btn-pay { background: #f04438; border-color: #f04438; color: #fff; }
.btn-sign { background: #22b573; border-color: #22b573; color: #fff; }
.btn-review { background: #eef8f2; border-color: #bfe7d2; color: #22b573; }
.detail-btn {
  padding: 12rpx 30rpx; border-radius: 999rpx; font-size: 25rpx;
  background: #22b573; color: #fff;
  box-shadow: 0 6rpx 14rpx rgba(34, 181, 115, .22);
}

.empty { text-align: center; padding: 160rpx 0; color: #86909c; }
.empty-icon { display: block; font-size: 80rpx; margin-bottom: 16rpx; }
.loading { text-align: center; color: #b0b3ba; font-size: 26rpx; padding: 24rpx 0; }
</style>
