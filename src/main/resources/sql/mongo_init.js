// mongodb_init.js
// 用于初始化 MongoDB 集合、索引及测试数据

// 1. 显式切换并创建项目数据库
db = db.getSiblingDB('payment_system_mongo');
print("--- 开始初始化 MongoDB 集合与索引 ---");

// =========================================================================
// 2. 集合索引初始化
// =========================================================================

// 行为日志集合：为高频关联字段 user_id 建立单键索引
db.action_logs.createIndex({ "user_id": 1 });
// 为类型与时间建立复合索引，优化按类型过滤及时间倒序查询
db.action_logs.createIndex({ "log_type": 1, "timestamp": -1 });

// 评论集合索引：优化按商品ID和用户ID的查询
db.comments.createIndex({ "item_id": 1 });
db.comments.createIndex({ "user_id": 1 });

// 业务详情集合索引：item_id 必须是唯一索引，确保一个商品只有一份扩展详情描述
db.item_details.createIndex({ "item_id": 1 }, { unique: true });

// 系统日志集合索引：log_level 单键索引
db.system_logs.createIndex({ "log_level": 1 });
// 【亮点】核心架构设计：建立 TTL 生命周期索引，配置历史日志在 30 天（2592000秒）后由底层自动过期清除
db.system_logs.createIndex({ "timestamp": 1 }, { expireAfterSeconds: 2592000 });

print("--- 集合与索引建立成功 ---");

// =========================================================================
// 3. 灌入满足项目书要求的大批量 Mock 测试数据
// 【要求】：每集合至少 20 条，日志类 100+ 条
// =========================================================================

print("--- 开始灌入初始 Mock 测试数据 ---");

// 1. 行为日志 (100条，满足日志类 100+ 要求)
let actionLogs = [];
for (let i = 1; i <= 100; i++) {
    actionLogs.push({
        "user_id": (i % 10) + 1, // 模拟 1-10 号用户
        "item_id": 101 + (i % 10), // 模拟 101-110 号商品
        "log_type": i % 2 === 0 ? "VIEW" : "CLICK",
        "log_level": "INFO",
        "message": "用户执行了 " + (i % 2 === 0 ? "浏览" : "点击") + " 操作",
        "action_detail": {
            "ip": "192.168.1." + (i % 255),
            "device": "Windows 11 / Chrome"
        },
        "duration_seconds": Math.floor(Math.random() * 120),
        "timestamp": new Date()
    });
}
db.action_logs.insertMany(actionLogs);
print("✅ action_logs 插入成功，数量: " + actionLogs.length);

// 2. 业务详情 (20条，满足每集合 20+ 要求)
let itemDetails = [];
for (let i = 1; i <= 20; i++) {
    itemDetails.push({
        "item_id": 100 + i,
        "description": "这是第 " + (100 + i) + " 号商品的详细描述，支持高并发支付路由。",
        "images": ["img_url_" + i + "_1.png", "img_url_" + i + "_2.png"],
        "tags": ["热门", "推荐"],
        "specifications": {
            "valid_days": 30 + i,
            "support_platforms": ["PC", "Mobile"]
        }
    });
}
db.item_details.insertMany(itemDetails);
print("✅ item_details 插入成功，数量: " + itemDetails.length);

// 3. 评论与互动 (20条)
let comments = [];
for (let i = 1; i <= 20; i++) {
    comments.push({
        "item_id": 101 + (i % 10),
        "user_id": (i % 10) + 1,
        "score": (i % 5) + 1, // 评分 1-5
        "content": "这是第 " + i + " 条评论，商品很不错，充值到账非常快！",
        "tags": ["好评", "推荐"],
        "timestamp": new Date()
    });
}
db.comments.insertMany(comments);
print("✅ comments 插入成功，数量: " + comments.length);

// 4. 系统操作日志 (20条)
let systemLogs = [];
for (let i = 1; i <= 20; i++) {
    systemLogs.push({
        "user_id": (i % 10) + 1,
        "log_type": i % 3 === 0 ? "ERROR" : "LOGIN",
        "log_level": i % 3 === 0 ? "ERROR" : "INFO",
        "message": i % 3 === 0 ? "数据库连接超时" : "用户成功登录支付平台",
        "action_detail": {
            "ip": "192.168.1." + (i % 255),
            "operation": i % 3 === 0 ? "GET /api/data" : "POST /api/login"
        },
        "timestamp": new Date()
    });
}
db.system_logs.insertMany(systemLogs);
print("✅ system_logs 插入成功，数量: " + systemLogs.length);

print("--- 🎉 MongoDB 初始数据全部导入完成！ ---");