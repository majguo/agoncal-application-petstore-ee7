package org.agoncal.application.petstore.service;

import jakarta.validation.constraints.NotNull;
import java.util.List;
import java.util.NoSuchElementException;
import org.agoncal.application.petstore.aop.Loggable;
import org.agoncal.application.petstore.model.Category;
import org.agoncal.application.petstore.model.Item;
import org.agoncal.application.petstore.model.Product;
import org.agoncal.application.petstore.repository.CategoryRepository;
import org.agoncal.application.petstore.repository.ItemRepository;
import org.agoncal.application.petstore.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional
@Loggable
public class CatalogService {

    private final CategoryRepository categoryRepository;
    private final ProductRepository productRepository;
    private final ItemRepository itemRepository;

    public CatalogService(CategoryRepository categoryRepository,
                          ProductRepository productRepository,
                          ItemRepository itemRepository) {
        this.categoryRepository = categoryRepository;
        this.productRepository = productRepository;
        this.itemRepository = itemRepository;
    }

    public Category findCategory(@NotNull Long categoryId) {
        return categoryRepository.findById(categoryId).orElse(null);
    }

    public Category findCategory(@NotNull String categoryName) {
        return categoryRepository.findByName(categoryName)
                .orElseThrow(() -> new NoSuchElementException("Category not found: " + categoryName));
    }

    public List<Category> findAllCategories() { return categoryRepository.findAll(); }

    public Category createCategory(@NotNull Category category) { return categoryRepository.save(category); }
    public Category updateCategory(@NotNull Category category) { return categoryRepository.save(category); }

    public void removeCategory(@NotNull Category category) { categoryRepository.delete(category); }
    public void removeCategory(@NotNull Long categoryId) { removeCategory(findCategory(categoryId)); }

    public List<Product> findProducts(@NotNull String categoryName) {
        return productRepository.findByCategoryName(categoryName);
    }

    public Product findProduct(@NotNull Long productId) {
        return productRepository.findById(productId).orElse(null);
    }

    public List<Product> findAllProducts() { return productRepository.findAll(); }

    public Product createProduct(@NotNull Product product) {
        if (product.getCategory() != null && product.getCategory().getId() == null) {
            categoryRepository.save(product.getCategory());
        }
        return productRepository.save(product);
    }

    public Product updateProduct(@NotNull Product product) { return productRepository.save(product); }

    public void removeProduct(@NotNull Product product) { productRepository.delete(product); }
    public void removeProduct(@NotNull Long productId) { removeProduct(findProduct(productId)); }

    public List<Item> findItems(@NotNull Long productId) { return itemRepository.findByProductId(productId); }
    public Item findItem(@NotNull Long itemId) { return itemRepository.findById(itemId).orElse(null); }

    public List<Item> searchItems(String keyword) {
        if (keyword == null) keyword = "";
        return itemRepository.search(keyword);
    }

    public List<Item> findAllItems() { return itemRepository.findAll(); }

    public Item createItem(@NotNull Item item) {
        if (item.getProduct() != null && item.getProduct().getId() == null) {
            if (item.getProduct().getCategory() != null && item.getProduct().getCategory().getId() == null) {
                categoryRepository.save(item.getProduct().getCategory());
            }
            productRepository.save(item.getProduct());
        }
        return itemRepository.save(item);
    }

    public Item updateItem(@NotNull Item item) { return itemRepository.save(item); }

    public void removeItem(@NotNull Item item) { itemRepository.delete(item); }
    public void removeItem(@NotNull Long itemId) { removeItem(findItem(itemId)); }
}
