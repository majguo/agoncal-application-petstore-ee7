package org.agoncal.application.petstore.service;

import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Country;
import org.agoncal.application.petstore.repository.CountryRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Loggable
public class CountryService {

    private final CountryRepository countryRepository;

    public CountryService(CountryRepository countryRepository) {
        this.countryRepository = countryRepository;
    }

    public Country persist(Country country) { return countryRepository.save(country); }
    public Country findById(Long id) { return countryRepository.findById(id).orElse(null); }

    public void remove(Country country) {
        Country attached = countryRepository.findById(country.getId())
                .orElseThrow(() -> new NoSuchElementException("Country not found: " + country.getId()));
        countryRepository.delete(attached);
    }

    public Country merge(Country country) { return countryRepository.save(country); }
    public List<Country> listAll() { return countryRepository.findAll(); }

    public long count(Country example) { return countryRepository.count(buildSpecification(example)); }

    public List<Country> page(Country example, int page, int pageSize) {
        return countryRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    private Specification<Country> buildSpecification(Country example) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            String isoCode = example.getIsoCode();
            if (isoCode != null && !"".equals(isoCode)) {
                predicates.add(cb.like(cb.lower(root.get("isoCode")), '%' + isoCode.toLowerCase() + '%'));
            }
            String name = example.getName();
            if (name != null && !"".equals(name)) {
                predicates.add(cb.like(cb.lower(root.get("name")), '%' + name.toLowerCase() + '%'));
            }
            String printableName = example.getPrintableName();
            if (printableName != null && !"".equals(printableName)) {
                predicates.add(cb.like(cb.lower(root.get("printableName")), '%' + printableName.toLowerCase() + '%'));
            }
            String iso3 = example.getIso3();
            if (iso3 != null && !"".equals(iso3)) {
                predicates.add(cb.like(cb.lower(root.get("iso3")), '%' + iso3.toLowerCase() + '%'));
            }
            String numcode = example.getNumcode();
            if (numcode != null && !"".equals(numcode)) {
                predicates.add(cb.like(cb.lower(root.get("numcode")), '%' + numcode.toLowerCase() + '%'));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
