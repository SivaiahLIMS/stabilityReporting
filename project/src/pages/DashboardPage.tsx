import React, { useState, useEffect } from 'react';
import {
  Container,
  Paper,
  Typography,
  Box,
  Table,
  TableBody,
  TableCell,
  TableContainer,
  TableHead,
  TableRow,
  Chip,
} from '@mui/material';
import { reportService } from '../services/api';
import { Report } from '../types';
import { useAuth } from '../context/AuthContext';

const DashboardPage: React.FC = () => {
  const [reports, setReports] = useState<Report[]>([]);
  const { user } = useAuth();

  useEffect(() => {
    loadReports();
  }, []);

  const loadReports = async () => {
    try {
      const data = await reportService.getReports();
      setReports(data);
    } catch (error) {
      console.error('Error loading reports:', error);
    }
  };

  return (
    <Container maxWidth="xl" sx={{ mt: 4, mb: 4 }}>
      <Paper elevation={2} sx={{ p: 4 }}>
        <Box sx={{ mb: 3 }}>
          <Typography variant="h4" gutterBottom>
            Dashboard
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Welcome, {user?.username} ({user?.role})
          </Typography>
          <Typography variant="body2" color="text.secondary">
            Branch: {user?.branchName}
          </Typography>
        </Box>

        <Typography variant="h6" gutterBottom sx={{ mt: 4 }}>
          Reports Overview
        </Typography>

        <TableContainer>
          <Table>
            <TableHead>
              <TableRow>
                <TableCell><strong>Product Name</strong></TableCell>
                <TableCell><strong>Product Code</strong></TableCell>
                <TableCell><strong>AR No</strong></TableCell>
                <TableCell><strong>Batch No</strong></TableCell>
                <TableCell><strong>Mfg Date</strong></TableCell>
                <TableCell><strong>Exp Date</strong></TableCell>
                <TableCell><strong>Tests</strong></TableCell>
              </TableRow>
            </TableHead>
            <TableBody>
              {reports.length === 0 ? (
                <TableRow>
                  <TableCell colSpan={7} align="center">
                    <Typography variant="body2" color="text.secondary">
                      No reports available
                    </Typography>
                  </TableCell>
                </TableRow>
              ) : (
                reports.map((report) => (
                  <TableRow key={report.id} hover>
                    <TableCell>{report.productName}</TableCell>
                    <TableCell>{report.productCode}</TableCell>
                    <TableCell>{report.arNo}</TableCell>
                    <TableCell>{report.batchNo}</TableCell>
                    <TableCell>{report.mfgDate}</TableCell>
                    <TableCell>{report.expDate}</TableCell>
                    <TableCell>
                      <Chip
                        label={`${report.testResults?.length || 0} tests`}
                        size="small"
                        color="primary"
                        variant="outlined"
                      />
                    </TableCell>
                  </TableRow>
                ))
              )}
            </TableBody>
          </Table>
        </TableContainer>
      </Paper>
    </Container>
  );
};

export default DashboardPage;
