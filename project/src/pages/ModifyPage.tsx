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
  TextField,
  Button,
  Alert,
  CircularProgress,
  SelectChangeEvent,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
} from '@mui/material';
import { Save as SaveIcon } from 'lucide-react';
import { reportService } from '../services/api';
import { Report, TestResult } from '../types';

const ModifyPage: React.FC = () => {
  const [productNames, setProductNames] = useState<string[]>([]);
  const [selectedProduct, setSelectedProduct] = useState<string>('');
  const [fieldType, setFieldType] = useState<string>('');
  const [selectedTestResult, setSelectedTestResult] = useState<number | ''>('');
  const [newValue, setNewValue] = useState('');
  const [remarks, setRemarks] = useState('');
  const [reports, setReports] = useState<Report[]>([]);
  const [testResults, setTestResults] = useState<TestResult[]>([]);
  const [loading, setLoading] = useState(false);
  const [message, setMessage] = useState<{ type: 'success' | 'error'; text: string } | null>(null);

  useEffect(() => {
    loadProductNames();
    loadReports();
  }, []);

  useEffect(() => {
    if (selectedProduct) {
      const report = reports.find(r => r.productName === selectedProduct);
      if (report) {
        setTestResults(report.testResults || []);
      }
    }
  }, [selectedProduct, reports]);

  const loadProductNames = async () => {
    try {
      const data = await reportService.getProductNames();
      setProductNames(data);
    } catch (error) {
      console.error('Error loading product names:', error);
    }
  };

  const loadReports = async () => {
    try {
      const data = await reportService.getReports();
      setReports(data);
    } catch (error) {
      console.error('Error loading reports:', error);
    }
  };

  const handleFieldTypeChange = (event: SelectChangeEvent<string>) => {
    const type = event.target.value;
    setFieldType(type);
    setNewValue('');
    setSelectedTestResult('');
    setRemarks('');

    if (type && selectedProduct) {
      const report = reports.find(r => r.productName === selectedProduct);
      if (report) {
        if (type === 'SPECIFICATION') {
          setNewValue(report.specification || '');
        } else if (type === 'STORAGE_CONDITION') {
          setNewValue(report.storageCondition || '');
        }
      }
    }
  };

  const handleTestResultChange = (event: SelectChangeEvent<number>) => {
    const testResultId = event.target.value as number;
    setSelectedTestResult(testResultId);

    const testResult = testResults.find(tr => tr.id === testResultId);
    if (testResult) {
      setNewValue(testResult.result || '');
    }
  };

  const handleUpdate = async () => {
    if (!selectedProduct || !fieldType || !newValue) {
      setMessage({ type: 'error', text: 'Please fill in all required fields' });
      return;
    }

    if (fieldType === 'TEST_RESULT' && !selectedTestResult) {
      setMessage({ type: 'error', text: 'Please select a test result to modify' });
      return;
    }

    setLoading(true);
    setMessage(null);

    try {
      await reportService.updateField({
        productName: selectedProduct,
        fieldType: fieldType as any,
        newValue,
        testResultId: fieldType === 'TEST_RESULT' ? (selectedTestResult as number) : undefined,
        remarks: remarks || undefined,
      });

      setMessage({ type: 'success', text: 'Field updated successfully and recorded in change history!' });
      await loadReports();
      setNewValue('');
      setFieldType('');
      setSelectedTestResult('');
      setRemarks('');
    } catch (error: any) {
      setMessage({
        type: 'error',
        text: error.response?.data || 'Error updating field. Please try again.',
      });
    } finally {
      setLoading(false);
    }
  };

  const currentReport = reports.find(r => r.productName === selectedProduct);

  return (
    <Container maxWidth="lg" sx={{ mt: 4, mb: 4 }}>
      <Paper elevation={2} sx={{ p: 4 }}>
        <Typography variant="h4" gutterBottom>
          Modify Specification / Test Result
        </Typography>
        <Typography variant="body2" color="text.secondary" paragraph>
          Update product specifications, storage conditions, or test results
        </Typography>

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
              onChange={(e) => setSelectedProduct(e.target.value)}
            >
              {productNames.map((name) => (
                <MenuItem key={name} value={name}>
                  {name}
                </MenuItem>
              ))}
            </Select>
          </FormControl>

          <FormControl fullWidth disabled={!selectedProduct}>
            <InputLabel>Field Type</InputLabel>
            <Select
              value={fieldType}
              label="Field Type"
              onChange={handleFieldTypeChange}
            >
              <MenuItem value="SPECIFICATION">Specification</MenuItem>
              <MenuItem value="STORAGE_CONDITION">Storage Condition</MenuItem>
              <MenuItem value="TEST_RESULT">Test Result</MenuItem>
            </Select>
          </FormControl>

          {fieldType === 'TEST_RESULT' && testResults.length > 0 && (
            <FormControl fullWidth>
              <InputLabel>Select Test</InputLabel>
              <Select
                value={selectedTestResult}
                label="Select Test"
                onChange={handleTestResultChange}
              >
                {testResults.map((tr) => (
                  <MenuItem key={tr.id} value={tr.id}>
                    {tr.test}
                  </MenuItem>
                ))}
              </Select>
            </FormControl>
          )}

          <TextField
            fullWidth
            label="New Value"
            value={newValue}
            onChange={(e) => setNewValue(e.target.value)}
            multiline
            rows={3}
            disabled={!fieldType}
          />

          <TextField
            fullWidth
            label="Remarks (Optional)"
            value={remarks}
            onChange={(e) => setRemarks(e.target.value)}
            multiline
            rows={2}
            placeholder="Enter reason for modification (will be saved to change history)"
            disabled={!fieldType}
            helperText="Provide context for why this change was made - will be tracked in change history"
          />

          <Button
            variant="contained"
            size="large"
            onClick={handleUpdate}
            disabled={!selectedProduct || !fieldType || !newValue || loading}
            startIcon={loading ? <CircularProgress size={20} /> : <SaveIcon size={20} />}
          >
            {loading ? 'Updating...' : 'Update Field'}
          </Button>
        </Box>

        {currentReport && (
          <Box sx={{ mt: 4 }}>
            <Typography variant="h6" gutterBottom>
              Current Report Details
            </Typography>
            <TableContainer>
              <Table size="small">
                <TableBody>
                  <TableRow>
                    <TableCell><strong>Product Code</strong></TableCell>
                    <TableCell>{currentReport.productCode}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>AR No</strong></TableCell>
                    <TableCell>{currentReport.arNo}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>Batch No</strong></TableCell>
                    <TableCell>{currentReport.batchNo}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>Specification</strong></TableCell>
                    <TableCell>{currentReport.specification}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>Storage Condition</strong></TableCell>
                    <TableCell>{currentReport.storageCondition}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>Schedule Period</strong></TableCell>
                    <TableCell>{currentReport.schedulePeriod || 'N/A'}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>Packing Type</strong></TableCell>
                    <TableCell>{currentReport.packingType || 'N/A'}</TableCell>
                  </TableRow>
                  <TableRow>
                    <TableCell><strong>Pack Size</strong></TableCell>
                    <TableCell>{currentReport.packSize || 'N/A'}</TableCell>
                  </TableRow>
                </TableBody>
              </Table>
            </TableContainer>

            {testResults.length > 0 && (
              <Box sx={{ mt: 3 }}>
                <Typography variant="h6" gutterBottom>
                  Test Results
                </Typography>
                <TableContainer>
                  <Table size="small">
                    <TableHead>
                      <TableRow>
                        <TableCell><strong>S.No</strong></TableCell>
                        <TableCell><strong>Test</strong></TableCell>
                        <TableCell><strong>Result</strong></TableCell>
                        <TableCell><strong>Specification</strong></TableCell>
                      </TableRow>
                    </TableHead>
                    <TableBody>
                      {testResults.map((tr) => (
                        <TableRow key={tr.id}>
                          <TableCell>{tr.sno}</TableCell>
                          <TableCell>{tr.test}</TableCell>
                          <TableCell>{tr.result}</TableCell>
                          <TableCell>{tr.specification}</TableCell>
                        </TableRow>
                      ))}
                    </TableBody>
                  </Table>
                </TableContainer>
              </Box>
            )}
          </Box>
        )}
      </Paper>
    </Container>
  );
};

export default ModifyPage;
