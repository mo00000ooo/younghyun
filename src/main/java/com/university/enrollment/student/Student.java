package com.university.enrollment.student;

import com.university.enrollment.department.Department;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

@Entity
public class Student {

    /** 학번 */
    @Id
    private String id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false)
    private int grade;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    private Department department;

    protected Student() {
    }

    public Student(String id, String name, int grade, Department department) {
        this.id = id;
        this.name = name;
        this.grade = grade;
        this.department = department;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public int getGrade() {
        return grade;
    }

    public Department getDepartment() {
        return department;
    }
}
