package com.club.archery.fata.application;

import com.club.archery.config.ApplicationProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class FataAutoSyncScheduler {

    private static final Logger LOGGER = LoggerFactory.getLogger(FataAutoSyncScheduler.class);

    private final FataSyncService fataSyncService;
    private final ApplicationProperties applicationProperties;

    public FataAutoSyncScheduler(FataSyncService fataSyncService, ApplicationProperties applicationProperties) {
        this.fataSyncService = fataSyncService;
        this.applicationProperties = applicationProperties;
    }

    @Scheduled(
            fixedDelayString = "${app.fata.auto-sync.fixed-delay:PT48H}",
            initialDelayString = "${app.fata.auto-sync.initial-delay:PT10M}"
    )
    public void syncActiveSources() {
        if (!applicationProperties.getFata().getAutoSync().isEnabled()) {
            LOGGER.debug("FATA automatic synchronization is disabled by configuration.");
            return;
        }

        LOGGER.info("Starting scheduled FATA synchronization for active sources.");
        int synchronizedSources = fataSyncService.syncActiveSources().size();
        LOGGER.info("Finished scheduled FATA synchronization. Successful sources: {}", synchronizedSources);
    }
}
