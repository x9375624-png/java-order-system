package com.paymentsystem.dao.mysql;

import com.paymentsystem.util.MySQLDBUtil;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * UserDAO单元测试类
 */
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class UserDAOTest {
    private static final Logger logger = LoggerFactory.getLogger(UserDAOTest.class);
    private static UserDAO userDAO;

    @BeforeAll
    static void setUp() {
        userDAO = new UserDAO();
        logger.info("UserDAOTest 测试开始");
    }

    @AfterAll
    static void tearDown() {
        logger.info("UserDAOTest 测试结束");
    }

    @Test
    @Order(1)
    @DisplayName("测试创建用户")
    void testCreate() {
        // 使用时间戳保证用户名唯一
        String username = "testuser_" + System.currentTimeMillis();
        long userId = userDAO.create(username, "password123", "USER");
        assertTrue(userId > 0, "创建用户应该返回有效的用户ID");
        logger.info("创建用户成功，ID：{}，用户名：{}", userId, username);
    }

    @Test
    @Order(2)
    @DisplayName("测试根据ID查询用户")
    void testFindById() {
        String username = "findbyid_user_" + System.currentTimeMillis();
        long userId = userDAO.create(username, "password123", "USER");

        Map<String, Object> user = userDAO.findById(userId);
        assertNotNull(user, "应该能查询到用户");
        assertEquals(username, user.get("username"));
        assertEquals("USER", user.get("role"));
        logger.info("根据ID查询用户成功：{}", user.get("username"));
    }

    @Test
    @Order(3)
    @DisplayName("测试根据用户名查询")
    void testFindByUsername() {
        String username = "unique_username_" + System.currentTimeMillis();
        userDAO.create(username, "password123", "USER");

        Map<String, Object> user = userDAO.findByUsername(username);
        assertNotNull(user, "应该能查询到用户");
        assertEquals(username, user.get("username"));
        logger.info("根据用户名查询成功：{}", user.get("username"));
    }

    @Test
    @Order(4)
    @DisplayName("测试查询所有用户")
    void testFindAll() {
        List<Map<String, Object>> users = userDAO.findAll();
        assertNotNull(users, "用户列表不应为null");
        assertTrue(users.size() > 0, "应该至少有一个用户");
        logger.info("查询所有用户成功，数量：{}", users.size());
    }

    @Test
    @Order(5)
    @DisplayName("测试更新用户信息")
    void testUpdate() {
        String originalUsername = "update_user_" + System.currentTimeMillis();
        long userId = userDAO.create(originalUsername, "password123", "USER");

        // 更新后的用户名也要加上时间戳，防止与历史数据冲突
        String newUsername = "updated_user_" + System.currentTimeMillis();
        int rows = userDAO.update(userId, newUsername, "ADMIN");
        assertEquals(1, rows, "应该更新一行");

        Map<String, Object> user = userDAO.findById(userId);
        assertEquals(newUsername, user.get("username"));
        assertEquals("ADMIN", user.get("role"));
        logger.info("更新用户信息成功：{}", user.get("username"));
    }

    @Test
    @Order(6)
    @DisplayName("测试更新密码")
    void testUpdatePassword() {
        String username = "pwd_user_" + System.currentTimeMillis();
        long userId = userDAO.create(username, "oldpassword", "USER");

        int rows = userDAO.updatePassword(userId, "newpassword");
        assertEquals(1, rows, "应该更新一行");

        // 使用新密码登录
        Map<String, Object> user = userDAO.login(username, "newpassword");
        assertNotNull(user, "使用新密码应该能登录成功");
        logger.info("更新密码成功");
    }

    @Test
    @Order(7)
    @DisplayName("测试删除用户")
    void testDelete() {
        String username = "delete_user_" + System.currentTimeMillis();
        long userId = userDAO.create(username, "password123", "USER");

        // 清理 profiles 表中可能存在的关联数据，防止外键约束拦截删除操作
        try (Connection conn = MySQLDBUtil.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("DELETE FROM profiles WHERE user_id = ?")) {
            pstmt.setLong(1, userId);
            pstmt.executeUpdate();
        } catch (Exception e) {
            logger.warn("清理 profiles 关联数据时出现异常（可忽略）: {}", e.getMessage());
        }

        // 执行删除用户操作
        int rows = userDAO.delete(userId);
        assertEquals(1, rows, "应该删除一行");

        Map<String, Object> user = userDAO.findById(userId);
        assertNull(user, "删除后应该查询不到用户");
        logger.info("删除用户成功");
    }

    @Test
    @Order(8)
    @DisplayName("测试用户登录")
    void testLogin() {
        String username = "login_user_" + System.currentTimeMillis();
        String password = "login_password";
        userDAO.create(username, password, "USER");

        // 正确密码登录
        Map<String, Object> user = userDAO.login(username, password);
        assertNotNull(user, "正确密码应该登录成功");
        assertEquals(username, user.get("username"));

        // 错误密码登录
        Map<String, Object> failedUser = userDAO.login(username, "wrong_password");
        assertNull(failedUser, "错误密码应该登录失败");

        logger.info("用户登录测试成功");
    }

    @Test
    @Order(9)
    @DisplayName("测试统计用户数")
    void testCount() {
        long count = userDAO.count();
        assertTrue(count >= 0, "用户数量应该大于等于0");
        logger.info("当前用户总数：{}", count);
    }
}