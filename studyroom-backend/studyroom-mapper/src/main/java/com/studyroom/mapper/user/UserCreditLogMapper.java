package com.studyroom.mapper.user;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.studyroom.entity.user.UserCreditLog;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.time.LocalDateTime;

/**
 * 信用变更流水 Mapper（FR-UC-053/054）
 *
 * @author studyroom
 */
@Mapper
public interface UserCreditLogMapper extends BaseMapper<UserCreditLog> {

    /**
     * 统计用户在滚动周期内的有效爽约次数（FR-UC-053/054）
     * <p>已作废（申诉通过 / 管理员恢复信用）的爽约流水不计入。</p>
     *
     * @param userId 用户ID
     * @param since  周期起点（now - 30 天）
     * @return 周期内爽约次数
     */
    @Select("SELECT COUNT(*) FROM user_credit_log " +
            "WHERE user_id = #{userId} AND type = 1 AND create_time >= #{since} " +
            "AND (voided IS NULL OR voided = 0)")
    int countNoShowSince(@Param("userId") Long userId, @Param("since") LocalDateTime since);

    /**
     * 统计订单的有效爽约流水数（FR-AD-011 撤销爽约前判重：有爽约流水才允许恢复）
     */
    @Select("SELECT COUNT(*) FROM user_credit_log WHERE order_id = #{orderId} AND type = 1 " +
            "AND (voided IS NULL OR voided = 0)")
    int countNoShowByOrderId(@Param("orderId") Long orderId);

    /**
     * 统计订单的申诉恢复流水数（FR-AD-011 幂等：已恢复过则跳过，防重复回加信用分）
     */
    @Select("SELECT COUNT(*) FROM user_credit_log WHERE order_id = #{orderId} AND type = 2 " +
            "AND reason LIKE '申诉通过%'")
    int countAppealRestoreByOrderId(@Param("orderId") Long orderId);

    /**
     * 作废用户全部有效爽约流水（管理端恢复信用时调用）
     *
     * @return 受影响行数
     */
    @Update("UPDATE user_credit_log SET voided = 1 " +
            "WHERE user_id = #{userId} AND type = 1 AND (voided IS NULL OR voided = 0)")
    int voidNoShowLogs(@Param("userId") Long userId);

    /**
     * 作废指定订单的爽约流水（申诉通过时调用）
     *
     * @return 受影响行数
     */
    @Update("UPDATE user_credit_log SET voided = 1 " +
            "WHERE order_id = #{orderId} AND type = 1 AND (voided IS NULL OR voided = 0)")
    int voidNoShowLogByOrder(@Param("orderId") Long orderId);
}
