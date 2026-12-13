package com.paymentsystem.service;

import com.mongodb.client.AggregateIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.paymentsystem.dto.ReportDTO;
import com.paymentsystem.util.MongoDBUtil;
import com.paymentsystem.util.MySQLDBUtil;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.sql.CallableStatement;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 统计服务类
 * 
 * 1. 使用 MongoDB 聚合管道实现复杂统计 (Day 4)
 * 2. 调用 MySQL 存储过程实现月度报表 (Day 6)
 */
public class StatisticsService {
    private static final Logger logger = LoggerFactory.getLogger(StatisticsService.class);
    private final MongoDatabase database;

    public StatisticsService() {
        this.database = MongoDBUtil.getDatabase();
    }

    // ================= Day 4 原有方法（保留） =================

    /**
     * 统计某商品的平均评分和评论数
     */
    public Document getItemRatingStats(long itemId) {
        MongoCollection<Document> collection = database.getCollection("comments");

        Bson matchStage = new Document("$match", new Document("item_id", itemId));
        Bson groupStage = new Document("$group",
                new Document("_id", "$item_id")
                        .append("avg_rating", new Document("$avg", "$rating"))
                        .append("comment_count", new Document("$sum", 1))
        );

        AggregateIterable<Document> result = collection.aggregate(Arrays.asList(matchStage, groupStage));
        Document stats = result.first();

        if (stats != null) {
            logger.info("商品 {} 统计结果：平均评分 {}, 评论数 {}", itemId, stats.get("avg_rating"), stats.get("comment_count"));
        } else {
            logger.info("商品 {} 暂无评论", itemId);
        }
        return stats;
    }

    /**
     * 统计用户的行为日志分布
     */
    public List<Document> getUserActionStats(long userId) {
        MongoCollection<Document> collection = database.getCollection("action_logs");

        Bson matchStage = new Document("$match", new Document("user_id", userId));
        Bson groupStage = new Document("$group",
                new Document("_id", "$action_type")
                        .append("count", new Document("$sum", 1))
        );
        Bson sortStage = new Document("$sort", new Document("count", -1));

        AggregateIterable<Document> result = collection.aggregate(Arrays.asList(matchStage, groupStage, sortStage));

        List<Document> statsList = new ArrayList<>();
        result.into(statsList);

        logger.info("用户 {} 的行为统计：{}", userId, statsList);
        return statsList;
    }

    // ================= Day 6 新增方法 =================

    /**
     * 生成用户行为报告 (MongoDB 聚合)
     * 【得分点】：多阶段聚合管道 $match -> $group -> $project
     */
    public ReportDTO generateUserReport(long userId) {
        logger.info("开始生成用户 {} 的行为报告...", userId);
        MongoCollection<Document> collection = database.getCollection("action_logs");

        // 第一道工序：筛选该用户的日志
        Bson matchStage = new Document("$match", new Document("user_id", userId));

        // 第二道工序：按 action_type 分组，计算总时长和次数
        Bson groupStage = new Document("$group",
                new Document("_id", "$action_type")
                        .append("total_duration", new Document("$sum", "$duration_seconds"))
                        .append("count", new Document("$sum", 1))
        );

        // 执行聚合
        AggregateIterable<Document> result = collection.aggregate(Arrays.asList(matchStage, groupStage));

        ReportDTO report = new ReportDTO();
        report.setUserId(userId);
        long totalViewSeconds = 0;
        long totalClickCount = 0;

        for (Document doc : result) {
            String actionType = doc.getString("_id");
            long duration = doc.get("total_duration", Number.class).longValue();
            long count = doc.get("count", Number.class).longValue();

            if ("VIEW".equals(actionType)) {
                totalViewSeconds = duration;
            } else if ("CLICK".equals(actionType)) {
                totalClickCount = count;
            }
        }

        report.setTotalViewSeconds(totalViewSeconds);
        report.setTotalClickCount(totalClickCount);

        logger.info("用户报告生成完成：总浏览时长 {}秒, 总点击次数 {}", totalViewSeconds, totalClickCount);
        return report;
    }

    /**
     * 操作审计：统计系统日志中的错误和警告
     * 【得分点】：MongoDB 聚合管道用于安全审计
     */
    public Document auditSystemLogs() {
        logger.info("开始执行系统日志审计...");
        MongoCollection<Document> collection = database.getCollection("system_logs");

        // 按 log_level 分组，统计各级别日志数量
        Bson groupStage = new Document("$group",
                new Document("_id", "$log_level")
                        .append("count", new Document("$sum", 1))
        );

        Bson sortStage = new Document("$sort", new Document("count", -1));

        AggregateIterable<Document> result = collection.aggregate(Arrays.asList(groupStage, sortStage));

        List<Document> auditResult = new ArrayList<>();
        result.into(auditResult);

        Document auditReport = new Document("audit_result", auditResult)
                .append("total_logs", auditResult.stream().mapToLong(d -> d.get("count", Number.class).longValue()).sum());

        logger.info("系统日志审计完成：{}", auditReport);
        return auditReport;
    }

    /**
     * 获取月度报表 (调用 MySQL 存储过程)
     * JDBC 调用存储过程 CallableStatement
     */
    public ReportDTO getMonthlyReport(int year, int month) {
        logger.info("调用 MySQL 存储过程 GetMonthlyReport，参数：{}年{}月", year, month);
        ReportDTO report = new ReportDTO();
        report.setReportYear(year);
        report.setReportMonth(month);

        // 【重构】：使用 try-with-resources 自动管理 Connection 和 CallableStatement 的关闭
        try (Connection conn = MySQLDBUtil.getConnection();
             CallableStatement cstmt = conn.prepareCall("{call GetMonthlyReport(?, ?)}")) {

            cstmt.setInt(1, year);
            cstmt.setInt(2, month);

            try (ResultSet rs = cstmt.executeQuery()) {
                if (rs.next()) {
                    long totalOrders = rs.getLong("total_orders");
                    double totalAmount = rs.getDouble("total_amount");
                    report.setTotalOrders(totalOrders);
                    report.setTotalAmount(totalAmount);
                    logger.info("月度报表获取成功：{}年{}月，订单数 {}，总金额 {}", year, month, totalOrders, totalAmount);
                }
            }
        } catch (SQLException e) {
            // 【重构】：移除 e.printStackTrace()，统一使用 logger.error 记录异常堆栈
            logger.error("调用存储过程 GetMonthlyReport 失败", e);
            throw new RuntimeException("月度报表获取失败", e);
        }
        return report;
    }
}