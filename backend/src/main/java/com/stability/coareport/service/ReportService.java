package com.stability.coareport.service;

import com.stability.coareport.dto.*;
import com.stability.coareport.entity.Branch;
import com.stability.coareport.entity.ChangeHistory;
import com.stability.coareport.entity.Report;
import com.stability.coareport.entity.TestResult;
import com.stability.coareport.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ReportService {

    private final ReportRepository reportRepository;
    private final TestResultRepository testResultRepository;
    private final BranchRepository branchRepository;
    private final PdfParserService pdfParserService;
    private final ChangeHistoryRepository changeHistoryRepository;

    private static final String UPLOAD_DIR = "uploads/";
    private static final String TEMP_UPLOAD_DIR = "temp_uploads/";
    private final Map<String, ParsedPdfData> tempFileStore = new ConcurrentHashMap<>();

    public ReportPreviewResponse uploadForPreview(MultipartFile file) throws IOException {
        ParsedPdfData parsedData = pdfParserService.parsePdf(file);

        String tempFileId = UUID.randomUUID().toString();
        String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path tempUploadPath = Paths.get(TEMP_UPLOAD_DIR);
        if (!Files.exists(tempUploadPath)) {
            Files.createDirectories(tempUploadPath);
        }
        Path tempFilePath = tempUploadPath.resolve(fileName);
        Files.write(tempFilePath, file.getBytes());

        tempFileStore.put(tempFileId, parsedData);

        ReportPreviewResponse response = new ReportPreviewResponse();
        response.setTempFileId(tempFileId);
        response.setPdfFileName(file.getOriginalFilename());
        response.setPdfFilePath(tempFilePath.toString());
        response.setProductName(parsedData.getProductName());
        response.setProductCode(parsedData.getProductCode());
        response.setArNo(parsedData.getArNo());
        response.setBatchNo(parsedData.getBatchNo());
        response.setBatchSize(parsedData.getBatchSize());
        response.setMfgDate(parsedData.getMfgDate());
        response.setExpDate(parsedData.getExpDate());
        response.setSpecification(parsedData.getSpecification());
        response.setStorageCondition(parsedData.getStorageCondition());
        response.setSampleQty(parsedData.getSampleQty());
        response.setReceivedDate(parsedData.getReceivedDate());
        response.setAnalysisStartDate(parsedData.getAnalysisStartDate());
        response.setAnalysisEndDate(parsedData.getAnalysisEndDate());
        response.setProtocolId(parsedData.getProtocolId());
        response.setStpNo(parsedData.getStpNo());
        response.setSchedulePeriod(parsedData.getSchedulePeriod());
        response.setPackingType(parsedData.getPackingType());
        response.setPackSize(parsedData.getPackSize());
        response.setRemarks(parsedData.getRemarks());
        response.setCheckedBy(parsedData.getCheckedBy());
        response.setApprovedBy(parsedData.getApprovedBy());
        response.setCheckDate(parsedData.getCheckDate());
        response.setApprovalDate(parsedData.getApprovalDate());
        response.setHdpeCapDepth(parsedData.getHdpeCapDepth());
        response.setLdpeNozzleDetails(parsedData.getLdpeNozzleDetails());
        response.setLdpeBottleDetails(parsedData.getLdpeBottleDetails());
        response.setTestResults(parsedData.getTestResults());

        return response;
    }

    @Transactional
    public Report submitReport(ReportSubmitRequest request) throws IOException {
        Branch branch = branchRepository.findById(request.getBranchId())
                .orElseThrow(() -> new RuntimeException("Branch not found"));

        Path tempFilePath = Paths.get(request.getPdfFilePath());
        if (!Files.exists(tempFilePath)) {
            throw new RuntimeException("Temporary PDF file not found");
        }

        String fileName = System.currentTimeMillis() + "_" + request.getPdfFileName();
        Path uploadPath = Paths.get(UPLOAD_DIR);
        if (!Files.exists(uploadPath)) {
            Files.createDirectories(uploadPath);
        }
        Path finalFilePath = uploadPath.resolve(fileName);
        Files.move(tempFilePath, finalFilePath);

        Report report = new Report();
        report.setBranch(branch);
        report.setProductName(request.getProductName());
        report.setProductCode(request.getProductCode());
        report.setArNo(request.getArNo());
        report.setBatchNo(request.getBatchNo());
        report.setBatchSize(request.getBatchSize());
        report.setMfgDate(request.getMfgDate());
        report.setExpDate(request.getExpDate());
        report.setSpecification(request.getSpecification());
        report.setStorageCondition(request.getStorageCondition());
        report.setSampleQty(request.getSampleQty());
        report.setReceivedDate(request.getReceivedDate());
        report.setAnalysisStartDate(request.getAnalysisStartDate());
        report.setAnalysisEndDate(request.getAnalysisEndDate());
        report.setProtocolId(request.getProtocolId());
        report.setStpNo(request.getStpNo());
        report.setSchedulePeriod(request.getSchedulePeriod());
        report.setPackingType(request.getPackingType());
        report.setPackSize(request.getPackSize());
        report.setRemarks(request.getRemarks());
        report.setCheckedBy(request.getCheckedBy());
        report.setApprovedBy(request.getApprovedBy());
        report.setCheckDate(request.getCheckDate());
        report.setApprovalDate(request.getApprovalDate());
        report.setHdpeCapDepth(request.getHdpeCapDepth());
        report.setLdpeNozzleDetails(request.getLdpeNozzleDetails());
        report.setLdpeBottleDetails(request.getLdpeBottleDetails());
        report.setPdfFileName(request.getPdfFileName());
        report.setPdfFilePath(finalFilePath.toString());

        report = reportRepository.save(report);

        List<TestResult> testResults = new ArrayList<>();
        for (TestResultDto dto : request.getTestResults()) {
            TestResult testResult = new TestResult();
            testResult.setReport(report);
            testResult.setSNo(dto.getSNo());
            testResult.setTest(dto.getTest());
            testResult.setResult(dto.getResult());
            testResult.setSpecification(dto.getSpecification());
            testResult.setObjection(dto.getObjection());
            testResults.add(testResult);
        }

        testResultRepository.saveAll(testResults);
        report.setTestResults(testResults);

        if (request.getTempFileId() != null) {
            tempFileStore.remove(request.getTempFileId());
        }

        return report;
    }

    public List<Report> getReportsByBranch(Long branchId) {
        return reportRepository.findByBranchId(branchId);
    }

    public List<Report> getAllReports() {
        return reportRepository.findAll();
    }

    public Report getReportById(Long id) {
        return reportRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Report not found"));
    }

    public List<String> getDistinctProductNames(Long branchId) {
        if (branchId != null) {
            return reportRepository.findDistinctProductNamesByBranchId(branchId);
        }
        return reportRepository.findDistinctProductNames();
    }

    @Transactional
    public Report updateField(UpdateFieldRequest request) {
        Report report = reportRepository.findByProductName(request.getProductName())
                .stream()
                .findFirst()
                .orElseThrow(() -> new RuntimeException("Report not found for product: " + request.getProductName()));

        if ("SPECIFICATION".equals(request.getFieldType())) {
            String oldValue = report.getSpecification();
            report.setSpecification(request.getNewValue());
            saveChangeHistory("Report", report.getId(), "specification", oldValue, request.getNewValue(), "UPDATE",
                request.getRemarks(), request.getEvidenceDocumentName(), request.getEvidenceDocumentPath());
        } else if ("STORAGE_CONDITION".equals(request.getFieldType())) {
            String oldValue = report.getStorageCondition();
            report.setStorageCondition(request.getNewValue());
            saveChangeHistory("Report", report.getId(), "storageCondition", oldValue, request.getNewValue(), "UPDATE",
                request.getRemarks(), request.getEvidenceDocumentName(), request.getEvidenceDocumentPath());
        } else if ("TEST_RESULT".equals(request.getFieldType()) && request.getTestResultId() != null) {
            TestResult testResult = testResultRepository.findById(request.getTestResultId())
                    .orElseThrow(() -> new RuntimeException("Test result not found"));

            String oldValue = null;
            if ("result".equals(request.getFieldName())) {
                oldValue = testResult.getResult();
                testResult.setResult(request.getNewValue());
            } else if ("specification".equals(request.getFieldName())) {
                oldValue = testResult.getSpecification();
                testResult.setSpecification(request.getNewValue());
            } else if ("objection".equals(request.getFieldName())) {
                oldValue = testResult.getObjection();
                testResult.setObjection(request.getNewValue());
            }

            testResultRepository.save(testResult);
            saveChangeHistory("TestResult", testResult.getId(), request.getFieldName(), oldValue, request.getNewValue(), "UPDATE",
                    request.getRemarks(), request.getEvidenceDocumentName(), request.getEvidenceDocumentPath());
        }

        return reportRepository.save(report);
    }

    private void saveChangeHistory(String entityType, Long entityId, String fieldName, String oldValue, String newValue, String action) {
        saveChangeHistory(entityType, entityId, fieldName, oldValue, newValue, action, null, null, null);
    }

    private void saveChangeHistory(String entityType, Long entityId, String fieldName, String oldValue, String newValue, String action,
                                   String remarks, String evidenceDocumentName, String evidenceDocumentPath) {
        ChangeHistory history = new ChangeHistory();
        history.setEntityType(entityType);
        history.setEntityId(entityId);
        history.setFieldName(fieldName);
        history.setOldValue(oldValue);
        history.setNewValue(newValue);
        history.setAction(action);
        history.setRemarks(remarks);
        history.setEvidenceDocumentName(evidenceDocumentName);
        history.setEvidenceDocumentPath(evidenceDocumentPath);
        changeHistoryRepository.save(history);
    }

    public List<ChangeHistory> getChangeHistory(String entityType, Long entityId) {
        return changeHistoryRepository.findByEntityTypeAndEntityIdOrderByModifiedAtDesc(entityType, entityId);
    }

    public List<ChangeHistoryResponse> getChangeHistoryByProduct(String productName) {
        List<Report> reports = reportRepository.findByProductName(productName);
        List<Long> reportIds = reports.stream().map(Report::getId).collect(Collectors.toList());

        List<ChangeHistory> allHistory = new ArrayList<>();
        for (Long reportId : reportIds) {
            allHistory.addAll(changeHistoryRepository.findByEntityTypeAndEntityIdOrderByModifiedAtDesc("Report", reportId));

            Report report = reportRepository.findById(reportId).orElse(null);
            if (report != null) {
                for (TestResult testResult : report.getTestResults()) {
                    allHistory.addAll(changeHistoryRepository.findByEntityTypeAndEntityIdOrderByModifiedAtDesc("TestResult", testResult.getId()));
                }
            }
        }

        allHistory.sort(Comparator.comparing(ChangeHistory::getModifiedAt).reversed());

        return allHistory.stream().map(history -> {
            ChangeHistoryResponse response = new ChangeHistoryResponse();
            response.setId(history.getId());
            response.setEntityType(history.getEntityType());
            response.setEntityId(history.getEntityId());
            response.setFieldName(history.getFieldName());
            response.setOldValue(history.getOldValue());
            response.setNewValue(history.getNewValue());
            response.setAction(history.getAction());
            response.setModifiedBy(history.getModifiedBy());
            response.setModifiedAt(history.getModifiedAt());
            response.setRemarks(history.getRemarks());
            response.setEvidenceDocumentName(history.getEvidenceDocumentName());
            response.setEvidenceDocumentPath(history.getEvidenceDocumentPath());

            if ("Report".equals(history.getEntityType())) {
                Report report = reportRepository.findById(history.getEntityId()).orElse(null);
                if (report != null) {
                    response.setProductName(report.getProductName());
                    response.setBatchNo(report.getBatchNo());
                }
            } else if ("TestResult".equals(history.getEntityType())) {
                TestResult testResult = testResultRepository.findById(history.getEntityId()).orElse(null);
                if (testResult != null && testResult.getReport() != null) {
                    response.setProductName(testResult.getReport().getProductName());
                    response.setBatchNo(testResult.getReport().getBatchNo());
                }
            }

            return response;
        }).collect(Collectors.toList());
    }

    public List<String> getBatchNumbersByProduct(String productName) {
        return reportRepository.findDistinctBatchNumbersByProductName(productName);
    }

    public List<String> getStorageConditionsByProduct(String productName) {
        return reportRepository.findDistinctStorageConditionsByProductName(productName);
    }

    public ComparisonResponse compareReports(String productName, List<String> batchNumbers,
                                             String storageCondition, boolean invert) {
        List<Report> reports;

        if (batchNumbers != null && !batchNumbers.isEmpty()) {
            reports = reportRepository.findByProductNameAndBatchNoIn(productName, batchNumbers);
        } else if (storageCondition != null && !storageCondition.isEmpty()) {
            reports = reportRepository.findByProductNameAndStorageCondition(productName, storageCondition);
        } else {
            reports = reportRepository.findByProductNameOrderByCreatedAtAsc(productName);
        }

        if (reports.isEmpty()) {
            throw new RuntimeException("No reports found for the given criteria");
        }

        Set<String> allTestNames = new LinkedHashSet<>();
        for (Report report : reports) {
            for (TestResult tr : report.getTestResults()) {
                allTestNames.add(tr.getTest());
            }
        }

        List<ComparisonResponse.BatchData> batchDataList = new ArrayList<>();
        for (Report report : reports) {
            Map<String, ComparisonResponse.TestValue> testResultMap = new HashMap<>();

            for (TestResult tr : report.getTestResults()) {
                Double numericValue = extractNumericValue(tr.getResult());
                if (invert && numericValue != null) {
                    numericValue = -numericValue;
                }

                testResultMap.put(tr.getTest(), new ComparisonResponse.TestValue(
                        tr.getResult(),
                        numericValue,
                        tr.getSpecification()
                ));
            }

            batchDataList.add(new ComparisonResponse.BatchData(
                    report.getBatchNo(),
                    report.getMfgDate(),
                    report.getExpDate(),
                    report.getStorageCondition(),
                    testResultMap
            ));
        }

        return new ComparisonResponse(productName, new ArrayList<>(allTestNames), batchDataList);
    }

    public PredictionResponse getPrediction(String productName, String storageCondition) {
        List<Report> reports;

        if (storageCondition != null && !storageCondition.isEmpty()) {
            reports = reportRepository.findByProductNameAndStorageCondition(productName, storageCondition);
        } else {
            reports = reportRepository.findByProductNameOrderByCreatedAtAsc(productName);
        }

        if (reports.size() < 2) {
            throw new RuntimeException("Need at least 2 reports for prediction");
        }

        reports.sort(Comparator.comparing(Report::getCreatedAt));

        Map<String, List<PredictionResponse.DataPoint>> testDataMap = new HashMap<>();

        for (Report report : reports) {
            for (TestResult tr : report.getTestResults()) {
                Double value = extractNumericValue(tr.getResult());
                if (value != null) {
                    testDataMap.computeIfAbsent(tr.getTest(), k -> new ArrayList<>()).add(
                            new PredictionResponse.DataPoint(
                                    report.getBatchNo(),
                                    report.getMfgDate() != null ? report.getMfgDate() : report.getCreatedAt().toString(),
                                    value,
                                    false
                            )
                    );
                }
            }
        }

        List<PredictionResponse.TestPrediction> predictions = new ArrayList<>();

        for (Map.Entry<String, List<PredictionResponse.DataPoint>> entry : testDataMap.entrySet()) {
            String testName = entry.getKey();
            List<PredictionResponse.DataPoint> historicalData = entry.getValue();

            if (historicalData.size() < 2) continue;

            double[] values = historicalData.stream()
                    .mapToDouble(PredictionResponse.DataPoint::getValue)
                    .toArray();

            double slope = calculateSlope(values);
            double lastValue = values[values.length - 1];

            String trendDirection;
            if (Math.abs(slope) < 0.01) {
                trendDirection = "STABLE";
            } else if (slope > 0) {
                trendDirection = "INCREASING";
            } else {
                trendDirection = "DECREASING";
            }

            List<PredictionResponse.DataPoint> predictedData = new ArrayList<>();
            int numPredictions = Math.min(3, historicalData.size());

            for (int i = 1; i <= numPredictions; i++) {
                double predictedValue = lastValue + (slope * i);
                predictedData.add(new PredictionResponse.DataPoint(
                        "Predicted-" + i,
                        "Future",
                        predictedValue,
                        true
                ));
            }

            double confidence = calculateConfidence(values, slope);

            predictions.add(new PredictionResponse.TestPrediction(
                    testName,
                    historicalData,
                    predictedData,
                    trendDirection,
                    confidence
            ));
        }

        return new PredictionResponse(
                productName,
                storageCondition != null ? storageCondition : "All conditions",
                predictions
        );
    }

    private Double extractNumericValue(String result) {
        if (result == null || result.isEmpty()) {
            return null;
        }

        try {
            String cleaned = result.replaceAll("[^0-9.\\-]", "");
            if (!cleaned.isEmpty()) {
                return Double.parseDouble(cleaned);
            }
        } catch (NumberFormatException e) {
        }

        return null;
    }

    private double calculateSlope(double[] values) {
        int n = values.length;
        double sumX = 0, sumY = 0, sumXY = 0, sumX2 = 0;

        for (int i = 0; i < n; i++) {
            sumX += i;
            sumY += values[i];
            sumXY += i * values[i];
            sumX2 += i * i;
        }

        return (n * sumXY - sumX * sumY) / (n * sumX2 - sumX * sumX);
    }

    private double calculateConfidence(double[] values, double slope) {
        int n = values.length;
        double mean = Arrays.stream(values).average().orElse(0);
        double variance = Arrays.stream(values)
                .map(v -> Math.pow(v - mean, 2))
                .average()
                .orElse(0);

        double baseConfidence = Math.max(0.5, 1.0 - (variance / (mean * mean + 1)));
        double slopeConfidence = Math.max(0.5, 1.0 - Math.abs(slope) / 10);
        double dataConfidence = Math.min(1.0, n / 10.0);

        return Math.round((baseConfidence * 0.4 + slopeConfidence * 0.3 + dataConfidence * 0.3) * 100) / 100.0;
    }

    public String uploadEvidenceDocument(MultipartFile file) throws IOException {
        String uploadDir = System.getProperty("java.io.tmpdir") + "/evidence-documents/";
        Files.createDirectories(Paths.get(uploadDir));

        String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
        Path filePath = Paths.get(uploadDir + fileName);
        Files.write(filePath, file.getBytes());

        return "/evidence-documents/" + fileName;
    }
}
