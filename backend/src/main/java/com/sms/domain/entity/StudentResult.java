package com.sms.domain.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "student_results")
public class StudentResult extends BaseAuditableEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "student_id", nullable = false)
    private Student student;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subject_id", nullable = false)
    private Subject subject;

    @Column(name = "subject_exam_marks", nullable = false)
    private double subjectExamMarks = 0.0;

    @Column(name = "subject_assignment_marks", nullable = false)
    private double subjectAssignmentMarks = 0.0;

    public StudentResult() {
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Student getStudent() {
        return student;
    }

    public void setStudent(Student student) {
        this.student = student;
    }

    public Subject getSubject() {
        return subject;
    }

    public void setSubject(Subject subject) {
        this.subject = subject;
    }

    public double getSubjectExamMarks() {
        return subjectExamMarks;
    }

    public void setSubjectExamMarks(double subjectExamMarks) {
        this.subjectExamMarks = subjectExamMarks;
    }

    public double getSubjectAssignmentMarks() {
        return subjectAssignmentMarks;
    }

    public void setSubjectAssignmentMarks(double subjectAssignmentMarks) {
        this.subjectAssignmentMarks = subjectAssignmentMarks;
    }
}
