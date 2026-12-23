import { defineStore } from 'pinia'
import { ref } from 'vue'
import {
  listResumes as listApi,
  getResume as getApi,
  uploadResume as uploadApi,
  deleteResume as deleteApi,
  reparseResume as reparseApi,
  setDefaultResume as setDefaultApi
} from '@/api/resume'
import type { ResumeVo } from '@/types'
import { createPoller } from '@/utils/poll'

export const useResumeStore = defineStore('resume', () => {
  const resumeList = ref<ResumeVo[]>([])
  const currentResume = ref<ResumeVo | null>(null)
  let poller: { stop: () => void } | null = null

  async function fetchList() {
    resumeList.value = await listApi()
  }

  async function fetchDetail(id: number) {
    currentResume.value = await getApi(id)
  }

  async function upload(file: File) {
    const result = await uploadApi(file)
    await fetchList()
    startPolling(result.id)
    return result
  }

  async function deleteResume(id: number) {
    await deleteApi(id)
    await fetchList()
  }

  async function reparse(id: number) {
    await reparseApi(id)
    startPolling(id)
  }

  async function setDefault(id: number) {
    await setDefaultApi(id)
    await fetchList()
  }

  function startPolling(id: number) {
    stopPolling()
    poller = createPoller(async () => {
      const resume = await getApi(id)
      const idx = resumeList.value.findIndex(r => r.id === id)
      if (idx >= 0) resumeList.value[idx] = resume
      if (currentResume.value?.id === id) currentResume.value = resume
      if (resume.parseStatus === 'DONE' || resume.parseStatus === 'FAILED') {
        return false
      }
      return true
    }, 2000)
  }

  function startDetailPolling(id: number) {
    stopPolling()
    poller = createPoller(async () => {
      const resume = await getApi(id)
      currentResume.value = resume
      if (resume.parseStatus === 'DONE' || resume.parseStatus === 'FAILED') {
        return false
      }
      return true
    }, 2000)
  }

  function stopPolling() {
    if (poller) {
      poller.stop()
      poller = null
    }
  }

  return {
    resumeList, currentResume,
    fetchList, fetchDetail, upload, deleteResume, reparse, setDefault,
    startPolling, startDetailPolling, stopPolling
  }
})