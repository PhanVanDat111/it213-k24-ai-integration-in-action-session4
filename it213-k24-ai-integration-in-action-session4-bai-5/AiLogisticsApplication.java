package com.example.logistics;

import com.example.logistics.service.IncidentETLService;
import org.slf4j.Logger;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class AiLogisticsApplication {
    private static final Logger log = LoggerFactory.getLogger(AiLogisticsApplication.class);

    public static void main(String[] args) {
        SpringApplication.run(AiLogisticsApplication.class, args);
    }

    @Autowired
    private IncidentETLService etlService;

    @Bean
    public CommandLineRunner runDemo() {
        return args -> {
            log.info("\n--- STARTING WORKFLOW SIMULATION ---\n");

            // Case 1: Urgent Incident processed successfully with Alert dispatched successfully
            String rawMessageSuccess = "ORDER: ORD-99382 | PLATE: 51A-98765 | URGENCY: HIGH | DESC: Brake failure warning light active on route.";
            log.info("--- CASE 1: SUCCESSFUL ALERT SCENARIO ---");
            etlService.processRawIncident(rawMessageSuccess, false);

            log.info("\n--------------------------------------------------------------------------------\n");

            // Case 2: Urgent Incident processed but Alert simulation fails (Fault Tolerance trigger)
            String rawMessageFailure = "ORDER: ORD-11029 | PLATE: 29C-55432 | URGENCY: CRITICAL | DESC: Engine overheat smoke visible, driver parked on highway shoulder.";
            log.info("--- CASE 2: FAULT TOLERANCE SCENARIO (CONSOLE ALERT OUTAGE) ---");
            etlService.processRawIncident(rawMessageFailure, true);

            log.info("\n--- WORKFLOW SIMULATION COMPLETED ---\n");
        };
    }
}