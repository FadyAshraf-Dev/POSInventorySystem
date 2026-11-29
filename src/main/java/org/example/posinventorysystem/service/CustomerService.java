package org.example.posinventorysystem.service;

import org.example.posinventorysystem.model.Customer;
import org.example.posinventorysystem.repo.CustomerRepository;

import java.util.List;


public class CustomerService {
    private final CustomerRepository customerRepo = new CustomerRepository();

    public List<Customer> search(String term) {
        CurrentUser.requireLogin();
        return (term == null || term.isBlank()) ? customerRepo.findAll() : customerRepo.search(term.trim());
    }

    public int add(Customer customer) {
        CurrentUser.requireLogin();
        Check.that(customer != null, "Customer is required.");
        Validator.validatePerson(customer.getCustomerName(), customer.getPhone());
        return ServiceTx.run(conn -> customerRepo.insert(conn, customer));
    }

    public void update(Customer customer) {
        CurrentUser.requireLogin();
        Check.that(customer != null, "Customer is required.");
        Validator.validatePerson(customer.getCustomerName(), customer.getPhone());
        ServiceTx.run(conn -> customerRepo.update(conn, customer));
    }

    public void delete(int customerId) {
        CurrentUser.requireAdmin();
        ServiceTx.run(conn -> customerRepo.softDelete(conn, customerId));
    }
}
