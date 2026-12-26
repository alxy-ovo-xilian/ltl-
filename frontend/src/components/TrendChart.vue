<template>
  <div class="trend-chart">
    <div v-if="isEmpty" class="trend-chart__empty">
      <ElysiaEmpty text="近 7 天暂无新增活动和签到记录" hint="有新的活动和签到后，趋势图会自动更新" mood="neutral" compact />
    </div>
    <div v-show="!isEmpty" ref="chartEl" class="trend-chart__canvas"></div>
  </div>
</template>

<script setup>
import { ref, computed, watch, onMounted, onBeforeUnmount, nextTick } from 'vue'
import * as echarts from 'echarts'
import ElysiaEmpty from '@/components/ElysiaEmpty.vue'

const props = defineProps({
  data: { type: Array, default: () => [] }
})

const chartEl = ref(null)
let chart = null
let observer = null

const isEmpty = computed(() => {
  const rows = props.data || []
  if (!rows.length) return true
  return rows.every((r) => Number(r.activityCount || 0) === 0 && Number(r.checkinCount || 0) === 0)
})

function render() {
  if (isEmpty.value) {
    if (chart) { chart.dispose(); chart = null }
    return
  }
  if (!chartEl.value) return
  if (!chart) chart = echarts.init(chartEl.value)
  const rows = props.data || []
  chart.setOption({
    tooltip: { trigger: 'axis', axisPointer: { type: 'shadow' }, valueFormatter: (v) => `${v ?? 0} 次` },
    legend: {
      top: 0, right: 0, itemWidth: 10, itemHeight: 10, itemGap: 16,
      textStyle: { color: '#776881', fontSize: 12 }
    },
    grid: { left: 38, right: 10, top: 38, bottom: 24, containLabel: false },
    xAxis: {
      type: 'category',
      data: rows.map((r) => String(r.date || '').slice(5)),
      axisLine: { lineStyle: { color: '#e8dbe9' } },
      axisTick: { show: false },
      axisLabel: { color: '#95869f', fontSize: 11 }
    },
    yAxis: {
      type: 'value',
      name: '次数',
      nameTextStyle: { color: '#a092a9', fontSize: 11, padding: [0, 0, 0, 12] },
      minInterval: 1,
      splitLine: { lineStyle: { color: '#f2e9f3', type: 'dashed' } },
      axisLabel: { color: '#95869f', fontSize: 11 }
    },
    series: [
      {
        name: '新增活动', type: 'bar', barMaxWidth: 18,
        itemStyle: { color: '#d88eb8', borderRadius: [6, 6, 0, 0] },
        data: rows.map((r) => Number(r.activityCount || 0))
      },
      {
        name: '签到人次', type: 'bar', barMaxWidth: 18,
        itemStyle: { color: '#9a8bc7', borderRadius: [6, 6, 0, 0] },
        data: rows.map((r) => Number(r.checkinCount || 0))
      }
    ]
  })
  chart.resize()
}

function onResize() { if (chart) chart.resize() }

onMounted(async () => {
  await nextTick()
  render()
  window.addEventListener('resize', onResize)
  if (window.ResizeObserver && chartEl.value) {
    observer = new ResizeObserver(() => onResize())
    observer.observe(chartEl.value)
  }
})

watch(() => props.data, async () => { await nextTick(); render() }, { deep: true })

onBeforeUnmount(() => {
  window.removeEventListener('resize', onResize)
  if (observer) observer.disconnect()
  if (chart) chart.dispose()
})
</script>

<style scoped lang="scss">
.trend-chart { width: 100%; min-height: 260px; }
.trend-chart__canvas { width: 100%; height: 260px; }
.trend-chart__empty { display: flex; align-items: center; justify-content: center; min-height: 260px; }
</style>
