package com.gilatest.ecommerce.service;

import com.gilatest.ecommerce.dto.CsvImportResult;
import com.gilatest.ecommerce.exception.BusinessException;
import com.gilatest.ecommerce.model.Product;
import com.gilatest.ecommerce.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import org.springframework.mock.web.MockMultipartFile;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class CsvImportServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private CsvImportService csvImportService;

    private static final String VALID_HEADER =
            "name,sku,description,category,price,stock,weight_kg\n";

    @BeforeEach
    void setUp() {
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> {
            Product saved = invocation.getArgument(0);
            if (saved.getId() == null) {
                saved.setId(1L);
            }
            return saved;
        });
    }

    @Test
    void importProducts_throwsWhenFileIsNull() {
        assertThatThrownBy(() -> csvImportService.importProducts(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("CSV file is required");
    }

    @Test
    void importProducts_throwsWhenFileIsEmpty() {
        MockMultipartFile file = new MockMultipartFile(
                "file", "products.csv", "text/csv", new byte[0]);

        assertThatThrownBy(() -> csvImportService.importProducts(file))
                .isInstanceOf(BusinessException.class)
                .hasMessage("CSV file is required");
    }

    @Test
    void importProducts_returnsZeroImportsForHeaderOnlyFile() {
        MockMultipartFile file = csvFile(VALID_HEADER.trim());

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isZero();
        assertThat(result.getUpdated()).isZero();
        assertThat(result.getSkipped()).isZero();
        verify(productRepository, never()).save(any());
    }

    @Test
    void importProducts_throwsWhenMissingRequiredColumn() {
        String csv = "name,sku,description,category,price,stock\n" +
                "Product,SKU-001,Desc,Electronics,10.00,5\n";
        MockMultipartFile file = csvFile(csv);

        assertThatThrownBy(() -> csvImportService.importProducts(file))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("Missing required CSV column: weight_kg");
    }

    @Test
    void importProducts_importsNewProducts() {
        String csv = VALID_HEADER +
                "Wireless Mouse,WM-001,Ergonomic mouse,Electronics,29.99,75,0.12\n";
        MockMultipartFile file = csvFile(csv);

        when(productRepository.findBySku("WM-001")).thenReturn(Optional.empty());

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isEqualTo(1);
        assertThat(result.getUpdated()).isZero();
        assertThat(result.getSkipped()).isZero();
        assertThat(result.getErrors()).isEmpty();

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        Product saved = captor.getValue();
        assertThat(saved.getName()).isEqualTo("Wireless Mouse");
        assertThat(saved.getSku()).isEqualTo("WM-001");
        assertThat(saved.getPrice()).isEqualByComparingTo(new BigDecimal("29.99"));
    }

    @Test
    void importProducts_updatesExistingProductBySku() {
        Product existing = new Product();
        existing.setId(5L);
        existing.setSku("WM-001");
        existing.setName("Old Name");
        existing.setCategory("Electronics");
        existing.setPrice(new BigDecimal("10.00"));
        existing.setStock(10);

        String csv = VALID_HEADER +
                "Wireless Mouse,WM-001,Ergonomic mouse,Electronics,29.99,75,0.12\n";
        MockMultipartFile file = csvFile(csv);

        when(productRepository.findBySku("WM-001")).thenReturn(Optional.of(existing));

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isZero();
        assertThat(result.getUpdated()).isEqualTo(1);
        assertThat(existing.getName()).isEqualTo("Wireless Mouse");
        assertThat(existing.getPrice()).isEqualByComparingTo(new BigDecimal("29.99"));
        assertThat(existing.getStock()).isEqualTo(75);
    }

    @Test
    void importProducts_skipsInvalidRowsAndContinues() {
        String csv = VALID_HEADER +
                "Valid Product,SKU-OK,Desc,Electronics,10.00,5,1.0\n" +
                "Bad Product,SKU-BAD,Desc,Electronics,not-a-price,5,1.0\n" +
                "Another Valid,SKU-002,Desc,Electronics,15.00,10,2.0\n";

        MockMultipartFile file = csvFile(csv);

        when(productRepository.findBySku("SKU-OK")).thenReturn(Optional.empty());
        when(productRepository.findBySku("SKU-002")).thenReturn(Optional.empty());

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isEqualTo(2);
        assertThat(result.getSkipped()).isEqualTo(1);
        assertThat(result.getErrors()).hasSize(1);
        assertThat(result.getErrors().get(0)).contains("Row 3");
    }

    @Test
    void importProducts_parsesDollarSignAndFreePrice() {
        String csv = VALID_HEADER +
                "Free Item,SKU-FREE,Desc,Electronics,free,10,0.1\n" +
                "Paid Item,SKU-PAID,Desc,Electronics,$29.99,5,0.2\n";
        MockMultipartFile file = csvFile(csv);

        when(productRepository.findBySku(any())).thenReturn(Optional.empty());

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isEqualTo(2);
        assertThat(result.getSkipped()).isZero();
    }

    @Test
    void importProducts_skipsBlankRows() {
        String csv = VALID_HEADER +
                "Product One,SKU-001,Desc,Electronics,10.00,5,1.0\n" +
                ",,,,,,\n" +
                "Product Two,SKU-002,Desc,Electronics,20.00,10,2.0\n";
        MockMultipartFile file = csvFile(csv);

        when(productRepository.findBySku(any())).thenReturn(Optional.empty());

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isEqualTo(2);
        verify(productRepository, org.mockito.Mockito.times(2)).save(any(Product.class));
    }

    @Test
    void importProducts_acceptsFlexibleCategoryNames() {
        String csv = VALID_HEADER +
                "Coffee,CB-001,Beans,Food & Beverage,18.75,100,1.0\n";
        MockMultipartFile file = csvFile(csv);

        when(productRepository.findBySku("CB-001")).thenReturn(Optional.empty());

        CsvImportResult result = csvImportService.importProducts(file);

        assertThat(result.getImported()).isEqualTo(1);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());
        assertThat(captor.getValue().getCategory()).isEqualTo("Food & Beverage");
    }

    private MockMultipartFile csvFile(String content) {
        return new MockMultipartFile(
                "file",
                "products.csv",
                "text/csv",
                content.getBytes(StandardCharsets.UTF_8));
    }
}
