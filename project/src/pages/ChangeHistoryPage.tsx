import { useState, useEffect } from 'react';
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
  TextField,
  MenuItem,
  Alert,
  Chip,
} from '@mui/material';
import { History } from 'lucide-react';
import { format } from 'date-fns';
import api from '../services/api';

interface ChangeHistoryItem {
  id: number;
  entityType: string;
  entityId: number;
  fieldName: string;
  oldValue: string;
  newValue: string;
  action: string;
  modifiedBy: string;
  modifiedAt: string;
  productName: string;
  batchNo: string;
}

export default function ChangeHistoryPage() {
  const [history, setHistory] = useState<ChangeHistoryItem[]>([]);
  const [productNames, setProductNames] = useState<string[]>([]);
  const [selectedProduct, setSelectedProduct] = useState('');
  const [error, setError] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadProductNames();
  }, []);

  const loadProductNames = async () => {
    try {
      const response = await api.get('/reports/product-names');
      setProductNames(response.data);
    } catch (err) {
      setError('Failed to load product names');
    }
  };

  const loadHistory = async (productName: string) => {
    if (!productName) {
      setHistory([]);
      return;
    }

    setLoading(true);
    setError('');

    try {
      const response = await api.get('/reports/history/by-product', {
        params: { productName },
      });
      setHistory(response.data);
    } catch (err: any) {
      setError(err.response?.data || 'Failed to load change history');
    } finally {
      setLoading(false);
    }
  };

  const handleProductChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    const productName = e.target.value;
    setSelectedProduct(productName);
    loadHistory(productName);
  };

  const formatDate = (dateString: string) => {
    try {
      return format(new Date(dateString), 'MMM dd, yyyy HH:mm:ss');
    } catch {
      return dateString;
    }
  };

  const getActionColor = (action: string) => {
    switch (action.toLowerCase()) {
      case 'update':
        return 'primary';
      case 'create':
        return 'success';
      case 'delete':
        return 'error';
      default:
        return 'default';
    }
  };

  return (
    <Container maxWidth="xl" sx={{ mt: 4, mb: 4 }}>
      <Paper sx={{ p: 3 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
          <History size={32} />
          <Typography variant="h4" sx={{ ml: 2 }}>
            Modification History
          </Typography>
        </Box>

        {error && (
          <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError('')}>
            {error}
          </Alert>
        )}

        <Box sx={{ mb: 3 }}>
          <TextField
            select
            label="Select Product Name"
            value={selectedProduct}
            onChange={handleProductChange}
            sx={{ minWidth: 300 }}
          >
            <MenuItem value="">Select a product</MenuItem>
            {productNames.map((name) => (
              <MenuItem key={name} value={name}>
                {name}
              </MenuItem>
            ))}
          </TextField>
        </Box>

        {selectedProduct && (
          <TableContainer>
            <Table>
              <TableHead>
                <TableRow sx={{ backgroundColor: '#3f51b5' }}>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>Date & Time</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>User</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>Action</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>Product</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>Batch No</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>Field</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>Old Value</TableCell>
                  <TableCell sx={{ color: 'white', fontWeight: 600 }}>New Value</TableCell>
                </TableRow>
              </TableHead>
              <TableBody>
                {loading ? (
                  <TableRow>
                    <TableCell colSpan={8} align="center">
                      Loading...
                    </TableCell>
                  </TableRow>
                ) : history.length === 0 ? (
                  <TableRow>
                    <TableCell colSpan={8} align="center">
                      No modification history found for this product
                    </TableCell>
                  </TableRow>
                ) : (
                  history.map((item) => (
                    <TableRow key={item.id} hover>
                      <TableCell>{formatDate(item.modifiedAt)}</TableCell>
                      <TableCell>{item.modifiedBy || 'System'}</TableCell>
                      <TableCell>
                        <Chip
                          label={item.action}
                          color={getActionColor(item.action)}
                          size="small"
                        />
                      </TableCell>
                      <TableCell>{item.productName}</TableCell>
                      <TableCell>{item.batchNo}</TableCell>
                      <TableCell>
                        <Typography variant="body2" sx={{ fontFamily: 'monospace' }}>
                          {item.fieldName}
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Typography
                          variant="body2"
                          sx={{
                            color: 'text.secondary',
                            maxWidth: 200,
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                          }}
                        >
                          {item.oldValue || 'N/A'}
                        </Typography>
                      </TableCell>
                      <TableCell>
                        <Typography
                          variant="body2"
                          sx={{
                            color: 'success.main',
                            fontWeight: 500,
                            maxWidth: 200,
                            overflow: 'hidden',
                            textOverflow: 'ellipsis',
                          }}
                        >
                          {item.newValue || 'N/A'}
                        </Typography>
                      </TableCell>
                    </TableRow>
                  ))
                )}
              </TableBody>
            </Table>
          </TableContainer>
        )}
      </Paper>
    </Container>
  );
}
