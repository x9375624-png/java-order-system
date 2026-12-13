package com.paymentsystem.dao.mongo;

import org.bson.Document;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
public class CommentDAOTest {
    private static final Logger logger = LoggerFactory.getLogger(CommentDAOTest.class);
    private static CommentDAO commentDAO;
    private static String testCommentId;

    @BeforeAll
    static void setUp() {
        commentDAO = new CommentDAO();
        logger.info("CommentDAOTest 测试开始");
    }

    @Test
    @Order(1)
    @DisplayName("测试发表评论 (含数组Tags)")
    void testAddComment() {
        testCommentId = commentDAO.addComment(
                1L,
                105L, // 使用你数据库中真实存在的 item_id
                "JUnit测试评论内容",
                5,
                Arrays.asList("好评", "JUnit测试", "性能强")
        );
        assertNotNull(testCommentId, "应该返回评论文档ID");
        logger.info("✅ 添加评论测试通过，ID: {}", testCommentId);
    }

    @Test
    @Order(2)
    @DisplayName("测试根据商品ID查询评论")
    void testGetCommentsByItemId() {
        List<Document> comments = commentDAO.getCommentsByItemId(105L);
        assertNotNull(comments, "评论列表不应为null");
        logger.info("✅ 根据商品ID查询评论测试通过，数量: {}", comments.size());

        // 验证数组是否正确存储
        if (!comments.isEmpty()) {
            Document firstComment = comments.get(0);
            List<String> tags = firstComment.getList("tags", String.class);
            assertNotNull(tags, "tags 应该被正确解析为 List");
            logger.info("✅ MongoDB 数组存储验证通过，tags: {}", tags);
        }
    }
}