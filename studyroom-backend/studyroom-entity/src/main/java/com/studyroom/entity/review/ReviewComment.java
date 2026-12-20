package com.studyroom.entity.review;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评价评论实体（review_comment 表）
 * <p>支持一级回复：parent_id 指向被回复的评论；内容 1-200 字。</p>
 */
@Data
@TableName("review_comment")
@ApiModel("评价评论")
public class ReviewComment implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("评价ID")
    private Long reviewId;

    @ApiModelProperty("评论用户ID")
    private Long userId;

    @ApiModelProperty("被回复评论ID（为空表示直接评论评价）")
    private Long parentId;

    @ApiModelProperty("评论内容 1-200 字")
    private String content;

    @TableLogic
    @TableField(select = false)
    private Integer deleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
