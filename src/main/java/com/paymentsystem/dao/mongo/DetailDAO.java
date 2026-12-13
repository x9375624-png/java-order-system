package com.paymentsystem.dao.mongo;

import com.paymentsystem.dao.MongoBaseDAO;
import com.paymentsystem.util.MongoDBUtil;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;

/**
 * 业务详情 DAO 类
 * 对应 MongoDB 中的 item_details 集合
 */
public class DetailDAO extends MongoBaseDAO<Document> {
    private static final Logger logger = LoggerFactory.getLogger(DetailDAO.class);

    /**
     * 构造函数
     * 【关键】：必须调用父类的带参构造函数，传入集合名称 "item_details"
     */
    public DetailDAO() {
        super("item_details");
    }

    /**
     * 插入业务详情（体现 MongoDB 嵌套文档和数组的优势，这是文档要求！）
     * @param itemId 业务项ID (对应 MySQL 中的 item_id)
     * @param description 描述
     * @return 插入的文档ID
     */
    public String insertItemDetail(long itemId, String description) {
        try {
            // 1. 构建嵌套文档 (metadata)
            Document metadata = new Document("language", "zh-CN")
                    .append("weight", 1.5)
                    .append("warranty", "1 year");

            // 2. 构建主文档，包含数组和嵌套文档
            Document doc = new Document("item_id", itemId)
                    .append("description", description)
                    // 数组字段
                    .append("images", Arrays.asList("image1.jpg", "image2.jpg", "image3.jpg"))
                    // 嵌套文档字段
                    .append("metadata", metadata);

            // 3. 【关键】：直接调用父类 MongoBaseDAO 封装好的 insertOne 方法！
            String id = insertOne(doc);

            logger.info("MongoDB 插入商品详情成功，item_id: {}, 文档ID: {}", itemId, id);
            return id;
        } catch (Exception e) {
            logger.error("MongoDB 插入详情失败", e);
            return null;
        }
    }

    /**
     * 根据 item_id 查询详情
     * @param itemId 业务项ID
     * @return 详情文档
     */
    public Document findByItemId(long itemId) {
        // 使用 com.mongodb.client.model.Filters 来构建查询条件
        return findOne(com.mongodb.client.model.Filters.eq("item_id", itemId));
    }

    /**
     * 记录用户对某订单中商品的评价
     */
    public void addComment(long itemId, String comment, double rating) {
        try (var client = MongoDBUtil.getClient()) {
            var database = client.getDatabase("payment_system");
            var collection = database.getCollection("comments"); // 对应你统计服务中的集合

            org.bson.Document doc = new org.bson.Document();
            doc.append("item_id", itemId);
            doc.append("comment", comment);
            doc.append("rating", rating); // 评分 (1-5分)
            doc.append("timestamp", new java.util.Date());

            collection.insertOne(doc);
        } catch (Exception e) {
            throw new RuntimeException("评价写入失败: " + e.getMessage());
        }
    }

}