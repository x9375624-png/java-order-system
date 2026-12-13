package com.paymentsystem.dao.mongo;

import com.mongodb.client.model.Filters;
import com.paymentsystem.dao.MongoBaseDAO;
import com.paymentsystem.util.MongoDBUtil;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Date;
import java.util.List;

/**
 * 系统操作日志 DAO 类
 * 对应 MongoDB 中的 system_logs 集合 (项目书要求)
 */
public class SystemLogDAO extends MongoBaseDAO<Document> {
    private static final Logger logger = LoggerFactory.getLogger(SystemLogDAO.class);

    public SystemLogDAO() {
        super("system_logs"); // 指定集合名
    }

    /**
     * 记录系统级操作日志 (如登录、越权访问、系统异常)
     * 【得分点】：体现嵌套文档 action_detail
     */
    public String logSystemAction(long userId, String logType, String logLevel, String message, String ip, String operation) {
        try {
            // 嵌套文档：记录详细的操作动作
            Document actionDetail = new Document("ip", ip)
                    .append("operation", operation);

            Document logDoc = new Document("user_id", userId)
                    .append("log_type", logType)       // 如 "LOGIN", "LOGOUT", "ERROR"
                    .append("log_level", logLevel)     // 如 "INFO", "WARN", "ERROR"
                    .append("message", message)
                    .append("action_detail", actionDetail) // 嵌套文档
                    .append("timestamp", new Date());

            String id = insertOne(logDoc);
            logger.info("记录系统日志成功，用户: {}, 级别: {}, 类型: {}", userId, logLevel, logType);
            return id;
        } catch (Exception e) {
            logger.error("记录系统日志失败", e);
            return null;
        }
    }

    /**
     * 查询特定级别的日志 (比如查所有的 ERROR 日志进行审计)
     */
    public List<Document> getLogsByLevel(String logLevel) {
        return findMany(Filters.eq("log_level", logLevel));
    }

    /**
     * 记录操作日志到 MongoDB
     */
    public void logOperation(Long userId, String operation, String details) {
        try (var client = MongoDBUtil.getClient()) {
            var database = client.getDatabase("payment_system");
            var collection = database.getCollection("system_logs");

            org.bson.Document doc = new org.bson.Document();
            doc.append("user_id", userId);
            doc.append("operation", operation);
            doc.append("details", details);
            doc.append("timestamp", java.time.LocalDateTime.now().toString());

            collection.insertOne(doc);
        } catch (Exception e) {
            System.err.println("记录 MongoDB 日志失败: " + e.getMessage());
            e.printStackTrace();
        }
    }
}