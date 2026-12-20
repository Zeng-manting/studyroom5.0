package com.studyroom.web.controller.admin;

import com.studyroom.common.login.AuthContextHolder;
import com.studyroom.common.result.PageResult;
import com.studyroom.common.result.Result;
import com.studyroom.entity.dto.admin.AdminFeedbackReplyDTO;
import com.studyroom.entity.vo.admin.AdminFeedbackVO;
import com.studyroom.service.admin.AdminFeedbackService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.validation.Valid;

/**
 * 管理端-意见反馈管理 Controller —— FR-UC-052 管理侧
 *
 * <h3>接口清单</h3>
 * <table border="1">
 *   <tr><th>方法</th><th>路径</th><th>说明</th></tr>
 *   <tr><td>GET</td><td>/api/admin/feedback/page</td><td>反馈列表：类型/状态/时间/关键字筛选</td></tr>
 *   <tr><td>POST</td><td>/api/admin/feedback/{id}/reply</td><td>回复反馈（2-500 字），状态置为已处理</td></tr>
 *   <tr><td>POST</td><td>/api/admin/feedback/{id}/close</td><td>关闭反馈</td></tr>
 * </table>
 *
 * @author studyroom
 */
@Slf4j
@Validated
@RestController
@RequestMapping("/admin/feedback")
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
@Api(tags = "10.管理端-意见反馈")
public class AdminFeedbackController {

    private final AdminFeedbackService adminFeedbackService;

    @GetMapping("/page")
    @ApiOperation("反馈列表（类型/状态/时间/关键字筛选，分页）")
    public Result<PageResult<AdminFeedbackVO>> page(
            @ApiParam("类型：1功能建议 2问题反馈 3投诉 4其他（空=全部）") @RequestParam(required = false) Integer type,
            @ApiParam("状态：0待处理 1已处理 2已关闭（空=全部）") @RequestParam(required = false) Integer status,
            @ApiParam("内容关键字（模糊）") @RequestParam(required = false) String keyword,
            @ApiParam("开始日期 yyyy-MM-dd（按提交时间）") @RequestParam(required = false) String beginDate,
            @ApiParam("结束日期 yyyy-MM-dd") @RequestParam(required = false) String endDate,
            @ApiParam("页码，默认 1") @RequestParam(defaultValue = "1") long page,
            @ApiParam("每页条数，默认 20，上限 100") @RequestParam(defaultValue = "20") long size) {
        return Result.ok(adminFeedbackService.pageFeedbacks(type, status, keyword,
                beginDate, endDate, page, Math.min(size, 100)));
    }

    @PostMapping("/{feedbackId}/reply")
    @ApiOperation("回复反馈（2-500 字；状态置为已处理并站内信通知用户）")
    public Result<AdminFeedbackVO> reply(@PathVariable Long feedbackId,
                                         @RequestBody @Valid AdminFeedbackReplyDTO dto) {
        return Result.ok(adminFeedbackService.replyFeedback(feedbackId, dto,
                AuthContextHolder.require().getId()));
    }

    @PostMapping("/{feedbackId}/close")
    @ApiOperation("关闭反馈")
    public Result<Void> close(@PathVariable Long feedbackId) {
        adminFeedbackService.closeFeedback(feedbackId, AuthContextHolder.require().getId());
        return Result.ok();
    }
}
