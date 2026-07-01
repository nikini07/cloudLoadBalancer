/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

import com.mycompany.javafxapplication1.services.FilePartitionService;

/**
 *
 * @author ntu-user
 */
public class FilePartitionMain {
    public static void main(String[] args) throws Exception {
        String broker = ContainerConfig.mqttBroker();
        String encryptionKey = ContainerConfig.encryptionKey();

        FilePartitionService partitionService = new FilePartitionService(encryptionKey, broker);

        for (String host : ContainerConfig.fileServers()) {
            partitionService.registerFileServer(
                host,
                ContainerConfig.sshPort(),
                ContainerConfig.sshUser(),
                ContainerConfig.sshPass()
            );
        }

        System.out.println("File Partition Service running on " + broker);
        System.out.println("Registered file servers: " + ContainerConfig.fileServers());

        // Keep process alive
        Thread.currentThread().join();
    }
    
}
