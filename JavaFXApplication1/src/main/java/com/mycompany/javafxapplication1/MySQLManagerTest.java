/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.util.List;

/**
 *
 * @author ntu-user
 */
public class MySQLManagerTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING MYSQL MANAGER =====\n");
        
        String mysqlPassword = "IbHnlJq888TE";
        
        try {
            MySQLManager mysql = new MySQLManager(mysqlPassword);
            
            // TEST 1: Add users
            System.out.println("========== TEST 1: USER MANAGEMENT ==========");
            int user1Id = mysql.addUser("test_user1", "hashedpass123", "STANDARD");
            int user2Id = mysql.addUser("test_user2", "hashedpass456", "STANDARD");
            int adminId = mysql.addUser("test_admin", "hashedpassadmin", "ADMIN");
            
            System.out.println("Users created: " + user1Id + ", " + user2Id + ", " + adminId);
            
            // TEST 2: Add file metadata
            System.out.println("\n========== TEST 2: FILE METADATA ==========");
            int fileId = mysql.addFileMetadata("test_document.pdf", 2048576, user1Id, 3, true);
            System.out.println("File metadata added, ID: " + fileId);
            
            // Add chunk info
            mysql.addChunkInfo(fileId, 0, 1048576, "Files-Server1-Container", "crc123", "/home/ntu-user/storage/chunk0");
            mysql.addChunkInfo(fileId, 1, 1048576, "Files-Server2-Container", "crc456", "/home/ntu-user/storage/chunk1");
            mysql.addChunkInfo(fileId, 2, 1048576, "Files-Server1-Container", "crc789", "/home/ntu-user/storage/chunk2");
            
            // TEST 3: ACLs (Req #4)
            System.out.println("\n========== TEST 3: ACCESS CONTROL LISTS (Req #4) ==========");
            mysql.grantPermission(fileId, user2Id, "READ", user1Id);
            
            boolean canRead = mysql.hasPermission(fileId, user2Id, "READ");
            boolean canWrite = mysql.hasPermission(fileId, user2Id, "WRITE");
            
            System.out.println("User2 can READ file: " + canRead);
            System.out.println("User2 can WRITE file: " + canWrite);
            
            // Grant write permission
            mysql.grantPermission(fileId, user2Id, "READ_WRITE", user1Id);
            canWrite = mysql.hasPermission(fileId, user2Id, "WRITE");
            System.out.println("User2 can WRITE after permission update: " + canWrite);
            
            // TEST 4: File Sharing (Req #5)
            System.out.println("\n========== TEST 4: FILE SHARING (Req #5) ==========");
            mysql.shareFile(fileId, user1Id, user2Id, true, false);
            
            List<SharedFileInfo> sharedFiles = mysql.getSharedWithMe(user2Id);
            System.out.println("Files shared with User2: " + sharedFiles.size());
            for (SharedFileInfo file : sharedFiles) {
                System.out.println("  - " + file.getFileName() + " from " + file.getOwnerName() +
                                 " (Read: " + file.canRead() + ", Write: " + file.canWrite() + ")");
            }
            
            // TEST 5: Audit Log (Req #15)
            System.out.println("\n========== TEST 5: AUDIT LOG (Req #15) ==========");
            List<AuditEntry> auditLog = mysql.getUserAuditLog(user1Id, 10);
            System.out.println("Recent actions by User1:");
            for (AuditEntry entry : auditLog) {
                System.out.println("  " + entry);
            }
            
            // TEST 6: Get user files
            System.out.println("\n========== TEST 6: RETRIEVE USER FILES ==========");
            List<FileMetadata> userFiles = mysql.getUserFiles(user1Id);
            System.out.println("User1's files: " + userFiles.size());
            for (FileMetadata file : userFiles) {
                System.out.println("  - " + file.getFileName() + " (" + file.getOriginalSize() + " bytes, " +
                                 file.getChunkCount() + " chunks)");
            }
            
            // TEST 7: Get chunk locations
            System.out.println("\n========== TEST 7: CHUNK LOCATIONS ==========");
            List<ChunkLocation> chunks = mysql.getChunkLocations(fileId);
            System.out.println("Chunks for file " + fileId + ":");
            for (ChunkLocation chunk : chunks) {
                System.out.println("  Chunk " + chunk.getChunkIndex() + ": " + 
                                 chunk.getServerLocation() + " - " + chunk.getStoragePath());
            }
            
            System.out.println("\nALL MYSQL TESTS PASSED!");
            
            // Cleanup
            mysql.deleteFile(fileId, user1Id);
            mysql.close();
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
