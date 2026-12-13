package com.paymentsystem.util;

import org.mindrot.jbcrypt.BCrypt;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 密码加密工具类
 * 使用BCrypt算法进行密码加密和验证
 */
public class PasswordUtil {
    private static final Logger logger = LoggerFactory.getLogger(PasswordUtil.class);

    // BCrypt加密强度（默认10）
    private static final int BCRYPT_ROUNDS = 10;

    /**
     * 对明文密码进行BCrypt加密
     * @param plainPassword 明文密码
     * @return 加密后的密码哈希
     */
    public static String hashPassword(String plainPassword) {
        if (plainPassword == null || plainPassword.trim().isEmpty()) {
            throw new IllegalArgumentException("密码不能为空");
        }

        String hashedPassword = BCrypt.hashpw(plainPassword, BCrypt.gensalt(BCRYPT_ROUNDS));
        logger.debug("密码加密成功");
        return hashedPassword;
    }

    /**
     * 验证明文密码是否与加密后的密码匹配
     * @param plainPassword 明文密码
     * @param hashedPassword 加密后的密码哈希
     * @return 匹配返回true，否则返回false
     */
    public static boolean checkPassword(String plainPassword, String hashedPassword) {
        if (plainPassword == null || hashedPassword == null) {
            return false;
        }

        try {
            return BCrypt.checkpw(plainPassword, hashedPassword);
        } catch (Exception e) {
            logger.error("密码验证失败", e);
            return false;
        }
    }
}