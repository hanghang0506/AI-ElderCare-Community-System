import { readAuth } from '@/utils/token-storage'

export function installPermissionDirective(app) {
  app.directive('permission', {
    mounted(el, binding) {
      const required = Array.isArray(binding.value) ? binding.value : [binding.value]
      const role = readAuth().user?.role
      if (required.length && !required.includes(role)) el.remove()
    },
  })
}
