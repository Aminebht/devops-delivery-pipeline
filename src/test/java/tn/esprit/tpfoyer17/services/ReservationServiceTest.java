package tn.esprit.tpfoyer17.services;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;
import tn.esprit.tpfoyer17.entities.Etudiant;
import tn.esprit.tpfoyer17.entities.Reservation;
import tn.esprit.tpfoyer17.repositories.EtudiantRepository;
import tn.esprit.tpfoyer17.repositories.ReservationRepository;

import java.util.Date;
import java.util.HashSet;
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
class ReservationServiceTest {
    @Autowired
    private ReservationService reservationService;
    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private EtudiantRepository etudiantRepository;
    @Autowired
    private EntityManager entityManager;

    @Test
    void readReservationFindsByIdAndInAllReservations() {
        Reservation saved = reservationService.updateReservation(reservation("R-LECTURE", true));
        entityManager.flush();
        entityManager.clear();

        Reservation loaded = reservationService.getReservationById(saved.getIdReservation());
        assertTrue(loaded.isEstValide());
        assertTrue(reservationService.getAllReservations().stream()
                .anyMatch(reservation -> reservation.getIdReservation().equals(saved.getIdReservation())));
    }

    @Test
    void updateReservationPersistsChangedValidity() {
        Reservation saved = reservationService.updateReservation(reservation("R-MAJ", true));
        entityManager.flush();
        entityManager.clear();
        Reservation loaded = reservationRepository.findById(saved.getIdReservation()).orElseThrow();
        entityManager.detach(loaded);
        loaded.setEstValide(false);

        reservationService.updateReservation(loaded);
        entityManager.flush();
        entityManager.clear();

        assertFalse(reservationRepository.findById(saved.getIdReservation()).orElseThrow().isEstValide());
    }

    @Test
    void deleteReservationRemovesPersistedReservation() {
        Reservation saved = reservationService.updateReservation(reservation("R-SUPPR", true));
        entityManager.flush();
        entityManager.clear();

        reservationService.deleteReservation(saved.getIdReservation());
        entityManager.flush();
        entityManager.clear();

        assertFalse(reservationRepository.existsById(saved.getIdReservation()));
    }

    @Test
    void annulerReservationRemovesStudentOfCurrentYearAndReopensReservation() {
        Etudiant leaving = etudiantRepository.save(etudiant(11111111L));
        Etudiant staying = etudiantRepository.save(etudiant(22222222L));
        Reservation reservation = reservation("R-ANNULER", false);
        reservation.getEtudiants().addAll(List.of(leaving, staying));
        Reservation saved = reservationService.updateReservation(reservation);
        entityManager.flush();
        entityManager.clear();

        reservationService.annulerReservation(11111111L);
        entityManager.flush();
        entityManager.clear();

        Reservation persisted = reservationRepository.findById(saved.getIdReservation()).orElseThrow();
        assertTrue(persisted.isEstValide());
        assertEquals(1, persisted.getEtudiants().size());
        assertEquals(22222222L, persisted.getEtudiants().iterator().next().getCinEtudiant());
    }

    private Reservation reservation(String id, boolean valide) {
        return Reservation.builder()
                .idReservation(id)
                .anneeUniversitaire(new Date())
                .estValide(valide)
                .etudiants(new HashSet<>())
                .build();
    }

    private Etudiant etudiant(long cin) {
        return Etudiant.builder().cinEtudiant(cin).nomEtudiant("Nom" + cin).prenomEtudiant("Prenom" + cin).dateNaissance(new Date()).build();
    }
}
