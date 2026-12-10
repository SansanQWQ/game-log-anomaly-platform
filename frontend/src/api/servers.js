import request from './request'

export const listServers = (params) => request.get('/servers', { params })

export const getServer = (id) => request.get(`/servers/${id}`)

export const createServer = (data) => request.post('/servers', data)

export const updateServer = (id, data) => request.put(`/servers/${id}`, data)

export const deleteServer = (id) => request.delete(`/servers/${id}`)

export const updateServerStatus = (id, status) =>
  request.patch(`/servers/${id}/status`, null, { params: { status } })
