package com.studyroom.service.admin;

import com.studyroom.common.result.PageResult;
import com.studyroom.entity.dto.admin.AdminFeedbackReplyDTO;
import com.studyroom.entity.vo.admin.AdminFeedbackVO;

/**
 * 管理端意见反馈管理服务 —— FR-UC-052 管理侧
 *
 * <h3>能力</h3>
 * <ul>
 *   <li>反馈分页：类型/状态/时间范围/关键字筛选</li>
 *   <li>回复反馈：写入回复内容与处理人，状态置为「已处理」，并站内信通知用户</li>
 *   <li>关闭反馈：状态置为「已关闭」，记录处理人与处理时间</li>
 * </ul>
 *
 * @author studyroom
 */
public interface AdminFeedbackService {

    /**
     * 反馈分页列表
     *
     * @param type      类型：1功能建议 2问题反馈 3投诉 4其他（空=全部）
     * @param status    状态：0待处理 1已处理 2已关闭（空=全部）
     * @param keyword   反馈内容模糊
     * @param beginDate 开始日期 yyyy-MM-dd（按提交时间，含当日）
     * @param endDate   结束日期 yyyy-MM-dd（含当日全天）
     */
    PageResult<AdminFeedbackVO> pageFeedbacks(Integer type, Integer status, String keyword,
                                              String beginDate, String endDate,
                                              long page, long size);

    /**
     * 回复反馈：写入回复、状态置为已处理、记录处理人/处理时间
     *
     * @return 回复后的反馈
     */
    AdminFeedbackVO replyFeedback(Long feedbackId, AdminFeedbackReplyDTO dto, Long adminId);

    /**
     * 关闭反馈：状态置为已关闭，记录处理人/处理时间
     */
    void closeFeedback(Long feedbackId, Long adminId);
}
