<template>
  <!-- 评价评论区：头像 + 昵称 + 内容平整列表，回复缩进展示，支持直接评论和回复 -->
  <view class="comments">
    <view v-if="comments.length" class="c-list">
      <view v-for="t in threads" :key="t.root.id" class="c-thread">
        <view class="c-row">
          <image v-if="t.root.avatar" :src="t.root.avatar" mode="aspectFill" class="c-avatar" />
          <view v-else class="c-avatar c-avatar-default">{{ (t.root.nickname || '匿')[0] }}</view>
          <view class="c-body">
            <view class="c-meta">
              <text class="c-name">{{ t.root.nickname }}</text>
              <text class="c-time">{{ fmt(t.root.createTime) }}</text>
              <text class="c-reply" @click="startReply(t.root)">回复</text>
            </view>
            <view class="c-content">{{ t.root.content }}</view>

            <view v-for="child in t.children" :key="child.id" class="c-sub">
              <view class="c-meta">
                <text class="c-name">{{ child.nickname }}</text>
                <text class="c-arrow">▶</text>
                <text class="c-name">{{ nameOf(child.parentId) }}</text>
                <text class="c-time">{{ fmt(child.createTime) }}</text>
                <text class="c-reply" @click="startReply(child)">回复</text>
              </view>
              <view class="c-content">{{ child.content }}</view>
            </view>
          </view>
        </view>
      </view>
    </view>
    <view v-else class="c-empty">还没有评论，来说两句</view>

    <view class="c-bar">
      <input
        v-model="content"
        class="c-input"
        :placeholder="replyTo ? `回复 ${replyTo.nickname}` : '写评论…'"
        :maxlength="200"
        confirm-type="send"
        @confirm="submit"
      />
      <text v-if="replyTo" class="c-cancel" @click="cancelReply">取消</text>
      <text class="c-send" :class="{ disabled: !content.trim() }" @click="submit">发送</text>
    </view>
  </view>
</template>

<script setup>
/**
 * 评价评论组件
 * - 评论：parentId 为空
 * - 回复：parentId = 被回复评论ID（仅一级，统一挂在根评论下展示）
 */
import { ref, computed } from 'vue'
import { commentReview } from '@/api/review'

const props = defineProps({
  reviewId: { type: String, default: '' },
  comments: { type: Array, default: () => [] }
})
const emit = defineEmits(['added'])

const content = ref('')
const replyTo = ref(null)

const fmt = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '')

/** 根评论 + 其下回复，避免回复分散在列表各处 */
const threads = computed(() => {
  const roots = props.comments.filter((c) => !c.parentId)
  const children = props.comments.filter((c) => c.parentId)
  return roots.map((root) => ({
    root,
    children: children.filter((c) => c.parentId === root.id)
      .concat(children.filter((c) => {
        const parent = props.comments.find((p) => p.id === c.parentId)
        return parent && parent.parentId === root.id
      }))
  }))
})

function nameOf(id) {
  const target = props.comments.find((c) => c.id === id)
  return target ? target.nickname : '对方'
}

function startReply(comment) {
  replyTo.value = comment
}

function cancelReply() {
  replyTo.value = null
}

async function submit() {
  const text = content.value.trim()
  if (!text) return
  const vo = await commentReview(props.reviewId, {
    content: text,
    parentId: replyTo.value ? replyTo.value.id : null
  })
  content.value = ''
  replyTo.value = null
  emit('added', vo)
}
</script>

<style scoped>
.comments { margin-top: 24rpx; padding-top: 8rpx; border-top: 1rpx solid #f2f3f5; }
.c-list { display: flex; flex-direction: column; }
.c-thread { padding: 16rpx 0; border-bottom: 1rpx solid #f7f8fa; }
.c-thread:last-child { border-bottom: none; padding-bottom: 4rpx; }
.c-row { display: flex; align-items: flex-start; }
.c-avatar { width: 56rpx; height: 56rpx; margin-right: 16rpx; border-radius: 50%; background: #eef1f6; flex-shrink: 0; }
.c-avatar-default { display: flex; align-items: center; justify-content: center; font-size: 24rpx; color: #1677ff; }
.c-body { flex: 1; min-width: 0; }
.c-meta { display: flex; align-items: center; gap: 12rpx; }
.c-name { font-size: 24rpx; color: #4a7cf7; }
.c-time { flex: 1; font-size: 20rpx; color: #b0b3ba; }
.c-reply { font-size: 22rpx; color: #86909c; }
.c-content { margin-top: 6rpx; font-size: 26rpx; color: #303133; line-height: 1.55; word-break: break-all; }
.c-sub { margin-top: 14rpx; padding-left: 20rpx; border-left: 3rpx solid #e8eef9; }
.c-sub .c-content { color: #4e5969; }
.c-arrow { font-size: 16rpx; color: #c9cdd4; }
.c-empty { padding: 20rpx 0; font-size: 24rpx; color: #b0b3ba; }

.c-bar { display: flex; align-items: center; gap: 16rpx; margin-top: 16rpx; }
.c-input { flex: 1; height: 64rpx; padding: 0 24rpx; background: #f7f8fa; border-radius: 32rpx; font-size: 26rpx; }
.c-cancel { font-size: 24rpx; color: #86909c; }
.c-send { font-size: 26rpx; color: #1677ff; }
.c-send.disabled { color: #c9cdd4; }
</style>
