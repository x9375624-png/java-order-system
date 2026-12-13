package com.paymentsystem.service;

import com.paymentsystem.dao.mysql.UserDAO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.Map;

public class UserService {
    private static final Logger logger = LoggerFactory.getLogger(UserService.class);
    private UserDAO userDAO = new UserDAO();

    /**
     * 用户注册
     */
    public long register(String username, String password, String role) {
        // 检查用户名是否存在
        Map<String, Object> existUser = userDAO.findByUsername(username);
        if (existUser != null) {
            logger.warn("注册失败，用户名已存在: {}", username);
            return -1; // 返回-1表示注册失败
        }
        // 调用 DAO 创建用户 (DAO 内部已经做了密码加密)
        return userDAO.create(username, password, role);
    }

    /**
     * 用户登录
     */
    public Map<String, Object> login(String username, String password) {
        // 调用 DAO 的登录方法 (DAO 内部已经做了密码校验)
        Map<String, Object> user = userDAO.login(username, password);
        if (user != null) {
            // 登录成功，为了安全，把密码从 Map 中移除再返回
            user.remove("password");
            logger.info("用户 {} 登录成功", username);
        }
        return user;
    }
}