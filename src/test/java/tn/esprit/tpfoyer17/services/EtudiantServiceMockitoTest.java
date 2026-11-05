package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.tpfoyer17.entities.Etudiant;
import tn.esprit.tpfoyer17.repositories.EtudiantRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EtudiantServiceMockitoTest {

    private EtudiantRepository etudiantRepository;
    private EtudiantService etudiantService;

    @BeforeEach
    void setUp() {
        etudiantRepository = mock(EtudiantRepository.class);
        etudiantService = new EtudiantService(etudiantRepository);
    }

    @Test
    void addEtudiantSavesAndReturnsEtudiant() {
        Etudiant input = etudiant("Ben Salah", "Sana", 12345678L);
        Etudiant persisted = Etudiant.builder()
                .idEtudiant(101L)
                .nomEtudiant("Ben Salah")
                .prenomEtudiant("Sana")
                .cinEtudiant(12345678L)
                .build();

        when(etudiantRepository.save(input)).thenReturn(persisted);

        Etudiant result = etudiantService.addEtudiant(input);

        assertSame(persisted, result);
        assertEquals(101L, result.getIdEtudiant());
        verify(etudiantRepository).save(input);
        verifyNoMoreInteractions(etudiantRepository);
    }

    @Test
    void readEtudiantReturnsRequestedEtudiantAndAllEtudiants() {
        Etudiant persisted = Etudiant.builder()
                .idEtudiant(7L)
                .nomEtudiant("Mansour")
                .prenomEtudiant("Ali")
                .cinEtudiant(23456789L)
                .build();

        when(etudiantRepository.findById(7L))
                .thenReturn(Optional.of(persisted));
        when(etudiantRepository.findAll())
                .thenReturn(List.of(persisted));

        assertSame(persisted, etudiantService.getEtudiantById(7L));
        assertEquals(List.of(persisted),
                etudiantService.getAllEtudiants());

        verify(etudiantRepository).findById(7L);
        verify(etudiantRepository).findAll();
        verifyNoMoreInteractions(etudiantRepository);
    }

    @Test
    void updateEtudiantSavesAndReturnsUpdatedEtudiant() {
        Etudiant updated = Etudiant.builder()
                .idEtudiant(15L)
                .nomEtudiant("Trabelsi")
                .prenomEtudiant("Yasmine")
                .cinEtudiant(34567890L)
                .build();

        when(etudiantRepository.save(updated)).thenReturn(updated);

        Etudiant result = etudiantService.updateEtudiant(updated);

        assertSame(updated, result);
        assertEquals("Yasmine", result.getPrenomEtudiant());
        verify(etudiantRepository).save(updated);
        verifyNoMoreInteractions(etudiantRepository);
    }

    @Test
    void deleteEtudiantDeletesById() {
        etudiantService.deleteEtudiant(12L);

        verify(etudiantRepository).deleteById(12L);
        verifyNoMoreInteractions(etudiantRepository);
    }

    private Etudiant etudiant(String nom, String prenom, long cin) {
        return Etudiant.builder()
                .nomEtudiant(nom)
                .prenomEtudiant(prenom)
                .cinEtudiant(cin)
                .build();
    }
}