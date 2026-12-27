import { http, HttpResponse } from 'msw';
import { annualCurrentTerms, annualListPrice } from '@/test/fixtures/annualUpfrontConfiguration';

const API = 'http://localhost:8080';
const ANNUAL_UPFRONT_SETTINGS = `${API}/billing-configuration/ANNUAL_UPFRONT/programs/:programId/terms/:termId`;

export const annualUpfrontConfigurationHandlers = [
  http.get(`${API}/discount-definitions`, () => HttpResponse.json([])),
  http.get(`${ANNUAL_UPFRONT_SETTINGS}/versions`, () => HttpResponse.json([])),
  http.get(`${ANNUAL_UPFRONT_SETTINGS}/list-price`, () => HttpResponse.json(annualListPrice())),
  http.get(`${API}/billing-configuration/ANNUAL_UPFRONT/current-terms`, () => HttpResponse.json(annualCurrentTerms())),
];
