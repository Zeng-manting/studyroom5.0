package com.studyroom.entity.review;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 追评图片实体（review_follow_up_image 表）—— 最多 6 张
 */
@Data
@TableName("review_follow_up_image")
@ApiModel("追评图片")
public class ReviewFollowUpImage implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId
    @ApiModelProperty("主键")
    private Long id;

    @ApiModelProperty("追评ID")
    private Long followUpId;

    @ApiModelProperty("图片URL")
    private String imageUrl;

    @ApiModelProperty("排序")
    private Integer sort;
}
