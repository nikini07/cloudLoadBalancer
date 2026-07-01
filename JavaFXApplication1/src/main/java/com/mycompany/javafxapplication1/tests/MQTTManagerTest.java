/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.network.MQTTManager;
import org.json.JSONObject;

/**
 *
 * @author ntu-user
 */
public class MQTTManagerTest {
    
    public static void main(String[] args) {
        System.out.println("===== TESTING MQTT MANAGER =====\n");
        
        try {
            // Initialize MQTT Manager
            MQTTManager mqtt = new MQTTManager("tcp://mqtt-broker:1883", "TestClient");
            
            // TEST 1: Subscribe to topic
            System.out.println("========== TEST 1: SUBSCRIBE ==========");
            mqtt.subscribe("test/topic", (message) -> {
                System.out.println("Received message:");
                System.out.println("  " + message.toString(2));
            });
            
            // TEST 2: Publish message
            System.out.println("\n========== TEST 2: PUBLISH ==========");
            JSONObject testMessage = new JSONObject();
            testMessage.put("test_field", "Hello MQTT");
            testMessage.put("timestamp", System.currentTimeMillis());
            testMessage.put("from", "MQTTManagerTest");
            
            mqtt.publish("test/topic", testMessage);
            
            // Wait to receive
            Thread.sleep(2000);
            
            // TEST 3: Connection status
            System.out.println("\n========== TEST 3: STATUS ==========");
            JSONObject status = mqtt.getStatus();
            System.out.println(status.toString(2));
            
            if (status.getBoolean("connected")) {
                System.out.println("\nMQTT MANAGER TEST PASSED!");
            }
            
            // Cleanup
            mqtt.close();
            
        } catch (Exception e) {
            System.out.println("\nTEST FAILED");
            e.printStackTrace();
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
}
