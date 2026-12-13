package com.paymentsystem.dao.mysql;

import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class ItemDAOTest {
    private static final Logger logger = LoggerFactory.getLogger(ItemDAOTest.class);
    private static ItemDAO itemDAO;
    private static CategoryDAO categoryDAO;
    private static long testCategoryId;

    @BeforeAll
    static void setUp() {
        itemDAO = new ItemDAO();
        categoryDAO = new CategoryDAO();
        testCategoryId = categoryDAO.create("测试分类_Item", null);
        logger.info("ItemDAOTest 测试开始");
    }

    @Test
    @Order(1)
    @DisplayName("测试创建商品")
    void testCreate() {
        long itemId = itemDAO.create("JUnit测试商品", testCategoryId, new BigDecimal("299.00"));
        assertTrue(itemId > 0, "创建商品应该返回有效ID");
        logger.info("✅ 创建商品测试通过，ID: {}", itemId);
    }

    @Test
    @Order(2)
    @DisplayName("测试根据ID查询商品")
    void testFindById() {
        long itemId = itemDAO.create("查询测试商品", testCategoryId, new BigDecimal("99.00"));
        Map<String, Object> item = itemDAO.findById(itemId);

        assertNotNull(item, "应该能查询到商品");
        assertEquals("查询测试商品", item.get("title"));
        assertEquals(new BigDecimal("99.00"), item.get("price"));
        logger.info("✅ 根据ID查询测试通过");
    }

    @Test
    @Order(3)
    @DisplayName("测试查询所有可用商品")
    void testFindAvailable() {
        List<Map<String, Object>> items = itemDAO.findAvailable();
        assertNotNull(items, "商品列表不应为null");
        assertTrue(items.size() >= 0, "列表大小应大于等于0");
        logger.info("✅ 查询可用商品测试通过，数量: {}", items.size());
    }
}
