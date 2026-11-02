package tn.esprit.tpfoyer17.dto;

import lombok.Setter;
import lombok.NoArgsConstructor;
import tn.esprit.tpfoyer17.entities.Foyer;

@Setter
@NoArgsConstructor
public class FoyerRequest {
    private Long idFoyer;
    private String nomFoyer;
    private long capaciteFoyer;

    public Foyer toEntity(boolean includeId) {
        Foyer.FoyerBuilder builder = Foyer.builder().nomFoyer(nomFoyer).capaciteFoyer(capaciteFoyer);
        if (includeId) builder.idFoyer(idFoyer == null ? 0 : idFoyer);
        return builder.build();
    }
}
