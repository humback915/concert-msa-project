export interface ApiResponse<T> {
  data?: T;
  error?: {
    errorCode: string;
    errorMessage: string;
  };
}
