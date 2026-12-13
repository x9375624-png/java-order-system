package com.paymentsystem.service;

import com.mongodb.client.AggregateIterable;
import com.mongodb.client.MongoCollection;
import com.mongodb.client.MongoDatabase;
import com.paymentsystem.util.MongoDBUtil;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 个性化推荐服务类
 * 使用 MongoDB 聚合管道实现基于用户行为的推荐
 */
public class RecommendService {
    private static final Logger logger = LoggerFactory.getLogger(RecommendService.class);
    private final MongoDatabase database;

    public RecommendService() {
        this.database = MongoDBUtil.getDatabase();
    }

    /**
     * 获取用户最感兴趣的商品 Top N（基于浏览停留时长）
     * 【得分点】：$match -> $group -> $sort -> $limit 管道连招
     */
    public List<Document> getTopInterestedItems(long userId, int limit) {
        MongoCollection<Document> collection = database.getCollection("action_logs");

        // 第1道工序：筛选出当前用户的日志
        Bson matchStage = new Document("$match", new Document("user_id", userId));

        // 第2道工序：按 item_id 分组，计算总停留时间
        Bson groupStage = new Document("$group",
                new Document("_id", "$item_id")
                        .append("total_duration", new Document("$sum", "$duration_seconds"))
        );

        // 第3道工序：按总停留时间降序排序
        Bson sortStage = new Document("$sort", new Document("total_duration", -1));

        // 第4道工序：只取前 N 条（Limit）
        Bson limitStage = new Document("$limit", limit);

        // 执行聚合管道
        AggregateIterable<Document> result = collection.aggregate(
                Arrays.asList(matchStage, groupStage, sortStage, limitStage)
        );

        List<Document> topItems = new ArrayList<>();
        result.into(topItems);

        logger.info("为用户 {} 生成的个性化推荐商品Top{}: {}", userId, limit, topItems);
        return topItems;
    }

    /**
     * 获取全局热门商品 Top N（基于总浏览次数）
     */
    public List<Document> getGlobalHotItems(int limit) {
        MongoCollection<Document> collection = database.getCollection("action_logs");

        // 直接按 item_id 分组，统计浏览次数（count）
        Bson groupStage = new Document("$group",
                new Document("_id", "$item_id")
                        .append("view_count", new Document("$sum", 1))
        );

        Bson sortStage = new Document("$sort", new Document("view_count", -1));
        Bson limitStage = new Document("$limit", limit);

        AggregateIterable<Document> result = collection.aggregate(
                Arrays.asList(groupStage, sortStage, limitStage)
        );

        List<Document> hotItems = new ArrayList<>();
        result.into(hotItems);

        logger.info("全局热门商品Top{}: {}", limit, hotItems);
        return hotItems;
    }
}