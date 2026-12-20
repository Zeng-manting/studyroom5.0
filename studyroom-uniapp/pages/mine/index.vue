<template>
  <!-- 个人中心：绿色渐变头部 + 宫格入口（参考自助门店小程序「个人中心」布局） -->
  <view class="page">
    <view class="hero">
      <view class="hero-title">个人中心</view>

      <view class="user-row" @click="goProfile">
        <image v-if="avatar" class="avatar" :src="avatar" mode="aspectFill" />
        <view v-else class="avatar avatar-default">{{ nickname[0] }}</view>
        <view class="user-info">
          <view class="nickname">{{ nickname }}</view>
          <view class="user-sub">
            信用分 {{ creditScore }} · {{ creditLimited ? '信用受限' : '信用良好' }}
          </view>
        </view>
        <text class="user-arrow">›</text>
      </view>

      <view class="balance-strip" @click="goWallet">
        <view class="balance-left">
          <text class="balance-label">账户余额</text>
          <text class="balance-num">¥{{ balance }}</text>
        </view>
        <view class="balance-action">去充值 ›</view>
      </view>
    </view>

    <view class="sheet">
      <view class="group">
        <view class="group-title">订单与活动</view>
        <view class="grid">
          <view class="grid-item" @click="goOrders">
            <text class="grid-icon">📋</text>
            <text class="grid-label">我的订单</text>
          </view>
          <view class="grid-item" @click="goReviews">
            <text class="grid-icon">📝</text>
            <text class="grid-label">我的评价</text>
          </view>
          <view class="grid-item" @click="goMessages">
            <view class="grid-icon-wrap">
              <text class="grid-icon">🔔</text>
              <text v-if="unreadTotal > 0" class="badge">{{ unreadTotal > 99 ? '99+' : unreadTotal }}</text>
            </view>
            <text class="grid-label">消息中心</text>
          </view>
          <view class="grid-item" @click="goStats">
            <text class="grid-icon">📊</text>
            <text class="grid-label">学习统计</text>
          </view>
        </view>
      </view>

      <view class="group">
        <view class="group-title">门店与服务</view>
        <view class="grid">
          <view class="grid-item" @click="goWallet">
            <text class="grid-icon">💰</text>
            <text class="grid-label">我的钱包</text>
          </view>
          <view class="grid-item" @click="goCredit">
            <text class="grid-icon">🛡️</text>
            <text class="grid-label">我的信用</text>
          </view>
          <view class="grid-item" @click="goNotices">
            <text class="grid-icon">📢</text>
            <text class="grid-label">公告中心</text>
          </view>
          <view class="grid-item" @click="goFeedback">
            <text class="grid-icon">💬</text>
            <text class="grid-label">意见反馈</text>
          </view>
          <view class="grid-item" @click="goEmailBind">
            <view class="grid-icon-wrap">
              <text class="grid-icon">✉️</text>
              <text v-if="!emailBound" class="dot" />
            </view>
            <text class="grid-label">绑定邮箱</text>
          </view>
          <view class="grid-item" @click="goSettings">
            <text class="grid-icon">⚙️</text>
            <text class="grid-label">设置</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
/**
 * 个人中心（底部 tab）
 * 聚合订单、评价、消息、钱包、信用、公告、反馈等入口
 */
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/user'
import { getUnreadCount } from '@/api/message'

const userStore = useUserStore()

const userInfo = computed(() => userStore.userInfo)
const nickname = computed(() => (userInfo.value && userInfo.value.nickname) || '同学')
const avatar = computed(() => (userInfo.value && userInfo.value.avatar) || '')
const emailBound = computed(() => !!(userInfo.value && userInfo.value.emailBound))
const creditScore = computed(() => (userInfo.value && userInfo.value.creditScore) || 100)
const creditLimited = computed(() => !!(userInfo.value && userInfo.value.creditStatus === 1))
const balance = computed(() => {
  const b = userInfo.value && userInfo.value.balance
  return b == null ? '0.00' : Number(b).toFixed(2)
})

const unreadTotal = ref(0)

function goProfile() { uni.navigateTo({ url: '/pages/profile/profile' }) }
function goOrders() { uni.switchTab({ url: '/pages/order/list' }) }
function goWallet() { uni.switchTab({ url: '/pages/wallet/index' }) }
function goReviews() { uni.navigateTo({ url: '/pages/review/list' }) }
function goMessages() { uni.navigateTo({ url: '/pages/message/list' }) }
function goStats() { uni.navigateTo({ url: '/pages/stats/index' }) }
function goCredit() { uni.navigateTo({ url: '/pages/credit/index' }) }
function goNotices() { uni.navigateTo({ url: '/pages/notice/list' }) }
function goFeedback() { uni.navigateTo({ url: '/pages/feedback/index' }) }
function goEmailBind() { uni.navigateTo({ url: '/pages/email-bind/email-bind' }) }
function goSettings() { uni.navigateTo({ url: '/pages/profile/settings' }) }

onShow(() => {
  if (userStore.isLogged) userStore.fetchUserInfo().catch(() => {})
  getUnreadCount().then((n) => {
    unreadTotal.value = Number(n || 0)
  }).catch(() => {})
})
</script>

<style scoped>
.page { min-height: 100vh; background: #f5f7f6; }

.hero {
  padding: calc(var(--status-bar-height) + env(safe-area-inset-top) + 32rpx) 32rpx 120rpx;
  background: linear-gradient(160deg, #5bd08b 0%, #2fb86c 100%);
  border-radius: 0 0 48rpx 48rpx;
}
.hero-title { text-align: center; font-size: 36rpx; font-weight: 600; color: #fff; letter-spacing: 2rpx; }

.user-row { display: flex; align-items: center; margin-top: 40rpx; }
.avatar {
  width: 112rpx; height: 112rpx; border-radius: 50%;
  border: 4rpx solid rgba(255, 255, 255, .6); background: #fff; flex-shrink: 0;
}
.avatar-default {
  display: flex; align-items: center; justify-content: center;
  font-size: 44rpx; color: #22b573; font-weight: 600;
}
.user-info { flex: 1; min-width: 0; margin-left: 24rpx; }
.nickname {
  font-size: 34rpx; font-weight: 600; color: #fff;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.user-sub { margin-top: 8rpx; font-size: 23rpx; color: rgba(255, 255, 255, .85); }
.user-arrow { color: rgba(255, 255, 255, .8); font-size: 40rpx; }

.balance-strip {
  display: flex; align-items: center; justify-content: space-between;
  margin-top: 32rpx; padding: 24rpx 28rpx;
  background: rgba(255, 255, 255, .18);
  border: 1rpx solid rgba(255, 255, 255, .35);
  border-radius: 20rpx;
}
.balance-left { display: flex; align-items: baseline; gap: 14rpx; }
.balance-label { font-size: 24rpx; color: rgba(255, 255, 255, .9); }
.balance-num { font-size: 36rpx; font-weight: 700; color: #fff; }
.balance-action { font-size: 24rpx; color: #fff; }

.sheet { position: relative; margin-top: -80rpx; padding: 0 24rpx 160rpx; }

.group {
  background: #fff; border-radius: 24rpx; padding: 28rpx 16rpx 12rpx;
  margin-bottom: 20rpx; box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, .04);
}
.group-title { padding: 0 12rpx; font-size: 29rpx; font-weight: 600; color: #1a1d1f; }

.grid { display: flex; flex-wrap: wrap; margin-top: 12rpx; }
.grid-item {
  width: 25%; padding: 22rpx 0 26rpx;
  display: flex; flex-direction: column; align-items: center; gap: 12rpx;
}
.grid-icon-wrap { position: relative; }
.grid-icon { font-size: 46rpx; line-height: 1; }
.grid-label { font-size: 23rpx; color: #4e5969; }

.badge {
  position: absolute; top: -8rpx; right: -22rpx;
  min-width: 30rpx; padding: 0 8rpx;
  background: #f04438; color: #fff; border-radius: 999rpx;
  font-size: 18rpx; line-height: 30rpx; text-align: center;
}
.dot {
  position: absolute; top: 0; right: -10rpx;
  width: 14rpx; height: 14rpx; background: #f04438; border-radius: 50%;
}
</style>
