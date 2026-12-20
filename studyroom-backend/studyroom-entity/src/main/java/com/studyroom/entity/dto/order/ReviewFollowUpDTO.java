package com.studyroom.entity.dto.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import javax.validation.constraints.NotBlank;
import javax.validation.constraints.Size;
import java.io.Serializable;
import java.util.List;

/**
 * 评价追评 DTO
 * <p>文字 5-500 字，图片最多 6 张，每条评价仅可追评一次。</p>
 */
@Data
@ApiModel("追评提交参数")
public class ReviewFollowUpDTO implements Serializable {

    private static final long serialVersionUID = 1L;

    @NotBlank(message = "追评内容不能为空")
    @Size(min = 5, max = 500, message = "追评内容需5-500字")
    @ApiModelProperty("追评内容 5-500 字")
    private String content;

    @Size(max = 6, message = "图片最多6张")
    @ApiModelProperty("图片URL列表（先调 /file/upload），最多6张")
    private List<String> images;
}
