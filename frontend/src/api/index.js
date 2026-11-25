import request from './request'

/** 认证与个人中心 */
export const login = (data) => request.post('/auth/login', data)
export const logout = () => request.post('/auth/logout')
export const getProfile = () => request.get('/auth/profile')
export const getMenus = () => request.get('/auth/menus')
export const updateProfile = (data) => request.put('/auth/profile', data)
export const changePassword = (data) => request.put('/auth/password', data)

/** 文件与字典 */
export const uploadFile = (file, bizType = 'common') => {
  const fd = new FormData()
  fd.append('file', file)
  fd.append('bizType', bizType)
  return request.post('/file/upload', fd, { headers: { 'Content-Type': 'multipart/form-data' } })
}
export const getDict = (type) => request.get('/dict/' + type)
export const noticeList = () => request.get('/notice/list')

/** 门户公共数据（无需登录） */
export const publicHome = () => request.get('/public/home')
export const publicPackages = (params) => request.get('/public/packages', { params })
export const publicPackageOptions = () => request.get('/public/package-options')
export const publicPhotographers = (params) => request.get('/public/photographers', { params })
export const publicNotices = () => request.get('/public/notices')
export const publicFreeSlots = (params) => request.get('/public/slots/free', { params })

/** 套餐 */
export const pagePackage = (params) => request.get('/package/page', { params })
export const getPackage = (id) => request.get('/package/' + id)
export const savePackage = (data) => request.post('/package', data)
export const updatePackage = (id, data) => request.put('/package/' + id, data)
export const togglePackage = (id, status) => request.put(`/package/${id}/status?status=${status}`)

/** 摄影师 */
export const pagePhotographer = (params) => request.get('/photographer/page', { params })
export const getPhotographer = (id) => request.get('/photographer/' + id)
export const myPhotographer = () => request.get('/photographer/mine')
export const savePhotographer = (data) => request.post('/photographer', data)
export const updatePhotographer = (id, data) => request.put('/photographer/' + id, data)

/** 档期 */
export const pageSlot = (params) => request.get('/slot/page', { params })
export const mySlots = (params) => request.get('/slot/mine', { params })
export const slotCalendar = (params) => request.get('/slot/calendar', { params })
export const freeSlots = (params) => request.get('/slot/free', { params })
export const batchSlot = (data) => request.post('/slot/batch', data)
export const setSlotStatus = (id, status) => request.put(`/slot/${id}/status?status=${status}`)

/** 订单 */
export const pageOrder = (params) => request.get('/order/page', { params })
export const myOrders = (params) => request.get('/order/my', { params })
export const getOrder = (id) => request.get('/order/' + id)
export const orderProgress = (id) => request.get(`/order/${id}/progress`)
export const createOrder = (data) => request.post('/order', data)
export const cancelOrder = (id, data) => request.put(`/order/${id}/cancel`, data)
export const uploadOriginals = (id, photos) => request.post(`/order/${id}/originals`, { photos })
export const orderOriginals = (id) => request.get(`/order/${id}/originals`)

/** 选片 */
export const pageSelection = (params) => request.get('/selection/page', { params })
export const selectionByOrder = (orderId) => request.get(`/selection/order/${orderId}`)
export const submitSelection = (data) => request.post('/selection', data)
export const auditSelection = (id, data) => request.put(`/selection/${id}/audit`, data)

/** 修片 */
export const pageRetouch = (params) => request.get('/retouch/page', { params })
export const myTasks = () => request.get('/retouch/mine')
export const claimTask = (id) => request.post(`/retouch/${id}/claim`)
export const assignTask = (id, retoucherId) => request.put(`/retouch/${id}/assign`, { retoucherId })
export const uploadRetouch = (id, photos, finalPhotos) =>
  request.put(`/retouch/${id}/upload`, { photos, finalPhotos })
export const confirmRetouch = (id, data) => request.put(`/retouch/${id}/confirm`, data)

/** 结算 */
export const pageSettlement = (params) => request.get('/settlement/page', { params })
export const settlementSummary = (month) => request.get('/settlement/summary', { params: { month } })
export const generateSettlement = (month) => request.post('/settlement/generate', { month })
export const settleOne = (id) => request.put(`/settlement/${id}/settle`)

/** 统计 */
export const statDashboard = () => request.get('/stat/dashboard')
export const statOverview = () => request.get('/stat/overview')
export const statHome = () => request.get('/stat/home')

/** 系统管理 */
export const pageUser = (params) => request.get('/system/user/list', { params })
export const saveUser = (data) => request.post('/system/user', data)
export const updateUser = (id, data) => request.put(`/system/user/${id}`, data)
export const toggleUser = (id, status) => request.put(`/system/user/${id}/status?status=${status}`)
export const removeUser = (id) => request.delete(`/system/user/${id}`)

export const listRole = () => request.get('/system/role/list')
export const saveRole = (data) => request.post('/system/role', data)
export const updateRole = (id, data) => request.put(`/system/role/${id}`, data)
export const removeRole = (id) => request.delete(`/system/role/${id}`)
export const assignMenus = (id, menuIds) => request.put(`/system/role/${id}/menus`, { menuIds })

export const listMenu = () => request.get('/system/menu/list')
export const menuTree = () => request.get('/system/menu/tree')
export const saveMenu = (data) => request.post('/system/menu', data)
export const updateMenu = (id, data) => request.put(`/system/menu/${id}`, data)
export const removeMenu = (id) => request.delete(`/system/menu/${id}`)

export const pageNoticeAdmin = (params) => request.get('/system/notice/list', { params })
export const saveNotice = (data) => request.post('/system/notice', data)
export const updateNotice = (id, data) => request.put(`/system/notice/${id}`, data)
export const toggleNotice = (id, status) => request.put(`/system/notice/${id}/status?status=${status}`)
export const removeNotice = (id) => request.delete(`/system/notice/${id}`)
