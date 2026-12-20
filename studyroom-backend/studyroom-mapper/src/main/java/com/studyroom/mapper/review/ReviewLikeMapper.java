package com.studyroom.mapper.review;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.studyroom.entity.review.ReviewLike;
import org.apache.ibatis.annotations.Mapper;

/**
 * 评价点赞 Mapper
 */
@Mapper
public interface ReviewLikeMapper extends BaseMapper<ReviewLike> {
}
