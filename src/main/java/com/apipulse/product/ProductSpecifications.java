package com.apipulse.product;

import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

public final class ProductSpecifications {

    private ProductSpecifications() {
    }

    public static Specification<Product> nameContains(String name) {
        return (root, query, cb) -> name == null || name.isBlank()
                ? null
                : cb.like(cb.lower(root.get("name")), "%" + name.toLowerCase() + "%");
    }

    public static Specification<Product> priceGreaterThanOrEqual(BigDecimal minPrice) {
        return (root, query, cb) -> minPrice == null ? null : cb.greaterThanOrEqualTo(root.get("price"), minPrice);
    }

    public static Specification<Product> priceLessThanOrEqual(BigDecimal maxPrice) {
        return (root, query, cb) -> maxPrice == null ? null : cb.lessThanOrEqualTo(root.get("price"), maxPrice);
    }

    public static Specification<Product> inStockOnly(Boolean inStock) {
        return (root, query, cb) -> {
            if (inStock == null || !inStock) {
                return null;
            }
            return cb.greaterThan(root.get("stock"), 0);
        };
    }

    public static Specification<Product> filter(String name, BigDecimal minPrice, BigDecimal maxPrice, Boolean inStock) {
        return Specification.allOf(
                nameContains(name),
                priceGreaterThanOrEqual(minPrice),
                priceLessThanOrEqual(maxPrice),
                inStockOnly(inStock)
        );
    }
}
