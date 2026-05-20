package org.agoncal.application.petstore.service;

import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Category;
import org.agoncal.application.petstore.model.Product;
import org.agoncal.application.petstore.repository.ProductRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Loggable
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    public Product persist(Product product) { return productRepository.save(product); }
    public Product findById(Long id) { return productRepository.findById(id).orElse(null); }

    public void remove(Product product) {
        Product attached = productRepository.findById(product.getId())
                .orElseThrow(() -> new NoSuchElementException("Product not found: " + product.getId()));
        productRepository.delete(attached);
    }

    public Product merge(Product product) { return productRepository.save(product); }
    public List<Product> listAll() { return productRepository.findAll(); }
    public List<Product> findByCategoryName(String name) { return productRepository.findByCategoryName(name); }

    public long count(Product example) { return productRepository.count(buildSpecification(example)); }

    public List<Product> page(Product example, int page, int pageSize) {
        return productRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    private Specification<Product> buildSpecification(Product example) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            String name = example.getName();
            if (name != null && !"".equals(name)) {
                predicates.add(cb.like(cb.lower(root.get("name")), '%' + name.toLowerCase() + '%'));
            }
            String description = example.getDescription();
            if (description != null && !"".equals(description)) {
                predicates.add(cb.like(cb.lower(root.get("description")), '%' + description.toLowerCase() + '%'));
            }
            Category category = example.getCategory();
            if (category != null) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
