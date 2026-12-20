package com.studyroom.entity.vo.order;

import io.swagger.annotations.ApiModel;
import io.swagger.annotations.ApiModelProperty;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 订单使用中 VO（FR-UC-031 使用中页 / FR-UC-034 结算结果）
 */
@Data
@ApiModel("订单使用状态")
public class OrderUsageVO {

    @ApiModelProperty("订单ID")
    private Long orderId;

    @ApiModelProperty("订单号")
    private String orderNo;

    @ApiModelProperty("订单状态：2进行中 3已完成")
    private Integer status;

    @ApiModelProperty("门店名称")
    private String storeName;

    @ApiModelProperty("门店地址")
    private String storeAddress;

    @ApiModelProperty("座位编号")
    private String seatNo;

    @ApiModelProperty("预约开始时间")
    private LocalDateTime startTime;

    @ApiModelProperty("预约结束时间")
    private LocalDateTime endTime;

    @ApiModelProperty("签到时间")
    private LocalDateTime signTime;

    @ApiModelProperty("剩余使用分钟数（结束订单后为0）")
    private Integer remainingMinutes;

    @ApiModelProperty("实际结束时间（FR-UC-034）")
    private LocalDateTime actualEndTime;

    @ApiModelProperty("实际使用分钟数（FR-UC-034）")
    private Integer actualDurationMinutes;

    @ApiModelProperty("提前离场退款金额（FR-UC-034 按实际时长退差额）")
    private BigDecimal refundAmount;

    @ApiModelProperty("已续时次数（FR-UC-055）")
    private Integer extendCount;

    @ApiModelProperty("是否可续时（FR-UC-055：进行中且时段未结束）")
    private Boolean extendable;
}
