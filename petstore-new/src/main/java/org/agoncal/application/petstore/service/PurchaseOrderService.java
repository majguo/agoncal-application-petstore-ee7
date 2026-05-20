package org.agoncal.application.petstore.service;

import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceContext;
import jakarta.validation.constraints.NotNull;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.Set;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.exception.ValidationException;
import org.agoncal.application.petstore.model.Address;
import org.agoncal.application.petstore.model.Country;
import org.agoncal.application.petstore.model.CreditCard;
import org.agoncal.application.petstore.model.Customer;
import org.agoncal.application.petstore.model.OrderLine;
import org.agoncal.application.petstore.model.PurchaseOrder;
import org.agoncal.application.petstore.repository.CountryRepository;
import org.agoncal.application.petstore.repository.PurchaseOrderRepository;
import org.agoncal.application.petstore.web.mvc.shopping.support.ShoppingCartItem;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Spring port of the legacy {@code PurchaseOrderService}. {@code createOrder} preserves the
 * 3-arg signature from the source ({@link Customer}, {@link CreditCard}, list of cart items);
 * the delivery address is taken from {@code customer.homeAddress} (REQ-038/039).
 */
@Service
@Transactional
@Loggable
public class PurchaseOrderService {

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final CountryRepository countryRepository;

    @PersistenceContext
    private EntityManager entityManager;

    public PurchaseOrderService(PurchaseOrderRepository purchaseOrderRepository,
                                CountryRepository countryRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.countryRepository = countryRepository;
    }

    public PurchaseOrder createOrder(@NotNull Customer customer,
                                     @NotNull CreditCard creditCard,
                                     final List<ShoppingCartItem> cartItems) {
        if (cartItems == null || cartItems.isEmpty()) {
            throw new ValidationException("Shopping cart is empty");
        }

        Address deliveryAddress = customer.getHomeAddress();
        Country country = countryRepository.findById(customer.getHomeAddress().getCountry().getId())
                .orElse(null);
        deliveryAddress.setCountry(country);

        PurchaseOrder order = new PurchaseOrder(entityManager.merge(customer), creditCard, deliveryAddress);

        Set<OrderLine> orderLines = new HashSet<>();
        for (ShoppingCartItem cartItem : cartItems) {
            orderLines.add(new OrderLine(cartItem.getQuantity(), entityManager.merge(cartItem.getItem())));
        }
        order.setOrderLines(orderLines);

        entityManager.persist(order);
        return order;
    }

    public PurchaseOrder findOrder(@NotNull Long orderId) {
        return purchaseOrderRepository.findById(orderId).orElse(null);
    }

    public List<PurchaseOrder> findAllOrders() { return purchaseOrderRepository.findAll(); }

    public void removeOrder(@NotNull PurchaseOrder order) {
        PurchaseOrder attached = purchaseOrderRepository.findById(order.getId())
                .orElseThrow(() -> new NoSuchElementException("PurchaseOrder not found: " + order.getId()));
        purchaseOrderRepository.delete(attached);
    }

    public PurchaseOrder findById(Long id) { return findOrder(id); }
    public PurchaseOrder persist(PurchaseOrder order) { return purchaseOrderRepository.save(order); }
    public PurchaseOrder merge(PurchaseOrder order) { return purchaseOrderRepository.save(order); }
    public void remove(PurchaseOrder order) { removeOrder(order); }
    public List<PurchaseOrder> listAll() { return purchaseOrderRepository.findAll(); }

    public long count(PurchaseOrder example) { return purchaseOrderRepository.count(buildSpecification(example)); }

    public List<PurchaseOrder> page(PurchaseOrder example, int page, int pageSize) {
        return purchaseOrderRepository.findAll(
                buildSpecification(example),
                org.springframework.data.domain.PageRequest.of(page, pageSize)).getContent();
    }

    /**
     * Address-based filter on the embedded {@code deliveryAddress}. The legacy source navigated
     * fields off the root directly because the embedded address columns were flattened — using
     * the explicit {@code deliveryAddress.<field>} path is the portable JPA equivalent.
     */
    private Specification<PurchaseOrder> buildSpecification(PurchaseOrder example) {
        return (root, query, cb) -> {
            var predicates = new ArrayList<jakarta.persistence.criteria.Predicate>();
            if (example.getDeliveryAddress() != null) {
                Address ex = example.getDeliveryAddress();
                if (ex.getStreet1() != null && !"".equals(ex.getStreet1())) {
                    predicates.add(cb.like(cb.lower(root.get("deliveryAddress").<String>get("street1")),
                            '%' + ex.getStreet1().toLowerCase() + '%'));
                }
                if (ex.getStreet2() != null && !"".equals(ex.getStreet2())) {
                    predicates.add(cb.like(cb.lower(root.get("deliveryAddress").<String>get("street2")),
                            '%' + ex.getStreet2().toLowerCase() + '%'));
                }
                if (ex.getCity() != null && !"".equals(ex.getCity())) {
                    predicates.add(cb.like(cb.lower(root.get("deliveryAddress").<String>get("city")),
                            '%' + ex.getCity().toLowerCase() + '%'));
                }
                if (ex.getState() != null && !"".equals(ex.getState())) {
                    predicates.add(cb.like(cb.lower(root.get("deliveryAddress").<String>get("state")),
                            '%' + ex.getState().toLowerCase() + '%'));
                }
                if (ex.getZipcode() != null && !"".equals(ex.getZipcode())) {
                    predicates.add(cb.like(cb.lower(root.get("deliveryAddress").<String>get("zipcode")),
                            '%' + ex.getZipcode().toLowerCase() + '%'));
                }
            }
            return cb.and(predicates.toArray(new jakarta.persistence.criteria.Predicate[0]));
        };
    }
}
