package com.paymentsystem.dao.mysql;

import com.paymentsystem.dao.BaseDAO;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CategoryDAO extends BaseDAO<Map<String, Object>> {
    private static final Logger logger = LoggerFactory.getLogger(CategoryDAO.class);

    /**
     * 创建分类
     */
    public long create(String name, Long parentId) {
        String sql = "INSERT INTO categories (category_name, parent_id) VALUES (?, ?)";

        long id = executeInsertWithKey(sql, name, parentId);
        logger.info("创建分类成功，ID：{}", id);
        return id;
    }

    /**
     * 查询所有分类
     */
    public List<Map<String, Object>> findAll() {
        String sql = "SELECT category_id, category_name, parent_id FROM categories";

        return executeQueryList(sql, rs -> {
            Map<String, Object> map = new HashMap<>();
            map.put("category_id", rs.getLong("category_id"));
            map.put("category_name", rs.getString("category_name"));
            map.put("parent_id", rs.getObject("parent_id"));
            return map;
        });
    }
}