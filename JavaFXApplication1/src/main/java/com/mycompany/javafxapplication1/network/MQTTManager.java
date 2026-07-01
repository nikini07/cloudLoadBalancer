/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.network;

import org.eclipse.paho.client.mqttv3.*;
import java.util.*;
import java.util.function.Consumer;
import org.json.JSONObject;

/**
 * 
 * @author ntu-user
 */
public class MQTTManager {
    
    private MqttClient client;
    private String brokerUrl;
    private String clientId;
    private Map<String, Consumer<JSONObject>> subscribers;
    
    //Constructor
    public MQTTManager(String brokerUrl, String clientId) throws MqttException {
        this.brokerUrl = brokerUrl;
        this.clientId = clientId;
        this.subscribers = new HashMap<>();
        
        // Create MQTT client
        this.client = new MqttClient(brokerUrl, clientId);
        
        // Configure connection options
        MqttConnectOptions options = new MqttConnectOptions();
        options.setCleanSession(true);
        options.setAutomaticReconnect(true);
        options.setConnectionTimeout(10);
        options.setKeepAliveInterval(30);
        
        // Connect
        client.connect(options);
        
        System.out.println("MQTT connected: " + brokerUrl + " (client: " + clientId + ")");
    }
    
    //Publish message to topic
    public void publish(String topic, JSONObject message, int qos) throws MqttException {
        if (!client.isConnected()) {
            System.err.println("MQTT not connected - reconnecting...");
            client.reconnect();
        }
        
        MqttMessage mqttMessage = new MqttMessage(message.toString().getBytes());
        mqttMessage.setQos(qos);
        
        client.publish(topic, mqttMessage);
        
        System.out.println("Published to " + topic + ": " + message.toString());
    }
    
    //Publish message with default QoS 1
    public void publish(String topic, JSONObject message) throws MqttException {
        publish(topic, message, 1);
    }
    
    // Subscribe to topic with JSON handler
    public void subscribe(String topic, Consumer<JSONObject> handler) throws MqttException {
        subscribers.put(topic, handler);
        
        client.subscribe(topic, (t, message) -> {
            try {
                String payload = new String(message.getPayload());
                JSONObject json = new JSONObject(payload);
                
                System.out.println("Received from " + t + ": " + payload);
                
                // Call handler
                handler.accept(json);
                
            } catch (Exception e) {
                System.err.println("Error processing message from " + t + ": " + e.getMessage());
                e.printStackTrace();
            }
        });
        
        System.out.println("Subscribed to: " + topic);
    }
    
    //Unsubscribe from topic
    public void unsubscribe(String topic) throws MqttException {
        client.unsubscribe(topic);
        subscribers.remove(topic);
        System.out.println("Unsubscribed from: " + topic);
    }
    
    // Check if connected
    public boolean isConnected() {
        return client.isConnected();
    }
    
    //Get connection status as JSON
    public JSONObject getStatus() {
        JSONObject status = new JSONObject();
        status.put("connected", client.isConnected());
        status.put("broker", brokerUrl);
        status.put("client_id", clientId);
        status.put("subscriptions", subscribers.keySet());
        return status;
    }
    
    //Disconnect and cleanup
    public void disconnect() {
        try {
            if (client.isConnected()) {
                client.disconnect();
                System.out.println("MQTT disconnected");
            }
        } catch (MqttException e) {
            System.err.println("Error disconnecting: " + e.getMessage());
        }
    }
    
    //Close connection
    public void close() {
        disconnect();
        try {
            client.close();
        } catch (MqttException e) {
            System.err.println("Error closing: " + e.getMessage());
        }
    }
}
