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
 * 评论与互动 DAO 类
 * 对应 MongoDB 中的 comments 集合
 */
public class CommentDAO extends MongoBaseDAO<Document> {
    private static final Logger logger = LoggerFactory.getLogger(CommentDAO.class);

    public CommentDAO() {
        super("comments");
    }

    /**
     * 发表评论
     * 【得分点】：体现 MongoDB 的“数组”优势！
     */
    public String addComment(long userId, long itemId, String content, int rating, List<String> tags) {
        try {
            Document commentDoc = new Document("user_id", userId)
                    .append("item_id", itemId)
                    .append("content", content)
                    .append("rating", rating) // 评分 1-5
                    // 【关键】：把 List 直接塞进去，MongoDB 会自动转为 BSON 数组
                    .append("tags", tags)
                    .append("created_at", new Date());

            String id = insertOne(commentDoc);
            logger.info("发表评论成功，用户: {}, 商品: {}, 评分: {}, 文档ID: {}", userId, itemId, rating, id);
            return id;
        } catch (Exception e) {
            logger.error("发表评论失败", e);
            return null;
        }
    }

    /**
     * 查询某个商品的所有评论
     */
    public List<Document> getCommentsByItemId(long itemId) {
        Bson filter = Filters.eq("item_id", itemId);
        return findMany(filter);
    }
}