package tn.esprit.tpfoyer17.controllers;

import org.junit.jupiter.api.Test;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;
import tn.esprit.tpfoyer17.services.IChambreService;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.*;

class ChambreControllerMockitoTest {

    @Test
    void getChambresParBlocEtTypeKeyWordDelegatesToService() {
        IChambreService chambreService = mock(IChambreService.class);
        ChambreController controller = new ChambreController(chambreService);
        List<Chambre> chambres = List.of(new Chambre());
        when(chambreService.getChambresParBlocEtTypeKeyWord(3L, TypeChambre.DOUBLE)).thenReturn(chambres);

        List<Chambre> result = controller.getChambresParBlocEtTypeKeyWord(3L, TypeChambre.DOUBLE);

        assertSame(chambres, result);
        verify(chambreService).getChambresParBlocEtTypeKeyWord(3L, TypeChambre.DOUBLE);
    }
}
