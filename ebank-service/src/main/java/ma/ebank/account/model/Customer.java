package ma.ebank.account.model;

import lombok.*;

/** Représentation locale (non persistée) d'un client de customer-service. */
@Getter @Setter
@NoArgsConstructor @AllArgsConstructor
@Builder
@ToString
public class Customer {
    private Long id;
    private String firstName;
    private String lastName;
    private String email;
}
