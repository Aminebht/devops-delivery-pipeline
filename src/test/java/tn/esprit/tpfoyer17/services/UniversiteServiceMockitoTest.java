package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.entities.Universite;
import tn.esprit.tpfoyer17.repositories.FoyerRepository;
import tn.esprit.tpfoyer17.repositories.UniversiteRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class UniversiteServiceMockitoTest {
    private UniversiteRepository universiteRepository;
    private FoyerRepository foyerRepository;
    private UniversiteService universiteService;

    @BeforeEach
    void setUp() {
        universiteRepository = mock(UniversiteRepository.class);
        foyerRepository = mock(FoyerRepository.class);
        universiteService = new UniversiteService(universiteRepository, foyerRepository);
    }

    @Test
    void addUniversiteSavesAndReturnsUniversite() {
        Universite universite = universite("ESPRIT", "Ariana");
        Universite persisted = universite(3L, "ESPRIT", "Ariana");
        when(universiteRepository.save(universite)).thenReturn(persisted);

        assertSame(persisted, universiteService.addUniversite(universite));
        verify(universiteRepository).save(universite);
        verifyNoMoreInteractions(universiteRepository, foyerRepository);
    }

    @Test
    void readUniversiteReturnsRequestedUniversiteAndAllUniversites() {
        Universite universite = universite(7L, "ESPRIT", "Ariana");
        when(universiteRepository.findById(7L)).thenReturn(Optional.of(universite));
        when(universiteRepository.findAll()).thenReturn(List.of(universite));

        assertSame(universite, universiteService.getUniversiteById(7L));
        assertEquals(List.of(universite), universiteService.getAllUniversites());
        verify(universiteRepository).findById(7L);
        verify(universiteRepository).findAll();
        verifyNoMoreInteractions(universiteRepository, foyerRepository);
    }

    @Test
    void updateUniversiteSavesAndReturnsUpdatedUniversite() {
        Universite universite = universite(9L, "ESPRIT Ghazela", "Ghazela");
        when(universiteRepository.save(universite)).thenReturn(universite);

        assertSame(universite, universiteService.updateUniversite(universite));
        verify(universiteRepository).save(universite);
        verifyNoMoreInteractions(universiteRepository, foyerRepository);
    }

    @Test
    void deleteUniversiteDeletesById() {
        universiteService.deleteUniversite(12L);

        verify(universiteRepository).deleteById(12L);
        verifyNoMoreInteractions(universiteRepository, foyerRepository);
    }

    @Test
    void affecterFoyerAUniversiteLinksFoyerFoundByIdToUniversiteFoundByName() {
        Universite universite = universite(4L, "ESPRIT", "Ariana");
        Foyer foyer = Foyer.builder().idFoyer(20L).nomFoyer("Foyer Ariana").capaciteFoyer(200).build();
        when(universiteRepository.findByNomUniversite("ESPRIT")).thenReturn(universite);
        when(foyerRepository.findById(20L)).thenReturn(Optional.of(foyer));
        when(universiteRepository.save(universite)).thenReturn(universite);

        Universite result = universiteService.affecterFoyerAUniversite(20L, "ESPRIT");

        assertSame(universite, result);
        assertSame(foyer, result.getFoyer());
        verify(universiteRepository).save(universite);
    }

    @Test
    void desaffecterFoyerAUniversiteRemovesFoyerAndSaves() {
        Foyer foyer = Foyer.builder().idFoyer(20L).nomFoyer("Foyer Ariana").capaciteFoyer(200).build();
        Universite universite = universite(4L, "ESPRIT", "Ariana");
        universite.setFoyer(foyer);
        when(universiteRepository.findById(4L)).thenReturn(Optional.of(universite));
        when(universiteRepository.save(universite)).thenReturn(universite);

        Universite result = universiteService.desaffecterFoyerAUniversite(4L);

        assertNull(result.getFoyer());
        verify(universiteRepository).save(universite);
        verifyNoInteractions(foyerRepository);
    }

    private Universite universite(String name, String address) {
        return Universite.builder().nomUniversite(name).adresse(address).build();
    }

    private Universite universite(long id, String name, String address) {
        return Universite.builder().idUniversite(id).nomUniversite(name).adresse(address).build();
    }
}
