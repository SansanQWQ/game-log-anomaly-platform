import request from './request'

export const listRules = (params) => request.get('/rules', { params })

export const createRule = (data) => request.post('/rules', data)

export const updateRule = (id, data) => request.put(`/rules/${id}`, data)

export const deleteRule = (id) => request.delete(`/rules/${id}`)
