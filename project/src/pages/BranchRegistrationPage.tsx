import { useState, useEffect } from 'react';
import {
  Container,
  Paper,
  Typography,
  TextField,
  Button,
  Box,
  Alert,
  MenuItem,
} from '@mui/material';
import { Building } from 'lucide-react';
import api from '../services/api';

interface Company {
  id: number;
  name: string;
}

export default function BranchRegistrationPage() {
  const [formData, setFormData] = useState({
    name: '',
    code: '',
    location: '',
    contactEmail: '',
    contactPhone: '',
    companyId: '',
  });

  const [companies, setCompanies] = useState<Company[]>([]);
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadCompanies();
  }, []);

  const loadCompanies = async () => {
    try {
      const response = await api.get('/companies');
      setCompanies(response.data);
    } catch (err) {
      setError('Failed to load companies');
    }
  };

  const handleChange = (e: React.ChangeEvent<HTMLInputElement>) => {
    setFormData({
      ...formData,
      [e.target.name]: e.target.value,
    });
    setError('');
    setSuccess('');
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setLoading(true);
    setError('');
    setSuccess('');

    try {
      await api.post('/branches', {
        ...formData,
        companyId: Number(formData.companyId),
      });
      setSuccess('Branch registered successfully');
      setFormData({
        name: '',
        code: '',
        location: '',
        contactEmail: '',
        contactPhone: '',
        companyId: '',
      });
    } catch (err: any) {
      setError(err.response?.data?.error || 'Failed to register branch');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Container maxWidth="md" sx={{ mt: 4, mb: 4 }}>
      <Paper sx={{ p: 4 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
          <Building size={32} />
          <Typography variant="h4" sx={{ ml: 2 }}>
            Branch Registration
          </Typography>
        </Box>

        {error && (
          <Alert severity="error" sx={{ mb: 2 }} onClose={() => setError('')}>
            {error}
          </Alert>
        )}

        {success && (
          <Alert severity="success" sx={{ mb: 2 }} onClose={() => setSuccess('')}>
            {success}
          </Alert>
        )}

        <form onSubmit={handleSubmit}>
          <Box sx={{ display: 'flex', flexDirection: 'column', gap: 3 }}>
            <TextField
              fullWidth
              required
              select
              label="Company"
              name="companyId"
              value={formData.companyId}
              onChange={handleChange}
            >
              <MenuItem value="">Select Company</MenuItem>
              {companies.map((company) => (
                <MenuItem key={company.id} value={company.id}>
                  {company.name}
                </MenuItem>
              ))}
            </TextField>

            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)' }, gap: 3 }}>
              <TextField
                fullWidth
                required
                label="Branch Name"
                name="name"
                value={formData.name}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                required
                label="Branch Code"
                name="code"
                value={formData.code}
                onChange={handleChange}
              />
            </Box>

            <TextField
              fullWidth
              required
              label="Location"
              name="location"
              value={formData.location}
              onChange={handleChange}
            />

            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)' }, gap: 3 }}>
              <TextField
                fullWidth
                type="email"
                label="Contact Email"
                name="contactEmail"
                value={formData.contactEmail}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                label="Contact Phone"
                name="contactPhone"
                value={formData.contactPhone}
                onChange={handleChange}
              />
            </Box>

            <Button
              type="submit"
              variant="contained"
              size="large"
              disabled={loading}
              fullWidth
            >
              {loading ? 'Registering...' : 'Register Branch'}
            </Button>
          </Box>
        </form>
      </Paper>
    </Container>
  );
}
