import { defineStore } from 'pinia'
import { ref, computed } from 'vue'
import { login as loginApi, getProfile } from '@/api/auth'

export const useUserStore = defineStore('user', () => {
  const token = ref(localStorage.getItem('token') || '')
  const userInfo = ref(JSON.parse(localStorage.getItem('userInfo') || 'null'))
  const roles = ref(JSON.parse(localStorage.getItem('roles') || '[]'))
  const currentClubId = ref(localStorage.getItem('currentClubId') || null)
  const clubVersion = ref(0)

  const isAdmin = computed(() => roles.value.includes('ADMIN'))
  const isManager = computed(() =>
    roles.value.some((r) => ['ADMIN', 'CAPTAIN', 'CLUB_ADMIN'].includes(r))
  )

  function setLogin(loginData) {
    token.value = loginData.token
    userInfo.value = loginData.userInfo
    roles.value = loginData.userInfo.roles || []
    localStorage.setItem('token', token.value)
    localStorage.setItem('userInfo', JSON.stringify(userInfo.value))
    localStorage.setItem('roles', JSON.stringify(roles.value))
  }

  function setCurrentClub(clubId) {
    currentClubId.value = clubId
    if (clubId) localStorage.setItem('currentClubId', String(clubId))
    else localStorage.removeItem('currentClubId')
    clubVersion.value += 1
  }

  async function login(form) {
    const res = await loginApi(form)
    setLogin(res.data)
    return res.data
  }

  async function fetchProfile() {
    const res = await getProfile()
    userInfo.value = res.data
    return res.data
  }

  function logout() {
    token.value = ''
    userInfo.value = null
    roles.value = []
    currentClubId.value = null
    localStorage.removeItem('token')
    localStorage.removeItem('userInfo')
    localStorage.removeItem('roles')
    localStorage.removeItem('currentClubId')
    clubVersion.value += 1
  }

  function hasRole(role) {
    return roles.value.includes(role)
  }

  return {
    token, userInfo, roles, currentClubId, clubVersion, isAdmin, isManager,
    setLogin, setCurrentClub, login, fetchProfile, logout, hasRole
  }
})
