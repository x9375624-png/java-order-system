package com.paymentsystem.dto;

/**
 * 统计报表 DTO
 * 用于封装 MongoDB 聚合统计结果和 MySQL 存储过程返回的报表数据
 */
public class ReportDTO {
    // --- 用户行为报告字段 ---
    private Long userId;
    private String username;
    private Long totalViewSeconds;   // 总浏览时长(秒)
    private Long totalClickCount;    // 总点击次数
    private Long mostViewItem;       // 最常浏览的商品ID

    // --- 月度财务报表面段 (来自 MySQL 存储过程) ---
    private Integer reportYear;
    private Integer reportMonth;
    private Long totalOrders;        // 当月总订单数
    private Double totalAmount;      // 当月总交易金额

    // --- 系统审计字段 ---
    private Long errorLogCount;      // 系统错误日志数

    // 下面是 Getter 和 Setter (IDEA 中 Alt+Insert 生成)
    public Long getUserId() { return userId; }
    public void setUserId(Long userId) { this.userId = userId; }

    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }

    public Long getTotalViewSeconds() { return totalViewSeconds; }
    public void setTotalViewSeconds(Long totalViewSeconds) { this.totalViewSeconds = totalViewSeconds; }

    public Long getTotalClickCount() { return totalClickCount; }
    public void setTotalClickCount(Long totalClickCount) { this.totalClickCount = totalClickCount; }

    public Long getMostViewItem() { return mostViewItem; }
    public void setMostViewItem(Long mostViewItem) { this.mostViewItem = mostViewItem; }

    public Integer getReportYear() { return reportYear; }
    public void setReportYear(Integer reportYear) { this.reportYear = reportYear; }

    public Integer getReportMonth() { return reportMonth; }
    public void setReportMonth(Integer reportMonth) { this.reportMonth = reportMonth; }

    public Long getTotalOrders() { return totalOrders; }
    public void setTotalOrders(Long totalOrders) { this.totalOrders = totalOrders; }

    public Double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(Double totalAmount) { this.totalAmount = totalAmount; }

    public Long getErrorLogCount() { return errorLogCount; }
    public void setErrorLogCount(Long errorLogCount) { this.errorLogCount = errorLogCount; }

    @Override
    public String toString() {
        return "ReportDTO{" +
                "userId=" + userId +
                ", totalViewSeconds=" + totalViewSeconds +
                ", totalClickCount=" + totalClickCount +
                ", reportYear=" + reportYear + ", reportMonth=" + reportMonth +
                ", totalOrders=" + totalOrders + ", totalAmount=" + totalAmount +
                '}';
    }
}