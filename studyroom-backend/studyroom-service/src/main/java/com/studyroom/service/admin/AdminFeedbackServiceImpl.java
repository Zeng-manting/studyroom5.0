package com.studyroom.service.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.studyroom.common.exception.BusinessException;
import com.studyroom.common.result.PageResult;
import com.studyroom.common.result.ResultCode;
import com.studyroom.common.utils.JacksonUtils;
import com.studyroom.entity.admin.Admin;
import com.studyroom.entity.dto.admin.AdminFeedbackReplyDTO;
import com.studyroom.entity.user.Feedback;
import com.studyroom.entity.user.User;
import com.studyroom.entity.vo.admin.AdminFeedbackVO;
import com.studyroom.mapper.admin.AdminMapper;
import com.studyroom.mapper.user.FeedbackMapper;
import com.studyroom.mapper.user.UserMapper;
import com.studyroom.service.message.MessageService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 管理端意见反馈管理服务实现 —— FR-UC-052 管理侧
 *
 * <h3>设计说明</h3>
 * <ul>
 *   <li>回复即视为已处理：写入 reply / handler_id / handle_time，status 置为 1</li>
 *   <li>回复后给用户发送站内信（无用户ID的匿名反馈跳过）</li>
 *   <li>关闭为终态语义：status 置为 2，仍允许后续回复重新置为已处理</li>
 * </ul>
 *
 * @author studyroom
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminFeedbackServiceImpl implements AdminFeedbackService {

    private static final ObjectMapper MAPPER = JacksonUtils.defaultMapper();
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    private final FeedbackMapper feedbackMapper;
    private final UserMapper userMapper;
    private final AdminMapper adminMapper;
    private final MessageService messageService;

    /* ==================== 反馈列表 ==================== */

    @Override
    public PageResult<AdminFeedbackVO> pageFeedbacks(Integer type, Integer status, String keyword,
                                                     String beginDate, String endDate,
                                                     long page, long size) {
        LambdaQueryWrapper<Feedback> wrapper = new LambdaQueryWrapper<>();
        if (type != null) {
            wrapper.eq(Feedback::getType, type);
        }
        if (status != null) {
            wrapper.eq(Feedback::getStatus, status);
        }
        if (StringUtils.hasText(keyword)) {
            wrapper.like(Feedback::getContent, keyword.trim());
        }
        if (StringUtils.hasText(beginDate)) {
            wrapper.ge(Feedback::getCreateTime, LocalDate.parse(beginDate, DATE).atStartOfDay());
        }
        if (StringUtils.hasText(endDate)) {
            wrapper.le(Feedback::getCreateTime,
                    LocalDate.parse(endDate, DATE).atStartOfDay().plusDays(1).minusNanos(1));
        }
        wrapper.orderByDesc(Feedback::getCreateTime);

        Page<Feedback> p = feedbackMapper.selectPage(new Page<>(page, size), wrapper);
        List<Feedback> records = p.getRecords();
        if (records.isEmpty()) {
            return new PageResult<>(Collections.emptyList(), p.getTotal(), p.getCurrent(), p.getSize());
        }
        return new PageResult<>(assemble(records), p.getTotal(), p.getCurrent(), p.getSize());
    }

    /* ==================== 回复反馈 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminFeedbackVO replyFeedback(Long feedbackId, AdminFeedbackReplyDTO dto, Long adminId) {
        Feedback feedback = requireFeedback(feedbackId);

        Feedback patch = new Feedback();
        patch.setId(feedbackId);
        patch.setReply(dto.getContent().trim());
        patch.setStatus(Feedback.STATUS_HANDLED);
        patch.setHandlerId(adminId);
        patch.setHandleTime(LocalDateTime.now());
        feedbackMapper.updateById(patch);

        if (feedback.getUserId() != null) {
            messageService.sendSystemMessage(feedback.getUserId(), "意见反馈已处理",
                    "你的反馈已收到回复，感谢你的支持。");
        }
        log.info("[AdminFeedback] 回复反馈: id={}, admin={}", feedbackId, adminId);

        return assemble(Collections.singletonList(requireFeedback(feedbackId))).get(0);
    }

    /* ==================== 关闭反馈 ==================== */

    @Override
    public void closeFeedback(Long feedbackId, Long adminId) {
        Feedback feedback = requireFeedback(feedbackId);
        if (feedback.getStatus() != null && feedback.getStatus() == Feedback.STATUS_CLOSED) {
            throw new BusinessException(ResultCode.PARAM_ERROR, "该反馈已是关闭状态");
        }
        Feedback patch = new Feedback();
        patch.setId(feedbackId);
        patch.setStatus(Feedback.STATUS_CLOSED);
        patch.setHandlerId(adminId);
        patch.setHandleTime(LocalDateTime.now());
        feedbackMapper.updateById(patch);
        log.info("[AdminFeedback] 关闭反馈: id={}, admin={}", feedbackId, adminId);
    }

    /* ==================== 内部方法 ==================== */

    private Feedback requireFeedback(Long feedbackId) {
        Feedback feedback = feedbackMapper.selectById(feedbackId);
        if (feedback == null) {
            throw new BusinessException(ResultCode.NOT_FOUND, "反馈不存在");
        }
        return feedback;
    }

    /** VO 组装：用户昵称、处理人名称、图片 JSON 解析 */
    private List<AdminFeedbackVO> assemble(List<Feedback> feedbacks) {
        Set<Long> userIds = feedbacks.stream().map(Feedback::getUserId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Collections.emptyMap()
                : userMapper.selectBatchIds(userIds).stream()
                .collect(Collectors.toMap(User::getId, Function.identity(), (a, b) -> a));

        Set<Long> handlerIds = feedbacks.stream().map(Feedback::getHandlerId).filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, Admin> adminMap = handlerIds.isEmpty() ? Collections.emptyMap()
                : adminMapper.selectBatchIds(handlerIds).stream()
                .collect(Collectors.toMap(Admin::getId, Function.identity(), (a, b) -> a));

        List<AdminFeedbackVO> list = new ArrayList<>(feedbacks.size());
        for (Feedback f : feedbacks) {
            AdminFeedbackVO vo = new AdminFeedbackVO();
            vo.setId(f.getId());
            vo.setUserId(f.getUserId());
            User user = userMap.get(f.getUserId());
            vo.setNickname(user != null && StringUtils.hasText(user.getNickname())
                    ? user.getNickname() : "匿名用户");
            vo.setType(f.getType());
            vo.setTypeDesc(typeDesc(f.getType()));
            vo.setContent(f.getContent());
            vo.setImages(parseImages(f.getImages()));
            vo.setContact(f.getContact());
            vo.setStatus(f.getStatus());
            vo.setStatusDesc(statusDesc(f.getStatus()));
            vo.setReply(f.getReply());
            vo.setHandlerId(f.getHandlerId());
            Admin admin = adminMap.get(f.getHandlerId());
            if (admin != null) {
                vo.setHandlerName(StringUtils.hasText(admin.getRealName())
                        ? admin.getRealName() : admin.getUsername());
            }
            vo.setHandleTime(f.getHandleTime());
            vo.setCreateTime(f.getCreateTime());
            list.add(vo);
        }
        return list;
    }

    private String typeDesc(Integer type) {
        if (type == null) {
            return "其他";
        }
        switch (type) {
            case Feedback.TYPE_SUGGESTION: return "功能建议";
            case Feedback.TYPE_BUG: return "问题反馈";
            case Feedback.TYPE_COMPLAINT: return "投诉";
            default: return "其他";
        }
    }

    private String statusDesc(Integer status) {
        if (status == null) {
            return "待处理";
        }
        switch (status) {
            case Feedback.STATUS_HANDLED: return "已处理";
            case Feedback.STATUS_CLOSED: return "已关闭";
            default: return "待处理";
        }
    }

    private List<String> parseImages(String imagesJson) {
        if (!StringUtils.hasText(imagesJson)) {
            return Collections.emptyList();
        }
        try {
            return MAPPER.readValue(imagesJson,
                    MAPPER.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception e) {
            log.warn("[AdminFeedback] 图片解析失败: {}", imagesJson);
            return Collections.emptyList();
        }
    }
}
