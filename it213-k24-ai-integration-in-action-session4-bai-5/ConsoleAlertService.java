package com.example.logistics.service;

import com.example.logistics.model.IncidentReport;
import org.slf4j.Logger;

import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class ConsoleAlertService {
    private static final Logger log = LoggerFactory.getLogger(ConsoleAlertService.class);

    /**
     * Triggers a highly visible Console Alert for urgent incidents.
     * Supports simulated failure to demonstrate fault tolerance.
     */
    public void triggerAlert(IncidentReport incident, boolean simulateFailure) throws Exception {
        if (simulateFailure) {
            log.warn("[SYSTEM-WARN] Simulated outage inside ConsoleAlertService. Alert mechanism is busy/unavailable!");
            throw new RuntimeException("ConsoleAlertService Connection Timeout - Peripheral alert device unreachable.");
        }

        // Draw a prominent red-like or bold console alert box
        String alertBox = "\n" +
                "================================================================================\n" +
                "!! EMERGENCY RED ALERT - HIGH URGENCY INCIDENT DETECTED !!\n" +
                "================================================================================\n" +
                "  Order Reference Code : " + incident.getOrderCode() + "\n" +
                "  Truck License Plate  : " + incident.getLicensePlate() + "\n" +
                "  Urgency Severity     : " + incident.getUrgencyLevel() + "\n" +
                "  Reported Description : " + incident.getDescription() + "\n" +
                "  Occurrence Timestamp : " + incident.getTimestamp() + "\n" +
                "================================================================================\n" +
                "ACTION REQUIRED: Warehouse Supervisors, please coordinate immediate intervention!\n" +
                "================================================================================";
        
        log.error(alertBox);
    }
}