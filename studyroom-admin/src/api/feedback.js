import request from '@/utils/request'

/**
 * 管理端意见反馈管理 API —— FR-UC-052 管理侧
 */

/** 反馈列表（type 类型 / status 状态 / keyword 内容模糊 / beginDate,endDate 提交时间） */
export const pageFeedbacks = (params) => request.get('/admin/feedback/page', { params })

/** 回复反馈（2-500 字，回复后状态置为已处理） */
export const replyFeedback = (feedbackId, content) =>
  request.post(`/admin/feedback/${feedbackId}/reply`, { content })

/** 关闭反馈 */
export const closeFeedback = (feedbackId) =>
  request.post(`/admin/feedback/${feedbackId}/close`)
