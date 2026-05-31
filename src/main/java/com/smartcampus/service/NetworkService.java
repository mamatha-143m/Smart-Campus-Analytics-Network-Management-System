package com.smartcampus.service;

import com.smartcampus.database.DatabaseConnection;
import com.smartcampus.model.NetworkLog;
import com.smartcampus.utils.AppLogger;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * NetworkService - simulates network monitoring and QoS traffic management.
 * Uses a background thread to generate live bandwidth simulation data.
 *
 * @author Smart Campus Team
 */
public class NetworkService {

    private static final AppLogger logger = AppLogger.getInstance();
    private final Connection conn;
    private final Random random = new Random();

    // Simulation constants
    private static final String[] PROTOCOLS  = {"HTTP", "HTTPS", "FTP", "SSH", "DNS", "P2P"};
    private static final String[] PRIORITIES = {"HIGH", "MEDIUM", "LOW"};
    private static final String[] STATUSES   = {"ACTIVE", "ACTIVE", "ACTIVE", "IDLE", "BLOCKED"};

    // Current simulated stats (updated by simulation thread)
    private volatile double totalBandwidthMB = 0;
    private volatile int    activeUsers      = 0;
    private volatile int    blockedUsers     = 0;

    public NetworkService() {
        this.conn = DatabaseConnection.getInstance().getConnection();
        loadCurrentStats();
    }

    private void loadCurrentStats() {
        String sql = """
                SELECT
                    COALESCE(SUM(bandwidth_used),0) AS total_bw,
                    SUM(CASE WHEN status = 'ACTIVE' THEN 1 ELSE 0 END) AS active,
                    SUM(CASE WHEN status = 'BLOCKED' THEN 1 ELSE 0 END) AS blocked
                FROM network_logs
                WHERE log_time >= DATE_SUB(NOW(), INTERVAL 1 HOUR)
                """;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                totalBandwidthMB = rs.getDouble("total_bw");
                activeUsers      = rs.getInt("active");
                blockedUsers     = rs.getInt("blocked");
            }
        } catch (SQLException e) {
            logger.error("NETWORK", "loadCurrentStats error: " + e.getMessage());
        }
    }

    // ----------------------------------------------------------------
    // SIMULATION
    // ----------------------------------------------------------------

    /**
     * Generates a simulated network log entry and persists it.
     *
     * @return the generated NetworkLog
     */
    public NetworkLog simulateNetworkEvent() {
        String ip        = generateRandomIP();
        double bandwidth = 10 + random.nextDouble() * 990;  // 10-1000 MB
        String priority  = PRIORITIES[random.nextInt(PRIORITIES.length)];
        String protocol  = PROTOCOLS[random.nextInt(PROTOCOLS.length)];
        String status    = STATUSES[random.nextInt(STATUSES.length)];

        // Apply QoS: P2P always gets BLOCKED or LOW priority
        if ("P2P".equals(protocol)) {
            status   = random.nextDouble() < 0.6 ? "BLOCKED" : "ACTIVE";
            priority = "LOW";
        }

        NetworkLog log = new NetworkLog(ip, bandwidth,
                NetworkLog.Priority.valueOf(priority),
                protocol,
                NetworkLog.Status.valueOf(status));

        persistNetworkLog(log);
        updateStats(bandwidth, status);
        return log;
    }

    /**
     * Generates a batch of simulated entries (for startup data).
     */
    public List<NetworkLog> simulateBatch(int count) {
        List<NetworkLog> logs = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            logs.add(simulateNetworkEvent());
        }
        return logs;
    }

    // ----------------------------------------------------------------
    // READ
    // ----------------------------------------------------------------

    public List<NetworkLog> getRecentLogs(int limit) {
        String sql = """
                SELECT nl.*, u.username
                FROM network_logs nl
                LEFT JOIN users u ON nl.user_id = u.id
                ORDER BY nl.log_time DESC
                LIMIT ?
                """;
        List<NetworkLog> list = new ArrayList<>();
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, limit);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) list.add(mapLog(rs));
            }
        } catch (SQLException e) {
            logger.error("NETWORK", "getRecentLogs error: " + e.getMessage());
        }
        return list;
    }

    /** Returns [protocol, total_bandwidth] for pie chart. */
    public List<Object[]> getBandwidthByProtocol() {
        String sql = """
                SELECT protocol, SUM(bandwidth_used) AS total_bw
                FROM network_logs
                WHERE log_time >= DATE_SUB(NOW(), INTERVAL 24 HOUR)
                GROUP BY protocol
                ORDER BY total_bw DESC
                """;
        List<Object[]> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(new Object[]{rs.getString(1), rs.getDouble(2)});
        } catch (SQLException e) {
            logger.error("NETWORK", "getBandwidthByProtocol error: " + e.getMessage());
        }
        return list;
    }

    /** Returns [status, count] for status distribution. */
    public List<Object[]> getUserStatusDistribution() {
        String sql = """
                SELECT status, COUNT(*) AS cnt
                FROM network_logs
                WHERE log_time >= DATE_SUB(NOW(), INTERVAL 1 HOUR)
                GROUP BY status
                """;
        List<Object[]> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(new Object[]{rs.getString(1), rs.getInt(2)});
        } catch (SQLException e) {
            logger.error("NETWORK", "getUserStatusDist error: " + e.getMessage());
        }
        return list;
    }

    /** Returns [hour, bandwidth] for hourly trend. */
    public List<Object[]> getHourlyBandwidthTrend() {
        String sql = """
                SELECT HOUR(log_time) AS hr, SUM(bandwidth_used) AS total_bw
                FROM network_logs
                WHERE log_time >= DATE_SUB(NOW(), INTERVAL 24 HOUR)
                GROUP BY HOUR(log_time)
                ORDER BY hr
                """;
        List<Object[]> list = new ArrayList<>();
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) list.add(new Object[]{rs.getInt(1), rs.getDouble(2)});
        } catch (SQLException e) {
            logger.error("NETWORK", "getHourlyTrend error: " + e.getMessage());
        }
        return list;
    }

    // ----------------------------------------------------------------
    // Live stats (used by dashboard)
    // ----------------------------------------------------------------

    public double getTotalBandwidthMB()  { return totalBandwidthMB; }
    public int    getActiveUsers()       { return activeUsers; }
    public int    getBlockedUsers()      { return blockedUsers; }

    public int getTotalLogCount() {
        String sql = "SELECT COUNT(*) FROM network_logs";
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            return rs.next() ? rs.getInt(1) : 0;
        } catch (SQLException e) { return 0; }
    }

    // ----------------------------------------------------------------
    // QoS SIMULATION
    // ----------------------------------------------------------------

    /**
     * Returns QoS priority score for a given protocol.
     * Higher = more bandwidth allocation.
     */
    public int getQosPriority(String protocol) {
        return switch (protocol) {
            case "HTTPS", "HTTP" -> 10;
            case "SSH"           -> 8;
            case "FTP"           -> 5;
            case "DNS"           -> 9;
            case "P2P"           -> 1;
            default              -> 5;
        };
    }

    /**
     * Simulates QoS bandwidth allocation across active sessions.
     * Returns [ip, protocol, allocated_bandwidth_mb].
     */
    public List<Object[]> simulateQosAllocation() {
        List<Object[]> allocations = new ArrayList<>();
        List<NetworkLog> activeLogs = getRecentLogs(20);
        double totalCapacity = 10_000.0; // 10 GB total campus bandwidth
        double totalPriority = activeLogs.stream()
                .filter(l -> l.getStatus() == NetworkLog.Status.ACTIVE)
                .mapToDouble(l -> getQosPriority(l.getProtocol()))
                .sum();
        if (totalPriority == 0) totalPriority = 1;

        for (NetworkLog log : activeLogs) {
            if (log.getStatus() == NetworkLog.Status.ACTIVE) {
                double allocation = (getQosPriority(log.getProtocol()) / totalPriority) * totalCapacity;
                allocations.add(new Object[]{log.getIpAddress(), log.getProtocol(),
                        Math.round(allocation * 10.0) / 10.0});
            }
        }
        return allocations;
    }

    // ----------------------------------------------------------------
    // Helpers
    // ----------------------------------------------------------------

    private void persistNetworkLog(NetworkLog log) {
        String sql = "INSERT INTO network_logs (ip_address, bandwidth_used, priority, protocol, status) VALUES (?,?,?,?,?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, log.getIpAddress());
            ps.setDouble(2, log.getBandwidthUsed());
            ps.setString(3, log.getPriority().name());
            ps.setString(4, log.getProtocol());
            ps.setString(5, log.getStatus().name());
            ps.executeUpdate();
        } catch (SQLException e) {
            logger.error("NETWORK", "Persist log error: " + e.getMessage());
        }
    }

    private void updateStats(double bandwidth, String status) {
        totalBandwidthMB += bandwidth;
        if ("ACTIVE".equals(status)) activeUsers++;
        else if ("BLOCKED".equals(status)) blockedUsers++;
    }

    private String generateRandomIP() {
        return "192.168." + (random.nextInt(5) + 1) + "." + (random.nextInt(254) + 1);
    }

    private NetworkLog mapLog(ResultSet rs) throws SQLException {
        NetworkLog log = new NetworkLog();
        log.setId(rs.getInt("id"));
        log.setIpAddress(rs.getString("ip_address"));
        log.setBandwidthUsed(rs.getDouble("bandwidth_used"));
        log.setPriority(NetworkLog.Priority.valueOf(rs.getString("priority")));
        log.setProtocol(rs.getString("protocol"));
        log.setStatus(NetworkLog.Status.valueOf(rs.getString("status")));
        Timestamp ts = rs.getTimestamp("log_time");
        if (ts != null) log.setLogTime(ts.toLocalDateTime());
        log.setUsername(rs.getString("username"));
        return log;
    }
}
