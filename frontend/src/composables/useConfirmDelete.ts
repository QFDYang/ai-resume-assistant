import { ElMessageBox, ElMessage } from 'element-plus'

export function useConfirmDelete() {
  async function confirmDelete(
    message: string = '确定删除？',
    onConfirm: () => Promise<void>,
    successMsg: string = '删除成功'
  ): Promise<void> {
    try {
      await ElMessageBox.confirm(message, '确认', { type: 'warning' })
      await onConfirm()
      ElMessage.success(successMsg)
    } catch (e: any) {
      if (e !== 'cancel' && e?.msg) ElMessage.error(e.msg)
    }
  }

  return { confirmDelete }
}