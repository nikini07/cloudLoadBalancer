/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

/**
 *
 * @author ntu-user
 */
public class SessionData {
    private final String username;
    private final String role;
    private final int mysqlUserId;

    public SessionData(String username, String role, int mysqlUserId) {
        this.username = username;
        this.role = role;
        this.mysqlUserId = mysqlUserId;
    }

    public String getUsername() {
        return username;
    }

    public String getRole() {
        return role;
    }

    public int getMysqlUserId() {
        return mysqlUserId;
    }
    
}
