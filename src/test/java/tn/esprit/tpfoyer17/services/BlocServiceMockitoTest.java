package tn.esprit.tpfoyer17.services;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tpfoyer17.entities.Bloc;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.repositories.BlocRepository;
import tn.esprit.tpfoyer17.repositories.ChambreRepository;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class BlocServiceMockitoTest {

    private BlocRepository blocRepository;
    private ChambreRepository chambreRepository;
    private BlocService blocService;

    @BeforeEach
    void setUp() {
        blocRepository = mock(BlocRepository.class);
        chambreRepository = mock(ChambreRepository.class);
        blocService = new BlocService(blocRepository, chambreRepository);
    }

    @Test
    void addBlocSavesAndReturnsBloc() {
        Bloc toSave = bloc("Bloc A", 50);
        Bloc saved = bloc(1L, "Bloc A", 50);

        when(blocRepository.save(toSave)).thenReturn(saved);

        Bloc result = blocService.addBloc(toSave);

        assertSame(saved, result);
        verify(blocRepository).save(toSave);
        verifyNoMoreInteractions(blocRepository);
    }

    @Test
    void readBlocReturnsRequestedBlocAndAllBlocs() {
        Bloc bloc1 = bloc(1L, "Bloc A", 50);
        Bloc bloc2 = bloc(2L, "Bloc B", 80);

        when(blocRepository.findById(1L)).thenReturn(Optional.of(bloc1));
        when(blocRepository.findAll()).thenReturn(List.of(bloc1, bloc2));

        assertSame(bloc1, blocService.getBlocById(1L));
        assertEquals(List.of(bloc1, bloc2), blocService.getAllBlocs());

        verify(blocRepository).findById(1L);
        verify(blocRepository).findAll();
        verifyNoMoreInteractions(blocRepository);
    }

    @Test
    void getBlocByIdThrowsNotFoundWhenMissing() {
        when(blocRepository.findById(999L)).thenReturn(Optional.empty());

        assertThrows(ResponseStatusException.class, () -> blocService.getBlocById(999L));
        verify(blocRepository).findById(999L);
        verifyNoMoreInteractions(blocRepository);
    }

    @Test
    void updateBlocSavesAndReturnsUpdatedBloc() {
        Bloc bloc = bloc(1L, "Bloc Modifié", 65);
        when(blocRepository.save(bloc)).thenReturn(bloc);

        assertSame(bloc, blocService.updateBloc(bloc));
        verify(blocRepository).save(bloc);
        verifyNoMoreInteractions(blocRepository);
    }

    @Test
    void deleteBlocDeletesById() {
        blocService.deleteBloc(10L);

        verify(blocRepository).deleteById(10L);
        verifyNoMoreInteractions(blocRepository);
    }

    @Test
    void affecterChambresABlocAssignsAndSaves() {
        Bloc bloc = bloc(1L, "Bloc Principal", 100);
        Chambre c1 = Chambre.builder().idChambre(101L).numeroChambre(101).build();
        Chambre c2 = Chambre.builder().idChambre(102L).numeroChambre(102).build();
        List<Long> chambreIds = List.of(101L, 102L);

        when(blocRepository.findById(1L)).thenReturn(Optional.of(bloc));
        when(chambreRepository.findAllById(chambreIds)).thenReturn(List.of(c1, c2));

        Bloc result = blocService.affecterChambresABloc(chambreIds, 1L);

        assertSame(bloc, result);
        assertEquals(bloc, c1.getBloc());
        assertEquals(bloc, c2.getBloc());
        verify(blocRepository, atLeastOnce()).save(bloc);
    }

    private Bloc bloc(String name, long capacity) {
        return Bloc.builder().nomBloc(name).capaciteBloc(capacity).build();
    }

    private Bloc bloc(long id, String name, long capacity) {
        return Bloc.builder().idBloc(id).nomBloc(name).capaciteBloc(capacity).build();
    }
}
