package com.paymentsystem.entity;
import java.math.BigDecimal;
import java.time.LocalDateTime;

public class Item {
    private Long itemId;
    private String title;
    private Long categoryId;
    private BigDecimal price;
    private String status;
    private LocalDateTime createdAt;
    // 同样使用 IDEA 快捷键生成 Getter/Setter/toString
}