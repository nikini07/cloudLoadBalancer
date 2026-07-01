/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * @author ntu-user
 */
public class MySQLManager {

    private String url = "jdbc:mysql://lamp-server:3306/comp20081_cloud?useSSL=false&allowPublicKeyRetrieval=true";
    private String username = "admin";
    private String password = "IbHnlJq888TE";
    private Connection connection;

    public MySQLManager(String mysqlPassword) throws SQLException {
        this.password = mysqlPassword;
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("MySQL driver not found", e);
        }
        this.connection = DriverManager.getConnection(url, username, password);
        System.out.println("Connected to MySQL database");
    }


    // ==================== USER MANAGEMENT ====================

    public int addUser(String username, String passwordHash, String role) throws SQLException {
        String sql = "INSERT INTO users (username, password_hash, role) VALUES (?, ?, ?)";
        PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        stmt.setString(1, username);
        stmt.setString(2, passwordHash);
        stmt.setString(3, role);
        stmt.executeUpdate();

        ResultSet rs = stmt.getGeneratedKeys();
        if (rs.next()) {
            int userId = rs.getInt(1);
            logAction(userId, "USER_CREATED", "users", userId, "User registered");
            return userId;
        }
        return -1;
    }

    public int getUserId(String username) throws SQLException {
        String sql = "SELECT id FROM users WHERE username = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, username);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("id");
        }
        return -1;
    }

    public void updateLastLogin(int userId) throws SQLException {
        String sql = "UPDATE users SET last_login = CURRENT_TIMESTAMP WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, userId);
        stmt.executeUpdate();
    }

    public List<UserInfo> getAllUsers() throws SQLException {
        List<UserInfo> users = new ArrayList<>();
        String sql = "SELECT id, username, role, last_login FROM users ORDER BY username";
        PreparedStatement stmt = connection.prepareStatement(sql);
        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            users.add(new UserInfo(
                rs.getInt("id"),
                rs.getString("username"),
                rs.getString("role"),
                rs.getTimestamp("last_login")
            ));
        }
        return users;
    }

    public void updateUserRole(int userId, String role) throws SQLException {
        String sql = "UPDATE users SET role = ? WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, role);
        stmt.setInt(2, userId);
        stmt.executeUpdate();
        logAction(userId, "ROLE_UPDATED", "users", userId, "Role set to " + role);
    }

    public void updateUserPassword(int userId, String passwordHash) throws SQLException {
        String sql = "UPDATE users SET password_hash = ? WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, passwordHash);
        stmt.setInt(2, userId);
        stmt.executeUpdate();
        logAction(userId, "PASSWORD_UPDATED", "users", userId, "Password updated");
    }

    public void updateUsername(int userId, String newUsername) throws SQLException {
        String sql = "UPDATE users SET username = ? WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setString(1, newUsername);
        stmt.setInt(2, userId);
        stmt.executeUpdate();
        logAction(userId, "USERNAME_UPDATED", "users", userId, "Username updated");
    }

    public void deleteUser(int userId) throws SQLException {
        String sql = "DELETE FROM users WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, userId);
        stmt.executeUpdate();
        logAction(userId, "USER_DELETED", "users", userId, "User deleted");
    }

    // ==================== FILE METADATA MANAGEMENT ====================

    public int addFileMetadata(String fileName, long originalSize, int ownerId,
                               int chunkCount, boolean isEncrypted) throws SQLException {
        String sql = "INSERT INTO files (file_name, original_size, owner_id, chunk_count, is_encrypted) " +
                "VALUES (?, ?, ?, ?, ?)";
        PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
        stmt.setString(1, fileName);
        stmt.setLong(2, originalSize);
        stmt.setInt(3, ownerId);
        stmt.setInt(4, chunkCount);
        stmt.setBoolean(5, isEncrypted);
        stmt.executeUpdate();

        ResultSet rs = stmt.getGeneratedKeys();
        if (rs.next()) {
            int fileId = rs.getInt(1);
            logAction(ownerId, "FILE_UPLOADED", "files", fileId,
                    "File: " + fileName + ", Size: " + originalSize);
            return fileId;
        }
        return -1;
    }

    public void updateFileMetadata(int fileId, long originalSize, int chunkCount) throws SQLException {
        String sql = "UPDATE files SET original_size = ?, chunk_count = ? WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setLong(1, originalSize);
        stmt.setInt(2, chunkCount);
        stmt.setInt(3, fileId);
        stmt.executeUpdate();
    }

    public void addChunkInfo(int fileId, int chunkIndex, int chunkSize,
                             String serverLocation, String checksum, String storagePath)
            throws SQLException {
        String sql = "INSERT INTO file_chunks (file_id, chunk_index, chunk_size, " +
                "server_location, checksum, storage_path) VALUES (?, ?, ?, ?, ?, ?)";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        stmt.setInt(2, chunkIndex);
        stmt.setInt(3, chunkSize);
        stmt.setString(4, serverLocation);
        stmt.setString(5, checksum);
        stmt.setString(6, storagePath);
        stmt.executeUpdate();
    }

    public void deleteChunksForFile(int fileId) throws SQLException {
        String sql = "DELETE FROM file_chunks WHERE file_id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        stmt.executeUpdate();
    }

    public List<FileMetadata> getUserFiles(int userId) throws SQLException {
        List<FileMetadata> files = new ArrayList<>();
        String sql = "SELECT * FROM files WHERE owner_id = ? ORDER BY upload_date DESC";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, userId);
        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            FileMetadata file = new FileMetadata(
                rs.getInt("id"),
                rs.getString("file_name"),
                rs.getLong("original_size"),
                rs.getInt("chunk_count"),
                rs.getBoolean("is_encrypted"),
                rs.getTimestamp("upload_date")
            );
            files.add(file);
        }
        return files;
    }

    public FileMetadata getFileMetadataById(int fileId) throws SQLException {
        String sql = "SELECT * FROM files WHERE id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return new FileMetadata(
                rs.getInt("id"),
                rs.getString("file_name"),
                rs.getLong("original_size"),
                rs.getInt("chunk_count"),
                rs.getBoolean("is_encrypted"),
                rs.getTimestamp("upload_date")
            );
        }
        return null;
    }

    public int getFileIdByName(int ownerId, String fileName) throws SQLException {
        String sql = "SELECT id FROM files WHERE owner_id = ? AND file_name = ? ORDER BY upload_date DESC LIMIT 1";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, ownerId);
        stmt.setString(2, fileName);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            return rs.getInt("id");
        }
        return -1;
    }

    public List<ChunkLocation> getChunkLocations(int fileId) throws SQLException {
        List<ChunkLocation> chunks = new ArrayList<>();
        String sql = "SELECT * FROM file_chunks WHERE file_id = ? ORDER BY chunk_index";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        ResultSet rs = stmt.executeQuery();

        while (rs.next()) {
            ChunkLocation chunk = new ChunkLocation(
                rs.getInt("chunk_index"),
                rs.getString("server_location"),
                rs.getString("storage_path"),
                rs.getString("checksum"),
                rs.getInt("chunk_size")
            );
            chunks.add(chunk);
        }
        return chunks;
    }

    public void deleteFile(int fileId, int userId) throws SQLException {
        String sql = "DELETE FROM files WHERE id = ? AND owner_id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        stmt.setInt(2, userId);
        int deleted = stmt.executeUpdate();
        if (deleted > 0) {
            logAction(userId, "FILE_DELETED", "files", fileId, "File removed");
        }
    }

    // ==================== ACL & SHARING ====================

    public void grantPermission(int fileId, int userId, String permission, int grantedBy)
            throws SQLException {
        String checkSql = "SELECT id FROM file_permissions WHERE file_id = ? AND user_id = ?";
        PreparedStatement checkStmt = connection.prepareStatement(checkSql);
        checkStmt.setInt(1, fileId);
        checkStmt.setInt(2, userId);
        ResultSet rs = checkStmt.executeQuery();

        if (rs.next()) {
            String updateSql = "UPDATE file_permissions SET permission = ?, granted_by = ?, " +
                    "granted_at = CURRENT_TIMESTAMP WHERE file_id = ? AND user_id = ?";
            PreparedStatement updateStmt = connection.prepareStatement(updateSql);
            updateStmt.setString(1, permission);
            updateStmt.setInt(2, grantedBy);
            updateStmt.setInt(3, fileId);
            updateStmt.setInt(4, userId);
            updateStmt.executeUpdate();
        } else {
            String insertSql = "INSERT INTO file_permissions (file_id, user_id, permission, granted_by) " +
                    "VALUES (?, ?, ?, ?)";
            PreparedStatement insertStmt = connection.prepareStatement(insertSql);
            insertStmt.setInt(1, fileId);
            insertStmt.setInt(2, userId);
            insertStmt.setString(3, permission);
            insertStmt.setInt(4, grantedBy);
            insertStmt.executeUpdate();
        }
        logAction(grantedBy, "PERMISSION_GRANTED", "file_permissions", fileId,
                "User " + userId + " granted " + permission);
    }

    public boolean hasPermission(int fileId, int userId, String requiredPermission)
            throws SQLException {
        String ownerSql = "SELECT owner_id FROM files WHERE id = ?";
        PreparedStatement ownerStmt = connection.prepareStatement(ownerSql);
        ownerStmt.setInt(1, fileId);
        ResultSet ownerRs = ownerStmt.executeQuery();
        if (ownerRs.next() && ownerRs.getInt("owner_id") == userId) {
            return true;
        }

        String sql = "SELECT permission FROM file_permissions WHERE file_id = ? AND user_id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        stmt.setInt(2, userId);
        ResultSet rs = stmt.executeQuery();
        if (rs.next()) {
            String permission = rs.getString("permission");
            if (requiredPermission.equals("READ")) {
                return permission.contains("READ");
            } else if (requiredPermission.equals("WRITE")) {
                return permission.equals("WRITE") || permission.equals("READ_WRITE");
            }
        }
        return false;
    }

    public void revokePermission(int fileId, int userId, int revokedBy) throws SQLException {
        String sql = "DELETE FROM file_permissions WHERE file_id = ? AND user_id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        stmt.setInt(2, userId);
        int deleted = stmt.executeUpdate();
        if (deleted > 0) {
            logAction(revokedBy, "PERMISSION_REVOKED", "file_permissions", fileId,
                    "User " + userId + " access removed");
        }
    }

    public List<UserPermission> getFilePermissions(int fileId) throws SQLException {
        List<UserPermission> permissions = new ArrayList<>();
        String sql = "SELECT fp.*, u.username FROM file_permissions fp " +
                "JOIN users u ON fp.user_id = u.id WHERE fp.file_id = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            UserPermission perm = new UserPermission(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("permission"),
                rs.getTimestamp("granted_at")
            );
            permissions.add(perm);
        }
        return permissions;
    }

    public void shareFile(int fileId, int sharedBy, int sharedWith,
                          boolean canRead, boolean canWrite) throws SQLException {
        String shareSql = "INSERT INTO shared_files (file_id, shared_by, shared_with, can_read, can_write) " +
                "VALUES (?, ?, ?, ?, ?) " +
                "ON DUPLICATE KEY UPDATE can_read = ?, can_write = ?";
        PreparedStatement shareStmt = connection.prepareStatement(shareSql);
        shareStmt.setInt(1, fileId);
        shareStmt.setInt(2, sharedBy);
        shareStmt.setInt(3, sharedWith);
        shareStmt.setBoolean(4, canRead);
        shareStmt.setBoolean(5, canWrite);
        shareStmt.setBoolean(6, canRead);
        shareStmt.setBoolean(7, canWrite);
        shareStmt.executeUpdate();

        String permission = canWrite ? "READ_WRITE" : "READ";
        grantPermission(fileId, sharedWith, permission, sharedBy);

        logAction(sharedBy, "FILE_SHARED", "shared_files", fileId,
                "Shared with user " + sharedWith);
    }

    public List<SharedFileInfo> getSharedWithMe(int userId) throws SQLException {
        List<SharedFileInfo> files = new ArrayList<>();
        String sql = "SELECT sf.*, f.file_name, f.original_size, u.username as owner_name " +
                "FROM shared_files sf " +
                "JOIN files f ON sf.file_id = f.id " +
                "JOIN users u ON f.owner_id = u.id " +
                "WHERE sf.shared_with = ? ORDER BY sf.share_date DESC";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, userId);
        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            SharedFileInfo file = new SharedFileInfo(
                rs.getInt("file_id"),
                rs.getString("file_name"),
                rs.getLong("original_size"),
                rs.getString("owner_name"),
                rs.getBoolean("can_read"),
                rs.getBoolean("can_write"),
                rs.getTimestamp("share_date")
            );
            files.add(file);
        }
        return files;
    }

    public void unshareFile(int fileId, int sharedWith, int unsharedBy) throws SQLException {
        String sql = "DELETE FROM shared_files WHERE file_id = ? AND shared_with = ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, fileId);
        stmt.setInt(2, sharedWith);
        stmt.executeUpdate();
        revokePermission(fileId, sharedWith, unsharedBy);
        logAction(unsharedBy, "FILE_UNSHARED", "shared_files", fileId,
                "Unshared from user " + sharedWith);
    }

    // ==================== AUDIT LOGGING ====================

    private void logAction(int userId, String action, String resourceType,
                           int resourceId, String details) {
        try {
            String sql = "INSERT INTO audit_log (user_id, action, resource_type, resource_id, details) " +
                    "VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = connection.prepareStatement(sql);
            stmt.setInt(1, userId);
            stmt.setString(2, action);
            stmt.setString(3, resourceType);
            stmt.setInt(4, resourceId);
            stmt.setString(5, details);
            stmt.executeUpdate();
        } catch (SQLException e) {
            System.err.println("Failed to log action: " + e.getMessage());
        }
    }

    public void logUserAction(int userId, String action, String resourceType, int resourceId, String details) {
        logAction(userId, action, resourceType, resourceId, details);
    }

    public List<AuditEntry> getUserAuditLog(int userId, int limit) throws SQLException {
        List<AuditEntry> entries = new ArrayList<>();
        String sql = "SELECT * FROM audit_log WHERE user_id = ? " +
                "ORDER BY timestamp DESC LIMIT ?";
        PreparedStatement stmt = connection.prepareStatement(sql);
        stmt.setInt(1, userId);
        stmt.setInt(2, limit);
        ResultSet rs = stmt.executeQuery();
        while (rs.next()) {
            AuditEntry entry = new AuditEntry(
                rs.getString("action"),
                rs.getString("resource_type"),
                rs.getInt("resource_id"),
                rs.getString("details"),
                rs.getTimestamp("timestamp")
            );
            entries.add(entry);
        }
        return entries;
    }

    public void close() throws SQLException {
        if (connection != null && !connection.isClosed()) {
            connection.close();
        }
    }
}
