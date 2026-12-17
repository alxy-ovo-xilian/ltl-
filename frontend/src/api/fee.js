import request from '@/utils/request'

// ===== 收费项目 =====
export function listFeeItems(clubId) {
  return request({ url: `/clubs/${clubId}/fee-items`, method: 'get' })
}
export function createFeeItem(clubId, data) {
  return request({ url: `/clubs/${clubId}/fee-items`, method: 'post', data })
}
export function setFeeStandard(itemId, data) {
  return request({ url: `/fee-items/${itemId}/standards`, method: 'post', data })
}
// ===== 账单 =====
export function generateBills(clubId) {
  return request({ url: `/clubs/${clubId}/bills/generate`, method: 'post' })
}
export function pageBills(clubId, params) {
  return request({ url: `/clubs/${clubId}/bills`, method: 'get', params })
}
export function myBills(params) {
  return request({ url: '/my/bills', method: 'get', params })
}
export function payBill(billId, data) {
  return request({ url: `/bills/${billId}/pay`, method: 'post', data })
}
export function offlinePay(billId, data) {
  return request({ url: `/bills/${billId}/offline-pay`, method: 'post', data })
}
export function applyRefund(billId, data) {
  return request({ url: `/bills/${billId}/refund`, method: 'post', data })
}
export function auditRefund(refundId, pass, remark) {
  return request({ url: `/refunds/${refundId}/audit`, method: 'put', params: { pass, remark } })
}
export function arrears(clubId) {
  return request({ url: `/clubs/${clubId}/arrears`, method: 'get' })
}
