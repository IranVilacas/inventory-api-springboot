package com.iranvilacas.inventory.service;

import com.iranvilacas.inventory.dto.ProductRequest;
import com.iranvilacas.inventory.entity.Product;
import com.iranvilacas.inventory.exception.DuplicateSkuException;
import com.iranvilacas.inventory.exception.InsufficientStockException;
import com.iranvilacas.inventory.exception.InvalidStockMovementException;
import com.iranvilacas.inventory.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository repository;

    @InjectMocks
    private ProductService service;

    @Test
    void createNormalizesSkuToUpperCase() {
        ProductRequest request = new ProductRequest(
                "Teclado mecânico", " tec-001 ", new BigDecimal("249.90"), 12);
        when(repository.existsBySkuIgnoreCase("TEC-001")).thenReturn(false);
        when(repository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        Product created = service.create(request);

        assertEquals("TEC-001", created.getSku());
        assertEquals("Teclado mecânico", created.getName());
        assertEquals(12, created.getStock());
    }

    @Test
    void createRejectsDuplicateSku() {
        ProductRequest request = new ProductRequest(
                "Mouse sem fio", "MOU-001", new BigDecimal("99.90"), 5);
        when(repository.existsBySkuIgnoreCase("MOU-001")).thenReturn(true);

        assertThrows(DuplicateSkuException.class, () -> service.create(request));
        verify(repository, never()).save(any());
    }

    @Test
    void moveStockAppliesPositiveAndNegativeDelta() {
        Product product = new Product("Monitor 24\"", "MON-001", new BigDecimal("899.90"), 10);
        when(repository.findById(1L)).thenReturn(Optional.of(product));
        when(repository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        service.moveStock(1L, 5);
        assertEquals(15, product.getStock());

        service.moveStock(1L, -3);
        assertEquals(12, product.getStock());
    }

    @Test
    void moveStockRejectsNegativeBalance() {
        Product product = new Product("Cadeira gamer", "CAD-001", new BigDecimal("1299.90"), 2);
        when(repository.findById(1L)).thenReturn(Optional.of(product));

        assertThrows(InsufficientStockException.class, () -> service.moveStock(1L, -3));
        assertEquals(2, product.getStock());
        verify(repository, never()).save(any());
    }

    @Test
    void moveStockRejectsZeroDelta() {
        assertThrows(InvalidStockMovementException.class, () -> service.moveStock(1L, 0));
    }
}
