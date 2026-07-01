package com.mycompany.javafxapplication1;

import com.mycompany.javafxapplication1.network.MQTTManager;
import org.json.JSONObject;

import java.io.File;

/**
 * @author ntu-user
 */
public class HostManager {

    private static final String BROKER = "tcp://mqtt-broker:1883";
    private static final String TOPIC = "loadbalancer/queue_status";

    private static final int FPA_MIN = 1;
    private static final int FPA_MAX = 3;
    private static final int SCALE_UP_AT = 3;   // load >= 3
    private static final int SCALE_DOWN_AT = 1; // load <= 1
    private static final long SCALE_COOLDOWN_MS = 15_000;

    private static final String COMPOSE_DIR = "/Users/nikki/Desktop/DockerCompose";
    private static final String SERVICE_NAME = "File-Partitioning-Container";

    private static int currentFpa = 1;
    private static long lastScaleAt = 0;

    public static void main(String[] args) throws Exception {
        MQTTManager mqtt = new MQTTManager(BROKER, "HostManager-" + System.currentTimeMillis());

        mqtt.subscribe(TOPIC, (JSONObject msg) -> {
            int waiting = msg.optInt("waiting", 0);
            int running = msg.optInt("running", 0);
            int load = waiting + running;

            System.out.println("[HostManager] waiting=" + waiting + ", running=" + running + ", load=" + load);

            if (load >= SCALE_UP_AT && currentFpa < FPA_MAX) {
                int target = currentFpa + 1;
                if (scale(target)) {
                    currentFpa = target;
                }
            } else if (load <= SCALE_DOWN_AT && currentFpa > FPA_MIN) {
                int target = currentFpa - 1;
                if (scale(target)) {
                    currentFpa = target;
                }
            } else {
                System.out.println("[HostManager] no scaling action");
            }
        });

        System.out.println("Host Manager running...");
        Thread.currentThread().join();
    }

    private static boolean scale(int count) {
        try {
            long now = System.currentTimeMillis();
            if ((now - lastScaleAt) < SCALE_COOLDOWN_MS) {
                System.out.println("[HostManager] Cooldown active, skipping scale");
                return false;
            }
            ProcessBuilder pb = new ProcessBuilder(
                "docker", "compose",
                "-f", "/Users/nikki/Desktop/DockerCompose/docker-compose.yml",
                "up", "-d",
                "--scale", SERVICE_NAME + "=" + count
            );
            pb.inheritIO();
            Process p = pb.start();
            int exitCode = p.waitFor();
            if (exitCode == 0) {
                lastScaleAt = now;
                System.out.println("[HostManager] Scaled " + SERVICE_NAME + " to " + count);
                return true;
            } else {
                System.out.println("[HostManager] Scale failed (exit " + exitCode + ")");
                return false;
            }
        } catch (Exception e) {
            System.out.println("Scale failed: " + e.getMessage());
            return false;
        }
    }

}
