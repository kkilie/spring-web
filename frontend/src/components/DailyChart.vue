<script setup>
// 일봉 차트 (TradingView lightweight-charts v5)
// - open 값이 있으면 캔들(봉) 차트, 없으면(환율) 라인 차트
// - 마우스를 올리면 상단에 그 날짜의 값 표시
import { ref, computed, watch, onMounted, onBeforeUnmount } from 'vue'
import { createChart, CandlestickSeries, LineSeries, CrosshairMode } from 'lightweight-charts'
import { formatNumber } from '@/constants'

const props = defineProps({
  bars: { type: Array, required: true }, // [{ date, open, high, low, close }]
  decimals: { type: Number, default: 0 },
  height: { type: Number, default: 220 },
})

const UP = '#d6293e' // 상승 (빨강)
const DOWN = '#1f63d6' // 하락 (파랑)
const LINE = '#4f46e5'

const el = ref(null)
const hovered = ref(null) // 마우스가 가리키는 봉 (없으면 마지막 봉)
let chart = null
let series = null

const isCandle = computed(() => props.bars.some((b) => b.open !== null && b.open !== undefined))
const shown = computed(() => hovered.value ?? props.bars.at(-1) ?? null)
const fmt = (v) => formatNumber(v, props.decimals)

function toData(bars) {
  return isCandle.value
    ? bars.map((b) => ({ time: b.date, open: b.open, high: b.high, low: b.low, close: b.close }))
    : bars.map((b) => ({ time: b.date, value: b.close }))
}

function build() {
  chart = createChart(el.value, {
    autoSize: true, // 부모 크기에 맞춰 자동 리사이즈
    layout: { background: { color: 'transparent' }, textColor: '#6b7280', fontSize: 11 },
    grid: { vertLines: { visible: false }, horzLines: { color: '#eef0f3' } },
    rightPriceScale: { borderVisible: false },
    timeScale: { borderVisible: false },
    crosshair: { mode: CrosshairMode.Normal },
    localization: { locale: 'ko-KR', priceFormatter: fmt },
  })

  series = isCandle.value
    ? chart.addSeries(CandlestickSeries, {
        upColor: UP, downColor: DOWN, wickUpColor: UP, wickDownColor: DOWN, borderVisible: false,
      })
    : chart.addSeries(LineSeries, { color: LINE, lineWidth: 2, priceLineVisible: false })

  series.setData(toData(props.bars))
  chart.timeScale().fitContent()

  chart.subscribeCrosshairMove((param) => {
    if (!param.time) {
      hovered.value = null
      return
    }
    hovered.value = props.bars.find((b) => b.date === param.time) ?? null
  })
}

onMounted(build)
onBeforeUnmount(() => chart?.remove())

// 데이터가 바뀌면 차트 다시 그리기 (캔들/라인 종류가 바뀔 수 있어 새로 생성)
watch(
  () => props.bars,
  () => {
    chart?.remove()
    hovered.value = null
    build()
  },
)
</script>

<template>
  <div class="daily-chart">
    <div v-if="shown" class="readout">
      <span class="date">{{ shown.date }}</span>
      <template v-if="isCandle">
        <span>시 <b>{{ fmt(shown.open) }}</b></span>
        <span>고 <b>{{ fmt(shown.high) }}</b></span>
        <span>저 <b>{{ fmt(shown.low) }}</b></span>
        <span>종 <b>{{ fmt(shown.close) }}</b></span>
      </template>
      <span v-else>종가 <b>{{ fmt(shown.close) }}</b></span>
    </div>
    <div ref="el" class="canvas" :style="{ height: `${height}px` }" />
  </div>
</template>

<style scoped>
.readout {
  display: flex;
  flex-wrap: wrap;
  gap: 4px 12px;
  font-size: 12px;
  color: var(--muted);
  margin-bottom: 6px;
  min-height: 18px;
}
.readout b { color: var(--text); font-weight: 600; font-variant-numeric: tabular-nums; }
.readout .date { color: var(--text); }
.canvas { width: 100%; }
</style>
