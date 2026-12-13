package com.paymentsystem.dao.mysql;

import com.paymentsystem.util.MySQLDBUtil;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class OrderDAOTest {
    private static final BigDecimal PRICE = new BigDecimal("199.00");
    private final OrderDAO orders = new OrderDAO();
    private final ItemDAO items = new ItemDAO();
    private long categoryId;
    private long itemId;
    private long userId;

    @BeforeEach
    void setUp() {
        String suffix = UUID.randomUUID().toString();
        categoryId = new CategoryDAO().create("order-" + suffix, null);
        itemId = items.create("test item", categoryId, PRICE);
        userId = new UserDAO().create("order-" + suffix, "password123", "USER");
        assertTrue(categoryId > 0 && itemId > 0 && userId > 0);
    }

    @AfterEach
    void cleanUp() throws SQLException {
        delete("DELETE FROM orders WHERE item_id = ?", itemId);
        delete("DELETE FROM items WHERE item_id = ?", itemId);
        delete("DELETE FROM profiles WHERE user_id = ?", userId);
        delete("DELETE FROM users WHERE user_id = ?", userId);
        delete("DELETE FROM categories WHERE category_id = ?", categoryId);
    }

    @Test
    void takesPriceFromTheItemAndStoresCanonicalStatuses() {
        assertTrue(orders.createOrderWithTransaction(userId, itemId, new BigDecimal("0.01")));

        List<Map<String, Object>> pending = orders.findOrdersByCondition(userId, "PENDING");
        assertEquals(1, pending.size());
        assertEquals(PRICE, pending.get(0).get("amount"));
        assertEquals("RESERVED", items.findById(itemId).get("status"));
    }

    @Test
    void reservesAnItemOnlyOnceUnderConcurrentRequests() throws Exception {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch ready = new CountDownLatch(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Boolean> request = () -> {
                ready.countDown();
                assertTrue(start.await(5, TimeUnit.SECONDS));
                return orders.createOrderWithTransaction(userId, itemId);
            };
            Future<Boolean> first = pool.submit(request);
            Future<Boolean> second = pool.submit(request);
            assertTrue(ready.await(5, TimeUnit.SECONDS));
            start.countDown();
            assertNotEquals(first.get(10, TimeUnit.SECONDS), second.get(10, TimeUnit.SECONDS));
            assertEquals(1, orders.findOrdersByCondition(userId, null).size());
            assertEquals("RESERVED", items.findById(itemId).get("status"));
        } finally {
            start.countDown();
            pool.shutdownNow();
            assertTrue(pool.awaitTermination(10, TimeUnit.SECONDS));
        }
    }

    @Test
    void rollsBackReservationWhenOrderInsertFails() {
        assertFalse(orders.createOrderWithTransaction(-1, itemId));

        assertEquals("AVAILABLE", items.findById(itemId).get("status"));
        assertTrue(orders.findOrdersByCondition(userId, null).isEmpty());
        assertTrue(orders.createOrderWithTransaction(userId, itemId));
    }

    @Test
    void rejectsASecondPurchaseAfterTheFirstCommits() {
        assertTrue(orders.createOrderWithTransaction(userId, itemId));
        assertFalse(orders.createOrderWithTransaction(userId, itemId));
        assertEquals(1, orders.findOrdersByCondition(userId, null).size());
    }

    private void delete(String sql, long id) throws SQLException {
        if (id == 0) {
            return;
        }
        try (Connection connection = MySQLDBUtil.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, id);
            statement.executeUpdate();
        }
    }
}
