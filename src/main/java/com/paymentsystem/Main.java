package com.paymentsystem;

import com.paymentsystem.dao.mongo.CommentDAO;
import com.paymentsystem.dao.mongo.DetailDAO;
import com.paymentsystem.dao.mongo.LogDAO;
import com.paymentsystem.dao.mysql.CategoryDAO;
import com.paymentsystem.dao.mysql.ItemDAO;
import com.paymentsystem.dao.mysql.OrderDAO;
import com.paymentsystem.service.StatisticsService;
import com.paymentsystem.service.UserService;
import com.paymentsystem.util.MongoDBUtil;
import com.paymentsystem.util.MySQLDBUtil;
import org.bson.Document;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class Main {
    public static void main(String[] args) {
        System.out.println("=== 支付系统 Day3 & Day4 综合测试开始 ===\n");

        // 1. 测试用户注册与登录 (Service层)
        UserService userService = new UserService();
        long newUserId = userService.register("day3_user", "password123", "USER");
        System.out.println("注册结果，新用户ID: " + newUserId);

        Map<String, Object> loginUser = userService.login("day3_user", "password123");
        System.out.println("登录结果: " + (loginUser != null ? "成功，用户信息:" + loginUser : "失败"));

        if (loginUser != null) {
            long currentUserId = ((Number) loginUser.get("user_id")).longValue();

            // 2. 测试分类与核心业务 (DAO层)
            CategoryDAO categoryDAO = new CategoryDAO();
            long catId = categoryDAO.create("电子产品", null);

            ItemDAO itemDAO = new ItemDAO();
            long itemId = itemDAO.create("高性能服务器", catId, new BigDecimal("9999.99"));

            // 3. 测试 MongoDB 详情插入
            DetailDAO detailDAO = new DetailDAO();
            detailDAO.insertItemDetail(itemId, "这是一台支持高并发支付路由的服务器");

            // 4. 测试 订单事务
            OrderDAO orderDAO = new OrderDAO();
            boolean orderSuccess = orderDAO.createOrderWithTransaction(currentUserId, itemId);
            System.out.println("事务创建订单结果: " + orderSuccess);


            // ================= Day 4 新增测试代码 =================
            System.out.println("\n--- Day 4 上午：行为日志与评论互动测试 ---");

            // 4.1 测试 LogDAO (体现 MongoDB 嵌套文档)
            LogDAO logDAO = new LogDAO();
            logDAO.logAction(currentUserId, itemId, "VIEW", 120, "WEB", "192.168.1.100");
            logDAO.logAction(currentUserId, itemId, "CLICK", 5, "MOBILE", "192.168.1.101");
            System.out.println("✅ 行为日志记录完成 (包含嵌套文档 client_info)");

            // 4.2 测试 CommentDAO (体现 MongoDB 数组)
            CommentDAO commentDAO = new CommentDAO();
            commentDAO.addComment(currentUserId, itemId, "性能太棒了，支付秒到！", 5, Arrays.asList("好评", "性能强"));
            commentDAO.addComment(currentUserId, itemId, "价格稍微有点贵", 4, Arrays.asList("中评", "价格高"));
            System.out.println("✅ 商品评论发布完成 (包含数组 tags)");


            System.out.println("\n--- Day 4 下午：MongoDB 聚合管道统计测试 ---");

            // 4.3 测试 StatisticsService (聚合管道核心考点)
            StatisticsService statsService = new StatisticsService();

            // 统计商品评分
            Document ratingStats = statsService.getItemRatingStats(itemId);
            if (ratingStats != null) {
                System.out.println("✅ 商品 " + itemId + " 平均评分: " + ratingStats.get("avg_rating")
                        + ", 总评论数: " + ratingStats.get("comment_count"));
            } else {
                System.out.println("⚠️ 商品 " + itemId + " 暂无评论统计");
            }

            // 统计用户行为分布
            List<Document> actionStats = statsService.getUserActionStats(currentUserId);
            System.out.println("✅ 用户 " + currentUserId + " 行为分布统计: " + actionStats);

            // ================= Day 5 测试：推荐与跨库联查 =================
            System.out.println("\n--- Day 5 上午：个性化推荐测试 ---");
            com.paymentsystem.service.RecommendService recommendService = new com.paymentsystem.service.RecommendService();

            // 测试当前用户的个性化推荐 (Top 2)
            List<org.bson.Document> myRecommend = recommendService.getTopInterestedItems(currentUserId, 2);
            System.out.println("✅ 用户 " + currentUserId + " 的个性化推荐商品 (按停留时长): " + myRecommend);

            // 测试全局热门推荐 (Top 3)
            List<org.bson.Document> globalHot = recommendService.getGlobalHotItems(3);
            System.out.println("✅ 全局热门商品推荐 (按浏览次数): " + globalHot);


            System.out.println("\n--- Day 5 下午：跨数据库联查测试 ---");
            com.paymentsystem.service.BusinessService businessService = new com.paymentsystem.service.BusinessService();

            // 查询本次新建商品的 MySQL 与 MongoDB 记录。

            com.paymentsystem.dto.ItemDetailDTO fullDetail = businessService.getItemFullDetail(itemId);
            if (fullDetail != null) {
                System.out.println("✅ 跨库联查成功！商品完整 DTO 信息如下：");
                System.out.println(fullDetail.toString());
            } else {
                System.out.println("❌ 跨库联查失败，商品不存在。");
            }

            // ================= Day 6 测试：数据统计与报表 =================
            System.out.println("\n--- Day 6 上午：MongoDB 聚合统计（用户报告+操作审计） ---");

            // 测试用户行为报告
            com.paymentsystem.dto.ReportDTO userReport = statsService.generateUserReport(currentUserId);
            System.out.println("✅ 用户行为报告: " + userReport);

            // 测试系统日志审计
            com.paymentsystem.dao.mongo.SystemLogDAO systemLogDAO = new com.paymentsystem.dao.mongo.SystemLogDAO();
            // 先插入几条测试日志
            systemLogDAO.logSystemAction(currentUserId, "LOGIN", "INFO", "登录成功", "192.168.1.100", "POST /api/login");
            systemLogDAO.logSystemAction(currentUserId, "ERROR", "ERROR", "数据库连接超时", "192.168.1.100", "GET /api/data");
            systemLogDAO.logSystemAction(currentUserId, "LOGIN", "WARN", "密码错误3次", "192.168.1.101", "POST /api/login");

            org.bson.Document auditResult = statsService.auditSystemLogs();
            System.out.println("✅ 系统日志审计结果: " + auditResult);


            System.out.println("\n--- Day 6 下午：MySQL 存储过程调用（月度报表） ---");

            // 测试调用 MySQL 存储过程
            // 注意：这里查询的是 2026年7月 的报表（根据你当前的系统时间调整）
            com.paymentsystem.dto.ReportDTO monthlyReport = statsService.getMonthlyReport(2026, 7);
            System.out.println("✅ 月度报表: " + monthlyReport);

            // ================= Day 7 测试：JDBC 批处理优化 =================
            System.out.println("\n--- Day 7：JDBC 批处理测试 ---");
            com.paymentsystem.dao.mysql.ItemDAO batchItemDAO = new com.paymentsystem.dao.mysql.ItemDAO();
            int batchCount = batchItemDAO.batchInsertItems(100, catId);
            System.out.println("✅ JDBC 批处理完成，成功插入 " + batchCount + " 条商品数据！");


            // ================= Day 7：性能优化测试 =================
            System.out.println("\n--- Day 7：性能优化与批处理测试 ---");

            // 1.批处理性能测试
            System.out.println("\n[1] JDBC 批处理性能测试");
            long startTime = System.currentTimeMillis();
            // 【修复点】：把 int 去掉，或者换个名字比如 batchCount1000
            int batchCount1000 = batchItemDAO.batchInsertItems(1000, catId);
            long endTime = System.currentTimeMillis();
            System.out.println("✅ 批处理插入 1000 条商品耗时: " + (endTime - startTime) + "ms");
            System.out.println("✅ 实际插入: " + batchCount1000 + " 条");

            // 2.单条插入对比测试
            System.out.println("\n[2] 单条插入性能对比");
            startTime = System.currentTimeMillis();
            for (int i = 0; i < 100; i++) {
                itemDAO.create("单条测试商品_" + i, catId, new BigDecimal("99.90"));
            }
            endTime = System.currentTimeMillis();
            System.out.println("✅ 单条插入 100 条耗时: " + (endTime - startTime) + "ms");
            System.out.println("✅ 平均每条耗时: " + (endTime - startTime) / 100.0 + "ms");

            // 3.MongoDB 索引查询测试
            System.out.println("\n[3] MongoDB 索引查询测试");
            startTime = System.currentTimeMillis();
            List<Document> userLogs = logDAO.getLogsByUserId(currentUserId);
            endTime = System.currentTimeMillis();
            System.out.println("✅ 查询用户行为日志（" + userLogs.size() + "条）耗时: " + (endTime - startTime) + "ms");

            // 4.聚合管道性能测试
            System.out.println("\n[4] MongoDB 聚合管道性能测试");
            startTime = System.currentTimeMillis();
            Document stats = statsService.getItemRatingStats(itemId);
            endTime = System.currentTimeMillis();
            System.out.println("✅ 商品评分聚合查询耗时: " + (endTime - startTime) + "ms");

            // 5. MySQL 索引查询测试（通过 EXPLAIN）
            System.out.println("\n[5] MySQL 索引使用情况检查");
            try (Connection conn = MySQLDBUtil.getConnection();
                 PreparedStatement pstmt = conn.prepareStatement("EXPLAIN SELECT * FROM users WHERE email = 'alex@example.com'");
                 ResultSet rs = pstmt.executeQuery()) {

                while (rs.next()) {
                    String type = rs.getString("type");
                    String key = rs.getString("key");
                    System.out.println("✅ 查询类型: " + type + ", 使用索引: " + key);
                }
            } catch (SQLException e) {
                System.out.println("❌ 索引检查失败: " + e.getMessage());
            }

            System.out.println("\n--- Day 7 性能测试完成 ---");
        }

        // 5. 关闭连接池
        MySQLDBUtil.close();
        MongoDBUtil.close();
        System.out.println("\n=== 测试结束，连接已关闭 ===");
    }

}
