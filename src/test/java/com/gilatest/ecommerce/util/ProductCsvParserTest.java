package com.gilatest.ecommerce.util;

import com.gilatest.ecommerce.exception.BusinessException;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductCsvParserTest {

    @Test
    void parseCategory_returnsTrimmedValue() {
        assertThat(ProductCsvParser.parseCategory("  Electronics  ")).isEqualTo("Electronics");
    }

    @Test
    void parseCategory_acceptsFlexibleCategoryNames() {
        assertThat(ProductCsvParser.parseCategory("Food & Beverage")).isEqualTo("Food & Beverage");
    }

    @Test
    void parseCategory_throwsWhenNull() {
        assertThatThrownBy(() -> ProductCsvParser.parseCategory(null))
                .isInstanceOf(BusinessException.class)
                .hasMessage("category is required");
    }

    @Test
    void parseCategory_throwsWhenBlank() {
        assertThatThrownBy(() -> ProductCsvParser.parseCategory("   "))
                .isInstanceOf(BusinessException.class)
                .hasMessage("category is required");
    }

    @Test
    void parsePrice_parsesPlainDecimal() {
        assertThat(ProductCsvParser.parsePrice("29.99", "price"))
                .isEqualByComparingTo(new BigDecimal("29.99"));
    }

    @Test
    void parsePrice_parsesDollarSign() {
        assertThat(ProductCsvParser.parsePrice("$29.99", "price"))
                .isEqualByComparingTo(new BigDecimal("29.99"));
    }

    @Test
    void parsePrice_parsesCommaSeparatedValue() {
        assertThat(ProductCsvParser.parsePrice("1,299.99", "price"))
                .isEqualByComparingTo(new BigDecimal("1299.99"));
    }

    @Test
    void parsePrice_parsesFreeAsZero() {
        assertThat(ProductCsvParser.parsePrice("free", "price"))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void parsePrice_parsesFreeCaseInsensitive() {
        assertThat(ProductCsvParser.parsePrice("FREE", "price"))
                .isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void parsePrice_trimsWhitespace() {
        assertThat(ProductCsvParser.parsePrice("  18.75  ", "price"))
                .isEqualByComparingTo(new BigDecimal("18.75"));
    }

    @Test
    void parsePrice_throwsWhenNull() {
        assertThatThrownBy(() -> ProductCsvParser.parsePrice(null, "price"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("price is required");
    }

    @Test
    void parsePrice_throwsWhenBlank() {
        assertThatThrownBy(() -> ProductCsvParser.parsePrice("  ", "price"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("price is required");
    }

    @Test
    void parsePrice_throwsWhenInvalid() {
        assertThatThrownBy(() -> ProductCsvParser.parsePrice("not-a-price", "price"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid decimal for price: not-a-price");
    }

    @Test
    void parseOptionalDecimal_returnsNullWhenNull() {
        assertThat(ProductCsvParser.parseOptionalDecimal(null, "weight_kg")).isNull();
    }

    @Test
    void parseOptionalDecimal_returnsNullWhenBlank() {
        assertThat(ProductCsvParser.parseOptionalDecimal("   ", "weight_kg")).isNull();
    }

    @Test
    void parseOptionalDecimal_parsesValidValue() {
        assertThat(ProductCsvParser.parseOptionalDecimal("1.250", "weight_kg"))
                .isEqualByComparingTo(new BigDecimal("1.250"));
    }

    @Test
    void parseOptionalDecimal_throwsWhenInvalid() {
        assertThatThrownBy(() -> ProductCsvParser.parseOptionalDecimal("heavy", "weight_kg"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid decimal for weight_kg: heavy");
    }

    @Test
    void parseStock_parsesValidInteger() {
        assertThat(ProductCsvParser.parseStock("150", "stock")).isEqualTo(150);
    }

    @Test
    void parseStock_trimsWhitespace() {
        assertThat(ProductCsvParser.parseStock("  75  ", "stock")).isEqualTo(75);
    }

    @Test
    void parseStock_parsesZero() {
        assertThat(ProductCsvParser.parseStock("0", "stock")).isZero();
    }

    @Test
    void parseStock_parsesNegativeValue() {
        assertThat(ProductCsvParser.parseStock("-5", "stock")).isEqualTo(-5);
    }

    @Test
    void parseStock_throwsWhenNull() {
        assertThatThrownBy(() -> ProductCsvParser.parseStock(null, "stock"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("stock is required");
    }

    @Test
    void parseStock_throwsWhenBlank() {
        assertThatThrownBy(() -> ProductCsvParser.parseStock("", "stock"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("stock is required");
    }

    @Test
    void parseStock_throwsWhenInvalid() {
        assertThatThrownBy(() -> ProductCsvParser.parseStock("10.5", "stock"))
                .isInstanceOf(BusinessException.class)
                .hasMessage("Invalid integer for stock: 10.5");
    }
}
