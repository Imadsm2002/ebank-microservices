package ma.ebank.customer.mcp;

import ma.ebank.customer.entities.Customer;
import ma.ebank.customer.repository.CustomerRepository;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Partie 2 : fonctionnalités de customer-service exposées comme outils MCP.
 * Endpoint MCP (Streamable HTTP) : http://localhost:8081/mcp
 *
 * Les descriptions sont lues par le LLM : elles doivent dire clairement
 * à quoi sert chaque outil et ce que contient chaque paramètre.
 */
@Component
public class CustomerMcpTools {

    private final CustomerRepository customerRepository;

    public CustomerMcpTools(CustomerRepository customerRepository) {
        this.customerRepository = customerRepository;
    }

    @McpTool(name = "getAllCustomers",
            description = "Retourne la liste de tous les clients de la banque (id, firstName, lastName, email).")
    public List<Customer> getAllCustomers() {
        return customerRepository.findAll();
    }

    @McpTool(name = "getCustomerById",
            description = "Retourne un client à partir de son identifiant numérique.")
    public Customer getCustomerById(
            @McpToolParam(description = "Identifiant numérique du client", required = true) Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Aucun client avec l'id " + id));
    }

    @McpTool(name = "searchCustomersByName",
            description = "Recherche les clients dont le prénom ou le nom contient le texte donné (insensible à la casse).")
    public List<Customer> searchCustomersByName(
            @McpToolParam(description = "Texte à rechercher dans le prénom ou le nom", required = true) String name) {
        return customerRepository
                .findByFirstNameContainingIgnoreCaseOrLastNameContainingIgnoreCase(name, name);
    }

    @McpTool(name = "createCustomer",
            description = "Crée un nouveau client et retourne le client créé avec son id.")
    public Customer createCustomer(
            @McpToolParam(description = "Prénom du client", required = true) String firstName,
            @McpToolParam(description = "Nom de famille du client", required = true) String lastName,
            @McpToolParam(description = "Adresse email du client (unique)", required = true) String email) {
        return customerRepository.save(Customer.builder()
                .firstName(firstName)
                .lastName(lastName)
                .email(email)
                .build());
    }
}
