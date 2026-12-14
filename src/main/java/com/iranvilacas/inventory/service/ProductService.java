package com.iranvilacas.inventory.service;

import com.iranvilacas.inventory.dto.ProductRequest;
import com.iranvilacas.inventory.entity.Product;
import com.iranvilacas.inventory.exception.DuplicateSkuException;
import com.iranvilacas.inventory.exception.InsufficientStockException;
import com.iranvilacas.inventory.exception.InvalidStockMovementException;
import com.iranvilacas.inventory.exception.ProductNotFoundException;
import com.iranvilacas.inventory.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class ProductService {

    private final ProductRepository repository;

    public ProductService(ProductRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<Product> list(String search, Integer lowStock) {
        String normalizedSearch = (search == null || search.isBlank()) ? null : search.trim();
        return repository.search(normalizedSearch, lowStock);
    }

    @Transactional(readOnly = true)
    public Product findById(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new ProductNotFoundException(id));
    }

    @Transactional
    public Product create(ProductRequest request) {
        String sku = normalizeSku(request.sku());
        if (repository.existsBySkuIgnoreCase(sku)) {
            throw new DuplicateSkuException(sku);
        }
        Product product = new Product(request.name().trim(), sku, request.price(), request.stock());
        return repository.save(product);
    }

    @Transactional
    public Product update(Long id, ProductRequest request) {
        Product product = findById(id);
        String sku = normalizeSku(request.sku());
        if (repository.existsBySkuIgnoreCaseAndIdNot(sku, id)) {
            throw new DuplicateSkuException(sku);
        }
        product.update(request.name().trim(), sku, request.price(), request.stock());
        return repository.save(product);
    }

    @Transactional
    public void delete(Long id) {
        Product product = findById(id);
        repository.delete(product);
    }

    @Transactional
    public Product moveStock(Long id, int delta) {
        if (delta == 0) {
            throw new InvalidStockMovementException();
        }
        Product product = findById(id);
        if (product.getStock() + delta < 0) {
            throw new InsufficientStockException(product.getStock(), delta);
        }
        product.adjustStock(delta);
        return repository.save(product);
    }

    static String normalizeSku(String sku) {
        return sku.trim().toUpperCase(Locale.ROOT);
    }
}
