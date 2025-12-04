package com.stability.coareport.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
public class StabilityReportRequest {
    private String productName;
    private String specification;
    private String batchNo;
    private String storageCondition;
    private String sampleOrientation;
}
