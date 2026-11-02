package tn.esprit.tpfoyer17.dto;

import lombok.Setter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tpfoyer17.entities.Bloc;
import tn.esprit.tpfoyer17.entities.Chambre;
import tn.esprit.tpfoyer17.entities.Foyer;

import java.util.Set;
import java.util.stream.Collectors;

@Setter
@NoArgsConstructor
public class BlocRequest {
    private Long idBloc;
    private String nomBloc;
    private long capaciteBloc;
    private FoyerRef foyer;
    private Set<ChambreRef> chambres;

    public Bloc toEntity(boolean includeId) {
        Bloc.BlocBuilder builder = Bloc.builder().nomBloc(nomBloc).capaciteBloc(capaciteBloc);
        if (includeId) builder.idBloc(idBloc == null ? 0 : idBloc);
        if (foyer != null) {
            if (foyer.idFoyer == null || foyer.idFoyer <= 0) throw invalidReference("foyer.idFoyer");
            builder.foyer(Foyer.builder().idFoyer(foyer.idFoyer).build());
        }
        if (chambres != null) builder.chambres(chambres.stream().map(ref -> {
            if (ref == null || ref.idChambre <= 0) throw invalidReference("chambres.idChambre");
            return Chambre.builder().idChambre(ref.idChambre).build();
        }).collect(Collectors.toSet()));
        return builder.build();
    }

    private static ResponseStatusException invalidReference(String field) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, field + " must identify an existing entity");
    }

    @Setter @NoArgsConstructor
    public static class FoyerRef { private Long idFoyer; }
    @Setter @NoArgsConstructor
    public static class ChambreRef { private long idChambre; }
}
