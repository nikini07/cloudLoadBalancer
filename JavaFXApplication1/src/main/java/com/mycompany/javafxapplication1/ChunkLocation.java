/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1;

/**
 * @author ntu-user
 */
public class ChunkLocation {
    private int chunkIndex;
    private String serverLocation;
    private String storagePath;
    private String checksum;
    private int chunkSize;

    public ChunkLocation(int chunkIndex, String serverLocation, String storagePath,
                         String checksum, int chunkSize) {
        this.chunkIndex = chunkIndex;
        this.serverLocation = serverLocation;
        this.storagePath = storagePath;
        this.checksum = checksum;
        this.chunkSize = chunkSize;
    }

    public int getChunkIndex() { return chunkIndex; }
    public String getServerLocation() { return serverLocation; }
    public String getStoragePath() { return storagePath; }
    public String getChecksum() { return checksum; }
    public int getChunkSize() { return chunkSize; }
}

