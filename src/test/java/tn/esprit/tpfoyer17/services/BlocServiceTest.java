package tn.esprit.tpfoyer17.services;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tpfoyer17.entities.Bloc;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;
import tn.esprit.tpfoyer17.repositories.BlocRepository;
import tn.esprit.tpfoyer17.repositories.ChambreRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

// Keep create-drop isolated from any application datasource environment variables.
@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:mysql://${FOYER_TEST_DB_HOST:127.0.0.1}:${FOYER_TEST_DB_PORT:3306}/tpFoyer17_test?serverTimezone=UTC",
        "spring.datasource.username=foyer_test",
        "spring.datasource.password=${FOYER_TEST_DB_PASSWORD}"
})
@ActiveProfiles("test")
@Transactional
class BlocServiceTest {
    @Autowired
    private BlocService blocService;
    @Autowired
    private BlocRepository blocRepository;
    @Autowired
    private ChambreRepository chambreRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void addBlocPersistsNewBloc() {
        Bloc saved = blocService.addBloc(bloc("Bloc A", 60));
        entityManager.flush();
        entityManager.clear();

        Bloc persisted = blocRepository.findById(saved.getIdBloc()).orElseThrow();
        assertEquals("Bloc A", persisted.getNomBloc());
        assertEquals(60, persisted.getCapaciteBloc());
    }

    @Test
    void readBlocFindsByIdAndInAllBlocs() {
        Bloc saved = blocService.addBloc(bloc("Bloc B", 80));
        entityManager.flush();
        entityManager.clear();

        assertEquals("Bloc B", blocService.getBlocById(saved.getIdBloc()).getNomBloc());
        assertTrue(blocService.getAllBlocs().stream()
                .anyMatch(bloc -> bloc.getIdBloc() == saved.getIdBloc()));
    }

    @Test
    void updateBlocPersistsChangedValues() {
        Bloc saved = blocService.addBloc(bloc("Bloc Avant", 50));
        entityManager.flush();
        entityManager.clear();
        Bloc loaded = blocRepository.findById(saved.getIdBloc()).orElseThrow();
        entityManager.detach(loaded);
        loaded.setNomBloc("Bloc Apres");
        loaded.setCapaciteBloc(95);

        blocService.updateBloc(loaded);
        entityManager.flush();
        entityManager.clear();

        Bloc persisted = blocRepository.findById(saved.getIdBloc()).orElseThrow();
        assertEquals("Bloc Apres", persisted.getNomBloc());
        assertEquals(95, persisted.getCapaciteBloc());
    }

    @Test
    void deleteBlocRemovesPersistedBloc() {
        Bloc saved = blocService.addBloc(bloc("Bloc Supprime", 40));
        entityManager.flush();
        entityManager.clear();

        blocService.deleteBloc(saved.getIdBloc());
        entityManager.flush();
        entityManager.clear();

        assertFalse(blocRepository.existsById(saved.getIdBloc()));
    }

    @Test
    void affecterChambresABlocPersistsAssociation() {
        Bloc savedBloc = blocService.addBloc(bloc("Bloc Principal", 120));
        Chambre c1 = chambreRepository.save(Chambre.builder().numeroChambre(101).typeChambre(TypeChambre.SIMPLE).build());
        Chambre c2 = chambreRepository.save(Chambre.builder().numeroChambre(102).typeChambre(TypeChambre.DOUBLE).build());
        entityManager.flush();
        entityManager.clear();

        Bloc result = blocService.affecterChambresABloc(List.of(c1.getIdChambre(), c2.getIdChambre()), savedBloc.getIdBloc());
        entityManager.flush();
        entityManager.clear();

        assertEquals(savedBloc.getIdBloc(), result.getIdBloc());
        Chambre reloadedC1 = chambreRepository.findById(c1.getIdChambre()).orElseThrow();
        Chambre reloadedC2 = chambreRepository.findById(c2.getIdChambre()).orElseThrow();
        assertNotNull(reloadedC1.getBloc());
        assertNotNull(reloadedC2.getBloc());
        assertEquals(savedBloc.getIdBloc(), reloadedC1.getBloc().getIdBloc());
        assertEquals(savedBloc.getIdBloc(), reloadedC2.getBloc().getIdBloc());
    }

    private Bloc bloc(String name, long capacity) {
        return Bloc.builder().nomBloc(name).capaciteBloc(capacity).build();
    }
}
