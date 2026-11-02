package tn.esprit.tpfoyer17.dto;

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
public class EtudiantRequest {
    private Long idEtudiant;
    private String nomEtudiant;
    private String prenomEtudiant;
    private long cinEtudiant;
    private Date dateNaissance;
    private Set<ReservationRef> reservations;

    public Etudiant toEntity(boolean includeId) {
        Etudiant.EtudiantBuilder builder = Etudiant.builder().nomEtudiant(nomEtudiant).prenomEtudiant(prenomEtudiant)
                .cinEtudiant(cinEtudiant).dateNaissance(dateNaissance);
        if (includeId) builder.idEtudiant(idEtudiant == null ? 0 : idEtudiant);
        if (reservations != null) builder.reservations(reservations.stream().map(ref -> {
            if (ref == null || ref.idReservation == null || ref.idReservation.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "reservations.idReservation must not be blank");
            }
            return Reservation.builder().idReservation(ref.idReservation).build();
        }).collect(Collectors.toSet()));
        return builder.build();
    }

    @Setter @NoArgsConstructor
    public static class ReservationRef { private String idReservation; }
}
