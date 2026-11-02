package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.repositories.FoyerRepository;
import tn.esprit.tpfoyer17.repositories.UniversiteRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class FoyerServiceMockitoTest {
    private FoyerRepository foyerRepository;
    private FoyerService foyerService;

    @BeforeEach
    void setUp() {
        foyerRepository = mock(FoyerRepository.class);
        foyerService = new FoyerService(foyerRepository, mock(UniversiteRepository.class));
    }

    @Test
    void addFoyerSavesAndReturnsFoyer() {
        Foyer foyer = foyer("Résidence A", 120);
        Foyer persisted = foyer(101L, "Résidence A", 120);
        when(foyerRepository.save(foyer)).thenReturn(persisted);

        assertSame(persisted, foyerService.addFoyer(foyer));
        verify(foyerRepository).save(foyer);
        verifyNoMoreInteractions(foyerRepository);
    }

    @Test
    void readFoyerReturnsRequestedFoyerAndAllFoyers() {
        Foyer foyer = foyer(7L, "Résidence B", 80);
        when(foyerRepository.findById(7L)).thenReturn(Optional.of(foyer));
        when(foyerRepository.findAll()).thenReturn(List.of(foyer));

        assertSame(foyer, foyerService.getFoyerById(7L));
        assertEquals(List.of(foyer), foyerService.getAllFoyers());
        verify(foyerRepository).findById(7L);
        verify(foyerRepository).findAll();
        verifyNoMoreInteractions(foyerRepository);
    }

    @Test
    void updateFoyerSavesAndReturnsUpdatedFoyer() {
        Foyer foyer = foyer(15L, "Résidence C rénovée", 95);
        when(foyerRepository.save(foyer)).thenReturn(foyer);

        assertSame(foyer, foyerService.updateFoyer(foyer));
        verify(foyerRepository).save(foyer);
        verifyNoMoreInteractions(foyerRepository);
    }

    @Test
    void deleteFoyerDeletesById() {
        foyerService.deleteFoyer(12L);

        verify(foyerRepository).deleteById(12L);
        verifyNoMoreInteractions(foyerRepository);
    }

    private Foyer foyer(String name, long capacity) {
        return Foyer.builder().nomFoyer(name).capaciteFoyer(capacity).build();
    }

    private Foyer foyer(long id, String name, long capacity) {
        return Foyer.builder().idFoyer(id).nomFoyer(name).capaciteFoyer(capacity).build();
    }
}
