// src/environments/environment.ts  (development)
export const environment = {
  production: false,
  apiUrl:     'http://localhost:8080'    // API Gateway
};

// ─────────────────────────────────────────────────────────────
// src/environments/environment.prod.ts
export const environmentProd = {
  production: true,
  apiUrl:     'https://api.cinemax.com'  // replace with your domain
};
