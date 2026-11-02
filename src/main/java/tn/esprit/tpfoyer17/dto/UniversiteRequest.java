package tn.esprit.tpfoyer17.dto;

import lombok.Setter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tpfoyer17.entities.Foyer;
import tn.esprit.tpfoyer17.entities.Universite;

@Setter
@NoArgsConstructor
public class UniversiteRequest {
    private Long idUniversite;
    private String nomUniversite;
    private String adresse;
    private FoyerRef foyer;

    public Universite toEntity(boolean includeId) {
        Universite.UniversiteBuilder builder = Universite.builder().nomUniversite(nomUniversite).adresse(adresse);
        if (includeId) builder.idUniversite(idUniversite == null ? 0 : idUniversite);
        if (foyer != null) {
            if (foyer.idFoyer == null || foyer.idFoyer <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "foyer.idFoyer must be positive");
            }
            builder.foyer(Foyer.builder().idFoyer(foyer.idFoyer).build());
        }
        return builder.build();
    }

    @Setter @NoArgsConstructor
    public static class FoyerRef { private Long idFoyer; }
}
