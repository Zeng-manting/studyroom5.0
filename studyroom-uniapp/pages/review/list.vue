<template>
  <!-- 我的评价 —— 展示本人评价、追评与门店回复（评价回复站内信跳转目标） -->
  <view class="page">
    <view v-if="loading && !list.length" class="loading">加载中…</view>

    <template v-else>
      <view v-for="item in list" :key="item.id" class="card">
        <view class="head">
          <image v-if="item.avatar" :src="item.avatar" mode="aspectFill" class="avatar" />
          <view v-else class="avatar avatar-default">{{ (item.nickname || '匿')[0] }}</view>
          <text class="store">{{ item.storeName || '门店评价' }}</text>
          <text class="time">{{ fmt(item.createTime) }}</text>
        </view>

        <view class="stars">
          <text v-for="i in 5" :key="i" class="star" :class="{ active: i <= item.score }">★</text>
        </view>

        <view class="content">{{ item.content }}</view>

        <view v-if="item.images && item.images.length" class="img-block">
          <image
            v-for="(img, i) in item.images"
            :key="i"
            :src="img"
            mode="aspectFill"
            class="img"
            @click.stop="preview(item.images, i)"
          />
        </view>

        <view class="actions">
          <text class="order-link" @click.stop="goOrder(item)">查看订单 ›</text>
          <view class="metrics">
            <view class="metric" @click.stop="toggleLike(item)">
              <view class="icon thumb" :class="{ filled: item.liked }" />
              <text class="metric-num" :class="{ active: item.liked }">{{ item.likeCount || 0 }}</text>
            </view>
            <view class="metric">
              <view class="icon comment" />
              <text class="metric-num">{{ item.commentCount || 0 }}</text>
            </view>
          </view>
        </view>

        <!-- 追评 -->
        <view v-if="item.followUp" class="follow-up">
          <view class="follow-up-title">我的追评</view>
          <view class="follow-up-content">{{ item.followUp.content }}</view>
          <view v-if="item.followUp.images && item.followUp.images.length" class="img-block">
            <image
              v-for="(img, i) in item.followUp.images"
              :key="i"
              :src="img"
              mode="aspectFill"
              class="img"
              @click.stop="preview(item.followUp.images, i)"
            />
          </view>
          <view class="reply-time">{{ fmt(item.followUp.createTime) }}</view>
        </view>
        <view v-else class="follow-btn" @click.stop="openFollowUp(item)">追评</view>

        <view v-if="item.reply" class="reply">
          <view class="reply-head">
            <text class="reply-title">门店回复</text>
            <text class="reply-time">{{ fmt(item.reply.createTime) }}</text>
          </view>
          <view class="reply-content">{{ item.reply.content }}</view>
        </view>
        <view v-else class="reply-pending">门店暂未回复</view>

        <!-- 评论与回复 -->
        <review-comments
          :review-id="String(item.id)"
          :comments="item.comments || []"
          @added="addComment(item, $event)"
        />
      </view>

      <view v-if="!loading && !list.length" class="empty">
        <view class="empty-icon">☆</view>
        <view class="empty-text">暂无评价</view>
        <view class="empty-hint">完成订单后可在这里查看评价与门店回复</view>
      </view>

      <view v-if="list.length && finished" class="no-more">没有更多了</view>
    </template>

    <!-- 追评弹层 -->
    <view v-if="showFollowUp" class="mask" @click="showFollowUp = false">
      <view class="panel" @click.stop>
        <view class="panel-title">追评</view>
        <view class="panel-sub">补充后续体验（5～500 字，最多 6 张图）</view>
        <textarea
          v-model="followContent"
          class="textarea"
          placeholder="写下你的后续体验…"
          :maxlength="500"
        />
        <view class="word-count">{{ followContent.length }}/500</view>
        <view class="img-block">
          <view v-for="(img, i) in followImages" :key="i" class="img-item">
            <image :src="img" mode="aspectFill" class="img" @click="preview(followImages, i)" />
            <view class="img-del" @click="removeFollowImage(i)">×</view>
          </view>
          <view v-if="followImages.length < 6" class="img-add" @click="chooseFollowImage">＋</view>
        </view>
        <button class="btn-primary" :loading="submittingFollow" :disabled="submittingFollow"
                @click="submitFollowUp">提交追评</button>
      </view>
    </view>
  </view>
</template>

<script setup>
/**
 * 我的评价列表
 * 数据源：GET /review/mine（含管理员回复、点赞数、追评）
 * 支持：每条评价追评一次（POST /review/{id}/follow-up）
 */
import { ref } from 'vue'
import { onLoad, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { getMyReviews, followUpReview, likeReview } from '@/api/review'
import request from '@/utils/request'
import ReviewComments from '@/components/review-comments/review-comments.vue'

const list = ref([])
const page = ref(1)
const size = 10
const total = ref(0)
const loading = ref(false)
const finished = ref(false)

const showFollowUp = ref(false)
const followTarget = ref(null)
const followContent = ref('')
const followImages = ref([])
const submittingFollow = ref(false)
const likingId = ref(null)

const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

async function load(reset = false) {
  if (loading.value) return
  if (reset) {
    page.value = 1
    finished.value = false
  } else if (finished.value) {
    return
  }
  loading.value = true
  try {
    const res = await getMyReviews(page.value, size)
    const rows = res.list || []
    list.value = reset ? rows : list.value.concat(rows)
    total.value = res.total || 0
    if (list.value.length >= total.value || rows.length < size) finished.value = true
    else page.value++
  } finally {
    loading.value = false
  }
}

function preview(urls, current) {
  uni.previewImage({ urls, current })
}

/** 雪花 ID 按字符串传递，禁止 Number() 转换 */
function goOrder(item) {
  if (!item.orderId) return
  uni.navigateTo({ url: `/pages/order/detail?orderId=${item.orderId}` })
}

async function toggleLike(item) {
  if (likingId.value) return
  likingId.value = item.id
  try {
    const res = await likeReview(item.id)
    item.liked = res.liked
    item.likeCount = res.likeCount
  } finally {
    likingId.value = null
  }
}

function addComment(item, comment) {
  if (!item.comments) item.comments = []
  item.comments.push(comment)
  item.commentCount = (item.commentCount || 0) + 1
}

function openFollowUp(item) {
  followTarget.value = item
  followContent.value = ''
  followImages.value = []
  showFollowUp.value = true
}

function chooseFollowImage() {
  uni.chooseImage({
    count: 6 - followImages.value.length,
    sizeType: ['compressed'],
    success: async (res) => {
      uni.showLoading({ title: '上传中…' })
      try {
        for (const p of res.tempFilePaths) {
          const url = await request.upload(p, 'review')
          followImages.value.push(url)
        }
      } finally {
        uni.hideLoading()
      }
    }
  })
}

function removeFollowImage(i) {
  followImages.value.splice(i, 1)
}

async function submitFollowUp() {
  const content = followContent.value.trim()
  if (content.length < 5) {
    uni.showToast({ title: '追评内容至少 5 个字', icon: 'none' })
    return
  }
  submittingFollow.value = true
  try {
    const vo = await followUpReview(followTarget.value.id, { content, images: followImages.value })
    followTarget.value.followUp = vo
    showFollowUp.value = false
    uni.showToast({ title: '追评已提交', icon: 'success' })
  } finally {
    submittingFollow.value = false
  }
}

onLoad(() => load(true))
onReachBottom(() => load(false))
onPullDownRefresh(async () => {
  await load(true)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.page { padding: 24rpx; padding-bottom: 60rpx; }
.loading { text-align: center; padding: 80rpx 0; font-size: 26rpx; color: #86909c; }

.card { background: #fff; border-radius: 24rpx; padding: 28rpx; margin-bottom: 20rpx; }
.head { display: flex; align-items: center; }
.avatar { width: 64rpx; height: 64rpx; border-radius: 50%; background: #eef1f6; flex-shrink: 0; }
.avatar-default { display: flex; align-items: center; justify-content: center; font-size: 26rpx; color: #1677ff; }
.store { flex: 1; margin-left: 16rpx; font-size: 30rpx; font-weight: 600; color: #1f2329; }
.time { font-size: 22rpx; color: #b0b3ba; }

.stars { display: flex; gap: 8rpx; margin-top: 16rpx; }
.star { font-size: 32rpx; color: #dcdfe6; }
.star.active { color: #f7b500; }

.content { margin-top: 16rpx; font-size: 28rpx; color: #303133; line-height: 1.6; }

.img-block { display: flex; flex-wrap: wrap; gap: 16rpx; margin-top: 20rpx; }
.img { width: 180rpx; height: 180rpx; border-radius: 12rpx; }

.actions { display: flex; align-items: center; justify-content: space-between; margin-top: 20rpx; }
.metrics { display: flex; align-items: center; gap: 36rpx; }
.metric { display: flex; align-items: center; gap: 8rpx; }
.metric-num { font-size: 24rpx; color: #86909c; }
.metric-num.active { color: #1677ff; }
.icon { width: 34rpx; height: 34rpx; background-repeat: no-repeat; background-position: center; background-size: contain; }
.thumb { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2386909c' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M7 10v12'/%3E%3Cpath d='M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z'/%3E%3C/svg%3E"); }
.thumb.filled { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='%231677ff' stroke='%231677ff' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M7 10v12'/%3E%3Cpath d='M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z'/%3E%3C/svg%3E"); }
.comment { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2386909c' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z'/%3E%3C/svg%3E"); }
.order-link { font-size: 24rpx; color: #86909c; }

.follow-up { margin-top: 24rpx; padding: 20rpx 24rpx; background: #f0f6ff; border-radius: 16rpx; }
.follow-up-title { font-size: 26rpx; font-weight: 600; color: #1677ff; }
.follow-up-content { margin-top: 8rpx; font-size: 26rpx; color: #303133; line-height: 1.6; }

.follow-btn {
  display: inline-block; margin-top: 20rpx; padding: 10rpx 32rpx;
  border: 1rpx solid #1677ff; border-radius: 28rpx;
  font-size: 24rpx; color: #1677ff;
}

.reply {
  margin-top: 24rpx; padding: 6rpx 0 6rpx 20rpx;
  border-left: 4rpx solid #4a7cf7; background: #f8faff;
  border-radius: 0 12rpx 12rpx 0;
}
.reply-head { display: flex; align-items: center; gap: 12rpx; }
.reply-title { font-size: 26rpx; font-weight: 600; color: #4a7cf7; }
.reply-content { margin-top: 8rpx; padding-right: 20rpx; font-size: 26rpx; color: #303133; line-height: 1.6; }
.reply-time { font-size: 22rpx; color: #b0b3ba; }
.reply-pending { margin-top: 20rpx; font-size: 24rpx; color: #b0b3ba; }

.empty { text-align: center; padding: 120rpx 0; }
.empty-icon { font-size: 80rpx; color: #dcdfe6; }
.empty-text { margin-top: 16rpx; font-size: 30rpx; color: #606266; }
.empty-hint { margin-top: 8rpx; font-size: 24rpx; color: #86909c; }

.no-more { text-align: center; padding: 24rpx 0; font-size: 24rpx; color: #b0b3ba; }

.mask { position: fixed; z-index: 50; left: 0; right: 0; top: 0; bottom: 0; background: rgba(0, 0, 0, .45); display: flex; align-items: flex-end; }
.panel { width: 100%; background: #fff; border-radius: 28rpx 28rpx 0 0; padding: 32rpx 32rpx calc(32rpx + env(safe-area-inset-bottom)); }
.panel-title { font-size: 32rpx; font-weight: 600; color: #1f2329; }
.panel-sub { margin-top: 8rpx; font-size: 24rpx; color: #86909c; }
.textarea { width: 100%; height: 220rpx; margin-top: 24rpx; padding: 20rpx; box-sizing: border-box; background: #f7f8fa; border-radius: 16rpx; font-size: 28rpx; }
.word-count { margin-top: 8rpx; text-align: right; font-size: 22rpx; color: #b0b3ba; }
.img-item { position: relative; width: 180rpx; height: 180rpx; }
.img-del { position: absolute; top: -10rpx; right: -10rpx; width: 40rpx; height: 40rpx; line-height: 36rpx; text-align: center; border-radius: 50%; background: rgba(0, 0, 0, .6); color: #fff; font-size: 28rpx; }
.img-add { width: 180rpx; height: 180rpx; line-height: 180rpx; text-align: center; background: #f7f8fa; border-radius: 12rpx; font-size: 48rpx; color: #c9cdd4; }
.btn-primary { margin-top: 28rpx; background: #1677ff; color: #fff; border-radius: 44rpx; font-size: 30rpx; }
.btn-primary::after { border: none; }
</style>
