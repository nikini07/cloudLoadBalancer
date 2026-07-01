/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import java.io.*;
import java.util.*;
import java.util.zip.CRC32;

/**
 * 
 * @author ntu-user
 */
public class FileChunker {
    private static final int CHUNK_SIZE = 64 * 1024; // 64KB chunks
    
    /**
     * Split file into chunks
     */
    public List<FileChunk> splitFile(File file) throws IOException {
        List<FileChunk> chunks = new ArrayList<>();
        
        FileInputStream fis = new FileInputStream(file);
        byte[] buffer = new byte[CHUNK_SIZE];
        int chunkIndex = 0;
        int bytesRead;
        
        System.out.println("Splitting file: " + file.getName() + " (Size: " + file.length() + " bytes)");
        
        while ((bytesRead = fis.read(buffer)) > 0) {
            // Create chunk data (copy only bytes read)
            byte[] chunkData = Arrays.copyOf(buffer, bytesRead);
            
            // Calculate CRC32 checksum for integrity (Week 8 concept)
            CRC32 crc = new CRC32();
            crc.update(chunkData);
            long checksum = crc.getValue();
            
            FileChunk chunk = new FileChunk(
                file.getName(),
                chunkIndex++,
                chunkData,
                checksum
            );
            
            chunks.add(chunk);
            System.out.println("Created chunk " + (chunkIndex-1) + " - Size: " + bytesRead + " bytes, Checksum: " + checksum);
        }
        
        fis.close();
        System.out.println("Total chunks created: " + chunks.size());
        return chunks;
    }
    
    /**
     * Reassemble chunks into complete file
     */
    public byte[] reassembleChunks(List<FileChunk> chunks) {
        // Sort chunks by index (Week 8 Ex.2 - sorting)
        chunks.sort(Comparator.comparingInt(FileChunk::getChunkIndex));
        
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        
        System.out.println("Reassembling " + chunks.size() + " chunks...");
        
        for (FileChunk chunk : chunks) {
            try {
                // Verify integrity using CRC32
                CRC32 crc = new CRC32();
                crc.update(chunk.getData());
                
                if (crc.getValue() != chunk.getChecksum()) {
                    System.err.println("Chunk " + chunk.getChunkIndex() + " corrupted! Expected: " 
                        + chunk.getChecksum() + ", Got: " + crc.getValue());
                    return null;
                }
                
                baos.write(chunk.getData());
                System.out.println("Chunk " + chunk.getChunkIndex() + " verified and added");
                
            } catch (IOException e) {
                e.printStackTrace();
                return null;
            }
        }
        
        System.out.println("Reassembly complete - Total size: " + baos.size() + " bytes");
        return baos.toByteArray();
    }
}

/**
 * Supporting class for chunk data
 */
class FileChunk {
    private String fileName;
    private int chunkIndex;
    private byte[] data;
    private long checksum;
    
    public FileChunk(String fileName, int chunkIndex, byte[] data, long checksum) {
        this.fileName = fileName;
        this.chunkIndex = chunkIndex;
        this.data = data;
        this.checksum = checksum;
    }
    
    public String getFileName() { return fileName; }
    public int getChunkIndex() { return chunkIndex; }
    public byte[] getData() { return data; }
    public long getChecksum() { return checksum; }
    public void setData(byte[] data) { this.data = data; }
}
