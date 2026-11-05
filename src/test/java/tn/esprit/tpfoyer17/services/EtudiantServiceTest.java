package tn.esprit.tpfoyer17.services;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tpfoyer17.entities.Etudiant;
import tn.esprit.tpfoyer17.repositories.EtudiantRepository;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://${FOYER_TEST_DB_HOST:127.0.0.1}:${FOYER_TEST_DB_PORT:3306}/tpFoyer17_test?serverTimezone=UTC",
        "spring.datasource.username=foyer_test",
        "spring.datasource.password=${FOYER_TEST_DB_PASSWORD}"
})
@ActiveProfiles("test")
@Transactional
class EtudiantServiceTest {

    @Autowired
    private EtudiantService etudiantService;

    @Autowired
    private EtudiantRepository etudiantRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void addEtudiantPersistsNewEtudiant() {
        Etudiant saved = etudiantService.addEtudiant(
                etudiant("Ben Salah", "Sana", 12345678L));

        assertTrue(saved.getIdEtudiant() > 0);

        entityManager.flush();
        entityManager.clear();

        Etudiant persisted = etudiantRepository
                .findById(saved.getIdEtudiant())
                .orElseThrow();

        assertEquals("Ben Salah", persisted.getNomEtudiant());
        assertEquals("Sana", persisted.getPrenomEtudiant());
        assertEquals(12345678L, persisted.getCinEtudiant());
        assertNotNull(persisted.getDateNaissance());
    }

    @Test
    void readEtudiantFindsByIdAndInAllEtudiants() {
        Etudiant saved = etudiantService.addEtudiant(
                etudiant("Mansour", "Ali", 23456789L));

        long id = saved.getIdEtudiant();

        entityManager.flush();
        entityManager.clear();

        Etudiant found = etudiantService.getEtudiantById(id);

        assertEquals(id, found.getIdEtudiant());
        assertEquals("Mansour", found.getNomEtudiant());

        assertTrue(etudiantService.getAllEtudiants().stream()
                .anyMatch(student -> student.getIdEtudiant() == id));
    }

    @Test
    void updateEtudiantPersistsChangedValues() {
        Etudiant saved = etudiantService.addEtudiant(
                etudiant("Trabelsi", "Yasmine", 34567890L));

        long id = saved.getIdEtudiant();

        entityManager.flush();
        entityManager.clear();

        Etudiant loaded = etudiantRepository
                .findById(id)
                .orElseThrow();

        entityManager.detach(loaded);

        loaded.setNomEtudiant("Trabelsi Updated");
        loaded.setPrenomEtudiant("Yasmin");
        loaded.setCinEtudiant(45678901L);

        etudiantService.updateEtudiant(loaded);

        entityManager.flush();
        entityManager.clear();

        Etudiant persisted = etudiantRepository
                .findById(id)
                .orElseThrow();

        assertEquals(id, persisted.getIdEtudiant());
        assertEquals("Trabelsi Updated",
                persisted.getNomEtudiant());
        assertEquals("Yasmin",
                persisted.getPrenomEtudiant());
        assertEquals(45678901L,
                persisted.getCinEtudiant());
    }

    @Test
    void deleteEtudiantRemovesPersistedEtudiant() {
        Etudiant saved = etudiantService.addEtudiant(
                etudiant("Gharbi", "Omar", 56789012L));

        long id = saved.getIdEtudiant();

        entityManager.flush();
        entityManager.clear();

        assertTrue(etudiantRepository.existsById(id));

        etudiantService.deleteEtudiant(id);

        entityManager.flush();
        entityManager.clear();

        assertFalse(etudiantRepository.existsById(id));
    }

    private Etudiant etudiant(String nom, String prenom, long cin) {
        return Etudiant.builder()
                .nomEtudiant(nom)
                .prenomEtudiant(prenom)
                .cinEtudiant(cin)
                .dateNaissance(new Date(946684800000L))
                .build();
    }
}