/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.mycompany.javafxapplication1.services;

import com.mycompany.javafxapplication1.models.Job;
import java.util.*;
import java.util.concurrent.*;

/**
 * @author ntu-user
 */
public class LoadBalancer {
    private Queue<Job> waitingQueue;
    private Queue<Job> runningQueue;
    private Queue<Job> completedQueue;
    private String schedulingAlgorithm;
    private String lastAutoAlgorithm = "FCFS";

    public LoadBalancer(String algorithm) {
        this.schedulingAlgorithm = algorithm;
        this.waitingQueue = new LinkedList<>();
        this.runningQueue = new LinkedList<>();
        this.completedQueue = new LinkedList<>();
    }

    public void submitJob(Job job) {
        waitingQueue.offer(job);
        System.out.println("Job submitted: " + job.getJobId());
    }

    public void setAlgorithm(String algorithm) {
        this.schedulingAlgorithm = algorithm;
    }

    public String getAlgorithm() {
        return this.schedulingAlgorithm;
    }

    public String getCurrentAlgorithm() {
        if ("AUTO".equalsIgnoreCase(schedulingAlgorithm)) {
            return lastAutoAlgorithm;
        }
        return schedulingAlgorithm;
    }

    private String chooseAutoAlgorithm() {
        int waiting = waitingQueue.size();
        if (waiting == 0) {
            return "FCFS";
        }

        double avgDuration = waitingQueue.stream()
                .mapToInt(Job::getDuration)
                .average()
                .orElse(5);

        if (waiting >= 5) {
            return "RR"; // high load > time slicing
        } else if (avgDuration <= 5) {
            return "SJF"; // short jobs > SJF
        } else {
            return "FCFS";
        }
    }

    public Job selectNextJob() {
        if (waitingQueue.isEmpty()) {
            return null;
        }

        String algo = schedulingAlgorithm;
        if ("AUTO".equalsIgnoreCase(algo)) {
            algo = chooseAutoAlgorithm();
            lastAutoAlgorithm = algo;
            System.out.println("AUTO selected algorithm: " + algo);
        }

        Job selectedJob = null;

        switch (algo) {
            case "FCFS":
                selectedJob = waitingQueue.poll();
                break;

            case "SJF":
            case "SJN":
                selectedJob = waitingQueue.stream()
                        .min(Comparator.comparingInt(Job::getDuration))
                        .orElse(null);
                waitingQueue.remove(selectedJob);
                break;

            case "RR":
                selectedJob = waitingQueue.poll();
                break;
        }

        if (selectedJob != null) {
            runningQueue.offer(selectedJob);
        }

        return selectedJob;
    }

    public void completeJob(Job job) {
        runningQueue.remove(job);
        completedQueue.offer(job);
        System.out.println("Job completed: " + job.getJobId());
    }

    public String getStatus() {
        return String.format("Waiting: %d | Running: %d | Completed: %d",
                waitingQueue.size(), runningQueue.size(), completedQueue.size());
    }
}
