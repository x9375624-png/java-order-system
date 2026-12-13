package com.paymentsystem.service;

import com.paymentsystem.dao.mongo.DetailDAO;
import com.paymentsystem.dao.mysql.ItemDAO;
import com.paymentsystem.dto.ItemDetailDTO;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 核心业务服务类
 * 跨数据库联查（在 Java 内存中组装数据）
 */
public class BusinessService {
    private static final Logger logger = LoggerFactory.getLogger(BusinessService.class);

    private ItemDAO itemDAO = new ItemDAO();
    private DetailDAO detailDAO = new DetailDAO();
    private StatisticsService statisticsService = new StatisticsService();

    /**
     * 获取商品完整详情（跨库联查）
     * 【核心原理】：分别查询 MySQL 和 MongoDB，然后在 Java 内存中组装成 DTO
     */
    public ItemDetailDTO getItemFullDetail(long itemId) {
        logger.info("开始跨库联查商品详情，商品ID: {}", itemId);
        ItemDetailDTO dto = new ItemDetailDTO();
        dto.setItemId(itemId);

        // 1. 查 MySQL：获取基础信息 (价格、标题)
        Map<String, Object> mysqlData = itemDAO.findById(itemId);
        if (mysqlData == null) {
            logger.warn("MySQL 中未找到商品ID: {}", itemId);
            return null; // 商品不存在
        }
        dto.setTitle((String) mysqlData.get("title"));
        dto.setPrice((BigDecimal) mysqlData.get("price"));

        // 2. 查 MongoDB (item_details)：获取详细描述和图片
        Document mongoDetail = detailDAO.findByItemId(itemId);
        if (mongoDetail != null) {
            dto.setDescription(mongoDetail.getString("description"));
            // 获取数组字段，需要强转为 List<String>
            dto.setImages(mongoDetail.getList("images", String.class));
        } else {
            dto.setDescription("暂无详细描述");
        }

        // 3. 查 MongoDB (comments)：获取聚合统计数据 (平均分)
        Document ratingStats = statisticsService.getItemRatingStats(itemId);
        if (ratingStats != null) {
            // MongoDB 返回的 avg 可能是 Double 或 Integer，统一转成 Double
            Object avgObj = ratingStats.get("avg_rating");
            dto.setAvgRating(avgObj != null ? ((Number) avgObj).doubleValue() : 0.0);

            Object countObj = ratingStats.get("comment_count");
            dto.setCommentCount(countObj != null ? ((Number) countObj).intValue() : 0);
        } else {
            dto.setAvgRating(0.0);
            dto.setCommentCount(0);
        }

        logger.info("跨库联查完成，组装 DTO 成功: {}", dto.getTitle());
        return dto;
    }
}