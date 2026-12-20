package com.studyroom.service.order;

import com.studyroom.entity.vo.order.OrderUsageVO;

/**
 * 订单使用中服务（FR-UC-031 使用中页 / FR-UC-034 离场结算）
 *
 * @author studyroom
 */
public interface OrderUsageService {

    /**
     * 使用中/已完成订单的使用状态（FR-UC-031 使用中页数据源）
     * <p>含剩余时间、续时信息与结算结果。</p>
     */
    OrderUsageVO getUsage(Long userId, Long orderId);

    /**
     * 离场结束使用（FR-UC-034）：
     * 实际时长 = 签到→实际结束；按比例退还未使用差额至余额；
     * 座位转打扫中（供管理端保洁任务流转）。
     */
    OrderUsageVO end(Long userId, Long orderId);

    /**
     * 预约到期自动结算（FR-UC-034 定时兜底）
     * <p>已到预约结束时间仍处于「使用中」的订单自动结算：按预约结束时间计为实际结束，
     * 座位转打扫中，避免用户忘记点「结束使用」导致座位长期被占用。</p>
     *
     * @return true 表示本次实际完成结算（非进行中/未到期/已被结算返回 false）
     */
    boolean settleExpired(Long orderId);
}
