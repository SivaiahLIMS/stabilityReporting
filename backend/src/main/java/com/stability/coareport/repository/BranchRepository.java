package com.stability.coareport.repository;

import com.stability.coareport.entity.Branch;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BranchRepository extends JpaRepository<Branch, Long> {
    List<Branch> findByCompanyIdAndActiveTrue(Long companyId);
    List<Branch> findByActiveTrue();
}
