package com.studyroom.entity.review;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 评价追评实体（review_follow_up 表）
 * <p>每条评价仅可追评一次（uk_review），仅评价本人可提交。</p>
 */
@Data
@TableName("review_follow_up")
@ApiModel("评价追评")
public class ReviewFollowUp implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("评价ID")
    private Long reviewId;

    @ApiModelProperty("追评用户ID")
    private Long userId;

    @ApiModelProperty("追评内容 5-500 字")
    private String content;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
