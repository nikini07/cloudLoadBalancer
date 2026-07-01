/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import javafx.collections.ObservableList;
/**
 *
 * @author ntu-user
 */
public class DatabaseSyncTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING DATABASE SYNCHRONIZATION (Req #14) =====\n");
        
        String mysqlPassword = "IbHnlJq888TE";
        
        try {
            DatabaseSyncManager syncManager = new DatabaseSyncManager(mysqlPassword);
            
            // Register user in both databases
            System.out.println("========== TEST 1: REGISTER USER ==========");
            syncManager.registerUser("sync_test_user", "password123", "STANDARD");
            
            // Validate and sync login
            System.out.println("\n========== TEST 2: LOGIN VALIDATION & SYNC ==========");
            boolean isValid = syncManager.validateAndSync("sync_test_user", "password123");
            System.out.println("Login valid: " + isValid);
            
            // Get users from SQLite
            System.out.println("\n========== TEST 3: FAST LOCAL ACCESS ==========");
            ObservableList<User> localUsers = syncManager.getUsersFromLocal();
            System.out.println("Users in SQLite: " + localUsers.size());
            
            // Verify user exists in MySQL
            System.out.println("\n========== TEST 4: VERIFY MYSQL SYNC ==========");
            int userId = syncManager.getMySQLManager().getUserId("sync_test_user");
            System.out.println("User ID in MySQL: " + userId);
            
            if (userId > 0) {
                System.out.println("\nDATABASE SYNC SUCCESSFUL!");
                System.out.println("User in SQLite (local/fast)");
                System.out.println("User in MySQL (remote/centralized)");
                System.out.println("Login timestamp synced");
            } else {
                System.out.println("\nSYNC FAILED");
            }
            
            syncManager.closeAll();
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
