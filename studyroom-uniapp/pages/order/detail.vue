<template>
  <!-- FR-UC-038 订单详情：信息 + 费用 + 状态时间轴 -->
  <view class="page">
    <view v-if="!order" class="loading">加载中…</view>
    <template v-else>
      <!-- 状态卡片 -->
      <view class="card status-card">
        <view class="status-title">{{ order.statusDesc }}</view>
        <view v-if="order.status === 0 && order.payDeadline" class="status-sub cd-red">
          支付剩余 {{ fromNow(order.payDeadline) }}
        </view>
        <view v-if="order.noShow" class="no-show-tip">该订单因超时未签到已自动取消，并计 1 次爽约</view>
        <view v-if="order.appealStatus === 1" class="appeal-tip pending">申诉审核中，管理员核实后将通知处理结果</view>
        <view v-else-if="order.appealStatus === 2" class="appeal-tip passed">申诉已通过，本次爽约记录已撤销</view>
        <view v-else-if="order.appealStatus === 3" class="appeal-tip rejected">申诉未通过，如有疑问请联系门店</view>

        <!-- 待支付：去支付 -->
        <button v-if="order.status === 0" class="primary-btn" @click="onPay">去支付 ¥{{ order.payAmount }}</button>
        <!-- 已完成未评价：去评价 -->
        <button v-if="order.status === 3 && !order.reviewed" class="primary-btn" @click="goReview">评价本次学习</button>
        <!-- 爽约订单：提交申诉（FR-UC-032） -->
        <button v-if="canAppeal" class="appeal-btn" @click="openAppeal">提交申诉</button>
      </view>

      <!-- 预约信息 -->
      <view class="card">
        <view class="card-title">预约信息</view>
        <view class="info-row"><text class="label">门店</text><text>{{ order.storeName }}</text></view>
        <view class="info-row"><text class="label">地址</text><text>{{ order.storeAddress }}</text></view>
        <view class="info-row"><text class="label">座位</text><text>{{ order.seatNo }} 号（{{ order.seatTypeName }}）</text></view>
        <view class="info-row"><text class="label">套餐</text><text>{{ order.packageName }}</text></view>
        <view class="info-row"><text class="label">时间</text><text>{{ fmtFull(order.startTime) }} ~ {{ fmtFull(order.endTime) }}</text></view>
        <view v-if="order.actualDurationMinutes != null" class="info-row">
          <text class="label">实际时长</text><text>{{ order.actualDurationMinutes }} 分钟</text>
        </view>
        <view v-if="order.signGpsDistance != null" class="info-row">
          <text class="label">签到定位</text><text>距门店 {{ order.signGpsDistance }} 米</text>
        </view>
      </view>

      <!-- 费用明细 -->
      <view class="card">
        <view class="card-title">费用明细</view>
        <view class="info-row"><text class="label">原价</text><text>¥{{ order.originalPrice }}</text></view>
        <view v-if="order.discountAmount > 0" class="info-row">
          <text class="label">套餐优惠</text><text class="discount">-¥{{ order.discountAmount }}</text>
        </view>
        <view v-if="order.couponAmount > 0" class="info-row">
          <text class="label">优惠券</text><text class="discount">-¥{{ order.couponAmount }}</text>
        </view>
        <view class="info-row"><text class="label">实付</text><text class="pay-amount">¥{{ order.payAmount }}</text></view>
        <view v-if="order.refundAmount > 0" class="info-row">
          <text class="label">退款</text><text class="refund-amount">¥{{ order.refundAmount }}</text>
        </view>
        <view class="info-row"><text class="label">订单号</text><text class="order-no">{{ order.orderNo }}</text></view>
      </view>

      <!-- FR-UC-038 状态时间轴 -->
      <view class="card">
        <view class="card-title">订单进度</view>
        <view class="timeline">
          <view v-for="(n, i) in order.timeline" :key="i" class="tl-node" :class="{ last: i === order.timeline.length - 1 }">
            <view class="tl-dot" :class="{ done: n.done }"></view>
            <view class="tl-body">
              <view class="tl-title">{{ n.title }}</view>
              <view v-if="n.desc" class="tl-desc">{{ n.desc }}</view>
              <view class="tl-time">{{ fmtFull(n.time) }}</view>
            </view>
          </view>
        </view>
      </view>
    </template>

    <!-- FR-UC-032 爽约申诉表单 -->
    <view v-if="appealVisible" class="mask">
      <view class="sheet">
        <view class="sheet-title">提交申诉</view>
        <view class="sheet-desc">若确已到店签到，可提交申诉，管理员核实后将撤销本次爽约并恢复信用分。</view>

        <view class="field-label">申诉原因<text class="required">*</text></view>
        <view
          class="picker-value"
          :class="{ placeholder: !reasonText }"
          @click="reasonPickerVisible = !reasonPickerVisible"
        >
          <text>{{ reasonText || '请选择申诉原因' }}</text>
          <text class="arrow" :class="{ open: reasonPickerVisible }">▾</text>
        </view>
        <view v-if="reasonPickerVisible" class="reason-list">
          <view
            v-for="r in REASONS"
            :key="r.type"
            class="reason-option"
            :class="{ active: reasonText === r.text }"
            @click="selectReason(r)"
          >
            {{ r.text }}
          </view>
        </view>
        <view v-if="appealErrors && !reasonText" class="field-error">请选择申诉原因</view>

        <view class="field-label">情况说明<text class="required">*</text></view>
        <textarea
          v-model="appealDesc"
          class="appeal-textarea"
          placeholder="请描述当时的情况（≤500 字）"
          :maxlength="500"
        />
        <view v-if="appealErrors && !appealDesc.trim()" class="field-error">请填写情况说明</view>

        <view class="field-label">凭证图片（最多 3 张）</view>
        <view class="img-list">
          <view v-for="(img, i) in appealImages" :key="i" class="img-item">
            <image :src="img" mode="aspectFill" />
            <view class="img-del" @click="removeImage(i)">×</view>
          </view>
          <view v-if="appealImages.length < 3" class="img-add" @click="chooseImage">＋</view>
        </view>

        <view class="sheet-actions">
          <button class="sheet-btn plain" @click="appealVisible = false">取消</button>
          <button class="sheet-btn primary" :loading="submitting" @click="doAppeal">提交申诉</button>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
/**
 * 订单详情页 —— FR-UC-038（模块7）
 * 时间轴节点：create/pay/sign/end/cancel/refund，后端 buildTimeline 正序生成
 */
import { computed, ref } from 'vue'
import { onLoad } from '@dcloudio/uni-app'
import dayjs from 'dayjs'
import { getOrderDetail, payOrder } from '@/api/order'
import { submitAppeal, uploadAppealImage } from '@/api/checkin'

/** FR-UC-032 申诉原因枚举（与后端 reasonType 对应） */
const REASONS = [
  { type: 'QR_EXPIRED', text: '签到码过期/无法扫描' },
  { type: 'GPS_FAIL', text: '定位不准/距离误判' },
  { type: 'TIME_WINDOW', text: '时间窗口判定有误' },
  { type: 'ORDER_INVALID', text: '订单状态异常' },
  { type: 'OTHER', text: '其他原因' }
]

const order = ref(null)
let orderId = null

/* ---------- FR-UC-032 爽约申诉 ---------- */
const appealVisible = ref(false)
const reasonText = ref('')
const reasonPickerVisible = ref(false)
const appealDesc = ref('')
const appealImages = ref([])
const submitting = ref(false)
/** 已点击过提交：用于展示必填项错误提示 */
const appealErrors = ref(false)

/** 仅爽约订单且未提交过申诉时展示申诉入口 */
const canAppeal = computed(() => {
  const o = order.value
  return !!o && o.noShow === true && (o.appealStatus == null || o.appealStatus === 0)
})

function openAppeal() {
  reasonText.value = ''
  reasonPickerVisible.value = false
  appealDesc.value = ''
  appealImages.value = []
  appealErrors.value = false
  appealVisible.value = true
}

function selectReason(r) {
  reasonText.value = r.text
  reasonPickerVisible.value = false
}

function chooseImage() {
  uni.chooseImage({
    count: 3 - appealImages.value.length,
    sizeType: ['compressed'],
    success: async (res) => {
      uni.showLoading({ title: '上传中…' })
      try {
        for (const path of res.tempFilePaths) {
          const url = await uploadAppealImage(path)
          appealImages.value.push(url)
        }
      } finally {
        uni.hideLoading()
      }
    }
  })
}

function removeImage(i) {
  appealImages.value.splice(i, 1)
}

async function doAppeal() {
  appealErrors.value = true
  if (!reasonText.value || !appealDesc.value.trim()) {
    return
  }
  const reason = REASONS.find((r) => r.text === reasonText.value)
  submitting.value = true
  try {
    await submitAppeal({
      orderId,
      reasonType: reason.type,
      description: appealDesc.value.trim(),
      images: appealImages.value
    })
    order.value.appealStatus = 1
    appealVisible.value = false
    uni.showToast({ title: '申诉已提交', icon: 'success' })
  } finally {
    submitting.value = false
  }
}

const fmtFull = (t) => (t ? dayjs(t).format('YYYY-MM-DD HH:mm') : '')
const fromNow = (t) => {
  const diff = dayjs(t).valueOf() - Date.now()
  if (diff <= 0) return '已超时'
  const min = Math.floor(diff / 60000)
  return min >= 60 ? `${Math.floor(min / 60)}小时${min % 60}分` : `${min}分`
}

async function load() {
  order.value = await getOrderDetail(orderId)
}

/** 待支付订单支付（FR-UC-023：默认余额，余额不足提示去充值） */
function onPay() {
  uni.showActionSheet({
    itemList: ['余额支付', '微信支付（模拟）'],
    success: async (res) => {
      try {
        await payOrder(orderId, res.tapIndex + 1)
        uni.showToast({ title: '支付成功', icon: 'success' })
        load()
      } catch (e) { /* 请求层已提示（余额不足引导去钱包充值） */ }
    }
  })
}

function goReview() {
  uni.navigateTo({
    url: `/pages/review/create?orderId=${orderId}&storeName=${encodeURIComponent(order.value.storeName)}`
  })
}

onLoad(async (query) => {
  orderId = query.orderId
  await load()
  // 从订单列表「申诉」按钮进入时自动展开申诉表单（FR-UC-032）
  if (query.appeal === '1' && canAppeal.value) {
    openAppeal()
  }
})
</script>

<style scoped>
.page { padding: 24rpx; padding-bottom: 60rpx; }
.card { background: #fff; border-radius: 24rpx; padding: 28rpx; margin-bottom: 24rpx; }
.card-title { font-size: 30rpx; font-weight: 600; color: #1a1d1f; margin-bottom: 16rpx; }

.status-card { text-align: center; padding: 48rpx 28rpx; }
.status-title { font-size: 40rpx; font-weight: 700; color: #1a1d1f; }
.status-sub { margin-top: 12rpx; font-size: 26rpx; }
.cd-red { color: #f04438; }
.no-show-tip { margin-top: 12rpx; font-size: 24rpx; color: #e6a23c; }
.primary-btn {
  margin-top: 32rpx; background: #22b573; color: #fff;
  border-radius: 999rpx; font-size: 30rpx;
}

.info-row {
  display: flex; justify-content: space-between; gap: 24rpx;
  padding: 16rpx 0; font-size: 26rpx; color: #1a1d1f;
}
.label { color: #86909c; flex-shrink: 0; }
.discount { color: #27ae60; }
.pay-amount { font-weight: 700; color: #f04438; }
.refund-amount { color: #27ae60; }
.order-no { font-size: 22rpx; color: #86909c; word-break: break-all; text-align: right; }

/* 爽约申诉（FR-UC-032） */
.appeal-tip { margin-top: 12rpx; font-size: 24rpx; }
.appeal-tip.pending { color: #e6a23c; }
.appeal-tip.passed { color: #22b573; }
.appeal-tip.rejected { color: #f04438; }
.appeal-btn {
  margin-top: 20rpx; background: #fff; color: #22b573;
  border: 2rpx solid #22b573; border-radius: 999rpx; font-size: 28rpx;
}
.appeal-btn::after { border: none; }

.mask {
  position: fixed; left: 0; top: 0; right: 0; bottom: 0;
  background: rgba(0, 0, 0, 0.45); z-index: 1000;
  display: flex; align-items: flex-end;
}
.sheet {
  width: 100%; box-sizing: border-box; background: #fff;
  border-radius: 24rpx 24rpx 0 0; padding: 32rpx 32rpx 48rpx;
  max-height: 86vh; overflow-y: auto;
}
.sheet-title { font-size: 32rpx; font-weight: 600; color: #1a1d1f; }
.sheet-desc { margin-top: 8rpx; font-size: 24rpx; color: #86909c; line-height: 1.6; }
.field-label { font-size: 26rpx; color: #4e5969; margin: 24rpx 0 12rpx; }
.required { color: #f04438; margin-left: 4rpx; }
.field-error { margin-top: 8rpx; font-size: 24rpx; color: #f04438; }
.picker-value {
  display: flex; align-items: center; justify-content: space-between;
  background: #f6f8f7; border-radius: 12rpx;
  padding: 20rpx 24rpx; font-size: 28rpx; color: #1a1d1f;
}
.picker-value.placeholder { color: #b0b3ba; }
.arrow { color: #86909c; font-size: 24rpx; transition: transform 0.2s; }
.arrow.open { transform: rotate(180deg); }
.reason-list {
  margin-top: 12rpx; background: #f6f8f7;
  border-radius: 12rpx; overflow: hidden;
}
.reason-option {
  padding: 24rpx; font-size: 28rpx; color: #1a1d1f;
  border-bottom: 1rpx solid #e9edeb;
}
.reason-option:last-child { border-bottom: none; }
.reason-option.active { color: #22b573; font-weight: 600; }
.appeal-textarea {
  width: 100%; box-sizing: border-box;
  background: #f6f8f7; border-radius: 12rpx;
  padding: 20rpx 24rpx; font-size: 28rpx; min-height: 160rpx;
}
.img-list { display: flex; flex-wrap: wrap; gap: 16rpx; }
.img-item { position: relative; width: 180rpx; height: 180rpx; border-radius: 12rpx; overflow: hidden; }
.img-item image { width: 100%; height: 100%; }
.img-del {
  position: absolute; top: 0; right: 0;
  width: 44rpx; height: 44rpx; background: rgba(0, 0, 0, 0.5);
  color: #fff; text-align: center; line-height: 44rpx; font-size: 28rpx;
  border-bottom-left-radius: 12rpx;
}
.img-add {
  width: 180rpx; height: 180rpx; border: 2rpx dashed #c3c9c6;
  border-radius: 12rpx; display: flex; align-items: center; justify-content: center;
  font-size: 56rpx; color: #c3c9c6;
}
.sheet-actions { display: flex; gap: 24rpx; margin-top: 40rpx; }
.sheet-btn { flex: 1; border-radius: 999rpx; font-size: 30rpx; }
.sheet-btn.plain { background: #f2f4f3; color: #4e5969; }
.sheet-btn.primary { background: #22b573; color: #fff; }
.sheet-btn::after { border: none; }

/* 时间轴 */
.timeline { padding-left: 8rpx; }
.tl-node { display: flex; gap: 20rpx; padding-bottom: 32rpx; position: relative; }
.tl-node::before {
  content: ''; position: absolute; left: 9rpx; top: 24rpx; bottom: 0;
  width: 2rpx; background: #e4e7ed;
}
.tl-node.last::before { display: none; }
.tl-node.last { padding-bottom: 4rpx; }
.tl-dot {
  width: 20rpx; height: 20rpx; border-radius: 50%;
  background: #dcdfe6; margin-top: 6rpx; flex-shrink: 0;
  border: 4rpx solid #f0f0f0; box-sizing: content-box;
}
.tl-dot.done { background: #22b573; }
.tl-title { font-size: 28rpx; color: #1a1d1f; font-weight: 500; }
.tl-desc { margin-top: 4rpx; font-size: 24rpx; color: #86909c; }
.tl-time { margin-top: 4rpx; font-size: 22rpx; color: #b0b3ba; }

.loading { text-align: center; color: #b0b3ba; padding: 160rpx 0; }
</style>
