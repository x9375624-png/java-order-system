package com.paymentsystem.dao.mysql;

import com.paymentsystem.dao.BaseDAO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ItemDAO extends BaseDAO<Map<String, Object>> {
    private static final Logger logger = LoggerFactory.getLogger(ItemDAO.class);
    // 【重构】：提取魔法值为常量，提高代码可维护性
    private static final String STATUS_AVAILABLE = "AVAILABLE";

    public long create(String title, long categoryId, BigDecimal price) {
        // 【重构】：将整数 1 修改为字符串 'AVAILABLE'，严格匹配 table.sql 的 VARCHAR 类型
        String sql = "INSERT INTO items (title, category_id, price, status) VALUES (?, ?, ?, ?)";
        long id = executeInsertWithKey(sql, title, categoryId, price, STATUS_AVAILABLE);
        logger.info("创建业务项成功，ID：{}", id);
        return id;
    }

    public List<Map<String, Object>> findAvailable() {
        String sql = "SELECT item_id, title, category_id, price FROM items WHERE status = ?";
        return executeQueryList(sql, rs -> {
            Map<String, Object> map = new HashMap<>();
            map.put("item_id", rs.getLong("item_id"));
            map.put("title", rs.getString("title"));
            map.put("category_id", rs.getLong("category_id"));
            map.put("price", rs.getBigDecimal("price"));
            return map;
        }, STATUS_AVAILABLE);
    }

    public Map<String, Object> findById(long itemId) {
        String sql = "SELECT item_id, title, category_id, price, status FROM items WHERE item_id = ?";
        return executeQueryOne(sql, rs -> {
            Map<String, Object> map = new HashMap<>();
            map.put("item_id", rs.getLong("item_id"));
            map.put("title", rs.getString("title"));
            map.put("category_id", rs.getLong("category_id"));
            map.put("price", rs.getBigDecimal("price"));
            map.put("status", rs.getString("status"));
            return map;
        }, itemId);
    }

    public int batchInsertItems(int count, long categoryId) {
        // 【重构】：同样修改为字符串占位符
        String sql = "INSERT INTO items (title, category_id, price, status) VALUES (?, ?, ?, ?)";
        List<Object[]> paramsList = new java.util.ArrayList<>();

        for (int i = 1; i <= count; i++) {
            paramsList.add(new Object[]{"批量测试商品_" + i, categoryId, new java.math.BigDecimal("99.90"), STATUS_AVAILABLE});
        }
        return executeBatch(sql, paramsList);
    }

    /**
     * 获取第一个可用的分类ID (用于解决外键约束)
     */
    public long getFirstCategoryId() {
        String sql = "SELECT category_id FROM categories LIMIT 1";

        Map<String, Object> result = executeQueryOne(sql, rs -> {
            Map<String, Object> map = new java.util.HashMap<>();
            map.put("category_id", rs.getLong("category_id"));
            return map;
        });

        if (result != null) {
            return ((Number) result.get("category_id")).longValue();
        } else {
            // 如果分类表是空的，返回一个默认值或者抛出异常提醒你先去库里加数据
            logger.error("数据库分类表中没有记录，无法自动获取分类ID！");
            throw new RuntimeException("请先在数据库 categories 表中添加至少一条分类数据。");
        }
    }

}