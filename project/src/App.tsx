import { BrowserRouter as Router, Routes, Route, Navigate } from 'react-router-dom';
import { ThemeProvider, createTheme } from '@mui/material/styles';
import CssBaseline from '@mui/material/CssBaseline';
import { AuthProvider } from './context/AuthContext';
import ProtectedRoute from './components/ProtectedRoute';
import Layout from './components/Layout';
import LoginPage from './pages/LoginPage';
import DashboardPage from './pages/DashboardPage';
import UploadPage from './pages/UploadPage';
import ModifyPage from './pages/ModifyPage';
import AnalyticsPage from './pages/AnalyticsPage';
import StabilityReportPage from './pages/StabilityReportPage';
import UserRegistrationPage from './pages/UserRegistrationPage';
import CompanyRegistrationPage from './pages/CompanyRegistrationPage';
import BranchRegistrationPage from './pages/BranchRegistrationPage';
import PasswordUpdatePage from './pages/PasswordUpdatePage';
import ReportsDisplayPage from './pages/ReportsDisplayPage';
import ChangeHistoryPage from './pages/ChangeHistoryPage';
import TestTrendsPage from './pages/TestTrendsPage';

const theme = createTheme({
  palette: {
    primary: {
      main: '#1976d2',
    },
    secondary: {
      main: '#dc004e',
    },
  },
});

function App() {
  return (
    <ThemeProvider theme={theme}>
      <CssBaseline />
      <AuthProvider>
        <Router>
          <Routes>
            <Route path="/login" element={<LoginPage />} />
            <Route
              path="/"
              element={
                <ProtectedRoute>
                  <Layout>
                    <DashboardPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/upload"
              element={
                <ProtectedRoute>
                  <Layout>
                    <UploadPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/modify"
              element={
                <ProtectedRoute>
                  <Layout>
                    <ModifyPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/analytics"
              element={
                <ProtectedRoute>
                  <Layout>
                    <AnalyticsPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/stability-report"
              element={
                <ProtectedRoute>
                  <Layout>
                    <StabilityReportPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/user-registration"
              element={
                <ProtectedRoute>
                  <Layout>
                    <UserRegistrationPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/company-registration"
              element={
                <ProtectedRoute>
                  <Layout>
                    <CompanyRegistrationPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/branch-registration"
              element={
                <ProtectedRoute>
                  <Layout>
                    <BranchRegistrationPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/password-update"
              element={
                <ProtectedRoute>
                  <Layout>
                    <PasswordUpdatePage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/reports-display"
              element={
                <ProtectedRoute>
                  <Layout>
                    <ReportsDisplayPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/change-history"
              element={
                <ProtectedRoute>
                  <Layout>
                    <ChangeHistoryPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route
              path="/test-trends"
              element={
                <ProtectedRoute>
                  <Layout>
                    <TestTrendsPage />
                  </Layout>
                </ProtectedRoute>
              }
            />
            <Route path="*" element={<Navigate to="/" replace />} />
          </Routes>
        </Router>
      </AuthProvider>
    </ThemeProvider>
  );
}

export default App;
