import request from './request'

export const queryAnomalies = (params) => request.get('/anomalies', { params })

export const getAnomalyStats = () => request.get('/anomalies/stats')

export const getAnomaly = (id) => request.get(`/anomalies/${id}`)

export const handleAnomaly = (id, status) =>
  request.patch(`/anomalies/${id}/handle`, { status })

export const detectAnomalies = () => request.post('/anomalies/detect')
