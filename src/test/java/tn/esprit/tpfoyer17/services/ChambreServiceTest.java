package tn.esprit.tpfoyer17.services;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;
import tn.esprit.tpfoyer17.repositories.ChambreRepository;

import static org.junit.jupiter.api.Assertions.*;

// Keep create-drop isolated from any application datasource environment variables.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://${FOYER_TEST_DB_HOST:127.0.0.1}:${FOYER_TEST_DB_PORT:3306}/tpFoyer17_test?serverTimezone=UTC",
        "spring.datasource.username=foyer_test",
        "spring.datasource.password=${FOYER_TEST_DB_PASSWORD}"
})
@ActiveProfiles("test")
@Transactional
class ChambreServiceTest {
    @Autowired
    private ChambreService chambreService;
    @Autowired
    private ChambreRepository chambreRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void addChambrePersistsNewChambre() {
        Chambre saved = chambreService.addChambre(chambre(101, TypeChambre.SIMPLE));
        entityManager.flush();
        entityManager.clear();

        Chambre persisted = chambreRepository.findById(saved.getIdChambre()).orElseThrow();
        assertEquals(101, persisted.getNumeroChambre());
        assertEquals(TypeChambre.SIMPLE, persisted.getTypeChambre());
    }

    @Test
    void readChambreFindsByIdAndInAllChambres() {
        Chambre saved = chambreService.addChambre(chambre(202, TypeChambre.DOUBLE));
        entityManager.flush();
        entityManager.clear();

        assertEquals(202, chambreService.getChambreById(saved.getIdChambre()).getNumeroChambre());
        assertTrue(chambreService.getAllChambres().stream()
                .anyMatch(chambre -> chambre.getIdChambre() == saved.getIdChambre()));
    }

    @Test
    void updateChambrePersistsChangedValues() {
        Chambre saved = chambreService.addChambre(chambre(303, TypeChambre.SIMPLE));
        entityManager.flush();
        entityManager.clear();
        Chambre loaded = chambreRepository.findById(saved.getIdChambre()).orElseThrow();
        entityManager.detach(loaded);
        loaded.setNumeroChambre(304);
        loaded.setTypeChambre(TypeChambre.TRIPLE);

        chambreService.updateChambre(loaded);
        entityManager.flush();
        entityManager.clear();

        Chambre persisted = chambreRepository.findById(saved.getIdChambre()).orElseThrow();
        assertEquals(304, persisted.getNumeroChambre());
        assertEquals(TypeChambre.TRIPLE, persisted.getTypeChambre());
    }

    @Test
    void deleteChambreRemovesPersistedChambre() {
        Chambre saved = chambreService.addChambre(chambre(404, TypeChambre.DOUBLE));
        entityManager.flush();
        entityManager.clear();

        chambreService.deleteChambre(saved.getIdChambre());
        entityManager.flush();
        entityManager.clear();

        assertFalse(chambreRepository.existsById(saved.getIdChambre()));
    }

    private Chambre chambre(long numero, TypeChambre type) {
        return Chambre.builder().numeroChambre(numero).typeChambre(type).build();
    }
}
