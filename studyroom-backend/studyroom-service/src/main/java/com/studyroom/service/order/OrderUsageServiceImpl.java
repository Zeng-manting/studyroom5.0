package com.studyroom.service.order;

import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.studyroom.common.constants.CommonConstants;
import com.studyroom.common.exception.BusinessException;
import com.studyroom.common.utils.IdGenerator;
import com.studyroom.entity.order.OrderRefund;
import com.studyroom.entity.order.Orders;
import com.studyroom.entity.store.Seat;
import com.studyroom.entity.store.Store;
import com.studyroom.entity.vo.order.OrderUsageVO;
import com.studyroom.mapper.order.OrderMapper;
import com.studyroom.mapper.order.OrderRefundMapper;
import com.studyroom.mapper.store.SeatMapper;
import com.studyroom.mapper.store.StoreMapper;
import com.studyroom.service.message.MessageService;
import com.studyroom.service.user.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * 订单使用中服务实现（FR-UC-031 / FR-UC-034）
 *
 * <p>所有状态流转均 CAS（WHERE 期望状态），天然幂等：
 * 重复点击结束、与到期自动结算任务并发均安全。</p>
 *
 * @author studyroom
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderUsageServiceImpl implements OrderUsageService {

    private final OrderMapper orderMapper;
    private final OrderRefundMapper orderRefundMapper;
    private final SeatMapper seatMapper;
    private final StoreMapper storeMapper;
    private final WalletService walletService;
    private final MessageService messageService;
    private final EmailService emailService;

    /* ==================== FR-UC-031：使用中页数据 ==================== */

    @Override
    public OrderUsageVO getUsage(Long userId, Long orderId) {
        Orders order = requireOwnedOrder(userId, orderId);
        if (order.getStatus() != Orders.STATUS_IN_USE && order.getStatus() != Orders.STATUS_FINISHED) {
            throw new BusinessException("订单不在使用中/已完成状态，无法查看使用详情");
        }
        return buildUsageVO(order);
    }

    /* ==================== FR-UC-034：离场结束使用 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrderUsageVO end(Long userId, Long orderId) {
        Orders order = requireOwnedOrder(userId, orderId);
        if (order.getStatus() != Orders.STATUS_IN_USE) {
            throw new BusinessException("订单不在进行中，无法结束");
        }
        return settle(order, LocalDateTime.now(), false, "用户提前离场");
    }

    /* ==================== FR-SY-002：预约到期自动结算 ==================== */

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean settleExpired(Long orderId) {
        Orders order = orderMapper.selectById(orderId);
        if (order == null || order.getStatus() != Orders.STATUS_IN_USE
                || order.getEndTime() == null || order.getEndTime().isAfter(LocalDateTime.now())) {
            return false;
        }
        // 以预约结束时间为实际结束时间结算（到期结算无未使用时长，不产生退款）
        settle(order, order.getEndTime(), true, "预约到期自动结算");
        log.info("[OrderUsageService] FR-UC-034 预约到期自动结算完成: orderNo={}", order.getOrderNo());
        return true;
    }

    /* ==================== 结算核心 ==================== */

    /**
     * 结算订单（FR-UC-034）
     * <ul>
     *   <li>实际时长 = 签到→实际结束（封顶预约时长，不产生额外费用）</li>
     *   <li>提前离场善意退款：用户主动结束、距结束 ≥2 小时且剩余超半 → 退未使用金额 30%</li>
     *   <li>订单 CAS 2→3 已完成；座位 1使用中 → 3打扫中</li>
     * </ul>
     */
    private OrderUsageVO settle(Orders order, LocalDateTime actualEnd, boolean autoEnd, String scene) {
        long bookedMinutes = Duration.between(order.getStartTime(), order.getEndTime()).toMinutes();
        long usedMinutes = order.getSignTime() == null ? 0
                : Duration.between(order.getSignTime(), actualEnd).toMinutes();
        if (usedMinutes < 0) {
            usedMinutes = 0;
        }
        if (usedMinutes > bookedMinutes) {
            // 预付制：超出预约时长不额外扣费（续时能力属 FR-UC-055 模块8）
            usedMinutes = bookedMinutes;
        }
        int actualDuration = (int) usedMinutes;

        // 提前离场善意退款（FR-UC-034）：仅用户主动结束、距原定结束 ≥2 小时
        // 且剩余时长超过预约时长一半时，退还「未使用金额」的 30%；其余场景不退
        BigDecimal refund = BigDecimal.ZERO;
        long unusedMinutes = bookedMinutes - actualDuration;
        long remainingMinutes = Duration.between(actualEnd, order.getEndTime()).toMinutes();
        boolean goodwill = !autoEnd
                && unusedMinutes > 0
                && remainingMinutes >= CommonConstants.EARLY_LEAVE_MIN_REMAINING_MINUTES
                && remainingMinutes * 2 > bookedMinutes
                && order.getPayAmount().compareTo(BigDecimal.ZERO) > 0;
        if (goodwill) {
            BigDecimal unusedAmount = order.getPayAmount()
                    .multiply(BigDecimal.valueOf(unusedMinutes))
                    .divide(BigDecimal.valueOf(bookedMinutes), 2, RoundingMode.HALF_UP);
            refund = unusedAmount.multiply(CommonConstants.EARLY_LEAVE_REFUND_RATE)
                    .setScale(2, RoundingMode.HALF_UP);
        }

        // CAS：订单 2→3 已完成（幂等），同步写回退款金额（无差额为 0）
        boolean hasRefund = refund.compareTo(BigDecimal.ZERO) > 0;
        String refundReason = hasRefund
                ? scene + "，实际使用" + actualDuration + "分钟，提前2小时以上且剩余超半，退未使用金额30%"
                : null;
        int rows = orderMapper.update(null, new LambdaUpdateWrapper<Orders>()
                .eq(Orders::getId, order.getId())
                .eq(Orders::getStatus, Orders.STATUS_IN_USE)
                .set(Orders::getStatus, Orders.STATUS_FINISHED)
                .set(Orders::getActualEndTime, actualEnd)
                .set(Orders::getActualDurationMinutes, actualDuration)
                .set(Orders::getRefundAmount, refund)
                .set(Orders::getRefundTime, hasRefund ? LocalDateTime.now() : null)
                .set(Orders::getRefundReason, refundReason));
        if (rows == 0) {
            throw new BusinessException("结算失败，订单状态已变更，请刷新重试");
        }

        // 退款：回充余额 + order_refund 留痕（FR-UC-034）
        if (refund.compareTo(BigDecimal.ZERO) > 0) {
            walletService.refundToBalance(order.getUserId(), refund, order.getId(),
                    "提前离场退差额 " + order.getOrderNo());
            OrderRefund refundRecord = new OrderRefund();
            refundRecord.setId(IdGenerator.nextId());
            refundRecord.setOrderId(order.getId());
            refundRecord.setRefundAmount(refund);
            refundRecord.setRefundType(OrderRefund.TYPE_EARLY_LEAVE);
            // 退款比例 = 退款金额 / 实付金额
            refundRecord.setRatio(refund.divide(order.getPayAmount(), 2, RoundingMode.HALF_UP));
            refundRecord.setRefundReason(refundReason);
            refundRecord.setStatus(1);
            refundRecord.setRefundTime(LocalDateTime.now());
            orderRefundMapper.insert(refundRecord);
        }

        // 座位 1使用中 → 3打扫中（FR-UC-034；CAS 未命中时兜底强置，避免座位滞留使用中）
        if (seatMapper.casUpdateStatus(order.getSeatId(), 1, 3) == 0) {
            seatMapper.update(null, new LambdaUpdateWrapper<Seat>()
                    .eq(Seat::getId, order.getSeatId())
                    .set(Seat::getStatus, 3));
            log.warn("[OrderUsageService] 座位 CAS(1→3) 未命中，已兜底置打扫中: seatId={}", order.getSeatId());
        }

        // FR-UC-045 消息推送（离场结算结果；有退款时附 FR-UC-046 邮件兜底）
        messageService.sendOrderMessage(order.getUserId(),
                autoEnd ? scene : "使用结束",
                "订单 " + order.getOrderNo() + " 已结算：实际使用 " + actualDuration + " 分钟"
                        + (refund.compareTo(BigDecimal.ZERO) > 0
                        ? "，按提前离场善意条款退还 ¥" + refund + " 已退回账户余额。" : "。"),
                order.getId());
        if (refund.compareTo(BigDecimal.ZERO) > 0) {
            emailService.sendRefundNotify(order.getUserId(), order.getOrderNo(), refund,
                    scene + "提前离场善意退款");
        }

        log.info("[OrderUsageService] FR-UC-034 结算完成: orderNo={}, used={}min, refund={}, autoEnd={}",
                order.getOrderNo(), actualDuration, refund, autoEnd);
        return buildUsageVO(orderMapper.selectById(order.getId()));
    }

    /* ==================== 私有辅助 ==================== */

    private Orders requireOwnedOrder(Long userId, Long orderId) {
        Orders order = orderMapper.selectById(orderId);
        if (order == null || !order.getUserId().equals(userId)) {
            throw new BusinessException("订单不存在");
        }
        return order;
    }

    private OrderUsageVO buildUsageVO(Orders order) {
        OrderUsageVO vo = new OrderUsageVO();
        vo.setOrderId(order.getId());
        vo.setOrderNo(order.getOrderNo());
        vo.setStatus(order.getStatus());
        vo.setStartTime(order.getStartTime());
        vo.setEndTime(order.getEndTime());
        vo.setSignTime(order.getSignTime());

        Store store = storeMapper.selectById(order.getStoreId());
        vo.setStoreName(store != null ? store.getName() : null);
        vo.setStoreAddress(store != null ? store.getAddress() : null);
        Seat seat = seatMapper.selectById(order.getSeatId());
        vo.setSeatNo(seat != null ? seat.getSeatNo() : null);

        LocalDateTime now = LocalDateTime.now();
        vo.setExtendCount(order.getExtendCount());
        if (order.getStatus() == Orders.STATUS_IN_USE) {
            // FR-UC-055 续时信息：时段未走完可续时
            vo.setExtendable(now.isBefore(order.getEndTime()));
            long remaining = Duration.between(now, order.getEndTime()).toMinutes();
            vo.setRemainingMinutes((int) Math.max(remaining, 0));
        } else {
            // 已完成：展示结算结果（FR-UC-034）
            vo.setRemainingMinutes(0);
            vo.setExtendable(false);
            vo.setActualEndTime(order.getActualEndTime());
            vo.setActualDurationMinutes(order.getActualDurationMinutes());
            vo.setRefundAmount(order.getRefundAmount() != null
                    ? order.getRefundAmount() : BigDecimal.ZERO);
        }
        return vo;
    }
}
