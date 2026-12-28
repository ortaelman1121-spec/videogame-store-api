package org.yearup.service;

import org.junit.jupiter.api.Test;
import org.yearup.models.Product;
import org.yearup.repository.ProductRepository;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
        import static org.mockito.Mockito.*;

class ProductServiceTest {

    @Test
    public void search_shouldReturn_AllProductsWithoutFilters() {

        // ARRANGE
        // Create a simulated repository for testing
        ProductRepository repository = mock(ProductRepository.class);

        // Create the service using our simulated repository
        ProductService service = new ProductService(repository);

        // Create a featured product
        Product product1 = new Product();
        product1.setFeatured(true);

        // Create a non-featured product
        Product product2 = new Product();
        product2.setFeatured(false);

        // Tell the repository to return both products
        when(repository.findAll()).thenReturn(List.of(product1, product2));

        // ACT
        // Search without applying any filters
        List<Product> results = service.search(null, null, null, null);

        // ASSERT
        // Both products should be returned
        assertEquals(2, results.size());
    }
}