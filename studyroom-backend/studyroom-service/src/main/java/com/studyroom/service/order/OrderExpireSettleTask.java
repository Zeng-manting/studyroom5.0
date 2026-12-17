package com.studyroom.service.order;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.studyroom.common.constants.CommonConstants;
import com.studyroom.entity.order.Orders;
import com.studyroom.mapper.order.OrderMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 订单定时兜底任务（FR-UC-025 / FR-UC-026 / FR-UC-034 / FR-SY-002）
 * <ul>
 *   <li>到期结算：每分钟扫描「使用中且已过预约结束时间」的订单，订单转已完成、座位转打扫中</li>
 *   <li>支付超时兜底：延迟队列依赖 Redis，重启可能丢任务，按创建时间补扫待支付订单</li>
 *   <li>未签到兜底：同上，按开始时间补扫「已预约超过 30 分钟仍未签到」的订单，判爽约</li>
 * </ul>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class OrderExpireSettleTask {

    private final OrderMapper orderMapper;
    private final OrderUsageService orderUsageService;
    private final OrderTimeoutTask orderTimeoutTask;

    @Scheduled(fixedDelay = 60_000, initialDelay = 20_000)
    public void autoSettleExpiredOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Orders> orders = orderMapper.selectList(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getStatus, Orders.STATUS_IN_USE)
                .le(Orders::getEndTime, now)
                .orderByAsc(Orders::getEndTime)
                .last("LIMIT 50"));
        if (orders.isEmpty()) {
            return;
        }
        int settled = 0;
        for (Orders order : orders) {
            try {
                if (orderUsageService.settleExpired(order.getId())) {
                    settled++;
                }
            } catch (Exception e) {
                // 单笔失败不影响其余订单，下一轮继续尝试
                log.warn("[OrderExpireSettleTask] 到期自动结算失败: orderNo={}, reason={}",
                        order.getOrderNo(), e.getMessage());
            }
        }
        log.info("[OrderExpireSettleTask] 本轮到期结算完成: 扫描={}, 成功={}", orders.size(), settled);
    }

    /** 延迟队列丢失时的兜底扫描：支付超时与未签到取消（判爽约不退款） */
    @Scheduled(fixedDelay = 60_000, initialDelay = 40_000)
    public void scanMissedTimeoutOrders() {
        LocalDateTime now = LocalDateTime.now();
        List<Orders> pendingPay = orderMapper.selectList(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getStatus, Orders.STATUS_PENDING_PAY)
                .le(Orders::getCreateTime, now.minusMinutes(CommonConstants.PAY_TIMEOUT_MINUTES))
                .orderByAsc(Orders::getCreateTime)
                .last("LIMIT 50"));
        for (Orders order : pendingPay) {
            try {
                orderTimeoutTask.handlePayTimeout(order.getId());
            } catch (Exception e) {
                log.warn("[OrderExpireSettleTask] 支付超时兜底失败: orderNo={}, reason={}",
                        order.getOrderNo(), e.getMessage());
            }
        }

        List<Orders> noShow = orderMapper.selectList(new LambdaQueryWrapper<Orders>()
                .eq(Orders::getStatus, Orders.STATUS_RESERVED)
                .le(Orders::getStartTime, now.minusMinutes(CommonConstants.NO_SHOW_CANCEL_MINUTES))
                .orderByAsc(Orders::getStartTime)
                .last("LIMIT 50"));
        for (Orders order : noShow) {
            try {
                orderTimeoutTask.handleNoShowCancel(order.getId());
            } catch (Exception e) {
                log.warn("[OrderExpireSettleTask] 未签到兜底失败: orderNo={}, reason={}",
                        order.getOrderNo(), e.getMessage());
            }
        }
        if (!pendingPay.isEmpty() || !noShow.isEmpty()) {
            log.info("[OrderExpireSettleTask] 兜底扫描: 支付超时={}, 未签到={}", pendingPay.size(), noShow.size());
        }
    }
}
