package org.agoncal.application.petstore.repository;

import java.util.List;
import java.util.Optional;
import org.agoncal.application.petstore.model.Item;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long>, JpaSpecificationExecutor<Item> {

    @Query("SELECT i FROM Item i WHERE i.product.id = :productId")
    List<Item> findByProductId(@Param("productId") Long productId);

    @Query("SELECT i FROM Item i "
            + "WHERE LOWER(i.name) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "   OR LOWER(i.product.name) LIKE LOWER(CONCAT('%', :keyword, '%')) "
            + "ORDER BY i.product.category.name, i.product.name")
    List<Item> search(@Param("keyword") String keyword);

    @Query("SELECT DISTINCT i FROM Item i LEFT JOIN FETCH i.product ORDER BY i.id")
    List<Item> findAllWithProduct();

    @Query("SELECT DISTINCT i FROM Item i LEFT JOIN FETCH i.product WHERE i.id = :id")
    Optional<Item> findByIdWithProduct(@Param("id") Long id);
}
