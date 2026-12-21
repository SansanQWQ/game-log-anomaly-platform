import request from './request'

export const listUsers = () => request.get('/users')

export const updateUserRole = (id, role) =>
  request.patch(`/users/${id}/role`, { role })
