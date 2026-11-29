package tn.esprit.tpfoyer17.services;

import lombok.AccessLevel;
import lombok.AllArgsConstructor;
import lombok.experimental.FieldDefaults;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.entities.Universite;
import tn.esprit.tpfoyer17.repositories.FoyerRepository;
import tn.esprit.tpfoyer17.repositories.UniversiteRepository;

import java.util.List;

@Service
@AllArgsConstructor
@Slf4j
@FieldDefaults(level = AccessLevel.PRIVATE)
public class FoyerService implements IFoyerService{
    FoyerRepository foyerRepository;
    UniversiteRepository universiteRepository;

    @Override
    public Foyer addFoyer(Foyer foyer) {
        log.info("Adding foyer '{}'", foyer.getNomFoyer());
        log.debug("Foyer to add: {}", foyer);
        Foyer saved = foyerRepository.save(foyer);
        log.info("Foyer added with id {}", saved.getIdFoyer());
        return saved;
    }
    @Override
    public List<Foyer> getAllFoyers() {
        log.info("Retrieving all foyers");
        List<Foyer> foyers = (List<Foyer>) foyerRepository.findAll();
        log.debug("Retrieved {} foyer(s)", foyers.size());
        return foyers;
    }
    @Override
    public Foyer getFoyerById(long idFoyer) {
        log.info("Retrieving foyer {}", idFoyer);
        Foyer foyer = foyerRepository.findById(idFoyer)
                .orElseThrow(() -> {
                    log.warn("Foyer {} not found", idFoyer);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Foyer " + idFoyer + " not found");
                });
        log.debug("Found foyer: {}", foyer);
        return foyer;
    }
    @Override
    public void deleteFoyer(long idFoyer) {
        log.info("Deleting foyer {}", idFoyer);
        foyerRepository.deleteById(idFoyer);
        log.debug("Foyer {} deleted", idFoyer);
    }
    @Override
    public Foyer updateFoyer(Foyer foyer) {
        log.info("Updating foyer {}", foyer.getIdFoyer());
        log.debug("Foyer new values: {}", foyer);
        Foyer updated = foyerRepository.save(foyer);
        log.info("Foyer {} updated", updated.getIdFoyer());
        return updated;
    }

    @Override
    public Foyer ajouterFoyerEtAffecterAUniversite(Foyer foyer, long idUniversite) {
        log.info("Adding foyer '{}' and assigning it to universite {}", foyer.getNomFoyer(), idUniversite);
        Universite universite = universiteRepository.findById(idUniversite)
                .orElseThrow(() -> {
                    log.error("Cannot assign foyer '{}': universite {} not found", foyer.getNomFoyer(), idUniversite);
                    return new ResponseStatusException(HttpStatus.NOT_FOUND, "Universite " + idUniversite + " not found");
                });
        Foyer foyer1 = foyerRepository.save(foyer);
        log.debug("Foyer saved with id {}, linking it to universite '{}'", foyer1.getIdFoyer(), universite.getNomUniversite());
        universite.setFoyer(foyer1);
        universiteRepository.save(universite);
        log.info("Foyer {} assigned to universite {}", foyer1.getIdFoyer(), idUniversite);
        return foyer1 ;
    }


}
