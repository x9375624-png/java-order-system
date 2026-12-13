package com.paymentsystem.entity;
import java.time.LocalDateTime;

public class User {
    private Long userId;
    private String username;
    private String password;
    private String email;
    private String phone;
    private String role;
    private Integer status;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // 提示：在 IDEA 中，光标放在类名上，按 Alt+Insert -> 选择 Getter and Setter -> 全选生成
    // 再生成一个 toString() 方法方便打印
}