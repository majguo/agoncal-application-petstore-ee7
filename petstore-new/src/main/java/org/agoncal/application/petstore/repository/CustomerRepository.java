package org.agoncal.application.petstore.repository;

import java.util.List;
import java.util.Optional;
import org.agoncal.application.petstore.model.Customer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long>, JpaSpecificationExecutor<Customer> {

    Optional<Customer> findByLogin(String login);

    boolean existsByLogin(String login);

    @Query("SELECT DISTINCT c FROM Customer c LEFT JOIN FETCH c.homeAddress.country ORDER BY c.id")
    List<Customer> findAllWithCountry();

    @Query("SELECT DISTINCT c FROM Customer c LEFT JOIN FETCH c.homeAddress.country WHERE c.id = :id")
    Optional<Customer> findByIdWithCountry(@Param("id") Long id);
}
