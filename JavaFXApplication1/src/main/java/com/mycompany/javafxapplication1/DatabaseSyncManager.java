/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import javafx.collections.ObservableList;
import java.security.spec.InvalidKeySpecException;
import java.sql.SQLException;

/**
 * 
 * @author ntu-user
 */
public class DatabaseSyncManager {
    
    private DB sqliteDB;
    private MySQLManager mysqlDB;
    
    public DatabaseSyncManager(String mysqlPassword) throws SQLException, ClassNotFoundException {
        this.sqliteDB = new DB();
        this.mysqlDB = new MySQLManager(mysqlPassword);
        System.out.println("Database Sync Manager initialized");
    }
    
    /**
     * Sync user from SQLite to MySQL
     */
    public int syncUserToMySQL(String username, String encryptedPassword, String role) 
                               throws SQLException {
        int mysqlUserId = mysqlDB.addUser(username, encryptedPassword, role);
        System.out.println("User synced to MySQL: " + username + " (ID: " + mysqlUserId + ")");
        return mysqlUserId;
    }
    
    /**
     * Sync user login 
     */
    public void syncUserLogin(String username) throws SQLException {
        int userId = mysqlDB.getUserId(username);
        if (userId > 0) {
            mysqlDB.updateLastLogin(userId);
            System.out.println("Login synced for: " + username);
        }
    }
    
    /**
     * Get all users from SQLite
     */
    public ObservableList<User> getUsersFromLocal() throws ClassNotFoundException {
        return sqliteDB.getDataFromTable();
    }
    
    /**
     * Validate user against SQLite
     */
    public boolean validateAndSync(String username, String password) 
                                  throws InvalidKeySpecException, ClassNotFoundException, SQLException {
        boolean isValid = sqliteDB.validateUser(username, password);
        
        if (isValid) {
            syncUserLogin(username);
        }
        
        return isValid;
    }
    
    /**
     * Add user to both databases
     */
    public void registerUser(String username, String password, String role) 
                            throws InvalidKeySpecException, ClassNotFoundException, SQLException {
        // Add to SQLite local
        sqliteDB.addDataToDB(username, password, role);
        
        // Add to MySQL remote with encrypted password
        String encryptedPassword = sqliteDB.generateSecurePassword(password);
        syncUserToMySQL(username, encryptedPassword, role);
        
        System.out.println("User registered in both databases: " + username);
    }

    public void updateUserRole(String username, String role) throws ClassNotFoundException, SQLException {
        sqliteDB.updateUserRole(username, role);
        int userId = mysqlDB.getUserId(username);
        if (userId > 0) {
            mysqlDB.updateUserRole(userId, role);
        }
    }

    public void updateUserPassword(String username, String newPassword) 
            throws InvalidKeySpecException, ClassNotFoundException, SQLException {
        sqliteDB.updateUserPassword(username, newPassword);
        int userId = mysqlDB.getUserId(username);
        if (userId > 0) {
            String encryptedPassword = sqliteDB.generateSecurePassword(newPassword);
            mysqlDB.updateUserPassword(userId, encryptedPassword);
        }
    }

    public void deleteUser(String username) throws ClassNotFoundException, SQLException {
        sqliteDB.deleteUser(username);
        int userId = mysqlDB.getUserId(username);
        if (userId > 0) {
            mysqlDB.deleteUser(userId);
        }
    }
    
    /**
     * Close all connections
     */
    public void closeAll() throws SQLException {
        mysqlDB.close();
    }
    
    /**
     * Get MySQL manager for direct access
     */
    public MySQLManager getMySQLManager() {
        return mysqlDB;
    }
    
    /**
     * Get SQLite DB for direct access
     */
    public DB getSQLiteDB() {
        return sqliteDB;
    }
    
}
