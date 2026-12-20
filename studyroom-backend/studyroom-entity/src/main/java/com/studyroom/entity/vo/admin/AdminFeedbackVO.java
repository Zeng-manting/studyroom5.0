package com.studyroom.entity.vo.admin;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 管理端意见反馈列表 VO —— FR-UC-052 管理侧
 */
@Data
@ApiModel("管理端-意见反馈项")
public class AdminFeedbackVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("反馈ID")
    private Long id;

    @ApiModelProperty("用户ID（匿名反馈为空）")
    private Long userId;

    @ApiModelProperty("用户昵称（无用户时为「匿名用户」）")
    private String nickname;

    @ApiModelProperty("类型：1功能建议 2问题反馈 3投诉 4其他")
    private Integer type;

    @ApiModelProperty("类型描述")
    private String typeDesc;

    @ApiModelProperty("反馈内容")
    private String content;

    @ApiModelProperty("反馈图片 URL 列表")
    private List<String> images;

    @ApiModelProperty("联系方式")
    private String contact;

    @ApiModelProperty("状态：0待处理 1已处理 2已关闭")
    private Integer status;

    @ApiModelProperty("状态描述")
    private String statusDesc;

    @ApiModelProperty("管理员回复")
    private String reply;

    @ApiModelProperty("处理人ID")
    private Long handlerId;

    @ApiModelProperty("处理人名称")
    private String handlerName;

    @ApiModelProperty("处理时间")
    private LocalDateTime handleTime;

    @ApiModelProperty("提交时间")
    private LocalDateTime createTime;
}
