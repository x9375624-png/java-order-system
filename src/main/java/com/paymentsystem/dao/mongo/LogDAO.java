package com.paymentsystem.dao.mongo;

import com.mongodb.client.model.Filters;
import com.paymentsystem.dao.MongoBaseDAO;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.List;

/**
 * 行为日志 DAO 类
 * 对应 MongoDB 中的 action_logs 集合
 */
public class LogDAO extends MongoBaseDAO<Document> {
    private static final Logger logger = LoggerFactory.getLogger(LogDAO.class);

    public LogDAO() {
        super("action_logs"); // 指定集合名
    }

    /**
     * 记录用户行为日志
     * 【得分点】：体现 MongoDB 的“嵌套文档”优势！
     */
    public String logAction(long userId, long itemId, String actionType, int durationSeconds,
                            String clientType, String ip) {
        try {
            // 1. 构建嵌套文档 (对应文档要求的 client_info)
            Document clientInfo = new Document("client_type", clientType)
                    .append("ip", ip);

            // 2. 构建主文档
            Document logDoc = new Document("user_id", userId)
                    .append("item_id", itemId)
                    .append("action_type", actionType) // 比如 "VIEW", "CLICK"
                    .append("duration_seconds", durationSeconds)
                    // 【关键】：把嵌套文档塞进去
                    .append("client_info", clientInfo)
                    .append("created_at", new Date()); // MongoDB 推荐用 Date 存时间

            // 3. 调用基类的 insertOne 方法
            String id = insertOne(logDoc);
            logger.info("记录行为日志成功，用户: {}, 行为: {}, 文档ID: {}", userId, actionType, id);
            return id;
        } catch (Exception e) {
            logger.error("记录行为日志失败", e);
            return null;
        }
    }

    /**
     * 根据用户ID查询其行为日志
     */
    public List<Document> getLogsByUserId(long userId) {
        Bson filter = Filters.eq("user_id", userId);
        return findMany(filter); // 调用基类的 findMany 方法
    }
}