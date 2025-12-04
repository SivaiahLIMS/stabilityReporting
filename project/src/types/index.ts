export interface User {
  id: number;
  username: string;
  email: string;
  role: 'ADMIN' | 'BRANCH_ADMIN' | 'MANAGER' | 'USER';
  branchId: number;
  branchName: string;
  companyId: number;
  companyName: string;
}

export interface AuthResponse {
  token: string;
  type: string;
  id: number;
  username: string;
  email: string;
  role: string;
  branchId: number;
  branchName: string;
  companyId: number;
  companyName: string;
}

export interface Company {
  id: number;
  name: string;
  code: string;
  address: string;
  contactEmail: string;
  contactPhone: string;
  active: boolean;
}

export interface Branch {
  id: number;
  name: string;
  code: string;
  location: string;
  contactEmail: string;
  contactPhone: string;
  active: boolean;
}

export interface Report {
  id: number;
  productName: string;
  productCode: string;
  arNo: string;
  batchNo: string;
  batchSize: string;
  mfgDate: string;
  expDate: string;
  specification: string;
  storageCondition: string;
  sampleQty: string;
  receivedDate: string;
  analysisStartDate: string;
  analysisEndDate: string;
  schedulePeriod?: string;
  packingType?: string;
  packSize?: string;
  pdfFileName: string;
  hdpeCapDepth?: string;
  ldpeNozzleDetails?: string;
  ldpeBottleDetails?: string;
  testResults: TestResult[];
}

export interface ReportPreview {
  tempFileId: string;
  pdfFileName: string;
  pdfFilePath: string;
  productName: string;
  productCode: string;
  arNo: string;
  batchNo: string;
  batchSize: string;
  mfgDate: string;
  expDate: string;
  specification: string;
  storageCondition: string;
  sampleQty: string;
  receivedDate: string;
  analysisStartDate: string;
  analysisEndDate: string;
  protocolId: string;
  stpNo: string;
  schedulePeriod: string;
  packingType: string;
  packSize: string;
  remarks: string;
  checkedBy: string;
  approvedBy: string;
  checkDate: string;
  approvalDate: string;
  hdpeCapDepth?: string;
  ldpeNozzleDetails?: string;
  ldpeBottleDetails?: string;
  testResults: TestResult[];
}

export interface ReportSubmit {
  tempFileId: string;
  branchId: number;
  pdfFileName: string;
  pdfFilePath: string;
  productName: string;
  productCode: string;
  arNo: string;
  batchNo: string;
  batchSize: string;
  mfgDate: string;
  expDate: string;
  specification: string;
  storageCondition: string;
  sampleQty: string;
  receivedDate: string;
  analysisStartDate: string;
  analysisEndDate: string;
  protocolId: string;
  stpNo: string;
  schedulePeriod: string;
  packingType: string;
  packSize: string;
  remarks: string;
  checkedBy: string;
  approvedBy: string;
  checkDate: string;
  approvalDate: string;
  hdpeCapDepth?: string;
  ldpeNozzleDetails?: string;
  ldpeBottleDetails?: string;
  testResults: TestResult[];
}

export interface TestResult {
  id: number;
  sno: string;
  test: string;
  result: string;
  specification: string;
  objection: string;
}

export interface UpdateFieldRequest {
  productName: string;
  fieldType: 'SPECIFICATION' | 'STORAGE_CONDITION' | 'TEST_RESULT';
  fieldName?: string;
  newValue: string;
  testResultId?: number;
  remarks?: string;
  evidenceDocumentName?: string;
  evidenceDocumentPath?: string;
}

export interface ChangeHistory {
  id: number;
  entityType: string;
  entityId: number;
  fieldName: string;
  oldValue: string;
  newValue: string;
  action: string;
  modifiedBy: string;
  modifiedAt: string;
  remarks?: string;
  evidenceDocumentName?: string;
  evidenceDocumentPath?: string;
  productName?: string;
  batchNo?: string;
}

export interface ComparisonResponse {
  productName: string;
  testNames: string[];
  batches: BatchData[];
}

export interface BatchData {
  batchNumber: string;
  mfgDate: string;
  expDate: string;
  storageCondition: string;
  testResults: Record<string, TestValue>;
}

export interface TestValue {
  result: string;
  numericValue: number | null;
  specification: string;
}

export interface PredictionResponse {
  productName: string;
  storageCondition: string;
  predictions: TestPrediction[];
}

export interface TestPrediction {
  testName: string;
  historicalData: DataPoint[];
  predictedData: DataPoint[];
  trendDirection: string;
  confidence: number;
}

export interface DataPoint {
  batchNumber: string;
  date: string;
  value: number;
  isPredicted: boolean;
}
