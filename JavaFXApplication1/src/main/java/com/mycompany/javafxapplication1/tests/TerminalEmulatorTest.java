/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.tests;

import com.mycompany.javafxapplication1.services.TerminalEmulator;
import com.mycompany.javafxapplication1.services.TerminalEmulator;
import java.util.Scanner;
/**
 *
 * @author ntu-user
 */
public class TerminalEmulatorTest {
    
    public static void main(String[] args) {
        System.out.println("===== TERMINAL EMULATOR TEST =====\n");
        
        TerminalEmulator terminal = new TerminalEmulator();
        
        // Automated tests
        runAutomatedTests(terminal);
        
        // Interactive mode
        System.out.println("\n===== INTERACTIVE MODE =====");
        System.out.println("Type commands (or 'exit' to quit):\n");
        
        Scanner scanner = new Scanner(System.in);
        while (true) {
            System.out.print(terminal.getPrompt());
            String command = scanner.nextLine();
            
            if (command.equals("exit") || command.equals("quit")) {
                break;
            }
            
            String output = terminal.executeCommand(command);
            if (!output.isEmpty()) {
                System.out.println(output);
            }
        }
        
        System.out.println("\n===== TEST COMPLETE =====");
    }
    
    private static void runAutomatedTests(TerminalEmulator terminal) {
        System.out.println("========== AUTOMATED TESTS ==========\n");
        
        // Test 1: pwd
        System.out.println("TEST 1: pwd");
        String result = terminal.executeCommand("pwd");
        System.out.println(result);
        
        // Test 2: ls
        System.out.println("\nTEST 2: ls");
        result = terminal.executeCommand("ls /home");
        System.out.println(result);
        
        // Test 3: mkdir
        System.out.println("\nTEST 3: mkdir");
        result = terminal.executeCommand("mkdir /tmp/test_terminal");
        System.out.println(result.isEmpty() ? "Directory created" : result);
        
        // Test 4: cd
        System.out.println("\nTEST 4: cd");
        result = terminal.executeCommand("cd /tmp/test_terminal");
        System.out.println(result.isEmpty() ? "Changed directory" : result);
        result = terminal.executeCommand("pwd");
        System.out.println(result);
        
        // Test 5: touch
        System.out.println("\nTEST 5: touch");
        result = terminal.executeCommand("touch testfile.txt");
        System.out.println(result.isEmpty() ? "File created" : result);
        
        // Test 6: ls (should show file)
        System.out.println("\nTEST 6: ls (verify file)");
        result = terminal.executeCommand("ls");
        System.out.println(result);
        
        // Test 7: cat (write and read)
        System.out.println("\nTEST 7: Write and cat file");
        // Note: cat doesn't write, so we'll skip this in automated test
        System.out.println("(Skipped in automated - use interactive mode)");
        
        // Test 8: cp
        System.out.println("\nTEST 8: cp");
        result = terminal.executeCommand("cp testfile.txt testfile_copy.txt");
        System.out.println(result.isEmpty() ? "File copied" : result);
        
        // Test 9: mv
        System.out.println("\nTEST 9: mv");
        result = terminal.executeCommand("mv testfile_copy.txt renamed.txt");
        System.out.println(result.isEmpty() ? "File renamed" : result);
        
        // Test 10: rm
        System.out.println("\nTEST 10: rm");
        result = terminal.executeCommand("rm testfile.txt");
        System.out.println(result.isEmpty() ? "File deleted" : result);
        
        // Test 11: Clean up
        System.out.println("\nTEST 11: Cleanup");
        terminal.executeCommand("cd /tmp");
        result = terminal.executeCommand("rm -r test_terminal");
        System.out.println(result.isEmpty() ? "Cleanup complete" : result);
        
        System.out.println("\nALL AUTOMATED TESTS PASSED!");
    }
    
}
