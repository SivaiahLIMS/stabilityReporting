# Analytics & Predictions Guide

## Overview

The Analytics module provides powerful data visualization and predictive analytics for COA (Certificate of Analysis) reports. Compare test results across different batches and generate predictions for future trends.

## Features

### 1. Batch Comparison Charts

Compare test results across multiple batches of the same product. Each test is displayed in a separate line chart showing how values change across different batches.

**Use Cases:**
- Compare quality metrics between production batches
- Identify batch-to-batch variations
- Track consistency across manufacturing runs
- Monitor storage condition effects

### 2. Predictive Analytics

Generate forecasts for test results based on historical data using linear regression. The system analyzes trends and predicts future values with confidence scoring.

**Use Cases:**
- Forecast stability trends
- Predict degradation patterns
- Plan quality control interventions
- Anticipate specification deviations

## Using the Analytics Page

### Step 1: Select Product

1. Navigate to **Analytics** from the main menu
2. Select a product from the **Product Name** dropdown
3. The system will load available batch numbers and storage conditions

### Step 2: Configure Filters (Optional)

**Batch Numbers:**
- Leave empty to compare all batches
- Select specific batches to compare only those
- Multi-select supported for targeted comparisons

**Storage Condition:**
- Leave as "All" to include all storage conditions
- Select a specific condition to filter batches

**Invert Values:**
- Check this option for tests where lower values are better
- Multiplies all values by -1 for inverted visualization
- Useful for degradation or impurity tests

### Step 3: Generate Charts

**Compare Batches:**
- Click "Compare Batches" to generate comparison charts
- Each test gets its own line chart
- X-axis shows batch numbers
- Y-axis shows test result values

**Generate Predictions:**
- Click "Generate Predictions" for predictive analytics
- Requires at least 2 historical batches
- Shows historical data points and predicted values
- Includes trend direction and confidence score

## Chart Types

### Comparison Charts (Tab 1)

- **Multi-batch line charts** showing test results
- **X-axis**: Batch numbers (with manufacturing dates)
- **Y-axis**: Numeric test values
- **Color-coded lines** for easy identification
- **Interactive tooltips** showing exact values

**Example:**
```
Test: pH Value
Batches: A001, A002, A003
Values: 6.8, 6.9, 7.0
Trend: Slight increase
```

### Prediction Charts (Tab 2)

- **Historical + Predicted data** on same chart
- **Orange dots** indicate predicted values
- **Reference line** marks current position
- **Trend indicators**: INCREASING, DECREASING, STABLE
- **Confidence percentage** based on data quality

**Prediction Algorithm:**
- Uses **linear regression** on historical values
- Calculates **slope** to determine trend
- Generates up to **3 future predictions**
- Confidence based on:
  - Data variance (40%)
  - Slope stability (30%)
  - Sample size (30%)

## Understanding Predictions

### Trend Direction

**INCREASING** (Green chip):
- Values are trending upward
- May indicate improvement or degradation depending on test
- Example: Potency increasing over time

**DECREASING** (Red chip):
- Values are trending downward
- May indicate degradation or improvement depending on test
- Example: Moisture content decreasing

**STABLE** (Gray chip):
- Values remain relatively constant
- Slope is near zero (< 0.01)
- Example: pH remaining stable

### Confidence Score

Confidence ranges from 0.5 (50%) to 1.0 (100%):

- **90-100%**: High confidence
  - Low variance in historical data
  - Stable trend
  - Sufficient sample size (10+ batches)

- **70-89%**: Moderate confidence
  - Some variance in data
  - Moderate trend changes
  - Decent sample size (5-9 batches)

- **50-69%**: Low confidence
  - High variance in data
  - Irregular trends
  - Limited sample size (2-4 batches)

### Prediction Accuracy

Predictions are most accurate when:
- **Regular intervals** between batches
- **Consistent storage conditions**
- **Similar test methods** across batches
- **Large sample size** (10+ batches)
- **Low variance** in historical data

Predictions may be less accurate when:
- Irregular batch intervals
- Mixed storage conditions
- Changes in testing methodology
- Small sample size (< 5 batches)
- High data variance

## Practical Examples

### Example 1: Stability Study

**Scenario:** Monitoring drug stability over time

**Setup:**
1. Product: "ACETAMINOPHEN INJECTION 1000mg/100mL"
2. Storage Condition: "25°C/60% RH"
3. Invert: Not checked

**Results:**
- Assay: 100.5% → 99.8% → 99.2% (DECREASING, 87% confidence)
- pH: 5.8 → 5.8 → 5.9 (STABLE, 92% confidence)
- Impurities: 0.1% → 0.15% → 0.2% (INCREASING, 84% confidence)

**Action:** Plan retest at predicted shelf-life based on degradation rate

### Example 2: Batch Consistency Check

**Scenario:** Comparing recent production batches

**Setup:**
1. Product: "PARACETAMOL TABLETS 500mg"
2. Batch Numbers: B001, B002, B003, B004
3. Storage Condition: All
4. Invert: Not checked

**Results:**
- Dissolution: 98%, 97%, 99%, 98% (STABLE)
- Hardness: 8.2, 8.5, 8.1, 8.3 kg (STABLE)
- Friability: 0.3%, 0.4%, 0.3%, 0.3% (STABLE)

**Action:** All batches within specification, consistent manufacturing

### Example 3: Accelerated Stability

**Scenario:** Predicting product behavior under stress

**Setup:**
1. Product: "ANTIBIOTIC SUSPENSION 250mg/5mL"
2. Storage Condition: "40°C/75% RH"
3. Invert: Not checked

**Results:**
- Potency: 100% → 98% → 95% → 92% (DECREASING, 94% confidence)
- Prediction: 89%, 86%, 83% (next 3 time points)

**Action:** Calculate shelf life based on predicted degradation curve

## API Integration

### Compare Batches

```bash
GET /api/reports/analytics/compare
  ?productName=ACETAMINOPHEN INJECTION 1000mg/100mL
  &batchNumbers=B001,B002,B003
  &storageCondition=25°C/60% RH
  &invert=false
```

**Response:**
```json
{
  "productName": "ACETAMINOPHEN INJECTION 1000mg/100mL",
  "testNames": ["Assay", "pH", "Clarity"],
  "batches": [
    {
      "batchNumber": "B001",
      "mfgDate": "2024-01-15",
      "storageCondition": "25°C/60% RH",
      "testResults": {
        "Assay": {
          "result": "100.5%",
          "numericValue": 100.5,
          "specification": "98.0-102.0%"
        }
      }
    }
  ]
}
```

### Generate Predictions

```bash
GET /api/reports/analytics/prediction
  ?productName=ACETAMINOPHEN INJECTION 1000mg/100mL
  &storageCondition=25°C/60% RH
```

**Response:**
```json
{
  "productName": "ACETAMINOPHEN INJECTION 1000mg/100mL",
  "storageCondition": "25°C/60% RH",
  "predictions": [
    {
      "testName": "Assay",
      "historicalData": [
        {
          "batchNumber": "B001",
          "date": "2024-01-15",
          "value": 100.5,
          "isPredicted": false
        }
      ],
      "predictedData": [
        {
          "batchNumber": "Predicted-1",
          "date": "Future",
          "value": 99.2,
          "isPredicted": true
        }
      ],
      "trendDirection": "DECREASING",
      "confidence": 0.87
    }
  ]
}
```

## Best Practices

### Data Quality

1. **Consistent Testing**: Use same test methods across all batches
2. **Regular Intervals**: Test at consistent time points
3. **Sufficient Data**: Minimum 2 batches for prediction, 5+ for accuracy
4. **Clean Data**: Ensure numeric values are properly extracted from PDFs

### Interpretation

1. **Context Matters**: Consider storage conditions and time intervals
2. **Confidence Levels**: Lower confidence = larger prediction uncertainty
3. **Specification Limits**: Compare predictions to acceptance criteria
4. **Multiple Tests**: Look at all tests together, not individually

### Limitations

1. **Linear Assumption**: Predictions assume linear trends (may not be true for all tests)
2. **Extrapolation Risk**: Predictions far into future become less reliable
3. **External Factors**: Cannot account for batch-specific manufacturing variations
4. **Sample Size**: Small datasets reduce prediction accuracy

## Troubleshooting

### No Charts Displayed

**Cause**: No numeric values in test results
**Solution**: Ensure test results contain numbers (e.g., "5.8" not "Pass")

### Prediction Error: "Need at least 2 reports"

**Cause**: Insufficient historical data
**Solution**: Upload more batch reports for the selected product

### Low Confidence Scores

**Cause**: High variance or small sample size
**Solution**:
- Add more batches for better predictions
- Check for data entry errors
- Review testing consistency

### Incorrect Trend Direction

**Cause**: Inverted test interpretation
**Solution**: Use "Invert Values" checkbox for tests where lower is better

## Future Enhancements

Potential additions to the analytics module:

- **Multi-product comparison**: Compare same test across different products
- **Statistical analysis**: Standard deviation, outlier detection
- **Export functionality**: Download charts as images or data as CSV
- **Alerts**: Automated notifications when predictions cross specification limits
- **Advanced models**: Polynomial regression, exponential decay models
- **Time-series analysis**: Factor in exact time intervals between batches

## Support

For questions or issues with the analytics module, refer to the main README.md or contact the development team.
