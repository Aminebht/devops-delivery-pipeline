package tn.esprit.tpfoyer17.services;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.entities.Universite;
import tn.esprit.tpfoyer17.repositories.FoyerRepository;
import tn.esprit.tpfoyer17.repositories.UniversiteRepository;

import static org.junit.jupiter.api.Assertions.*;

// Keep create-drop isolated from any application datasource environment variables.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://${FOYER_TEST_DB_HOST:127.0.0.1}:${FOYER_TEST_DB_PORT:3306}/tpFoyer17_test?serverTimezone=UTC",
        "spring.datasource.username=foyer_test",
        "spring.datasource.password=${FOYER_TEST_DB_PASSWORD}"
})
@ActiveProfiles("test")
@Transactional
class UniversiteServiceTest {
    @Autowired
    private UniversiteService universiteService;
    @Autowired
    private UniversiteRepository universiteRepository;
    @Autowired
    private FoyerRepository foyerRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void addUniversitePersistsNewUniversite() {
        Universite saved = universiteService.addUniversite(universite("ESPRIT", "Ariana"));
        entityManager.flush();
        entityManager.clear();

        Universite persisted = universiteRepository.findById(saved.getIdUniversite()).orElseThrow();
        assertEquals("ESPRIT", persisted.getNomUniversite());
        assertEquals("Ariana", persisted.getAdresse());
    }

    @Test
    void readUniversiteFindsByIdAndInAllUniversites() {
        Universite saved = universiteService.addUniversite(universite("ESPRIT Ghazela", "Ghazela"));
        entityManager.flush();
        entityManager.clear();

        assertEquals("ESPRIT Ghazela", universiteService.getUniversiteById(saved.getIdUniversite()).getNomUniversite());
        assertTrue(universiteService.getAllUniversites().stream()
                .anyMatch(universite -> universite.getIdUniversite() == saved.getIdUniversite()));
    }

    @Test
    void updateUniversitePersistsChangedValues() {
        Universite saved = universiteService.addUniversite(universite("Universite Avant", "Tunis"));
        entityManager.flush();
        entityManager.clear();
        Universite loaded = universiteRepository.findById(saved.getIdUniversite()).orElseThrow();
        entityManager.detach(loaded);
        loaded.setNomUniversite("Universite Apres");
        loaded.setAdresse("Sousse");

        universiteService.updateUniversite(loaded);
        entityManager.flush();
        entityManager.clear();

        Universite persisted = universiteRepository.findById(saved.getIdUniversite()).orElseThrow();
        assertEquals("Universite Apres", persisted.getNomUniversite());
        assertEquals("Sousse", persisted.getAdresse());
    }

    @Test
    void deleteUniversiteRemovesPersistedUniversite() {
        Universite saved = universiteService.addUniversite(universite("Universite Supprimee", "Sfax"));
        entityManager.flush();
        entityManager.clear();

        universiteService.deleteUniversite(saved.getIdUniversite());
        entityManager.flush();
        entityManager.clear();

        assertFalse(universiteRepository.existsById(saved.getIdUniversite()));
    }

    @Test
    void affecterThenDesaffecterFoyerPersistsAndRemovesAssociation() {
        Universite savedUniversite = universiteService.addUniversite(universite("Universite Foyer", "Monastir"));
        Foyer savedFoyer = foyerRepository.save(Foyer.builder().nomFoyer("Foyer Monastir").capaciteFoyer(150).build());
        entityManager.flush();
        entityManager.clear();

        universiteService.affecterFoyerAUniversite(savedFoyer.getIdFoyer(), "Universite Foyer");
        entityManager.flush();
        entityManager.clear();

        Universite linked = universiteRepository.findById(savedUniversite.getIdUniversite()).orElseThrow();
        assertNotNull(linked.getFoyer());
        assertEquals(savedFoyer.getIdFoyer(), linked.getFoyer().getIdFoyer());

        universiteService.desaffecterFoyerAUniversite(savedUniversite.getIdUniversite());
        entityManager.flush();
        entityManager.clear();

        assertNull(universiteRepository.findById(savedUniversite.getIdUniversite()).orElseThrow().getFoyer());
        assertTrue(foyerRepository.existsById(savedFoyer.getIdFoyer()));
    }

    private Universite universite(String name, String address) {
        return Universite.builder().nomUniversite(name).adresse(address).build();
    }
}
