package com.expensetracker.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * JPA entity representing a single expense: an amount spent on a given date, under a
 * given category. This class is never exposed directly over the wire -- controllers
 * only ever deal in DTOs, and mapping happens explicitly in the mapper layer.
 */
@Entity
@Table(name = "expenses")
public class Expense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(length = 500)
    private String description;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id", nullable = false)
    private Category category;

    /**
     * The date the expense actually occurred -- not necessarily the date the record
     * was created (see {@link #createdAt}).
     */
    @Column(nullable = false)
    private LocalDate date;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public Expense() {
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

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Category getCategory() {
        return category;
    }

    public void setCategory(Category category) {
        this.category = category;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    /**
     * Small fluent builder to keep construction of new {@link Expense} instances readable
     * (in place of a Lombok-generated one -- see project README for why Lombok isn't used).
     */
    public static final class Builder {
        private final Expense expense = new Expense();

        public Builder id(Long id) {
            expense.setId(id);
            return this;
        }

        public Builder amount(BigDecimal amount) {
            expense.setAmount(amount);
            return this;
        }

        public Builder description(String description) {
            expense.setDescription(description);
            return this;
        }

        public Builder category(Category category) {
            expense.setCategory(category);
            return this;
        }

        public Builder date(LocalDate date) {
            expense.setDate(date);
            return this;
        }

        public Builder createdAt(LocalDateTime createdAt) {
            expense.setCreatedAt(createdAt);
            return this;
        }

        public Expense build() {
            return expense;
        }
    }
}
