package tn.esprit.tpfoyer17.controllers;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import tn.esprit.tpfoyer17.entities.*;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;
import tn.esprit.tpfoyer17.repositories.EtudiantRepository;
import tn.esprit.tpfoyer17.services.*;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.setup.MockMvcBuilders.standaloneSetup;

class RequestDtoControllerTest {

    @Test void blocCreateAndUpdateMapOnlyAllowedFieldsAndIdReferences() throws Exception {
        IBlocService service = mock(IBlocService.class);
        when(service.addBloc(any())).thenAnswer(call -> call.getArgument(0));
        when(service.updateBloc(any())).thenAnswer(call -> call.getArgument(0));
        MockMvc mvc = standaloneSetup(new BlocController(service)).build();
        mvc.perform(post("/api/blocs/add").contentType("application/json").content("""
                {"idBloc":91,"nomBloc":"A","capaciteBloc":20,"foyer":{"idFoyer":7,"nomFoyer":"forged"},"chambres":[{"idChambre":4,"numeroChambre":99}],"unknown":"ignored"}
                """)).andExpect(status().isOk());
        var create = org.mockito.ArgumentCaptor.forClass(Bloc.class);
        verify(service).addBloc(create.capture());
        assertEquals(0, create.getValue().getIdBloc());
        assertEquals(7, create.getValue().getFoyer().getIdFoyer());
        assertNull(create.getValue().getFoyer().getNomFoyer());
        assertEquals(4, create.getValue().getChambres().iterator().next().getIdChambre());
        assertEquals(0, create.getValue().getChambres().iterator().next().getNumeroChambre());

        mvc.perform(put("/api/blocs/update").contentType("application/json").content("""
                {"idBloc":13,"nomBloc":"B","capaciteBloc":30,"foyer":{"idFoyer":8}}
                """)).andExpect(status().isOk());
        var update = org.mockito.ArgumentCaptor.forClass(Bloc.class);
        verify(service).updateBloc(update.capture());
        assertEquals(13, update.getValue().getIdBloc());
    }

    @Test void chambreCreateAndUpdateKeepEnumAndIgnoreGeneratedCreateIdAndHiddenRelations() throws Exception {
        IChambreService service = mock(IChambreService.class);
        when(service.addChambre(any())).thenAnswer(call -> call.getArgument(0));
        when(service.updateChambre(any())).thenAnswer(call -> call.getArgument(0));
        MockMvc mvc = standaloneSetup(new ChambreController(service)).build();
        mvc.perform(post("/api/chambres/add").contentType("application/json").content("{\"idChambre\":8,\"numeroChambre\":101,\"typeChambre\":\"DOUBLE\",\"bloc\":{\"idBloc\":4}}"))
                .andExpect(status().isOk());
        var created = org.mockito.ArgumentCaptor.forClass(Chambre.class);
        verify(service).addChambre(created.capture());
        assertEquals(0, created.getValue().getIdChambre());
        assertEquals(TypeChambre.DOUBLE, created.getValue().getTypeChambre());
        assertNull(created.getValue().getBloc());
        mvc.perform(put("/api/chambres/update").contentType("application/json").content("{\"idChambre\":8,\"numeroChambre\":102,\"typeChambre\":\"TRIPLE\",\"bloc\":{\"idBloc\":4}}"))
                .andExpect(status().isOk());
        var updated = org.mockito.ArgumentCaptor.forClass(Chambre.class);
        verify(service).updateChambre(updated.capture());
        assertEquals(8, updated.getValue().getIdChambre());
        assertEquals(TypeChambre.TRIPLE, updated.getValue().getTypeChambre());
        assertNull(updated.getValue().getBloc());
    }

    @Test void etudiantCreateAndUpdateMapDatesAndReservationIdsOnly() throws Exception {
        IEtudiantService service = mock(IEtudiantService.class);
        EtudiantRepository repository = mock(EtudiantRepository.class);
        when(repository.save(any())).thenAnswer(call -> call.getArgument(0));
        when(service.updateEtudiant(any())).thenAnswer(call -> call.getArgument(0));
        MockMvc mvc = standaloneSetup(new EtudiantController(service, repository)).build();
        long birthday = 946684800000L;
        mvc.perform(post("/api/etudiants/add").contentType("application/json").content("{\"idEtudiant\":2,\"nomEtudiant\":\"A\",\"prenomEtudiant\":\"B\",\"cinEtudiant\":123,\"dateNaissance\":\"2000-01-01T00:00:00.000+00:00\",\"reservations\":[{\"idReservation\":\"R1\",\"estValide\":false}]}"))
                .andExpect(status().isOk());
        var created = org.mockito.ArgumentCaptor.forClass(Etudiant.class);
        verify(repository).save(created.capture());
        assertEquals(0, created.getValue().getIdEtudiant());
        assertEquals(new Date(birthday), created.getValue().getDateNaissance());
        assertEquals("R1", created.getValue().getReservations().iterator().next().getIdReservation());
        mvc.perform(put("/api/etudiants/update").contentType("application/json").content("{\"idEtudiant\":12,\"nomEtudiant\":\"C\",\"prenomEtudiant\":\"D\",\"cinEtudiant\":456,\"dateNaissance\":946684800000}"))
                .andExpect(status().isOk());
        var updated = org.mockito.ArgumentCaptor.forClass(Etudiant.class);
        verify(service).updateEtudiant(updated.capture());
        assertEquals(12, updated.getValue().getIdEtudiant());
        assertEquals(new Date(birthday), updated.getValue().getDateNaissance());
    }

    @Test void foyerCreateUpdateAndAssignIgnoreRelationsAndCreateIds() throws Exception {
        IFoyerService service = mock(IFoyerService.class);
        when(service.addFoyer(any())).thenAnswer(call -> call.getArgument(0));
        when(service.updateFoyer(any())).thenAnswer(call -> call.getArgument(0));
        when(service.ajouterFoyerEtAffecterAUniversite(any(), anyLong())).thenAnswer(call -> call.getArgument(0));
        MockMvc mvc = standaloneSetup(new FoyerController(service)).build();
        mvc.perform(post("/api/foyers/add").contentType("application/json").content("{\"idFoyer\":4,\"nomFoyer\":\"F\",\"capaciteFoyer\":100,\"universite\":{\"idUniversite\":3},\"blocs\":[{\"idBloc\":5}]}"))
                .andExpect(status().isOk());
        var created = org.mockito.ArgumentCaptor.forClass(Foyer.class);
        verify(service).addFoyer(created.capture());
        assertEquals(0, created.getValue().getIdFoyer());
        assertNull(created.getValue().getUniversite());
        assertNull(created.getValue().getBlocs());
        mvc.perform(put("/api/foyers/update").contentType("application/json").content("{\"idFoyer\":6,\"nomFoyer\":\"G\",\"capaciteFoyer\":200}"))
                .andExpect(status().isOk());
        var updated = org.mockito.ArgumentCaptor.forClass(Foyer.class);
        verify(service).updateFoyer(updated.capture());
        assertEquals(6, updated.getValue().getIdFoyer());
        mvc.perform(post("/api/foyers/ajouter-affecter?idUniversite=22").contentType("application/json").content("{\"idFoyer\":99,\"nomFoyer\":\"H\",\"capaciteFoyer\":300,\"universite\":{\"idUniversite\":1}}"))
                .andExpect(status().isOk());
        var assigned = org.mockito.ArgumentCaptor.forClass(Foyer.class);
        verify(service).ajouterFoyerEtAffecterAUniversite(assigned.capture(), eq(22L));
        assertEquals(0, assigned.getValue().getIdFoyer());
        assertNull(assigned.getValue().getUniversite());
    }

    @Test void reservationUpdatePreservesServerValidityAndMapsDateAndStudentIds() throws Exception {
        IReservationService service = mock(IReservationService.class);
        when(service.getReservationById("R2")).thenReturn(Reservation.builder().idReservation("R2").estValide(false).build());
        when(service.getReservationById("R3")).thenReturn(Reservation.builder().idReservation("R3").estValide(true).build());
        when(service.updateReservation(any())).thenAnswer(call -> call.getArgument(0));
        MockMvc mvc = standaloneSetup(new ReservationController(service)).build();
        mvc.perform(put("/api/reservations/update").contentType("application/json").content("{\"idReservation\":\"R2\",\"anneeUniversitaire\":1735689600000,\"estValide\":true,\"etudiants\":[{\"idEtudiant\":19,\"cinEtudiant\":999}]}"))
                .andExpect(status().isOk());
        mvc.perform(put("/api/reservations/update").contentType("application/json").content("{\"idReservation\":\"R3\",\"anneeUniversitaire\":1735689600000}"))
                .andExpect(status().isOk());

        var captured = org.mockito.ArgumentCaptor.forClass(Reservation.class);
        verify(service, times(2)).updateReservation(captured.capture());
        assertEquals("R2", captured.getAllValues().get(0).getIdReservation());
        assertEquals(new Date(1735689600000L), captured.getAllValues().get(0).getAnneeUniversitaire());
        assertFalse(captured.getAllValues().get(0).isEstValide());
        assertEquals(19, captured.getAllValues().get(0).getEtudiants().iterator().next().getIdEtudiant());
        assertEquals(0, captured.getAllValues().get(0).getEtudiants().iterator().next().getCinEtudiant());
        assertTrue(captured.getAllValues().get(1).isEstValide());
    }
    @Test void universiteCreateAndUpdateMapFoyerByIdOnlyAndIgnoreCreateId() throws Exception {
        IUniversiteService service = mock(IUniversiteService.class);
        when(service.addUniversite(any())).thenAnswer(call -> call.getArgument(0));
        when(service.updateUniversite(any())).thenAnswer(call -> call.getArgument(0));
        MockMvc mvc = standaloneSetup(new UniversiteController(service)).build();
        mvc.perform(post("/api/univeristes/add").contentType("application/json").content("{\"idUniversite\":7,\"nomUniversite\":\"U\",\"adresse\":\"A\",\"foyer\":{\"idFoyer\":14,\"nomFoyer\":\"forged\",\"blocs\":[{\"idBloc\":1}]}}"))
                .andExpect(status().isOk());
        var created = org.mockito.ArgumentCaptor.forClass(Universite.class);
        verify(service).addUniversite(created.capture());
        assertEquals(0, created.getValue().getIdUniversite());
        assertEquals(14, created.getValue().getFoyer().getIdFoyer());
        assertNull(created.getValue().getFoyer().getNomFoyer());
        assertNull(created.getValue().getFoyer().getBlocs());
        mvc.perform(put("/api/univeristes/update").contentType("application/json").content("{\"idUniversite\":9,\"nomUniversite\":\"U2\",\"adresse\":\"B\",\"foyer\":{\"idFoyer\":15}}"))
                .andExpect(status().isOk());
        var updated = org.mockito.ArgumentCaptor.forClass(Universite.class);
        verify(service).updateUniversite(updated.capture());
        assertEquals(9, updated.getValue().getIdUniversite());
        assertEquals(15, updated.getValue().getFoyer().getIdFoyer());
    }
    @Test void updatesWithoutIdsKeepDefaultIdsAndAllowAbsentOptionalRelations() throws Exception {
        IBlocService blocService = mock(IBlocService.class);
        when(blocService.updateBloc(any())).thenAnswer(call -> call.getArgument(0));
        standaloneSetup(new BlocController(blocService)).build()
                .perform(put("/api/blocs/update").contentType("application/json").content("{\"nomBloc\":\"B\",\"capaciteBloc\":30}"))
                .andExpect(status().isOk());
        var bloc = org.mockito.ArgumentCaptor.forClass(Bloc.class);
        verify(blocService).updateBloc(bloc.capture());
        assertEquals(0, bloc.getValue().getIdBloc());
        assertNull(bloc.getValue().getFoyer());
        assertNull(bloc.getValue().getChambres());

        IChambreService chambreService = mock(IChambreService.class);
        when(chambreService.updateChambre(any())).thenAnswer(call -> call.getArgument(0));
        standaloneSetup(new ChambreController(chambreService)).build()
                .perform(put("/api/chambres/update").contentType("application/json").content("{\"numeroChambre\":30}"))
                .andExpect(status().isOk());
        var chambre = org.mockito.ArgumentCaptor.forClass(Chambre.class);
        verify(chambreService).updateChambre(chambre.capture());
        assertEquals(0, chambre.getValue().getIdChambre());

        IEtudiantService etudiantService = mock(IEtudiantService.class);
        when(etudiantService.updateEtudiant(any())).thenAnswer(call -> call.getArgument(0));
        standaloneSetup(new EtudiantController(etudiantService, mock(EtudiantRepository.class))).build()
                .perform(put("/api/etudiants/update").contentType("application/json").content("{\"nomEtudiant\":\"N\"}"))
                .andExpect(status().isOk());
        var etudiant = org.mockito.ArgumentCaptor.forClass(Etudiant.class);
        verify(etudiantService).updateEtudiant(etudiant.capture());
        assertEquals(0, etudiant.getValue().getIdEtudiant());
        assertNull(etudiant.getValue().getReservations());

        IFoyerService foyerService = mock(IFoyerService.class);
        when(foyerService.updateFoyer(any())).thenAnswer(call -> call.getArgument(0));
        standaloneSetup(new FoyerController(foyerService)).build()
                .perform(put("/api/foyers/update").contentType("application/json").content("{\"nomFoyer\":\"F\"}"))
                .andExpect(status().isOk());
        var foyer = org.mockito.ArgumentCaptor.forClass(Foyer.class);
        verify(foyerService).updateFoyer(foyer.capture());
        assertEquals(0, foyer.getValue().getIdFoyer());

        IUniversiteService universiteService = mock(IUniversiteService.class);
        when(universiteService.updateUniversite(any())).thenAnswer(call -> call.getArgument(0));
        standaloneSetup(new UniversiteController(universiteService)).build()
                .perform(put("/api/univeristes/update").contentType("application/json").content("{\"nomUniversite\":\"U\"}"))
                .andExpect(status().isOk());
        var universite = org.mockito.ArgumentCaptor.forClass(Universite.class);
        verify(universiteService).updateUniversite(universite.capture());
        assertEquals(0, universite.getValue().getIdUniversite());
        assertNull(universite.getValue().getFoyer());
    }
    @Test void malformedRelationshipReferencesReturnBadRequestBeforeServiceCalls() throws Exception {
        IBlocService blocService = mock(IBlocService.class);
        MockMvc blocMvc = standaloneSetup(new BlocController(blocService)).build();
        for (String body : new String[]{"""
                {"nomBloc":"A","capaciteBloc":1,"foyer":{}}
                """, """
                {"nomBloc":"A","capaciteBloc":1,"chambres":[null]}
                """, """
                {"nomBloc":"A","capaciteBloc":1,"chambres":[{}]}
                """, """
                {"nomBloc":"A","capaciteBloc":1,"chambres":[{"idChambre":-1}]}
                """}) {
            blocMvc.perform(post("/api/blocs/add").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(blocService);

        IEtudiantService etudiantService = mock(IEtudiantService.class);
        EtudiantRepository etudiantRepository = mock(EtudiantRepository.class);
        MockMvc etudiantMvc = standaloneSetup(new EtudiantController(etudiantService, etudiantRepository)).build();
        for (String body : new String[]{"""
                {"reservations":[null]}
                """, """
                {"reservations":[{}]}
                """, """
                {"reservations":[{"idReservation":"  "}]}
                """}) {
            etudiantMvc.perform(post("/api/etudiants/add").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(etudiantService, etudiantRepository);

        IReservationService reservationService = mock(IReservationService.class);
        MockMvc reservationMvc = standaloneSetup(new ReservationController(reservationService)).build();
        for (String body : new String[]{"""
                {"etudiants":[null]}
                """, """
                {"etudiants":[{}]}
                """, """
                {"etudiants":[{"idEtudiant":0}]}
                """}) {
            reservationMvc.perform(put("/api/reservations/update").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(reservationService);

        IUniversiteService universiteService = mock(IUniversiteService.class);
        MockMvc universiteMvc = standaloneSetup(new UniversiteController(universiteService)).build();
        for (String body : new String[]{"""
                {"foyer":{}}
                """, """
                {"foyer":{"idFoyer":-1}}
                """}) {
            universiteMvc.perform(post("/api/univeristes/add").contentType("application/json").content(body))
                    .andExpect(status().isBadRequest());
        }
        verifyNoInteractions(universiteService);
    }
}
