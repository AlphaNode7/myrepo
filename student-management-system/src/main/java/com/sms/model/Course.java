package com.sms.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "Course code is required")
    @Column(nullable = false, unique = true, length = 20)
    private String code;

    @NotBlank(message = "Course name is required")
    @Column(nullable = false)
    private String name;

    @Column(length = 1000)
    private String description;

    @Min(value = 1, message = "Duration must be at least 1 month")
    private int durationMonths = 1;

    @PositiveOrZero(message = "Fee cannot be negative")
    private double fee;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getDurationMonths() { return durationMonths; }
    public void setDurationMonths(int durationMonths) { this.durationMonths = durationMonths; }
    public double getFee() { return fee; }
    public void setFee(double fee) { this.fee = fee; }
}
