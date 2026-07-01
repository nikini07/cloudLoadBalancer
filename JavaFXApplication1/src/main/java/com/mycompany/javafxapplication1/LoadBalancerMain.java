/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import com.mycompany.javafxapplication1.services.LoadBalancerService;

/**
 *
 * @author ntu-user
 */
public class LoadBalancerMain {
    public static void main(String[] args) throws Exception {
        String algorithm = args != null && args.length > 0 ? args[0] : "FCFS";
        String broker = ContainerConfig.mqttBroker();

        LoadBalancerService service = new LoadBalancerService(algorithm, broker);
        System.out.println("Load Balancer running with " + algorithm + " on " + broker);

        // Keep process alive
        Thread.currentThread().join();
    }
    
}
