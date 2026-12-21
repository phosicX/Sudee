import request from './request'

export const districtsApi = {
  list: () => request.get('/districts'),
}
