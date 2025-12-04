package com.stability.coareport.service;

import com.stability.coareport.dto.StabilityFilterOptionsResponse;
import com.stability.coareport.dto.StabilityReportRequest;
import com.stability.coareport.dto.StabilityReportResponse;
import com.stability.coareport.entity.Report;
import com.stability.coareport.entity.TestResult;
import com.stability.coareport.repository.ReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StabilityReportService {

    private final ReportRepository reportRepository;

    @Transactional(readOnly = true)
    public StabilityFilterOptionsResponse getFilterOptions() {
        List<Report> allReports = reportRepository.findAll();

        Set<String> productNames = new TreeSet<>();
        Set<String> specifications = new TreeSet<>();
        Set<String> batchNumbers = new TreeSet<>();
        Set<String> storageConditions = new TreeSet<>();
        Set<String> sampleOrientations = new TreeSet<>();

        for (Report report : allReports) {
            if (report.getProductName() != null) productNames.add(report.getProductName());
            if (report.getSpecification() != null) specifications.add(report.getSpecification());
            if (report.getBatchNo() != null) batchNumbers.add(report.getBatchNo());
            if (report.getStorageCondition() != null) storageConditions.add(report.getStorageCondition());
            if (report.getSampleOrientation() != null) sampleOrientations.add(report.getSampleOrientation());
        }

        return new StabilityFilterOptionsResponse(
                new ArrayList<>(productNames),
                new ArrayList<>(specifications),
                new ArrayList<>(batchNumbers),
                new ArrayList<>(storageConditions),
                new ArrayList<>(sampleOrientations)
        );
    }

    @Transactional(readOnly = true)
    public StabilityFilterOptionsResponse getFilterOptionsForProduct(String productName) {
        List<Report> productReports = reportRepository.findAll().stream()
                .filter(report -> productName.equals(report.getProductName()))
                .collect(Collectors.toList());

        Set<String> specifications = new TreeSet<>();
        Set<String> batchNumbers = new TreeSet<>();
        Set<String> storageConditions = new TreeSet<>();
        Set<String> sampleOrientations = new TreeSet<>();

        for (Report report : productReports) {
            if (report.getSpecification() != null) specifications.add(report.getSpecification());
            if (report.getBatchNo() != null) batchNumbers.add(report.getBatchNo());
            if (report.getStorageCondition() != null) storageConditions.add(report.getStorageCondition());
            if (report.getSampleOrientation() != null) sampleOrientations.add(report.getSampleOrientation());
        }

        return new StabilityFilterOptionsResponse(
                List.of(productName),
                new ArrayList<>(specifications),
                new ArrayList<>(batchNumbers),
                new ArrayList<>(storageConditions),
                new ArrayList<>(sampleOrientations)
        );
    }

    @Transactional(readOnly = true)
    public StabilityReportResponse generateStabilityReport(StabilityReportRequest request) {
        List<Report> reports = findReportsByFilters(request);

        if (reports.isEmpty()) {
            return new StabilityReportResponse(new ArrayList<>(), new ArrayList<>(), new HashMap<>());
        }

        List<String> schedulePeriods = extractSchedulePeriods(reports);
        List<StabilityReportResponse.TestResultRow> testResultRows = buildTestResultRows(reports, schedulePeriods);

        Map<String, Object> metadata = new HashMap<>();
        metadata.put("productName", request.getProductName());
        metadata.put("totalReports", reports.size());

        return new StabilityReportResponse(schedulePeriods, testResultRows, metadata);
    }

    private List<Report> findReportsByFilters(StabilityReportRequest request) {
        List<Report> reports = reportRepository.findAll();

        return reports.stream()
                .filter(report -> matchesFilters(report, request))
                .sorted(Comparator.comparing(Report::getSchedulePeriod, Comparator.nullsLast(
                        Comparator.comparingInt(this::parseSchedulePeriod))))
                .collect(Collectors.toList());
    }

    private boolean matchesFilters(Report report, StabilityReportRequest request) {
        if (request.getProductName() != null && !request.getProductName().equals(report.getProductName())) {
            return false;
        }
        if (request.getSpecification() != null && !request.getSpecification().isEmpty()
                && !request.getSpecification().equals(report.getSpecification())) {
            return false;
        }
        if (request.getBatchNo() != null && !request.getBatchNo().isEmpty()
                && !request.getBatchNo().equals(report.getBatchNo())) {
            return false;
        }
        if (request.getStorageCondition() != null && !request.getStorageCondition().isEmpty()
                && !request.getStorageCondition().equals(report.getStorageCondition())) {
            return false;
        }
        if (request.getSampleOrientation() != null && !request.getSampleOrientation().isEmpty()
                && !request.getSampleOrientation().equals(report.getSampleOrientation())) {
            return false;
        }
        return true;
    }

    private List<String> extractSchedulePeriods(List<Report> reports) {
        return reports.stream()
                .map(Report::getSchedulePeriod)
                .filter(Objects::nonNull)
                .distinct()
                .sorted(Comparator.comparingInt(this::parseSchedulePeriod))
                .collect(Collectors.toList());
    }

    private int parseSchedulePeriod(String period) {
        if (period == null || period.isEmpty()) return Integer.MAX_VALUE;

        try {
            String numPart = period.replaceAll("[^0-9]", "");
            int value = Integer.parseInt(numPart);

            if (period.toUpperCase().contains("M") && !period.toUpperCase().contains("MONTH")) {
                return value;
            } else if (period.toUpperCase().contains("Y")) {
                return value * 12;
            } else if (period.toUpperCase().contains("W")) {
                return (int) (value * 0.23);
            } else if (period.toUpperCase().contains("D")) {
                return (int) (value * 0.033);
            }
            return value;
        } catch (NumberFormatException e) {
            return Integer.MAX_VALUE;
        }
    }

    private List<StabilityReportResponse.TestResultRow> buildTestResultRows(List<Report> reports, List<String> schedulePeriods) {
        Map<String, StabilityReportResponse.TestResultRow> testRowMap = new LinkedHashMap<>();

        for (Report report : reports) {
            if (report.getTestResults() == null) continue;

            String schedulePeriod = report.getSchedulePeriod();

            for (TestResult testResult : report.getTestResults()) {
                String testName = testResult.getTest();
                String specification = testResult.getSpecification() != null ? testResult.getSpecification() : "N/A";
                String result = testResult.getResult();

                if (testName == null || testName.trim().isEmpty()) continue;
                if (testName.equalsIgnoreCase("Description")) continue;

                if (!testRowMap.containsKey(testName)) {
                    StabilityReportResponse.TestResultRow row = new StabilityReportResponse.TestResultRow();
                    row.setTestName(testName);
                    row.setSpecification("");
                    row.setSpecificationVersion("");
                    row.setPeriodResults(new LinkedHashMap<>());
                    row.setPeriodSpecifications(new LinkedHashMap<>());
                    row.setNumeric(false);
                    testRowMap.put(testName, row);
                }

                StabilityReportResponse.TestResultRow row = testRowMap.get(testName);
                if (schedulePeriod != null && !schedulePeriod.isEmpty()) {
                    row.getPeriodResults().put(schedulePeriod, result);
                    row.getPeriodSpecifications().put(schedulePeriod, specification);
                }
            }
        }

        // Now determine if each test is numeric and build chart data
        for (StabilityReportResponse.TestResultRow row : testRowMap.values()) {
            boolean hasNumericValue = false;
            List<StabilityReportResponse.ChartDataPoint> chartData = new ArrayList<>();

            for (String period : schedulePeriods) {
                String result = row.getPeriodResults().get(period);
                if (result != null) {
                    Double numericValue = extractNumericValue(result);
                    if (numericValue != null) {
                        hasNumericValue = true;
                        chartData.add(new StabilityReportResponse.ChartDataPoint(period, numericValue, result));
                    } else {
                        chartData.add(new StabilityReportResponse.ChartDataPoint(period, null, result));
                    }
                }
            }

            row.setNumeric(hasNumericValue);
            row.setChartData(chartData);
        }

        List<StabilityReportResponse.TestResultRow> resultList = new ArrayList<>();
        for (StabilityReportResponse.TestResultRow row : testRowMap.values()) {
            for (String period : schedulePeriods) {
                if (!row.getPeriodResults().containsKey(period)) {
                    row.getPeriodResults().put(period, "NA");
                }
                if (!row.getPeriodSpecifications().containsKey(period)) {
                    row.getPeriodSpecifications().put(period, "N/A");
                }
            }
            resultList.add(row);
        }

        return resultList;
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
}
