package com.studyroom.entity.dto.admin;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 管理端意见反馈回复 DTO —— FR-UC-052 管理侧
 *
 * <p>回复内容 2-500 字，与 feedback.reply VARCHAR(500) 对齐。</p>
 */
@Data
@ApiModel("意见反馈回复请求")
public class AdminFeedbackReplyDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "回复内容不能为空")
    @Size(min = 2, max = 500, message = "回复内容需 2-500 字")
    @ApiModelProperty(value = "回复内容（2-500 字）", required = true)
    private String content;
}
