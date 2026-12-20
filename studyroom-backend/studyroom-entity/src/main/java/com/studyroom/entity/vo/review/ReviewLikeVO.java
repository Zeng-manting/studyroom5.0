package com.studyroom.entity.vo.review;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.io.Serializable;

/**
 * 评价点赞结果 VO
 */
@Data
@ApiModel("评价点赞结果")
public class ReviewLikeVO implements Serializable {

    private static final long serialVersionUID = 1L;

    @ApiModelProperty("当前用户是否已点赞")
    private Boolean liked;

    @ApiModelProperty("评价总点赞数")
    private Integer likeCount;
}
