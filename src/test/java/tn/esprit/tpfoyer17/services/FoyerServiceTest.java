package tn.esprit.tpfoyer17.services;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.repositories.FoyerRepository;

import static org.junit.jupiter.api.Assertions.*;

// Keep create-drop isolated from any application datasource environment variables.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://${FOYER_TEST_DB_HOST:127.0.0.1}:${FOYER_TEST_DB_PORT:3306}/tpFoyer17_test?serverTimezone=UTC",
        "spring.datasource.username=foyer_test",
        "spring.datasource.password=${FOYER_TEST_DB_PASSWORD}"
})
@ActiveProfiles("test")
@Transactional
class FoyerServiceTest {
    @Autowired
    private FoyerService foyerService;
    @Autowired
    private FoyerRepository foyerRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void addFoyerPersistsNewFoyer() {
        Foyer saved = foyerService.addFoyer(foyer("Résidence ajoutée", 120));
        entityManager.flush();
        entityManager.clear();

        Foyer persisted = foyerRepository.findById(saved.getIdFoyer()).orElseThrow();
        assertEquals("Résidence ajoutée", persisted.getNomFoyer());
        assertEquals(120, persisted.getCapaciteFoyer());
    }

    @Test
    void readFoyerFindsByIdAndInAllFoyers() {
        Foyer saved = foyerService.addFoyer(foyer("Résidence lue", 80));
        entityManager.flush();
        entityManager.clear();

        assertEquals("Résidence lue", foyerService.getFoyerById(saved.getIdFoyer()).getNomFoyer());
        assertTrue(foyerService.getAllFoyers().stream()
                .anyMatch(foyer -> foyer.getIdFoyer() == saved.getIdFoyer()));
    }

    @Test
    void updateFoyerPersistsChangedValues() {
        Foyer saved = foyerService.addFoyer(foyer("Résidence avant", 90));
        entityManager.flush();
        entityManager.clear();
        Foyer loaded = foyerRepository.findById(saved.getIdFoyer()).orElseThrow();
        entityManager.detach(loaded);
        loaded.setNomFoyer("Résidence après");
        loaded.setCapaciteFoyer(110);

        foyerService.updateFoyer(loaded);
        entityManager.flush();
        entityManager.clear();

        Foyer persisted = foyerRepository.findById(saved.getIdFoyer()).orElseThrow();
        assertEquals("Résidence après", persisted.getNomFoyer());
        assertEquals(110, persisted.getCapaciteFoyer());
    }

    @Test
    void deleteFoyerRemovesPersistedFoyer() {
        Foyer saved = foyerService.addFoyer(foyer("Résidence supprimée", 60));
        entityManager.flush();
        entityManager.clear();

        foyerService.deleteFoyer(saved.getIdFoyer());
        entityManager.flush();
        entityManager.clear();

        assertFalse(foyerRepository.existsById(saved.getIdFoyer()));
    }

    private Foyer foyer(String name, long capacity) {
        return Foyer.builder().nomFoyer(name).capaciteFoyer(capacity).build();
    }
}
