package org.agoncal.application.petstore.repository;

import java.util.List;
import java.util.Optional;
import org.agoncal.application.petstore.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Query("SELECT p FROM Product p WHERE p.category.name = :pname")
    List<Product> findByCategoryName(@Param("pname") String name);

    @Query("SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.category ORDER BY p.id")
    List<Product> findAllWithCategory();

    @Query("SELECT DISTINCT p FROM Product p LEFT JOIN FETCH p.category WHERE p.id = :id")
    Optional<Product> findByIdWithCategory(@Param("id") Long id);
}
