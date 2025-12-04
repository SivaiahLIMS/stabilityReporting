package com.stability.coareport.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;
import java.util.Map;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StabilityReportResponse {
    private List<String> schedulePeriods;
    private List<TestResultRow> testResultRows;
    private Map<String, Object> metadata;

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TestResultRow {
        private String testName;
        private String specification;
        private String specificationVersion;
        private Map<String, String> periodResults;
        private Map<String, String> periodSpecifications;
        private boolean isNumeric;
        private List<ChartDataPoint> chartData;
    }

    @Getter
    @Setter
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ChartDataPoint {
        private String period;
        private Double value;
        private String originalResult;
    }
}
