package com.achal.jobportal.company.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "companies")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class Company {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;

    private String description;

    private String location;

    // The recruiter (a user in the auth service) who owns this company. A plain id, since the
    // users table is in another database. One recruiter has at most one company.
    @Column(name = "recruiter_id", nullable = false, unique = true)
    private Long recruiterId;

    // Copied from the login token when the company is created. The notification service
    // emails this address when someone applies to one of the company's jobs.
    @Column(nullable = false, length = 150)
    private String recruiterEmail;
}
