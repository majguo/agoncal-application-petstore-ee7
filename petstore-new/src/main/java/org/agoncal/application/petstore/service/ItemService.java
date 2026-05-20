package org.agoncal.application.petstore.service;

import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Item;
import org.agoncal.application.petstore.model.Product;
import org.agoncal.application.petstore.repository.ItemRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Loggable
public class ItemService {

    private final ItemRepository itemRepository;

    public ItemService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    public Item persist(Item item) { return itemRepository.save(item); }
    public Item findById(Long id) { return itemRepository.findById(id).orElse(null); }

    public void remove(Item item) {
        Item attached = itemRepository.findById(item.getId())
                .orElseThrow(() -> new NoSuchElementException("Item not found: " + item.getId()));
        itemRepository.delete(attached);
    }

    public Item merge(Item item) { return itemRepository.save(item); }
    public List<Item> listAll() { return itemRepository.findAll(); }

    public long count(Item example) { return itemRepository.count(buildSpecification(example)); }

    public List<Item> page(Item example, int page, int pageSize) {
        return itemRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    public List<Item> search(String keyword) {
        if (keyword == null) keyword = "";
        return itemRepository.search(keyword);
    }

    private Specification<Item> buildSpecification(Item example) {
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
            String imagePath = example.getImagePath();
            if (imagePath != null && !"".equals(imagePath)) {
                predicates.add(cb.like(cb.lower(root.get("imagePath")), '%' + imagePath.toLowerCase() + '%'));
            }
            Product product = example.getProduct();
            if (product != null) {
                predicates.add(cb.equal(root.get("product"), product));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
