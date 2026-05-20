package org.agoncal.application.petstore.web.mvc.shopping.support;

import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;
import org.agoncal.application.petstore.model.Item;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.SessionScope;

/**
 * Session-scoped shopping cart bean — Spring replacement for the legacy
 * {@code @ConversationScoped ShoppingCartBean} (t2 §3.3). One instance per
 * {@link HttpSession}; {@link #clear()} runs on order confirmation.
 */
@Component
@SessionScope
public class ShoppingCart implements Serializable {

    private final List<ShoppingCartItem> items = new ArrayList<>();

    public List<ShoppingCartItem> getItems() {
        return items;
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    public int size() {
        return items.size();
    }

    /** Add one of {@code item}; merges with existing line if present. */
    public void addItem(Item item) {
        for (ShoppingCartItem line : items) {
            if (line.getItem() != null && line.getItem().getId() != null
                    && line.getItem().getId().equals(item.getId())) {
                line.setQuantity(line.getQuantity() + 1);
                return;
            }
        }
        items.add(new ShoppingCartItem(item, 1));
    }

    /** Remove the line matching {@code itemId}. No-op if absent. */
    public void removeItem(Long itemId) {
        items.removeIf(line -> line.getItem() != null
                && line.getItem().getId() != null
                && line.getItem().getId().equals(itemId));
    }

    /** Update the quantity for an item; if {@code quantity <= 0} the line is removed. */
    public void updateQuantity(Long itemId, int quantity) {
        for (var it = items.iterator(); it.hasNext(); ) {
            ShoppingCartItem line = it.next();
            if (line.getItem() != null && line.getItem().getId() != null
                    && line.getItem().getId().equals(itemId)) {
                if (quantity <= 0) {
                    it.remove();
                } else {
                    line.setQuantity(quantity);
                }
                return;
            }
        }
    }

    public void clear() {
        items.clear();
    }

    public Float getTotal() {
        float total = 0f;
        for (ShoppingCartItem line : items) {
            total += line.getSubTotal();
        }
        return total;
    }
}
