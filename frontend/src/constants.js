// 서버 enum 값 ↔ 화면 표시용 한글 라벨
export const ROLE_LABELS = { ADMIN: '관리자', MANAGER: '매니저', USER: '일반' }
export const STATUS_LABELS = { ACTIVE: '정상', SUSPENDED: '정지', WITHDRAWN: '탈퇴' }

export const formatDate = (iso) => (iso ? iso.slice(0, 16).replace('T', ' ') : '-')

// ===== 증권 =====
export const SOURCE_LABELS = {
  MOCK: '모의 데이터',
  KIWOOM: '키움증권',
  FRANKFURTER: 'ECB 기준환율',
}

/** 숫자 표시: 주식은 정수, 지수·환율은 소수 둘째 자리 */
export const formatNumber = (v, decimals = 0) =>
  v === null || v === undefined
    ? '-'
    : Number(v).toLocaleString('ko-KR', { minimumFractionDigits: decimals, maximumFractionDigits: decimals })

/** 등락 방향 → CSS 클래스 (한국 관례: 상승 빨강, 하락 파랑) */
export const trendClass = (change) => (change > 0 ? 'up' : change < 0 ? 'down' : 'flat')

/** 등락 기호 (색만으로 구분하지 않도록 기호도 함께 표시) */
export const trendSign = (change) => (change > 0 ? '▲' : change < 0 ? '▼' : '-')
