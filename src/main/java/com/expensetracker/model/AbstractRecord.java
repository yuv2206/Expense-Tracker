package com.expensetracker.model;

import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

/**
 * Abstract base class for financial records, demonstrating inheritance,
 * encapsulation, and Java Object Serialization.
 */
public abstract class AbstractRecord implements Serializable, Summarizable {
    private static final long serialVersionUID = 1L;

    protected final String id;
    protected String category;

    protected AbstractRecord(String id, String category) {
        this.id = (id == null || id.isBlank())
                ? UUID.randomUUID().toString().substring(0, 8)
                : id.trim();
        this.category = Objects.requireNonNull(category, "Category cannot be null").trim();
    }

    public String getId() {
        return id;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = Objects.requireNonNull(category, "Category cannot be null").trim();
    }

    public abstract String getRecordTypeLabel();
}
