package tn.esprit.tpfoyer17.dto;

import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import tn.esprit.tpfoyer17.entities.Etudiant;
import tn.esprit.tpfoyer17.entities.Reservation;

import java.util.Date;
import java.util.Set;
import java.util.stream.Collectors;

@Setter
@NoArgsConstructor
public class ReservationRequest {
    @Getter
    private String idReservation;
    private Date anneeUniversitaire;
    private Set<EtudiantRef> etudiants;

    public Reservation toEntity() {
        Reservation.ReservationBuilder builder = Reservation.builder().idReservation(idReservation)
                .anneeUniversitaire(anneeUniversitaire);
        if (etudiants != null) builder.etudiants(etudiants.stream().map(ref -> {
            if (ref == null || ref.idEtudiant <= 0) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "etudiants.idEtudiant must be positive");
            }
            return Etudiant.builder().idEtudiant(ref.idEtudiant).build();
        }).collect(Collectors.toSet()));
        return builder.build();
    }

    @Setter @NoArgsConstructor
    public static class EtudiantRef { private long idEtudiant; }
}
