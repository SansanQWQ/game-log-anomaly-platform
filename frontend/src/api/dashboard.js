import request from './request'

export const getSummary = () => request.get('/dashboard/summary')

export const getTrend = (hours = 24) => request.get('/dashboard/trend', { params: { hours } })

export const getLevelDistribution = (hours = 24) =>
  request.get('/dashboard/level-distribution', { params: { hours } })

export const getTopServers = (hours = 24, limit = 6) =>
  request.get('/dashboard/top-servers', { params: { hours, limit } })

export const getRecentAnomalies = (limit = 6) =>
  request.get('/dashboard/recent-anomalies', { params: { limit } })
