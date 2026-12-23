<template>
  <div ref="chartRef" class="usage-chart" />
</template>

<script setup lang="ts">
import { ref, onMounted, onUnmounted, watch } from 'vue'
import * as echarts from 'echarts'
import type { UsageStatsDto } from '@/types'

const props = defineProps<{
  data: UsageStatsDto[]
  viewType: 'calls' | 'tokens' | 'cost'
}>()

const chartRef = ref<HTMLDivElement>()
let chart: echarts.ECharts | null = null

function renderChart() {
  if (!chartRef.value || !chart) return
  const sorted = [...props.data].sort((a, b) => a.date.localeCompare(b.date))
  const dates = sorted.map(d => d.date)

  let series: echarts.SeriesOption[] = []
  let yAxisName = ''

  if (props.viewType === 'calls') {
    yAxisName = '调用量'
    series = [{
      name: '调用量',
      type: 'line',
      data: sorted.map(d => d.totalCalls),
      smooth: true,
      itemStyle: { color: '#409eff' }
    }]
  } else if (props.viewType === 'tokens') {
    yAxisName = 'Token数'
    series = [
      {
        name: '输入Token',
        type: 'line',
        data: sorted.map(d => d.totalInputTokens),
        smooth: true,
        itemStyle: { color: '#67c23a' }
      },
      {
        name: '输出Token',
        type: 'line',
        data: sorted.map(d => d.totalOutputTokens),
        smooth: true,
        itemStyle: { color: '#e6a23c' }
      }
    ]
  } else {
    yAxisName = '成本(¥)'
    series = [{
      name: '成本',
      type: 'line',
      data: sorted.map(d => d.totalCost),
      smooth: true,
      itemStyle: { color: '#f56c6c' }
    }]
  }

  chart.setOption({
    tooltip: { trigger: 'axis' },
    legend: { data: series.map(s => s.name) },
    grid: { left: '3%', right: '4%', bottom: '3%', containLabel: true },
    xAxis: { type: 'category', data: dates, boundaryGap: false },
    yAxis: { type: 'value', name: yAxisName },
    series
  })
}

function handleResize() {
  chart?.resize()
}

onMounted(() => {
  if (chartRef.value) {
    chart = echarts.init(chartRef.value)
    renderChart()
    window.addEventListener('resize', handleResize)
  }
})

onUnmounted(() => {
  window.removeEventListener('resize', handleResize)
  chart?.dispose()
})

watch(() => [props.data, props.viewType], renderChart, { deep: true })
</script>

<style scoped>
.usage-chart {
  width: 100%;
  height: 350px;
}
</style>