package com.paymentsystem.dao.mysql;

import com.paymentsystem.dao.BaseDAO;
import com.paymentsystem.util.PasswordUtil;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 用户数据访问类
 * 实现用户表的CRUD操作
 */
public class UserDAO extends BaseDAO<Map<String, Object>> {
    private static final Logger logger = LoggerFactory.getLogger(UserDAO.class);

    /**
     * 创建用户
     * @param username 用户名
     * @param password 明文密码
     * @param role 角色（USER/ADMIN）
     * @return 创建的用户ID
     */
    public long create(String username, String password, String role) {
        String sql = "INSERT INTO users (username, password, role) VALUES (?, ?, ?)";

        // 密码加密
        String hashedPassword = PasswordUtil.hashPassword(password);

        long userId = executeInsertWithKey(sql, username, hashedPassword, role);
        logger.info("创建用户成功，用户ID：{}，用户名：{}", userId, username);
        return userId;
    }

    /**
     * 根据ID查询用户
     * @param userId 用户ID
     * @return 用户信息Map，包含user_id, username, password, role, created_at
     */
    public Map<String, Object> findById(long userId) {
        String sql = "SELECT user_id, username, password, role, created_at FROM users WHERE user_id = ?";

        return executeQueryOne(sql, rs -> {
            Map<String, Object> user = new HashMap<>();
            user.put("user_id", rs.getLong("user_id"));
            user.put("username", rs.getString("username"));
            user.put("password", rs.getString("password"));
            user.put("role", rs.getString("role"));
            user.put("created_at", rs.getTimestamp("created_at"));
            return user;
        }, userId);
    }

    /**
     * 根据用户名查询用户
     * @param username 用户名
     * @return 用户信息Map
     */
    public Map<String, Object> findByUsername(String username) {
        String sql = "SELECT user_id, username, password, role, created_at FROM users WHERE username = ?";

        return executeQueryOne(sql, rs -> {
            Map<String, Object> user = new HashMap<>();
            user.put("user_id", rs.getLong("user_id"));
            user.put("username", rs.getString("username"));
            user.put("password", rs.getString("password"));
            user.put("role", rs.getString("role"));
            user.put("created_at", rs.getTimestamp("created_at"));
            return user;
        }, username);
    }

    /**
     * 查询所有用户
     * @return 用户列表
     */
    public List<Map<String, Object>> findAll() {
        String sql = "SELECT user_id, username, password, role, created_at FROM users ORDER BY created_at DESC";

        return executeQueryList(sql, rs -> {
            Map<String, Object> user = new HashMap<>();
            user.put("user_id", rs.getLong("user_id"));
            user.put("username", rs.getString("username"));
            user.put("password", rs.getString("password"));
            user.put("role", rs.getString("role"));
            user.put("created_at", rs.getTimestamp("created_at"));
            return user;
        });
    }

    /**
     * 更新用户信息
     * @param userId 用户ID
     * @param username 新用户名
     * @param role 新角色
     * @return 更新的行数
     */
    public int update(long userId, String username, String role) {
        String sql = "UPDATE users SET username = ?, role = ? WHERE user_id = ?";

        int rows = executeUpdate(sql, username, role, userId);
        logger.info("更新用户信息，用户ID：{}，影响行数：{}", userId, rows);
        return rows;
    }

    /**
     * 更新用户密码
     * @param userId 用户ID
     * @param newPassword 新密码（明文）
     * @return 更新的行数
     */
    public int updatePassword(long userId, String newPassword) {
        String sql = "UPDATE users SET password = ? WHERE user_id = ?";

        // 密码加密
        String hashedPassword = PasswordUtil.hashPassword(newPassword);

        int rows = executeUpdate(sql, hashedPassword, userId);
        logger.info("更新用户密码，用户ID：{}，影响行数：{}", userId, rows);
        return rows;
    }

    /**
     * 删除用户
     * @param userId 用户ID
     * @return 删除的行数
     */
    public int delete(long userId) {
        String sql = "DELETE FROM users WHERE user_id = ?";

        int rows = executeUpdate(sql, userId);
        logger.info("删除用户，用户ID：{}，影响行数：{}", userId, rows);
        return rows;
    }

    /**
     * 用户登录验证
     * @param username 用户名
     * @param password 明文密码
     * @return 登录成功返回用户信息，失败返回null
     */
    public Map<String, Object> login(String username, String password) {
        Map<String, Object> user = findByUsername(username);

        if (user == null) {
            logger.warn("登录失败：用户不存在，用户名：{}", username);
            return null;
        }

        // 验证密码
        String hashedPassword = (String) user.get("password");
        if (!PasswordUtil.checkPassword(password, hashedPassword)) {
            logger.warn("登录失败：密码错误，用户名：{}", username);
            return null;
        }

        logger.info("用户登录成功，用户名：{}", username);
        return user;
    }

    /**
     * 统计用户总数
     * @return 用户数量
     */
    public long count() {
        String sql = "SELECT COUNT(*) AS cnt FROM users"; // 加上 AS cnt

        Map<String, Object> result = executeQueryOne(sql, rs -> {
            Map<String, Object> map = new HashMap<>();
            map.put("cnt", rs.getLong("cnt"));
            return map;
        });

        return result != null ? ((Number) result.get("cnt")).longValue() : 0;
    }
}