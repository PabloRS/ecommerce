package com.gilatest.ecommerce.service;

import com.gilatest.ecommerce.dto.ProductRequest;
import com.gilatest.ecommerce.dto.ProductResponse;
import com.gilatest.ecommerce.exception.BusinessException;
import com.gilatest.ecommerce.exception.ResourceNotFoundException;
import com.gilatest.ecommerce.mapper.ProductMapper;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> findAll() {
        return productRepository.findAll().stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        return ProductMapper.toResponse(getProductEntity(id));
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> search(String query) {
        if (query == null || query.isBlank()) {
            return findAll();
        }
        return productRepository.search(query.trim()).stream()
                .map(ProductMapper::toResponse)
                .toList();
    }

    public ProductResponse create(ProductRequest request) {
        if (productRepository.existsBySku(request.getSku())) {
            throw new BusinessException("SKU already exists: " + request.getSku());
        }

        Product product = new Product();
        ProductMapper.updateEntity(product, request);
        product.setCreatedAt(LocalDateTime.now());
        product.setUpdatedAt(LocalDateTime.now());

        return ProductMapper.toResponse(productRepository.save(product));
    }

    public ProductResponse update(Long id, ProductRequest request) {
        Product product = getProductEntity(id);

        if (!product.getSku().equals(request.getSku()) && productRepository.existsBySku(request.getSku())) {
            throw new BusinessException("SKU already exists: " + request.getSku());
        }

        ProductMapper.updateEntity(product, request);
        product.setUpdatedAt(LocalDateTime.now());

        return ProductMapper.toResponse(productRepository.save(product));
    }

    public void delete(Long id) {
        if (!productRepository.existsById(id)) {
            throw new ResourceNotFoundException("Product not found with id: " + id);
        }
        productRepository.deleteById(id);
    }

    Product getProductEntity(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    Product save(Product product) {
        if (product.getCreatedAt() == null) {
            product.setCreatedAt(LocalDateTime.now());
        }
        product.setUpdatedAt(LocalDateTime.now());
        return productRepository.save(product);
    }
}
