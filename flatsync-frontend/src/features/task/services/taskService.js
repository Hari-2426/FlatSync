import { apiRequest } from '../../../services/apiClient';

const unwrap = (r) => (r && Object.prototype.hasOwnProperty.call(r, 'success') ? (r.data ?? null) : (r?.data ?? r));

export const taskService = {
  async list(params = {}, { signal } = {}) {
    const qs = new URLSearchParams();
    Object.entries(params).forEach(([k, v]) => {
      if (v !== undefined && v !== null && v !== '') {
        qs.set(k, String(v));
      }
    });
    return unwrap(await apiRequest(`/tasks?${qs.toString()}`, { signal }));
  },
  async getSummary({ signal } = {}) {
    return unwrap(await apiRequest('/tasks/summary', { signal }));
  },
  async getCategories({ signal } = {}) {
    return unwrap(await apiRequest('/tasks/categories', { signal }));
  },
  async getSuggestions({ signal } = {}) {
    return unwrap(await apiRequest('/tasks/suggestions', { signal }));
  },
  async getCalendar({ from, to, assigneeUserId, category, mineOnly = false }, { signal } = {}) {
    const qs = new URLSearchParams({ from, to, mineOnly: String(Boolean(mineOnly)) });
    if (assigneeUserId) qs.set('assigneeUserId', assigneeUserId);
    if (category) qs.set('category', category);
    return unwrap(await apiRequest(`/tasks/calendar?${qs.toString()}`, { signal }));
  },
  async getDetails(taskId, { signal } = {}) {
    return unwrap(await apiRequest(`/tasks/${taskId}`, { signal }));
  },
  async create(payload) {
    return unwrap(await apiRequest('/tasks', { method: 'POST', body: payload }));
  },
  async update(taskId, payload) {
    return unwrap(await apiRequest(`/tasks/${taskId}`, { method: 'PUT', body: payload }));
  },
  async remove(taskId, scope = 'THIS_OCCURRENCE') {
    return unwrap(await apiRequest(`/tasks/${taskId}?scope=${encodeURIComponent(scope)}`, { method: 'DELETE' }));
  },
  async claim(taskId) {
    return unwrap(await apiRequest(`/tasks/${taskId}/claim`, { method: 'POST' }));
  },
  async assign(taskId, assigneeUserId = null) {
    return unwrap(await apiRequest(`/tasks/${taskId}/assign`, {
      method: 'POST',
      body: { assigneeUserId },
    }));
  },
  async start(taskId) {
    return unwrap(await apiRequest(`/tasks/${taskId}/start`, { method: 'POST' }));
  },
  async complete(taskId, completionNote = null) {
    return unwrap(await apiRequest(`/tasks/${taskId}/complete`, {
      method: 'POST',
      body: completionNote ? { completionNote } : {},
    }));
  },
  async reopen(taskId) {
    return unwrap(await apiRequest(`/tasks/${taskId}/reopen`, { method: 'POST' }));
  },
  async getActivities(taskId, limit = 20, { signal } = {}) {
    return unwrap(await apiRequest(`/tasks/${taskId}/activities?limit=${limit}`, { signal }));
  },
};
