<template>
  <!-- 门店评价列表 —— 展示学员评价、追评、门店回复，支持点赞/取消点赞 -->
  <view class="page">
    <view v-if="storeName" class="summary">{{ storeName }} · 学员评价</view>

    <view v-if="loading && !list.length" class="loading">加载中…</view>

    <template v-else>
      <view v-for="item in list" :key="item.id" class="card">
        <view class="head">
          <image v-if="item.avatar" :src="item.avatar" mode="aspectFill" class="avatar" />
          <view v-else class="avatar avatar-default">{{ (item.nickname || '匿')[0] }}</view>
          <view class="user">
            <text class="nickname">{{ item.nickname }}</text>
            <view class="stars">
              <text v-for="i in 5" :key="i" class="star" :class="{ active: i <= item.score }">★</text>
            </view>
          </view>
          <text class="time">{{ fmt(item.createTime) }}</text>
        </view>

        <view class="content">{{ item.content }}</view>

        <view v-if="item.tags && item.tags.length" class="tags">
          <text v-for="(t, i) in item.tags" :key="i" class="tag">{{ t }}</text>
        </view>

        <view v-if="item.images && item.images.length" class="img-block">
          <image
            v-for="(img, i) in item.images"
            :key="i"
            :src="img"
            mode="aspectFill"
            class="img"
            @click="preview(item.images, i)"
          />
        </view>

        <!-- 追评 -->
        <view v-if="item.followUp" class="follow-up">
          <view class="follow-up-title">追评</view>
          <view class="follow-up-content">{{ item.followUp.content }}</view>
          <view v-if="item.followUp.images && item.followUp.images.length" class="img-block">
            <image
              v-for="(img, i) in item.followUp.images"
              :key="i"
              :src="img"
              mode="aspectFill"
              class="img"
              @click="preview(item.followUp.images, i)"
            />
          </view>
          <view class="reply-time">{{ fmt(item.followUp.createTime) }}</view>
        </view>

        <!-- 门店回复 -->
        <view v-if="item.reply" class="reply">
          <view class="reply-head">
            <text class="reply-title">门店回复</text>
            <text class="reply-time">{{ fmt(item.reply.createTime) }}</text>
          </view>
          <view class="reply-content">{{ item.reply.content }}</view>
        </view>

        <!-- 评论与回复 -->
        <review-comments
          :review-id="String(item.id)"
          :comments="item.comments || []"
          @added="addComment(item, $event)"
        />

        <view class="actions">
          <view class="metric" @click="toggleLike(item)">
            <view class="icon thumb" :class="{ filled: item.liked }" />
            <text class="metric-num" :class="{ active: item.liked }">{{ item.likeCount || 0 }}</text>
          </view>
          <view class="metric">
            <view class="icon comment" />
            <text class="metric-num">{{ item.commentCount || 0 }}</text>
          </view>
        </view>
      </view>

      <view v-if="!loading && !list.length" class="empty">
        <view class="empty-icon">☆</view>
        <view class="empty-text">暂无评价</view>
        <view class="empty-hint">完成订单后就可以评价本次学习</view>
      </view>

      <view v-if="list.length && finished" class="no-more">没有更多了</view>
    </template>
  </view>
</template>

<script setup>
/**
 * 门店评价列表
 * 数据源：GET /review/list?storeId=
 * 点赞：POST /review/{id}/like（同一用户仅一次，可取消）
 */
import { ref } from 'vue'
import { onLoad, onReachBottom, onPullDownRefresh } from '@dcloudio/uni-app'
import { getStoreReviews, likeReview } from '@/api/review'
import ReviewComments from '@/components/review-comments/review-comments.vue'

const storeId = ref(null)
const storeName = ref('')
const list = ref([])
const page = ref(1)
const size = 10
const total = ref(0)
const loading = ref(false)
const finished = ref(false)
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
    const res = await getStoreReviews(storeId.value, page.value, size)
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

function addComment(item, comment) {
  if (!item.comments) item.comments = []
  item.comments.push(comment)
  item.commentCount = (item.commentCount || 0) + 1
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

onLoad((options) => {
  storeId.value = options.storeId
  storeName.value = options.storeName ? decodeURIComponent(options.storeName) : ''
  load(true)
})
onReachBottom(() => load(false))
onPullDownRefresh(async () => {
  await load(true)
  uni.stopPullDownRefresh()
})
</script>

<style scoped>
.page { padding: 24rpx; padding-bottom: 60rpx; }
.summary { margin-bottom: 20rpx; font-size: 26rpx; color: #86909c; }
.loading { text-align: center; padding: 80rpx 0; font-size: 26rpx; color: #86909c; }

.card { background: #fff; border-radius: 24rpx; padding: 28rpx; margin-bottom: 20rpx; }
.head { display: flex; align-items: center; }
.avatar { width: 72rpx; height: 72rpx; border-radius: 50%; background: #eef1f6; }
.avatar-default { display: flex; align-items: center; justify-content: center; font-size: 28rpx; color: #1677ff; }
.user { flex: 1; min-width: 0; margin-left: 16rpx; }
.nickname { font-size: 26rpx; color: #1f2329; }
.time { font-size: 22rpx; color: #b0b3ba; }

.stars { display: flex; gap: 4rpx; margin-top: 6rpx; }
.star { font-size: 24rpx; color: #dcdfe6; }
.star.active { color: #f7b500; }

.content { margin-top: 16rpx; font-size: 28rpx; color: #303133; line-height: 1.6; }

.tags { display: flex; flex-wrap: wrap; gap: 12rpx; margin-top: 16rpx; }
.tag { padding: 4rpx 16rpx; background: #f2f6ff; border-radius: 20rpx; font-size: 22rpx; color: #1677ff; }

.img-block { display: flex; flex-wrap: wrap; gap: 16rpx; margin-top: 20rpx; }
.img { width: 180rpx; height: 180rpx; border-radius: 12rpx; }

.follow-up { margin-top: 24rpx; padding: 20rpx 24rpx; background: #f0f6ff; border-radius: 16rpx; }
.follow-up-title { font-size: 26rpx; font-weight: 600; color: #1677ff; }
.follow-up-content { margin-top: 8rpx; font-size: 26rpx; color: #303133; line-height: 1.6; }

.reply { margin-top: 24rpx; padding: 6rpx 0 6rpx 20rpx; border-left: 4rpx solid #4a7cf7; background: #f8faff; border-radius: 0 12rpx 12rpx 0; }
.reply-head { display: flex; align-items: center; gap: 12rpx; }
.reply-title { font-size: 26rpx; font-weight: 600; color: #4a7cf7; }
.reply-content { margin-top: 8rpx; padding-right: 20rpx; font-size: 26rpx; color: #303133; line-height: 1.6; }
.reply-time { font-size: 22rpx; color: #b0b3ba; }

.actions { display: flex; align-items: center; gap: 36rpx; margin-top: 20rpx; }
.metric { display: flex; align-items: center; gap: 8rpx; }
.metric-num { font-size: 24rpx; color: #86909c; }
.metric-num.active { color: #1677ff; }
.icon { width: 34rpx; height: 34rpx; background-repeat: no-repeat; background-position: center; background-size: contain; }
.thumb { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2386909c' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M7 10v12'/%3E%3Cpath d='M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z'/%3E%3C/svg%3E"); }
.thumb.filled { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='%231677ff' stroke='%231677ff' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M7 10v12'/%3E%3Cpath d='M15 5.88 14 10h5.83a2 2 0 0 1 1.92 2.56l-2.33 8A2 2 0 0 1 17.5 22H4a2 2 0 0 1-2-2v-8a2 2 0 0 1 2-2h2.76a2 2 0 0 0 1.79-1.11L12 2a3.13 3.13 0 0 1 3 3.88Z'/%3E%3C/svg%3E"); }
.comment { background-image: url("data:image/svg+xml,%3Csvg xmlns='http://www.w3.org/2000/svg' viewBox='0 0 24 24' fill='none' stroke='%2386909c' stroke-width='2' stroke-linecap='round' stroke-linejoin='round'%3E%3Cpath d='M21 15a2 2 0 0 1-2 2H7l-4 4V5a2 2 0 0 1 2-2h14a2 2 0 0 1 2 2z'/%3E%3C/svg%3E"); }

.empty { text-align: center; padding: 120rpx 0; }
.empty-icon { font-size: 80rpx; color: #dcdfe6; }
.empty-text { margin-top: 16rpx; font-size: 30rpx; color: #606266; }
.empty-hint { margin-top: 8rpx; font-size: 24rpx; color: #86909c; }

.no-more { text-align: center; padding: 24rpx 0; font-size: 24rpx; color: #b0b3ba; }
</style>
