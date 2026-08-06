package com.ecommerce.project.repository;

import java.util.Set;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.ecommerce.project.entity.Developer;

@Repository
public interface DeveloperRepository extends JpaRepository<Developer, Long>{

    Developer findByDeveloperName(String developerName);
    
}
