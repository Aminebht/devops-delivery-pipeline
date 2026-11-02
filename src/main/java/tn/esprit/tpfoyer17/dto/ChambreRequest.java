package tn.esprit.tpfoyer17.dto;

import lombok.Setter;
import lombok.NoArgsConstructor;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.enumerations.TypeChambre;

@Setter
@NoArgsConstructor
public class ChambreRequest {
    private Long idChambre;
    private long numeroChambre;
    private TypeChambre typeChambre;

    public Chambre toEntity(boolean includeId) {
        Chambre.ChambreBuilder builder = Chambre.builder().numeroChambre(numeroChambre).typeChambre(typeChambre);
        if (includeId) builder.idChambre(idChambre == null ? 0 : idChambre);
        return builder.build();
    }
}
