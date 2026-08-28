import { showConfirmDialog } from 'vant'

/** 用户点击取消属于正常交互，统一转换为 false，避免未处理 Promise。 */
export async function confirmAction(options) {
  try { await showConfirmDialog(options); return true }
  catch { return false }
}
