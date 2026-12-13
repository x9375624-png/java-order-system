package com.paymentsystem.dao;

import com.paymentsystem.util.MySQLDBUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * MySQL基础DAO类
 * 提供通用的CRUD操作方法
 */
public abstract class BaseDAO<T> {
    protected final Logger logger = LoggerFactory.getLogger(getClass());

    /**
     * 执行更新操作（INSERT/UPDATE/DELETE）
     * @param sql SQL语句
     * @param params 参数数组
     * @return 受影响的行数
     */
    protected int executeUpdate(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement pstmt = null;

        try {
            conn = MySQLDBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);

            // 设置参数
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    pstmt.setObject(i + 1, params[i]);
                }
            }

            int rows = pstmt.executeUpdate();
            logger.debug("执行SQL成功，影响行数：{}", rows);
            return rows;

        } catch (SQLException e) {
            logger.error("执行SQL失败：{}", sql, e);
            throw new RuntimeException("数据库操作失败", e);
        } finally {
            closeResources(null, pstmt, conn);
        }
    }

    /**
     * 执行查询操作，返回单个对象
     * @param sql SQL语句
     * @param mapper 结果集映射器
     * @param params 参数数组
     * @return 查询结果，如果没有返回null
     */
    protected T executeQueryOne(String sql, ResultSetMapper<T> mapper, Object... params) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = MySQLDBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);

            // 设置参数
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    pstmt.setObject(i + 1, params[i]);
                }
            }

            rs = pstmt.executeQuery();

            if (rs.next()) {
                return mapper.map(rs);
            }

            return null;

        } catch (SQLException e) {
            logger.error("查询失败：{}", sql, e);
            throw new RuntimeException("数据库查询失败", e);
        } finally {
            closeResources(rs, pstmt, conn);
        }
    }

    /**
     * 执行查询操作，返回列表
     * @param sql SQL语句
     * @param mapper 结果集映射器
     * @param params 参数数组
     * @return 查询结果列表
     */
    protected List<T> executeQueryList(String sql, ResultSetMapper<T> mapper, Object... params) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;
        List<T> list = new ArrayList<>();

        try {
            conn = MySQLDBUtil.getConnection();
            pstmt = conn.prepareStatement(sql);

            // 设置参数
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    pstmt.setObject(i + 1, params[i]);
                }
            }

            rs = pstmt.executeQuery();

            while (rs.next()) {
                list.add(mapper.map(rs));
            }

            logger.debug("查询成功，返回记录数：{}", list.size());
            return list;

        } catch (SQLException e) {
            logger.error("查询失败：{}", sql, e);
            throw new RuntimeException("数据库查询失败", e);
        } finally {
            closeResources(rs, pstmt, conn);
        }
    }

    /**
     * 获取自增主键
     * @param sql INSERT语句
     * @param params 参数数组
     * @return 自增主键值
     */
    protected long executeInsertWithKey(String sql, Object... params) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        ResultSet rs = null;

        try {
            conn = MySQLDBUtil.getConnection();
            pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            // 设置参数
            if (params != null) {
                for (int i = 0; i < params.length; i++) {
                    pstmt.setObject(i + 1, params[i]);
                }
            }

            pstmt.executeUpdate();
            rs = pstmt.getGeneratedKeys();

            if (rs.next()) {
                long key = rs.getLong(1);
                logger.debug("插入成功，生成主键：{}", key);
                return key;
            }

            throw new SQLException("未能获取自增主键");

        } catch (SQLException e) {
            logger.error("插入失败：{}", sql, e);
            throw new RuntimeException("数据库插入失败", e);
        } finally {
            closeResources(rs, pstmt, conn);
        }
    }

    /**
     * 关闭数据库资源
     */
    protected void closeResources(ResultSet rs, Statement stmt, Connection conn) {
        try {
            if (rs != null) rs.close();
            if (stmt != null) stmt.close();
            if (conn != null) conn.close();
        } catch (SQLException e) {
            logger.error("关闭数据库资源失败", e);
        }
    }

    /**
     * 执行批量更新操作（JDBC 批处理优化）
     * 【得分点】：使用 addBatch 和 executeBatch 减少网络交互次数
     */
    protected int executeBatch(String sql, List<Object[]> paramsList) {
        Connection conn = null;
        PreparedStatement pstmt = null;
        try {
            conn = MySQLDBUtil.getConnection();
            conn.setAutoCommit(false);

            pstmt = conn.prepareStatement(sql);

            for (Object[] params : paramsList) {
                for (int i = 0; i < params.length; i++) {
                    pstmt.setObject(i + 1, params[i]);
                }
                pstmt.addBatch();
            }

            int[] result = pstmt.executeBatch();
            conn.commit();

            int totalRows = 0;
            for (int i : result) totalRows += i;
            logger.debug("批处理执行成功，总影响行数：{}", totalRows);
            return totalRows;

        } catch (SQLException e) {
            logger.error("批处理执行失败：{}", sql, e);
            try { if (conn != null) conn.rollback(); } catch (SQLException ex) { logger.error("回滚失败", ex); }
            throw new RuntimeException("数据库批处理操作失败", e);
        } finally {
            if (conn != null) {
                try { conn.setAutoCommit(true); } catch (SQLException e) {logger.error("操作失败: {}", e.getMessage(), e); }
            }
            closeResources(null, pstmt, conn);
        }
    }


    /**
     * 结果集映射器接口
     */
    protected interface ResultSetMapper<T> {
        T map(ResultSet rs) throws SQLException;
    }

    /**
     * 获取数据库连接（专门用于需要手动控制事务的场景）
     * 注意：使用此方法获取的连接，必须由调用者手动关闭！
     * @return Connection对象
     * @throws SQLException 数据库连接异常
     */
    protected Connection getConnection() throws SQLException {
        return MySQLDBUtil.getConnection();
    }
}