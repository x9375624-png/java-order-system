package com.paymentsystem.entity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Order {
    private String orderId; // 订单号用字符串（如 UUID）
    private Long userId;
    private Long itemId;
    private BigDecimal amount;
    private String status;
    private LocalDateTime createdAt;
    // 生成 Getter/Setter/toString
}