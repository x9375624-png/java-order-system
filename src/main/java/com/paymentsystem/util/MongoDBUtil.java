package com.paymentsystem.util;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoDatabase;
import com.mongodb.client.model.Indexes;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;


/**
 * MongoDB数据库连接工具类
 */
public class MongoDBUtil {
    private static final Logger logger = LoggerFactory.getLogger(MongoDBUtil.class);
    private static MongoClient mongoClient;
    private static MongoDatabase database;

    // 静态代码块初始化MongoDB连接
    static {
        try {
            // 加载配置文件
            Properties props = new Properties();
            InputStream inputStream = MongoDBUtil.class.getClassLoader()
                    .getResourceAsStream("db.properties");

            if (inputStream == null) {
                throw new RuntimeException("找不到db.properties配置文件");
            }

            props.load(inputStream);
            inputStream.close();

            // 获取MongoDB配置
            String uri = props.getProperty("mongodb.uri", "mongodb://localhost:27017");
            String dbName = props.getProperty("mongodb.database", "payment_system_mongo");

            // 创建MongoClient
            mongoClient = MongoClients.create(uri);
            database = mongoClient.getDatabase(dbName);

            logger.info("MongoDB连接初始化成功，数据库：{}", dbName);

            // 为 action_logs 集合建立复合索引（加速用户行为统计）
            database.getCollection("action_logs").createIndex(
                    Indexes.compoundIndex(Indexes.ascending("user_id"), Indexes.ascending("action_type"))
            );

            // 为 comments 集合建立索引（加速商品评分聚合）
            database.getCollection("comments").createIndex(
                    Indexes.compoundIndex(Indexes.ascending("item_id"), Indexes.ascending("rating"))
            );

            logger.info("MongoDB 核心索引初始化完成！");

        } catch (IOException e) {
            logger.error("加载MongoDB配置文件失败", e);
            throw new RuntimeException("MongoDB配置加载失败", e);
        }
    }

    /**
     * 获取MongoDatabase对象
     * @return MongoDatabase实例
     */
    public static MongoDatabase getDatabase() {
        return database;
    }

    /**
     * 获取MongoClient对象
     * @return MongoClient实例
     */
    public static MongoClient getClient() {
        return mongoClient;
    }

    /**
     * 关闭MongoDB连接
     */
    public static void close() {
        if (mongoClient != null) {
            mongoClient.close();
            logger.info("MongoDB连接已关闭");
        }
    }
}