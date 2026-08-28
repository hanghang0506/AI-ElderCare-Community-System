import { ElMessageBox } from 'element-plus'

/**
 * 统一危险操作确认。
 * 用户点击取消属于正常交互，转换为 false，避免浏览器出现未处理 Promise 警告。
 */
export async function confirmAction(message, title = '请确认', options = {}) {
  try {
    await ElMessageBox.confirm(message, title, {
      confirmButtonText: '确认',
      cancelButtonText: '取消',
      ...options,
    })
    return true
  } catch {
    return false
  }
}
