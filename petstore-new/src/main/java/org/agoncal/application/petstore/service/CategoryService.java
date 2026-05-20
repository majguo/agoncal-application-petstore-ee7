package org.agoncal.application.petstore.service;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Category;
import org.agoncal.application.petstore.repository.CategoryRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Loggable
public class CategoryService {

    private final CategoryRepository categoryRepository;

    public CategoryService(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    public Category persist(Category category) { return categoryRepository.save(category); }
    public Category findById(Long id) { return categoryRepository.findById(id).orElse(null); }

    public void remove(Category category) {
        Category attached = categoryRepository.findById(category.getId())
                .orElseThrow(() -> new NoSuchElementException("Category not found: " + category.getId()));
        categoryRepository.delete(attached);
    }

    public Category merge(Category category) { return categoryRepository.save(category); }
    public List<Category> listAll() { return categoryRepository.findAll(); }

    public long count(Category example) { return categoryRepository.count(buildSpecification(example)); }

    public List<Category> page(Category example, int page, int pageSize) {
        return categoryRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    private Specification<Category> buildSpecification(@NotNull Category example) {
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
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
