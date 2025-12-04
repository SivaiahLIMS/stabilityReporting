import React, { useState, useEffect } from 'react';
import {
  Container,
  Paper,
  Typography,
  Box,
  FormControl,
  InputLabel,
  Select,
  MenuItem,
  Button,
  Alert,
  CircularProgress,
  SelectChangeEvent,
  Chip,
  FormControlLabel,
  Checkbox,
  Tabs,
  Tab,
  Card,
  CardContent,
} from '@mui/material';
import { TrendingUp, BarChart3 } from 'lucide-react';
import {
  LineChart,
  Line,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  ResponsiveContainer,
  ReferenceLine,
} from 'recharts';
import { reportService } from '../services/api';
import { ComparisonResponse, PredictionResponse } from '../types';

const AnalyticsPage: React.FC = () => {
  const [productNames, setProductNames] = useState<string[]>([]);
  const [batchNumbers, setBatchNumbers] = useState<string[]>([]);
  const [storageConditions, setStorageConditions] = useState<string[]>([]);

  const [selectedProduct, setSelectedProduct] = useState<string>('');
  const [selectedBatches, setSelectedBatches] = useState<string[]>([]);
  const [selectedStorage, setSelectedStorage] = useState<string>('');
  const [invert, setInvert] = useState(false);

  const [comparisonData, setComparisonData] = useState<ComparisonResponse | null>(null);
  const [predictionData, setPredictionData] = useState<PredictionResponse | null>(null);

  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);
  const [activeTab, setActiveTab] = useState(0);

  useEffect(() => {
    loadProductNames();
  }, []);

  useEffect(() => {
    if (selectedProduct) {
      loadBatchNumbers();
      loadStorageConditions();
    }
  }, [selectedProduct]);

  const loadProductNames = async () => {
    try {
      const data = await reportService.getProductNames();
      setProductNames(data);
    } catch (error) {
      console.error('Error loading product names:', error);
    }
  };

  const loadBatchNumbers = async () => {
    try {
      const data = await reportService.getBatchNumbersByProduct(selectedProduct);
      setBatchNumbers(data);
    } catch (error) {
      console.error('Error loading batch numbers:', error);
    }
  };

  const loadStorageConditions = async () => {
    try {
      const data = await reportService.getStorageConditionsByProduct(selectedProduct);
      setStorageConditions(data);
    } catch (error) {
      console.error('Error loading storage conditions:', error);
    }
  };

  const handleCompare = async () => {
    if (!selectedProduct) {
      setMessage({ type: 'error', text: 'Please select a product' });
      return;
    }

    setLoading(true);
    setMessage(null);

    try {
      const data = await reportService.compareReports(
        selectedProduct,
        selectedBatches.length > 0 ? selectedBatches : undefined,
        selectedStorage || undefined,
        invert
      );
      setComparisonData(data);
      setMessage({ type: 'success', text: 'Comparison data loaded successfully!' });
    } catch (error: any) {
      setMessage({
        type: 'error',
        text: error.response?.data || 'Error loading comparison data',
      });
    } finally {
      setLoading(false);
    }
  };

  const handlePrediction = async () => {
    if (!selectedProduct) {
      setMessage({ type: 'error', text: 'Please select a product' });
      return;
    }

    setLoading(true);
    setMessage(null);

    try {
      const data = await reportService.getPrediction(selectedProduct, selectedStorage || undefined);
      setPredictionData(data);
      setMessage({ type: 'success', text: 'Prediction data loaded successfully!' });
    } catch (error: any) {
      setMessage({
        type: 'error',
        text: error.response?.data || 'Error loading prediction data. Need at least 2 reports.',
      });
    } finally {
      setLoading(false);
    }
  };

  const generateComparisonChartData = (testName: string) => {
    if (!comparisonData) return [];

    return comparisonData.batches.map((batch) => {
      const testValue = batch.testResults[testName];
      return {
        batch: batch.batchNumber,
        value: testValue?.numericValue || null,
        date: batch.mfgDate,
        specification: testValue?.specification || '',
      };
    });
  };

  const generatePredictionChartData = (prediction: PredictionResponse['predictions'][0]) => {
    const historical = prediction.historicalData.map((point) => ({
      batch: point.batchNumber,
      value: point.value,
      isPredicted: false,
      type: 'Historical',
    }));

    const predicted = prediction.predictedData.map((point) => ({
      batch: point.batchNumber,
      value: point.value,
      isPredicted: true,
      type: 'Predicted',
    }));

    return [...historical, ...predicted];
  };

  const COLORS = ['#1976d2', '#dc004e', '#388e3c', '#f57c00', '#7b1fa2', '#0097a7'];

  return (
    <Container maxWidth="xl" sx={{ mt: 4, mb: 4 }}>
      <Paper elevation={2} sx={{ p: 4 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
          <BarChart3 size={32} style={{ marginRight: 16 }} />
          <Box>
            <Typography variant="h4">Analytics & Predictions</Typography>
            <Typography variant="body2" color="text.secondary">
              Compare test results across batches and predict future trends
            </Typography>
          </Box>
        </Box>

        {message && (
          <Alert severity={message.type} sx={{ mb: 3 }}>
            {message.text}
          </Alert>
        )}

        <Box sx={{ display: 'flex', flexDirection: 'column', gap: 3, mb: 4 }}>
          <FormControl fullWidth>
            <InputLabel>Product Name</InputLabel>
            <Select
              value={selectedProduct}
              label="Product Name"
              onChange={(e) => {
                setSelectedProduct(e.target.value);
                setSelectedBatches([]);
                setSelectedStorage('');
                setComparisonData(null);
                setPredictionData(null);
              }}
            >
              {productNames.map((name) => (
                <MenuItem key={name} value={name}>
                  {name}
                </MenuItem>
              ))}
            </Select>
          </FormControl>

          <FormControl fullWidth disabled={!selectedProduct}>
            <InputLabel>Batch Numbers (Optional - Select Multiple)</InputLabel>
            <Select
              multiple
              value={selectedBatches}
              label="Batch Numbers (Optional - Select Multiple)"
              onChange={(e) => setSelectedBatches(e.target.value as string[])}
              renderValue={(selected) => (
                <Box sx={{ display: 'flex', flexWrap: 'wrap', gap: 0.5 }}>
                  {selected.map((value) => (
                    <Chip key={value} label={value} size="small" />
                  ))}
                </Box>
              )}
            >
              {batchNumbers.map((batch) => (
                <MenuItem key={batch} value={batch}>
                  {batch}
                </MenuItem>
              ))}
            </Select>
          </FormControl>

          <FormControl fullWidth disabled={!selectedProduct}>
            <InputLabel>Storage Condition (Optional)</InputLabel>
            <Select
              value={selectedStorage}
              label="Storage Condition (Optional)"
              onChange={(e) => setSelectedStorage(e.target.value)}
            >
              <MenuItem value="">All</MenuItem>
              {storageConditions.map((condition) => (
                <MenuItem key={condition} value={condition}>
                  {condition}
                </MenuItem>
              ))}
            </Select>
          </FormControl>

          <FormControlLabel
            control={<Checkbox checked={invert} onChange={(e) => setInvert(e.target.checked)} />}
            label="Invert Values (multiply by -1)"
          />

          <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', md: 'repeat(2, 1fr)' }, gap: 2 }}>
            <Button
              variant="contained"
              size="large"
              onClick={handleCompare}
              disabled={!selectedProduct || loading}
              startIcon={loading ? <CircularProgress size={20} /> : <BarChart3 size={20} />}
            >
              {loading ? 'Loading...' : 'Compare Batches'}
            </Button>
            <Button
              variant="outlined"
              size="large"
              onClick={handlePrediction}
              disabled={!selectedProduct || loading}
              startIcon={loading ? <CircularProgress size={20} /> : <TrendingUp size={20} />}
            >
              {loading ? 'Loading...' : 'Generate Predictions'}
            </Button>
          </Box>
        </Box>

        <Tabs value={activeTab} onChange={(e, v) => setActiveTab(v)} sx={{ borderBottom: 1, borderColor: 'divider' }}>
          <Tab label="Comparison Charts" />
          <Tab label="Prediction Charts" />
        </Tabs>

        <Box sx={{ mt: 4 }}>
          {activeTab === 0 && comparisonData && (
            <Box>
              <Typography variant="h6" gutterBottom>
                Test Results Comparison - {comparisonData.productName}
              </Typography>
              <Typography variant="body2" color="text.secondary" gutterBottom>
                Comparing {comparisonData.batches.length} batch(es)
              </Typography>

              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: 'repeat(2, 1fr)' }, gap: 3, mt: 2 }}>
                {comparisonData.testNames.map((testName, index) => {
                  const chartData = generateComparisonChartData(testName);
                  const hasData = chartData.some((d) => d.value !== null);

                  if (!hasData) return null;

                  return (
                    <Card key={testName}>
                      <CardContent>
                        <Typography variant="h6" gutterBottom>
                          {testName}
                        </Typography>
                        <ResponsiveContainer width="100%" height={300}>
                          <LineChart data={chartData}>
                            <CartesianGrid strokeDasharray="3 3" />
                            <XAxis dataKey="batch" angle={-45} textAnchor="end" height={80} />
                            <YAxis />
                            <Tooltip />
                            <Legend />
                            <Line
                              type="monotone"
                              dataKey="value"
                              stroke={COLORS[index % COLORS.length]}
                              strokeWidth={2}
                              dot={{ r: 5 }}
                              name="Value"
                            />
                          </LineChart>
                        </ResponsiveContainer>
                      </CardContent>
                    </Card>
                  );
                })}
              </Box>
            </Box>
          )}

          {activeTab === 1 && predictionData && (
            <Box>
              <Typography variant="h6" gutterBottom>
                Predictive Analytics - {predictionData.productName}
              </Typography>
              <Typography variant="body2" color="text.secondary" gutterBottom>
                Storage Condition: {predictionData.storageCondition}
              </Typography>

              <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', lg: 'repeat(2, 1fr)' }, gap: 3, mt: 2 }}>
                {predictionData.predictions.map((prediction, index) => {
                  const chartData = generatePredictionChartData(prediction);

                  return (
                    <Card key={prediction.testName}>
                      <CardContent>
                        <Typography variant="h6" gutterBottom>
                          {prediction.testName}
                        </Typography>
                        <Box sx={{ display: 'flex', gap: 2, mb: 2 }}>
                          <Chip
                            label={`Trend: ${prediction.trendDirection}`}
                            color={
                              prediction.trendDirection === 'INCREASING'
                                ? 'success'
                                : prediction.trendDirection === 'DECREASING'
                                ? 'error'
                                : 'default'
                            }
                            size="small"
                          />
                          <Chip
                            label={`Confidence: ${(prediction.confidence * 100).toFixed(0)}%`}
                            color="primary"
                            variant="outlined"
                            size="small"
                          />
                        </Box>
                        <ResponsiveContainer width="100%" height={300}>
                          <LineChart data={chartData}>
                            <CartesianGrid strokeDasharray="3 3" />
                            <XAxis dataKey="batch" angle={-45} textAnchor="end" height={80} />
                            <YAxis />
                            <Tooltip />
                            <Legend />
                            <ReferenceLine
                              x={prediction.historicalData[prediction.historicalData.length - 1]?.batchNumber}
                              stroke="#999"
                              strokeDasharray="5 5"
                              label="Current"
                            />
                            <Line
                              type="monotone"
                              dataKey="value"
                              stroke={COLORS[index % COLORS.length]}
                              strokeWidth={2}
                              dot={(props: any) => {
                                const { cx, cy, payload } = props;
                                return (
                                  <circle
                                    cx={cx}
                                    cy={cy}
                                    r={5}
                                    fill={payload.isPredicted ? '#ff9800' : COLORS[index % COLORS.length]}
                                    stroke={payload.isPredicted ? '#f57c00' : COLORS[index % COLORS.length]}
                                    strokeWidth={2}
                                  />
                                );
                              }}
                              name="Value"
                            />
                          </LineChart>
                        </ResponsiveContainer>
                      </CardContent>
                    </Card>
                  );
                })}
              </Box>
            </Box>
          )}

          {activeTab === 0 && !comparisonData && (
            <Box sx={{ textAlign: 'center', py: 8 }}>
              <Typography variant="body1" color="text.secondary">
                Select a product and click "Compare Batches" to view comparison charts
              </Typography>
            </Box>
          )}

          {activeTab === 1 && !predictionData && (
            <Box sx={{ textAlign: 'center', py: 8 }}>
              <Typography variant="body1" color="text.secondary">
                Select a product and click "Generate Predictions" to view prediction charts
              </Typography>
            </Box>
          )}
        </Box>
      </Paper>
    </Container>
  );
};

export default AnalyticsPage;
