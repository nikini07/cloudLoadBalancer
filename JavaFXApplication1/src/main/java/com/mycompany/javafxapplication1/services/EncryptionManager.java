/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import javax.crypto.*;
import javax.crypto.spec.SecretKeySpec;
import java.security.*;
import java.util.Arrays;

/**
 * @author ntu-user
 */
public class EncryptionManager {
    private SecretKey secretKey;
    
    /**
     * Constructor - Generate AES key from password
     */
    public EncryptionManager(String password) throws Exception {
        // Generate AES key from password (similar to Week 9 salt/hash approach)
        byte[] key = password.getBytes();
        MessageDigest sha = MessageDigest.getInstance("SHA-256");
        key = sha.digest(key);
        key = Arrays.copyOf(key, 16); // Use first 128 bits for AES-128
        this.secretKey = new SecretKeySpec(key, "AES");
        
        System.out.println("Encryption key generated from password");
    }
    
    /**
     * Encrypt file chunk or data
     * @param data Raw data to encrypt
     * @return Encrypted data
     */
    public byte[] encryptData(byte[] data) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.ENCRYPT_MODE, secretKey);
        byte[] encrypted = cipher.doFinal(data);
        
        System.out.println("Encrypted " + data.length + " bytes → " + encrypted.length + " bytes");
        return encrypted;
    }
    
    /**
     * Decrypt file chunk or data
     * @param encryptedData Encrypted data
     * @return Decrypted original data
     */
    public byte[] decryptData(byte[] encryptedData) throws Exception {
        Cipher cipher = Cipher.getInstance("AES");
        cipher.init(Cipher.DECRYPT_MODE, secretKey);
        byte[] decrypted = cipher.doFinal(encryptedData);
        
        System.out.println("Decrypted " + encryptedData.length + " bytes → " + decrypted.length + " bytes");
        return decrypted;
    }
    
}
