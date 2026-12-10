import request from './request'

export const generateLogs = (params) => request.post('/simulator/logs', null, { params })

export const simulateIncident = (serverId) =>
  request.post('/simulator/incident', null, { params: { serverId } })

export const resetDemoData = () => request.post('/simulator/reset')
