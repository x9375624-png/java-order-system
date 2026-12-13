package com.paymentsystem.gui;

import com.paymentsystem.dao.mongo.DetailDAO;
import com.paymentsystem.dao.mongo.CommentDAO;
import com.paymentsystem.dao.mongo.LogDAO;
import com.paymentsystem.dao.mongo.SystemLogDAO;
import com.paymentsystem.dao.mysql.ItemDAO;
import com.paymentsystem.dao.mysql.OrderDAO;
import com.paymentsystem.dto.ItemDetailDTO;
import com.paymentsystem.dto.ReportDTO;
import com.paymentsystem.service.BusinessService;
import com.paymentsystem.service.RecommendService;
import com.paymentsystem.service.StatisticsService;
import com.paymentsystem.service.UserService;
import com.paymentsystem.util.MongoDBUtil;
import com.paymentsystem.util.MySQLDBUtil;
import org.bson.Document;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.awt.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;

/**
 * 支付系统核心 UI
 * 100% 真实数据驱动版
 */
public class SwingApp extends JFrame {

    // --- 底层服务与 DAO 依赖 ---
    private UserService userService = new UserService();
    private BusinessService businessService = new BusinessService();
    private OrderDAO orderDAO = new OrderDAO();
    private SystemLogDAO systemLogDAO = new SystemLogDAO();
    private StatisticsService statisticsService = new StatisticsService();
    private RecommendService recommendService = new RecommendService();

    // 以下两个 DAO 用于真实的数据录入功能
    private ItemDAO itemDAO = new ItemDAO();
    private DetailDAO detailDAO = new DetailDAO();
    private CommentDAO commentDAO = new CommentDAO();
    private LogDAO logDAO = new LogDAO();

    // --- UI 状态 ---
    private CardLayout cardLayout = new CardLayout();
    private JPanel rootCardPanel = new JPanel(cardLayout);
    private long currentUserId = -1;
    private String currentUsername = "";
    private JLabel userStatusLabel = new JLabel("未登录");
    private Long currentViewedItemId = null;
    private long currentViewStartMillis = 0;

    public SwingApp() {
        setTitle("分布式架构支付与业务系统 - 真实数据驱动版");
        setSize(900, 650);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        addWindowListener(new java.awt.event.WindowAdapter() {
            @Override
            public void windowClosing(java.awt.event.WindowEvent e) {
                flushCurrentViewLog(false);
            }
        });

        rootCardPanel.add(buildLoginScreen(), "LOGIN_CARD");
        rootCardPanel.add(buildMainPanel(), "MAIN_CARD");

        add(rootCardPanel);
        cardLayout.show(rootCardPanel, "LOGIN_CARD");
    }

    // ==========================================
    // 1. 登录面板 (集成 MongoDB 系统日志)
    // ==========================================
    private JPanel buildLoginScreen() {
        JPanel panel = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(10, 10, 10, 10);

        JTextField userField = new JTextField(15);
        JPasswordField passField = new JPasswordField(15);
        JButton loginBtn = new JButton("系统登录");

        gbc.gridx = 0; gbc.gridy = 0; panel.add(new JLabel("用户名:"), gbc);
        gbc.gridx = 1; gbc.gridy = 0; panel.add(userField, gbc);
        gbc.gridx = 0; gbc.gridy = 1; panel.add(new JLabel("密 码:"), gbc);
        gbc.gridx = 1; gbc.gridy = 1; panel.add(passField, gbc);

        gbc.gridx = 1; gbc.gridy = 2;
        gbc.anchor = GridBagConstraints.EAST;
        panel.add(loginBtn, gbc);

        loginBtn.addActionListener(e -> {
            String u = userField.getText();
            String p = new String(passField.getPassword());

            // 【真实调用】：验证 MySQL 密码
            Map<String, Object> user = userService.login(u, p);
            if (user != null) {
                currentUserId = ((Number) user.get("user_id")).longValue();
                currentUsername = (String) user.get("username");
                userStatusLabel.setText("当前在线: " + currentUsername + " (ID:" + currentUserId + ")");

                // 【真实调用】：登录成功后，记录审计日志到 MongoDB
                systemLogDAO.logSystemAction(currentUserId, "LOGIN", "INFO", "用户安全登录系统", "127.0.0.1", "SWING_UI_LOGIN");

                cardLayout.show(rootCardPanel, "MAIN_CARD");
                JOptionPane.showMessageDialog(this, "认证成功！已将登录日志写入 MongoDB。");
            } else {
                JOptionPane.showMessageDialog(this, "登录失败！用户名或密码错误。", "错误", JOptionPane.ERROR_MESSAGE);
            }
        });

        // 在 buildLoginScreen 中添加
        JButton registerBtn = new JButton("新账号注册");
        registerBtn.addActionListener(e -> {
            String u = JOptionPane.showInputDialog("请输入新用户名:");
            String p = JOptionPane.showInputDialog("请输入新密码:");
            if (u != null && p != null) {
                long newId = userService.register(u, p, "USER"); // 调用真实的注册逻辑
                if (newId > 0) JOptionPane.showMessageDialog(this, "注册成功！请登录。");
                else JOptionPane.showMessageDialog(this, "注册失败。");
            }
        });
        panel.add(registerBtn); // 放到登录按钮旁边

        return panel;
    }

    // ==========================================
    // 2. 主控制面板 (包含 Tabs)
    // ==========================================
    private JPanel buildMainPanel() {
        JPanel mainPanel = new JPanel(new BorderLayout());

        // 顶部状态栏
        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        topBar.add(userStatusLabel);
        JButton logoutBtn = new JButton("退出登录");
        logoutBtn.addActionListener(e -> {
            flushCurrentViewLog(false);
            currentUserId = -1;
            currentUsername = "";
            cardLayout.show(rootCardPanel, "LOGIN_CARD");
        });
        topBar.add(logoutBtn);
        mainPanel.add(topBar, BorderLayout.NORTH);

        // 核心功能标签页
        JTabbedPane tabbedPane = new JTabbedPane();
        tabbedPane.addTab("1. 业务管理(跨库处理)", buildBusinessTab());
        tabbedPane.addTab("2. 订单管理(分布式事务)", buildOrderTab());
        tabbedPane.addTab("3. 数据统计(聚合报表)", buildStatsAndInteractiveTab());
        tabbedPane.addTab("4. 用户设置(MySQL)", buildUserSettingTab());

        mainPanel.add(tabbedPane, BorderLayout.CENTER);
        return mainPanel;
    }

    // ==========================================
    // 3. 业务管理 Tab (跨库联查 & 数据录入)
    // ==========================================
    private JPanel buildBusinessTab() {
        JPanel panel = new JPanel(new BorderLayout());

        // 左侧：功能操作区
        JPanel left = new JPanel(new GridLayout(6, 1, 10, 10));
        left.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        // 右侧：查询与展示区
        JPanel right = new JPanel(new BorderLayout());
        JTextArea detailArea = new JTextArea();
        detailArea.setEditable(false);
        right.add(new JScrollPane(detailArea), BorderLayout.CENTER);

        JPanel topSearch = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField idInput = new JTextField(10);
        JButton searchBtn = new JButton("跨库查询商品详情");
        JButton categoryBtn = new JButton("分类管理(树形)");
        JTextField titleFilterField = new JTextField(8);
        JTextField categoryFilterField = new JTextField(6);
        JComboBox<String> itemStatusCombo = new JComboBox<>(new String[]{"全部", "AVAILABLE", "RESERVED"});
        JTextField pageSizeField = new JTextField("5", 4);
        JButton pageQueryBtn = new JButton("多条件分页查询");
        JButton prevPageBtn = new JButton("上一页");
        JButton nextPageBtn = new JButton("下一页");
        JLabel pageLabel = new JLabel("第 1 页");
        final java.util.concurrent.atomic.AtomicInteger itemPageRef = new java.util.concurrent.atomic.AtomicInteger(1);

        // 在 buildBusinessTab 中的录入按钮逻辑
        JButton addBtn = actionButton("录入商品 (真实数据)", () -> {
            String title = JOptionPane.showInputDialog("商品名称:");
            String priceStr = JOptionPane.showInputDialog("价格:");
            String desc = JOptionPane.showInputDialog("详细描述:");
            if (title == null || priceStr == null) return;

            try {
                // 自动查询一个存在的分类ID，而不是写死 1L
                long catId = findFirstCategoryId();
                long newItemId = itemDAO.create(title, catId, new BigDecimal(priceStr));
                detailDAO.insertItemDetail(newItemId, desc);
                JOptionPane.showMessageDialog(this, "商品已入库，ID: " + newItemId);
            } catch (Exception ex) {
                JOptionPane.showMessageDialog(this, "录入错误: " + ex.getMessage());
            }
        });

        topSearch.add(new JLabel("商品 ID:"));
        topSearch.add(idInput);
        topSearch.add(searchBtn);
        topSearch.add(addBtn);
        topSearch.add(categoryBtn);

        JPanel pageSearch = new JPanel(new FlowLayout(FlowLayout.LEFT));
        pageSearch.add(new JLabel("名称:"));
        pageSearch.add(titleFilterField);
        pageSearch.add(new JLabel("分类ID:"));
        pageSearch.add(categoryFilterField);
        pageSearch.add(new JLabel("状态:"));
        pageSearch.add(itemStatusCombo);
        pageSearch.add(new JLabel("每页:"));
        pageSearch.add(pageSizeField);
        pageSearch.add(pageQueryBtn);
        pageSearch.add(prevPageBtn);
        pageSearch.add(nextPageBtn);
        pageSearch.add(pageLabel);

        JPanel topContainer = new JPanel(new GridLayout(2, 1));
        topContainer.add(topSearch);
        topContainer.add(pageSearch);
        right.add(topContainer, BorderLayout.NORTH);

        // 【真实调用】：跨库联查逻辑
        searchBtn.addActionListener(e -> {
            try {
                long itemId = Long.parseLong(idInput.getText());
                logUserClick(itemId);
                ItemDetailDTO dto = businessService.getItemFullDetail(itemId);
                if (dto != null) {
                    String viewLogId = logItemView(itemId, 1);
                    startItemView(itemId);
                    StringBuilder sb = new StringBuilder();
                    sb.append("=== 【MySQL 基础数据】 ===\n");
                    sb.append("商品名称: ").append(dto.getTitle()).append("\n");
                    sb.append("商品价格: ¥").append(dto.getPrice()).append("\n\n");

                    sb.append("=== 【MongoDB 详情数据】 ===\n");
                    sb.append("图文描述: ").append(dto.getDescription()).append("\n\n");

                    sb.append("=== 【MongoDB 聚合统计】 ===\n");
                    sb.append("综合评分: ").append(dto.getAvgRating()).append(" / 5.0\n");
                    sb.append("累计评价: ").append(dto.getCommentCount()).append(" 条\n");
                    sb.append("本次浏览记录: ")
                            .append(viewLogId == null ? "写入失败，请检查 MongoDB 连接" : "已写入 action_logs，ID=" + viewLogId)
                            .append("\n");

                    detailArea.setText(sb.toString());
                } else {
                    detailArea.setText("未找到商品记录！(请确认 MySQL 中是否存在该 ID)");
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(this, "请输入合法的数字 ID");
            } catch (Exception ex) {
                detailArea.setText("查询异常: " + ex.getMessage());
            }
        });

        categoryBtn.addActionListener(e -> showCategoryManager());

        pageQueryBtn.addActionListener(e -> {
            itemPageRef.set(1);
            queryItemsPage(titleFilterField, categoryFilterField, itemStatusCombo, pageSizeField,
                    itemPageRef, pageLabel, detailArea);
        });

        prevPageBtn.addActionListener(e -> {
            if (itemPageRef.get() > 1) {
                itemPageRef.decrementAndGet();
                queryItemsPage(titleFilterField, categoryFilterField, itemStatusCombo, pageSizeField,
                        itemPageRef, pageLabel, detailArea);
            }
        });

        nextPageBtn.addActionListener(e -> {
            itemPageRef.incrementAndGet();
            queryItemsPage(titleFilterField, categoryFilterField, itemStatusCombo, pageSizeField,
                    itemPageRef, pageLabel, detailArea);
        });



        panel.add(left, BorderLayout.WEST);
        panel.add(right, BorderLayout.CENTER);
        return panel;
    }

    // ==========================================
    // 4. 订单管理 Tab (事务控制 & 订单查询)
    // ==========================================
    private JPanel buildOrderTab() {
        JPanel panel = new JPanel(new BorderLayout());

        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JTextField itemIdField = new JTextField(8);
        JButton createOrderBtn = new JButton("发起支付事务");

        top.add(new JLabel("购买商品 ID:")); top.add(itemIdField);
        top.add(new JLabel("支付金额自动使用商品价格"));
        top.add(createOrderBtn);

        // 订单查询功能区
        JPanel queryPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        JComboBox<String> statusCombo = new JComboBox<>(new String[]{"全部", "待支付", "已支付", "已取消"});
        JTextField startDateField = new JTextField(8);
        JTextField endDateField = new JTextField(8);
        JButton queryBtn = new JButton("查询我的订单");
        JButton reviewBtn = new JButton("评价订单商品");
        reviewBtn.setEnabled(false);
        queryPanel.add(new JLabel("订单状态筛选:"));
        queryPanel.add(statusCombo);
        queryPanel.add(new JLabel("开始日期:"));
        queryPanel.add(startDateField);
        queryPanel.add(new JLabel("结束日期:"));
        queryPanel.add(endDateField);
        queryPanel.add(queryBtn);
        queryPanel.add(reviewBtn);

        JPanel topContainer = new JPanel(new GridLayout(2, 1));
        topContainer.add(top);
        topContainer.add(queryPanel);
        panel.add(topContainer, BorderLayout.NORTH);

        JTextArea console = new JTextArea();
        console.setEditable(false);
        panel.add(new JScrollPane(console), BorderLayout.CENTER);
        final java.util.concurrent.atomic.AtomicReference<List<Map<String, Object>>> queriedOrdersRef =
                new java.util.concurrent.atomic.AtomicReference<>(List.of());

        // 【真实调用】：创建订单，涉及 MySQL 事务
        createOrderBtn.addActionListener(e -> {
            try {
                long itemId = Long.parseLong(itemIdField.getText());
                logUserClick(itemId);
                boolean success = orderDAO.createOrderWithTransaction(currentUserId, itemId);
                if (success) {
                    console.append(">>> 订单已生成，商品已占用。\n\n");
                } else {
                    console.append(">>> 商品不可用，或创建订单失败。\n\n");
                }
            } catch (Exception ex) {
                console.append(">>> 错误: " + ex.getMessage() + "\n");
            }
        });

        // 【真实调用】：按条件查询订单 (MySQL)
        queryBtn.addActionListener(e -> {
            String status = statusCombo.getSelectedItem().toString();
            List<Map<String, Object>> orders = findOrdersByCondition(
                    currentUserId, status, startDateField.getText(), endDateField.getText());
            console.append(">>> 正在查询 MySQL 订单列表...\n");
            if (orders == null || orders.isEmpty()) {
                queriedOrdersRef.set(List.of());
                reviewBtn.setEnabled(false);
                console.append("当前条件下暂无订单记录。\n\n");
            } else {
                queriedOrdersRef.set(orders);
                reviewBtn.setEnabled(true);
                for (Map<String, Object> order : orders) {
                    console.append(String.format("订单号: %s, 商品ID: %s, 金额: ¥%s, 状态: %s, 时间: %s\n",
                            order.get("order_id"), order.get("item_id"), order.get("amount"),
                            order.get("status"), order.get("created_at")));

                }
                console.append(">>> 查询完成。\n\n");
            }
        });

        reviewBtn.addActionListener(e -> reviewQueriedOrder(queriedOrdersRef.get(), console));

        return panel;
    }

    private void reviewQueriedOrder(List<Map<String, Object>> orders, JTextArea console) {
        if (orders == null || orders.isEmpty()) {
            JOptionPane.showMessageDialog(this, "请先查询订单，再评价对应商品。");
            return;
        }

        Map<String, Object> selectedOrder = orders.get(0);
        if (orders.size() > 1) {
            JComboBox<Map<String, Object>> orderCombo = new JComboBox<>(orders.toArray(new Map[0]));
            orderCombo.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
                JLabel label = new JLabel(value == null ? "" : formatOrderOption(value));
                if (isSelected) {
                    label.setOpaque(true);
                    label.setBackground(list.getSelectionBackground());
                    label.setForeground(list.getSelectionForeground());
                }
                return label;
            });
            int chooseResult = JOptionPane.showConfirmDialog(
                    this, orderCombo, "选择要评价的订单", JOptionPane.OK_CANCEL_OPTION);
            if (chooseResult != JOptionPane.OK_OPTION || orderCombo.getSelectedItem() == null) {
                return;
            }
            selectedOrder = (Map<String, Object>) orderCombo.getSelectedItem();
        }

        Long itemId = toLong(selectedOrder.get("item_id"));
        if (itemId == null) {
            JOptionPane.showMessageDialog(this, "订单中没有可用的商品ID，无法评价。");
            return;
        }

        JSpinner ratingSpinner = new JSpinner(new SpinnerNumberModel(5, 1, 5, 1));
        JTextArea contentArea = new JTextArea(5, 24);
        contentArea.setLineWrap(true);
        contentArea.setWrapStyleWord(true);

        JPanel form = new JPanel(new BorderLayout(8, 8));
        JPanel ratingPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        ratingPanel.add(new JLabel("评分(1-5):"));
        ratingPanel.add(ratingSpinner);
        form.add(ratingPanel, BorderLayout.NORTH);
        form.add(new JScrollPane(contentArea), BorderLayout.CENTER);

        int result = JOptionPane.showConfirmDialog(this, form, "评价商品 " + itemId, JOptionPane.OK_CANCEL_OPTION);
        if (result != JOptionPane.OK_OPTION) {
            return;
        }

        String content = contentArea.getText().trim();
        if (content.isEmpty()) {
            JOptionPane.showMessageDialog(this, "评价内容不能为空。");
            return;
        }

        int rating = (Integer) ratingSpinner.getValue();
        logUserClick(itemId);
        String commentId = commentDAO.addComment(currentUserId, itemId, content, rating, List.of("订单评价"));
        if (commentId == null) {
            JOptionPane.showMessageDialog(this, "评价同步失败，请检查 MongoDB 连接。", "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }

        console.append(">>> 已同步评价到 MongoDB，商品ID: " + itemId + ", 评分: " + rating + ", 评论ID: " + commentId + "\n");
        try {
            ItemDetailDTO dto = businessService.getItemFullDetail(itemId);
            if (dto != null) {
                console.append(">>> 当前商品平均评分: " + dto.getAvgRating() + " / 5.0，累计评价: " + dto.getCommentCount() + " 条。\n\n");
            }
        } catch (Exception ex) {
            console.append(">>> 评价已写入，但刷新评分统计失败: " + ex.getMessage() + "\n\n");
        }
    }

    private String formatOrderOption(Map<String, Object> order) {
        return String.format("订单号: %s, 商品ID: %s, 金额: ¥%s, 状态: %s",
                order.get("order_id"), order.get("item_id"), order.get("amount"), order.get("status"));
    }

    private long findFirstCategoryId() throws Exception {
        String sql = "SELECT category_id FROM categories ORDER BY category_id LIMIT 1";
        try (java.sql.Connection conn = MySQLDBUtil.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            if (rs.next()) {
                return rs.getLong("category_id");
            }
        }
        throw new IllegalStateException("categories 表中没有可用分类，请先初始化分类数据。");
    }

    private void queryItemsPage(JTextField titleField, JTextField categoryField, JComboBox<String> statusCombo,
                                JTextField pageSizeField, java.util.concurrent.atomic.AtomicInteger pageRef,
                                JLabel pageLabel, JTextArea detailArea) {
        try {
            String title = titleField.getText().trim();
            Long categoryId = parseOptionalLong(categoryField.getText(), "分类ID");
            String status = statusCombo.getSelectedItem().toString();
            int pageSize = parsePositiveInt(pageSizeField.getText(), "每页数量");
            int page = Math.max(1, pageRef.get());

            int total = countItemsByCondition(title, categoryId, status);
            List<Map<String, Object>> items = findItemsByCondition(title, categoryId, status, page, pageSize);
            pageLabel.setText("第 " + page + " 页 / 共 " + Math.max(1, (int) Math.ceil(total / (double) pageSize)) + " 页");

            if (items.isEmpty()) {
                detailArea.setText("当前条件下暂无商品记录。");
                return;
            }

            StringBuilder sb = new StringBuilder();
            sb.append("=== 多条件分页查询结果 ===\n");
            sb.append("条件: 名称包含[").append(title.isEmpty() ? "不限" : title).append("], 分类ID[")
                    .append(categoryId == null ? "不限" : categoryId).append("], 状态[").append(status)
                    .append("], 第 ").append(page).append(" 页, 每页 ").append(pageSize).append(" 条, 总计 ")
                    .append(total).append(" 条\n\n");

            for (Map<String, Object> item : items) {
                long itemId = ((Number) item.get("item_id")).longValue();
                ItemDetailDTO dto = businessService.getItemFullDetail(itemId);
                sb.append("商品ID: ").append(itemId)
                        .append(", 名称: ").append(item.get("title"))
                        .append(", 分类ID: ").append(item.get("category_id"))
                        .append(", 价格: ¥").append(item.get("price"))
                        .append(", 状态: ").append(item.get("status")).append("\n");
                if (dto != null) {
                    sb.append("  描述: ").append(dto.getDescription()).append("\n");
                    sb.append("  评分: ").append(dto.getAvgRating()).append(" / 5.0, 评价: ")
                            .append(dto.getCommentCount()).append(" 条\n");
                }
                sb.append("\n");
            }
            detailArea.setText(sb.toString());
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "商品分页查询失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private List<Map<String, Object>> findItemsByCondition(String title, Long categoryId, String statusText,
                                                           int page, int pageSize) throws Exception {
        StringBuilder sql = new StringBuilder(
                "SELECT item_id, title, category_id, price, status FROM items WHERE 1 = 1");
        List<Object> params = new java.util.ArrayList<>();
        appendItemCondition(sql, params, title, categoryId, statusText);
        sql.append(" ORDER BY created_at DESC, item_id DESC LIMIT ? OFFSET ?");
        params.add(pageSize);
        params.add((page - 1) * pageSize);

        List<Map<String, Object>> items = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDBUtil.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> item = new java.util.HashMap<>();
                    item.put("item_id", rs.getLong("item_id"));
                    item.put("title", rs.getString("title"));
                    item.put("category_id", rs.getLong("category_id"));
                    item.put("price", rs.getBigDecimal("price"));
                    item.put("status", rs.getString("status"));
                    items.add(item);
                }
            }
        }
        return items;
    }

    private int countItemsByCondition(String title, Long categoryId, String statusText) throws Exception {
        StringBuilder sql = new StringBuilder("SELECT COUNT(*) FROM items WHERE 1 = 1");
        List<Object> params = new java.util.ArrayList<>();
        appendItemCondition(sql, params, title, categoryId, statusText);

        try (java.sql.Connection conn = MySQLDBUtil.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                return rs.next() ? rs.getInt(1) : 0;
            }
        }
    }

    private void appendItemCondition(StringBuilder sql, List<Object> params,
                                     String title, Long categoryId, String statusText) {
        if (title != null && !title.isBlank()) {
            sql.append(" AND title LIKE ?");
            params.add("%" + title.trim() + "%");
        }
        if (categoryId != null) {
            sql.append(" AND category_id = ?");
            params.add(categoryId);
        }
        if ("RESERVED".equals(statusText)) {
            sql.append(" AND status IN ('0', 'RESERVED')");
        } else if (statusText != null && !statusText.startsWith("全部")) {
            sql.append(" AND status = ?");
            params.add(statusText);
        }
    }

    private void showCategoryManager() {
        JDialog dialog = new JDialog(this, "分类管理", true);
        dialog.setSize(420, 420);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new BorderLayout(8, 8));

        JTree tree = new JTree(buildCategoryTreeModel());
        tree.setRootVisible(true);
        dialog.add(new JScrollPane(tree), BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton refreshBtn = new JButton("刷新");
        JButton addRootBtn = new JButton("新增根分类");
        JButton addChildBtn = new JButton("新增子分类");
        buttons.add(refreshBtn);
        buttons.add(addRootBtn);
        buttons.add(addChildBtn);
        dialog.add(buttons, BorderLayout.SOUTH);

        refreshBtn.addActionListener(e -> tree.setModel(buildCategoryTreeModel()));
        addRootBtn.addActionListener(e -> {
            createCategoryFromInput(null);
            tree.setModel(buildCategoryTreeModel());
        });
        addChildBtn.addActionListener(e -> {
            CategoryNode parent = getSelectedCategoryNode(tree);
            if (parent == null) {
                JOptionPane.showMessageDialog(this, "请先在树中选择一个父分类。");
                return;
            }
            createCategoryFromInput(parent.id);
            tree.setModel(buildCategoryTreeModel());
        });

        dialog.setVisible(true);
    }

    private DefaultTreeModel buildCategoryTreeModel() {
        DefaultMutableTreeNode root = new DefaultMutableTreeNode(new CategoryNode(null, "全部分类", null));
        try {
            List<CategoryNode> categories = findCategories();
            Map<Long, DefaultMutableTreeNode> nodeMap = new java.util.HashMap<>();
            for (CategoryNode category : categories) {
                nodeMap.put(category.id, new DefaultMutableTreeNode(category));
            }
            for (CategoryNode category : categories) {
                DefaultMutableTreeNode node = nodeMap.get(category.id);
                DefaultMutableTreeNode parent = category.parentId == null ? root : nodeMap.get(category.parentId);
                (parent == null ? root : parent).add(node);
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "分类加载失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
        return new DefaultTreeModel(root);
    }

    private List<CategoryNode> findCategories() throws Exception {
        String sql = "SELECT category_id, category_name, parent_id FROM categories ORDER BY parent_id, category_id";
        List<CategoryNode> categories = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDBUtil.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql);
             java.sql.ResultSet rs = ps.executeQuery()) {
            while (rs.next()) {
                Object parentObj = rs.getObject("parent_id");
                categories.add(new CategoryNode(
                        rs.getLong("category_id"),
                        rs.getString("category_name"),
                        parentObj == null ? null : ((Number) parentObj).longValue()));
            }
        }
        return categories;
    }

    private void createCategoryFromInput(Long parentId) {
        String name = JOptionPane.showInputDialog(this, "请输入分类名称:");
        if (name == null || name.trim().isEmpty()) {
            return;
        }
        String sql = "INSERT INTO categories (category_name, parent_id) VALUES (?, ?)";
        try (java.sql.Connection conn = MySQLDBUtil.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, name.trim());
            if (parentId == null) {
                ps.setNull(2, java.sql.Types.BIGINT);
            } else {
                ps.setLong(2, parentId);
            }
            ps.executeUpdate();
            JOptionPane.showMessageDialog(this, "分类创建成功。");
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "分类创建失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
    }

    private CategoryNode getSelectedCategoryNode(JTree tree) {
        Object selected = tree.getLastSelectedPathComponent();
        if (!(selected instanceof DefaultMutableTreeNode)) {
            return null;
        }
        Object userObject = ((DefaultMutableTreeNode) selected).getUserObject();
        if (userObject instanceof CategoryNode) {
            CategoryNode node = (CategoryNode) userObject;
            return node.id == null ? null : node;
        }
        return null;
    }

    private List<Map<String, Object>> findOrdersByCondition(long userId, String statusText,
                                                            String startDateText, String endDateText) {
        StringBuilder sql = new StringBuilder(
                "SELECT order_id, user_id, item_id, amount, status, created_at FROM orders WHERE user_id = ?");
        List<Object> params = new java.util.ArrayList<>();
        params.add(userId);
        String statusClause = buildOrderStatusClause(statusText);
        if (statusClause != null) {
            sql.append(" AND ").append(statusClause);
        }
        try {
            LocalDate startDate = parseOptionalDate(startDateText, "开始日期");
            LocalDate endDate = parseOptionalDate(endDateText, "结束日期");
            if (startDate != null) {
                sql.append(" AND created_at >= ?");
                params.add(java.sql.Timestamp.valueOf(startDate.atStartOfDay()));
            }
            if (endDate != null) {
                sql.append(" AND created_at < ?");
                params.add(java.sql.Timestamp.valueOf(endDate.plusDays(1).atStartOfDay()));
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            return List.of();
        }
        sql.append(" ORDER BY created_at DESC");

        List<Map<String, Object>> orders = new java.util.ArrayList<>();
        try (java.sql.Connection conn = MySQLDBUtil.getConnection();
             java.sql.PreparedStatement ps = conn.prepareStatement(sql.toString())) {
            bindParams(ps, params);
            try (java.sql.ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Map<String, Object> order = new java.util.HashMap<>();
                    order.put("order_id", rs.getString("order_id"));
                    order.put("user_id", rs.getLong("user_id"));
                    order.put("item_id", rs.getLong("item_id"));
                    order.put("amount", rs.getBigDecimal("amount"));
                    order.put("status", rs.getString("status"));
                    order.put("created_at", rs.getTimestamp("created_at"));
                    orders.add(order);
                }
            }
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "订单查询失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
        }
        return orders;
    }

    private LocalDate parseOptionalDate(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(value.trim());
        } catch (Exception ex) {
            throw new IllegalArgumentException(fieldName + "格式应为 yyyy-MM-dd。");
        }
    }

    private Long parseOptionalLong(String value, String fieldName) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return Long.parseLong(value.trim());
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(fieldName + "必须是数字。");
        }
    }

    private int parsePositiveInt(String value, String fieldName) {
        try {
            int result = Integer.parseInt(value.trim());
            if (result > 0) {
                return result;
            }
        } catch (Exception ignored) {}
        throw new IllegalArgumentException(fieldName + "必须是正整数。");
    }

    private void bindParams(java.sql.PreparedStatement ps, List<Object> params) throws java.sql.SQLException {
        for (int i = 0; i < params.size(); i++) {
            ps.setObject(i + 1, params.get(i));
        }
    }

    private static class CategoryNode {
        private final Long id;
        private final String name;
        private final Long parentId;

        private CategoryNode(Long id, String name, Long parentId) {
            this.id = id;
            this.name = name;
            this.parentId = parentId;
        }

        @Override
        public String toString() {
            return id == null ? name : id + " - " + name;
        }
    }

    private String buildOrderStatusClause(String statusText) {
        if (statusText == null || statusText.startsWith("全部")) {
            return null;
        }
        if (statusText.equals("待支付")) {
            return "(status = '0' OR status = 'PENDING')";
        }
        if (statusText.equals("已支付")) {
            return "(status = '1' OR status = 'PAID')";
        }
        if (statusText.equals("已取消")) {
            return "status IN ('2', 'CANCELED', 'CANCELLED')";
        }
        return null;
    }

    private void startItemView(long itemId) {
        flushCurrentViewLog(false);
        currentViewedItemId = itemId;
        currentViewStartMillis = System.currentTimeMillis();
    }

    private void flushCurrentViewLog(boolean keepActive) {
        if (currentUserId <= 0 || currentViewedItemId == null || currentViewStartMillis <= 0) {
            return;
        }

        int durationSeconds = elapsedViewSeconds();
        if (durationSeconds > 1) {
            logItemView(currentViewedItemId, durationSeconds);
        }

        if (keepActive) {
            currentViewStartMillis = System.currentTimeMillis();
        } else {
            currentViewedItemId = null;
            currentViewStartMillis = 0;
        }
    }

    private String logItemView(long itemId, int durationSeconds) {
        if (currentUserId <= 0 || itemId <= 0) {
            return null;
        }
        try {
            Document clientInfo = new Document("client_type", "SWING").append("ip", "127.0.0.1");
            Document logDoc = new Document("user_id", currentUserId)
                    .append("item_id", itemId)
                    .append("action_type", "VIEW")
                    .append("duration_seconds", Math.max(1, durationSeconds))
                    .append("client_info", clientInfo)
                    .append("source", "SWING_UI")
                    .append("created_at", new java.util.Date());
            MongoDBUtil.getDatabase().getCollection("action_logs").insertOne(logDoc);
            return logDoc.getObjectId("_id").toString();
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "浏览日志写入失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
            return null;
        }
    }

    private void logUserClick(long itemId) {
        if (currentUserId <= 0 || itemId <= 0) {
            return;
        }
        logDAO.logAction(currentUserId, itemId, "CLICK", 0, "SWING", "127.0.0.1");
    }

    private int elapsedViewSeconds() {
        long elapsedMillis = Math.max(1000, System.currentTimeMillis() - currentViewStartMillis);
        long elapsedSeconds = elapsedMillis / 1000;
        return (int) Math.min(Integer.MAX_VALUE, elapsedSeconds);
    }

    private Long toLong(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        if (value != null) {
            try {
                return Long.parseLong(value.toString());
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }

    // ==========================================
    // 5. 数据统计 Tab (报表与聚合查询)
    // ==========================================
    private JPanel buildStatsAndInteractiveTab() {
        JPanel panel = new JPanel(new BorderLayout());

        String[] columns = {"指标/排名", "数据项/参数", "数值/结果", "数据源引擎"};
        DefaultTableModel tableModel = new DefaultTableModel(columns, 0);
        JTable table = new JTable(tableModel);

        JPanel btnPanel = new JPanel();
        JButton btn1 = new JButton("生成热门排行 (Mongo聚合)");
        JButton btn2 = new JButton("我的行为洞察 (Mongo聚合)");
        JButton btn3 = new JButton("系统月度报表 (MySQL存储过程)");
        btnPanel.add(btn1); btnPanel.add(btn2); btnPanel.add(btn3);

        // 【真实调用】：MongoDB 聚合管道全局热门
        btn1.addActionListener(e -> demoHotRanking(tableModel));
        // 【真实调用】：MongoDB 聚合生成用户报告
        btn2.addActionListener(e -> demoUserReport(tableModel));
        // 【真实调用】：MySQL 存储过程生成月度报表
        btn3.addActionListener(e -> demoMonthlyReport(tableModel));

        panel.add(btnPanel, BorderLayout.NORTH);
        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void demoHotRanking(DefaultTableModel tableModel) {
        try {
            flushCurrentViewLog(true);
            List<Document> hotItems = findRealHotItems(5);
            tableModel.setRowCount(0);
            int rank = 1;
            for (Document doc : hotItems) {
                Number itemId = doc.get("_id", Number.class);
                Number views = doc.get("view_count", Number.class);
                tableModel.addRow(new Object[]{
                        "Top " + (rank++),
                        "商品 ID: " + (itemId != null ? itemId.longValue() : "未知") + " / " + doc.getString("title"),
                        (views != null ? views.longValue() : 0) + " 浏览",
                        "MongoDB $match+$group + MySQL校验"
                });
            }
            if(hotItems.isEmpty()){
                tableModel.addRow(new Object[]{"提示", "请先在业务管理中查询真实商品", "暂无真实浏览数据", "仅统计 action_type=VIEW"});
            }
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "排行获取失败：" + e.getMessage());
        }
    }

    private List<Document> findRealHotItems(int limit) {
        List<Document> pipeline = List.of(
                new Document("$match", new Document("action_type", "VIEW").append("source", "SWING_UI")),
                new Document("$group", new Document("_id", "$item_id")
                        .append("view_count", new Document("$sum", 1))),
                new Document("$sort", new Document("view_count", -1)),
                new Document("$limit", Math.max(limit * 10, limit))
        );

        List<Document> realHotItems = new java.util.ArrayList<>();
        MongoDBUtil.getDatabase().getCollection("action_logs").aggregate(pipeline).into(new java.util.ArrayList<>())
                .forEach(doc -> {
                    if (realHotItems.size() >= limit) {
                        return;
                    }
                    Number itemIdNumber = doc.get("_id", Number.class);
                    if (itemIdNumber == null) {
                        return;
                    }
                    Map<String, Object> item = itemDAO.findById(itemIdNumber.longValue());
                    if (item == null) {
                        return;
                    }
                    doc.append("title", String.valueOf(item.get("title")));
                    realHotItems.add(doc);
                });
        return realHotItems;
    }

    private void demoUserReport(DefaultTableModel tableModel) {
        try {
            flushCurrentViewLog(true);
            ReportDTO report = statisticsService.generateUserReport(currentUserId);
            tableModel.setRowCount(0);
            tableModel.addRow(new Object[]{"个人洞察", "总浏览时长", report.getTotalViewSeconds() + " 秒", "MongoDB $match+$group"});
            tableModel.addRow(new Object[]{"个人洞察", "总点击/交互", report.getTotalClickCount() + " 次", "MongoDB $match+$group"});
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "报告生成失败：" + e.getMessage());
        }
    }

    private void demoMonthlyReport(DefaultTableModel tableModel) {
        try {
            YearMonth now = YearMonth.now();
            ReportDTO report = statisticsService.getMonthlyReport(now.getYear(), now.getMonthValue());
            tableModel.setRowCount(0);
            tableModel.addRow(new Object[]{
                    now.toString() + " 结算",
                    "总达成订单数",
                    report.getTotalOrders() + " 笔",
                    "MySQL 存储过程 [Call]"
            });
            tableModel.addRow(new Object[]{
                    now.toString() + " 结算",
                    "平台总流水",
                    "¥ " + report.getTotalAmount(),
                    "MySQL 存储过程 [Call]"
            });
        } catch (Exception e) {
            JOptionPane.showMessageDialog(this, "执行存储过程失败 (请确认数据库中存在 GetMonthlyReport): " + e.getMessage());
        }
    }

    // ==========================================
    // 6. 用户设置 Tab (个人信息真实写入 MySQL)
    // ==========================================
    private JPanel buildUserSettingTab() {
        JPanel panel = new JPanel(new GridBagLayout());
        JButton profileBtn = new JButton("完善个人资料 (同步写入 MySQL)");

        // 【真实调用】：直接通过 JDBC 更新 MySQL 档案表
        profileBtn.addActionListener(e -> {
            JPanel form = new JPanel(new GridLayout(4, 2, 10, 10));
            JTextField nameField = new JTextField("");
            JTextField idField = new JTextField("");
            JTextField addrField = new JTextField("");

            form.add(new JLabel("真实姓名:")); form.add(nameField);
            form.add(new JLabel("身份证号:")); form.add(idField);
            form.add(new JLabel("收货地址:")); form.add(addrField);

            int result = JOptionPane.showConfirmDialog(this, form, "修改用户信息", JOptionPane.OK_CANCEL_OPTION);
            if (result == JOptionPane.OK_OPTION) {
                String sql = "INSERT INTO profiles (user_id, real_name, id_card, address) VALUES (?, ?, ?, ?) " +
                        "ON DUPLICATE KEY UPDATE real_name = ?, id_card = ?, address = ?";
                try (java.sql.Connection conn = MySQLDBUtil.getConnection();
                     java.sql.PreparedStatement ps = conn.prepareStatement(sql)) {

                    ps.setLong(1, currentUserId);
                    ps.setString(2, nameField.getText());
                    ps.setString(3, idField.getText());
                    ps.setString(4, addrField.getText());

                    ps.setString(5, nameField.getText());
                    ps.setString(6, idField.getText());
                    ps.setString(7, addrField.getText());

                    ps.executeUpdate();
                    JOptionPane.showMessageDialog(this, "资料更新成功！真实数据已持久化到 MySQL profiles 表。");
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(this, "资料更新失败: " + ex.getMessage(), "错误", JOptionPane.ERROR_MESSAGE);
                }
            }
        });

        panel.add(profileBtn);
        return panel;
    }

    // ==========================================
    // 7. 通用辅助方法
    // ==========================================
    private JButton actionButton(String text, Runnable action) {
        JButton btn = new JButton(text);
        btn.addActionListener(e -> action.run());
        return btn;
    }

    public static void main(String[] args) {
        // 设置跨平台外观
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            new SwingApp().setVisible(true);
        });
    }
}
