package com.paymentsystem.dao.mysql;

import com.paymentsystem.dao.BaseDAO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 订单数据访问类
 * 演示 JDBC 手动事务管理
 */
public class OrderDAO extends BaseDAO<Map<String, Object>> {
    private static final Logger logger = LoggerFactory.getLogger(OrderDAO.class);

    /**
     * 在同一事务内占用商品，并按商品表中的价格创建待支付订单。
     */
    public boolean createOrderWithTransaction(long userId, long itemId) {
        String reserveItem = "UPDATE items SET status = 'RESERVED' WHERE item_id = ? AND status = 'AVAILABLE'";
        String insertOrder = """
                INSERT INTO orders (order_id, user_id, item_id, amount, status)
                SELECT ?, ?, item_id, price, 'PENDING' FROM items WHERE item_id = ?
                """;
        boolean committed = false;

        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement reserve = conn.prepareStatement(reserveItem)) {
                    reserve.setLong(1, itemId);
                    if (reserve.executeUpdate() != 1) {
                        conn.rollback();
                        return false;
                    }
                }

                try (PreparedStatement insert = conn.prepareStatement(insertOrder)) {
                    insert.setString(1, "ORD-" + UUID.randomUUID());
                    insert.setLong(2, userId);
                    insert.setLong(3, itemId);
                    if (insert.executeUpdate() != 1) {
                        throw new SQLException("未能写入订单");
                    }
                }

                conn.commit();
                committed = true;
            } catch (SQLException failure) {
                try {
                    conn.rollback();
                } catch (SQLException rollbackFailure) {
                    failure.addSuppressed(rollbackFailure);
                }
                throw failure;
            }
        } catch (SQLException failure) {
            logger.error("下单事务或连接清理失败，商品 ID：{}", itemId, failure);
        }
        return committed;
    }

    /**
     * 兼容旧调用方。订单金额统一取商品表中的价格。
     */
    @Deprecated
    public boolean createOrderWithTransaction(long userId, long itemId, BigDecimal ignoredAmount) {
        return createOrderWithTransaction(userId, itemId);
    }

    /**
     * 按状态/时间条件查询订单列表 (对应功能清单：订单查询)
     * @param userId 用户ID
     * @param status 订单状态 (传 null 或 "全部" 表示不限制)
     * @return 订单记录列表
     */
    public List<Map<String, Object>> findOrdersByCondition(long userId, String status) {
        StringBuilder sql = new StringBuilder("SELECT order_id, item_id, amount, status, created_at FROM orders WHERE user_id = ?");
        List<Object> params = new java.util.ArrayList<>();
        params.add(userId);

        if (status != null && !status.trim().isEmpty() && !status.equals("全部")) {
            sql.append(" AND status = ?");
            params.add(status.trim());
        }

        sql.append(" ORDER BY created_at DESC");

        return executeQueryList(sql.toString(), rs -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("order_id", rs.getString("order_id"));
            map.put("item_id", rs.getLong("item_id"));
            map.put("amount", rs.getBigDecimal("amount"));
            map.put("status", rs.getString("status"));
            map.put("created_at", rs.getTimestamp("created_at"));
            return map;
        }, params.toArray());
    }

}
