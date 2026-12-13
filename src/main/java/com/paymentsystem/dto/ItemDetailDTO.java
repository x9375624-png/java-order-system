package com.paymentsystem.dto;

import java.math.BigDecimal;
import java.util.List;

/**
 * 商品详情 DTO (数据传输对象)
 * 【概念解释】：DTO 就像一个“快递盒”，把多个数据库查出来的零散数据打包成一个完整的对象，方便传给前端。
 */
public class ItemDetailDTO {
    // --- 来自 MySQL items 表的基础数据 ---
    private Long itemId;
    private String title;
    private BigDecimal price;

    // --- 来自 MongoDB item_details 集合的详情数据 ---
    private String description;
    private List<String> images;

    // --- 来自 MongoDB comments 集合的统计数据 ---
    private Double avgRating;
    private Integer commentCount;

    // 下面是 Getter 和 Setter (在 IDEA 中按 Alt+Insert 快速生成)

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public BigDecimal getPrice() { return price; }
    public void setPrice(BigDecimal price) { this.price = price; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getImages() { return images; }
    public void setImages(List<String> images) { this.images = images; }

    public Double getAvgRating() { return avgRating; }
    public void setAvgRating(Double avgRating) { this.avgRating = avgRating; }

    public Integer getCommentCount() { return commentCount; }
    public void setCommentCount(Integer commentCount) { this.commentCount = commentCount; }

    @Override
    public String toString() {
        return "ItemDetailDTO{" +
                "itemId=" + itemId +
                ", title='" + title + '\'' +
                ", price=" + price +
                ", description='" + description + '\'' +
                ", images=" + images +
                ", avgRating=" + avgRating +
                ", commentCount=" + commentCount +
                '}';
    }
}