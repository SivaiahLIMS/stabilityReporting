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
import { UserPlus } from 'lucide-react';
import api from '../services/api';

interface Branch {
  id: number;
  name: string;
  code: string;
  location: string;
}

interface Company {
  id: number;
  name: string;
}

export default function UserRegistrationPage() {
  const [formData, setFormData] = useState({
    empId: '',
    firstName: '',
    middleName: '',
    lastName: '',
    email: '',
    mobileNumber: '',
    department: '',
    role: 'USER',
    branchId: '',
  });

  const [companies, setCompanies] = useState<Company[]>([]);
  const [branches, setBranches] = useState<Branch[]>([]);
  const [selectedCompanyId, setSelectedCompanyId] = useState('');
  const [error, setError] = useState('');
  const [success, setSuccess] = useState('');
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    loadCompanies();
  }, []);

  useEffect(() => {
    if (selectedCompanyId) {
      loadBranches(Number(selectedCompanyId));
    } else {
      setBranches([]);
      setFormData(prev => ({ ...prev, branchId: '' }));
    }
  }, [selectedCompanyId]);

  const loadCompanies = async () => {
    try {
      const response = await api.get('/companies');
      setCompanies(response.data);
    } catch (err) {
      setError('Failed to load companies');
    }
  };

  const loadBranches = async (companyId: number) => {
    try {
      const response = await api.get(`/companies/${companyId}/branches`);
      setBranches(response.data);
    } catch (err) {
      setError('Failed to load branches');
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
      const response = await api.post('/users/register', {
        ...formData,
        branchId: Number(formData.branchId),
      });

      setSuccess(response.data.message || 'User registered successfully with password: Welcome@123');
      setFormData({
        empId: '',
        firstName: '',
        middleName: '',
        lastName: '',
        email: '',
        mobileNumber: '',
        department: '',
        role: 'USER',
        branchId: '',
      });
      setSelectedCompanyId('');
    } catch (err: any) {
      setError(err.response?.data?.error || 'Failed to register user');
    } finally {
      setLoading(false);
    }
  };

  return (
    <Container maxWidth="md" sx={{ mt: 4, mb: 4 }}>
      <Paper sx={{ p: 4 }}>
        <Box sx={{ display: 'flex', alignItems: 'center', mb: 3 }}>
          <UserPlus size={32} />
          <Typography variant="h4" sx={{ ml: 2 }}>
            User Registration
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
            <Box sx={{ display: 'grid', gridTemplateColumns: { xs: '1fr', sm: 'repeat(2, 1fr)' }, gap: 3 }}>
              <TextField
                fullWidth
                required
                label="Employee ID"
                name="empId"
                value={formData.empId}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                required
                label="First Name"
                name="firstName"
                value={formData.firstName}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                label="Middle Name"
                name="middleName"
                value={formData.middleName}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                required
                label="Last Name"
                name="lastName"
                value={formData.lastName}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                required
                type="email"
                label="Email"
                name="email"
                value={formData.email}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                label="Mobile Number"
                name="mobileNumber"
                value={formData.mobileNumber}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                required
                label="Department"
                name="department"
                value={formData.department}
                onChange={handleChange}
              />

              <TextField
                fullWidth
                required
                select
                label="Role"
                name="role"
                value={formData.role}
                onChange={handleChange}
              >
                <MenuItem value="ADMIN">Admin</MenuItem>
                <MenuItem value="BRANCH_ADMIN">Branch Admin</MenuItem>
                <MenuItem value="MANAGER">Manager</MenuItem>
                <MenuItem value="USER">User</MenuItem>
              </TextField>

              <TextField
                fullWidth
                required
                select
                label="Company"
                value={selectedCompanyId}
                onChange={(e) => setSelectedCompanyId(e.target.value)}
              >
                <MenuItem value="">Select Company</MenuItem>
                {companies.map((company) => (
                  <MenuItem key={company.id} value={company.id}>
                    {company.name}
                  </MenuItem>
                ))}
              </TextField>

              <TextField
                fullWidth
                required
                select
                label="Branch"
                name="branchId"
                value={formData.branchId}
                onChange={handleChange}
                disabled={!selectedCompanyId}
              >
                <MenuItem value="">Select Branch</MenuItem>
                {branches.map((branch) => (
                  <MenuItem key={branch.id} value={branch.id}>
                    {branch.name} - {branch.location}
                  </MenuItem>
                ))}
              </TextField>
            </Box>

            <Alert severity="info">
              Default password will be set to: <strong>Welcome@123</strong>
            </Alert>

            <Button
              type="submit"
              variant="contained"
              size="large"
              disabled={loading}
              fullWidth
            >
              {loading ? 'Registering...' : 'Register User'}
            </Button>
          </Box>
        </form>
      </Paper>
    </Container>
  );
}
