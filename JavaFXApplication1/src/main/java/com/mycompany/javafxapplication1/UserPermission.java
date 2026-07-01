/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.sql.Timestamp;

/**
 * @author ntu-user
 */
public class UserPermission {
    private int userId;
    private String username;
    private String permission;
    private Timestamp grantedAt;

    public UserPermission(int userId, String username, String permission, Timestamp grantedAt) {
        this.userId = userId;
        this.username = username;
        this.permission = permission;
        this.grantedAt = grantedAt;
    }

    public int getUserId() { return userId; }
    public String getUsername() { return username; }
    public String getPermission() { return permission; }
    public Timestamp getGrantedAt() { return grantedAt; }
}
