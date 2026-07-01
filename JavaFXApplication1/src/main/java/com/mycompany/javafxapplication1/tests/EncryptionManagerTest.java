/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.services.EncryptionManager;

/**
 *
 * @author ntu-user
 */
public class EncryptionManagerTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING ENCRYPTION MANAGER =====\n");
        
        try {
            String password = "MySecretKey123";
            EncryptionManager encryptor = new EncryptionManager(password);
            
            // Test data
            String originalMessage = "Hello COMP20081! This is confidential data.";
            System.out.println("Original message: " + originalMessage);
            System.out.println("Original length: " + originalMessage.length() + " chars\n");
            
            // Encrypt
            System.out.println("--- ENCRYPTING ---");
            byte[] encrypted = encryptor.encryptData(originalMessage.getBytes());
            System.out.println("Encrypted (base64): " + java.util.Base64.getEncoder().encodeToString(encrypted));
            
            // Decrypt
            System.out.println("\n--- DECRYPTING ---");
            byte[] decrypted = encryptor.decryptData(encrypted);
            String decryptedMessage = new String(decrypted);
            
            // Verify
            System.out.println("\nDecrypted message: " + decryptedMessage);
            
            if (originalMessage.equals(decryptedMessage)) {
                System.out.println("\nSUCCESS! Encryption/Decryption works perfectly!");
            } else {
                System.out.println("\nFAILED! Messages don't match");
            }
            
        } catch (Exception e) {
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
