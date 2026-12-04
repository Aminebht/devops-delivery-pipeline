package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.tpfoyer17.entities.Bloc;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.Etudiant;
import tn.esprit.tpfoyer17.entities.Reservation;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;
import tn.esprit.tpfoyer17.repositories.BlocRepository;
import tn.esprit.tpfoyer17.repositories.ChambreRepository;
import tn.esprit.tpfoyer17.repositories.EtudiantRepository;
import tn.esprit.tpfoyer17.repositories.ReservationRepository;

import java.time.Year;
import java.util.Calendar;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class ReservationServiceMockitoTest {
    private ReservationRepository reservationRepository;
    private EtudiantRepository etudiantRepository;
    private ChambreRepository chambreRepository;
    private BlocRepository blocRepository;
    private ReservationService reservationService;

    @BeforeEach
    void setUp() {
        reservationRepository = mock(ReservationRepository.class);
        etudiantRepository = mock(EtudiantRepository.class);
        chambreRepository = mock(ChambreRepository.class);
        blocRepository = mock(BlocRepository.class);
        reservationService = new ReservationService(reservationRepository, etudiantRepository, chambreRepository, blocRepository);
        when(reservationRepository.save(any(Reservation.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void readReservationReturnsRequestedReservationAndAllReservations() {
        Reservation reservation = reservation("1A2026", true);
        when(reservationRepository.findById("1A2026")).thenReturn(Optional.of(reservation));
        when(reservationRepository.findAll()).thenReturn(List.of(reservation));

        assertSame(reservation, reservationService.getReservationById("1A2026"));
        assertEquals(List.of(reservation), reservationService.getAllReservations());
        verify(reservationRepository).findById("1A2026");
        verify(reservationRepository).findAll();
    }

    @Test
    void updateReservationSavesAndReturnsReservation() {
        Reservation reservation = reservation("2B2026", false);

        assertSame(reservation, reservationService.updateReservation(reservation));
        verify(reservationRepository).save(reservation);
    }

    @Test
    void deleteReservationDeletesById() {
        reservationService.deleteReservation("3C2026");

        verify(reservationRepository).deleteById("3C2026");
        verifyNoMoreInteractions(reservationRepository);
    }

    @Test
    void ajouterReservationToExistingDoubleRoomAddsStudentAndClosesReservation() {
        Reservation existing = reservation("5D2026", true, etudiant(111L));
        Etudiant newcomer = etudiant(222L);
        when(reservationRepository.findForReservation(1L)).thenReturn(existing);
        when(etudiantRepository.findByCinEtudiant(222L)).thenReturn(newcomer);
        when(chambreRepository.findByReservationsIdReservation("5D2026")).thenReturn(chambre(5L, TypeChambre.DOUBLE));

        Reservation result = reservationService.ajouterReservation(1L, 222L);

        assertTrue(result.getEtudiants().contains(newcomer));
        assertEquals(2, result.getEtudiants().size());
        assertFalse(result.isEstValide());
        verify(reservationRepository).save(existing);
    }

    @Test
    void ajouterReservationToExistingTripleRoomClosesReservationOnlyWithThirdStudent() {
        Reservation reservation = reservation("6E2026", true, etudiant(111L));
        when(reservationRepository.findForReservation(1L)).thenReturn(reservation);
        when(etudiantRepository.findByCinEtudiant(222L)).thenReturn(etudiant(222L));
        when(etudiantRepository.findByCinEtudiant(333L)).thenReturn(etudiant(333L));
        when(chambreRepository.findByReservationsIdReservation("6E2026")).thenReturn(chambre(6L, TypeChambre.TRIPLE));

        assertTrue(reservationService.ajouterReservation(1L, 222L).isEstValide());
        Reservation full = reservationService.ajouterReservation(1L, 333L);

        assertEquals(3, full.getEtudiants().size());
        assertFalse(full.isEstValide());
    }

    @Test
    void ajouterReservationWithoutOpenReservationCreatesClosedReservationForSingleRoom() {
        Etudiant etudiant = etudiant(444L);
        when(reservationRepository.findForReservation(2L)).thenReturn(null);
        when(etudiantRepository.findByCinEtudiant(444L)).thenReturn(etudiant);
        when(chambreRepository.getForReservation(2L)).thenReturn(chambre(8L, TypeChambre.SIMPLE));
        when(blocRepository.findById(2L)).thenReturn(Optional.of(Bloc.builder().idBloc(2L).nomBloc("B").build()));

        Reservation created = reservationService.ajouterReservation(2L, 444L);

        assertEquals("8B" + Calendar.getInstance().get(Calendar.YEAR), created.getIdReservation());
        assertEquals(Set.of(etudiant), created.getEtudiants());
        assertNotNull(created.getAnneeUniversitaire());
        assertFalse(created.isEstValide());
        verify(reservationRepository).save(created);
    }

    @Test
    void ajouterReservationWithoutOpenReservationCreatesOpenReservationForSharedRoom() {
        when(reservationRepository.findForReservation(3L)).thenReturn(null);
        when(etudiantRepository.findByCinEtudiant(555L)).thenReturn(etudiant(555L));
        when(chambreRepository.getForReservation(3L)).thenReturn(chambre(9L, TypeChambre.DOUBLE));
        when(blocRepository.findById(3L)).thenReturn(Optional.of(Bloc.builder().idBloc(3L).nomBloc("C").build()));

        Reservation created = reservationService.ajouterReservation(3L, 555L);

        assertEquals("9C" + Calendar.getInstance().get(Calendar.YEAR), created.getIdReservation());
        assertTrue(created.isEstValide());
    }

    @Test
    void annulerReservationRemovesStudentAndReopensReservation() {
        Etudiant leaving = etudiant(777L);
        Etudiant staying = etudiant(888L);
        Reservation reservation = reservation("7F2026", false, leaving, staying);
        when(reservationRepository.findByEtudiantsCinEtudiantAndAnneeUniversitaire(777L, Year.now().getValue()))
                .thenReturn(reservation);
        when(etudiantRepository.findByCinEtudiant(777L)).thenReturn(leaving);

        Reservation result = reservationService.annulerReservation(777L);

        assertEquals(Set.of(staying), result.getEtudiants());
        assertTrue(result.isEstValide());
        verify(reservationRepository).save(reservation);
    }

    @Test
    void getReservationParAnneeUniversitaireEtNomUniversiteQueriesByYearOfGivenDate() {
        Calendar calendar = Calendar.getInstance();
        calendar.set(2025, Calendar.SEPTEMBER, 15);
        Date anneeUniversitaire = calendar.getTime();
        List<Reservation> expected = List.of(reservation("8G2025", true));
        when(reservationRepository.findByAnneeUniversitaire_YearAndNomUnuiversite(2025, "ESPRIT")).thenReturn(expected);

        assertEquals(expected, reservationService.getReservationParAnneeUniversitaireEtNomUniversite(anneeUniversitaire, "ESPRIT"));
    }

    private Reservation reservation(String id, boolean valide, Etudiant... etudiants) {
        return Reservation.builder()
                .idReservation(id)
                .anneeUniversitaire(new Date())
                .estValide(valide)
                .etudiants(new HashSet<>(List.of(etudiants)))
                .build();
    }

    private Etudiant etudiant(long cin) {
        return Etudiant.builder().idEtudiant(cin).cinEtudiant(cin).nomEtudiant("Nom" + cin).prenomEtudiant("Prenom" + cin).build();
    }

    private Chambre chambre(long id, TypeChambre type) {
        return Chambre.builder().idChambre(id).numeroChambre(100 + id).typeChambre(type).build();
    }
}
