package com.stability.coareport.controller;

import com.stability.coareport.dto.ReportPreviewResponse;
import com.stability.coareport.dto.ReportSubmitRequest;
import com.stability.coareport.dto.UpdateFieldRequest;
import com.stability.coareport.entity.ChangeHistory;
import com.stability.coareport.entity.Report;
import com.stability.coareport.security.UserDetailsImpl;
import com.stability.coareport.service.ReportService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class ReportController {

    private final ReportService reportService;

    @PostMapping("/preview")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER')")
    public ResponseEntity<?> uploadForPreview(
            @RequestParam("file") MultipartFile file,
            Authentication authentication
    ) {
        try {
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            ReportPreviewResponse preview = reportService.uploadForPreview(file);
            return ResponseEntity.ok(preview);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("Error processing PDF: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/submit")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER')")
    public ResponseEntity<?> submitReport(
            @RequestBody ReportSubmitRequest request,
            Authentication authentication
    ) {
        try {
            UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

            Report report = reportService.submitReport(request);
            return ResponseEntity.ok(report);
        } catch (IOException e) {
            return ResponseEntity.badRequest().body("Error saving report: " + e.getMessage());
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<List<Report>> getReports(Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        List<Report> reports;
        if (isAdmin) {
            reports = reportService.getAllReports();
        } else {
            reports = reportService.getReportsByBranch(userDetails.getBranchId());
        }

        return ResponseEntity.ok(reports);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<Report> getReportById(@PathVariable Long id) {
        Report report = reportService.getReportById(id);
        return ResponseEntity.ok(report);
    }

    @GetMapping("/product-names")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<List<String>> getProductNames(Authentication authentication) {
        UserDetailsImpl userDetails = (UserDetailsImpl) authentication.getPrincipal();

        boolean isAdmin = userDetails.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"));

        List<String> productNames;
        if (isAdmin) {
            productNames = reportService.getDistinctProductNames(null);
        } else {
            productNames = reportService.getDistinctProductNames(userDetails.getBranchId());
        }

        return ResponseEntity.ok(productNames);
    }

    @PutMapping("/update-field")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER')")
    public ResponseEntity<?> updateField(@RequestBody UpdateFieldRequest request) {
        try {
            Report report = reportService.updateField(request);
            return ResponseEntity.ok(report);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }



    @GetMapping("/history/{entityType}/{entityId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER')")
    public ResponseEntity<List<ChangeHistory>> getChangeHistory(
            @PathVariable String entityType,
            @PathVariable Long entityId
    ) {
        List<ChangeHistory> history = reportService.getChangeHistory(entityType, entityId);
        return ResponseEntity.ok(history);
    }

    @GetMapping("/history/by-product")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER')")
    public ResponseEntity<?> getChangeHistoryByProduct(@RequestParam String productName) {
        try {
            var history = reportService.getChangeHistoryByProduct(productName);
            return ResponseEntity.ok(history);
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/analytics/batch-numbers")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<List<String>> getBatchNumbersByProduct(@RequestParam String productName) {
        List<String> batchNumbers = reportService.getBatchNumbersByProduct(productName);
        return ResponseEntity.ok(batchNumbers);
    }

    @GetMapping("/analytics/storage-conditions")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<List<String>> getStorageConditionsByProduct(@RequestParam String productName) {
        List<String> storageConditions = reportService.getStorageConditionsByProduct(productName);
        return ResponseEntity.ok(storageConditions);
    }

    @GetMapping("/analytics/compare")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<?> compareReports(
            @RequestParam String productName,
            @RequestParam(required = false) List<String> batchNumbers,
            @RequestParam(required = false) String storageCondition,
            @RequestParam(required = false, defaultValue = "false") boolean invert
    ) {
        try {
            return ResponseEntity.ok(reportService.compareReports(productName, batchNumbers, storageCondition, invert));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @GetMapping("/analytics/prediction")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER', 'USER')")
    public ResponseEntity<?> getPrediction(
            @RequestParam String productName,
            @RequestParam(required = false) String storageCondition
    ) {
        try {
            return ResponseEntity.ok(reportService.getPrediction(productName, storageCondition));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error: " + e.getMessage());
        }
    }

    @PostMapping("/upload-evidence")
    @PreAuthorize("hasAnyRole('ADMIN', 'BRANCH_ADMIN', 'MANAGER')")
    public ResponseEntity<?> uploadEvidence(@RequestParam("file") MultipartFile file) {
        try {
            String filePath = reportService.uploadEvidenceDocument(file);
            return ResponseEntity.ok(java.util.Map.of(
                "fileName", file.getOriginalFilename(),
                "filePath", filePath
            ));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body("Error uploading evidence: " + e.getMessage());
        }
    }
}
