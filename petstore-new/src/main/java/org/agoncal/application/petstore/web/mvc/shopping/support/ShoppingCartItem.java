package org.agoncal.application.petstore.web.mvc.shopping.support;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.util.Objects;
import org.agoncal.application.petstore.model.Item;

public class ShoppingCartItem {

    @NotNull
    private Item item;

    @NotNull
    @Min(1)
    private Integer quantity;

    public ShoppingCartItem() {
    }

    public ShoppingCartItem(Item item, Integer quantity) {
        this.item = item;
        this.quantity = quantity;
    }

    public Float getSubTotal() {
        return item.getUnitCost() * quantity;
    }

    public Item getItem() { return item; }
    public void setItem(Item item) { this.item = item; }

    public Integer getQuantity() { return quantity; }
    public void setQuantity(Integer quantity) { this.quantity = quantity; }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        ShoppingCartItem that = (ShoppingCartItem) o;
        return Objects.equals(item, that.item) && Objects.equals(quantity, that.quantity);
    }

    @Override
    public int hashCode() {
        return Objects.hash(item, quantity);
    }

    @Override
    public String toString() {
        return "CartItem{item='" + item + "', quantity='" + quantity + "'}";
    }
}
