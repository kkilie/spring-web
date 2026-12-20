<script setup>
import { ref, computed, onMounted, onUnmounted } from 'vue'
import { searchStocks, fetchQuote, fetchDaily, fetchOverview } from '@/api/market'
import { SOURCE_LABELS, formatNumber, trendClass, trendSign } from '@/constants'
import DailyChart from '@/components/DailyChart.vue'

const REFRESH_SEC = 10 // 시세 자동 갱신 주기 (초)

// ===== 종목 검색 =====
const keyword = ref('')
const candidates = ref([]) // 검색 결과가 여러 개일 때 후보 목록
const searchError = ref('')
const searching = ref(false)

// ===== 선택 종목 시세 =====
const selected = ref(null) // { code, name, market }
const quote = ref(null)
const quoteError = ref('')
const flash = ref('') // 가격이 바뀌는 순간 깜빡임 효과 (up / down)
const daily = ref([])

// ===== 자동 갱신 상태 =====
const countdown = ref(REFRESH_SEC)
const paused = ref(false)
let ticker = null // 1초마다 도는 타이머
let inFlight = false // 이전 요청이 아직 안 끝났으면 중복 요청 방지

// ===== 시장 동향 =====
const overview = ref([])
const overviewError = ref('')

async function search() {
  const q = keyword.value.trim()
  candidates.value = []
  searchError.value = ''
  if (!q) {
    searchError.value = '종목명 또는 종목코드를 입력하세요.'
    return
  }
  searching.value = true
  try {
    const list = await searchStocks(q) // GET /api/market/stocks/search?q=...
    if (list.length === 0) {
      searchError.value = `'${q}' 검색 결과가 없습니다.`
      return
    }
    // 이름/코드가 정확히 일치하거나 결과가 1개면 바로 조회, 아니면 후보 선택
    const exact = list.find((s) => s.name === q || s.code === q)
    if (exact || list.length === 1) select(exact ?? list[0])
    else candidates.value = list
  } catch (e) {
    searchError.value = e.message
  } finally {
    searching.value = false
  }
}

async function select(stock) {
  candidates.value = []
  selected.value = stock
  keyword.value = stock.name
  quote.value = null
  daily.value = []
  paused.value = false

  await refreshQuote() // 1) 즉시 한 번 조회
  startTicker() //        2) 이후 10초마다 자동 갱신

  try {
    daily.value = await fetchDaily(stock.code) // 일봉은 하루 단위라 한 번만
  } catch {
    daily.value = []
  }
}

/** 현재가 조회: GET /api/market/stocks/{code}/quote */
async function refreshQuote() {
  if (!selected.value || inFlight) return
  inFlight = true
  const code = selected.value.code
  try {
    const q = await fetchQuote(code)
    if (selected.value?.code !== code) return // 그 사이 다른 종목을 골랐으면 무시
    if (quote.value && q.price !== quote.value.price) {
      flash.value = q.price > quote.value.price ? 'up' : 'down'
      setTimeout(() => (flash.value = ''), 800)
    }
    quote.value = q
    quoteError.value = ''
  } catch (e) {
    quoteError.value = e.message // 실패해도 타이머는 계속 → 다음 주기에 재시도
  } finally {
    inFlight = false
  }
}

// ----- 10초 자동 갱신 (1초 타이머로 카운트다운하다가 0이 되면 조회) -----
function startTicker() {
  stopTicker()
  countdown.value = REFRESH_SEC
  ticker = setInterval(() => {
    if (paused.value || document.hidden) return // 일시정지 or 탭이 안 보이면 쉼
    countdown.value -= 1
    if (countdown.value <= 0) {
      countdown.value = REFRESH_SEC
      refreshQuote()
    }
  }, 1000)
}

function stopTicker() {
  clearInterval(ticker)
  ticker = null
}

function togglePause() {
  paused.value = !paused.value
}

function refreshNow() {
  countdown.value = REFRESH_SEC
  refreshQuote()
}

// 다른 탭에 있다가 돌아오면 즉시 최신 시세로
function onVisibility() {
  if (!document.hidden && selected.value && !paused.value) refreshNow()
}

async function loadOverview() {
  overviewError.value = ''
  try {
    overview.value = await fetchOverview() // GET /api/market/overview
  } catch (e) {
    overviewError.value = e.message
  }
}

onMounted(() => {
  loadOverview()
  document.addEventListener('visibilitychange', onVisibility)
})

// 화면을 떠나면 타이머 정리 (안 하면 다른 페이지에서도 계속 호출됨)
onUnmounted(() => {
  stopTicker()
  document.removeEventListener('visibilitychange', onVisibility)
})

const updatedTime = computed(() => quote.value?.updatedAt?.slice(11, 19) ?? '')
const decimalsOf = (s) => (s.type === 'STOCK' ? 0 : 2)
</script>

<template>
  <!-- ① 종목 조회 -->
  <form class="card search" @submit.prevent="search">
    <label for="stock-keyword" class="search-label">종목 조회</label>
    <div class="search-row">
      <input
        id="stock-keyword"
        v-model="keyword"
        placeholder="종목명 또는 종목코드 (예: 삼성전자, 005930)"
        autocomplete="off"
      />
      <button type="submit" class="btn btn-primary" :disabled="searching">
        {{ searching ? '검색 중...' : '조회' }}
      </button>
    </div>

    <p v-if="searchError" class="search-error">{{ searchError }}</p>

    <div v-if="candidates.length" class="candidates">
      <p class="hint">여러 종목이 검색되었습니다. 선택하세요.</p>
      <button
        v-for="s in candidates"
        :key="s.code"
        type="button"
        class="btn btn-sm candidate"
        @click="select(s)"
      >
        {{ s.name }} <span class="code">{{ s.code }} · {{ s.market }}</span>
      </button>
    </div>
  </form>

  <!-- ② 선택 종목 시세 (10초 자동 갱신) -->
  <section v-if="selected" class="card quote">
    <div class="quote-head">
      <div>
        <h2>
          {{ selected.name }}
          <span class="code">{{ selected.code }} · {{ selected.market }}</span>
        </h2>
        <span v-if="quote" class="source">{{ SOURCE_LABELS[quote.source] ?? quote.source }}</span>
      </div>

      <div class="refresh">
        <span :class="['dot', { live: !paused }]" aria-hidden="true" />
        <span v-if="paused">자동 갱신 일시정지</span>
        <span v-else>{{ countdown }}초 후 갱신</span>
        <span v-if="updatedTime" class="muted">· 마지막 {{ updatedTime }}</span>
        <button type="button" class="btn btn-sm" @click="togglePause">
          {{ paused ? '재개' : '일시정지' }}
        </button>
        <button type="button" class="btn btn-sm" @click="refreshNow">지금 갱신</button>
      </div>
    </div>

    <div v-if="quoteError" class="error-box">{{ quoteError }}</div>

    <template v-if="quote">
      <div :class="['price-line', trendClass(quote.change)]">
        <strong :class="['price', flash && `flash-${flash}`]">{{ formatNumber(quote.price) }}</strong>
        <span class="unit">원</span>
        <span class="change">
          {{ trendSign(quote.change) }} {{ formatNumber(Math.abs(quote.change)) }}
          ({{ quote.changeRate > 0 ? '+' : '' }}{{ quote.changeRate.toFixed(2) }}%)
        </span>
      </div>

      <dl class="quote-grid">
        <div><dt>시가</dt><dd>{{ formatNumber(quote.open) }}</dd></div>
        <div><dt>고가</dt><dd class="up">{{ formatNumber(quote.high) }}</dd></div>
        <div><dt>저가</dt><dd class="down">{{ formatNumber(quote.low) }}</dd></div>
        <div><dt>전일 종가</dt><dd>{{ formatNumber(quote.prevClose) }}</dd></div>
        <div><dt>거래량</dt><dd>{{ formatNumber(quote.volume) }}</dd></div>
      </dl>
    </template>
    <p v-else-if="!quoteError" class="muted">시세를 불러오는 중...</p>

    <div v-if="daily.length" class="quote-chart">
      <h3>일봉 (최근 90일)</h3>
      <DailyChart :bars="daily" :height="260" />
    </div>
  </section>

  <!-- ③ 시장 동향 (일봉) -->
  <section class="overview">
    <div class="overview-head">
      <h2>시장 동향 <span class="muted">일봉 · 최근 90일</span></h2>
      <button type="button" class="btn btn-sm" @click="loadOverview">새로고침</button>
    </div>

    <div v-if="overviewError" class="error-box">{{ overviewError }}</div>

    <div class="overview-grid">
      <article v-for="s in overview" :key="s.key" class="card chart-card">
        <header>
          <div>
            <h3>{{ s.name }}</h3>
            <span class="source">{{ SOURCE_LABELS[s.source] ?? s.source }}</span>
          </div>
          <div v-if="!s.error" :class="['last', trendClass(s.change)]">
            <strong>{{ formatNumber(s.last, decimalsOf(s)) }}</strong>
            <span v-if="s.change !== null">
              {{ trendSign(s.change) }} {{ formatNumber(Math.abs(s.change), decimalsOf(s)) }}
              ({{ s.changeRate > 0 ? '+' : '' }}{{ s.changeRate?.toFixed(2) }}%)
            </span>
          </div>
        </header>
        <p v-if="s.error" class="chart-error">{{ s.error }}</p>
        <DailyChart v-else :bars="s.bars" :decimals="decimalsOf(s)" :height="200" />
      </article>
    </div>
  </section>
</template>

<style scoped>
.search { margin-bottom: 16px; }
.search-label { display: block; font-weight: 600; margin-bottom: 10px; }
.search-row { display: flex; gap: 8px; }
.search-row input { flex: 1; min-width: 0; font-size: 15px; padding: 10px 12px; }
.search-row .btn { padding: 10px 20px; }
.search-error { color: var(--danger); margin: 10px 0 0; }
.candidates { margin-top: 12px; display: flex; flex-wrap: wrap; gap: 6px; }
.candidates .hint { width: 100%; margin: 0 0 4px; color: var(--muted); font-size: 13px; }
.code { color: var(--muted); font-size: 12px; font-weight: 400; margin-left: 4px; }

.quote { margin-bottom: 24px; }
.quote-head { display: flex; flex-wrap: wrap; justify-content: space-between; gap: 12px; align-items: flex-start; }
.quote-head h2 { margin: 0 0 4px; font-size: 18px; }
.source {
  display: inline-block; font-size: 11px; padding: 1px 6px; border-radius: 4px;
  background: #f3f4f6; color: var(--muted);
}
.refresh { display: flex; flex-wrap: wrap; align-items: center; gap: 8px; font-size: 13px; }
.dot { width: 8px; height: 8px; border-radius: 50%; background: #9ca3af; }
.dot.live { background: #16a34a; animation: pulse 1.6s infinite; }
@keyframes pulse { 50% { opacity: 0.35; } }
.muted { color: var(--muted); font-weight: 400; }

.price-line { display: flex; flex-wrap: wrap; align-items: baseline; gap: 6px 10px; margin: 18px 0 14px; }
.price { font-size: 34px; font-variant-numeric: tabular-nums; border-radius: 6px; padding: 0 4px; transition: background 0.3s; }
.unit { font-size: 16px; }
.change { font-size: 16px; font-weight: 600; }
.flash-up { background: #fde2e4; }
.flash-down { background: #dce7fb; }

.quote-grid {
  display: grid; grid-template-columns: repeat(auto-fit, minmax(110px, 1fr)); gap: 10px;
  margin: 0; padding: 12px 0; border-top: 1px solid var(--border); border-bottom: 1px solid var(--border);
}
.quote-grid div { display: flex; flex-direction: column; gap: 2px; }
.quote-grid dt { font-size: 12px; color: var(--muted); }
.quote-grid dd { margin: 0; font-weight: 600; font-variant-numeric: tabular-nums; }

.quote-chart { margin-top: 16px; }
.quote-chart h3 { font-size: 14px; margin: 0 0 8px; }

.overview-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 12px; }
.overview-head h2 { font-size: 16px; margin: 0; }
.overview-head h2 .muted { font-size: 13px; margin-left: 6px; }
.overview-grid { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(100%, 340px), 1fr)); gap: 16px; }
.chart-card { min-width: 0; }
.chart-card header { display: flex; justify-content: space-between; align-items: flex-start; gap: 8px; margin-bottom: 8px; }
.chart-card h3 { margin: 0 0 4px; font-size: 15px; }
.last { display: flex; flex-direction: column; align-items: flex-end; font-size: 12px; font-weight: 600; }
.last strong { font-size: 18px; color: var(--text); font-variant-numeric: tabular-nums; }
.chart-error { color: var(--danger); font-size: 13px; }

/* 한국 증시 관례: 상승 빨강, 하락 파랑 */
.up, .up .change { color: #d6293e; }
.down, .down .change { color: #1f63d6; }
.flat { color: var(--muted); }
.price-line .price { color: inherit; }

@media (max-width: 560px) {
  .price { font-size: 28px; }
}
</style>
