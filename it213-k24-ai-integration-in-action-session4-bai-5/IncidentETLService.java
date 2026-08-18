package com.example.logistics.service;

import com.example.logistics.model.IncidentReport;
import com.example.logistics.model.NotificationStatus;
import com.example.logistics.model.UrgencyLevel;
import com.example.logistics.repository.IncidentReportRepository;
import org.slf4j.Logger;

import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class IncidentETLService {
    private static final Logger log = LoggerFactory.getLogger(IncidentETLService.class);

    @Autowired
    private IncidentReportRepository repository;

    @Autowired
    private ConsoleAlertService alertService;

    /**
     * Orchestrates the entire ETL workflow from driver raw text message to notification delivery.
     * Isolation is handled carefully via try-catch to implement Fault Tolerance.
     */
    public IncidentReport processRawIncident(String rawMessage, boolean simulateAlertFailure) {
        log.info("Starting ETL Process for incoming message: \"{}\"", rawMessage);

        // 1. ETL Extraction phase
        IncidentReport incident = parseRawMessage(rawMessage);

        // 2. Phase 1: Persist the raw incident report as PENDING in a clean transaction boundary
        incident = saveInitialIncident(incident);

        // 3. Evaluate Urgency levels to trigger alert rules
        UrgencyLevel level = incident.getUrgencyLevel();
        if (level == UrgencyLevel.HIGH || level == UrgencyLevel.CRITICAL) {
            log.info("Incident severity detected as [{}]. Activating Console Alert mechanism...", level);
            try {
                // 4. Invoke Alert Service within an isolated execution boundary
                alertService.triggerAlert(incident, simulateAlertFailure);
                
                // 5. Phase 2 Status Update: SUCCESS on successful alert emission
                incident.setNotificationStatus(NotificationStatus.SUCCESS);
                log.info("Alert emitted successfully. Updating report status to [SUCCESS].");
            } catch (Exception e) {
                // Fault tolerance block: catch exception without bubble-up to save original incident state safely
                log.error("FAULT TOLERANCE ACTIVATED: Failed to deliver critical alert. Error details: {}", e.getMessage());
                
                // 5. Phase 2 Status Update: FAILED to alert, but database transaction has isolated the record
                incident.setNotificationStatus(NotificationStatus.FAILED);
            }
        } else {
            log.info("Incident severity [{}]. Alert dispatch is not required.", level);
            incident.setNotificationStatus(NotificationStatus.NOT_REQUIRED);
        }

        // Commit final state changes to database
        return updateIncidentStatus(incident);
    }

    /**
     * Isolated Initial DB Save transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IncidentReport saveInitialIncident(IncidentReport incident) {
        incident.setNotificationStatus(NotificationStatus.PENDING);
        IncidentReport saved = repository.save(incident);
        log.info("DB Saved Phase 1: Incident record written under ID [{}], status [PENDING]", saved.getId());
        return saved;
    }

    /**
     * Isolated DB Status Update transaction.
     */
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public IncidentReport updateIncidentStatus(IncidentReport incident) {
        IncidentReport updated = repository.save(incident);
        log.info("DB Saved Phase 2: Updated incident record ID [{}] status to [{}]", updated.getId(), updated.getNotificationStatus());
        return updated;
    }

    /**
     * Simple Regex ETL parser pattern: "ORDER: {CODE} | PLATE: {PLATE} | URGENCY: {LEVEL} | DESC: {DESCRIPTION}"
     */
    private IncidentReport parseRawMessage(String rawMessage) {
        String orderPattern = "ORDER:\\s*(\\S+)";
        String platePattern = "PLATE:\\s*(\\S+)";
        String urgencyPattern = "URGENCY:\\s*(\\S+)";
        String descPattern = "DESC:\\s*(.*)";

        String order = matchRegex(rawMessage, orderPattern, "UNKNOWN-ORD");
        String plate = matchRegex(rawMessage, platePattern, "UNKNOWN-PLT");
        String urgencyStr = matchRegex(rawMessage, urgencyPattern, "LOW");
        String desc = matchRegex(rawMessage, descPattern, "No description");

        UrgencyLevel level;
        try {
            level = UrgencyLevel.valueOf(urgencyStr.toUpperCase());
        } catch (IllegalArgumentException e) {
            level = UrgencyLevel.LOW;
        }

        return new IncidentReport(order, plate, level, desc, LocalDateTime.now(), NotificationStatus.PENDING);
    }

    private String matchRegex(String input, String regex, String defaultValue) {
        Pattern pattern = Pattern.compile(regex, Pattern.CASE_INSENSITIVE);
        Matcher matcher = pattern.matcher(input);
        if (matcher.find()) {
            return matcher.group(1).trim();
        }
        return defaultValue;
    }
}