import axios from 'axios';
import { AuthResponse, Company, Branch, Report, ReportPreview, ReportSubmit, UpdateFieldRequest, ChangeHistory, ComparisonResponse, PredictionResponse } from '../types';

const API_BASE_URL = 'http://localhost:8080/api';

const api = axios.create({
  baseURL: API_BASE_URL,
  headers: {
    'Content-Type': 'application/json',
  },
});

api.interceptors.request.use(
  (config) => {
    const token = localStorage.getItem('token');
    if (token) {
      config.headers.Authorization = `Bearer ${token}`;
    }
    return config;
  },
  (error) => {
    return Promise.reject(error);
  }
);

export const authService = {
  login: async (username: string, password: string): Promise<AuthResponse> => {
    const response = await api.post('/auth/login', { username, password });
    return response.data;
  },
};

export const companyService = {
  getAllCompanies: async (): Promise<Company[]> => {
    const response = await api.get('/companies');
    return response.data;
  },

  getBranchesByCompany: async (companyId: number): Promise<Branch[]> => {
    const response = await api.get(`/companies/${companyId}/branches`);
    return response.data;
  },
};

export const reportService = {
  uploadForPreview: async (file: File): Promise<ReportPreview> => {
    const formData = new FormData();
    formData.append('file', file);

    const response = await api.post('/reports/preview', formData, {
      headers: {
        'Content-Type': 'multipart/form-data',
      },
    });
    return response.data;
  },

  submitReport: async (reportData: ReportSubmit): Promise<Report> => {
    const response = await api.post('/reports/submit', reportData);
    return response.data;
  },

  getReports: async (): Promise<Report[]> => {
    const response = await api.get('/reports');
    return response.data;
  },

  getReportById: async (id: number): Promise<Report> => {
    const response = await api.get(`/reports/${id}`);
    return response.data;
  },

  getProductNames: async (): Promise<string[]> => {
    const response = await api.get('/reports/product-names');
    return response.data;
  },

  updateField: async (request: UpdateFieldRequest): Promise<Report> => {
    const response = await api.put('/reports/update-field', request);
    return response.data;
  },

  getChangeHistory: async (entityType: string, entityId: number): Promise<ChangeHistory[]> => {
    const response = await api.get(`/reports/history/${entityType}/${entityId}`);
    return response.data;
  },

  getBatchNumbersByProduct: async (productName: string): Promise<string[]> => {
    const response = await api.get('/reports/analytics/batch-numbers', {
      params: { productName },
    });
    return response.data;
  },

  getStorageConditionsByProduct: async (productName: string): Promise<string[]> => {
    const response = await api.get('/reports/analytics/storage-conditions', {
      params: { productName },
    });
    return response.data;
  },

  compareReports: async (
    productName: string,
    batchNumbers?: string[],
    storageCondition?: string,
    invert?: boolean
  ): Promise<ComparisonResponse> => {
    const response = await api.get('/reports/analytics/compare', {
      params: {
        productName,
        batchNumbers,
        storageCondition,
        invert: invert || false,
      },
    });
    return response.data;
  },

  getPrediction: async (productName: string, storageCondition?: string): Promise<PredictionResponse> => {
    const response = await api.get('/reports/analytics/prediction', {
      params: {
        productName,
        storageCondition,
      },
    });
    return response.data;
  },
};

export default api;
