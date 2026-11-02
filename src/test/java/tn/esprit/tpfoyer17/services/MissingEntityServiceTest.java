package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tpfoyer17.entities.Bloc;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.Etudiant;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.entities.Reservation;
import tn.esprit.tpfoyer17.entities.Universite;
import tn.esprit.tpfoyer17.repositories.BlocRepository;
import tn.esprit.tpfoyer17.repositories.ChambreRepository;
import tn.esprit.tpfoyer17.repositories.EtudiantRepository;
import tn.esprit.tpfoyer17.repositories.FoyerRepository;
import tn.esprit.tpfoyer17.repositories.ReservationRepository;
import tn.esprit.tpfoyer17.repositories.UniversiteRepository;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

class MissingEntityServiceTest {

    @Test
    void getByIdMethodsReturnNotFoundWhenEntityIsMissing() {
        BlocRepository blocs = mock(BlocRepository.class);
        ChambreRepository chambres = mock(ChambreRepository.class);
        EtudiantRepository etudiants = mock(EtudiantRepository.class);
        FoyerRepository foyers = mock(FoyerRepository.class);
        UniversiteRepository universites = mock(UniversiteRepository.class);
        ReservationRepository reservations = mock(ReservationRepository.class);
        when(blocs.findById(1L)).thenReturn(Optional.empty());
        when(chambres.findById(2L)).thenReturn(Optional.empty());
        when(etudiants.findById(3L)).thenReturn(Optional.empty());
        when(foyers.findById(4L)).thenReturn(Optional.empty());
        when(universites.findById(5L)).thenReturn(Optional.empty());
        when(reservations.findById("R6")).thenReturn(Optional.empty());

        assertNotFound(() -> new BlocService(blocs, chambres).getBlocById(1L));
        assertNotFound(() -> new ChambreService(chambres).getChambreById(2L));
        assertNotFound(() -> new EtudiantService(etudiants).getEtudiantById(3L));
        assertNotFound(() -> new FoyerService(foyers, universites).getFoyerById(4L));
        assertNotFound(() -> new UniversiteService(universites, foyers).getUniversiteById(5L));
        assertNotFound(() -> new ReservationService(reservations, etudiants, chambres, blocs).getReservationById("R6"));
    }

    @Test
    void assigningChambresToMissingBlocReturnsNotFound() {
        BlocRepository blocs = mock(BlocRepository.class);
        when(blocs.findById(9L)).thenReturn(Optional.empty());

        assertNotFound(() -> new BlocService(blocs, mock(ChambreRepository.class))
                .affecterChambresABloc(java.util.List.of(1L), 9L));
    }

    @Test
    void addingFoyerForMissingUniversityReturnsNotFoundWithoutSavingFoyer() {
        FoyerRepository foyers = mock(FoyerRepository.class);
        UniversiteRepository universites = mock(UniversiteRepository.class);
        when(universites.findById(10L)).thenReturn(Optional.empty());
        Foyer foyer = mock(Foyer.class);

        assertNotFound(() -> new FoyerService(foyers, universites).ajouterFoyerEtAffecterAUniversite(foyer, 10L));

        verifyNoInteractions(foyers);
    }

    @Test
    void assigningFoyerToMissingUniversityOrFoyerReturnsNotFound() {
        UniversiteRepository universites = mock(UniversiteRepository.class);
        FoyerRepository foyers = mock(FoyerRepository.class);
        UniversiteService service = new UniversiteService(universites, foyers);
        when(universites.findByNomUniversite("missing")).thenReturn(null);
        when(universites.findByNomUniversite("existing")).thenReturn(mock(Universite.class));
        when(foyers.findById(12L)).thenReturn(Optional.empty());

        assertNotFound(() -> service.affecterFoyerAUniversite(12L, "missing"));
        assertNotFound(() -> service.affecterFoyerAUniversite(12L, "existing"));
        verify(universites, never()).save(any());
    }

    private void assertNotFound(org.junit.jupiter.api.function.Executable call) {
        ResponseStatusException exception = assertThrows(ResponseStatusException.class, call);
        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }
}
