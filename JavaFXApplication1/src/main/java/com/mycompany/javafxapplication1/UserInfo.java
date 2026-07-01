/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */

package com.mycompany.javafxapplication1;

import java.sql.Timestamp;

/**
 * @author ntu-user
 */
public class UserInfo {
    private int id;
    private String username;
    private String role;
    private Timestamp lastLogin;

    public UserInfo(int id, String username, String role, Timestamp lastLogin) {
        this.id = id;
        this.username = username;
        this.role = role;
        this.lastLogin = lastLogin;
    }

    public int getId() { return id; }
    public String getUsername() { return username; }
    public String getRole() { return role; }
    public Timestamp getLastLogin() { return lastLogin; }
}

