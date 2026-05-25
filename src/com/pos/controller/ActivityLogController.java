package com.pos.controller;

import com.pos.model.ActivityLog;
import com.pos.util.DatabaseConnection;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.concurrent.Task;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.cell.PropertyValueFactory;
import java.sql.*;
import java.time.LocalDateTime;

/**
 * Controller for the Activity Log screen.
 */
public class ActivityLogController {

    // This controller is used inline by AdminDashboardController.
    // The loadActivityLogView() method in AdminDashboardController
    // handles the activity log display directly.
    // This class exists to match the project structure requirement.

    /**
     * Load activity logs into a table view.
     */
    public static void loadIntoTable(TableView<ActivityLog> table) {
        TableColumn<ActivityLog, String> userCol = new TableColumn<>("User");
        userCol.setCellValueFactory(new PropertyValueFactory<>("userName"));
        TableColumn<ActivityLog, String> actionCol = new TableColumn<>("Action");
        actionCol.setCellValueFactory(new PropertyValueFactory<>("action"));
        TableColumn<ActivityLog, String> descCol = new TableColumn<>("Description");
        descCol.setCellValueFactory(new PropertyValueFactory<>("description"));
        TableColumn<ActivityLog, LocalDateTime> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("loggedAt"));

        table.getColumns().setAll(userCol, actionCol, descCol, dateCol);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);

        Task<ObservableList<ActivityLog>> task = new Task<>() {
            @Override
            protected ObservableList<ActivityLog> call() throws Exception {
                ObservableList<ActivityLog> logs = FXCollections.observableArrayList();
                String sql = "SELECT al.*, u.full_name FROM activity_log al " +
                             "LEFT JOIN users u ON al.user_id = u.id ORDER BY al.logged_at DESC LIMIT 200";
                try (Connection conn = DatabaseConnection.getConnection();
                     Statement stmt = conn.createStatement();
                     ResultSet rs = stmt.executeQuery(sql)) {
                    while (rs.next()) {
                        ActivityLog log = new ActivityLog();
                        log.setId(rs.getInt("id"));
                        log.setUserId(rs.getInt("user_id"));
                        log.setUserName(rs.getString("full_name"));
                        log.setAction(rs.getString("action"));
                        log.setDescription(rs.getString("description"));
                        Timestamp ts = rs.getTimestamp("logged_at");
                        if (ts != null) log.setLoggedAt(ts.toLocalDateTime());
                        logs.add(log);
                    }
                }
                return logs;
            }
        };
        task.setOnSucceeded(e -> table.setItems(task.getValue()));
        new Thread(task, "LoadActivityLog").start();
    }
}
