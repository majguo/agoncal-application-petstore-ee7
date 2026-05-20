package org.agoncal.application.petstore.service;

import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Item;
import org.agoncal.application.petstore.model.OrderLine;
import org.agoncal.application.petstore.repository.OrderLineRepository;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Loggable
public class OrderLineService {

    private final OrderLineRepository orderLineRepository;

    public OrderLineService(OrderLineRepository orderLineRepository) {
        this.orderLineRepository = orderLineRepository;
    }

    public OrderLine persist(OrderLine orderLine) { return orderLineRepository.save(orderLine); }
    public OrderLine findById(Long id) { return orderLineRepository.findById(id).orElse(null); }

    public void remove(OrderLine orderLine) {
        OrderLine attached = orderLineRepository.findById(orderLine.getId())
                .orElseThrow(() -> new NoSuchElementException("OrderLine not found: " + orderLine.getId()));
        orderLineRepository.delete(attached);
    }

    public OrderLine merge(OrderLine orderLine) { return orderLineRepository.save(orderLine); }
    public List<OrderLine> listAll() { return orderLineRepository.findAll(); }

    public long count(OrderLine example) { return orderLineRepository.count(buildSpecification(example)); }

    public List<OrderLine> page(OrderLine example, int page, int pageSize) {
        return orderLineRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    private Specification<OrderLine> buildSpecification(OrderLine example) {
        return (root, query, cb) -> {
            var predicates = new java.util.ArrayList<jakarta.persistence.criteria.Predicate>();
            Integer quantity = example.getQuantity();
            if (quantity != null && quantity != 0) {
                predicates.add(cb.equal(root.get("quantity"), quantity));
            }
            Item item = example.getItem();
            if (item != null) {
                predicates.add(cb.equal(root.get("item"), item));
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
