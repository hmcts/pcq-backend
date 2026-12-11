package uk.gov.hmcts.reform.pcqbackend.repository.impl;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import uk.gov.hmcts.reform.pcqbackend.domain.ProtectedCharacteristics;
import uk.gov.hmcts.reform.pcqbackend.repository.ProtectedCharacteristicsRepository;
import uk.gov.hmcts.reform.pcqbackend.repository.ProtectedCharacteristicsRepositoryCustom;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@SuppressWarnings({"PMD.TooManyMethods"})
class ProtectedCharacteristicsRepositoryImplTest {

    private static final String ENCRYPTION_KEY = "ThisIsATestKeyForEncryption";

    private static final String NA = "N/A";

    @Autowired
    @Qualifier("protectedCharacteristicsRepositoryImpl")
    private ProtectedCharacteristicsRepositoryCustom protectedCharacteristicsRepositoryCustom;

    @Autowired
    private ProtectedCharacteristicsRepository protectedCharacteristicsRepository;

    @BeforeEach
    void setUp() {
        for (int i = 1; i <= 10; i++) {
            protectedCharacteristicsRepositoryCustom
                .saveProtectedCharacteristicsWithEncryption(getProtectedCharacteristics(
                    String.valueOf(i),
                    "1990-09-" + String.format("%02d", i)
                ), ENCRYPTION_KEY);
        }
    }

    @Test
    void shouldFindByPcqId() {
        final Optional<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByPcqId("1", ENCRYPTION_KEY);

        assertThat(pc).isPresent();
        assertThat(pc.get().getPcqId()).isEqualTo("1");
    }

    @Test
    void shouldFindByDcnNumber() {
        final List<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByDcnNumber("1", ENCRYPTION_KEY);

        assertThat(pc).isNotEmpty();
        assertThat(pc.getFirst().getDcnNumber()).isEqualTo("1");
    }

    @Test
    void shouldUpdateCharacteristics() {
        String id = "1";
        String dob = "2000-01-01";
        ProtectedCharacteristics npc = getProtectedCharacteristics(id, dob);

        // Modify one of the fields
        npc.setMainLanguage(2);

        // Call the method under test
        protectedCharacteristicsRepository.updateCharacteristics(
            npc.getDobProvided(), npc.getDateOfBirth(), npc.getMainLanguage(), npc.getOtherLanguage(),
            npc.getEnglishLanguageLevel(), npc.getSex(), npc.getGenderDifferent(),
            npc.getOtherGender(),
            npc.getSexuality(), npc.getOtherSexuality(), npc.getMarriage(),
            npc.getEthnicity(),
            npc.getOtherEthnicity(), npc.getReligion(), npc.getOtherReligion(),
            npc.getDisabilityConditions(), npc.getDisabilityImpact(), npc.getDisabilityVision(),
            npc.getDisabilityHearing(), npc.getDisabilityMobility(), npc.getDisabilityDexterity(),
            npc.getDisabilityLearning(), npc.getDisabilityMemory(), npc.getDisabilityMentalHealth(),
            npc.getDisabilityStamina(), npc.getDisabilitySocial(), npc.getDisabilityOther(),
            npc.getOtherDisabilityDetails(), npc.getDisabilityNone(), npc.getPregnancy(),
            npc.getLastUpdatedTimestamp(), npc.getOptOut(), npc.getPcqId(), npc.getCompletedDate()
        );

        // get record
        final Optional<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByPcqId("1", ENCRYPTION_KEY);

        assertThat(pc).isPresent();
        assertThat(pc.get().getMainLanguage()).isEqualTo(2);
    }

    @Test
    void shouldUpdateCase() {
        protectedCharacteristicsRepository.updateCase("2", "1");

        final Optional<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByPcqId("1", ENCRYPTION_KEY);

        assertThat(pc).isPresent();
        assertThat(pc.get().getPcqId()).isEqualTo("1");
        assertThat(pc.get().getCaseId()).isEqualTo("2");
    }

    @Test
    void shouldFindByCaseIdIsNullAndCompletedDateGreaterThan() {
        String priorTimestamp = "2023-06-13 00:00:00";
        protectedCharacteristicsRepository.updateCase(null, "1");

        LocalDateTime completedDate = LocalDateTime.parse(priorTimestamp,
                   DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        LocalDateTime currentDate = LocalDateTime.now();

        // get record
        final List<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByCaseIdIsNullAndCompletedDateGreaterThanAndLessThan(completedDate,currentDate, ENCRYPTION_KEY);

        assertThat(pc).isNotEmpty();
        assertThat(pc.getFirst().getPcqId()).isEqualTo("1");
    }

    @Test
    void shouldFindByCaseIdIsNullAndCompletedDateGreaterThanLessThan() {
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
        ProtectedCharacteristics protectedCharacteristics = getProtectedCharacteristics(
            String.valueOf(11),
            "1990-09-" + String.format("%02d", 11));
        protectedCharacteristics.setCompletedDate(LocalDateTime.parse("2023-11-30 00:00:00", formatter));
        protectedCharacteristics.setCaseId(null);
        protectedCharacteristicsRepositoryCustom
            .saveProtectedCharacteristicsWithEncryption(protectedCharacteristics, ENCRYPTION_KEY);
        String priorTimestamp = "2023-06-13 00:00:00";
        String lessThanTimeStamp = "2023-12-14 00:00:00";
        LocalDateTime completedDate = LocalDateTime.parse(priorTimestamp, formatter);
        LocalDateTime lessThanDate = LocalDateTime.parse(lessThanTimeStamp, formatter);

        // get record
        final List<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByCaseIdIsNullAndCompletedDateGreaterThanAndLessThan(completedDate,lessThanDate, ENCRYPTION_KEY);

        assertThat(pc).isNotEmpty();
        assertThat(pc.getFirst().getPcqId()).isEqualTo("11");
    }

    @Test
    void shouldDeleteRecord() {
        protectedCharacteristicsRepository.deletePcqRecord("1");

        final Optional<ProtectedCharacteristics> pc = protectedCharacteristicsRepository
            .findByPcqId("1", ENCRYPTION_KEY);

        assertThat(pc).isNotPresent();
    }

    @Test
    void shouldFindAllByCaseIdNotNullAndLastUpdatedTimestampBefore() {
        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();

        // get record
        final List<String> pc = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(lastUpdatedDateTime, 1000);

        assertThat(pc).isNotEmpty().hasSize(10);
    }

    @Test
    void shouldFindAllByCaseIdNullAndLastUpdatedTimestampBefore() {
        protectedCharacteristicsRepository.updateCase(null, "1");

        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();

        // get record
        final List<String> pc = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(lastUpdatedDateTime,1000);

        assertThat(pc).isNotEmpty();
        assertThat(pc.getFirst()).isEqualTo("1");
    }

    @Test
    void shouldDeleteInBulkByCaseIdNotNullAndLastUpdatedTimestampBefore() {
        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();

        List<String> pcqIds = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(lastUpdatedDateTime,1000);

        protectedCharacteristicsRepository.deleteByPcqIds(pcqIds);

        // get record
        final List<String> pc = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(lastUpdatedDateTime,1000);

        assertThat(pc).isEmpty();
    }

    @Test
    void shouldDeleteInBulkByCaseIdNullAndLastUpdatedTimestampBefore() {
        protectedCharacteristicsRepository.updateCase(null, "1");

        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();

        List<String> pcqIds = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
            lastUpdatedDateTime,1000);

        protectedCharacteristicsRepository.deleteByPcqIds(pcqIds);

        // get record
        final List<String> pc = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(lastUpdatedDateTime,1000);

        assertThat(pc).isNotEmpty();
        assertThat(pc.getFirst()).isEqualTo("2");
    }

    @Test
    void shouldFindAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit() {
        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();
        int rateLimit = 2;

        List<String> result = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(lastUpdatedDateTime, rateLimit);

        assertThat(result).isNotEmpty().hasSize(rateLimit).containsExactlyInAnyOrder("1","2");
    }


    @Test
    void shouldFindAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit() {
        protectedCharacteristicsRepository.updateCase(null, "10");
        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();
        int rateLimit = 1;

        List<String> result = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
                lastUpdatedDateTime, rateLimit
            );

        assertThat(result).isNotEmpty().hasSizeLessThanOrEqualTo(rateLimit)
            .containsExactlyInAnyOrder("10");
    }

    @Test
    void shouldDeleteInBulkByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit() {
        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();
        int rateLimit = 2;

        List<String> initialRecords = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
                lastUpdatedDateTime, rateLimit
            );
        assertThat(initialRecords).isNotEmpty();

        protectedCharacteristicsRepository.deleteByPcqIds(initialRecords);

        List<String> remainingRecords = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNotNullAndLastUpdatedTimestampBeforeWithLimit(
                lastUpdatedDateTime, rateLimit
            );
        assertThat(remainingRecords).containsExactlyInAnyOrder("3", "4");
    }

    @Test
    void shouldDeleteInBulkByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit() {
        LocalDateTime lastUpdatedDateTime = LocalDateTime.now();
        int rateLimit = 2;
        protectedCharacteristicsRepository.updateCase(null, "8");
        protectedCharacteristicsRepository.updateCase(null, "9");
        protectedCharacteristicsRepository.updateCase(null, "10");

        List<String> initialRecords = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
                lastUpdatedDateTime, rateLimit
            );
        assertThat(initialRecords).isNotEmpty();

        protectedCharacteristicsRepository.deleteByPcqIds(initialRecords);

        List<String> remainingRecords = protectedCharacteristicsRepository
            .findAllPcqIdsByCaseIdNullAndLastUpdatedTimestampBeforeWithLimit(
                lastUpdatedDateTime, rateLimit
            );
        assertThat(remainingRecords).containsExactlyInAnyOrder("10");
    }

    private ProtectedCharacteristics getProtectedCharacteristics(final String id, final String dob) {
        final ProtectedCharacteristics pc = new ProtectedCharacteristics();
        pc.setPcqId(id);
        pc.setDcnNumber(id);
        pc.setFormId(id);
        pc.setCaseId(id);
        pc.setPartyId(id);
        pc.setChannel(1);
        pc.setDateOfBirth(LocalDate.parse(dob));
        pc.setCompletedDate(LocalDateTime.now());
        pc.setServiceId(id);
        pc.setActor(id);
        pc.setVersionNumber(1);
        pc.setDobProvided(1);
        pc.setMainLanguage(1);
        pc.setOtherLanguage("Welsh");
        pc.setEnglishLanguageLevel(2);
        pc.setSex(1);
        pc.setGenderDifferent(0);
        pc.setOtherGender(NA);
        pc.setSexuality(1);
        pc.setOtherSexuality(NA);
        pc.setMarriage(1);
        pc.setEthnicity(1);
        pc.setOtherEthnicity(NA);
        pc.setReligion(1);
        pc.setOtherReligion(NA);
        pc.setDisabilityConditions(0);
        pc.setDisabilityImpact(0);
        pc.setDisabilityVision(0);
        pc.setDisabilityHearing(0);
        pc.setDisabilityMobility(0);
        pc.setDisabilityDexterity(0);
        pc.setDisabilityLearning(0);
        pc.setDisabilityMemory(0);
        pc.setDisabilityMentalHealth(0);
        pc.setDisabilityStamina(0);
        pc.setDisabilitySocial(0);
        pc.setDisabilityOther(0);
        pc.setOtherDisabilityDetails(NA);
        pc.setDisabilityNone(1);
        pc.setPregnancy(0);
        pc.setOptOut(false);
        pc.setLastUpdatedTimestamp(LocalDateTime.now());
        return pc;
    }
}
