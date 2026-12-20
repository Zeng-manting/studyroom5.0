package com.studyroom.entity.dto.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;

/**
 * 评价评论 DTO
 * <p>parentId 为空表示直接评论评价；不为空表示回复该评论（仅支持一级回复）。</p>
 */
@Data
@ApiModel("评价评论参数")
public class ReviewCommentDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "评论内容不能为空")
    @Size(max = 200, message = "评论内容最多200字")
    @ApiModelProperty("评论内容 1-200 字")
    private String content;

    @ApiModelProperty("被回复评论ID（回复他人时传）")
    private Long parentId;
}
