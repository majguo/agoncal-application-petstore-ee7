package org.agoncal.application.petstore.repository;

import java.util.Optional;
import org.agoncal.application.petstore.model.Country;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface CountryRepository extends JpaRepository<Country, Long>, JpaSpecificationExecutor<Country> {
    Optional<Country> findByIsoCode(String isoCode);
}
