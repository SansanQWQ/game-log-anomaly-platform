import request from './request'

export const queryLogs = (params) => request.get('/logs', { params })

export const getLog = (id) => request.get(`/logs/${id}`)

export const ingestLog = (data) => request.post('/logs', data)

export const ingestLogBatch = (logs) => request.post('/logs/batch', { logs })

export const deleteLog = (id) => request.delete(`/logs/${id}`)
