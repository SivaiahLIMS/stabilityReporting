package com.stability.coareport.repository;

import com.stability.coareport.entity.Report;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReportRepository extends JpaRepository<Report, Long> {
    List<Report> findByBranchId(Long branchId);

    @Query("SELECT DISTINCT r.productName FROM Report r WHERE r.branch.id = :branchId")
    List<String> findDistinctProductNamesByBranchId(Long branchId);

    @Query("SELECT DISTINCT r.productName FROM Report r")
    List<String> findDistinctProductNames();

    List<Report> findByProductName(String productName);

    @Query("SELECT DISTINCT r.batchNo FROM Report r WHERE r.productName = :productName")
    List<String> findDistinctBatchNumbersByProductName(String productName);

    @Query("SELECT DISTINCT r.storageCondition FROM Report r WHERE r.productName = :productName")
    List<String> findDistinctStorageConditionsByProductName(String productName);

    List<Report> findByProductNameAndBatchNoIn(String productName, List<String> batchNumbers);

    List<Report> findByProductNameAndStorageCondition(String productName, String storageCondition);

    List<Report> findByProductNameOrderByCreatedAtAsc(String productName);
}
