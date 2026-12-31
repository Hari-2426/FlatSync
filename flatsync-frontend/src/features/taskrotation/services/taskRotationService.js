import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const taskRotationService = {
  async list({ signal } = {}) {
    return unwrap(await apiRequest('/task-schedules', { signal }));
  },
  async getById(scheduleId, { signal } = {}) {
    return unwrap(await apiRequest(`/task-schedules/${scheduleId}`, { signal }));
  },
  async create(payload) {
    return unwrap(await apiRequest('/task-schedules', { method: 'POST', body: payload }));
  },
  async update(scheduleId, payload) {
    return unwrap(await apiRequest(`/task-schedules/${scheduleId}`, { method: 'PUT', body: payload }));
  },
  async pause(scheduleId) {
    return unwrap(await apiRequest(`/task-schedules/${scheduleId}/pause`, { method: 'POST' }));
  },
  async resume(scheduleId) {
    return unwrap(await apiRequest(`/task-schedules/${scheduleId}/resume`, { method: 'POST' }));
  },
  async end(scheduleId) {
    return unwrap(await apiRequest(`/task-schedules/${scheduleId}/end`, { method: 'POST' }));
  },
  async preview(scheduleId, count = 4, { signal } = {}) {
    return unwrap(await apiRequest(`/task-schedules/${scheduleId}/preview?count=${count}`, { signal }));
  },
};
