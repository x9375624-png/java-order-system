package com.paymentsystem.performance;

import com.mongodb.client.MongoCollection;
import com.paymentsystem.dao.mongo.LogDAO;
import com.paymentsystem.dao.mysql.ItemDAO;
import com.paymentsystem.util.MongoDBUtil;
import com.paymentsystem.util.MySQLDBUtil;
import org.bson.Document;
import org.junit.jupiter.api.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertTrue;

public class PerformanceTest {
    private static final Logger logger = LoggerFactory.getLogger(PerformanceTest.class);
    private static LogDAO logDAO;
    private static ItemDAO itemDAO;

    @BeforeAll
    static void setUp() {
        logDAO = new LogDAO();
        itemDAO = new ItemDAO();
        logger.info("🚀 性能压力测试开始");
    }

    @AfterAll
    static void tearDown() {
        logger.info("🏁 性能压力测试结束");
    }

    @Test
    @DisplayName("压力测试 1: MongoDB 批量插入 10000 条行为日志")
    void testBatchInsertMongoDBLogs() {
        int totalRecords = 10000;
        int batchSize = 1000;
        long startTime = System.currentTimeMillis();

        try {
            MongoCollection<Document> collection = MongoDBUtil.getDatabase().getCollection("action_logs");
            List<Document> logs = new ArrayList<>(batchSize);

            for (int i = 0; i < totalRecords; i++) {
                Document log = new Document("user_id", (long) (i % 100))
                        .append("item_id", (long) (i % 50))
                        .append("action_type", i % 3 == 0 ? "VIEW" : (i % 3 == 1 ? "CLICK" : "PURCHASE"))
                        .append("duration_seconds", (int) (Math.random() * 300))
                        .append("client_info", new Document("client_type", "WEB").append("ip", "192.168.1." + (i % 255)))
                        .append("created_at", new java.util.Date());
                logs.add(log);

                if (logs.size() == batchSize) {
                    collection.insertMany(logs);
                    logs.clear();
                }
            }
            if (!logs.isEmpty()) {
                collection.insertMany(logs);
            }

            long duration = System.currentTimeMillis() - startTime;
            logger.info("✅ MongoDB 批量插入完成 | 总数: {} | 耗时: {}ms | 吞吐量: {} 条/秒",
                    totalRecords, duration, totalRecords * 1000 / duration);

            assertTrue(duration < 15000, "10000条日志插入应在15秒内完成，当前耗时: " + duration + "ms");

        } catch (Exception e) {
            logger.error("MongoDB批量插入失败", e);
            Assertions.fail("压力测试失败: " + e.getMessage());
        }
    }

    @Test
    @DisplayName("压力测试 2: 50 并发查询商品列表")
    void testConcurrentQueries() throws InterruptedException {
        int threadCount = 50;
        int queriesPerThread = 100;
        ExecutorService executor = Executors.newFixedThreadPool(threadCount);
        CountDownLatch startLatch = new CountDownLatch(1);
        CountDownLatch endLatch = new CountDownLatch(threadCount);
        AtomicInteger successCount = new AtomicInteger(0);
        AtomicInteger failCount = new AtomicInteger(0);

        long startTime = System.currentTimeMillis();

        for (int i = 0; i < threadCount; i++) {
            executor.submit(() -> {
                try {
                    startLatch.await(); // 阻塞，直到所有线程就绪
                    for (int j = 0; j < queriesPerThread; j++) {
                        try {
                            itemDAO.findAvailable(); // 执行查询
                            successCount.incrementAndGet();
                        } catch (Exception e) {
                            failCount.incrementAndGet();
                        }
                    }
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    failCount.incrementAndGet();
                } finally {
                    endLatch.countDown();
                }
            });
        }

        startLatch.countDown(); // 释放所有线程，开始并发
        endLatch.await();       // 等待所有线程执行完毕
        long duration = System.currentTimeMillis() - startTime;
        executor.shutdown();

        int totalQueries = threadCount * queriesPerThread;
        logger.info("✅ 并发查询完成 | 线程数: {} | 总查询: {} | 成功: {} | 失败: {} | 耗时: {}ms | QPS: {}",
                threadCount, totalQueries, successCount.get(), failCount.get(), duration, totalQueries * 1000 / duration);

        assertTrue(successCount.get() > totalQueries * 0.95, "并发查询成功率应 > 95%");
    }
}