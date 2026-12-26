package com.campussync.repository;

import com.campussync.entity.AdmissionCategory;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AdmissionCategoryRepository
        extends JpaRepository<AdmissionCategory, Long> {

    Optional<AdmissionCategory> findByCategoryCode(String categoryCode);

    boolean existsByCategoryCode(String categoryCode);

    List<AdmissionCategory> findByActiveTrueOrderByCategoryNameAsc();
}
