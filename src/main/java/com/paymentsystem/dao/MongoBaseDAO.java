package com.paymentsystem.dao;

import com.mongodb.client.*;
import com.paymentsystem.util.MongoDBUtil;
import org.bson.Document;
import org.bson.conversions.Bson;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.ArrayList;
import java.util.List;

/**
 * MongoDB基础DAO类
 * 提供通用的CRUD操作方法
 */
public abstract class MongoBaseDAO<T> {
    protected final Logger logger = LoggerFactory.getLogger(getClass());
    protected final MongoCollection<Document> collection;

    /**
     * 构造函数，初始化集合
     * @param collectionName 集合名称
     */
    protected MongoBaseDAO(String collectionName) {
        this.collection = MongoDBUtil.getDatabase().getCollection(collectionName);
    }

    /**
     * 插入单个文档
     * @param document 文档对象
     * @return 插入的文档ID
     */
    protected String insertOne(Document document) {
        try {
            collection.insertOne(document);
            String id = document.getObjectId("_id").toString();
            logger.debug("插入文档成功，ID：{}", id);
            return id;
        } catch (Exception e) {
            logger.error("插入文档失败", e);
            throw new RuntimeException("MongoDB插入失败", e);
        }
    }

    /**
     * 批量插入文档
     * @param documents 文档列表
     * @return 插入的文档数量
     */
    protected int insertMany(List<Document> documents) {
        try {
            collection.insertMany(documents);
            logger.debug("批量插入文档成功，数量：{}", documents.size());
            return documents.size();
        } catch (Exception e) {
            logger.error("批量插入文档失败", e);
            throw new RuntimeException("MongoDB批量插入失败", e);
        }
    }

    /**
     * 根据条件查询单个文档
     * @param filter 查询条件
     * @return 文档对象
     */
    protected Document findOne(Bson filter) {
        try {
            return collection.find(filter).first();
        } catch (Exception e) {
            logger.error("查询文档失败", e);
            throw new RuntimeException("MongoDB查询失败", e);
        }
    }

    /**
     * 根据条件查询文档列表
     * @param filter 查询条件
     * @return 文档列表
     */
    protected List<Document> findMany(Bson filter) {
        try {
            List<Document> list = new ArrayList<>();
            collection.find(filter).into(list);
            logger.debug("查询文档成功，数量：{}", list.size());
            return list;
        } catch (Exception e) {
            logger.error("查询文档失败", e);
            throw new RuntimeException("MongoDB查询失败", e);
        }
    }

    /**
     * 根据条件更新文档
     * @param filter 查询条件
     * @param update 更新内容
     * @return 更新的文档数量
     */
    protected long updateOne(Bson filter, Bson update) {
        try {
            long count = collection.updateOne(filter, update).getModifiedCount();
            logger.debug("更新文档成功，数量：{}", count);
            return count;
        } catch (Exception e) {
            logger.error("更新文档失败", e);
            throw new RuntimeException("MongoDB更新失败", e);
        }
    }

    /**
     * 根据条件删除文档
     * @param filter 查询条件
     * @return 删除的文档数量
     */
    protected long deleteOne(Bson filter) {
        try {
            long count = collection.deleteOne(filter).getDeletedCount();
            logger.debug("删除文档成功，数量：{}", count);
            return count;
        } catch (Exception e) {
            logger.error("删除文档失败", e);
            throw new RuntimeException("MongoDB删除失败", e);
        }
    }

    /**
     * 根据条件删除多个文档
     * @param filter 查询条件
     * @return 删除的文档数量
     */
    protected long deleteMany(Bson filter) {
        try {
            long count = collection.deleteMany(filter).getDeletedCount();
            logger.debug("批量删除文档成功，数量：{}", count);
            return count;
        } catch (Exception e) {
            logger.error("批量删除文档失败", e);
            throw new RuntimeException("MongoDB批量删除失败", e);
        }
    }

    /**
     * 统计文档数量
     * @param filter 查询条件
     * @return 文档数量
     */
    protected long count(Bson filter) {
        try {
            return collection.countDocuments(filter);
        } catch (Exception e) {
            logger.error("统计文档数量失败", e);
            throw new RuntimeException("MongoDB统计失败", e);
        }
    }
}