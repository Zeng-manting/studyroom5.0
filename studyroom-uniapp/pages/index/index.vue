<template>
  <!-- 首页：门店选择（绿色渐变头部 + 门店卡片，参考自助门店小程序布局） -->
  <view class="page">
    <!-- 顶部渐变区 -->
    <view class="hero">
      <view class="hero-title">选择门店</view>
      <view class="hero-sub">{{ greeting }}，找一间安静的自习室</view>

      <view class="search-row">
        <view class="search-box">
          <view class="icon-search" />
          <input
            v-model="keyword"
            class="search-input"
            placeholder="搜索门店名称 / 地址"
            confirm-type="search"
            @confirm="loadStores"
          />
          <text v-if="keyword" class="search-clear" @click="clearKeyword">✕</text>
        </view>
        <view class="search-action" @click="loadStores">搜索</view>
      </view>
    </view>

    <!-- 门店列表 -->
    <view class="sheet">
      <view class="section-head">
        <text class="section-title">附近门店</text>
        <text class="section-count">{{ stores.length }} 家门店</text>
      </view>

      <view v-if="loading" class="loading">加载中…</view>
      <view v-else-if="stores.length === 0" class="empty">
        <text class="empty-icon">🏫</text>
        <text>没有找到相关门店</text>
      </view>

      <view v-else class="store-list">
        <view v-for="s in stores" :key="s.id" class="store-card" @click="goStore(s.id)">
          <view class="cover">
            <image v-if="s.coverImage" class="cover-img" :src="s.coverImage" mode="aspectFill" />
            <view v-else class="cover-ph">📖</view>
            <view class="status-badge" :class="`badge-${s.status}`">{{ s.statusDesc }}</view>
          </view>

          <view class="store-info">
            <view class="store-name">{{ s.name }}</view>
            <view class="store-sub">支持余额支付 · 到店扫码签到</view>
            <view class="store-addr">{{ s.address }}</view>
            <view v-if="s.facilityList && s.facilityList.length" class="tags">
              <text v-for="(f, i) in s.facilityList.slice(0, 3)" :key="i" class="tag">{{ f }}</text>
            </view>
            <view class="store-foot">
              <view class="meta">
                <text class="rating">★ {{ s.rating || '5.0' }}</text>
                <text class="hours">{{ s.businessHours }}</text>
              </view>
              <view class="book-btn">前往预约</view>
            </view>
          </view>
        </view>
      </view>
    </view>

    <!-- FR-UC-050 首次进入隐私协议弹窗 -->
    <privacy-popup v-model:visible="showPrivacy" />
  </view>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { useUserStore } from '@/store/user'
import { getStoreList } from '@/api/store'
import { getNoticePopup } from '@/api/notice'
import PrivacyPopup from '@/components/privacy-popup.vue'

const userStore = useUserStore()
const userInfo = computed(() => userStore.userInfo)

/** FR-UC-050 隐私协议弹窗：未同意过则首次进入弹出 */
const showPrivacy = ref(false)
/** FR-UC-042 重要公告弹窗（已读后不再弹） */
const importantNotice = ref(null)

const keyword = ref('')
const stores = ref([])
const loading = ref(false)

const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 18) return '下午好'
  return '晚上好'
})

async function loadStores() {
  loading.value = true
  try {
    stores.value = (await getStoreList(keyword.value || undefined)) || []
  } finally {
    loading.value = false
  }
}

function clearKeyword() {
  keyword.value = ''
  loadStores()
}

function goStore(id) {
  uni.navigateTo({ url: `/pages/store/detail?storeId=${id}` })
}

onMounted(async () => {
  loadStores()
  if (userStore.isLogged) userStore.fetchUserInfo().catch(() => {})
})

onShow(() => {
  if (userStore.userInfo && userStore.userInfo.privacyAgreed === false) {
    showPrivacy.value = true
  }
  getNoticePopup().then((n) => {
    importantNotice.value = n
    if (n) {
      uni.showModal({
        title: n.important ? '【重要】' + n.title : n.title,
        content: '点击查看公告详情',
        confirmText: '查看',
        success: (r) => {
          if (r.confirm) uni.navigateTo({ url: `/pages/notice/detail?id=${n.id}` })
        }
      })
    }
  }).catch(() => {})
})
</script>

<style scoped>
.page { min-height: 100vh; background: #f5f7f6; }

/* ---------- 顶部渐变 ---------- */
.hero {
  padding: calc(var(--status-bar-height) + env(safe-area-inset-top) + 32rpx) 32rpx 128rpx;
  background: linear-gradient(160deg, #5bd08b 0%, #2fb86c 100%);
  border-radius: 0 0 48rpx 48rpx;
}
.hero-title { text-align: center; font-size: 36rpx; font-weight: 600; color: #fff; letter-spacing: 2rpx; }
.hero-sub { margin-top: 12rpx; text-align: center; font-size: 24rpx; color: rgba(255, 255, 255, .88); }

.search-row { display: flex; align-items: center; gap: 16rpx; margin-top: 40rpx; }
.search-box {
  flex: 1; display: flex; align-items: center; height: 88rpx;
  padding: 0 28rpx; background: #fff; border-radius: 999rpx;
  box-shadow: 0 8rpx 24rpx rgba(15, 90, 50, .12);
}
.icon-search {
  position: relative; width: 24rpx; height: 24rpx; margin-right: 18rpx;
  border: 3rpx solid #9aa3ad; border-radius: 50%; flex-shrink: 0;
}
.icon-search::after {
  content: ''; position: absolute; right: -10rpx; bottom: -4rpx;
  width: 14rpx; height: 3rpx; background: #9aa3ad; transform: rotate(45deg);
}
.search-input { flex: 1; font-size: 27rpx; color: #1a1d1f; }
.search-clear { padding: 0 8rpx; font-size: 24rpx; color: #b6bcc4; }
.search-action {
  height: 88rpx; line-height: 88rpx; padding: 0 32rpx;
  background: rgba(255, 255, 255, .22); border: 1rpx solid rgba(255, 255, 255, .5);
  border-radius: 999rpx; color: #fff; font-size: 27rpx;
}

/* ---------- 内容区 ---------- */
.sheet { position: relative; margin-top: -88rpx; padding: 0 24rpx 160rpx; }
.section-head { display: flex; align-items: baseline; justify-content: space-between; padding: 0 8rpx 20rpx; }
.section-title { font-size: 32rpx; font-weight: 600; color: #fff; }
.section-count { font-size: 23rpx; color: rgba(255, 255, 255, .8); }

.loading, .empty { padding: 96rpx 0; text-align: center; color: #86909c; font-size: 26rpx; }
.empty-icon { display: block; font-size: 76rpx; margin-bottom: 16rpx; }

.store-list { display: flex; flex-direction: column; gap: 20rpx; }
.store-card {
  display: flex; gap: 20rpx; padding: 20rpx;
  background: #fff; border-radius: 24rpx;
  box-shadow: 0 6rpx 20rpx rgba(31, 41, 55, .04);
}

.cover {
  position: relative; width: 200rpx; height: 200rpx; flex-shrink: 0;
  border-radius: 18rpx; overflow: hidden;
  background: linear-gradient(140deg, #e9f8f0, #d2f0e0);
}
.cover-img { width: 100%; height: 100%; }
.cover-ph { display: flex; align-items: center; justify-content: center; height: 100%; font-size: 64rpx; }
.status-badge {
  position: absolute; left: 0; top: 0; padding: 4rpx 14rpx;
  font-size: 20rpx; color: #fff; background: rgba(34, 181, 115, .92);
  border-radius: 0 0 14rpx 0;
}
.badge-0 { background: rgba(134, 144, 156, .92); }
.badge-2 { background: rgba(255, 125, 0, .92); }

.store-info { flex: 1; min-width: 0; display: flex; flex-direction: column; }
.store-name {
  font-size: 31rpx; font-weight: 600; color: #1a1d1f; line-height: 40rpx;
  overflow: hidden; text-overflow: ellipsis; white-space: nowrap;
}
.store-sub { margin-top: 6rpx; font-size: 22rpx; color: #22b573; }
.store-addr {
  margin-top: 8rpx; font-size: 23rpx; color: #86909c; line-height: 32rpx;
  display: -webkit-box; -webkit-line-clamp: 2; -webkit-box-orient: vertical; overflow: hidden;
}
.tags { display: flex; flex-wrap: wrap; gap: 10rpx; margin-top: 8rpx; }
.tag { padding: 2rpx 12rpx; background: #f1f8f4; border-radius: 6rpx; font-size: 20rpx; color: #4e8f6d; }

.store-foot { margin-top: auto; padding-top: 12rpx; display: flex; align-items: center; justify-content: space-between; }
.meta { display: flex; align-items: center; gap: 14rpx; font-size: 22rpx; }
.rating { color: #ff9c38; }
.hours { color: #86909c; }
.book-btn {
  padding: 10rpx 26rpx; background: #22b573; color: #fff;
  border-radius: 999rpx; font-size: 24rpx;
  box-shadow: 0 6rpx 14rpx rgba(34, 181, 115, .25);
}
</style>
