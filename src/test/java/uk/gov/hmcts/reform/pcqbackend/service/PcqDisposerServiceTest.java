package uk.gov.hmcts.reform.pcqbackend.service;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import uk.gov.hmcts.reform.pcqbackend.repository.ProtectedCharacteristicsRepository;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PcqDisposerServiceTest {

    @Mock
    ProtectedCharacteristicsRepository pcqRepository;

    @InjectMocks
    private PcqDisposerService pcqDisposerService;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(pcqDisposerService, "dryRun", false);
    }

    @Test
    void disposePcqInDryRunModeShouldNotCallDelete() {
        ReflectionTestUtils.setField(pcqDisposerService, "dryRun", true);
        when(pcqRepository.findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(List.of());

        pcqDisposerService.disposePcq();

        verify(pcqRepository, times(1))
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
                any(LocalDateTime.class), any(Integer.class));
        verify(pcqRepository, times(1))
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
                any(LocalDateTime.class), any(Integer.class));
        verifyNoMoreInteractions(pcqRepository);
    }

    @Test
    void disposePcqShouldUseDaysInQueries() {
        ReflectionTestUtils.setField(pcqDisposerService, "keepWithCase", 7);
        ReflectionTestUtils.setField(pcqDisposerService, "keepNoCase", 14);
        ReflectionTestUtils.setField(pcqDisposerService, "rateLimit", 1000);

        // Mocking pcqIds
        List<String> pcqIdsWithCase = List.of("pcqId1", "pcqId2");
        List<String> pcqIdsNoCase = List.of("pcqId3", "pcqId4");

        when(pcqRepository.findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(pcqIdsWithCase);

        when(pcqRepository.findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(pcqIdsNoCase);

        pcqDisposerService.disposePcq();

        ArgumentCaptor<LocalDateTime> timestampCaptor = ArgumentCaptor.forClass(LocalDateTime.class);

        verify(pcqRepository, times(1))
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
                timestampCaptor.capture(), any(Integer.class));
        verify(pcqRepository, times(1))
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
                timestampCaptor.capture(), any(Integer.class));

        verify(pcqRepository, times(1)).deleteByPcqIds(anyList());

        verifyNoMoreInteractions(pcqRepository);

        List<LocalDateTime> timestamps = timestampCaptor.getAllValues();

        LocalDateTime weekAgo = LocalDateTime.now().minusDays(7);
        LocalDateTime twoWeeksAgo = LocalDateTime.now().minusDays(14);

        // somewhere time gets converted into UTC, and it mismatches by an hour + some millis
        // in our case one hour doesn't matter as we need to delete based on days
        assertThat(timestamps.get(0)).isCloseTo(weekAgo, within(1, ChronoUnit.HOURS));
        assertThat(timestamps.get(1)).isCloseTo(twoWeeksAgo, within(1, ChronoUnit.HOURS));
    }

    @Test
    void disposePcqShouldCallDelete() {
        ReflectionTestUtils.setField(pcqDisposerService, "rateLimit", 1000);
        // Mocking pcqIds
        List<String> pcqIdsWithCase = List.of("pcqId1", "pcqId2");
        List<String> pcqIdsNoCase = List.of("pcqId3", "pcqId4");
        when(pcqRepository.findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(pcqIdsWithCase);

        when(pcqRepository.findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(pcqIdsNoCase);

        pcqDisposerService.disposePcq();

        verify(pcqRepository, times(1))
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
                any(LocalDateTime.class), any(Integer.class));
        verify(pcqRepository, times(1))
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
                any(LocalDateTime.class), any(Integer.class));

        verify(pcqRepository, times(1)).deleteByPcqIds(anyList());

        verifyNoMoreInteractions(pcqRepository);
    }

    @Test
    void shouldLogErrorWhenDeletionFails() {
        List<String> pcqIds = List.of("pcqId1", "pcqId2");
        List<String> pcqId2s = List.of("pcqId3", "pcqId4");
        when(pcqRepository.findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(pcqIds);
        when(pcqRepository.findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
            any(LocalDateTime.class), any(Integer.class))).thenReturn(pcqId2s);

        doThrow(new RuntimeException("Database error"))
            .when(pcqRepository).deleteByPcqIds(anyList());

        RuntimeException exception = assertThrows(RuntimeException.class, pcqDisposerService::disposePcq);
        assertThat(exception.getMessage()).contains("Failed to delete batch");
    }
}
