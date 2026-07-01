/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.network;

import java.io.*;
import com.jcraft.jsch.ChannelSftp;
import com.jcraft.jsch.JSch;
import com.jcraft.jsch.Session;
import com.jcraft.jsch.SftpException;

/**
 * @author ntu-user
 */
public class FileServerConnector {
    private String host;
    private int port;
    private String username;
    private String password;
    
    public FileServerConnector(String host, int port, String username, String password) {
        this.host = host;
        this.port = port;
        this.username = username;
        this.password = password;
        System.out.println("FileServerConnector initialized for " + host + ":" + port);
    }
    
    /**
     * Transfer file to remote server using SCP
     * @param localPath Path to local file
     * @param remotePath Destination path on remote server
     * @return true if successful
     */
    public boolean transferFile(String localPath, String remotePath) {
        try {
            JSch jsch = new JSch();
            Session session = jsch.getSession(username, host, port);
            session.setPassword(password);
            session.setConfig("StrictHostKeyChecking", "no");
            
            System.out.println("Connecting to " + host + "...");
            session.connect();
            System.out.println("Connected");
            
            // Use SFTP channel
            ChannelSftp channelSftp = (ChannelSftp) session.openChannel("sftp");
            channelSftp.connect();
            
            String remoteDir = remotePath.substring(0, remotePath.lastIndexOf('/'));
            createRemoteDirectory(channelSftp, remoteDir);
            
            System.out.println("Transferring " + localPath + " → " + remotePath);
            channelSftp.put(localPath, remotePath);
            System.out.println("Transfer complete");
            
            channelSftp.disconnect();
            session.disconnect();
            
            return true;
            
        } catch (Exception e) {
            System.err.println("Transfer failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
    /**
    * Create remote directory structure
    */
    private void createRemoteDirectory(ChannelSftp sftp, String path) {
        try {
            // Try to create the directory
            String[] dirs = path.split("/");
            String currentPath = "";

            for (String dir : dirs) {
                if (dir.isEmpty()) continue;

                currentPath += "/" + dir;

                try {
                    sftp.mkdir(currentPath);
                    System.out.println("Created directory: " + currentPath);
                } catch (SftpException e) {
                    // Directory might already exist - that's OK
                    if (e.id != ChannelSftp.SSH_FX_FAILURE) {
                        // Only log if it's not "already exists" error
                        System.out.println("  Directory exists: " + currentPath);
                    }
                }
            }
        } catch (Exception e) {
            System.err.println("Warning: Could not create directory " + path + ": " + e.getMessage());
        }
    }

    
    /**
     * Retrieve file from remote server
     * @param remotePath Path to file on remote server
     * @return File content as byte array
     */
    public byte[] retrieveFile(String remotePath) {
        try {
            JSch jsch = new JSch();
            Session session = jsch.getSession(username, host, port);
            session.setPassword(password);
            session.setConfig("StrictHostKeyChecking", "no");
            session.connect();
            
            ChannelSftp channelSftp = (ChannelSftp) session.openChannel("sftp");
            channelSftp.connect();
            
            System.out.println("Retrieving " + remotePath + " from " + host);
            InputStream is = channelSftp.get(remotePath);
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            byte[] buffer = new byte[1024];
            int bytesRead;
            
            while ((bytesRead = is.read(buffer)) != -1) {
                baos.write(buffer, 0, bytesRead);
            }
            
            System.out.println("Retrieved " + baos.size() + " bytes");
            
            channelSftp.disconnect();
            session.disconnect();
            
            return baos.toByteArray();
            
        } catch (Exception e) {
            System.err.println("Retrieval failed: " + e.getMessage());
            e.printStackTrace();
            return null;
        }
    }
    
    /**
     * Check if server is reachable (Health Check)
     */
    public boolean isServerHealthy() {
        try {
            JSch jsch = new JSch();
            Session session = jsch.getSession(username, host, port);
            session.setPassword(password);
            session.setConfig("StrictHostKeyChecking", "no");
            session.setTimeout(5000); // 5 second timeout
            
            session.connect();
            boolean healthy = session.isConnected();
            session.disconnect();
            
            return healthy;
            
        } catch (Exception e) {
            return false;
        }
    }
    
    public boolean deleteFile(String remotePath) {
        try {
            JSch jsch = new JSch();
            Session session = jsch.getSession(username, host, port);
            session.setPassword(password);
            session.setConfig("StrictHostKeyChecking", "no");
            session.connect();

            ChannelSftp channelSftp = (ChannelSftp) session.openChannel("sftp");
            channelSftp.connect();

            channelSftp.rm(remotePath);

            channelSftp.disconnect();
            session.disconnect();
            return true;
        } catch (Exception e) {
            System.err.println("Delete failed: " + e.getMessage());
            e.printStackTrace();
            return false;
        }
    }
    
}
