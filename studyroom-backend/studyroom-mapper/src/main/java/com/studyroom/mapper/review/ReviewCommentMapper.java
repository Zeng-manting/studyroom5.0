package com.studyroom.mapper.review;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.studyroom.entity.review.ReviewComment;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评价评论 Mapper
 */
@Mapper
public interface ReviewCommentMapper extends BaseMapper<ReviewComment> {
}
