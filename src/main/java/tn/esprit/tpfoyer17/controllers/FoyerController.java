package tn.esprit.tpfoyer17.controllers;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.dto.FoyerRequest;
import tn.esprit.tpfoyer17.services.IFoyerService;

import java.util.List;

@RestController
@AllArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
@RequestMapping("api/foyers")
public class FoyerController {
    IFoyerService foyerService;

    @PostMapping("add")
    public Foyer addingFoyer(@RequestBody FoyerRequest request){
        log.debug("POST /api/foyers/add");
        return foyerService.addFoyer(request.toEntity(false));
    }
    @GetMapping("getAll")
    public List<Foyer> gettingAllFoyer(){
        log.debug("GET /api/foyers/getAll");
        return foyerService.getAllFoyers();
    }

    @GetMapping("get")
    public Foyer gettingFoyer(@RequestParam("idFoyer") long idFoyer){
        log.debug("GET /api/foyers/get?idFoyer={}", idFoyer);
        return foyerService.getFoyerById(idFoyer);
    }

    @DeleteMapping("delete/{idFoyer}")
    public void deletingFoyer(@PathVariable("idFoyer") long idFoyer){
        log.debug("DELETE /api/foyers/delete/{}", idFoyer);
        foyerService.deleteFoyer(idFoyer);
    }

    @PutMapping("update")
    public Foyer updatingFoyer(@RequestBody FoyerRequest request){
        log.debug("PUT /api/foyers/update");
        return foyerService.updateFoyer(request.toEntity(true));
    }
    @PostMapping("ajouter-affecter")
    Foyer ajouterFoyerEtAffecterAUniversite (@RequestBody FoyerRequest request, @RequestParam("idUniversite") long idUniversite){
        log.debug("POST /api/foyers/ajouter-affecter?idUniversite={}", idUniversite);
        return foyerService.ajouterFoyerEtAffecterAUniversite(request.toEntity(false),idUniversite);
    }

}
