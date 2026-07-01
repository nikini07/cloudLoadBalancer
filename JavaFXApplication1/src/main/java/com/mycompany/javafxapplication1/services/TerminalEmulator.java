/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;


import java.io.*;
import java.nio.file.*;
import java.util.*;
/**
 * 
 * @author ntu-user
 */
public class TerminalEmulator {
    
    private String currentDirectory;
    private String homeDirectory;
    private FileManager fileManager;
    
    public TerminalEmulator() {
        this.homeDirectory = "/home/ntu-user";
        this.currentDirectory = homeDirectory;
        this.fileManager = new FileManager();
        
        System.out.println("Terminal Emulator initialized");
        System.out.println("Home: " + homeDirectory);
        System.out.println("Current: " + currentDirectory);
    }
    
    /**
     * Execute terminal command
     * @param command Full command string (e.g., "ls -l", "cd /tmp", "mv file1 file2")
     * @return Command output as string
     */
    public String executeCommand(String command) {
        if (command == null || command.trim().isEmpty()) {
            return "";
        }
        
        // Parse command
        String[] parts = command.trim().split("\\s+");
        String cmd = parts[0].toLowerCase();
        String[] args = Arrays.copyOfRange(parts, 1, parts.length);
        
        System.out.println("\n$ " + command);
        
        try {
            switch (cmd) {
                case "ls":
                    return commandLs(args);
                    
                case "cd":
                    return commandCd(args);
                    
                case "pwd":
                    return commandPwd();
                    
                case "mkdir":
                    return commandMkdir(args);
                    
                case "rm":
                    return commandRm(args);
                    
                case "mv":
                    return commandMv(args);
                    
                case "cp":
                    return commandCp(args);
                    
                case "cat":
                    return commandCat(args);
                    
                case "touch":
                    return commandTouch(args);

                case "ps":
                    return commandPs();

                case "whoami":
                    return commandWhoami();

                case "tree":
                    return commandTree(args);

                case "nano":
                    return commandNano(args);
                    
                case "help":
                    return commandHelp();
                    
                default:
                    return "Command not found: " + cmd + "\nType 'help' for available commands";
            }
        } catch (Exception e) {
            return "Error: " + e.getMessage();
        }
    }
    
    /**
     * ls - List directory contents
     */
    private String commandLs(String[] args) {
        String targetDir = args.length > 0 ? resolvePath(args[0]) : currentDirectory;
        
        File dir = new File(targetDir);
        if (!dir.exists()) {
            return "ls: cannot access '" + args[0] + "': No such file or directory";
        }
        
        if (!dir.isDirectory()) {
            return "ls: " + args[0] + ": Not a directory";
        }
        
        File[] files = dir.listFiles();
        if (files == null || files.length == 0) {
            return "";
        }
        
        StringBuilder output = new StringBuilder();
        for (File file : files) {
            String prefix = file.isDirectory() ? "d" : "-";
            String size = file.isDirectory() ? "4096" : String.valueOf(file.length());
            output.append(String.format("%s  %10s  %s\n", prefix, size, file.getName()));
        }
        
        return output.toString();
    }
    
    /**
     * cd - Change directory
     */
    private String commandCd(String[] args) {
        if (args.length == 0) {
            currentDirectory = homeDirectory;
            return "";
        }
        
        String targetDir = resolvePath(args[0]);
        File dir = new File(targetDir);
        
        if (!dir.exists()) {
            return "cd: " + args[0] + ": No such file or directory";
        }
        
        if (!dir.isDirectory()) {
            return "cd: " + args[0] + ": Not a directory";
        }
        
        currentDirectory = dir.getAbsolutePath();
        return "";
    }
    
    /**
     * pwd - Print working directory
     */
    private String commandPwd() {
        return currentDirectory;
    }
    
    /**
     * mkdir - Create directory
     */
    private String commandMkdir(String[] args) {
        if (args.length == 0) {
            return "mkdir: missing operand";
        }
        
        String newDir = resolvePath(args[0]);
        File dir = new File(newDir);
        
        if (dir.exists()) {
            return "mkdir: cannot create directory '" + args[0] + "': File exists";
        }
        
        if (dir.mkdirs()) {
            return "";
        } else {
            return "mkdir: cannot create directory '" + args[0] + "'";
        }
    }
    
    /**
     * rm - Remove file or directory
     */
    private String commandRm(String[] args) {
        if (args.length == 0) {
            return "rm: missing operand";
        }
        
        boolean recursive = false;
        String target = args[0];
        
        if (args[0].equals("-r") || args[0].equals("-rf")) {
            recursive = true;
            if (args.length < 2) {
                return "rm: missing operand";
            }
            target = args[1];
        }
        
        String targetPath = resolvePath(target);
        File file = new File(targetPath);
        
        if (!file.exists()) {
            return "rm: cannot remove '" + target + "': No such file or directory";
        }
        
        if (file.isDirectory() && !recursive) {
            return "rm: cannot remove '" + target + "': Is a directory (use -r)";
        }
        
        if (deleteRecursive(file)) {
            return "";
        } else {
            return "rm: cannot remove '" + target + "'";
        }
    }
    
    /**
     * mv - Move/rename file
     */
    private String commandMv(String[] args) {
        if (args.length < 2) {
            return "mv: missing destination file operand";
        }
        
        String sourcePath = resolvePath(args[0]);
        String destPath = resolvePath(args[1]);
        
        File source = new File(sourcePath);
        File dest = new File(destPath);
        
        if (!source.exists()) {
            return "mv: cannot stat '" + args[0] + "': No such file or directory";
        }
        
        if (source.renameTo(dest)) {
            return "";
        } else {
            return "mv: cannot move '" + args[0] + "' to '" + args[1] + "'";
        }
    }
    
    /**
     * cp - Copy file
     */
    private String commandCp(String[] args) {
        if (args.length < 2) {
            return "cp: missing destination file operand";
        }
        
        String sourcePath = resolvePath(args[0]);
        String destPath = resolvePath(args[1]);
        
        try {
            Files.copy(Paths.get(sourcePath), Paths.get(destPath), 
                      StandardCopyOption.REPLACE_EXISTING);
            return "";
        } catch (IOException e) {
            return "cp: cannot copy '" + args[0] + "': " + e.getMessage();
        }
    }
    
    /**
     * cat - Display file contents
     */
    private String commandCat(String[] args) {
        if (args.length == 0) {
            return "cat: missing operand";
        }
        
        String filePath = resolvePath(args[0]);
        File file = new File(filePath);
        
        if (!file.exists()) {
            return "cat: " + args[0] + ": No such file or directory";
        }
        
        if (file.isDirectory()) {
            return "cat: " + args[0] + ": Is a directory";
        }
        
        try {
            return new String(Files.readAllBytes(file.toPath()));
        } catch (IOException e) {
            return "cat: " + args[0] + ": " + e.getMessage();
        }
    }
    
    /**
     * touch - Create empty file
     */
    private String commandTouch(String[] args) {
        if (args.length == 0) {
            return "touch: missing file operand";
        }
        
        String filePath = resolvePath(args[0]);
        File file = new File(filePath);
        
        try {
            if (file.createNewFile()) {
                return "";
            } else {
                // File already exists, update timestamp
                file.setLastModified(System.currentTimeMillis());
                return "";
            }
        } catch (IOException e) {
            return "touch: cannot touch '" + args[0] + "': " + e.getMessage();
        }
    }

    /**
     * ps - List running processes (simulated)
     */
    private String commandPs() {
        StringBuilder output = new StringBuilder();
        output.append("  PID TTY          CMD\n");
        output.append("  001 pts/0        java\n");
        output.append("  002 pts/0        terminal\n");
        output.append("  003 pts/0        sshd\n");
        return output.toString();
    }

    /**
     * whoami - Print current user
     */
    private String commandWhoami() {
        return "ntu-user";
    }

    /**
     * tree - Display directory tree
     */
    private String commandTree(String[] args) {
        String targetDir = args.length > 0 ? resolvePath(args[0]) : currentDirectory;
        File root = new File(targetDir);
        if (!root.exists()) {
            return "tree: " + targetDir + ": No such file or directory";
        }
        StringBuilder sb = new StringBuilder();
        sb.append(root.getName()).append("\n");
        buildTree(root, "", sb, 2);
        return sb.toString();
    }

    private void buildTree(File dir, String prefix, StringBuilder sb, int depth) {
        if (depth < 0 || !dir.isDirectory()) {
            return;
        }
        File[] children = dir.listFiles();
        if (children == null) {
            return;
        }
        for (int i = 0; i < children.length; i++) {
            File child = children[i];
            boolean last = (i == children.length - 1);
            sb.append(prefix)
              .append(last ? "└── " : "├── ")
              .append(child.getName())
              .append("\n");
            if (child.isDirectory()) {
                buildTree(child, prefix + (last ? "    " : "│   "), sb, depth - 1);
            }
        }
    }

    /**
     * nano - Simple editor placeholder
     */
    private String commandNano(String[] args) {
        if (args.length == 0) {
            return "nano: missing file operand";
        }
        String filePath = resolvePath(args[0]);
        File file = new File(filePath);
        try {
            if (!file.exists()) {
                file.createNewFile();
            }
            return "Opened " + file.getName() + " in nano (simulated).";
        } catch (IOException e) {
            return "nano: cannot open '" + args[0] + "': " + e.getMessage();
        }
    }
    
    /**
     * help - Show available commands
     */
    private String commandHelp() {
        return "Available commands:\n" +
               "  ls [dir]           - List directory contents\n" +
               "  cd <dir>           - Change directory\n" +
               "  pwd                - Print working directory\n" +
               "  mkdir <dir>        - Create directory\n" +
               "  rm [-r] <file>     - Remove file or directory\n" +
               "  mv <src> <dest>    - Move/rename file\n" +
               "  cp <src> <dest>    - Copy file\n" +
               "  cat <file>         - Display file contents\n" +
               "  touch <file>       - Create empty file\n" +
               "  ps                 - List processes\n" +
               "  whoami             - Show current user\n" +
               "  tree [dir]         - Show directory tree\n" +
               "  nano <file>        - Open file editor (simulated)\n" +
               "  help               - Show this help message\n";
    }
    
    /**
     * Resolve relative path to absolute path
     */
    private String resolvePath(String path) {
        if (path.startsWith("/")) {
            return path; // Already absolute
        }
        
        if (path.equals("~")) {
            return homeDirectory;
        }
        
        if (path.startsWith("~/")) {
            return homeDirectory + path.substring(1);
        }
        
        if (path.equals("..")) {
            File parent = new File(currentDirectory).getParentFile();
            return parent != null ? parent.getAbsolutePath() : currentDirectory;
        }
        
        if (path.equals(".")) {
            return currentDirectory;
        }
        
        return currentDirectory + "/" + path;
    }
    
    /**
     * Delete file or directory recursively
     */
    private boolean deleteRecursive(File file) {
        if (file.isDirectory()) {
            File[] children = file.listFiles();
            if (children != null) {
                for (File child : children) {
                    if (!deleteRecursive(child)) {
                        return false;
                    }
                }
            }
        }
        return file.delete();
    }
    
    /**
     * Get current directory
     */
    public String getCurrentDirectory() {
        return currentDirectory;
    }
    
    /**
     * Get prompt string
     */
    public String getPrompt() {
        return "ntu-user@comp20081:" + currentDirectory + "$ ";
    }
    
}
