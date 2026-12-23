import { defineStore } from 'pinia'
import { ref } from 'vue'
import { getConfig as getConfigApi, updateConfig as updateConfigApi } from '@/api/config'
import type { ConfigResponse, ApiKeyDto } from '@/types'

export const useConfigStore = defineStore('config', () => {
  const provider = ref<string>('')
  const hasKey = ref<boolean>(false)
  const baseUrl = ref<string>('')

  async function fetch() {
    const config = await getConfigApi()
    provider.value = config.provider
    hasKey.value = config.hasKey
    baseUrl.value = config.baseUrl
  }

  async function update(data: ApiKeyDto) {
    const result = await updateConfigApi(data)
    hasKey.value = result.hasKey
    if (data.baseUrl) baseUrl.value = data.baseUrl
  }

  return { provider, hasKey, baseUrl, fetch, update }
})