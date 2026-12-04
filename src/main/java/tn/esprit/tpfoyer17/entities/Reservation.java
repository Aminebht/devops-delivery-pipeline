package tn.esprit.tpfoyer17.entities;

import jakarta.persistence.*;
import lombok.*;
import lombok.experimental.FieldDefaults;

import java.io.Serializable;
import java.util.Date;
import java.util.Set;

@Entity
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@Builder
@ToString
@FieldDefaults(level = AccessLevel.PRIVATE)
public class Reservation implements Serializable {

    // Assigned by ReservationService (chambre + bloc + year); Hibernate cannot generate String ids.
    @Id
    String idReservation;

    Date anneeUniversitaire;

    boolean estValide;

    @ToString.Exclude
    @ManyToMany
    Set<Etudiant> etudiants;
}
