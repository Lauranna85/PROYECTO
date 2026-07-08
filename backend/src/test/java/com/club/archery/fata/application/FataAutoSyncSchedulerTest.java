package com.club.archery.fata.application;

import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.club.archery.config.ApplicationProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class FataAutoSyncSchedulerTest {

    @Mock
    private FataSyncService fataSyncService;

    @Mock
    private ApplicationProperties applicationProperties;

    @InjectMocks
    private FataAutoSyncScheduler fataAutoSyncScheduler;

    @Test
    void syncActiveSourcesShouldDelegateWhenAutoSyncIsEnabled() {
        ApplicationProperties.Fata fata = new ApplicationProperties.Fata();
        fata.getAutoSync().setEnabled(true);
        when(applicationProperties.getFata()).thenReturn(fata);
        when(fataSyncService.syncActiveSources()).thenReturn(java.util.List.of());

        fataAutoSyncScheduler.syncActiveSources();

        verify(fataSyncService).syncActiveSources();
    }

    @Test
    void syncActiveSourcesShouldSkipWhenAutoSyncIsDisabled() {
        ApplicationProperties.Fata fata = new ApplicationProperties.Fata();
        fata.getAutoSync().setEnabled(false);
        when(applicationProperties.getFata()).thenReturn(fata);

        fataAutoSyncScheduler.syncActiveSources();

        verify(fataSyncService, never()).syncActiveSources();
    }
}
