/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.sql.Timestamp;

/**
 * @author ntu-user
 */
public class AuditEntry {
    private String action;
    private String resourceType;
    private int resourceId;
    private String details;
    private Timestamp timestamp;

    public AuditEntry(String action, String resourceType, int resourceId,
                      String details, Timestamp timestamp) {
        this.action = action;
        this.resourceType = resourceType;
        this.resourceId = resourceId;
        this.details = details;
        this.timestamp = timestamp;
    }

    public String getAction() { return action; }
    public String getResourceType() { return resourceType; }
    public int getResourceId() { return resourceId; }
    public String getDetails() { return details; }
    public Timestamp getTimestamp() { return timestamp; }

    @Override
    public String toString() {
        return timestamp + " - " + action + " on " + resourceType + " #" + resourceId +
               " (" + details + ")";
    }
}

