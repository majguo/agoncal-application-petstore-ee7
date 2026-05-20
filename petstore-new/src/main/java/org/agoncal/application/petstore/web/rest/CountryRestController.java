package org.agoncal.application.petstore.web.rest;

import java.net.URI;
import java.util.List;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Country;
import org.agoncal.application.petstore.repository.CountryRepository;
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

@RestController
@RequestMapping(path = "/rest/countries", produces = MediaType.APPLICATION_JSON_VALUE)
@Loggable
public class CountryRestController {

    private final CountryRepository countryRepository;

    public CountryRestController(CountryRepository countryRepository) {
        this.countryRepository = countryRepository;
    }

    @PostMapping(consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> create(@RequestBody Country entity) {
        Country saved = countryRepository.save(entity);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(saved.getId()).toUri();
        return ResponseEntity.created(location).build();
    }

    @DeleteMapping("/{id:\\d+}")
    public ResponseEntity<Void> deleteById(@PathVariable Long id) {
        return countryRepository.findById(id)
                .map(c -> { countryRepository.delete(c); return ResponseEntity.noContent().<Void>build(); })
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping("/{id:\\d+}")
    public ResponseEntity<Country> findById(@PathVariable Long id) {
        return countryRepository.findById(id)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.notFound().build());
    }

    @GetMapping
    public List<Country> listAll(@RequestParam(name = "start", required = false) Integer start,
                                 @RequestParam(name = "max", required = false) Integer max) {
        return countryRepository.findAll(Sort.by("id")).stream()
                .skip(start != null ? start : 0L)
                .limit(max != null ? max : Long.MAX_VALUE)
                .toList();
    }

    @PutMapping(path = "/{id:\\d+}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> update(@PathVariable Long id, @RequestBody Country entity) {
        entity.setId(id);
        countryRepository.save(entity);
        return ResponseEntity.noContent().build();
    }
}
