<template>
  <div class="feedback-page">
    <!-- 筛选栏：类型 / 状态 / 提交时间 / 关键字 -->
    <el-card shadow="never" class="filter-card">
      <el-form inline :model="query" @submit.prevent>
        <el-form-item label="类型">
          <el-select v-model="query.type" clearable placeholder="全部" style="width: 120px">
            <el-option label="功能建议" :value="1" />
            <el-option label="问题反馈" :value="2" />
            <el-option label="投诉" :value="3" />
            <el-option label="其他" :value="4" />
          </el-select>
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="query.status" clearable placeholder="全部" style="width: 120px">
            <el-option label="待处理" :value="0" />
            <el-option label="已处理" :value="1" />
            <el-option label="已关闭" :value="2" />
          </el-select>
        </el-form-item>
        <el-form-item label="提交时间">
          <el-date-picker
            v-model="dateRange"
            type="daterange"
            range-separator="至"
            start-placeholder="开始日期"
            end-placeholder="结束日期"
            value-format="YYYY-MM-DD"
            style="width: 260px"
          />
        </el-form-item>
        <el-form-item label="关键字">
          <el-input v-model="query.keyword" placeholder="反馈内容" clearable style="width: 160px" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :icon="Search" @click="onSearch">查询</el-button>
          <el-button :icon="Refresh" @click="onReset">重置</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <!-- 反馈列表 -->
    <el-card shadow="never">
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column label="反馈内容" min-width="340">
          <template #default="{ row }">
            <div class="feedback-cell">
              <div class="feedback-head">
                <el-tag :type="typeTag(row.type)" size="small" effect="plain">{{ row.typeDesc }}</el-tag>
                <span class="muted">#{{ row.id }}</span>
              </div>
              <div class="content">{{ row.content }}</div>
              <div v-if="row.images?.length" class="images">
                <el-image
                  v-for="(img, i) in row.images"
                  :key="i"
                  :src="img"
                  :preview-src-list="row.images"
                  :initial-index="i"
                  fit="cover"
                  class="thumb"
                  preview-teleported
                />
              </div>
              <div v-if="row.reply" class="reply">
                <span class="reply-label">已回复：</span>{{ row.reply }}
              </div>
            </div>
          </template>
        </el-table-column>
        <el-table-column label="用户" width="140">
          <template #default="{ row }">
            <div>{{ row.nickname }}</div>
            <div class="muted">ID: {{ row.userId || '—' }}</div>
          </template>
        </el-table-column>
        <el-table-column label="联系方式" width="150" show-overflow-tooltip>
          <template #default="{ row }">{{ row.contact || '—' }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="statusTag(row.status)" size="small">{{ row.statusDesc }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="提交时间" width="150">
          <template #default="{ row }">
            <span class="muted">{{ fmt(row.createTime) }}</span>
          </template>
        </el-table-column>
        <el-table-column label="处理信息" width="150">
          <template #default="{ row }">
            <template v-if="row.handlerName || row.handleTime">
              <div>{{ row.handlerName || '—' }}</div>
              <div class="muted">{{ fmt(row.handleTime) }}</div>
            </template>
            <span v-else class="muted">未处理</span>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button type="primary" link @click="openReply(row)">
              {{ row.reply ? '编辑回复' : '回复' }}
            </el-button>
            <el-button v-if="row.status !== 2" type="warning" link @click="onClose(row)">关闭</el-button>
          </template>
        </el-table-column>
      </el-table>

      <el-pagination
        v-model:current-page="query.page"
        v-model:page-size="query.size"
        :total="total"
        :page-sizes="[20, 50, 100]"
        layout="total, sizes, prev, pager, next, jumper"
        class="pager"
        @current-change="load"
        @size-change="onSearch"
      />
    </el-card>

    <!-- 回复弹窗：2-500 字，回复后状态置为已处理 -->
    <el-dialog
      v-model="replyVisible"
      :title="replyTarget?.reply ? '编辑回复' : '回复反馈'"
      width="560px"
      destroy-on-close
    >
      <div v-if="replyTarget" class="reply-dialog">
        <div class="feedback-quote">
          <div class="feedback-head">
            <el-tag :type="typeTag(replyTarget.type)" size="small" effect="plain">
              {{ replyTarget.typeDesc }}
            </el-tag>
            <span class="muted">{{ replyTarget.nickname }} · {{ fmt(replyTarget.createTime) }}</span>
          </div>
          <div class="content">{{ replyTarget.content }}</div>
          <div v-if="replyTarget.contact" class="muted contact">
            联系方式：{{ replyTarget.contact }}
          </div>
        </div>
        <el-input
          v-model="replyContent"
          type="textarea"
          :rows="4"
          maxlength="500"
          show-word-limit
          placeholder="输入回复内容（2-500 字），回复后状态将置为已处理"
        />
        <div v-if="replyTarget.reply" class="muted old-reply">
          当前回复：{{ replyTarget.reply }}
        </div>
      </div>
      <template #footer>
        <el-button @click="replyVisible = false">取消</el-button>
        <el-button type="primary" :loading="replying" @click="onReply">提交回复</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { Search, Refresh } from '@element-plus/icons-vue'
import { pageFeedbacks, replyFeedback, closeFeedback } from '@/api/feedback'

defineOptions({ name: 'FeedbackList' })

const query = reactive({ type: null, status: null, keyword: '', page: 1, size: 20 })
const dateRange = ref(null)
const list = ref([])
const total = ref(0)
const loading = ref(false)

const replyVisible = ref(false)
const replying = ref(false)
const replyTarget = ref(null)
const replyContent = ref('')

const fmt = (v) => (v ? String(v).replace('T', ' ').slice(0, 16) : '')

const typeTag = (type) => {
  if (type === 2) return 'danger'
  if (type === 3) return 'warning'
  if (type === 4) return 'info'
  return ''
}

const statusTag = (status) => {
  if (status === 1) return 'success'
  if (status === 2) return 'info'
  return 'warning'
}

const params = computed(() => ({
  ...query,
  beginDate: dateRange.value?.[0] || undefined,
  endDate: dateRange.value?.[1] || undefined
}))

const load = async () => {
  loading.value = true
  try {
    const page = await pageFeedbacks(params.value)
    list.value = page.list || []
    total.value = Number(page.total || 0)
  } finally {
    loading.value = false
  }
}

const onSearch = () => {
  query.page = 1
  load()
}

const onReset = () => {
  query.type = null
  query.status = null
  query.keyword = ''
  dateRange.value = null
  onSearch()
}

/* ---------- 回复 ---------- */

const openReply = (row) => {
  replyTarget.value = row
  replyContent.value = row.reply || ''
  replyVisible.value = true
}

const onReply = async () => {
  const content = replyContent.value.trim()
  if (content.length < 2 || content.length > 500) {
    ElMessage.warning('回复内容需 2～500 字')
    return
  }
  replying.value = true
  try {
    const updated = await replyFeedback(replyTarget.value.id, content)
    // 局部更新，避免整页刷新
    const idx = list.value.findIndex((r) => r.id === updated.id)
    if (idx >= 0) list.value[idx] = updated
    ElMessage.success('回复已提交')
    replyVisible.value = false
  } finally {
    replying.value = false
  }
}

/* ---------- 关闭 ---------- */

const onClose = async (row) => {
  try {
    await ElMessageBox.confirm('关闭后该反馈将不再出现在待处理列表中，确定关闭吗？', '关闭反馈', {
      type: 'warning',
      confirmButtonText: '关闭',
      cancelButtonText: '取消'
    })
  } catch {
    return
  }
  await closeFeedback(row.id)
  row.status = 2
  row.statusDesc = '已关闭'
  ElMessage.success('反馈已关闭')
}

onMounted(load)
</script>

<style scoped>
.filter-card {
  margin-bottom: 16px;
}
.muted {
  color: #909399;
  font-size: 12px;
}
.pager {
  margin-top: 16px;
  justify-content: flex-end;
}
.feedback-cell {
  padding: 4px 0;
}
.feedback-head {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}
.content {
  margin-top: 6px;
  font-size: 13px;
  color: #303133;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
.images {
  display: flex;
  gap: 6px;
  margin-top: 6px;
  flex-wrap: wrap;
}
.thumb {
  width: 56px;
  height: 56px;
  border-radius: 4px;
  border: 1px solid #ebeef5;
}
.reply {
  margin-top: 8px;
  padding: 8px 10px;
  background: #f0f9eb;
  border-radius: 4px;
  font-size: 12px;
  color: #529b2e;
  line-height: 1.6;
  white-space: pre-wrap;
  word-break: break-word;
}
.reply-label {
  font-weight: 600;
}
.reply-dialog .feedback-quote {
  padding: 10px 12px;
  background: #f5f7fa;
  border-radius: 4px;
  margin-bottom: 12px;
}
.reply-dialog .contact {
  margin-top: 6px;
}
.old-reply {
  margin-top: 8px;
}
</style>
