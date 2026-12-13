package com.paymentsystem.util;

import com.zaxxer.hikari.HikariConfig;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.Properties;

/**
 * MySQL数据库连接工具类
 * 使用HikariCP连接池管理数据库连接
 */
public class MySQLDBUtil {
    private static final Logger logger = LoggerFactory.getLogger(MySQLDBUtil.class);
    private static HikariDataSource dataSource;

    // 静态代码块初始化连接池
    static {
        try {
            // 加载配置文件
            Properties props = new Properties();
            InputStream inputStream = MySQLDBUtil.class.getClassLoader()
                    .getResourceAsStream("db.properties");

            if (inputStream == null) {
                throw new RuntimeException("找不到db.properties配置文件");
            }

            props.load(inputStream);
            inputStream.close();

            // 配置HikariCP
            HikariConfig config = new HikariConfig();
            config.setJdbcUrl(props.getProperty("mysql.url"));
            config.setUsername(props.getProperty("mysql.username"));
            config.setPassword(props.getProperty("mysql.password"));
            config.setDriverClassName(props.getProperty("mysql.driver"));

            // 连接池配置
            config.setMaximumPoolSize(
                    Integer.parseInt(props.getProperty("mysql.pool.maximumPoolSize", "10")));
            config.setMinimumIdle(
                    Integer.parseInt(props.getProperty("mysql.pool.minimumIdle", "5")));
            config.setConnectionTimeout(
                    Long.parseLong(props.getProperty("mysql.pool.connectionTimeout", "30000")));
            config.setIdleTimeout(
                    Long.parseLong(props.getProperty("mysql.pool.idleTimeout", "600000")));
            config.setMaxLifetime(
                    Long.parseLong(props.getProperty("mysql.pool.maxLifetime", "1800000")));

            // 初始化数据源
            dataSource = new HikariDataSource(config);
            logger.info("MySQL连接池初始化成功");

        } catch (IOException e) {
            logger.error("加载数据库配置文件失败", e);
            throw new RuntimeException("数据库配置加载失败", e);
        }
    }

    /**
     * 获取数据库连接
     * @return Connection对象
     * @throws SQLException 数据库连接异常
     */
    public static Connection getConnection() throws SQLException {
        return dataSource.getConnection();
    }

    /**
     * 关闭连接池
     */
    public static void close() {
        if (dataSource != null && !dataSource.isClosed()) {
            dataSource.close();
            logger.info("MySQL连接池已关闭");
        }
    }

    /**
     * 获取连接池信息（用于监控）
     */
    public static HikariDataSource getDataSource() {
        return dataSource;
    }
}