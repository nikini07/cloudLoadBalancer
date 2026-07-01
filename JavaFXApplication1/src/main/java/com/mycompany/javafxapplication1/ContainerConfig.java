/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * @author ntu-user
 */
public class ContainerConfig {
    public static final String DEFAULT_MQTT_BROKER = "tcp://mqtt-broker:1883";
    public static final String DEFAULT_ENCRYPTION_KEY = "COMP20081SecretKey";
    public static final String DEFAULT_SSH_USER = "ntu-user";
    public static final String DEFAULT_SSH_PASS = "ntu-user";
    public static final int DEFAULT_SSH_PORT = 22;

    private ContainerConfig() {}

    public static String mqttBroker() {
        String env = System.getenv("MQTT_BROKER");
        return env != null && !env.isBlank() ? env : DEFAULT_MQTT_BROKER;
    }

    public static String encryptionKey() {
        String env = System.getenv("ENCRYPTION_KEY");
        return env != null && !env.isBlank() ? env : DEFAULT_ENCRYPTION_KEY;
    }

    public static String sshUser() {
        String env = System.getenv("FILE_SERVER_USER");
        return env != null && !env.isBlank() ? env : DEFAULT_SSH_USER;
    }

    public static String sshPass() {
        String env = System.getenv("FILE_SERVER_PASS");
        return env != null && !env.isBlank() ? env : DEFAULT_SSH_PASS;
    }

    public static int sshPort() {
        String env = System.getenv("FILE_SERVER_PORT");
        if (env != null && !env.isBlank()) {
            try {
                return Integer.parseInt(env.trim());
            } catch (NumberFormatException e) {
                // fallback to default
            }
        }
        return DEFAULT_SSH_PORT;
    }
    
    public static String partitionHost() {
        String env = System.getenv("PARTITION_HOST");
        return env != null && !env.isBlank() ? env : "dockercompose-File-Partitioning-Container-1";
    }

    /**
     * Comma-separated hostnames in FILE_SERVERS env var.
     */
    public static List<String> fileServers() {
        String env = System.getenv("FILE_SERVERS");
        if (env != null && !env.isBlank()) {
            String[] parts = env.split(",");
            List<String> servers = new ArrayList<>();
            for (String p : parts) {
                String s = p.trim();
                if (!s.isEmpty()) {
                    servers.add(s);
                }
            }
            if (!servers.isEmpty()) {
                return servers;
            }
        }
        return Arrays.asList(
            "dockercompose-File-Server1-Container-1",
            "dockercompose-File-Server2-Container-1"
        );
    }
    
}
