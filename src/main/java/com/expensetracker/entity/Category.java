package com.expensetracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * JPA entity representing a spending category that expenses are grouped under.
 * This class is never exposed directly over the wire -- controllers only ever
 * deal in DTOs, and mapping happens explicitly in the mapper layer.
 */
@Entity
@Table(name = "categories")
public class Category {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    public Category() {
    }

    public static Builder builder() {
        return new Builder();
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    /**
     * Small fluent builder to keep construction of new {@link Category} instances readable
     * (in place of a Lombok-generated one -- see project README for why Lombok isn't used).
     */
    public static final class Builder {
        private final Category category = new Category();

        public Builder id(Long id) {
            category.setId(id);
            return this;
        }

        public Builder name(String name) {
            category.setName(name);
            return this;
        }

        public Builder description(String description) {
            category.setDescription(description);
            return this;
        }

        public Category build() {
            return category;
        }
    }
}
