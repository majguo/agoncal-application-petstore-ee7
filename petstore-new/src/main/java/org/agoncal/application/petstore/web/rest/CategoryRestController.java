package org.agoncal.application.petstore.web.rest;

import java.net.URI;
import java.util.List;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Category;
import org.agoncal.application.petstore.repository.CategoryRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

/**
 * Spring port of the JAX-RS {@code rest/CategoryEndpoint}. JSON-only per t2 §3.1.
 */
@RestController
@RequestMapping(path = "/rest/categories", produces = MediaType.APPLICATION_JSON_VALUE)
@Loggable
public class CategoryRestController {

    private final CategoryRepository categoryRepository;

    public CategoryRestController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> create(@RequestBody Category entity) {
        Category saved = categoryRepository.save(entity);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).build();
    }

    @DeleteMapping("/{id:\\d+}")
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        return categoryRepository.findById(id)
                .map(c -> { categoryRepository.delete(c); return ResponseEntity.noContent().<Void>build(); })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<Category> findById(@PathVariable Long id) {
        return categoryRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Category> listAll(@RequestParam(name = "start", required = false) Integer start,
                                  @RequestParam(name = "max", required = false) Integer max) {
        return categoryRepository.findAll(Sort.by("id")).stream()
                .skip(start != null ? start : 0L)
                .limit(max != null ? max : Long.MAX_VALUE)
                .toList();
    }

    @PutMapping(path = "/{id:\\d+}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> update(@PathVariable Long id, @RequestBody Category entity) {
        entity.setId(id);
        categoryRepository.save(entity);
        return ResponseEntity.noContent().build();
    }
}
