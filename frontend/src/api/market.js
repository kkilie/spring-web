import { request } from './http'

const BASE = '/api/market'

// 종목명 또는 코드로 검색 → [{ code, name, market }]
export const searchStocks = (q) => request('GET', `${BASE}/stocks/search`, { params: { q } })

// 현재가 → { price, change, changeRate, open, high, low, volume, prevClose, source, updatedAt }
export const fetchQuote = (code) => request('GET', `${BASE}/stocks/${code}/quote`)

// 종목 일봉 → [{ date, open, high, low, close, volume }]
export const fetchDaily = (code, days = 90) =>
  request('GET', `${BASE}/stocks/${code}/daily`, { params: { days } })

// 시장 동향 (코스피, 코스닥, 원/달러, 원/엔, HLB) → [{ key, name, type, unit, source, bars, last, change, changeRate, error }]
export const fetchOverview = (days = 90) => request('GET', `${BASE}/overview`, { params: { days } })
