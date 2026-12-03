package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;
import tn.esprit.tpfoyer17.repositories.ChambreRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ChambreServiceMockitoTest {
    private ChambreRepository chambreRepository;
    private ChambreService chambreService;

    @BeforeEach
    void setUp() {
        chambreRepository = mock(ChambreRepository.class);
        chambreService = new ChambreService(chambreRepository);
    }

    @Test
    void addChambreSavesAndReturnsChambre() {
        Chambre chambre = chambre(101, TypeChambre.SIMPLE);
        Chambre persisted = chambre(1L, 101, TypeChambre.SIMPLE);
        when(chambreRepository.save(chambre)).thenReturn(persisted);

        assertSame(persisted, chambreService.addChambre(chambre));
        verify(chambreRepository).save(chambre);
        verifyNoMoreInteractions(chambreRepository);
    }

    @Test
    void readChambreReturnsRequestedChambreAndAllChambres() {
        Chambre chambre = chambre(7L, 202, TypeChambre.DOUBLE);
        when(chambreRepository.findById(7L)).thenReturn(Optional.of(chambre));
        when(chambreRepository.findAll()).thenReturn(List.of(chambre));

        assertSame(chambre, chambreService.getChambreById(7L));
        assertEquals(List.of(chambre), chambreService.getAllChambres());
        verify(chambreRepository).findById(7L);
        verify(chambreRepository).findAll();
        verifyNoMoreInteractions(chambreRepository);
    }

    @Test
    void updateChambreSavesAndReturnsUpdatedChambre() {
        Chambre chambre = chambre(15L, 303, TypeChambre.TRIPLE);
        when(chambreRepository.save(chambre)).thenReturn(chambre);

        assertSame(chambre, chambreService.updateChambre(chambre));
        verify(chambreRepository).save(chambre);
        verifyNoMoreInteractions(chambreRepository);
    }

    @Test
    void deleteChambreDeletesById() {
        chambreService.deleteChambre(12L);

        verify(chambreRepository).deleteById(12L);
        verifyNoMoreInteractions(chambreRepository);
    }

    private Chambre chambre(long numero, TypeChambre type) {
        return Chambre.builder().numeroChambre(numero).typeChambre(type).build();
    }

    private Chambre chambre(long id, long numero, TypeChambre type) {
        return Chambre.builder().idChambre(id).numeroChambre(numero).typeChambre(type).build();
    }
}
